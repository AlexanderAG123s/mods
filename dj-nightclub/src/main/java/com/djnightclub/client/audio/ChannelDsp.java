package com.djnightclub.client.audio;

import com.djnightclub.dj.ChannelSettings;
import com.djnightclub.dj.DeckFx;
import java.util.Arrays;

final class ChannelDsp {
   private final float rate;
   private volatile ChannelSettings settings = ChannelSettings.DEFAULT;
   private ChannelSettings applied;
   private DeckFx activeFx = DeckFx.NONE;
   private float gainLin = 1.0F;
   private final ChannelDsp.Biquad[] lowShelf = new ChannelDsp.Biquad[]{new ChannelDsp.Biquad(), new ChannelDsp.Biquad()};
   private final ChannelDsp.Biquad[] midPeak = new ChannelDsp.Biquad[]{new ChannelDsp.Biquad(), new ChannelDsp.Biquad()};
   private final ChannelDsp.Biquad[] highShelf = new ChannelDsp.Biquad[]{new ChannelDsp.Biquad(), new ChannelDsp.Biquad()};
   private final ChannelDsp.Biquad[] filter = new ChannelDsp.Biquad[]{new ChannelDsp.Biquad(), new ChannelDsp.Biquad()};
   private final ChannelDsp.Biquad[] filter2 = new ChannelDsp.Biquad[]{new ChannelDsp.Biquad(), new ChannelDsp.Biquad()};
   private boolean eqFlat = true;
   private boolean filterOn;
   private final float[][] delay;
   private int delayPos;
   private double lfoPhase;
   private final ChannelDsp.Reverb[] reverb = new ChannelDsp.Reverb[]{new ChannelDsp.Reverb(0), new ChannelDsp.Reverb(23)};
   private double gatePhase;
   private float gateEnv = 1.0F;
   private final float[] crushHold = new float[2];
   private int crushCounter;
   private final float[][] phaserZ = new float[2][4];
   private final float[] phaserFb = new float[2];
   private double phaserPhase;

   ChannelDsp(int sampleRate) {
      this.rate = (float)sampleRate;
      this.delay = new float[2][sampleRate * 2];
   }

   void setSettings(ChannelSettings s) {
      this.settings = s == null ? ChannelSettings.DEFAULT : s;
   }

   ChannelSettings settings() {
      return this.settings;
   }

   static double eqDb(float v) {
      if (v >= 0.5F) {
         return (double)((v - 0.5F) * 2.0F * 6.0F);
      } else {
         return v <= 0.02F ? -60.0D : -36.0D * Math.pow((0.5D - (double)v) * 2.0D, 1.3D);
      }
   }

   static double gainDb(float v) {
      return (double)((v - 0.5F) * 24.0F);
   }

   private void updateCoefficients(ChannelSettings s) {
      this.gainLin = (float)Math.pow(10.0D, gainDb(s.gain()) / 20.0D);
      double d0 = eqDb(s.low());
      double d1 = eqDb(s.mid());
      double d2 = eqDb(s.high());
      this.eqFlat = Math.abs(d0) < 0.05D && Math.abs(d1) < 0.05D && Math.abs(d2) < 0.05D;

      for(int i = 0; i < 2; ++i) {
         this.lowShelf[i].lowShelf((double)this.rate, 200.0D, d0);
         this.midPeak[i].peaking((double)this.rate, 1000.0D, 0.8D, d1);
         this.highShelf[i].highShelf((double)this.rate, 5000.0D, d2);
      }

      float f = s.filter();
      this.filterOn = Math.abs(f - 0.5F) > 0.03F;
      if (this.filterOn) {
         double d3 = Math.min(1.0D, Math.abs((double)f - 0.5D) * 2.0D);
         double d4 = 0.9D + 3.0D * d3;

         for(int j = 0; j < 2; ++j) {
            if (f < 0.5F) {
               double d5 = 20000.0D * Math.pow(0.01D, (0.5D - (double)f) * 2.0D);
               this.filter[j].lowPass((double)this.rate, d5, d4);
               this.filter2[j].lowPass((double)this.rate, d5, 0.7D);
            } else {
               double d6 = 20.0D * Math.pow(250.0D, ((double)f - 0.5D) * 2.0D);
               this.filter[j].highPass((double)this.rate, d6, d4);
               this.filter2[j].highPass((double)this.rate, d6, 0.7D);
            }
         }
      }

      if (s.fx() != this.activeFx) {
         this.resetFx();
         this.activeFx = s.fx();
      }

      this.applied = s;
   }

