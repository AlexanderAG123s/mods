package com.djnightclub.client.gui;

import com.djnightclub.client.gui.widget.ColorSwatch;
import com.djnightclub.client.gui.widget.Dropdown;
import com.djnightclub.client.gui.widget.NeonButton;
import com.djnightclub.client.gui.widget.NeonSlider;
import com.djnightclub.client.gui.widget.PatternPicker;
import com.djnightclub.light.Aim;
import com.djnightclub.light.ColorMode;
import com.djnightclub.light.LedBarPattern;
import com.djnightclub.light.LightColors;
import com.djnightclub.light.LightConfig;
import com.djnightclub.light.LightType;
import com.djnightclub.light.MovePattern;
import com.djnightclub.light.MovementMode;
import com.djnightclub.light.PadPattern;
import com.djnightclub.light.ScreenMode;
import com.djnightclub.light.WashPattern;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

public class LightEditor {
   public boolean on;
   public int color;
   public int intensity;
   public ColorMode colorMode;
   private static final int BLINK_MIN_MS = 250;
   private static final int BLINK_MAX_MS = 3000;
   public float speed;
   public MovementMode movement;
   public MovePattern pattern;
   public float pan;
   public float tilt;
   public float beamWidth;
   public int variant;
   private final Runnable onChange;
   private EditBox hexBox;
   private boolean updatingHex;
   private int previewX;
   private int previewY;
   private int previewW;
   private int previewH;

   private static int blinkMs(double v) {
      return (int)Math.round(250.0D * Math.pow(12.0D, Mth.clamp(v, 0.0D, 1.0D)));
   }

   private static double blinkSlider(float speed) {
      int i = ColorMode.blinkIntervalMs(speed);
      return Mth.clamp(Math.log((double)i / 250.0D) / Math.log(12.0D), 0.0D, 1.0D);
   }

   public LightEditor(LightConfig c, Runnable onChange) {
      this.onChange = onChange;
      this.load(c);
   }

   public void load(LightConfig c) {
      this.on = c.on();
      this.color = c.color();
      this.intensity = c.intensity();
      this.colorMode = c.colorMode();
      this.speed = c.speed();
      this.movement = c.movement();
      this.pattern = c.pattern();
      this.pan = c.pan();
      this.tilt = c.tilt();
      this.beamWidth = c.beamWidth();
      this.variant = c.variant();
      if (this.hexBox != null) {
         this.setHex();
      }

   }

   public LightConfig toConfig() {
      return new LightConfig(this.on, this.color, this.intensity, this.colorMode, this.speed, this.movement, this.pattern, this.pan, this.tilt, this.beamWidth, this.variant);
   }

   private void changed() {
      this.onChange.run();
   }

   private void setColor(int rgb) {
      this.color = rgb & 16777215;
      this.setHex();
      this.changed();
   }

   private void setHex() {
      this.updatingHex = true;
      this.hexBox.setValue(LightColors.toHex(this.color));
      this.updatingHex = false;
   }

