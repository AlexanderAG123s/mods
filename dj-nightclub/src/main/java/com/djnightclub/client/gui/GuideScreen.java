package com.djnightclub.client.gui;

import com.djnightclub.DJNightclub;
import com.djnightclub.cocktail.Cocktail;
import com.djnightclub.registry.ModItems;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.ItemLike;

public class GuideScreen extends Screen {
   private static final List<GuideScreen.Category> CATEGORIES = List.of(new GuideScreen.Category("start", -5233014, () -> {
      return (Item)ModItems.RGB_LED.get();
   }, e("welcome", () -> {
      return (Item)ModItems.DJ_MANUAL.get();
   }), e("whats_new", () -> {
      return Items.NETHER_STAR;
   }), e("crafting", () -> {
      return (Item)ModItems.RGB_LED.get();
   }, "rgb_led"), e("first_party", () -> {
      return (Item)ModItems.DJ_TABLE.get();
   }), e("music_folder", () -> {
      return Items.JUKEBOX;
   }), e("demo", () -> {
      return (Item)ModItems.DISCO_BALL.get();
   }), e("manual", () -> {
      return (Item)ModItems.DJ_MANUAL.get();
   }, "dj_manual")), new GuideScreen.Category("dj_table", -16093542, () -> {
      return (Item)ModItems.DJ_TABLE.get();
   }, e("table", () -> {
      return (Item)ModItems.DJ_TABLE.get();
   }, "dj_table"), e("decks", () -> {
      return Items.MUSIC_DISC_CAT;
   }), e("mixer", () -> {
      return (Item)ModItems.DJ_TABLE.get();
   }), e("sync_loops", () -> {
      return Items.CLOCK;
   }), e("midi", () -> {
      return Items.COMPARATOR;
   }), e("pads", () -> {
      return Items.NOTE_BLOCK;
   }), e("library", () -> {
      return Items.BOOKSHELF;
   }), e("link", () -> {
      return Items.ENDER_EYE;
   }), e("session", () -> {
      return Items.PAPER;
   }), e("automix", () -> {
      return Items.REPEATER;
   }), e("playlists", () -> {
      return Items.WRITABLE_BOOK;
   }), e("recording", () -> {
      return Items.MUSIC_DISC_13;
   }), e("sharing", () -> {
      return Items.ENDER_PEARL;
   }), e("speakers", () -> {
      return (Item)ModItems.SPEAKER.get();
   }, "speaker", "subwoofer", "audio_cable")), new GuideScreen.Category("lights", -13730510, () -> {
      return (Item)ModItems.DISCO_SPOTLIGHT.get();
   }, e("configuring", () -> {
      return (Item)ModItems.LIGHT_PANEL.get();
   }), e("color_modes", () -> {
      return (Item)ModItems.RGB_LAMP.get();
   }), e("spotlight", () -> {
      return (Item)ModItems.DISCO_SPOTLIGHT.get();
   }, "disco_spotlight"), e("laser", () -> {
      return (Item)ModItems.LASER.get();
   }, "laser"), e("lamp", () -> {
      return (Item)ModItems.RGB_LAMP.get();
   }, "rgb_lamp", "rgb_torch"), e("panel", () -> {
      return (Item)ModItems.LIGHT_PANEL.get();
   }, "light_panel"), e("floor_pad", () -> {
      return (Item)ModItems.FLOOR_PAD.get();
   }, "floor_pad"), e("disco_ball", () -> {
      return (Item)ModItems.DISCO_BALL.get();
   }, "disco_ball"), e("strobe", () -> {
      return (Item)ModItems.STROBE.get();
   }, "strobe"), e("led_bar", () -> {
      return (Item)ModItems.LED_BAR.get();
   }, "led_bar"), e("led_screen", () -> {
      return (Item)ModItems.LED_SCREEN.get();
   }, "led_screen"), e("video_screen", () -> {
      return (Item)ModItems.VIDEO_SCREEN.get();
   }, "video_screen"), e("neon_sign", () -> {
      return (Item)ModItems.NEON_SIGN.get();
   }, "neon_sign"), e("glow_stick", () -> {
      return (Item)ModItems.GLOW_STICK.get();
   }, "glow_stick_magenta"), e("wash", () -> {
      return (Item)ModItems.WASH_LIGHT.get();
   }, "wash_light"), e("remote", () -> {
      return (Item)ModItems.LIGHT_REMOTE.get();
   }, "light_remote")), new GuideScreen.Category("lighting_desk", -9823334, () -> {
      return (Item)ModItems.LIGHT_CONTROLLER.get();
   }, e("desk", () -> {
      return (Item)ModItems.LIGHT_CONTROLLER.get();
   }, "light_controller"), e("scenes", () -> {
      return Items.GLOWSTONE_DUST;
   }), e("type_tabs", () -> {
      return (Item)ModItems.DISCO_SPOTLIGHT.get();
   }), e("presets", () -> {
      return Items.WRITABLE_BOOK;
   }), e("sequencer", () -> {
      return Items.REPEATER;
   }), e("show", () -> {
      return Items.FIREWORK_ROCKET;
   }), e("sync", () -> {
      return (Item)ModItems.FLOOR_PAD.get();
   })), new GuideScreen.Category("pyro", -2927616, () -> {
      return (Item)ModItems.FLAME_MACHINE.get();
   }, e("desk", () -> {
      return (Item)ModItems.PYRO_CONTROLLER.get();
   }, "pyro_controller"), e("pyro_presets", () -> {
      return Items.WRITABLE_BOOK;
   }), e("smoke", () -> {
      return (Item)ModItems.SMOKE_MACHINE.get();
   }, "smoke_machine"), e("flame", () -> {
      return (Item)ModItems.FLAME_MACHINE.get();
   }, "flame_machine"), e("confetti", () -> {
      return (Item)ModItems.CONFETTI_MACHINE.get();
   }, "confetti_machine"), e("sparks", () -> {
      return (Item)ModItems.SPARK_MACHINE.get();
   }, "spark_machine"), e("streamers", () -> {
      return (Item)ModItems.STREAMER_CANNON.get();
   }, "streamer_cannon"), e("bubbles", () -> {
      return (Item)ModItems.BUBBLE_MACHINE.get();
   }, "bubble_machine"), e("foam", () -> {
      return (Item)ModItems.FOAM_CANNON.get();
   }, "foam_cannon"), e("co2", () -> {
      return (Item)ModItems.CO2_JET.get();
   }, "co2_jet"), e("fireworks", () -> {
      return (Item)ModItems.FIREWORK_LAUNCHER.get();
   }, "firework_launcher")), new GuideScreen.Category("decor", -10665929, () -> {
      return (Item)ModItems.TRUSS.get();
   }, e("truss", () -> {
      return (Item)ModItems.TRUSS.get();
   }, "truss"), e("tiles", () -> {
      return (Item)ModItems.DISCO_TILE.get();
   }, "disco_tile", "disco_tile_checker"), e("stage", () -> {
      return (Item)ModItems.STAGE.get();
   }, "stage", "stage_block"), e("bar", () -> {
      return (Item)ModItems.BAR_COUNTER.get();
   }, "bar_counter", "bar_stool"), e("cocktails", () -> {
      return (Item)ModItems.BLAZE_RUM.get();
   }, "cocktail_shaker"), e("vip", () -> {
      return (Item)ModItems.VIP_GATE.get();
   }, "vip_post", "vip_gate"), e("acoustic", () -> {
      return (Item)ModItems.ACOUSTIC_DOOR.get();
   }, "acoustic_panel", "acoustic_door", "acoustic_panel_slab", "acoustic_panel_stairs"), e("dj_booth", () -> {
      return (Item)ModItems.DJ_BOOTH.get();
   }, "dj_booth", "dj_booth_slab"), e("nightclub_blocks", () -> {
      return (Item)ModItems.POLISHED_NIGHTCLUB.get();
   }, "polished_nightclub", "polished_nightclub_bricks", "polished_nightclub_stairs", "polished_nightclub_slab", "polished_nightclub_wall"), e("ventilation", () -> {
      return (Item)ModItems.VENTILATION_DUCT.get();
   }, "ventilation_duct", "ventilation_duct_grille", "wall_fan")), new GuideScreen.Category("extras", -16743537, () -> {
      return (Item)ModItems.HEADPHONES.get();
   }, e("beat_sensor", () -> {
      return (Item)ModItems.BEAT_SENSOR.get();
   }, "beat_sensor"), e("headphones", () -> {
      return (Item)ModItems.HEADPHONES.get();
   }, "headphones_white"), e("villagers", () -> {
      return Items.EMERALD;
   }), e("screen_shake", () -> {
      return Items.SPYGLASS;
   }), e("settings", () -> {
      return Items.COMPARATOR;
   })));
   private static final int PAGE_L = -2231041;
   private static final int PAGE_R = -6414;
   private static final int INK = -14802384;
   private static final int INK_DIM = -10854284;
   private static final int INK_STRONG = -16052970;
   private static final int COVER = -15855852;
   private static final int PINK = -55096;
   private static final int CYAN = -16718337;
   private static final ResourceLocation EMBLEM = DJNightclub.id("textures/item/dj_manual.png");
   private static final int LINE = 10;
   private static final int PARA_GAP = 5;
   private static GuideScreen.Category category;
   private static GuideScreen.Entry entry;
   private static int page;
   private int bookW = 312;
   private int bookH = 196;
   private int left;
   private int top;
   private final List<GuideScreen.Hover> hovers = new ArrayList<>();
   private final List<GuideScreen.Hit> hits = new ArrayList<>();

