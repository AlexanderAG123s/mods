package com.djnightclub.client.gui;

import com.djnightclub.block.entity.VideoScreenBlockEntity;
import com.djnightclub.client.external.TrustedHosts;
import com.djnightclub.client.gui.widget.ColorSwatch;
import com.djnightclub.client.gui.widget.Dropdown;
import com.djnightclub.client.gui.widget.NeonButton;
import com.djnightclub.client.gui.widget.NeonSlider;
import com.djnightclub.client.screen.ScreenImages;
import com.djnightclub.client.screen.ScreenMedia;
import com.djnightclub.client.screen.ScreenVideos;
import com.djnightclub.compat.WaterMediaVideo;
import com.djnightclub.config.DJNightclubConfig;
import com.djnightclub.dj.AudioUrls;
import com.djnightclub.light.LightColors;
import com.djnightclub.network.ModNetwork;
import com.djnightclub.network.VideoScreenPacket;
import com.djnightclub.screen.ScreenContent;
import com.djnightclub.screen.ScreenGroups;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.IntSupplier;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.level.block.entity.BlockEntity;

public class VideoScreenConfigScreen extends Screen {
   private static final int PAD = 8;
   private static final int ROW = 14;
   private final BlockPos pos;
   private ScreenContent c;
   private int left;
   private int top;
   private int panelW;
   private int panelH;
   private int chosenScroll;
   private int folderScroll;
   private List<String> folders = List.of();
   private String urlText = "";
   private String videoText = "";
   private String text;
   private String label;
   private int cdTotal = 300;
   private int cdBoxX;
   private int cdBoxY;
   private static final int CD_MAX = 7259;
   private static final int CD_BOX_W = 150;
   private static final int CD_BOX_H = 50;
   private Component status = Component.empty();

   public VideoScreenConfigScreen(BlockPos pos) {
      super(Component.translatable("block.dj_nightclub.video_screen"));
      this.pos = pos.immutable();
      this.c = this.current();
      this.text = this.c.text();
      this.label = this.c.countdownLabel();
   }

   private ScreenContent current() {
      ClientLevel clientlevel = Minecraft.getInstance().level;
      if (clientlevel != null) {
         BlockEntity blockentity = clientlevel.getBlockEntity(this.pos);
         if (blockentity instanceof VideoScreenBlockEntity) {
            VideoScreenBlockEntity videoscreenblockentity = (VideoScreenBlockEntity)blockentity;
            return videoscreenblockentity.groupContent();
         }
      }

      return ScreenContent.DEFAULT;
   }

   private ScreenGroups.Group group() {
      if (this.minecraft != null && this.minecraft.level != null) {
         BlockEntity blockentity = this.minecraft.level.getBlockEntity(this.pos);
         if (blockentity instanceof VideoScreenBlockEntity) {
            VideoScreenBlockEntity videoscreenblockentity = (VideoScreenBlockEntity)blockentity;
            return videoscreenblockentity.group();
         }
      }

      return ScreenGroups.single(this.pos, Direction.NORTH);
   }

   private void send(ScreenContent next, int countdownSeconds, boolean restart) {
      this.c = next;
      ModNetwork.sendToServer(new VideoScreenPacket(this.pos, this.c.save(), countdownSeconds, restart));
   }

   private void send(ScreenContent next) {
      this.send(next, -1, false);
   }

   private void sendAndRebuild(ScreenContent next) {
      this.send(next);
      this.rebuildWidgets();
   }

   private boolean mediaOff() {
      return !DJNightclubConfig.SCREEN_ALLOW_IMAGES.get() && this.minecraft.getSingleplayerServer() != null;
   }

   private void setStatus(Component s) {
      this.status = s;
   }

   private void importFiles(List<Path> files) {
      if (!files.isEmpty() && !this.mediaOff()) {
         this.setStatus(Component.translatable("dj_nightclub.screen.importing", new Object[]{files.size()}).withStyle(ChatFormatting.GRAY));
         ScreenMedia.importFiles(files, (res) -> {
            if (this.minecraft != null && this.minecraft.screen == this) {
               ScreenContent screencontent = this.c;
               if (screencontent.mode() == ScreenContent.Mode.VIDEO) {
                  Optional<ScreenContent.Image> optional = res.items().stream().filter(ScreenContent.Image::isVideo).findFirst();
                  if (optional.isPresent()) {
                     this.sendAndRebuild(screencontent.edit().video(optional.get()).paused(false).build());
                  }
               } else {
                  List<ScreenContent.Image> list = new ArrayList<>(screencontent.images());

                  for(ScreenContent.Image screencontent$image : res.items()) {
                     if (list.size() < 32 && !list.contains(screencontent$image)) {
                        list.add(screencontent$image);
                     }
                  }

                  this.sendAndRebuild(screencontent.edit().mode(ScreenContent.Mode.IMAGES).images(list).build());
               }

               this.setStatus(res.skipped() == 0 ? Component.translatable("dj_nightclub.screen.imported", new Object[]{res.items().size()}).withStyle(ChatFormatting.GREEN) : Component.translatable("dj_nightclub.screen.imported_skipped", new Object[]{res.items().size(), res.skipped()}).withStyle(ChatFormatting.GOLD));
            }
         });
      }
   }