   public int build(Consumer<AbstractWidget> add, int x, int y, int w, LightType type) {
      int i = this.buildCore(add, x, y, w, type.isMoving());
      int j = y + i;
      switch (type.variantKind()) {
         case LASER_RAYS:
            add.accept(new NeonSlider(x, j, w, 12, tr("dj_nightclub.gui.rays"), -8585392, () -> {
               return (double)(Math.max(1, this.variant) - 1) / 15.0D;
            }, (v) -> {
               this.variant = 1 + (int)Math.round(v * 15.0D);
               this.changed();
            }, () -> {
            }, (v) -> {
               return String.valueOf(1L + Math.round(v * 15.0D));
            }));
            i += 16;
            break;
         case BALL_SPOTS:
            add.accept(new NeonSlider(x, j, w, 12, tr("dj_nightclub.gui.spots"), -8585392, () -> {
               return (double)(Math.max(4, this.variant) - 4) / 12.0D;
            }, (v) -> {
               this.variant = 4 + (int)Math.round(v * 12.0D);
               this.changed();
            }, () -> {
            }, (v) -> {
               return String.valueOf(4L + Math.round(v * 12.0D));
            }));
            i += 16;
      }

      i += this.buildModes(add, x, y + i, w, type.isMoving());
      PatternPicker patternpicker1;
      switch (type.variantKind()) {
         case WASH_PATTERN:
            patternpicker1 = this.picker(x, y + i, w, "dj_nightclub.gui.wash_pattern.name", names(WashPattern.values(), WashPattern::translationKey), this::previewWash);
            break;
         case BAR_PATTERN:
            patternpicker1 = this.picker(x, y + i, w, "dj_nightclub.gui.bar_pattern.name", names(LedBarPattern.values(), LedBarPattern::translationKey), this::previewBar);
            break;
         case SCREEN_MODE:
            patternpicker1 = this.picker(x, y + i, w, "dj_nightclub.gui.screen_mode.name", names(ScreenMode.values(), ScreenMode::translationKey), this::previewScreen);
            break;
         case PAD_PATTERN:
            patternpicker1 = this.picker(x, y + i, w, "dj_nightclub.gui.pad_pattern.name", names(PadPattern.values(), PadPattern::translationKey), this::previewPad);
            break;
         default:
            patternpicker1 = null;
      }

      PatternPicker patternpicker = patternpicker1;
      if (patternpicker != null) {
         add.accept(patternpicker);
         i += patternpicker.getHeight() + 4;
      }

      return i;
   }

   private PatternPicker picker(int x, int y, int w, String titleKey, List<Component> options, PatternPicker.Preview preview) {
      return new PatternPicker(x, y, w, PatternPicker.heightFor(options.size()), Component.translatable(titleKey), options, -8585392, () -> {
         return this.variant;
      }, (i) -> {
         this.variant = i;
         this.changed();
      }, preview);
   }

   private int shade(float hueShift, float b) {
      float[] afloat = LightColors.rgbToHsv(this.color);
      int i = LightColors.hsvToRgb((afloat[0] + hueShift) % 1.0F, Math.max(0.35F, afloat[1]), Math.max(0.6F, afloat[2]));
      int j = (int)((float)(i >> 16 & 255) * b);
      int k = (int)((float)(i >> 8 & 255) * b);
      int l = (int)((float)(i & 255) * b);
      return -16777216 | j << 16 | k << 8 | l;
   }

   private void previewPad(GuiGraphics g, int idx, int x, int y, int w, int h, double t) {
      PadPattern padpattern = PadPattern.values()[idx];
      int i = 8;
      int j = 4;
      int k = Math.max(2, Math.min((w - 2) / i, (h - 2) / j));
      int l = x + (w - i * k) / 2;
      int i1 = y + (h - j * k) / 2;
      float[] afloat = new float[2];

      for(int j1 = 0; j1 < i; ++j1) {
         for(int k1 = 0; k1 < j; ++k1) {
            padpattern.evaluate(j1, k1, t, afloat);
            g.fill(l + j1 * k, i1 + k1 * k, l + (j1 + 1) * k - 1, i1 + (k1 + 1) * k - 1, this.shade(afloat[0], 0.15F + 0.85F * afloat[1]));
         }
      }

   }

   private void previewWash(GuiGraphics g, int idx, int x, int y, int w, int h, double t) {
      WashPattern washpattern = WashPattern.values()[idx];
      int i = x + w / 2;
      int j = y + h / 2;
      int k = Math.max(3, Math.min(w, h) / 2 - 2);
      float[] afloat = washpattern.dots(t, 1.0F, 0.0F);
      if (afloat.length == 0) {
         for(int k1 = -k; k1 <= k; ++k1) {
            int l1 = (int)Math.sqrt((double)Math.max(0, k * k - k1 * k1));
            g.fill(i - l1, j + k1, i + l1 + 1, j + k1 + 1, this.shade(0.0F, 0.35F + 0.25F * (1.0F - (float)Math.abs(k1) / (float)k)));
         }

      } else {
         for(int l = 0; l + 1 < afloat.length; l += 2) {
            float f = Math.min(1.0F, afloat[l]) * (float)k;
            int i1 = i + Math.round((float)Math.cos((double)afloat[l + 1]) * f);
            int j1 = j + Math.round((float)Math.sin((double)afloat[l + 1]) * f);
            g.fill(i1 - 1, j1 - 1, i1 + 1, j1 + 1, this.shade(0.0F, 1.0F));
         }

      }
   }