   private static GuideScreen.Entry e(String id, Supplier<? extends Item> icon, String... recipes) {
      return new GuideScreen.Entry(id, icon, recipes);
   }

   public GuideScreen() {
      super(Component.translatable("item.dj_nightclub.dj_manual"));
   }

   private int pageW() {
      return this.bookW / 2 - 28;
   }

   private int pageX(boolean right) {
      return right ? this.left + this.bookW / 2 + 14 : this.left + 14;
   }

   private int contentTop() {
      return this.top + 13;
   }

   private int contentBottom() {
      return this.top + this.bookH - 23;
   }

   protected void init() {
      this.bookW = Mth.clamp(this.width - 40 & -2, 312, 440);
      this.bookH = Mth.clamp(this.height - 52, 190, 270);
      this.left = (this.width - this.bookW) / 2;
      this.top = (this.height - this.bookH) / 2 + 6;
      int i = this.pageX(true);
      this.addBreadcrumb();
      if (category == null) {
         int j = CATEGORIES.size();
         int k = Math.min(24, (this.contentBottom() + 10 - (this.contentTop() + 18)) / j);

         for(int l = 0; l < j; ++l) {
            GuideScreen.Category guidescreen$category = CATEGORIES.get(l);
            this.addRenderableWidget((new GuideScreen.BookButton(i, this.contentTop() + 18 + l * k, this.pageW(), k - 2, Component.translatable("dj_nightclub.guide.cat." + guidescreen$category.id()), () -> {
               category = guidescreen$category;
               page = 0;
               this.rebuildWidgets();
            })).icon(new ItemStack((ItemLike)guidescreen$category.icon().get())).accent(guidescreen$category.color()).note(String.valueOf(guidescreen$category.entries().length)));
         }
      } else if (entry == null) {
         GuideScreen.Entry[] aguidescreen$entry = category.entries();
         int k2 = this.leftListRows();
         int l2 = this.rightListRows();
         int i3 = k2 + l2;
         int i1 = page * i3;

         for(int j1 = i1; j1 < Math.min(aguidescreen$entry.length, i1 + i3); ++j1) {
            GuideScreen.Entry guidescreen$entry = aguidescreen$entry[j1];
            int k1 = j1 - i1;
            boolean flag = k1 >= k2;
            int l1 = flag ? k1 - k2 : k1;
            int i2 = flag ? this.contentTop() + 18 + l1 * 19 : this.listTopLeft() + l1 * 19;
            this.addRenderableWidget((new GuideScreen.BookButton(this.pageX(flag), i2, this.pageW(), 17, Component.translatable(key(category, guidescreen$entry)), () -> {
               entry = guidescreen$entry;
               page = 0;
               this.rebuildWidgets();
            })).icon(new ItemStack((ItemLike)guidescreen$entry.icon().get())).accent(category.color()));
         }

         this.addPageArrows((aguidescreen$entry.length + i3 - 1) / i3);
         if (page == 0) {
            this.corner(false, Component.translatable("dj_nightclub.guide.back_left"), Component.translatable("dj_nightclub.guide.back_home"), () -> {
               this.go((GuideScreen.Category)null, (GuideScreen.Entry)null);
            });
         }
      } else {
         int j2 = (this.pages().size() + 1) / 2;
         this.addPageArrows(j2);
         GuideScreen.Entry guidescreen$entry1 = this.nextEntry();
         if (guidescreen$entry1 != null && page >= j2 - 1) {
            this.corner(true, Component.translatable("dj_nightclub.guide.next_page"), Component.translatable("dj_nightclub.guide.next_topic", new Object[]{Component.translatable(key(category, guidescreen$entry1))}), () -> {
               this.go(category, guidescreen$entry1);
            });
         } else if (guidescreen$entry1 == null && page >= j2 - 1) {
            GuideScreen.Category guidescreen$category1 = category;
            this.corner(true, Component.translatable("dj_nightclub.guide.back_right"), Component.translatable("dj_nightclub.guide.back_to", new Object[]{Component.translatable("dj_nightclub.guide.cat." + guidescreen$category1.id())}), () -> {
               this.go(guidescreen$category1, (GuideScreen.Entry)null);
            });
         }

         if (page == 0) {
            GuideScreen.Entry guidescreen$entry2 = this.prevEntry();
            GuideScreen.Category guidescreen$category2 = category;
            if (guidescreen$entry2 != null) {
               this.corner(false, Component.translatable("dj_nightclub.guide.prev_page"), Component.translatable("dj_nightclub.guide.prev_topic", new Object[]{Component.translatable(key(guidescreen$category2, guidescreen$entry2))}), () -> {
                  this.go(guidescreen$category2, guidescreen$entry2);
               });
            } else {
               this.corner(false, Component.translatable("dj_nightclub.guide.back_left"), Component.translatable("dj_nightclub.guide.back_to", new Object[]{Component.translatable("dj_nightclub.guide.cat." + guidescreen$category2.id())}), () -> {
                  this.go(guidescreen$category2, (GuideScreen.Entry)null);
               });
            }
         }
      }

   }

