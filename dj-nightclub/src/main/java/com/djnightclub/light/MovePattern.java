package com.djnightclub.light;

import net.minecraft.util.Mth;

public enum MovePattern {
   SWEEP,
   CIRCLE,
   FIGURE_EIGHT,
   WAVE,
   RANDOM,
   SCAN;

   private static final double SCAN_DOWN = 10.0D;

   public String translationKey() {
      return "dj_nightclub.pattern." + this.name().toLowerCase();
   }

   public static MovePattern byId(int id) {
      MovePattern[] amovepattern = values();
      return id >= 0 && id < amovepattern.length ? amovepattern[id] : SWEEP;
   }

   public MovePattern next() {
      return values()[(this.ordinal() + 1) % values().length];
   }

   public void evaluate(double phase, long seed, float maxTilt, float[] out) {
      double d0 = phase * Math.PI * 2.0D;
      double d1 = (double)(seed & 255L) / 255.0D * Math.PI * 2.0D;
      switch (this.ordinal()) {
         case 0:
            out[0] = (float)(Math.sin(d0 + d1) * 70.0D);
            out[1] = maxTilt * 0.75F;
            break;
         case 1:
            out[0] = (float)Math.toDegrees(d0 + d1);
            out[1] = maxTilt * 0.6F;
            break;
         case 2:
            out[0] = (float)(Math.sin(d0 + d1) * 60.0D);
            out[1] = (float)((double)maxTilt * (0.45D + 0.4D * Math.sin(2.0D * (d0 + d1))));
            break;
         case 3:
            out[0] = (float)Math.toDegrees(d0 * 0.5D + d1);
            out[1] = (float)((double)maxTilt * (0.5D + 0.45D * Math.sin(d0 * 3.0D + d1)));
            break;
         case 4:
            long i = (long)Math.floor(phase * 2.0D);
            double d8 = phase * 2.0D - (double)i;
            double d9 = d8 * d8 * (3.0D - 2.0D * d8);
            float f2 = hash(seed, i) * 360.0F;
            float f = hash(seed, i + 1L) * 360.0F;
            float f3 = (0.2F + 0.8F * hash(seed ^ 25214903917L, i)) * maxTilt;
            float f1 = (0.2F + 0.8F * hash(seed ^ 25214903917L, i + 1L)) * maxTilt;
            out[0] = f2 + Mth.wrapDegrees(f - f2) * (float)d9;
            out[1] = Mth.lerp((float)d9, f3, f1);
            break;
         case 5:
            double d2 = Math.toRadians(Math.min(10.0D, (double)maxTilt));
            double d3 = Math.cos(Math.toRadians((double)maxTilt)) / Math.cos(d2);
            double d4 = Math.acos(Math.max(-1.0D, Math.min(1.0D, d3)));
            double d5 = d4 * Math.sin(d0 * 8.0D);
            double d6 = Math.sin(d5) * Math.cos(d2);
            double d7 = Math.sin(d2);
            out[0] = (float)Math.toDegrees(Math.atan2(d6, d7));
            out[1] = (float)Math.toDegrees(Math.acos(Math.max(-1.0D, Math.min(1.0D, Math.cos(d5) * Math.cos(d2)))));
      }

   }

   private static float hash(long seed, long n) {
      long i = seed * -7046029254386353131L + n * -4417276706812531889L;
      i ^= i >>> 31;
      i *= -4658895280553007687L;
      i ^= i >>> 29;
      return (float)(i >>> 40) / 1.6777216E7F;
   }
}