   private void previewBar(GuiGraphics g, int idx, int x, int y, int w, int h, double t) {
      LedBarPattern ledbarpattern = LedBarPattern.values()[idx];
      int i = 8;
      int j = Math.max(2, (w - 4) / i);
      int k = Math.min(6, h - 4);
      int l = x + (w - i * j) / 2;
      int i1 = y + (h - k) / 2;
      double d0 = t * 6.0D % (double)(2 * i - 2);
      int j1 = (int)(d0 < (double)i ? d0 : (double)(2 * i - 2) - d0);
      double d1 = 0.5D + 0.45D * Math.sin(t * 3.1D) * Math.sin(t * 1.3D + 1.0D);

      for(int k1 = 0; k1 < i; ++k1) {
         float f1 = 0.0F;
         float f;
         switch (ledbarpattern) {
            case SOLID:
               f = 1.0F;
               break;
            case CHASE:
               int i2 = (int)(t * 8.0D) % i;
               int l1 = Math.floorMod(i2 - k1, i);
               f = l1 == 0 ? 1.0F : (l1 == 1 ? 0.45F : 0.08F);
               break;
            case BOUNCE:
               f = k1 == j1 ? 1.0F : (Math.abs(k1 - j1) == 1 ? 0.35F : 0.08F);
               break;
            case VU:
               f = (double)k1 < d1 * (double)i ? 1.0F : 0.08F;
               f1 = k1 >= i - 2 ? -0.25F : 0.0F;
               break;
            case TWINKLE:
               double d2 = 0.5D + 0.5D * Math.sin(t * (2.0D + (double)(k1 * 7 % 5) * 0.4D) + (double)k1 * 2.3D);
               f = (float)Math.max(0.12D, Math.pow(d2, 6.0D));
               break;
            default:
               f = 1.0F;
               f1 = (float)(((double)k1 / (double)i + t * 0.3D) % 1.0D);
         }

         g.fill(l + k1 * j, i1, l + (k1 + 1) * j - 1, i1 + k, this.shade(f1 < 0.0F ? 1.0F + f1 : f1, f));
      }

   }

