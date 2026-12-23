package com.djnightclub.client.gui;

import com.djnightclub.client.audio.VideoWaves;
import com.djnightclub.client.gui.widget.NeonButton;
import com.djnightclub.client.gui.widget.NeonSlider;
import com.djnightclub.client.midi.MidiDevices;
import com.djnightclub.config.ConfigEntries;
import com.djnightclub.platform.ConfigValue;
import com.djnightclub.util.ModPaths;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.DoubleSupplier;
import java.util.stream.Stream;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

public class ModConfigScreen extends Screen {
   private static final int ROW = 30;
   private static final int PAD = 8;
   private final Screen parent;
   private ModConfigScreen.Tab tab = ModConfigScreen.Tab.PERFORMANCE;
   private int scroll;
   private int left;
   private int top;
   private int panelW;
   private int panelH;
   private int listTop;
   private int listBottom;
   private final Map<String, AbstractWidget> controls = new HashMap<>();
   private long confirmUntil;
   private Component notice = Component.empty();
   private long noticeUntil;
   private long cacheConfirmUntil;

   public ModConfigScreen(Screen parent) {
      super(Component.translatable("dj_nightclub.config.title"));
      this.parent = parent;
   }

   private List<ConfigEntries.Entry> entries() {
      return this.tab.entries();
   }

   private boolean serverScope() {
      return this.tab.scope == ModConfigScreen.Scope.SERVER;
   }

   private int visibleRows() {
      return Math.max(1, (this.listBottom - this.listTop) / 30);
   }

   private int controlW() {
      return Math.min(150, this.panelW / 3);
   }