   public void onFilesDrop(List<Path> files) {
      this.importFiles(files);
   }

   private void addUrl() {
      String s = this.urlText.strip();
      Optional<String> optional = ScreenContent.normalizeVideo(s);
      if (optional.isEmpty()) {
         this.setStatus(Component.translatable("dj_nightclub.status.link_invalid").withStyle(ChatFormatting.RED));
      } else {
         if (!ScreenVideos.isYouTube(optional.get())) {
            TrustedHosts.trust(AudioUrls.host(optional.get()));
         }

         ScreenImages.retryMissing();
         List<ScreenContent.Image> list = new ArrayList<>(this.c.images());
         ScreenContent.Image.of(true, optional.get(), "").ifPresent(list::add);
         this.urlText = "";
         this.sendAndRebuild(this.c.edit().images(list).build());
      }
   }

   private void putVideo() {
      Optional<String> optional = ScreenContent.normalizeVideo(this.videoText.strip());
      if (optional.isEmpty()) {
         this.setStatus(Component.translatable("dj_nightclub.status.link_invalid").withStyle(ChatFormatting.RED));
      } else {
         if (!ScreenVideos.isYouTube(optional.get())) {
            TrustedHosts.trust(AudioUrls.host(optional.get()));
         }

         this.videoText = "";
         this.setStatus(Component.empty());
         ScreenContent.Image.of(true, optional.get(), "").ifPresent((v) -> {
            this.sendAndRebuild(this.c.edit().video(v).paused(false).build());
         });
      }
   }

   private void chooseFolder(String folder) {
      this.setStatus(Component.translatable("dj_nightclub.screen.scanning").withStyle(ChatFormatting.GRAY));
      ScreenMedia.scanFolder(folder, (items) -> {
         if (this.minecraft != null && this.minecraft.screen == this) {
            this.sendAndRebuild(this.c.edit().folder(folder, items).build());
            this.setStatus(Component.translatable("dj_nightclub.screen.folder_loaded", new Object[]{items.size()}).withStyle(ChatFormatting.GREEN));
         }
      });
   }

   protected void init() {
      Dropdown.close();
      this.panelW = Math.min(this.width - 16, 440);
      this.panelH = Math.min(this.height - 16, 300);
      this.left = (this.width - this.panelW) / 2;
      this.top = (this.height - this.panelH) / 2;
      int i = this.left + 8;
      int j = this.panelW - 16;
      int k = this.top + 24;
      this.folders = ScreenMedia.folders();
      this.addRenderableWidget((new NeonButton(i, k, 70, 16, () -> {
         return Component.translatable(this.c.on() ? "dj_nightclub.gui.on" : "dj_nightclub.gui.off");
      }, () -> {
         return this.c.on() ? -8585392 : -49072;
      }, () -> {
         this.send(this.c.edit().on(!this.c.on()).build());
      })).toggled(this.c::on));
      ScreenContent.Mode[] ascreencontent$mode = ScreenContent.Mode.MENU;
      this.addRenderableWidget(new Dropdown(i + 76, k, j - 76, 16, Component.translatable("dj_nightclub.screen.mode"), Arrays.stream(ascreencontent$mode).map((m) -> {
         return (Component)Component.translatable(m.translationKey());
      }).toList(), -16718337, () -> {
         return Arrays.asList(ascreencontent$mode).indexOf(this.c.mode());
      }, (idx) -> {
         this.setStatus(Component.empty());
         this.sendAndRebuild(this.c.edit().mode(ascreencontent$mode[idx]).build());
      }));
      k += 24;
      int l = this.top + this.panelH - (this.c.mode().media() ? 66 : 46);
      if (!this.c.mode().media() || !this.mediaOff()) {
         switch (this.c.mode()) {
            case IMAGES:
               this.buildImages(i, k, j, l);
               break;
            case FOLDER:
               this.buildFolder(i, k, j, l);
               break;
            case VIDEO:
               this.buildVideo(i, k, j);
               break;
            case TEXT:
               this.buildText(i, k, j);
               break;
            case COUNTDOWN:
               this.buildCountdown(i, k, j);
               break;
            case NOW_PLAYING:
               this.buildNowPlaying(i, k, j);
         }

         if (this.c.mode().media()) {
            this.buildChroma(i, this.top + this.panelH - 60, j);
         }
      }

      this.addRenderableWidget(new NeonSlider(i, this.top + this.panelH - 40, j - 70, 12, I18n.get("dj_nightclub.screen.brightness", new Object[0]), -7859, () -> {
         return (double)(this.c.brightness() - 10) / 90.0D;
      }, (v) -> {
         this.c = this.c.edit().brightness(10 + (int)Math.round(v * 90.0D)).build();
      }, () -> {
         this.send(this.c);
      }, NeonSlider::percent));
      this.addRenderableWidget(new NeonButton(this.left + this.panelW - 8 - 60, this.top + this.panelH - 22, 60, 16, Component.translatable("gui.done"), -8585392, this::onClose));
   }

   private int listRows(int y, int bottom) {
      return Math.max(1, (bottom - y - 12) / 14);
   }

