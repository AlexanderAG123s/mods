package com.djnightclub.light;

import net.minecraft.util.Mth;

public final class LightColors {
   public static final int RED = 16719904;
   public static final int GREEN = 2162496;
   public static final int BLUE = 2117887;
   public static final int PURPLE = 10494207;
   public static final int CYAN = 58879;
   public static final int MAGENTA = 16720072;
   public static final int YELLOW = 16764960;
   public static final int ORANGE = 16744464;
   public static final int WHITE = 16777215;
   public static final int[] PRESETS = new int[]{16719904, 16744464, 16764960, 2162496, 58879, 2117887, 10494207, 16720072, 16777215};

   private LightColors() {
   }

   public static int hsvToRgb(float h, float s, float v) {
      return Mth.hsvToRgb((h % 1.0F + 1.0F) % 1.0F, Mth.clamp(s, 0.0F, 1.0F), Mth.clamp(v, 0.0F, 1.0F)) & 16777215;
   }

   public static float[] rgbToHsv(int rgb) {
      float f = (float)(rgb >> 16 & 255) / 255.0F;
      float f1 = (float)(rgb >> 8 & 255) / 255.0F;
      float f2 = (float)(rgb & 255) / 255.0F;
      float f3 = Math.max(f, Math.max(f1, f2));
      float f4 = Math.min(f, Math.min(f1, f2));
      float f5 = f3 - f4;
      float f6;
      if (f5 == 0.0F) {
         f6 = 0.0F;
      } else if (f3 == f) {
         f6 = (f1 - f2) / f5 / 6.0F;
      } else if (f3 == f1) {
         f6 = ((f2 - f) / f5 + 2.0F) / 6.0F;
      } else {
         f6 = ((f - f1) / f5 + 4.0F) / 6.0F;
      }

      if (f6 < 0.0F) {
         ++f6;
      }

      return new float[]{f6, f3 == 0.0F ? 0.0F : f5 / f3, f3};
   }

   public static int dyeRgb(net.minecraft.world.item.DyeColor color) {
      float[] c = color.getTextureDiffuseColors();
      return ((int)(c[0] * 255.0F) & 255) << 16 | ((int)(c[1] * 255.0F) & 255) << 8 | (int)(c[2] * 255.0F) & 255;
   }

   public static int fromDye(int dyeArgb) {
      float[] afloat = rgbToHsv(dyeArgb & 16777215);
      return afloat[1] < 0.15F ? hsvToRgb(0.0F, 0.0F, Math.max(afloat[2], 0.35F)) : hsvToRgb(afloat[0], Math.min(1.0F, afloat[1] * 1.25F + 0.1F), 1.0F);
   }

   public static String toHex(int rgb) {
      return String.format("#%06X", rgb & 16777215);
   }

   public static int parseHex(String s) {
      if (s == null) {
         return -1;
      } else {
         s = s.trim();
         if (s.startsWith("#")) {
            s = s.substring(1);
         }

         if (s.length() != 6) {
            return -1;
         } else {
            try {
               return Integer.parseInt(s, 16) & 16777215;
            } catch (NumberFormatException numberformatexception) {
               return -1;
            }
         }
      }
   }
}