   protected void init() {
      this.panelW = Math.min(this.width - 8, 520);
      this.panelH = Math.min(this.height - 8, 330);
      this.left = (this.width - this.panelW) / 2;
      this.top = (this.height - this.panelH) / 2;
      this.listTop = this.top + 58;
      this.listBottom = this.top + this.panelH - (this.serverScope() ? 44 : 30);
      this.scroll = Mth.clamp(this.scroll, 0, Math.max(0, this.entries().size() - this.visibleRows()));
      int i = Math.max(110, this.font.width(I18n.get("dj_nightclub.config.scope.server", new Object[0])) + 30);

      for(ModConfigScreen.Scope modconfigscreen$scope : ModConfigScreen.Scope.values()) {
         int j = modconfigscreen$scope.ordinal();
         int k = modconfigscreen$scope == ModConfigScreen.Scope.SERVER ? -26082 : -16718337;
         this.addRenderableWidget((new NeonButton(this.left + this.panelW - 8 - (2 - j) * i - (1 - j) * 4, this.top + 4, i, 14, Component.translatable("dj_nightclub.config.scope." + modconfigscreen$scope.name().toLowerCase(Locale.ROOT)), k, () -> {
            this.switchTab(ModConfigScreen.Tab.of(modconfigscreen$scope).get(0));
         })).toggled(() -> {
            return this.tab.scope == modconfigscreen$scope;
         }).tooltip(Component.translatable("dj_nightclub.config.scope." + modconfigscreen$scope.name().toLowerCase(Locale.ROOT) + ".tooltip")));
      }

      List<ModConfigScreen.Tab> list = ModConfigScreen.Tab.of(this.tab.scope);
      int j1 = Math.min(96, (this.panelW - 16 - (list.size() - 1) * 3) / list.size());

      for(int k1 = 0; k1 < list.size(); ++k1) {
         ModConfigScreen.Tab modconfigscreen$tab = list.get(k1);
         this.addRenderableWidget((new NeonButton(this.left + 8 + k1 * (j1 + 3), this.top + 26, j1, 14, Component.translatable(modconfigscreen$tab.key()), modconfigscreen$tab.color, () -> {
            this.switchTab(modconfigscreen$tab);
         })).toggled(() -> {
            return this.tab == modconfigscreen$tab;
         }).tooltip(Component.translatable(modconfigscreen$tab.key() + ".tooltip")));
      }

      this.addRenderableWidget(new NeonButton(this.left + this.panelW - 8 - 60, this.top + this.panelH - 22, 60, 16, Component.translatable("gui.done"), -8585392, this::onClose));
      int l1 = Math.max(110, this.font.width(I18n.get("dj_nightclub.config.reset_confirm", new Object[0])) + 14);
      this.addRenderableWidget((new NeonButton(this.left + 8, this.top + this.panelH - 22, l1, 16, () -> {
         return Component.translatable(System.currentTimeMillis() < this.confirmUntil ? "dj_nightclub.config.reset_confirm" : "dj_nightclub.config.reset_all");
      }, () -> {
         return System.currentTimeMillis() < this.confirmUntil ? -49072 : -26082;
      }, this::resetAll)).tooltip(Component.translatable(this.serverScope() ? "dj_nightclub.config.reset_all.server_tooltip" : "dj_nightclub.config.reset_all.tooltip")));
      if (!this.serverScope()) {
         long i2 = cacheSize();
         int k2 = this.panelW - 16 - l1 - 6 - 60 - 6;
         String s = I18n.get("dj_nightclub.midi.settings_button", new Object[0]);
         String s1 = I18n.get("dj_nightclub.config.cache_clear", new Object[]{formatMb(i2)});
         boolean flag = this.font.width(s) + 14 + 6 + Math.max(this.font.width(s1), this.font.width(I18n.get("dj_nightclub.config.cache_confirm", new Object[0]))) + 14 > k2;
         String s2 = flag ? "dj_nightclub.midi.settings_button_short" : "dj_nightclub.midi.settings_button";
         String s3 = flag ? "dj_nightclub.config.cache_clear_short" : "dj_nightclub.config.cache_clear";
         String s4 = flag ? "dj_nightclub.config.cache_confirm_short" : "dj_nightclub.config.cache_confirm";
         int l = this.font.width(I18n.get(s2, new Object[0])) + 14;
         int i1 = Math.max(this.font.width(I18n.get(s3, new Object[]{formatMb(i2)})), this.font.width(I18n.get(s4, new Object[0]))) + 14;
         this.addRenderableWidget((new NeonButton(this.left + 8 + l1 + 6, this.top + this.panelH - 22, l, 16, () -> {
            return Component.translatable(s2);
         }, () -> {
            return MidiDevices.isOpen() ? -8585392 : -55096;
         }, () -> {
            this.minecraft.setScreen(new MidiScreen(this));
         })).tooltip(Component.translatable("dj_nightclub.midi.button.tooltip")));
         this.addRenderableWidget((new NeonButton(this.left + 8 + l1 + 6 + l + 6, this.top + this.panelH - 22, i1, 16, () -> {
            return System.currentTimeMillis() < this.cacheConfirmUntil ? Component.translatable(s4) : Component.translatable(s3, new Object[]{formatMb(i2)});
         }, () -> {
            return System.currentTimeMillis() < this.cacheConfirmUntil ? -49072 : -26082;
         }, this::clearCache)).tooltip(Component.translatable("dj_nightclub.config.cache_clear.tooltip")));
      }

      this.controls.clear();
      List<ConfigEntries.Entry> list1 = this.entries();
      int j2 = this.controlW();
      int l2 = this.left + this.panelW - 8 - 6 - j2;

      for(int i3 = 0; i3 < this.visibleRows() && this.scroll + i3 < list1.size(); ++i3) {
         ConfigEntries.Entry configentries$entry = list1.get(this.scroll + i3);
         int j3 = this.listTop + i3 * 30 + 7;
         AbstractWidget abstractwidget = this.control(configentries$entry, l2, j3, j2);
         String s5 = description(configentries$entry);
         if (!s5.isEmpty()) {
            abstractwidget.setTooltip(Tooltip.create(Component.literal(s5)));
         }

         this.addRenderableWidget(abstractwidget);
         this.controls.put(configentries$entry.path(), abstractwidget);
         NeonButton neonbutton = new NeonButton(l2 - 4 - 14, j3 + 1, 14, 13, Component.literal("\u21ba"), -7695450, () -> {
            resetEntry(configentries$entry);
            this.rebuildWidgets();
         });
         neonbutton.active = !isDefault(configentries$entry);
         neonbutton.setTooltip(Tooltip.create(Component.translatable("dj_nightclub.config.reset_one", new Object[]{format(configentries$entry)})));
         this.addRenderableWidget(neonbutton);
      }

   }

