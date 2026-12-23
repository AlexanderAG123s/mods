package com.djnightclub.client.audio;

import java.util.Arrays;

public final class BeatDetector {
   public static final int HOP = 256;
   private static final double MIN_BPM = 70.0D;
   private static final double MAX_BPM = 180.0D;
   private final int sampleRate;
   private float lp;
   private final float lpAlpha;
   private double acc;
   private int accCount;
   private float[] env = new float[4096];
   private int frames;

   public BeatDetector(int sampleRate) {
      this.sampleRate = sampleRate;
      this.lpAlpha = (float)(1.0D - Math.exp(-942.4777960769379D / (double)sampleRate));
   }

   public void feed(float sample) {
      this.lp += this.lpAlpha * (sample - this.lp);
      this.acc += (double)(this.lp * this.lp) * 4.0D + (double)(sample * sample);
      if (++this.accCount == 256) {
         if (this.frames == this.env.length) {
            this.env = Arrays.copyOf(this.env, this.env.length * 2);
         }

         this.env[this.frames++] = (float)Math.log1p(this.acc * 1000.0D / 256.0D);
         this.acc = 0.0D;
         this.accCount = 0;
      }

   }

   public BeatDetector.Result result() {
      double d0 = (double)this.sampleRate / 256.0D;
      if ((double)this.frames < d0 * 6.0D) {
         return BeatDetector.Result.NONE;
      } else {
         float[] afloat = new float[this.frames];

         for(int i = 1; i < this.frames; ++i) {
            afloat[i] = Math.max(0.0F, this.env[i] - this.env[i - 1]);
         }

         double d15 = 0.0D;

         for(float f : afloat) {
            d15 += (double)f;
         }

         d15 /= (double)this.frames;

         for(int k1 = 0; k1 < this.frames; ++k1) {
            afloat[k1] = (float)Math.max(0.0D, (double)afloat[k1] - d15 * 0.5D);
         }

         int l1 = (int)Math.floor(d0 * 60.0D / 180.0D);
         int i2 = (int)Math.ceil(d0 * 60.0D / 70.0D);
         if (i2 + 2 >= this.frames) {
            return BeatDetector.Result.NONE;
         } else {
            double[] adouble = new double[i2 + 2];

            for(int j2 = l1 - 1; j2 <= i2 + 1; ++j2) {
               double d1 = 0.0D;

               for(int j = j2; j < this.frames; ++j) {
                  d1 += (double)(afloat[j] * afloat[j - j2]);
               }

               adouble[j2] = d1 / (double)(this.frames - j2);
            }

            int k2 = -1;
            double d16 = 0.0D;

            for(int l2 = l1; l2 <= i2; ++l2) {
               if (!(adouble[l2] < adouble[l2 - 1]) && !(adouble[l2] < adouble[l2 + 1])) {
                  double d2 = d0 * 60.0D / (double)l2;
                  double d4 = Math.exp(-Math.pow(Math.log(d2 / 125.0D) / Math.log(2.0D) / 0.9D, 2.0D));
                  double d5 = adouble[l2] * (0.6D + 0.4D * d4);
                  if (d5 > d16) {
                     d16 = d5;
                     k2 = l2;
                  }
               }
            }

            if (k2 >= 0 && !(d16 <= 0.0D)) {
               while(k2 / 2 >= l1) {
                  int i3 = Math.round((float)k2 / 2.0F);
                  double d18 = Math.max(adouble[i3], Math.max(adouble[i3 - 1], adouble[i3 + 1]));
                  if (d18 < adouble[k2] * 0.75D) {
                     break;
                  }

                  int j3 = i3;

                  for(int k = i3 - 1; k <= i3 + 1; ++k) {
                     if (adouble[k] > adouble[j3]) {
                        j3 = k;
                     }
                  }

                  k2 = j3;
               }

               double d17 = adouble[k2 - 1];
               double d3 = adouble[k2];
               double d19 = adouble[k2 + 1];
               double d6 = d17 - 2.0D * d3 + d19;
               double d7 = (double)k2 + (Math.abs(d6) > 1.0E-12D ? 0.5D * (d17 - d19) / d6 : 0.0D);

               double d8;
               for(d8 = d0 * 60.0D / d7; d8 < 85.0D; d8 *= 2.0D) {
               }

               while(d8 > 175.0D) {
                  d8 /= 2.0D;
               }

               double d9 = d0 * 60.0D / d8;
               int l = Math.max(8, (int)Math.round(d9));
               double d10 = 0.0D;
               double d11 = -1.0D;

               for(int i1 = 0; i1 < l; ++i1) {
                  double d12 = d9 * (double)i1 / (double)l;
                  double d13 = 0.0D;

                  for(double d14 = d12; d14 < (double)this.frames; d14 += d9) {
                     int j1 = (int)Math.round(d14);
                     if (j1 < this.frames) {
                        d13 += (double)afloat[j1];
                     }
                  }

                  if (d13 > d11) {
                     d11 = d13;
                     d10 = d12;
                  }
               }

               long k3 = Math.round(d10 / d0 * 1000.0D);
               return new BeatDetector.Result((float)((double)Math.round(d8 * 10.0D) / 10.0D), k3);
            } else {
               return BeatDetector.Result.NONE;
            }
         }
      }
   }

   public static record Result(float bpm, long firstBeatMs) {
      public static final BeatDetector.Result NONE = new BeatDetector.Result(0.0F, 0L);

      public boolean known() {
         return this.bpm > 0.0F;
      }

      public double beatMs() {
         return this.bpm > 0.0F ? 60000.0D / (double)this.bpm : 0.0D;
      }
   }
}