   private void resetFx() {
      for(float[] afloat : this.delay) {
         Arrays.fill(afloat, 0.0F);
      }

      for(ChannelDsp.Reverb channeldsp$reverb : this.reverb) {
         channeldsp$reverb.clear();
      }

      this.gateEnv = 1.0F;
      this.crushCounter = 0;

      for(float[] afloat1 : this.phaserZ) {
         Arrays.fill(afloat1, 0.0F);
      }

      Arrays.fill(this.phaserFb, 0.0F);
   }

   void process(float[] buf, int frames) {
      ChannelSettings channelsettings = this.settings;
      if (channelsettings != this.applied) {
         this.updateCoefficients(channelsettings);
      }

      for(int i = 0; i < frames; ++i) {
         for(int j = 0; j < 2; ++j) {
            float f = buf[i * 2 + j] * this.gainLin;
            if (!this.eqFlat) {
               f = this.highShelf[j].process(this.midPeak[j].process(this.lowShelf[j].process(f)));
            }

            if (this.filterOn) {
               f = this.filter2[j].process(this.filter[j].process(f));
            }

            buf[i * 2 + j] = f;
         }
      }

      if (this.activeFx != DeckFx.NONE && channelsettings.fxMix() > 0.001F) {
         this.applyFx(buf, frames, channelsettings);
      }

   }

   private void applyFx(float[] buf, int frames, ChannelSettings s) {
      float f = s.fxMix();
      float f1 = s.fxParam();
      int i = this.delay[0].length;
      switch (this.activeFx) {
         case ECHO:
            int j1 = (int)((0.06F + f1 * 0.9F) * this.rate);

            for(int l1 = 0; l1 < frames; ++l1) {
               int l2 = (this.delayPos - j1 + i) % i;

               for(int l3 = 0; l3 < 2; ++l3) {
                  float f14 = buf[l1 * 2 + l3];
                  float f15 = this.delay[l3][l2];
                  this.delay[l3][this.delayPos] = f14 + f15 * 0.45F;
                  buf[l1 * 2 + l3] = f14 * (1.0F - 0.35F * f) + f15 * f;
               }

               this.delayPos = (this.delayPos + 1) % i;
            }
            break;
         case FLANGER:
            double d4 = 0.05D + (double)f1 * 2.0D;

            for(int k2 = 0; k2 < frames; ++k2) {
               this.lfoPhase += d4 / (double)this.rate;
               if (this.lfoPhase > 1.0D) {
                  --this.lfoPhase;
               }

               double d5 = 1.0D + 5.0D * (0.5D + 0.5D * Math.sin(this.lfoPhase * Math.PI * 2.0D));
               double d6 = d5 * (double)this.rate / 1000.0D;

               for(int i4 = 0; i4 < 2; ++i4) {
                  double d7 = (double)this.delayPos - d6 - (double)(i4 == 1 ? 7 : 0);
                  int j4 = (int)Math.floor(d7);
                  float f16 = (float)(d7 - (double)j4);
                  float f17 = this.delay[i4][(j4 % i + i) % i];
                  float f18 = this.delay[i4][((j4 + 1) % i + i) % i];
                  float f7 = f17 + (f18 - f17) * f16;
                  float f8 = buf[k2 * 2 + i4];
                  this.delay[i4][this.delayPos] = f8 + f7 * 0.55F;
                  buf[k2 * 2 + i4] = f8 * (1.0F - 0.5F * f) + f7 * f;
               }

               this.delayPos = (this.delayPos + 1) % i;
            }
            break;
         case REVERB:
            float f10 = 0.7F + f1 * 0.28F;

            for(int k1 = 0; k1 < frames; ++k1) {
               float f11 = (buf[k1 * 2] + buf[k1 * 2 + 1]) * 0.5F;

               for(int k3 = 0; k3 < 2; ++k3) {
                  float f13 = this.reverb[k3].process(f11, f10);
                  buf[k1 * 2 + k3] = buf[k1 * 2 + k3] * (1.0F - 0.4F * f) + f13 * f;
               }
            }
            break;
         case GATE:
            double d3 = 2.0D + (double)f1 * 14.0D;

            for(int j2 = 0; j2 < frames; ++j2) {
               this.gatePhase += d3 / (double)this.rate;
               if (this.gatePhase > 1.0D) {
                  --this.gatePhase;
               }

               float f12 = this.gatePhase < 0.5D ? 1.0F : 0.0F;
               this.gateEnv += (f12 - this.gateEnv) * 0.01F;
               float f2 = 1.0F - f + f * this.gateEnv;
               buf[j2 * 2] *= f2;
               buf[j2 * 2 + 1] *= f2;
            }
            break;
         case CRUSH:
            float f9 = (float)Math.pow(2.0D, (double)(16.0F - f1 * 12.0F)) / 2.0F;
            int j = 1 + (int)(f1 * 15.0F);

            for(int i2 = 0; i2 < frames; ++i2) {
               if (this.crushCounter++ % j == 0) {
                  for(int i3 = 0; i3 < 2; ++i3) {
                     this.crushHold[i3] = (float)Math.round(buf[i2 * 2 + i3] * f9) / f9;
                  }
               }

               for(int j3 = 0; j3 < 2; ++j3) {
                  buf[i2 * 2 + j3] = buf[i2 * 2 + j3] * (1.0F - f) + this.crushHold[j3] * f;
               }
            }
            break;
         case PHASER:
            double d0 = 0.08D + (double)f1 * 2.5D;

            for(int k = 0; k < frames; ++k) {
               this.phaserPhase += d0 / (double)this.rate;
               if (this.phaserPhase > 1.0D) {
                  --this.phaserPhase;
               }

               double d1 = 300.0D * Math.pow(10.0D, 0.5D + 0.5D * Math.sin(this.phaserPhase * Math.PI * 2.0D));
               double d2 = Math.tan(Math.PI * Math.min(d1, (double)this.rate * 0.45D) / (double)this.rate);
               float f3 = (float)((d2 - 1.0D) / (d2 + 1.0D));

               for(int l = 0; l < 2; ++l) {
                  float f4 = buf[k * 2 + l];
                  float f5 = f4 + this.phaserFb[l] * 0.55F;
                  float[] afloat = this.phaserZ[l];

                  for(int i1 = 0; i1 < 4; ++i1) {
                     float f6 = f3 * f5 + afloat[i1];
                     afloat[i1] = f5 - f3 * f6;
                     f5 = f6;
                  }

                  this.phaserFb[l] = Math.abs(f5) < 1.0E-20F ? 0.0F : f5;
                  buf[k * 2 + l] = f4 * (1.0F - 0.5F * f) + f5 * 0.5F * f + f4 * 0.5F * f;
               }
            }
      }

   }

