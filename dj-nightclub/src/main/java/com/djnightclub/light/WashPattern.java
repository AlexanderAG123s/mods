package com.djnightclub.light;

import java.util.Arrays;
import java.util.Locale;

public enum WashPattern {
   WASH,
   RING,
   BREATHE,
   FLOWER,
   SPIRAL;

   public String translationKey() {
      return "dj_nightclub.wash_pattern." + this.name().toLowerCase(Locale.ROOT);
   }

   public static WashPattern byId(int id) {
      WashPattern[] awashpattern = values();
      return id >= 0 && id < awashpattern.length ? awashpattern[id] : WASH;
   }

   public float[] dots(double t, float spread, float open) {
      float f = spread * (1.0F + 0.15F * open);
      float[] afloat1;
      switch (this.ordinal()) {
         case 0:
            afloat1 = new float[0];
            break;
         case 1:
            afloat1 = ring(8, 0.6F * f, t * 1.2D, 0.0D);
            break;
         case 2:
            afloat1 = ring(8, f * (0.2F + 0.8F * (float)(0.5D + 0.5D * Math.sin(t * 1.6D))), t * 0.4D, 0.0D);
            break;
         case 3:
            afloat1 = concat(ring(6, 0.7F * f, t, 0.0D), ring(6, 0.3F * f, -t * 1.4D, (Math.PI / 6D)));
            break;
         case 4:
            float[] afloat = new float[24];

            for(int i = 0; i < 12; ++i) {
               afloat[i * 2] = f * (0.12F + 0.07F * (float)i);
               afloat[i * 2 + 1] = (float)(t * 1.6D + (double)i * 0.9D);
            }

            afloat1 = afloat;
            break;
         default:
            throw new IllegalStateException();
      }

      return afloat1;
   }

   private static float[] ring(int n, float radius, double phase, double offset) {
      float[] afloat = new float[n * 2];

      for(int i = 0; i < n; ++i) {
         afloat[i * 2] = radius;
         afloat[i * 2 + 1] = (float)(phase + offset + (double)i * Math.PI * 2.0D / (double)n);
      }

      return afloat;
   }

   private static float[] concat(float[] a, float[] b) {
      float[] afloat = Arrays.copyOf(a, a.length + b.length);
      System.arraycopy(b, 0, afloat, a.length, b.length);
      return afloat;
   }
}