   private void buildSlideOptions(int x, int y, int colW) {
      this.addRenderableWidget(new Dropdown(x, y, colW, 14, Component.translatable("dj_nightclub.screen.advance"), Arrays.stream(ScreenContent.Advance.values()).map((a) -> {
         return (Component)Component.translatable(a.translationKey());
      }).toList(), -55096, () -> {
         return this.c.advance().ordinal();
      }, (idx) -> {
         this.sendAndRebuild(this.c.edit().advance(ScreenContent.Advance.values()[idx]).build());
      }));
      boolean flag = this.c.advance() == ScreenContent.Advance.BEATS;
      this.addRenderableWidget(new NeonSlider(x, y + 19, colW, 12, I18n.get("dj_nightclub.screen.interval", new Object[0]), -55096, () -> {
         return flag ? (double)(this.c.beats() - 1) / 31.0D : (double)(this.c.seconds() - 1) / 119.0D;
      }, (v) -> {
         this.c = flag ? this.c.edit().beats(1 + (int)Math.round(v * 31.0D)).build() : this.c.edit().seconds(1 + (int)Math.round(v * 119.0D)).build();
      }, () -> {
         this.send(this.c);
      }, (v) -> {
         return flag ? 1L + Math.round(v * 31.0D) + " \u266a" : 1L + Math.round(v * 119.0D) + " s";
      }));
      int i = (colW - 4) / 2;
      this.addRenderableWidget(new Dropdown(x, y + 36, i, 14, Component.translatable("dj_nightclub.screen.fit"), Arrays.stream(ScreenContent.Fit.values()).map((f) -> {
         return (Component)Component.translatable(f.translationKey());
      }).toList(), -16718337, () -> {
         return this.c.fit().ordinal();
      }, (idx) -> {
         this.send(this.c.edit().fit(ScreenContent.Fit.values()[idx]).build());
      }));
      this.addRenderableWidget((new NeonButton(x + i + 4, y + 36, colW - i - 4, 14, () -> {
         return Component.translatable(this.c.shuffle() ? "dj_nightclub.screen.shuffle_on" : "dj_nightclub.screen.shuffle_off");
      }, () -> {
         return this.c.shuffle() ? -8585392 : -7695450;
      }, () -> {
         this.send(this.c.edit().shuffle(!this.c.shuffle()).build());
      })).toggled(this.c::shuffle).tooltip(Component.translatable("dj_nightclub.screen.shuffle.tooltip")));
   }

   private void buildImages(int x, int y, int w, int bottom) {
      int i = (w - 10) / 2;
      int j = x + i + 10;
      this.addRenderableWidget((new NeonButton(x, y + 2, i, 18, Component.translatable("dj_nightclub.screen.import"), -26082, () -> {
         ScreenMedia.chooseFiles(false, this::importFiles);
      })).tooltip(Component.translatable("dj_nightclub.screen.import.tooltip")));
      EditBox editbox = (EditBox)this.addRenderableWidget(new EditBox(this.font, x, y + 38, i - 60, 14, Component.translatable("dj_nightclub.screen.url")));
      editbox.setMaxLength(1000);
      editbox.setHint(Component.translatable("dj_nightclub.screen.url").withStyle(ChatFormatting.DARK_GRAY));
      editbox.setValue(this.urlText);
      editbox.setResponder((v) -> {
         this.urlText = v;
      });
      this.addRenderableWidget(new NeonButton(x + i - 56, y + 38, 56, 14, Component.translatable("dj_nightclub.screen.add_url"), -8585392, this::addUrl));
      this.buildSlideOptions(x, y + 62, i);
      List<ScreenContent.Image> list = this.c.images();
      int k = this.listRows(y, bottom);
      this.chosenScroll = Math.max(0, Math.min(this.chosenScroll, list.size() - k));

      for(int l = 0; l < k && this.chosenScroll + l < list.size(); ++l) {
         int i1 = this.chosenScroll + l;
         int j1 = y + 12 + l * 14;
         NeonButton neonbutton = (NeonButton)this.addRenderableWidget(new NeonButton(j + i - 44, j1, 14, 12, Component.literal("\u25b2"), -7695450, () -> {
            this.move(i1, -1);
         }));
         neonbutton.active = i1 > 0;
         NeonButton neonbutton1 = (NeonButton)this.addRenderableWidget(new NeonButton(j + i - 29, j1, 14, 12, Component.literal("\u25bc"), -7695450, () -> {
            this.move(i1, 1);
         }));
         neonbutton1.active = i1 < list.size() - 1;
         this.addRenderableWidget(new NeonButton(j + i - 14, j1, 14, 12, Component.literal("\u00d7"), -49072, () -> {
            List<ScreenContent.Image> list1 = new ArrayList<>(this.c.images());
            list1.remove(i1);
            this.sendAndRebuild(this.c.edit().images(list1).build());
         }));
      }

   }

   private void move(int i, int dir) {
      List<ScreenContent.Image> list = new ArrayList<>(this.c.images());
      int j = i + dir;
      if (j >= 0 && j < list.size()) {
         Collections.swap(list, i, j);
         this.sendAndRebuild(this.c.edit().images(list).build());
      }
   }