   private void corner(boolean right, Component label, Component tooltip, Runnable action) {
      int i = this.font.width(label) + 8;
      int j = right ? this.pageX(true) + this.pageW() - i + 2 : this.pageX(false) - 2;
      GuideScreen.BookButton guidescreen$bookbutton = (GuideScreen.BookButton)this.addRenderableWidget(new GuideScreen.BookButton(j, this.top + this.bookH - 17, i, 12, label, action));
      guidescreen$bookbutton.setTooltip(Tooltip.create(tooltip));
   }

   private void addPageArrows(int spreads) {
      int i = this.top + this.bookH - 17;
      if (page > 0) {
         Component component = Component.translatable("dj_nightclub.guide.prev_page");
         this.addRenderableWidget(new GuideScreen.BookButton(this.pageX(false) - 2, i, this.font.width(component) + 8, 12, component, () -> {
            --page;
            this.rebuildWidgets();
         }));
      }

      if (page < spreads - 1) {
         Component component1 = Component.translatable("dj_nightclub.guide.next_page");
         int j = this.font.width(component1) + 8;
         this.addRenderableWidget(new GuideScreen.BookButton(this.pageX(true) + this.pageW() - j + 2, i, j, 12, component1, () -> {
            ++page;
            this.rebuildWidgets();
         }));
      }

   }

   private void addBreadcrumb() {
      int i = this.left - 6;
      int j = this.top - 20;
      List<Component> list = new ArrayList();
      List<Runnable> list1 = new ArrayList<>();
      list.add(Component.translatable("dj_nightclub.guide.home_crumb"));
      list1.add(() -> {
         this.go((GuideScreen.Category)null, (GuideScreen.Entry)null);
      });
      if (category != null) {
         GuideScreen.Category guidescreen$category = category;
         list.add(Component.translatable("dj_nightclub.guide.cat." + guidescreen$category.id()));
         list1.add(() -> {
            this.go(guidescreen$category, (GuideScreen.Entry)null);
         });
      }

      if (entry != null) {
         list.add(Component.translatable(key(category, entry)));
         list1.add((Runnable)null);
      }

      int j1 = this.left + this.bookW - 40;

      for(int k = 0; k < list.size(); ++k) {
         boolean flag = k == list.size() - 1;
         if (k > 0) {
            this.addRenderableWidget(new GuideScreen.CrumbButton(i, j, this.font.width(" \u203a ") + 2, Component.literal(" \u203a "), (Runnable)null, false, 0));
            i += this.font.width(" \u203a ") + 2;
         }

         int l = k == 0 ? -55096 : (category != null ? category.color() : -55096);
         String s = this.font.plainSubstrByWidth(((Component)list.get(k)).getString(), Math.max(20, j1 - i - 6));
         int i1 = this.font.width(s) + 6;
         this.addRenderableWidget(new GuideScreen.CrumbButton(i, j, i1, Component.literal(s), flag ? null : list1.get(k), flag, l));
         i += i1;
      }

   }

   private void go(GuideScreen.Category c, GuideScreen.Entry e) {
      category = c;
      entry = e;
      page = 0;
      this.rebuildWidgets();
   }

   private boolean up() {
      if (entry != null) {
         this.go(category, (GuideScreen.Entry)null);
      } else {
         if (category == null) {
            return false;
         }

         this.go((GuideScreen.Category)null, (GuideScreen.Entry)null);
      }

      return true;
   }

   private List<FormattedCharSequence> categoryDesc() {
      return this.font.split(styled(I18n.get("dj_nightclub.guide.cat." + category.id() + ".desc", new Object[0]), -14802384), this.pageW());
   }

   private int listTopLeft() {
      return this.contentTop() + 26 + this.categoryDesc().size() * 10 + 8;
   }

   private int leftListRows() {
      return Math.max(0, (this.contentBottom() - this.listTopLeft()) / 19);
   }

   private int rightListRows() {
      return Math.max(1, (this.contentBottom() + 4 - (this.contentTop() + 18)) / 19);
   }

   private static String key(GuideScreen.Category c, GuideScreen.Entry e) {
      return "dj_nightclub.guide." + c.id() + "." + e.id();
   }

   private static MutableComponent styled(String text, int color) {
      MutableComponent mutablecomponent = Component.empty();
      boolean flag = false;

      for(String s : text.split("\\*\\*", -1)) {
         if (!s.isEmpty()) {
            mutablecomponent.append(Component.literal(s).withStyle(Style.EMPTY.withColor(flag ? -16052970 : color).withBold(flag)));
         }

         flag = !flag;
      }

      return mutablecomponent;
   }

   public static String plain(String text) {
      StringBuilder stringbuilder = new StringBuilder();

      for(String s : text.split("\n", -1)) {
         String s1 = s;
         if (!s.startsWith("[items:")) {
            if (s.startsWith("# ")) {
               s1 = s.substring(2).toUpperCase(Locale.ROOT);
            } else if (s.startsWith("- ")) {
               s1 = "\u2022 " + s.substring(2);
            } else if (s.startsWith("> ")) {
               s1 = s.substring(2);
            }

            stringbuilder.append(s1.replace("**", "")).append('\n');
         }
      }

      return stringbuilder.toString().replaceAll("\n{3,}", "\n\n").trim();
   }

   public static Component plainInfo(String key) {
      return Component.literal(plain(I18n.get(key, new Object[0])));
   }

   private GuideScreen.Block textLine(final FormattedCharSequence line, final int indent, final int para) {
      return new GuideScreen.Block() {
         public int height() {
            return 10;
         }

         public int para() {
            return para;
         }

         public void render(GuiGraphics g, int x, int y, int mx, int my) {
            g.drawString(GuideScreen.this.font, line, x + indent, y, -14802384, false);
         }
      };
   }