   private static boolean isDefault(ConfigEntries.Entry e) {
      Object object = e.value().get();
      Object object1 = e.def();
      if (object instanceof Number number) {
         if (object1 instanceof Number number1) {
            return Math.abs(number.doubleValue() - number1.doubleValue()) < 1.0E-9D;
         }
      }

      if (object instanceof List<?> list1) {
         if (object1 instanceof List<?> list) {
            return list1.equals(list);
         }
      }

      return Objects.equals(object, object1);
   }

   @SuppressWarnings({"unchecked", "rawtypes"})
   private static void resetEntry(ConfigEntries.Entry e) {
      Object object = e.def();
      if (object instanceof List<?> list) {
         object = List.copyOf(list);
      }

      ((ConfigValue)e.value()).set(object);
      e.value().save();
   }

   private void resetAll() {
      long i = System.currentTimeMillis();
      if (i >= this.confirmUntil) {
         this.confirmUntil = i + 4000L;
      } else {
         this.confirmUntil = 0L;
         int j = 0;

         for(ModConfigScreen.Tab modconfigscreen$tab : ModConfigScreen.Tab.of(this.tab.scope)) {
            for(ConfigEntries.Entry configentries$entry : modconfigscreen$tab.entries()) {
               if (!isDefault(configentries$entry)) {
                  resetEntry(configentries$entry);
                  ++j;
               }
            }
         }

         this.notice = Component.translatable("dj_nightclub.config.reset_done", new Object[]{j});
         this.noticeUntil = i + 4000L;
         this.rebuildWidgets();
      }
   }

   private static String format(ConfigEntries.Entry e) {
      Object object = e.def();
      if (object instanceof Boolean obool) {
         return I18n.get(obool ? "options.on" : "options.off", new Object[0]);
      } else if (object instanceof List<?> list) {
         return list.isEmpty() ? "\u2014" : String.valueOf(list.size());
      } else if (object instanceof Number number) {
         return format(e, e.kind() == ConfigEntries.Kind.INT, number.doubleValue());
      } else {
         return String.valueOf(object);
      }
   }

   public boolean pressForTest(String path) {
      for(ModConfigScreen.Tab modconfigscreen$tab : ModConfigScreen.Tab.values()) {
         List<ConfigEntries.Entry> list = modconfigscreen$tab.entries();

         for(int i = 0; i < list.size(); ++i) {
            if (list.get(i).path().equals(path)) {
               this.tab = modconfigscreen$tab;
               this.scroll = i;
               this.rebuildWidgets();
               Object object = this.controls.get(path);
               if (object instanceof NeonButton) {
                  NeonButton neonbutton = (NeonButton)object;
                  neonbutton.onPress();
                  return true;
               }

               return false;
            }
         }
      }

      return false;
   }

   public void showTabForTest(boolean common) {
      this.switchTab(common ? ModConfigScreen.Tab.WORLD : ModConfigScreen.Tab.PERFORMANCE);
   }

   public void showTabForTest(String name) {
      this.switchTab(ModConfigScreen.Tab.valueOf(name));
   }

   private void switchTab(ModConfigScreen.Tab t) {
      this.tab = t;
      this.scroll = 0;
      this.confirmUntil = 0L;
      this.rebuildWidgets();
   }

   private static String key(ConfigEntries.Entry e) {
      return "dj_nightclub.config." + e.path();
   }

   private static String description(ConfigEntries.Entry e) {
      return I18n.exists(key(e) + ".tooltip") ? I18n.get(key(e) + ".tooltip", new Object[0]) : e.comment();
   }

   private static long cacheSize() {
      Path path = ModPaths.cache();
      if (!Files.isDirectory(path)) {
         return 0L;
      } else {
         try (Stream<Path> stream = Files.walk(path)) {
            return stream.filter((x$0) -> {
               return Files.isRegularFile(x$0);
            }).mapToLong((f) -> {
               try {
                  return Files.size(f);
               } catch (IOException ioexception1) {
                  return 0L;
               }
            }).sum();
         } catch (IOException ioexception) {
            return 0L;
         }
      }
   }

   private static String formatMb(long bytes) {
      return bytes < 1048576L ? Math.max(0L, bytes / 1024L) + " KB" : String.format(Locale.ROOT, "%.1f MB", (double)bytes / 1048576.0D);
   }