   private void buildFolder(int x, int y, int w, int bottom) {
      int i = (w - 10) / 2;
      int j = x + i + 10;
      int k = Math.max(1, (bottom - y - 36) / 14);
      this.folderScroll = Math.max(0, Math.min(this.folderScroll, this.folders.size() - k));

      for(int l = 0; l < k && this.folderScroll + l < this.folders.size(); ++l) {
         String s = this.folders.get(this.folderScroll + l);
         String s1 = s.isEmpty() ? I18n.get("dj_nightclub.screen.main_folder", new Object[0]) : s;
         boolean flag = s.equals(this.c.folder()) && !this.c.folderItems().isEmpty();
         this.addRenderableWidget((new NeonButton(x, y + 12 + l * 14, i, 12, Component.literal(this.font.plainSubstrByWidth(s1, i - 8)), flag ? -8585392 : -16718337, () -> {
            this.chooseFolder(s);
         })).toggled(() -> {
            return flag;
         }));
      }

      int i1 = y + 12 + k * 14 + 4;
      int j1 = (i - 4) / 2;
      this.addRenderableWidget(new NeonButton(x, i1, j1, 14, Component.translatable("dj_nightclub.screen.open_folder"), -26082, () -> {
         Path path = ScreenImages.directory();
         Path path1 = this.c.folder().isEmpty() ? path : path.resolve(this.c.folder());

         try {
            Files.createDirectories(path1);
         } catch (IOException ioexception) {
         }

         Util.getPlatform().openFile((path1).toFile());
      }));
      this.addRenderableWidget((new NeonButton(x + j1 + 4, i1, i - j1 - 4, 14, Component.translatable("dj_nightclub.screen.refresh"), -16718337, () -> {
         this.folders = ScreenMedia.folders();
         this.chooseFolder(this.c.folder());
      })).tooltip(Component.translatable("dj_nightclub.screen.refresh.tooltip")));
      int k1 = this.c.folderItems().isEmpty() ? y + 24 + this.font.split(Component.translatable("dj_nightclub.screen.folder_help"), i).size() * 10 + 6 : y + 40;
      this.buildSlideOptions(j, k1, i);
   }

   private void buildVideo(int x, int y, int w) {
      int i = y + 24;
      EditBox editbox = (EditBox)this.addRenderableWidget(new EditBox(this.font, x, i, w - 66, 16, Component.translatable("dj_nightclub.screen.video_url")));
      editbox.setMaxLength(1000);
      editbox.setHint(Component.translatable("dj_nightclub.screen.video_url").withStyle(ChatFormatting.DARK_GRAY));
      editbox.setValue(this.videoText);
      editbox.setResponder((v) -> {
         this.videoText = v;
      });
      this.addRenderableWidget(new NeonButton(x + w - 62, i, 62, 16, Component.translatable("dj_nightclub.screen.put_video"), -8585392, this::putVideo));
      this.addRenderableWidget((new NeonButton(x, i + 20, 140, 16, Component.translatable("dj_nightclub.screen.import_video"), -26082, () -> {
         ScreenMedia.chooseFiles(true, this::importFiles);
      })).tooltip(Component.translatable("dj_nightclub.screen.import.tooltip")));
      int j = i + 52;
      if (this.c.video() != null) {
         this.addRenderableWidget(new NeonButton(x, j + 17, 70, 16, () -> {
            return Component.literal(this.c.paused() ? "\u25b6 " + I18n.get("dj_nightclub.screen.play", new Object[0]) : "\u275a\u275a " + I18n.get("dj_nightclub.screen.pause", new Object[0]));
         }, () -> {
            return this.c.paused() ? -8585392 : -7859;
         }, () -> {
            this.sendAndRebuild(this.c.edit().paused(!this.c.paused()).build());
         }));
         this.addRenderableWidget(new NeonButton(x + 74, j + 17, 92, 16, Component.translatable("dj_nightclub.screen.restart_video"), -16718337, () -> {
            this.send(this.c, -1, true);
         }));
         this.addRenderableWidget(new NeonButton(x + 170, j + 17, 60, 16, Component.translatable("dj_nightclub.screen.remove_video"), -49072, () -> {
            this.sendAndRebuild(this.c.edit().video((ScreenContent.Image)null).paused(false).build());
         }));
      }

      this.addRenderableWidget(new Dropdown(x + w - 120, j + 17, 120, 16, Component.translatable("dj_nightclub.screen.fit"), Arrays.stream(ScreenContent.Fit.values()).map((f) -> {
         return (Component)Component.translatable(f.translationKey());
      }).toList(), -16718337, () -> {
         return this.c.fit().ordinal();
      }, (idx) -> {
         this.send(this.c.edit().fit(ScreenContent.Fit.values()[idx]).build());
      }));
   }