   private GuideScreen.Block gap(final int h) {
      return new GuideScreen.Block() {
         public int height() {
            return h;
         }

         public boolean isGap() {
            return true;
         }

         public void render(GuiGraphics g, int x, int y, int mx, int my) {
         }
      };
   }

   private List<GuideScreen.Block> parse(String text, final int color) {
      List<GuideScreen.Block> list = new ArrayList<>();
      boolean flag = true;
      int i = 0;

      for(String s : text.split("\n", -1)) {
         String s1 = s.strip();
         final int j = i++;
         if (s1.isEmpty()) {
            if (!flag) {
               list.add(this.gap(5));
            }

            flag = true;
         } else {
            flag = false;
            if (s1.startsWith("# ")) {
               final String s3 = s1.substring(2);
               if (!list.isEmpty() && !list.get(list.size() - 1).isGap()) {
                  list.add(this.gap(5));
               }

               list.add(new GuideScreen.Block() {
                  public int height() {
                     return 15;
                  }

                  public boolean keepWithNext() {
                     return true;
                  }

                  public void render(GuiGraphics g, int x, int y, int mx, int my) {
                     g.fill(x, y + 1, x + 3, y + 9, color);
                     g.drawString(GuideScreen.this.font, Component.literal(s3).withStyle(Style.EMPTY.withBold(true)), x + 6, y + 1, color, false);
                     g.fill(x, y + 11, x + GuideScreen.this.pageW(), y + 12, color & 16777215 | 1342177280);
                  }
               });
            } else if (s1.startsWith("- ")) {
               List<FormattedCharSequence> list3 = this.font.split(styled(s1.substring(2), -14802384), this.pageW() - 9);

               for(int k = 0; k < list3.size(); ++k) {
                  final FormattedCharSequence formattedcharsequence1 = (FormattedCharSequence)list3.get(k);
                  final boolean flag1 = k == 0;
                  list.add(new GuideScreen.Block() {
                     public int height() {
                        return 10;
                     }

                     public int para() {
                        return j;
                     }

                     public void render(GuiGraphics g, int x, int y, int mx, int my) {
                        if (flag1) {
                           g.fill(x + 2, y + 3, x + 5, y + 6, color);
                        }

                        g.drawString(GuideScreen.this.font, formattedcharsequence1, x + 9, y, -14802384, false);
                     }
                  });
               }
            } else if (s1.startsWith("> ")) {
               final List<FormattedCharSequence> list2 = this.font.split(styled(s1.substring(2), -14802384), this.pageW() - 12);
               list.add(new GuideScreen.Block() {
                  public int height() {
                     return list2.size() * 10 + 8;
                  }

                  public void render(GuiGraphics g, int x, int y, int mx, int my) {
                     int l = list2.size() * 10 + 4;
                     g.fill(x, y + 1, x + GuideScreen.this.pageW(), y + 1 + l, color & 16777215 | 570425344);
                     g.fill(x, y + 1, x + 2, y + 1 + l, color);

                     for(int i1 = 0; i1 < list2.size(); ++i1) {
                        g.drawString(GuideScreen.this.font, (FormattedCharSequence)list2.get(i1), x + 7, y + 3 + i1 * 10, -14802384, false);
                     }

                  }
               });
            } else if (s1.startsWith("[items:") && s1.endsWith("]")) {
               List<ItemStack> list1 = new ArrayList();

               for(String s2 : s1.substring(7, s1.length() - 1).split(",")) {
                  BuiltInRegistries.ITEM.getOptional(DJNightclub.id(s2.strip())).ifPresent((item) -> {
                     list1.add(new ItemStack(item));
                  });
               }

               if (!list1.isEmpty()) {
                  list.add(this.itemsBlock(list1));
               }
            } else {
               for(FormattedCharSequence formattedcharsequence : this.font.split(styled(s1, -14802384), this.pageW())) {
                  list.add(this.textLine(formattedcharsequence, 0, j));
               }
            }
         }
      }

      while(!list.isEmpty() && list.get(list.size() - 1).isGap()) {
         list.remove(list.size() - 1);
      }

      return list;
   }

   private GuideScreen.Block itemsBlock(final List<ItemStack> stacks) {
      return new GuideScreen.Block() {
         public int height() {
            return 28;
         }

         public void render(GuiGraphics g, int x, int y, int mx, int my) {
            int i = stacks.size();
            int j = Math.min(26, GuideScreen.this.pageW() / i);
            int k = x + (GuideScreen.this.pageW() - i * j) / 2;

            for(int l = 0; l < i; ++l) {
               int i1 = k + l * j + (j - 24) / 2;
               g.fill(i1, y + 2, i1 + 24, y + 26, 570425344);
               g.pose().pushPose();
               g.pose().translate((float)(i1 + 2), (float)(y + 4), 0.0F);
               g.pose().scale(1.25F, 1.25F, 1.0F);
               g.renderItem((ItemStack)stacks.get(l), 0, 0);
               g.pose().popPose();
               if (mx >= i1 && mx < i1 + 24 && my >= y + 2 && my < y + 26) {
                  GuideScreen.this.hovers.add(new GuideScreen.Hover(mx, my, (ItemStack)stacks.get(l)));
               }
            }

         }
      };
   }

