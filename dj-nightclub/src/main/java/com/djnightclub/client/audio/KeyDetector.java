package com.djnightclub.client.audio;

public final class KeyDetector {
   private static final int RATE = 11025;
   private static final int N = 4096;
   private static final int MAX_FRAMES = 900;
   private static final double[] MAJOR = new double[]{6.35D, 2.23D, 3.48D, 2.33D, 4.38D, 4.09D, 2.52D, 5.19D, 2.39D, 3.66D, 2.29D, 2.88D};
   private static final double[] MINOR = new double[]{6.33D, 2.68D, 3.52D, 5.38D, 2.6D, 3.53D, 2.54D, 4.75D, 3.98D, 2.69D, 3.34D, 3.17D};
   private final int factor;
   private final float[] frame = new float[4096];
   private final float[] re = new float[4096];
   private final float[] im = new float[4096];
   private final double[] chroma = new double[12];
   private final int[] binClass = new int[2048];
   private int filled;
   private int frames;
   private int decim;
   private float acc;

   public KeyDetector(int sampleRate) {
      this.factor = Math.max(1, Math.round((float)sampleRate / 11025.0F));
      double d0 = (double)sampleRate / (double)this.factor;

      for(int i = 0; i < 2048; ++i) {
         double d1 = (double)i * d0 / 4096.0D;
         if (!(d1 < 65.0D) && !(d1 > 2100.0D)) {
            long j = Math.round(12.0D * Math.log(d1 / 440.0D) / Math.log(2.0D) + 69.0D);
            this.binClass[i] = Math.floorMod(j, 12);
         } else {
            this.binClass[i] = -1;
         }
      }

   }

   public void feed(float s) {
      if (this.frames < 900) {
         this.acc += s;
         if (++this.decim >= this.factor) {
            this.frame[this.filled++] = this.acc / (float)this.factor;
            this.acc = 0.0F;
            this.decim = 0;
            if (this.filled == 4096) {
               this.process();
               this.filled = 0;
            }

         }
      }
   }

   private void process() {
      double d0 = 0.0D;

      for(int i = 0; i < 4096; ++i) {
         float f = (float)(0.5D - 0.5D * Math.cos((Math.PI * 2D) * (double)i / 4095.0D));
         this.re[i] = this.frame[i] * f;
         this.im[i] = 0.0F;
         d0 += (double)(this.frame[i] * this.frame[i]);
      }

      if (!(d0 / 4096.0D < 1.0E-6D)) {
         SpectrumAnalyzer.fft(this.re, this.im);

         for(int j = 1; j < 2048; ++j) {
            int k = this.binClass[j];
            if (k >= 0) {
               this.chroma[k] += Math.sqrt((double)(this.re[j] * this.re[j] + this.im[j] * this.im[j]));
            }
         }

         ++this.frames;
      }
   }

   public int result() {
      if (this.frames < 8) {
         return -1;
      } else {
         int i = -1;
         double d0 = -2.0D;

         for(int j = 0; j < 12; ++j) {
            double d1 = this.correlation(MAJOR, j);
            double d2 = this.correlation(MINOR, j);
            if (d1 > d0) {
               d0 = d1;
               i = j;
            }

            if (d2 > d0) {
               d0 = d2;
               i = 12 + j;
            }
         }

         return d0 > 0.2D ? i : -1;
      }
   }

   private double correlation(double[] profile, int tonic) {
      double d0 = 0.0D;
      double d1 = 0.0D;

      for(int i = 0; i < 12; ++i) {
         d0 += this.chroma[i];
         d1 += profile[i];
      }

      d0 /= 12.0D;
      d1 /= 12.0D;
      double d6 = 0.0D;
      double d2 = 0.0D;
      double d3 = 0.0D;

      for(int j = 0; j < 12; ++j) {
         double d4 = this.chroma[(j + tonic) % 12] - d0;
         double d5 = profile[j] - d1;
         d6 += d4 * d5;
         d2 += d4 * d4;
         d3 += d5 * d5;
      }

      return !(d2 <= 0.0D) && !(d3 <= 0.0D) ? d6 / Math.sqrt(d2 * d3) : -1.0D;
   }
}
