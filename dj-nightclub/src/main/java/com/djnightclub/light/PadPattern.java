package com.djnightclub.light;

import net.minecraft.util.Mth;

public enum PadPattern {
   CHECKER,
   WAVE,
   RIPPLE,
   CHASE,
   SPARKLE,
   SOLID,
   RAINBOW,
   PULSE,
   STRIPES,
   CROSS,
   RAIN,
   SPIRAL;

   public String translationKey() {
      return "dj_nightclub.pad_pattern." + this.name().toLowerCase();
   }

   public static PadPattern byId(int id) {
      PadPattern[] apadpattern = values();
      return id >= 0 && id < apadpattern.length ? apadpattern[id] : CHECKER;
   }

   public void evaluate(int x, int z, double phase, float[] out) {
      switch (this.ordinal()) {
         case 0:
            boolean flag1 = (x + z & 1) == 1;
            boolean flag2 = ((long)Math.floor(phase) & 1L) == 1L;
            out[0] = flag1 ^ flag2 ? 0.5F : 0.0F;
            out[1] = 1.0F;
            break;
         case 1:
            double d10 = Math.sin((double)x * 0.7D - phase * Math.PI);
            out[0] = (float)((double)x * 0.05D + phase * 0.05D);
            out[1] = (float)(0.25D + 0.75D * (d10 * 0.5D + 0.5D));
            break;
         case 2:
            double d9 = Math.sqrt((double)(x & 15) * (double)(x & 15) + (double)(z & 15) * (double)(z & 15));
            double d12 = Math.sin(d9 * 0.9D - phase * Math.PI * 1.5D);
            out[0] = (float)(d9 * 0.04D);
            out[1] = (float)(0.2D + 0.8D * Math.max(0.0D, d12));
            break;
         case 3:
            double d8 = ((double)(x + z) * 0.25D - phase) % 2.0D;
            if (d8 < 0.0D) {
               d8 += 2.0D;
            }

            out[0] = (float)((double)(x + z) * 0.03D);
            out[1] = d8 < 0.5D ? 1.0F : 0.12F;
            break;
         case 4:
            long k = (long)Math.floor(phase * 2.0D);
            long l = (long)x * 73856093L ^ (long)z * 19349663L ^ k * 83492791L;
            l ^= l >>> 17;
            l *= 3982152891L;
            l ^= l >>> 11;
            float f = (float)(l & 65535L) / 65535.0F;
            out[0] = f;
            out[1] = f > 0.6F ? 1.0F : 0.08F;
            break;
         case 5:
            out[0] = 0.0F;
            out[1] = 1.0F;
            break;
         case 6:
            double d7 = ((double)(x + z) / 12.0D + phase * 0.1D) % 1.0D;
            out[0] = (float)(d7 < 0.0D ? d7 + 1.0D : d7);
            out[1] = 1.0F;
            break;
         case 7:
            double d6 = phase - Math.floor(phase);
            out[0] = 0.0F;
            out[1] = (float)(0.15D + 0.85D * (1.0D - d6) * (1.0D - d6));
            break;
         case 8:
            double d5 = ((double)(x - z) * 0.5D - phase) % 2.0D;
            if (d5 < 0.0D) {
               d5 += 2.0D;
            }

            out[0] = 0.0F;
            out[1] = d5 < 1.0D ? 1.0F : 0.1F;
            break;
         case 9:
            int j = (int)Math.floor(phase * 2.0D) & 7;
            boolean flag = (x & 7) == j || (z & 7) == j;
            out[0] = flag ? 0.5F : 0.0F;
            out[1] = flag ? 1.0F : 0.08F;
            break;
         case 10:
            long i = (long)z * -7046029254386353131L;
            i ^= i >>> 29;
            double d11 = (phase * (double)(2L + (i & 3L)) + (double)(i >>> 8 & 15L)) % 16.0D;
            double d13 = d11 - (double)(x & 15);
            if (d13 < 0.0D) {
               d13 += 16.0D;
            }

            out[0] = 0.0F;
            out[1] = d13 < 1.0D ? 1.0F : (d13 < 4.0D ? (float)(0.5D / d13) : 0.05F);
            break;
         case 11:
            double d0 = (double)(x & 15) - 7.5D;
            double d1 = (double)(z & 15) - 7.5D;
            double d2 = Math.atan2(d1, d0);
            double d3 = Math.sqrt(d0 * d0 + d1 * d1);
            double d4 = Math.sin(d2 * 2.0D + d3 * 0.6D - phase * Math.PI);
            out[0] = (float)(d3 * 0.03D);
            out[1] = d4 > 0.3D ? 1.0F : 0.1F;
      }

      out[1] = Mth.clamp(out[1], 0.0F, 1.0F);
   }
}