   private void clearCache() {
      if (System.currentTimeMillis() >= this.cacheConfirmUntil) {
         this.cacheConfirmUntil = System.currentTimeMillis() + 3000L;
      } else {
         this.cacheConfirmUntil = 0L;
         long i = cacheSize();
         VideoWaves.clear();
         Path path = ModPaths.cache();
         if (Files.isDirectory(path)) {
            try (Stream<Path> stream = Files.walk(path)) {
               stream.filter((x$0) -> {
                  return Files.isRegularFile(x$0);
               }).forEach((f) -> {
                  try {
                     Files.deleteIfExists(f);
                  } catch (IOException ioexception1) {
                  }

               });
            } catch (IOException ioexception) {
            }
         }

         long j = Math.max(0L, i - cacheSize());
         if (this.minecraft != null && this.minecraft.player != null) {
            this.minecraft.player.displayClientMessage(Component.translatable("dj_nightclub.config.cache_cleared", new Object[]{formatMb(j)}), true);
         }

         this.rebuildWidgets();
      }
   }

   @SuppressWarnings({"unchecked", "rawtypes"})
   private AbstractWidget control(ConfigEntries.Entry e, int x, int y, int w) {
      switch (e.kind()) {
         case BOOL:
            ConfigValue<Boolean> configvalue = (ConfigValue<Boolean>)e.value();
            return (new NeonButton(x, y, w, 15, () -> {
               return Component.translatable(configvalue.get() ? "options.on" : "options.off");
            }, () -> {
               return configvalue.get() ? -8585392 : -7695450;
            }, () -> {
               configvalue.set(!configvalue.get());
               configvalue.save();
               this.rebuildWidgets();
            })).toggled(configvalue::get);
         case INT:
         case DOUBLE:
            boolean flag = e.kind() == ConfigEntries.Kind.INT;
            double d0 = e.min();
            double d1 = e.max();
            if (e.path().endsWith("UiScale")) {
               d1 = Math.min(d1, e.path().endsWith("lightDeskUiScale") ? DJTableScreen.maxScale(500, 280) : (e.path().endsWith("pyroDeskUiScale") ? DJTableScreen.maxScale(480, 310) : DJTableScreen.maxScale()));
            }

            double d2 = d1;
            double d3 = flag ? 1.0D : (e.path().endsWith("UiScale") ? 0.5D : (d1 - d0 > 20.0D ? 1.0D : 0.1D));
            DoubleSupplier doublesupplier = () -> {
               return ((Number)e.value().get()).doubleValue();
            };
            return new NeonSlider(x, y, w, 15, "", this.tab.color, () -> {
               return Mth.clamp((doublesupplier.getAsDouble() - d0) / (d2 - d0), 0.0D, 1.0D);
            }, (t) -> {
               set(e, flag, (double)Math.round((d0 + t * (d2 - d0)) / d3) * d3);
            }, () -> {
               e.value().save();
               this.rebuildWidgets();
            }, (t) -> {
               return format(e, flag, (double)Math.round((d0 + t * (d2 - d0)) / d3) * d3);
            });
         default:
            ConfigValue<List<? extends String>> configvalue1 = (ConfigValue<List<? extends String>>)e.value();
            return new NeonButton(x, y, w, 15, () -> {
               return Component.translatable("dj_nightclub.config.list_clear", new Object[]{configvalue1.get().size()});
            }, () -> {
               return configvalue1.get().isEmpty() ? -7695450 : -26082;
            }, () -> {
               configvalue1.set(List.of());
               configvalue1.save();
               this.rebuildWidgets();
            });
      }
   }

   @SuppressWarnings({"unchecked", "rawtypes"})
   private static void set(ConfigEntries.Entry e, boolean integer, double value) {
      value = Mth.clamp(value, e.min(), e.max());
      if (integer) {
         ((ConfigValue)e.value()).set((int)Math.round(value));
      } else {
         ((ConfigValue)e.value()).set((double)Math.round(value * 100.0D) / 100.0D);
      }

   }