   private void buildChroma(int x, int y, int w) {
      List<Component> list = List.of(Component.translatable("dj_nightclub.screen.chroma.off"), Component.translatable("dj_nightclub.screen.chroma.green"), Component.translatable("dj_nightclub.screen.chroma.blue"));
      this.addRenderableWidget(new Dropdown(x, y, 104, 14, Component.translatable("dj_nightclub.screen.chroma"), list, -8585392, this.c::chroma, (i) -> {
         this.sendAndRebuild(this.c.edit().chroma(i).build());
      }));
      if (this.c.chroma() != 0) {
         int i = x + 110;
         int[] aint = new int[]{0, 16777215, 16719904, 16744464, 16764960, 58879, 2117887, 10494207, 16720072};

         for(int j : aint) {
            this.addRenderableWidget(new ColorSwatch(i, y + 1, 12, j, this.c::chromaColor, (v) -> {
               this.send(this.c.edit().chromaColor(v & 16777215).build());
            }));
            i += 14;
         }

         this.addRenderableWidget((new NeonButton(i, y, 14, 14, Component.literal("\u2205"), -7695450, () -> {
            this.send(this.c.edit().chromaColor(-1).build());
         })).toggled(() -> {
            return this.c.chromaColor() == -1;
         }).tooltip(Component.translatable("dj_nightclub.screen.chroma.transparent")));
         i += 20;
         this.addRenderableWidget(new NeonSlider(i, y + 1, x + w - i, 12, I18n.get("dj_nightclub.screen.chroma.tolerance", new Object[0]), -8585392, () -> {
            return (double)(this.c.chromaTolerance() - 5) / 95.0D;
         }, (v) -> {
            this.c = this.c.edit().chromaTolerance(5 + (int)Math.round(v * 95.0D)).build();
         }, () -> {
            this.send(this.c);
         }, NeonSlider::percent));
      }
   }

   private void colorRow(int x, int y, int w, IntSupplier get, BiFunction<ScreenContent.Builder, Integer, ScreenContent.Builder> set, IntSupplier fxGet, BiFunction<ScreenContent.Builder, Integer, ScreenContent.Builder> fxSet) {
      String[] astring = new String[]{"fixed", "music", "cycle"};
      int i = 0;

      for(String s : astring) {
         i = Math.max(i, this.font.width(I18n.get("dj_nightclub.screen.fx." + s, new Object[0])) + 8);
      }

      int k = x + w - 3 * i - 4;

      for(int l = 0; l < 3; ++l) {
         final int fl = l;
         this.addRenderableWidget((new NeonButton(k + l * (i + 2), y - 1, i, 14, Component.translatable("dj_nightclub.screen.fx." + astring[l]), l == 0 ? -7695450 : (l == 1 ? -55096 : -16718337), () -> {
            this.send(fxSet.apply(this.c.edit(), fl).build());
         })).toggled(() -> {
            return fxGet.getAsInt() == fl;
         }).tooltip(Component.translatable("dj_nightclub.screen.fx." + astring[l] + ".tooltip")));
      }

      w = k - 6 - x;
      int i1 = x;

      for(int j : LightColors.PRESETS) {
         this.addRenderableWidget(new ColorSwatch(i1, y, 12, j, get, (v) -> {
            this.send(set.apply(this.c.edit(), v & 16777215).build());
         }));
         i1 += 14;
      }

      i1 += 6;
      if (x + w - i1 >= 40) {
         this.addRenderableWidget(new NeonSlider(i1, y, x + w - i1, 12, I18n.get("dj_nightclub.screen.hue", new Object[0]), -16718337, () -> {
            return (double)LightColors.rgbToHsv(get.getAsInt())[0];
         }, (v) -> {
            this.c = set.apply(this.c.edit(), LightColors.hsvToRgb((float)v, 1.0F, 1.0F)).build();
         }, () -> {
            this.send(this.c);
         }, (v) -> {
            return "";
         }));
      }
   }

   private void colorRow(int x, int y, int w) {
      this.colorRow(x, y, w, () -> {
         return this.c.textColor();
      }, (b, v) -> {
         return b.textColor(v);
      }, () -> {
         return this.c.textFx();
      }, (b, v) -> {
         return b.textFx(v);
      });
   }

   private void buildText(int x, int y, int w) {
      EditBox editbox = (EditBox)this.addRenderableWidget(new EditBox(this.font, x, y + 12, w, 16, Component.translatable("dj_nightclub.screen.text")));
      editbox.setMaxLength(64);
      editbox.setValue(this.text);
      editbox.setResponder((v) -> {
         this.text = v;
         this.send(this.c.edit().text(v).build());
      });
      this.colorRow(x, y + 46, w);
      this.addRenderableWidget(new NeonSlider(x, y + 66, w, 12, I18n.get("dj_nightclub.screen.speed", new Object[0]), -8585392, () -> {
         return (double)this.c.textSpeed() / 10.0D;
      }, (v) -> {
         this.c = this.c.edit().textSpeed((int)Math.round(v * 10.0D)).build();
      }, () -> {
         this.send(this.c);
      }, (v) -> {
         return Math.round(v * 10.0D) == 0L ? I18n.get("dj_nightclub.screen.still", new Object[0]) : String.valueOf(Math.round(v * 10.0D));
      }));
   }