   static final class Biquad {
      private double b0 = 1.0D;
      private double b1;
      private double b2;
      private double a1;
      private double a2;
      private double z1;
      private double z2;

      float process(float x) {
         double d0 = this.b0 * (double)x + this.z1;
         this.z1 = this.b1 * (double)x - this.a1 * d0 + this.z2;
         this.z2 = this.b2 * (double)x - this.a2 * d0;
         if (Math.abs(this.z1) < 1.0E-20D) {
            this.z1 = 0.0D;
         }

         if (Math.abs(this.z2) < 1.0E-20D) {
            this.z2 = 0.0D;
         }

         return (float)d0;
      }

      private void set(double nb0, double nb1, double nb2, double na0, double na1, double na2) {
         this.b0 = nb0 / na0;
         this.b1 = nb1 / na0;
         this.b2 = nb2 / na0;
         this.a1 = na1 / na0;
         this.a2 = na2 / na0;
      }

      void lowShelf(double fs, double f0, double db) {
         double d0 = Math.pow(10.0D, db / 40.0D);
         double d1 = (Math.PI * 2D) * f0 / fs;
         double d2 = Math.cos(d1);
         double d3 = Math.sin(d1);
         double d4 = d3 / 2.0D * Math.sqrt(2.0D);
         double d5 = 2.0D * Math.sqrt(d0) * d4;
         this.set(d0 * (d0 + 1.0D - (d0 - 1.0D) * d2 + d5), 2.0D * d0 * (d0 - 1.0D - (d0 + 1.0D) * d2), d0 * (d0 + 1.0D - (d0 - 1.0D) * d2 - d5), d0 + 1.0D + (d0 - 1.0D) * d2 + d5, -2.0D * (d0 - 1.0D + (d0 + 1.0D) * d2), d0 + 1.0D + (d0 - 1.0D) * d2 - d5);
      }