   private static String format(ConfigEntries.Entry e, boolean integer, double value) {
      if (e.path().endsWith("UiScale") && value <= 0.0D) {
         return I18n.get("dj_nightclub.gui.ui_size.auto", new Object[0]);
      } else if (integer) {
         String s = key(e) + ".value." + (int)Math.round(value);
         return I18n.exists(s) ? I18n.get(s, new Object[0]) : String.valueOf((int)Math.round(value));
      } else {
         return value == Math.floor(value) ? String.valueOf((int)value) : String.format("%.1f", value);
      }
   }

   @Override
   public boolean mouseScrolled(double mouseX, double mouseY, double scrollY) {
      int i = this.scroll;
      this.scroll = Mth.clamp(this.scroll - (int)Math.signum(scrollY), 0, Math.max(0, this.entries().size() - this.visibleRows()));
      if (this.scroll != i) {
         this.rebuildWidgets();
      }

      return true;
   }

   public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      this.renderBackground(g);
      Theme.panel(g, this.left, this.top, this.panelW, this.panelH);
      g.drawString(this.font, this.title, this.left + 8, this.top + 7, -16718337, false);
      Theme.glowLine(g, this.left + 1, this.top + 21, this.left + this.panelW - 1, this.serverScope() ? -26082 : -16718337);
      String s = I18n.get(this.serverScope() ? "dj_nightclub.config.scope.server.about" : "dj_nightclub.config.scope.client.about", new Object[0]);
      g.drawString(this.font, this.font.plainSubstrByWidth(s, this.panelW - 16), this.left + 8, this.top + 45, -7695450, false);
      List<ConfigEntries.Entry> list = this.entries();
      int i = this.controlW();
      int j = this.panelW - 16 - 6 - i - 4 - 14 - 12;
      String s1 = this.serverScope() ? I18n.get("dj_nightclub.config.admin_badge", new Object[0]) : "";

      for(int k = 0; k < this.visibleRows() && this.scroll + k < list.size(); ++k) {
         ConfigEntries.Entry configentries$entry = list.get(this.scroll + k);
         int l = this.listTop + k * 30;
         g.fill(this.left + 4, l, this.left + this.panelW - 4, l + 30 - 2, k % 2 == 0 ? 318767103 : 150994943);
         boolean flag = !isDefault(configentries$entry);
         if (flag) {
            g.fill(this.left + 4, l, this.left + 6, l + 30 - 2, this.tab.color);
         }

         String s2 = I18n.exists(key(configentries$entry)) ? I18n.get(key(configentries$entry), new Object[0]) : configentries$entry.path();
         int i1 = j - (s1.isEmpty() ? 0 : this.font.width(s1) + 10);
         String s3 = this.font.plainSubstrByWidth(s2, i1);
         int j1 = this.left + 8 + 4;
         g.drawString(this.font, s3, j1, l + 5, flag ? -1 : -1512204, false);
         if (!s1.isEmpty()) {
            this.adminBadge(g, s1, j1 + this.font.width(s3) + 6, l + 3);
         }

         g.drawString(this.font, this.font.plainSubstrByWidth(description(configentries$entry), j), j1, l + 16, -7695450, false);
      }

      if (list.size() > this.visibleRows()) {
         int k1 = this.listBottom - this.listTop;
         int j2 = Math.max(10, k1 * this.visibleRows() / list.size());
         int k2 = this.listTop + (k1 - j2) * this.scroll / Math.max(1, list.size() - this.visibleRows());
         g.fill(this.left + this.panelW - 5, this.listTop, this.left + this.panelW - 3, this.listBottom, -15987438);
         g.fill(this.left + this.panelW - 5, k2, this.left + this.panelW - 3, k2 + j2, -11906456);
      }

      if (this.serverScope()) {
         int l1 = this.listBottom + 3;

         for(FormattedCharSequence formattedcharsequence : this.font.split(Component.translatable("dj_nightclub.config.common_note"), this.panelW - 16)) {
            if (l1 > this.top + this.panelH - 26) {
               break;
            }

            g.drawString(this.font, formattedcharsequence, this.left + 8, l1, -7695450, false);
            l1 += 10;
         }
      }