   private void buildCountdown(int x, int y, int w) {
      EditBox editbox = (EditBox)this.addRenderableWidget(new EditBox(this.font, x, y + 12, w, 16, Component.translatable("dj_nightclub.screen.label")));
      editbox.setMaxLength(32);
      editbox.setHint(Component.translatable("dj_nightclub.screen.label_hint").withStyle(ChatFormatting.DARK_GRAY));
      editbox.setValue(this.label);
      editbox.setResponder((v) -> {
         this.label = v;
         this.send(this.c.edit().countdownLabel(v).build());
      });
      this.cdBoxX = x;
      this.cdBoxY = y + 36;
      int i = this.cdBoxX + 40;
      int j = this.cdBoxX + 110;
      Component component = Component.translatable("dj_nightclub.screen.arrows.tooltip");
      this.addRenderableWidget((new NeonButton(i - 15, this.cdBoxY + 1, 30, 10, Component.literal("\u25b2"), -26082, () -> {
         this.nudgeCountdown(60);
      })).tooltip(component));
      this.addRenderableWidget((new NeonButton(i - 15, this.cdBoxY + 50 - 11, 30, 10, Component.literal("\u25bc"), -26082, () -> {
         this.nudgeCountdown(-60);
      })).tooltip(component));
      this.addRenderableWidget((new NeonButton(j - 15, this.cdBoxY + 1, 30, 10, Component.literal("\u25b2"), -26082, () -> {
         this.nudgeCountdown(1);
      })).tooltip(component));
      this.addRenderableWidget((new NeonButton(j - 15, this.cdBoxY + 50 - 11, 30, 10, Component.literal("\u25bc"), -26082, () -> {
         this.nudgeCountdown(-1);
      })).tooltip(component));
      int k = this.cdBoxX + 150 + 8;
      int l = x + w - k;
      int[] aint = new int[]{30, 60, 120, 300, 600, 900, 1800, 3600};
      int i1 = (l - 12) / 4;

      for(int j1 = 0; j1 < aint.length; ++j1) {
         int k1 = aint[j1];
         String s = k1 < 60 ? k1 + " s" : k1 / 60 + " min";
         this.addRenderableWidget((new NeonButton(k + j1 % 4 * (i1 + 4), this.cdBoxY + j1 / 4 * 16, i1, 14, Component.literal(s), -26082, () -> {
            this.cdTotal = k1;
         })).toggled(() -> {
            return this.cdTotal == k1;
         }));
      }

      this.addRenderableWidget((new NeonButton(k, this.cdBoxY + 34, l, 16, Component.translatable("dj_nightclub.screen.start"), -8585392, () -> {
         this.send(this.c, this.cdTotal, false);
      })).tooltip(Component.translatable("dj_nightclub.screen.start.tooltip")));
      this.colorRow(x + 52, y + 94, w - 52);
      this.colorRow(x + 52, y + 112, w - 52, () -> {
         return this.c.labelColor();
      }, (bb, v) -> {
         return bb.labelColor(v);
      }, () -> {
         return this.c.labelFx();
      }, (bb, v) -> {
         return bb.labelFx(v);
      });
   }

   private void buildNowPlaying(int x, int y, int w) {
      this.colorRow(x + 52, y + 44, w - 52);
      this.addRenderableWidget((new NeonButton(x + 52, y + 64, 150, 14, () -> {
         return Component.translatable(this.c.pulse() ? "dj_nightclub.screen.pulse_on" : "dj_nightclub.screen.pulse_off");
      }, () -> {
         return this.c.pulse() ? -8585392 : -7695450;
      }, () -> {
         this.send(this.c.edit().pulse(!this.c.pulse()).build());
      })).toggled(this.c::pulse).tooltip(Component.translatable("dj_nightclub.screen.pulse.tooltip")));
   }

   private void nudgeCountdown(int step) {
      if (hasShiftDown()) {
         step *= 10;
      }

      this.cdTotal = Math.max(0, Math.min(7259, this.cdTotal + step));
   }

   private void renderCountdown(GuiGraphics g, int x, int y, int w) {
      g.drawString(this.font, I18n.get("dj_nightclub.screen.label", new Object[0]), x, y, -7695450, false);
      int i = this.cdBoxX;
      int j = this.cdBoxY;
      g.fill(i, j, i + 150, j + 50, -16316404);
      g.renderOutline(i, j, 150, 50, Theme.mix(-11906456, -26082, 0.5F));
      int k = -16777216 | this.c.textColor();
      String s = String.format("%02d", this.cdTotal / 60);
      String s1 = String.format("%02d", this.cdTotal % 60);
      float f = 2.5F;
      int l = j + (50 - Math.round(7.0F * f)) / 2;
      this.drawScaled(g, s, i + 40, l, f, k);
      this.drawScaled(g, ":", i + 75, l, f, k);
      this.drawScaled(g, s1, i + 110, l, f, k);
      g.drawString(this.font, I18n.get("dj_nightclub.screen.min_short", new Object[0]), i + 4, j + 50 - 10, -7695450, false);
      String s2 = I18n.get("dj_nightclub.screen.sec_short", new Object[0]);
      g.drawString(this.font, s2, i + 150 - 4 - this.font.width(s2), j + 50 - 10, -7695450, false);
      g.drawString(this.font, I18n.get("dj_nightclub.screen.color_time", new Object[0]), x, y + 96, -7695450, false);
      g.drawString(this.font, I18n.get("dj_nightclub.screen.color_label", new Object[0]), x, y + 114, -7695450, false);
      long i1 = this.minecraft != null && this.minecraft.level != null ? this.minecraft.level.getGameTime() : 0L;
      long j1 = this.current().countdownEnd();
      Component component;
      if (j1 <= 0L) {
         component = Component.translatable("dj_nightclub.screen.cd_idle");
      } else if (j1 <= i1) {
         component = Component.translatable("dj_nightclub.screen.cd_done");
      } else {
         long k1 = (j1 - i1 + 19L) / 20L;
         String s3 = k1 >= 3600L ? String.format("%d:%02d:%02d", k1 / 3600L, k1 / 60L % 60L, k1 % 60L) : String.format("%02d:%02d", k1 / 60L, k1 % 60L);
         component = Component.translatable("dj_nightclub.screen.cd_running", new Object[]{s3});
      }

      g.drawString(this.font, component, x + w - this.font.width(component), y, j1 > i1 ? -8585392 : -7695450, false);
   }