   private void previewScreen(GuiGraphics g, int idx, int x, int y, int w, int h, double t) {
      ScreenMode screenmode = ScreenMode.values()[idx];
      switch (screenmode) {
         case SPECTRUM:
            int k2 = 6;
            int j3 = Math.max(2, (w - 4) / k2);
            int i4 = x + (w - k2 * j3) / 2;

            for(int l4 = 0; l4 < k2; ++l4) {
               double d3 = 0.25D + 0.75D * Math.abs(Math.sin(t * 3.0D + (double)l4 * 1.3D) * Math.cos(t * 1.7D + (double)l4 * 0.6D));
               int j5 = (int)((double)(h - 2) * d3);
               g.fill(i4 + l4 * j3, y + h - 1 - j5, i4 + (l4 + 1) * j3 - 1, y + h - 1, this.shade((float)l4 / (float)k2 * 0.6F, 1.0F));
            }
            break;
         case VU:
            int j2 = 10;
            int i3 = Math.max(1, (h - 2) / j2);
            int l3 = (w - 6) / 2;

            for(int k4 = 0; k4 < 2; ++k4) {
               double d2 = 0.35D + 0.6D * Math.abs(Math.sin(t * (2.6D + (double)k4 * 0.7D) + (double)k4));
               int l = (int)Math.round(d2 * (double)j2);
               int i1 = x + 2 + k4 * (l3 + 2);

               for(int j1 = 0; j1 < l; ++j1) {
                  int k1 = y + h - 1 - (j1 + 1) * i3;
                  g.fill(i1, k1, i1 + l3, k1 + i3 - 1, j1 >= 8 ? -53200 : this.shade(0.0F, 1.0F));
               }
            }
            break;
         case SOLID:
            g.fill(x + 1, y + 1, x + w - 1, y + h - 1, this.shade(0.0F, 1.0F));
            break;
         case PLASMA:
            int i2 = 2;

            for(int i = 0; i < h; i += i2) {
               for(int j = 0; j < w; j += i2) {
                  double d1 = Math.sin((double)j * 0.25D + t * 2.0D) + Math.sin((double)i * 0.35D - t * 1.5D) + Math.sin((double)(j + i) * 0.18D + t);
                  g.fill(x + j, y + i, x + j + i2, y + i + i2, this.shade((float)((d1 + 3.0D) / 6.0D), 0.85F));
               }
            }
            break;
         case BEAT:
            double d0 = 1.0D - t * 2.0D % 1.0D;
            g.fill(x + 1, y + 1, x + w - 1, y + h - 1, this.shade(0.0F, (float)(0.1D + 0.9D * d0 * d0)));
            break;
         default:
            int l2 = 8;
            int k3 = Math.max(1, Math.min((w - 2) / l2, (h - 2) / l2));
            int j4 = x + (w - l2 * k3) / 2;
            int i5 = y + (h - l2 * k3) / 2;
            float f = (float)(0.55D + 0.35D * Math.sin(t * 2.3D));
            int k = (int)Math.floor(t * 2.0D);
            float[] afloat = new float[1];

            for(int k5 = 0; k5 < l2; ++k5) {
               for(int l5 = 0; l5 < l2; ++l5) {
                  float f1 = screenmode.cell((long)k5, (long)l5, k5, l5, 8, 8, t, f, k, false, afloat);
                  if (!(f1 <= 0.0F)) {
                     int l1 = i5 + (l2 - 1 - l5) * k3;
                     g.fill(j4 + k5 * k3, l1, j4 + (k5 + 1) * k3 - (k3 > 2 ? 1 : 0), l1 + k3 - (k3 > 2 ? 1 : 0), this.shade(afloat[0], f1));
                  }
               }
            }
      }

   }

   public int build(Consumer<AbstractWidget> add, int x, int y, int w, boolean spotlight) {
      int i = this.buildCore(add, x, y, w, spotlight);
      return i + this.buildModes(add, x, y + i, w, spotlight);
   }