      long i2 = System.currentTimeMillis();
      int l2 = Math.max(110, this.font.width(I18n.get("dj_nightclub.config.reset_confirm", new Object[0])) + 14);
      int i3 = this.left + 8 + l2 + 8;
      int j3 = this.top + this.panelH - 18;
      if (i2 < this.confirmUntil) {
         g.drawString(this.font, this.font.plainSubstrByWidth(I18n.get("dj_nightclub.config.reset_question", new Object[0]), this.panelW - l2 - 90), i3, j3, -49072, false);
      } else if (i2 < this.noticeUntil) {
         g.drawString(this.font, this.font.plainSubstrByWidth(this.notice.getString(), this.panelW - l2 - 90), i3, j3, -8585392, false);
      }

      for(Renderable renderable : this.renderables) {
         renderable.render(g, mouseX, mouseY, partialTick);
      }

   }

   private void adminBadge(GuiGraphics g, String text, int x, int y) {
      int i = this.font.width(text) + 6;
      g.fill(x, y, x + i, y + 11, Theme.withAlpha(-26082, 48));
      g.renderOutline(x, y, i, 11, -26082);
      g.drawString(this.font, text, x + 3, y + 2, -26082, false);
   }

   public void onClose() {
      if (this.minecraft != null) {
         this.minecraft.setScreen(this.parent);
      }

   }

   static enum Scope {
      CLIENT,
      SERVER;
   }

   static enum Tab {
      PERFORMANCE(ModConfigScreen.Scope.CLIENT, -8585392, "lighting.beamQuality", "lighting.beams", "lighting.beamSegments", "performance.beamDistance", "performance.lightDistance", "lighting.rgbLighting", "lighting.maxLights", "lighting.screenSpaceShadows", "lighting.handheldLights", "performance.pyroParticles"),
      AUDIO(ModConfigScreen.Scope.CLIENT, -16718337, "audio.fullVolumeRadius", "audio.roomAcoustics", "audio.bufferMs"),
      LIGHTS(ModConfigScreen.Scope.CLIENT, -55096, "lighting.strength", "lighting.reduceFlashing"),
      INTERFACE(ModConfigScreen.Scope.CLIENT, -5226241, "interface.djTableUiScale", "interface.lightDeskUiScale", "interface.pyroDeskUiScale", "interface.coverArt", "links.enabled", "links.trustAllHosts", "links.trustedHosts", "links.allowPrivateAddresses", "links.maxDownloadMb", "links.cacheMb"),
      EXTRAS(ModConfigScreen.Scope.CLIENT, -7859),
      WORLD(ModConfigScreen.Scope.SERVER, -26082, "gameplay.controllerRange", "gameplay.whiteLight", "gameplay.flameDamage", "gameplay.interactDistance", "gameplay.maxBeamLength"),
      SOUND(ModConfigScreen.Scope.SERVER, -16718337);

      final ModConfigScreen.Scope scope;
      final int color;
      final List<String> paths;

      private Tab(ModConfigScreen.Scope scope, int color, String... paths) {
         this.scope = scope;
         this.color = color;
         this.paths = List.of(paths);
      }

      String key() {
         return "dj_nightclub.config.tab." + this.name().toLowerCase(Locale.ROOT);
      }

      static List<ModConfigScreen.Tab> of(ModConfigScreen.Scope scope) {
         return Arrays.stream(values()).filter((t) -> {
            return t.scope == scope;
         }).toList();
      }

      List<ConfigEntries.Entry> entries() {
         List<ConfigEntries.Entry> list = this.scope == ModConfigScreen.Scope.CLIENT ? ConfigEntries.client() : ConfigEntries.common();
         List<ConfigEntries.Entry> list1 = new ArrayList<>();
         if (this.paths.isEmpty()) {
            Set<String> set = new HashSet<>();

            for(ModConfigScreen.Tab modconfigscreen$tab : of(this.scope)) {
               set.addAll(modconfigscreen$tab.paths);
            }

            for(ConfigEntries.Entry configentries$entry1 : list) {
               if (!set.contains(configentries$entry1.path())) {
                  list1.add(configentries$entry1);
               }
            }

            return list1;
         } else {
            for(String s : this.paths) {
               for(ConfigEntries.Entry configentries$entry : list) {
                  if (configentries$entry.path().equals(s)) {
                     list1.add(configentries$entry);
                  }
               }
            }

            return list1;
         }
      }
   }
}