   private List<List<GuideScreen.Block>> pages() {
      List<GuideScreen.Block> list = new ArrayList<>();
      Minecraft minecraft = Minecraft.getInstance();

      for(String s : entry.recipes()) {
         Recipe<?> recipeholder = minecraft.level == null ? null : minecraft.level.getRecipeManager().byKey(DJNightclub.id(s)).orElse(null);
         if (recipeholder != null) {
            list.add(new GuideScreen.RecipeBlock(recipeholder));
         }
      }

      if (!list.isEmpty()) {
         list.add(this.gap(6));
      }

      list.addAll(this.parse(I18n.get(key(category, entry) + ".text", new Object[0]), category.color()));
      List<List<GuideScreen.Block>> list2 = new ArrayList<>();
      List<GuideScreen.Block> list3 = new ArrayList<>();
      int j1 = this.contentBottom() - this.contentTop();
      int k1 = j1 - 26;
      int l1 = 0;

      for(int i = 0; i < list.size(); ++i) {
         GuideScreen.Block guidescreen$block = list.get(i);
         int j = guidescreen$block.height();
         if (guidescreen$block.keepWithNext() && i + 1 < list.size()) {
            j += list.get(i + 1).height();
         }

         if (l1 + j > k1 && !list3.isEmpty()) {
            List<GuideScreen.Block> list1 = new ArrayList<>();
            if (guidescreen$block.para() >= 0) {
               boolean flag = i + 1 >= list.size() || list.get(i + 1).para() != guidescreen$block.para();

               int k;
               for(k = 0; k < list3.size() && list3.get(list3.size() - 1 - k).para() == guidescreen$block.para(); ++k) {
               }

               int l = k == 1 ? 1 : (flag ? (k == 2 ? 2 : Math.min(1, k)) : 0);
               if (l >= list3.size()) {
                  l = 0;
               }

               for(int i1 = 0; i1 < l; ++i1) {
                  list1.add(0, list3.remove(list3.size() - 1));
               }
            }

            while(list3.size() > 1 && (list3.get(list3.size() - 1).keepWithNext() || list3.get(list3.size() - 1).isGap())) {
               GuideScreen.Block guidescreen$block1 = list3.remove(list3.size() - 1);
               if (!guidescreen$block1.isGap()) {
                  list1.add(0, guidescreen$block1);
               }
            }

            list2.add(list3);
            list3 = new ArrayList<>(list1);
            l1 = 0;

            for(GuideScreen.Block guidescreen$block2 : list1) {
               l1 += guidescreen$block2.height();
            }

            k1 = j1;
         }

         if (!list3.isEmpty() || !guidescreen$block.isGap() || list2.isEmpty()) {
            list3.add(guidescreen$block);
            l1 += guidescreen$block.height();
         }
      }

      while(!list3.isEmpty() && list3.get(list3.size() - 1).isGap()) {
         list3.remove(list3.size() - 1);
      }

      list2.add(list3);
      if (list2.size() > 1 && list3.size() == 1 && list3.get(0).height() == 10) {
         List<GuideScreen.Block> list4 = list2.get(list2.size() - 2);
         if (list4.size() > 3 && list4.get(list4.size() - 1).height() == 10) {
            list3.add(0, list4.remove(list4.size() - 1));
         }
      }

      return list2;
   }

   private GuideScreen.Entry prevEntry() {
      GuideScreen.Entry[] aguidescreen$entry = category.entries();

      for(int i = 1; i < aguidescreen$entry.length; ++i) {
         if (aguidescreen$entry[i] == entry) {
            return aguidescreen$entry[i - 1];
         }
      }

      return null;
   }

   private GuideScreen.Entry nextEntry() {
      GuideScreen.Entry[] aguidescreen$entry = category.entries();

      for(int i = 0; i < aguidescreen$entry.length - 1; ++i) {
         if (aguidescreen$entry[i] == entry) {
            return aguidescreen$entry[i + 1];
         }
      }

      return null;
   }

   public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      this.hovers.clear();
      this.hits.clear();
      this.renderBackground(g);
      int i = category == null ? -55096 : category.color();
      this.drawBook(g, i);
      int j = this.pageX(false);
      int k = this.pageX(true);
      int l = this.contentTop();
      if (category == null) {
         this.renderCover(g, j, k, l, mouseX, mouseY);
      } else if (entry == null) {
         g.renderItem(new ItemStack((ItemLike)category.icon().get()), j, l - 2);
         g.drawString(this.font, Component.translatable("dj_nightclub.guide.cat." + category.id()).withStyle(Style.EMPTY.withBold(true)), j + 20, l + 2, category.color(), false);
         g.fill(j, l + 17, j + this.pageW(), l + 18, category.color());
         List<FormattedCharSequence> list = this.categoryDesc();

         for(int i1 = 0; i1 < list.size(); ++i1) {
            g.drawString(this.font, (FormattedCharSequence)list.get(i1), j, l + 24 + i1 * 10, -14802384, false);
         }

         int l1 = this.leftListRows() + this.rightListRows();
         if (category.entries().length - page * l1 > this.leftListRows()) {
            this.header(g, Component.translatable("dj_nightclub.guide.topics"), k, l, category.color());
         }

         int j1 = (category.entries().length + l1 - 1) / l1;
         if (j1 > 1) {
            this.pageNumber(g, page + 1, j1);
         }
      } else {
         List<List<GuideScreen.Block>> list1 = this.pages();
         int i2 = page * 2;
         int j2 = i2 + 1;
         int k1 = l;
         if (i2 == 0) {
            g.renderItem(new ItemStack((ItemLike)entry.icon().get()), j, l - 2);
            g.drawString(this.font, this.font.plainSubstrByWidth(I18n.get(key(category, entry), new Object[0]), this.pageW() - 20), j + 20, l - 1, category.color(), false);
            g.drawString(this.font, this.font.plainSubstrByWidth(I18n.get("dj_nightclub.guide.cat." + category.id(), new Object[0]), this.pageW() - 20), j + 20, l + 8, -10854284, false);
            g.fill(j, l + 19, j + this.pageW(), l + 20, category.color());
            k1 = l + 26;
         }

         if (i2 < list1.size()) {
            this.drawBlocks(g, list1.get(i2), j, k1, mouseX, mouseY);
         }

         if (j2 < list1.size()) {
            this.drawBlocks(g, list1.get(j2), k, l, mouseX, mouseY);
         }

         if (list1.size() > 2) {
            this.pageNumber(g, page + 1, (list1.size() + 1) / 2);
         }
      }

      for(Renderable renderable : this.renderables) {
         renderable.render(g, mouseX, mouseY, partialTick);
      }