   private void drawScaled(GuiGraphics g, String s, int cx, int y, float scale, int color) {
      g.pose().pushPose();
      g.pose().translate((float)cx - (float)this.font.width(s) * scale / 2.0F, (float)y, 0.0F);
      g.pose().scale(scale, scale, 1.0F);
      g.drawString(this.font, s, 0, 0, color, false);
      g.pose().popPose();
   }

   public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      this.renderBackground(g);
      Theme.panel(g, this.left, this.top, this.panelW, this.panelH);
      ScreenGroups.Group screengroups$group = this.group();
      g.drawString(this.font, this.title.getString() + "  \u00b7  " + I18n.get("dj_nightclub.screen.size", new Object[]{screengroups$group.width(), screengroups$group.height()}), this.left + 8, this.top + 7, -1512204, false);
      Theme.glowLine(g, this.left + 1, this.top + 18, this.left + this.panelW - 1, -16718337);
      int i = this.left + 8;
      int j = this.panelW - 16;
      int k = this.top + 48;
      if (this.c.mode().media() && this.mediaOff()) {
         this.lines(g, I18n.get("dj_nightclub.screen.images_off", new Object[0]), i, k, j, -7695450);
      } else {
         switch (this.c.mode()) {
            case IMAGES:
               this.renderImages(g, i, k, j);
               break;
            case FOLDER:
               this.renderFolder(g, i, k, j);
               break;
            case VIDEO:
               this.renderVideo(g, i, k, j);
               break;
            case TEXT:
               g.drawString(this.font, I18n.get("dj_nightclub.screen.text", new Object[0]), i, k, -7695450, false);
               break;
            case COUNTDOWN:
               this.renderCountdown(g, i, k, j);
               break;
            case NOW_PLAYING:
               this.lines(g, I18n.get("dj_nightclub.screen.now_playing_help", new Object[0]), i, k, j, -7695450);
               g.drawString(this.font, I18n.get("dj_nightclub.screen.color", new Object[0]), i, k + 46, -7695450, false);
         }
      }

      if (!this.status.getString().isEmpty()) {
         g.drawString(this.font, this.status, i, this.top + this.panelH - 18, -1512204, false);
      }

      for(Renderable renderable : this.renderables) {
         renderable.render(g, mouseX, mouseY, partialTick);
      }

