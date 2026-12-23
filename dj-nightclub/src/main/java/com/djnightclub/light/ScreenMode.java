package com.djnightclub.light;

import java.util.Locale;

public enum ScreenMode {
   SPECTRUM,
   VU,
   PLASMA,
   BEAT,
   SOLID,
   RAINBOW,
   WAVE,
   RINGS,
   RAIN,
   CHECKER,
   STRIPES,
   STARS;

   public String translationKey() {
      return "dj_nightclub.screen_mode." + this.name().toLowerCase(Locale.ROOT);
   }

   public boolean isCellMode() {
      return this.ordinal() >= RAINBOW.ordinal();
   }

   public float cell(long gx, long gy, int lx, int ly, int wc, int hc, double sec, float level, int beatCount, boolean silent, float[] hueOut) {
      hueOut[0] = 0.0F;
      switch (this.ordinal()) {
         case 5:
            double d5 = ((double)(gx + gy) / 48.0D + sec * 0.15D) % 1.0D;
            hueOut[0] = (float)(d5 < 0.0D ? d5 + 1.0D : d5);
            return 1.0F;
         case 6:
            double d4 = (double)(hc - 1) / 2.0D;
            double d8 = d4 + (d4 - 0.1D) * (double)level * Math.sin((double)gx * 0.55D + sec * 4.0D);
            double d10 = Math.abs((double)ly - d8);
            return d10 < 0.6D ? 1.0F : (d10 < 1.4D ? 0.3F : 0.0F);
         case 7:
            double d3 = Math.hypot((double)lx - (double)(wc - 1) / 2.0D, (double)ly - (double)(hc - 1) / 2.0D);
            double d7 = Math.sin(d3 * 1.3D - sec * (double)(3.0F + 4.0F * level) - (double)beatCount * 0.8D);
            return d7 > 0.55D ? 1.0F : (d7 > 0.1D ? 0.25F : 0.0F);
         case 8:
            long l = gx * -7046029254386353131L;
            l ^= l >>> 29;
            double d6 = 4.0D + (double)(l & 7L) * 0.6D;
            double d9 = (double)(l >>> 8 & 255L) / 255.0D * 16.0D;
            double d0 = 15.0D - (sec * d6 + d9) % 16.0D;
            double d1 = (double)((gy % 16L + 16L) % 16L) - d0;
            return d1 >= 0.0D && d1 < 1.0D ? 1.0F : (d1 >= 1.0D && d1 < 4.0D ? (float)(0.6D / d1) : 0.0F);
         case 9:
            long k = silent ? (long)Math.floor(sec) : (long)beatCount;
            return (gx + gy + k & 1L) == 0L ? 1.0F : 0.08F;
         case 10:
            double d2 = ((double)(gx + gy) - sec * 6.0D) % 6.0D;
            if (d2 < 0.0D) {
               d2 += 6.0D;
            }

            return d2 < 3.0D ? 1.0F : 0.06F;
         case 11:
            long i = (long)Math.floor(sec * 2.0D);
            long j = gx * 73856093L ^ gy * 19349663L ^ i * 83492791L;
            j ^= j >>> 17;
            j *= 3982152891L;
            j ^= j >>> 11;
            float f = (float)(j & 65535L) / 65535.0F;
            float f1 = (float)(sec * 2.0D - (double)i);
            return f > 0.85F ? 1.0F - f1 * 0.7F : 0.03F;
         default:
            return 1.0F;
      }
   }

   public static ScreenMode byId(int id) {
      ScreenMode[] ascreenmode = values();
      return id >= 0 && id < ascreenmode.length ? ascreenmode[id] : SPECTRUM;
   }
}
