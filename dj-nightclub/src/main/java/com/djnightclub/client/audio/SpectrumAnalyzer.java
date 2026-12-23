package com.djnightclub.client.audio;

import java.util.Arrays;

final class SpectrumAnalyzer {
   static final int FFT_SIZE = 1024;
   private static final int HISTORY = 43;
   private static final float[] BAND_EDGES = new float[]{40.0F, 90.0F, 180.0F, 350.0F, 700.0F, 1400.0F, 2800.0F, 6000.0F, 16000.0F};
   private final int sampleRate;
   private final float[] window = new float[1024];
   private final float[] re = new float[1024];
   private final float[] im = new float[1024];
   private final float[] input = new float[1024];
   private int inputPos;
   private float peakL;
   private float peakR;
   private double sumSquares;
   private int sumCount;
   private final float[] smoothBands = new float[8];
   private final float[] bandMax = new float[8];
   private final float[] energyHistory = new float[43];
   private int historyPos;
   private int historyFill;
   private long samplesSinceBeat = 4611686018427387903L;
   private int beatCount;
   private float beatPulse;
   private final float[] intervals = new float[8];
   private int intervalPos;
   private int intervalFill;
   private float level;
   private volatile AudioAnalysis latest = AudioAnalysis.SILENT;

   SpectrumAnalyzer(int sampleRate) {
      this.sampleRate = sampleRate;

      for(int i = 0; i < 1024; ++i) {
         this.window[i] = (float)(0.5D - 0.5D * Math.cos((Math.PI * 2D) * (double)i / 1023.0D));
      }

      Arrays.fill(this.bandMax, 0.05F);
   }

   AudioAnalysis latest() {
      return this.latest;
   }

   void feed(float[] stereo, int frames) {
      for(int i = 0; i < frames; ++i) {
         float f = stereo[i * 2];
         float f1 = stereo[i * 2 + 1];
         this.peakL = Math.max(this.peakL, Math.abs(f));
         this.peakR = Math.max(this.peakR, Math.abs(f1));
         float f2 = (f + f1) * 0.5F;
         this.sumSquares += (double)(f2 * f2);
         ++this.sumCount;
         this.input[this.inputPos++] = f2;
         if (this.inputPos == 1024) {
            this.analyze();
            this.inputPos = 0;
         }
      }

      this.samplesSinceBeat += (long)frames;
   }

   void feedSilence(int frames) {
      float f = (float)Math.pow(0.5D, (double)frames / ((double)this.sampleRate * 0.15D));

      for(int i = 0; i < this.smoothBands.length; ++i) {
         this.smoothBands[i] *= f;
      }

      this.beatPulse *= f;
      this.level *= f;
      this.latest = new AudioAnalysis((float[])this.smoothBands.clone(), this.level, 0.0F, 0.0F, this.beatCount, this.beatPulse, this.latest.bpm());
   }