      Dropdown.renderOpen(g, mouseX, mouseY);
   }

   private int lines(GuiGraphics g, String s, int x, int y, int w, int color) {
      for(FormattedCharSequence formattedcharsequence : this.font.split(Component.literal(s), w)) {
         g.drawString(this.font, formattedcharsequence, x, y, color, false);
         y += 10;
      }

      return y;
   }

   private void renderImages(GuiGraphics g, int x, int y, int w) {
      int i = (w - 10) / 2;
      int j = x + i + 10;
      g.drawString(this.font, this.font.plainSubstrByWidth(I18n.get("dj_nightclub.screen.drop_hint", new Object[0]), i), x, y + 24, -7695450, false);
      g.drawString(this.font, I18n.get("dj_nightclub.screen.on_screen", new Object[]{this.c.images().size(), 32}), j, y, -16718337, false);
      List<ScreenContent.Image> list = this.c.images();
      if (list.isEmpty()) {
         this.lines(g, I18n.get("dj_nightclub.screen.images_empty", new Object[0]), j, y + 14, i, -7695450);
      }

      int k = this.listRows(y, this.top + this.panelH - 66);
      int l = list.isEmpty() ? -1 : this.c.slideIndex(this.minecraft.level.getGameTime(), 0);

      for(int i1 = 0; i1 < k && this.chosenScroll + i1 < list.size(); ++i1) {
         int j1 = this.chosenScroll + i1;
         int k1 = y + 12 + i1 * 14;
         g.fill(j, k1, j + i - 46, k1 + 12, j1 == l ? 805365247 : (i1 % 2 == 0 ? 352321535 : 184549375));
         ScreenContent.Image screencontent$image = list.get(j1);
         String s = (screencontent$image.isVideo() ? "\u25b6 " : "") + (screencontent$image.url() ? "\u2197 " : "") + screencontent$image.displayName();
         g.drawString(this.font, this.font.plainSubstrByWidth(s, i - 50), j + 3, k1 + 2, screencontent$image.isVideo() ? -55096 : -1512204, false);
      }

   }

   private void renderFolder(GuiGraphics g, int x, int y, int w) {
      int i = (w - 10) / 2;
      int j = x + i + 10;
      g.drawString(this.font, I18n.get("dj_nightclub.screen.folders", new Object[0]), x, y, -26082, false);
      String s = this.c.folderItems().isEmpty() ? I18n.get("dj_nightclub.screen.no_folder", new Object[0]) : (this.c.folder().isEmpty() ? I18n.get("dj_nightclub.screen.main_folder", new Object[0]) : this.c.folder());
      g.drawString(this.font, I18n.get("dj_nightclub.screen.rotating", new Object[0]), j, y, -16718337, false);
      g.drawString(this.font, this.font.plainSubstrByWidth(s, i), j, y + 12, -1512204, false);
      if (!this.c.folderItems().isEmpty()) {
         long k = this.c.folderItems().stream().filter(ScreenContent.Image::isVideo).count();
         g.drawString(this.font, I18n.get("dj_nightclub.screen.folder_count", new Object[]{(long)this.c.folderItems().size() - k, k}), j, y + 24, -7695450, false);
      } else {
         this.lines(g, I18n.get("dj_nightclub.screen.folder_help", new Object[0]), j, y + 24, i, -7695450);
      }

   }

   private void renderVideo(GuiGraphics g, int x, int y, int w) {
      boolean flag = WaterMediaVideo.available();
      this.lines(g, I18n.get(flag ? "dj_nightclub.screen.video_help" : "dj_nightclub.screen.need_watermedia_help", new Object[0]), x, y, w, -7695450);
      int i = y + 24 + 52;
      g.drawString(this.font, I18n.get("dj_nightclub.screen.current_video", new Object[0]), x, i - 11, -16718337, false);
      ScreenContent.Image screencontent$image = this.c.video();
      String s = screencontent$image == null ? I18n.get("dj_nightclub.screen.no_video", new Object[0]) : (screencontent$image.url() ? "\u2197 " : "") + screencontent$image.displayName();
      g.fill(x, i, x + w, i + 14, 352321535);
      g.drawString(this.font, this.font.plainSubstrByWidth(s, w - 6), x + 3, i + 3, screencontent$image == null ? -7695450 : -1512204, false);
      g.drawString(this.font, this.font.plainSubstrByWidth(I18n.get("dj_nightclub.screen.drop_hint", new Object[0]), w - 150), x + 146, y + 24 + 24, -7695450, false);
   }

   public boolean mouseClicked(double mx, double my, int button) {
      return Dropdown.clickOpen(mx, my, this.height) ? true : super.mouseClicked(mx, my, button);
   }

   public boolean mouseScrolled(double mx, double my, double sy) {
      return this.mouseScrolled(mx, my, 0.0D, sy);
   }

   public boolean mouseScrolled(double mx, double my, double sx, double sy) {
      int i = sy > 0.0D ? -1 : 1;
      if (this.c.mode() == ScreenContent.Mode.IMAGES && mx > (double)this.left + (double)this.panelW / 2.0D) {
         this.chosenScroll = Math.max(0, this.chosenScroll + i);
         this.rebuildWidgets();
         return true;
      } else if (this.c.mode() == ScreenContent.Mode.COUNTDOWN && mx >= (double)this.cdBoxX && mx < (double)(this.cdBoxX + 150) && my >= (double)this.cdBoxY && my < (double)(this.cdBoxY + 50)) {
         this.nudgeCountdown((mx < (double)(this.cdBoxX + 75) ? 60 : 1) * -i);
         return true;
      } else if (this.c.mode() == ScreenContent.Mode.FOLDER && mx < (double)this.left + (double)this.panelW / 2.0D) {
         this.folderScroll = Math.max(0, this.folderScroll + i);
         this.rebuildWidgets();
         return true;
      } else {
         return super.mouseScrolled(mx, my, sy);
      }
   }

   public boolean keyPressed(int key, int scan, int mods) {
      if (key == 256 && Dropdown.close()) {
         return true;
      } else {
         GuiEventListener guieventlistener = this.getFocused();
         if (guieventlistener instanceof EditBox) {
            EditBox editbox = (EditBox)guieventlistener;
            if (editbox.isFocused() && key != 256) {
               return editbox.keyPressed(key, scan, mods) || super.keyPressed(key, scan, mods);
            }
         }

         return super.keyPressed(key, scan, mods);
      }
   }

   public void tick() {
      if (this.minecraft == null || this.minecraft.player == null || !(this.minecraft.level.getBlockEntity(this.pos) instanceof VideoScreenBlockEntity) || this.minecraft.player.distanceToSqr(this.pos.getCenter()) > DJNightclubConfig.interactDistanceSq()) {
         this.onClose();
      }

   }

   public boolean isPauseScreen() {
      return false;
   }
}