   private int buildCore(Consumer<AbstractWidget> add, int x, int y, int w, boolean spotlight) {
      Font font = Minecraft.getInstance().font;
      int i = 4;
      int j = (w - i) / 2;
      int k = 16;
      int l = y;
      add.accept((new NeonButton(x, y, 60, k, () -> {
         return Component.translatable(this.on ? "dj_nightclub.gui.on" : "dj_nightclub.gui.off");
      }, () -> {
         return this.on ? -8585392 : -49072;
      }, () -> {
         this.on = !this.on;
         this.changed();
      })).toggled(() -> {
         return this.on;
      }));
      this.previewX = x + 64;
      this.previewY = y;
      this.previewW = 26;
      this.previewH = k;
      this.hexBox = new EditBox(font, x + 94, y + 1, 60, k - 2, Component.translatable("dj_nightclub.gui.hex"));
      this.hexBox.setMaxLength(7);
      this.setHex();
      this.hexBox.setResponder((s) -> {
         if (!this.updatingHex) {
            int j2 = LightColors.parseHex(s);
            if (j2 >= 0) {
               this.color = j2;
               this.changed();
            }

         }
      });
      add.accept(this.hexBox);
      int i1 = 12;
      int j1 = x + 160;

      for(int k1 = 0; k1 < LightColors.PRESETS.length && j1 + i1 <= x + w; ++k1) {
         int l1 = LightColors.PRESETS[k1];
         add.accept(new ColorSwatch(j1, l + 2, i1, l1, () -> {
            return this.color;
         }, this::setColor));
         j1 += i1 + 2;
      }

      l += k + i;
      add.accept(new NeonSlider(x, l, j, 12, tr("dj_nightclub.gui.hue"), -55096, () -> {
         return (double)LightColors.rgbToHsv(this.color)[0];
      }, (v) -> {
         float[] afloat = LightColors.rgbToHsv(this.color);
         this.setColor(LightColors.hsvToRgb((float)v * 0.999F, Math.max(0.05F, afloat[1]), Math.max(0.2F, afloat[2])));
      }, () -> {
      }, (v) -> {
         return Math.round(v * 360.0D) + "\u00b0";
      }));
      add.accept(new NeonSlider(x + j + i, l, j, 12, tr("dj_nightclub.gui.saturation"), -16718337, () -> {
         return (double)LightColors.rgbToHsv(this.color)[1];
      }, (v) -> {
         float[] afloat = LightColors.rgbToHsv(this.color);
         this.setColor(LightColors.hsvToRgb(afloat[0], (float)v, Math.max(0.2F, afloat[2])));
      }, () -> {
      }, NeonSlider::percent));
      l += 12 + i;
      add.accept(new NeonSlider(x, l, j, 12, tr("dj_nightclub.gui.intensity"), -26082, () -> {
         return (double)this.intensity / 100.0D;
      }, (v) -> {
         this.intensity = (int)Math.round(v * 100.0D);
         this.changed();
      }, () -> {
      }, NeonSlider::percent));
      add.accept((new NeonSlider(x + j + i, l, j, 12, tr("dj_nightclub.gui.speed"), -8585392, () -> {
         return this.colorMode == ColorMode.BLINK ? blinkSlider(this.speed) : (double)((this.speed - 0.05F) / 3.95F);
      }, (v) -> {
         this.speed = this.colorMode == ColorMode.BLINK ? ColorMode.speedForBlinkInterval(blinkMs(v)) : (float)((double)0.05F + v * (double)3.95F);
         this.changed();
      }, () -> {
      }, (v) -> {
         return this.colorMode == ColorMode.BLINK ? blinkMs(v) + " ms" : String.format("%.1fx", (double)0.05F + v * (double)3.95F);
      })).dynamicLabel(() -> {
         return tr(this.colorMode == ColorMode.BLINK ? "dj_nightclub.gui.blink_interval" : "dj_nightclub.gui.speed");
      }));
      l += 12 + i;
      if (spotlight) {
         int i2 = (w - 2 * i) / 3;
         add.accept((new NeonSlider(x, l, i2, 12, tr("dj_nightclub.gui.pan"), -16718337, () -> {
            return this.movement == MovementMode.STATIC ? (double)Math.floorMod(Math.round(this.pan), 360) / 360.0D : (double)(Mth.wrapDegrees(this.pan) + 180.0F) / 360.0D;
         }, (v) -> {
            this.pan = this.movement == MovementMode.STATIC ? Mth.wrapDegrees((float)(v * 360.0D)) : (float)(v * 360.0D - 180.0D);
            this.changed();
         }, () -> {
         }, (v) -> {
            return this.movement == MovementMode.STATIC ? Math.round(v * 360.0D) % 360L + "\u00b0 " + I18n.get(Aim.compassKey((float)(v * 360.0D)), new Object[0]) : Math.round(v * 360.0D - 180.0D) + "\u00b0";
         })).dynamicLabel(() -> {
            return tr(this.movement == MovementMode.STATIC ? "dj_nightclub.gui.aim_heading" : "dj_nightclub.gui.pan");
         }).tooltip(Component.translatable("dj_nightclub.gui.aim.tooltip")));
         add.accept((new NeonSlider(x + i2 + i, l, i2, 12, tr("dj_nightclub.gui.tilt"), -16718337, () -> {
            return this.movement == MovementMode.STATIC ? (double)(Mth.clamp(this.tilt, -90.0F, 90.0F) + 90.0F) / 180.0D : (double)((Mth.clamp(this.tilt, 10.0F, 80.0F) - 10.0F) / 70.0F);
         }, (v) -> {
            this.tilt = this.movement == MovementMode.STATIC ? (float)(v * 180.0D - 90.0D) : (float)(10.0D + v * 70.0D);
            this.changed();
         }, () -> {
         }, (v) -> {
            return this.movement == MovementMode.STATIC ? (Math.round(v * 180.0D - 90.0D) > 0L ? "\u2191 " : (Math.round(v * 180.0D - 90.0D) < 0L ? "\u2193 " : "")) + Math.round(v * 180.0D - 90.0D) + "\u00b0" : Math.round(10.0D + v * 70.0D) + "\u00b0";
         })).dynamicLabel(() -> {
            return tr(this.movement == MovementMode.STATIC ? "dj_nightclub.gui.aim_elevation" : "dj_nightclub.gui.amplitude");
         }).tooltip(Component.translatable("dj_nightclub.gui.aim.tooltip")));
         add.accept(new NeonSlider(x + 2 * (i2 + i), l, i2, 12, tr("dj_nightclub.gui.beam_width"), -16718337, () -> {
            return (double)((this.beamWidth - 2.0F) / 23.0F);
         }, (v) -> {
            this.beamWidth = (float)(2.0D + v * 23.0D);
            this.changed();
         }, () -> {
         }, (v) -> {
            return Math.round(2.0D + v * 23.0D) + "\u00b0";
         }));
         l += 12 + i;
      }

      return l - y;
   }