      for(GuideScreen.Hover guidescreen$hover : this.hovers) {
         g.renderTooltip(this.font, guidescreen$hover.stack(), guidescreen$hover.x(), guidescreen$hover.y());
      }

   }

   private void renderCover(GuiGraphics g, int lx, int rx, int ty, int mouseX, int mouseY) {
      g.pose().pushPose();
      g.pose().translate((float)lx + (float)this.pageW() / 2.0F - 16.0F, (float)ty, 0.0F);
      g.pose().scale(2.0F, 2.0F, 1.0F);
      g.blit(EMBLEM, 0, 0, 0.0F, (float)(this.frame() * 16), 16, 16, 16, 64);
      g.pose().popPose();
      Component component = Component.translatable("dj_nightclub.guide.title").withStyle(Style.EMPTY.withBold(true));
      g.drawString(this.font, component, lx + (this.pageW() - this.font.width(component)) / 2, ty + 37, -5233014, false);
      List<FormattedCharSequence> list = this.font.split(Component.translatable("dj_nightclub.guide.subtitle"), this.pageW());
      int i = ty + 49;

      for(FormattedCharSequence formattedcharsequence : list) {
         g.drawString(this.font, formattedcharsequence, lx + (this.pageW() - this.font.width(formattedcharsequence)) / 2, i, -10854284, false);
         i += 9;
      }

      int j = lx + this.pageW() / 2;
      g.fill(j - 40, i + 3, j, i + 4, -55096);
      g.fill(j, i + 3, j + 40, i + 4, -16718337);
      i += 10;

      for(GuideScreen.Block guidescreen$block : this.parse(I18n.get("dj_nightclub.guide.intro", new Object[0]), -5233014)) {
         if (i + guidescreen$block.height() > this.contentBottom()) {
            break;
         }

         guidescreen$block.render(g, lx, i, mouseX, mouseY);
         i += guidescreen$block.height();
      }

      this.header(g, Component.translatable("dj_nightclub.guide.categories"), rx, ty, -55096);
   }

   private int frame() {
      return (int)(System.currentTimeMillis() / 500L % 4L);
   }

   private void header(GuiGraphics g, Component text, int x, int y, int color) {
      g.drawString(this.font, text.copy().withStyle(Style.EMPTY.withBold(true)), x, y + 2, color, false);
      g.fill(x, y + 12, x + this.pageW(), y + 13, color);
   }

   private void pageNumber(GuiGraphics g, int n, int total) {
      String s = Component.translatable("dj_nightclub.guide.page", new Object[]{n, total}).getString();
      g.drawString(this.font, s, this.pageX(false) + this.pageW() / 2 + 20 - this.font.width(s) / 2, this.top + this.bookH - 15, -10854284, false);
   }

   private void drawBlocks(GuiGraphics g, List<GuideScreen.Block> blocks, int x, int y, int mx, int my) {
      for(GuideScreen.Block guidescreen$block : blocks) {
         guidescreen$block.render(g, x, y, mx, my);
         y += guidescreen$block.height();
      }

   }

   private void drawBook(GuiGraphics g, int accent) {
      int i = this.left;
      int j = this.top;
      int k = this.left + this.bookW;
      int l = this.top + this.bookH;
      int i1 = this.left + this.bookW / 2;
      g.fill(i - 8, j - 7, k + 8, l + 7, -15855852);
      g.fill(i - 8, j - 7, k + 8, j - 6, -55096);
      g.fill(i - 8, l + 6, k + 8, l + 7, -16718337);
      g.fill(i - 8, j - 7, i - 7, l + 7, -55096);
      g.fill(k + 7, j - 7, k + 8, l + 7, -16718337);

      for(int[] aint : new int[][]{{i - 5, j - 4}, {k + 3, j - 4}, {i - 5, l + 2}, {k + 3, l + 2}}) {
         g.fill(aint[0], aint[1], aint[0] + 2, aint[1] + 2, -12960438);
      }

      g.fill(i - 3, j + 2, i1, l + 3, -5318162);
      g.fill(i1, j + 2, k + 3, l + 3, -868904);
      g.fill(i - 2, j + 1, i1, l + 2, -3544327);
      g.fill(i1, j + 1, k + 2, l + 2, -404762);
      g.fill(i, j, i1 - 1, l, -2231041);
      g.fill(i1 + 1, j, k, l, -6414);
      g.fill(i1 - 1, j, i1 + 1, l, -12964027);

      for(int j1 = 1; j1 <= 7; ++j1) {
         int l1 = 38 - j1 * 5 << 24;
         g.fill(i1 - 1 - j1, j, i1 - j1, l, l1);
         g.fill(i1 + j1, j, i1 + 1 + j1, l, l1);
      }

      g.fill(i + 14, l - 21, i1 - 14, l - 20, 570425344);
      g.fill(i1 + 14, l - 21, k - 14, l - 20, 570425344);
      corner(g, i + 4, j + 4, 1, 1, -16718337);
      corner(g, k - 5, j + 4, -1, 1, -55096);
      corner(g, i + 4, l - 5, 1, -1, -16718337);
      corner(g, k - 5, l - 5, -1, -1, -55096);
      int k1 = k - 34;
      g.fill(k1, j - 10, k1 + 7, j, accent);
      g.fill(k1, l, k1 + 7, l + 16, accent);
      g.fill(k1 + 1, l, k1 + 2, l + 16, 1090519039);
      g.fill(k1, l + 16, k1 + 3, l + 19, accent);
      g.fill(k1 + 4, l + 16, k1 + 7, l + 19, accent);
   }

   private static void corner(GuiGraphics g, int x, int y, int dx, int dy, int color) {
      for(int i = 0; i < 6; ++i) {
         g.fill(x + i * dx, y, x + i * dx + 1, y + 1, color);
         g.fill(x, y + i * dy, x + 1, y + i * dy + 1, color);
      }

      g.fill(x + 2 * dx, y + 2 * dy, x + 2 * dx + 1, y + 2 * dy + 1, color);
   }

   public boolean mouseClicked(double mx, double my, int button) {
      for(GuideScreen.Hit guidescreen$hit : List.copyOf(this.hits)) {
         if (mx >= (double)guidescreen$hit.x0() && mx < (double)guidescreen$hit.x1() && my >= (double)guidescreen$hit.y0() && my < (double)guidescreen$hit.y1()) {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
            guidescreen$hit.action().run();
            return true;
         }
      }

      return super.mouseClicked(mx, my, button);
   }

   public boolean keyPressed(int key, int scan, int mods) {
      if (key == 259 && this.up()) {
         return true;
      } else {
         return (key == 263 || key == 262) && this.turn(key == 262 ? 1 : -1) ? true : super.keyPressed(key, scan, mods);
      }
   }

   private int spreads() {
      if (category == null) {
         return 1;
      } else if (entry == null) {
         int i = this.leftListRows() + this.rightListRows();
         return (category.entries().length + i - 1) / i;
      } else {
         return (this.pages().size() + 1) / 2;
      }
   }

   private boolean turn(int dir) {
      int i = page + dir;
      if (i >= 0 && i < this.spreads()) {
         page = i;
         this.rebuildWidgets();
         return true;
      } else {
         return false;
      }
   }

   public boolean mouseScrolled(double mx, double my, double sy) {
      if (category == null) {
         return super.mouseScrolled(mx, my, sy);
      } else {
         return this.turn(sy < 0.0D ? 1 : -1) ? true : super.mouseScrolled(mx, my, sy);
      }
   }

   public boolean isPauseScreen() {
      return false;
   }

   public void openForTest(String categoryId, String entryId, int pageIndex) {
      category = categoryId == null ? null : CATEGORIES.stream().filter((c) -> {
         return c.id().equals(categoryId);
      }).findFirst().orElse((GuideScreen.Category)null);
      entry = null;
      if (category != null && entryId != null) {
         for(GuideScreen.Entry guidescreen$entry : category.entries()) {
            if (guidescreen$entry.id().equals(entryId)) {
               entry = guidescreen$entry;
            }
         }
      }

      page = pageIndex;
      this.rebuildWidgets();
   }

   public List<String> layoutProblemsForTest() {
      List<String> list = new ArrayList<>();
      int i = this.pageW();
      BiConsumer<String, Integer> biconsumer = (k, max) -> {
         int j = this.font.width(Component.translatable(k));
         if (j > max) {
            list.add(k + ": " + j + " px > " + max);
         }

      };
      Consumer<String> consumer = (k) -> {
         for(String s : I18n.get(k, new Object[0]).split("\n")) {
            if (s.startsWith("[items:")) {
               for(String s2 : s.substring(7, s.length() - 1).split(",")) {
                  if (BuiltInRegistries.ITEM.getOptional(DJNightclub.id(s2.strip())).isEmpty()) {
                     list.add(k + ": no existe el objeto " + s2.strip());
                  }
               }
            } else {
               for(String s1 : s.replace("**", "").split("\\s+")) {
                  if (this.font.width(s1) > i - 12) {
                     list.add(k + ": palabra demasiado larga \u00ab" + s1 + "\u00bb");
                  }
               }
            }
         }

      };
      biconsumer.accept("dj_nightclub.guide.title", i);
      biconsumer.accept("dj_nightclub.guide.categories", i);
      biconsumer.accept("dj_nightclub.guide.topics", i);
      biconsumer.accept("dj_nightclub.guide.back", 52);
      biconsumer.accept("dj_nightclub.guide.home", 52);

      for(GuideScreen.Category guidescreen$category : CATEGORIES) {
         biconsumer.accept("dj_nightclub.guide.cat." + guidescreen$category.id(), i - 40);
         consumer.accept("dj_nightclub.guide.cat." + guidescreen$category.id() + ".desc");
         GuideScreen.Category guidescreen$category1 = category;
         category = guidescreen$category;
         if (this.leftListRows() < 1) {
            list.add("dj_nightclub.guide.cat." + guidescreen$category.id() + ".desc: no deja sitio para los temas");
         }

         category = guidescreen$category1;

         for(GuideScreen.Entry guidescreen$entry : guidescreen$category.entries()) {
            biconsumer.accept(key(guidescreen$category, guidescreen$entry), i - 26);
            consumer.accept(key(guidescreen$category, guidescreen$entry) + ".text");
         }
      }

      return list;
   }

   public List<Object[]> allSpreadsForTest() {
      List<Object[]> list = new ArrayList<>();
      list.add(new Object[]{null, null, 0});
      GuideScreen.Category guidescreen$category = category;
      GuideScreen.Entry guidescreen$entry = entry;

      for(GuideScreen.Category guidescreen$category1 : CATEGORIES) {
         category = guidescreen$category1;
         entry = null;
         int i = this.leftListRows() + this.rightListRows();

         for(int j = 0; j < (guidescreen$category1.entries().length + i - 1) / i; ++j) {
            list.add(new Object[]{guidescreen$category1.id(), null, j});
         }

         for(GuideScreen.Entry guidescreen$entry1 : guidescreen$category1.entries()) {
            entry = guidescreen$entry1;
            int k = (this.pages().size() + 1) / 2;

            for(int l = 0; l < k; ++l) {
               list.add(new Object[]{guidescreen$category1.id(), guidescreen$entry1.id(), l});
            }
         }
      }

      category = guidescreen$category;
      entry = guidescreen$entry;
      return list;
   }

   public static Map<Item, String> itemInfoKeys() {
      Map<Item, String> map = new LinkedHashMap<>();

      for(GuideScreen.Category guidescreen$category : CATEGORIES) {
         for(GuideScreen.Entry guidescreen$entry : guidescreen$category.entries()) {
            String s = key(guidescreen$category, guidescreen$entry) + ".text";

            for(String s1 : guidescreen$entry.recipes()) {
               BuiltInRegistries.ITEM.getOptional(DJNightclub.id(s1)).ifPresent((i) -> {
                  map.putIfAbsent(i, s);
               });
            }

            if (guidescreen$entry.recipes().length == 0) {
               Item item = (Item)guidescreen$entry.icon().get();
               if ("dj_nightclub".equals(BuiltInRegistries.ITEM.getKey(item).getNamespace())) {
                  map.putIfAbsent(item, s);
               }
            }
         }
      }

      for(Cocktail cocktail : Cocktail.values()) {
         map.putIfAbsent(ModItems.cocktail(cocktail), "dj_nightclub.guide.decor.cocktails.text");
      }

      return map;
   }

   public static List<String> allKeys() {
      List<String> list = new ArrayList<>(List.of("dj_nightclub.guide.title", "dj_nightclub.guide.subtitle", "dj_nightclub.guide.intro", "dj_nightclub.guide.recipe", "dj_nightclub.guide.recipe_shapeless", "dj_nightclub.guide.next_topic", "dj_nightclub.guide.prev_topic", "dj_nightclub.guide.back_to", "dj_nightclub.guide.back_left", "dj_nightclub.guide.back_right", "dj_nightclub.guide.back_home"));

      for(GuideScreen.Category guidescreen$category : CATEGORIES) {
         list.add("dj_nightclub.guide.cat." + guidescreen$category.id());
         list.add("dj_nightclub.guide.cat." + guidescreen$category.id() + ".desc");

         for(GuideScreen.Entry guidescreen$entry : guidescreen$category.entries()) {
            list.add(key(guidescreen$category, guidescreen$entry));
            list.add(key(guidescreen$category, guidescreen$entry) + ".text");
         }
      }

      return list;
   }

   public static List<String> allRecipes() {
      List<String> list = new ArrayList<>();

      for(GuideScreen.Category guidescreen$category : CATEGORIES) {
         for(GuideScreen.Entry guidescreen$entry : guidescreen$category.entries()) {
            list.addAll(List.of(guidescreen$entry.recipes()));
         }
      }

      return list;
   }

   private interface Block {
      int height();

      void render(GuiGraphics var1, int var2, int var3, int var4, int var5);

      default boolean keepWithNext() {
         return false;
      }

      default boolean isGap() {
         return false;
      }

      default int para() {
         return -1;
      }
   }

   private static final class BookButton extends AbstractButton {
      private final Runnable action;
      private ItemStack icon = ItemStack.EMPTY;
      private int accent = -5233014;
      private String note = "";

      BookButton(int x, int y, int w, int h, Component label, Runnable action) {
         super(x, y, w, h, label);
         this.action = action;
      }

      GuideScreen.BookButton icon(ItemStack stack) {
         this.icon = stack;
         return this;
      }

      GuideScreen.BookButton accent(int color) {
         this.accent = color;
         return this;
      }

      GuideScreen.BookButton note(String text) {
         this.note = text;
         return this;
      }

      public void onPress() {
         this.action.run();
      }

      public void playDownSound(SoundManager sounds) {
         sounds.play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
      }

      protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
         Font font = Minecraft.getInstance().font;
         boolean flag = this.isHoveredOrFocused();
         int i = this.getX();
         int j = this.getY();
         int k = this.getWidth();
         int l = this.getHeight();
         if (!this.icon.isEmpty()) {
            g.fill(i, j, i + k, j + l, flag ? this.accent & 16777215 | 939524096 : 335544320);
            g.fill(i, j, i + 2, j + l, this.accent);
            g.renderItem(this.icon, i + 4, j + (l - 16) / 2);
            int k1 = this.note.isEmpty() ? 0 : font.width(this.note) + 8;
            if (!this.note.isEmpty()) {
               int l1 = i + k - k1 + 2;
               int i2 = j + (l - 10) / 2;
               g.fill(l1 - 2, i2, i + k - 3, i2 + 10, this.accent & 16777215 | 805306368);
               g.drawString(font, this.note, l1 + 1, i2 + 1, flag ? -16052970 : -10854284, false);
            }

            String s1 = font.plainSubstrByWidth(this.getMessage().getString(), k - 26 - k1);
            g.drawString(font, s1, i + 23, j + (l - 8) / 2, flag ? this.accent : -14802384, false);
         } else {
            String s = font.plainSubstrByWidth(this.getMessage().getString(), k - 4);
            int i1 = font.width(s);
            int j1 = i + (k - i1) / 2;
            g.drawString(font, s, j1, j + (l - 8) / 2, flag ? this.accent : -16093542, false);
            if (flag) {
               g.fill(j1, j + l - 2, j1 + i1, j + l - 1, this.accent);
            }

         }
      }

      protected void updateWidgetNarration(NarrationElementOutput out) {
         this.defaultButtonNarrationText(out);
      }
   }

   private static record Category(String id, int color, Supplier<? extends Item> icon, GuideScreen.Entry... entries) {
   }

   private static final class CrumbButton extends AbstractButton {
      private final Runnable action;
      private final boolean current;
      private final int accent;

      CrumbButton(int x, int y, int w, Component label, Runnable action, boolean current, int accent) {
         super(x, y, w, 12, label);
         this.action = action;
         this.current = current;
         this.accent = accent;
         this.active = action != null;
      }

      public void onPress() {
         if (this.action != null) {
            this.action.run();
         }

      }

      public void playDownSound(SoundManager sounds) {
         sounds.play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
      }

      protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
         Font font = Minecraft.getInstance().font;
         boolean flag = this.active && this.isHovered();
         int i = this.getX();
         int j = this.getY();
         if (this.accent == 0) {
            g.drawString(font, this.getMessage(), i, j + 2, -9801592, false);
         } else {
            if (this.current) {
               g.fill(i, j, i + this.getWidth(), j + 12, this.accent & 16777215 | 1342177280);
               g.renderOutline(i, j, this.getWidth(), 12, this.accent);
            } else if (flag) {
               g.fill(i, j, i + this.getWidth(), j + 12, 822083583);
            }

            int k = this.current ? -1 : (flag ? this.accent : -3617574);
            g.drawString(font, this.getMessage(), i + 3, j + 2, k, false);
            if (flag) {
               g.fill(i + 3, j + 11, i + this.getWidth() - 3, j + 12, this.accent);
            }

         }
      }

      protected void updateWidgetNarration(NarrationElementOutput out) {
         this.defaultButtonNarrationText(out);
      }
   }

   private static record Entry(String id, Supplier<? extends Item> icon, String... recipes) {
   }

   private static record Hit(int x0, int y0, int x1, int y1, Runnable action) {
   }

   private static record Hover(int x, int y, ItemStack stack) {
   }

   private final class RecipeBlock implements GuideScreen.Block {
      private final Recipe<?> holder;

      RecipeBlock(Recipe<?> holder) {
         this.holder = holder;
      }

      public int height() {
         return 62;
      }

      public void render(GuiGraphics g, int x, int y, int mx, int my) {
         Minecraft minecraft = Minecraft.getInstance();
         Recipe<?> recipe = this.holder;
         List<Ingredient> list = recipe.getIngredients();
         int i = 3;
         int j = 3;
         if (recipe instanceof ShapedRecipe shapedrecipe) {
            i = shapedrecipe.getWidth();
            j = shapedrecipe.getHeight();
         }

         int j2 = x + 2;
         int k = y + 3;
         g.fill(j2 - 2, k - 2, j2 + 54 + 1, k + 54 + 1, 855638016);
         long l = minecraft.level == null ? 0L : minecraft.level.getGameTime() / 20L;

         for(int i1 = 0; i1 < 3; ++i1) {
            for(int j1 = 0; j1 < 3; ++j1) {
               int k1 = j2 + j1 * 18;
               int l1 = k + i1 * 18;
               g.fill(k1, l1, k1 + 17, l1 + 17, 1442840575);
               g.fill(k1, l1, k1 + 17, l1 + 1, 855638016);
               int i2;
               if (recipe instanceof ShapedRecipe) {
                  if (j1 >= i || i1 >= j) {
                     continue;
                  }

                  i2 = i1 * i + j1;
               } else {
                  i2 = i1 * 3 + j1;
               }

               if (i2 < list.size()) {
                  ItemStack[] aitemstack = ((Ingredient)list.get(i2)).getItems();
                  if (aitemstack.length != 0) {
                     ItemStack itemstack = aitemstack[(int)(l % (long)aitemstack.length)];
                     g.renderItem(itemstack, k1 + 1, l1 + 1);
                     if (mx >= k1 && mx < k1 + 17 && my >= l1 && my < l1 + 17) {
                        GuideScreen.this.hovers.add(new GuideScreen.Hover(mx, my, itemstack));
                     }
                  }
               }
            }
         }

         int k2 = j2 + 54 + 6;
         int l2 = k + 18 + 4;
         g.drawString(GuideScreen.this.font, "\u27a1", k2, l2, -10854284, false);
         ItemStack itemstack1 = recipe.getResultItem(minecraft.level.registryAccess());
         int i3 = k2 + 16;
         int j3 = k + 18;
         g.fill(i3 - 3, j3 - 3, i3 + 20, j3 + 20, 1442840575);
         g.renderItem(itemstack1, i3 + 1, j3 + 1);
         g.renderItemDecorations(GuideScreen.this.font, itemstack1, i3 + 1, j3 + 1);
         if (mx >= i3 - 3 && mx < i3 + 20 && my >= j3 - 3 && my < j3 + 20) {
            GuideScreen.this.hovers.add(new GuideScreen.Hover(mx, my, itemstack1));
         }

         String s = I18n.get(recipe instanceof ShapedRecipe ? "dj_nightclub.guide.recipe" : "dj_nightclub.guide.recipe_shapeless", new Object[0]);
         g.drawString(GuideScreen.this.font, GuideScreen.this.font.plainSubstrByWidth(s, GuideScreen.this.pageW() - (k2 - x)), k2, k + 2, -10854284, false);
         String s1 = GuideScreen.this.font.plainSubstrByWidth(itemstack1.getHoverName().getString(), GuideScreen.this.pageW() - (k2 - x));
         g.drawString(GuideScreen.this.font, s1, k2, k + 44, -14802384, false);
      }
   }
}