      void highShelf(double fs, double f0, double db) {
         double d0 = Math.pow(10.0D, db / 40.0D);
         double d1 = (Math.PI * 2D) * f0 / fs;
         double d2 = Math.cos(d1);
         double d3 = Math.sin(d1);
         double d4 = d3 / 2.0D * Math.sqrt(2.0D);
         double d5 = 2.0D * Math.sqrt(d0) * d4;
         this.set(d0 * (d0 + 1.0D + (d0 - 1.0D) * d2 + d5), -2.0D * d0 * (d0 - 1.0D + (d0 + 1.0D) * d2), d0 * (d0 + 1.0D + (d0 - 1.0D) * d2 - d5), d0 + 1.0D - (d0 - 1.0D) * d2 + d5, 2.0D * (d0 - 1.0D - (d0 + 1.0D) * d2), d0 + 1.0D - (d0 - 1.0D) * d2 - d5);
      }

      void peaking(double fs, double f0, double q, double db) {
         double d0 = Math.pow(10.0D, db / 40.0D);
         double d1 = (Math.PI * 2D) * f0 / fs;
         double d2 = Math.sin(d1) / (2.0D * q);
         double d3 = Math.cos(d1);
         this.set(1.0D + d2 * d0, -2.0D * d3, 1.0D - d2 * d0, 1.0D + d2 / d0, -2.0D * d3, 1.0D - d2 / d0);
      }

      void lowPass(double fs, double f0, double q) {
         double d0 = (Math.PI * 2D) * Math.min(f0, fs * 0.45D) / fs;
         double d1 = Math.sin(d0) / (2.0D * q);
         double d2 = Math.cos(d0);
         this.set((1.0D - d2) / 2.0D, 1.0D - d2, (1.0D - d2) / 2.0D, 1.0D + d1, -2.0D * d2, 1.0D - d1);
      }

      void highPass(double fs, double f0, double q) {
         double d0 = (Math.PI * 2D) * Math.min(f0, fs * 0.45D) / fs;
         double d1 = Math.sin(d0) / (2.0D * q);
         double d2 = Math.cos(d0);
         this.set((1.0D + d2) / 2.0D, -(1.0D + d2), (1.0D + d2) / 2.0D, 1.0D + d1, -2.0D * d2, 1.0D - d1);
      }
   }

   static final class Reverb {
      private static final int[] COMBS = new int[]{1116, 1188, 1277, 1356};
      private static final int[] ALLPASS = new int[]{556, 441};
      private final float[][] comb = new float[4][];
      private final float[] combStore = new float[4];
      private final int[] combPos = new int[4];
      private final float[][] ap = new float[2][];
      private final int[] apPos = new int[2];

      Reverb(int spread) {
         for(int i = 0; i < 4; ++i) {
            this.comb[i] = new float[COMBS[i] + spread];
         }

         for(int j = 0; j < 2; ++j) {
            this.ap[j] = new float[ALLPASS[j] + spread];
         }

      }

      void clear() {
         for(float[] afloat : this.comb) {
            Arrays.fill(afloat, 0.0F);
         }

         for(float[] afloat1 : this.ap) {
            Arrays.fill(afloat1, 0.0F);
         }

         Arrays.fill(this.combStore, 0.0F);
      }

      float process(float in, float room) {
         float f = 0.0F;
         float f1 = in * 0.3F;

         for(int i = 0; i < 4; ++i) {
            float f2 = this.comb[i][this.combPos[i]];
            this.combStore[i] = f2 * 0.7F + this.combStore[i] * 0.3F;
            this.comb[i][this.combPos[i]] = f1 + this.combStore[i] * room;
            this.combPos[i] = (this.combPos[i] + 1) % this.comb[i].length;
            f += f2;
         }

         for(int j = 0; j < 2; ++j) {
            float f3 = this.ap[j][this.apPos[j]];
            this.ap[j][this.apPos[j]] = f + f3 * 0.5F;
            this.apPos[j] = (this.apPos[j] + 1) % this.ap[j].length;
            f = f3 - f;
         }

         return f * 0.5F;
      }
   }
}