   private int buildModes(Consumer<AbstractWidget> add, int x, int y, int w, boolean spotlight) {
      int i = 4;
      int j = spotlight ? 3 : 1;
      int k = (w - (j - 1) * i) / j;
      add.accept(new Dropdown(x, y, spotlight ? k : w, 16, Component.translatable("dj_nightclub.gui.color_mode.name"), names(ColorMode.values(), ColorMode::translationKey), -55096, () -> {
         return this.colorMode.ordinal();
      }, (idx) -> {
         this.colorMode = ColorMode.values()[idx];
         this.changed();
      }));
      if (spotlight) {
         add.accept(new Dropdown(x + k + i, y, k, 16, Component.translatable("dj_nightclub.gui.movement.name"), names(MovementMode.values(), MovementMode::translationKey), -16718337, () -> {
            return this.movement.ordinal();
         }, (idx) -> {
            this.movement = MovementMode.values()[idx];
            this.changed();
         }));
         add.accept(new Dropdown(x + 2 * (k + i), y, w - 2 * (k + i), 16, Component.translatable("dj_nightclub.gui.pattern.name"), names(MovePattern.values(), MovePattern::translationKey), -26082, () -> {
            return this.pattern.ordinal();
         }, (idx) -> {
            this.pattern = MovePattern.values()[idx];
            this.changed();
         }));
      }

      return 16 + i;
   }

   private static <T> List<Component> names(T[] values, Function<T, String> key) {
      return Arrays.stream(values).map((v) -> {
         return (Component)Component.translatable(key.apply(v));
      }).toList();
   }

   private static int pickerHeight(LightType.VariantKind k) {
      int j;
      switch (k) {
         case WASH_PATTERN:
            j = WashPattern.values().length;
            break;
         case BAR_PATTERN:
            j = LedBarPattern.values().length;
            break;
         case SCREEN_MODE:
            j = ScreenMode.values().length;
            break;
         case PAD_PATTERN:
            j = PadPattern.values().length;
            break;
         default:
            j = 0;
      }

      int i = j;
      return i == 0 ? 0 : PatternPicker.heightFor(i);
   }

   public static int height(LightType type) {
      int i = 52 + (type.isMoving() ? 16 : 0);
      LightType.VariantKind lighttype$variantkind = type.variantKind();
      if (lighttype$variantkind == LightType.VariantKind.LASER_RAYS || lighttype$variantkind == LightType.VariantKind.BALL_SPOTS) {
         i += 16;
      }

      i += 20;
      int j = pickerHeight(lighttype$variantkind);
      if (j > 0) {
         i += j + 4;
      }

      return i;
   }

   public void renderPreview(GuiGraphics g) {
      g.fill(this.previewX, this.previewY, this.previewX + this.previewW, this.previewY + this.previewH, -16777216);
      int i = this.on ? -16777216 | this.color : -13619152;
      g.fill(this.previewX + 1, this.previewY + 1, this.previewX + this.previewW - 1, this.previewY + this.previewH - 1, i);
   }

   private static String tr(String key) {
      return Component.translatable(key).getString();
   }
}