   private void analyze() {
      for(int i = 0; i < 1024; ++i) {
         this.re[i] = this.input[i] * this.window[i];
         this.im[i] = 0.0F;
      }

      fft(this.re, this.im);
      float f2 = (float)this.sampleRate / 1024.0F;
      float[] afloat = new float[8];

      for(int j = 0; j < 8; ++j) {
         int k = Math.max(1, (int)(BAND_EDGES[j] / f2));
         int l = Math.min(512, Math.max(k + 1, (int)(BAND_EDGES[j + 1] / f2)));
         double d0 = 0.0D;

         for(int j1 = k; j1 < l; ++j1) {
            d0 += (double)(this.re[j1] * this.re[j1] + this.im[j1] * this.im[j1]);
         }

         float f6 = (float)Math.sqrt(d0 / (double)(l - k));
         this.bandMax[j] = Math.max(this.bandMax[j] * 0.9995F, f6);
         float f = Math.min(1.0F, f6 / Math.max(this.bandMax[j], 1.0E-4F));
         this.smoothBands[j] = f > this.smoothBands[j] ? f : this.smoothBands[j] * 0.85F + f * 0.15F;
         afloat[j] = this.smoothBands[j];
      }

      int k1 = Math.max(1, (int)(40.0F / f2));
      int l1 = Math.max(k1 + 1, (int)(150.0F / f2));
      float f3 = 0.0F;

      for(int i2 = k1; i2 < l1; ++i2) {
         f3 += this.re[i2] * this.re[i2] + this.im[i2] * this.im[i2];
      }

      float f4 = 0.0F;

      for(int i1 = 0; i1 < this.historyFill; ++i1) {
         f4 += this.energyHistory[i1];
      }

      f4 = this.historyFill > 0 ? f4 / (float)this.historyFill : f3;
      float f5 = 0.0F;

      for(int j2 = 0; j2 < this.historyFill; ++j2) {
         float f8 = this.energyHistory[j2] - f4;
         f5 += f8 * f8;
      }

      f5 = this.historyFill > 0 ? f5 / (float)this.historyFill : 0.0F;
      float f7 = (float)Math.max(1.25D, 1.55D - 0.0025714D * (double)f5 / Math.max((double)(f4 * f4), 1.0E-9D) * 100.0D);
      long k2 = (long)this.sampleRate * 280L / 1000L;
      if (this.historyFill >= 21 && f3 > f7 * f4 && f3 > 0.001F && this.samplesSinceBeat > k2) {
         float f1 = (float)this.samplesSinceBeat / (float)this.sampleRate;
         if (f1 < 2.0F) {
            this.intervals[this.intervalPos] = f1;
            this.intervalPos = (this.intervalPos + 1) % this.intervals.length;
            this.intervalFill = Math.min(this.intervalFill + 1, this.intervals.length);
         }

         this.samplesSinceBeat = 0L;
         ++this.beatCount;
         this.beatPulse = 1.0F;
      } else {
         this.beatPulse *= 0.86F;
      }

      this.energyHistory[this.historyPos] = f3;
      this.historyPos = (this.historyPos + 1) % 43;
      this.historyFill = Math.min(this.historyFill + 1, 43);
      float f9 = (float)Math.sqrt(this.sumSquares / (double)Math.max(1, this.sumCount));
      this.level = Math.min(1.0F, f9 * 2.5F);
      this.sumSquares = 0.0D;
      this.sumCount = 0;
      this.latest = new AudioAnalysis(afloat, this.level, Math.min(1.0F, this.peakL), Math.min(1.0F, this.peakR), this.beatCount, this.beatPulse, this.estimateBpm());
      this.peakL = 0.0F;
      this.peakR = 0.0F;
   }

   private float estimateBpm() {
      if (this.intervalFill < 4) {
         return 0.0F;
      } else {
         float[] afloat = Arrays.copyOf(this.intervals, this.intervalFill);
         Arrays.sort(afloat);
         float f = afloat[afloat.length / 2];
         if (f <= 0.0F) {
            return 0.0F;
         } else {
            float f1;
            for(f1 = 60.0F / f; f1 < 70.0F; f1 *= 2.0F) {
            }

            while(f1 > 180.0F) {
               f1 /= 2.0F;
            }

            return f1;
         }
      }
   }

   static void fft(float[] re, float[] im) {
      int i = re.length;
      int j = 1;

      for(int k = 0; j < i; ++j) {
         int l;
         for(l = i >> 1; (k & l) != 0; l >>= 1) {
            k ^= l;
         }

         k ^= l;
         if (j < k) {
            float f = re[j];
            re[j] = re[k];
            re[k] = f;
            f = im[j];
            im[j] = im[k];
            im[k] = f;
         }
      }

      for(int i2 = 2; i2 <= i; i2 <<= 1) {
         double d0 = (-Math.PI * 2D) / (double)i2;
         float f7 = (float)Math.cos(d0);
         float f1 = (float)Math.sin(d0);

         for(int i1 = 0; i1 < i; i1 += i2) {
            float f2 = 1.0F;
            float f3 = 0.0F;

            for(int j1 = 0; j1 < i2 / 2; ++j1) {
               int k1 = i1 + j1;
               int l1 = i1 + j1 + i2 / 2;
               float f4 = re[l1] * f2 - im[l1] * f3;
               float f5 = re[l1] * f3 + im[l1] * f2;
               re[l1] = re[k1] - f4;
               im[l1] = im[k1] - f5;
               re[k1] += f4;
               im[k1] += f5;
               float f6 = f2 * f7 - f3 * f1;
               f3 = f2 * f1 + f3 * f7;
               f2 = f6;
            }
         }
      }

   }
}
