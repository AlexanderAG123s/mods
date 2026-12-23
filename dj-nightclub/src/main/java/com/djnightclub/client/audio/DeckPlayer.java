package com.djnightclub.client.audio;

import com.djnightclub.DJNightclub;
import com.djnightclub.util.ErrorText;
import java.io.IOException;

final class DeckPlayer {
   private static final int CHUNK = 2048;
   static final int HISTORY_SECONDS = 8;
   private static final double MAX_SCRATCH_SPEED = 8.0D;
   private AudioDecoder decoder;
   private String trackId = "";
   private int srcChannels;
   private double step;
   volatile float tempo = 1.0F;
   volatile long loopStartMs;
   volatile long loopEndMs;
   private float[] decodeBuf = new float[0];
   private float[] buf = new float[4104];
   private int bufFrames;
   private double readPos;
   private long baseFrame;
   private boolean eof;
   private boolean playing;
   private float lastGain;
   private float lastDryGain;
   final ChannelDsp dsp = new ChannelDsp(44100);
   private float[] work = new float[2048];
   private boolean scratching;
   private boolean scratchWasPlaying;
   private double scratchPos;
   private float scratchEnv;
   volatile double scratchTarget;
   volatile double scratchTau = 0.03D;
   volatile String statusTrack = "";
   volatile long statusPositionMs;
   volatile long statusLengthMs = -1L;
   volatile boolean statusPlaying;
   volatile boolean statusLoaded;
   volatile String statusError = "";
   volatile float statusPeak;
   volatile boolean statusBuffering;

   void attach(String id, AudioDecoder dec, int outputRate) {
      this.detach();
      this.decoder = dec;
      this.trackId = id;
      this.srcChannels = dec.channels();
      this.step = (double)dec.sampleRate() / (double)outputRate;
      this.decodeBuf = new float[2048 * this.srcChannels];
      this.bufFrames = 0;
      this.readPos = 0.0D;
      this.baseFrame = 0L;
      this.eof = false;
      this.playing = false;
      this.lastGain = 0.0F;
      this.statusTrack = id;
      this.statusLengthMs = dec.lengthMs();
      this.statusPositionMs = 0L;
      this.statusLoaded = true;
      this.statusPlaying = false;
      this.statusError = "";
   }

   void fail(String id, String message) {
      this.detach();
      this.trackId = id;
      this.statusTrack = id;
      this.statusError = message;
   }

   void detach() {
      if (this.decoder != null) {
         try {
            this.decoder.close();
         } catch (Throwable throwable) {
            DJNightclub.LOGGER.warn("Error al cerrar el decodificador de {}", this.trackId, throwable);
         }
      }

      this.decoder = null;
      this.trackId = "";
      this.playing = false;
      this.statusTrack = "";
      this.statusLoaded = false;
      this.statusPlaying = false;
      this.statusPositionMs = 0L;
      this.statusLengthMs = -1L;
      this.statusError = "";
      this.statusBuffering = false;
   }

   String trackId() {
      return this.trackId;
   }

   boolean hasDecoder() {
      return this.decoder != null;
   }

   boolean isPlaying() {
      if (this.scratching) {
         return this.decoder != null;
      } else {
         return this.playing && this.decoder != null && (!this.eof || !(this.readPos + 1.0D >= (double)this.bufFrames));
      }
   }

   boolean isScratching() {
      return this.scratching;
   }

   void scratchStart(long targetMs, double tau) {
      if (this.decoder != null && this.decoder.lengthFrames() >= 0L) {
         if (!this.scratching) {
            this.scratchWasPlaying = this.playing;
            this.scratchPos = (double)this.baseFrame + this.readPos;
            this.scratchEnv = 0.0F;
         }

         this.scratching = true;
         this.scratchTau = tau;
         this.scratchTarget = (double)(Math.max(0L, targetMs) * (long)this.decoder.sampleRate()) / 1000.0D;
         this.statusPlaying = true;
      }
   }

   void scratchTargetMs(long ms) {
      if (this.decoder != null) {
         this.scratchTarget = (double)(Math.max(0L, ms) * (long)this.decoder.sampleRate()) / 1000.0D;
      }

   }

   void scratchEnd() {
      if (this.scratching) {
         this.scratching = false;
         double d0 = this.scratchPos;
         if (d0 >= (double)this.baseFrame && d0 < (double)(this.baseFrame + (long)this.bufFrames - 1L)) {
            this.readPos = d0 - (double)this.baseFrame;
         } else {
            this.seekMs((long)(d0 * 1000.0D / (double)this.decoder.sampleRate()));
         }

         this.playing = this.scratchWasPlaying;
         this.statusPlaying = this.playing;
         this.statusPositionMs = this.positionMs();
         this.lastGain = 0.0F;
         this.lastDryGain = 0.0F;
      }
   }

   private void renderScratch(int frames) {
      double d0 = 44100.0D;
      double d1 = 1.0D - Math.exp((double)(-frames) / (d0 * Math.max(0.005D, this.scratchTau)));
      double d2 = this.scratchPos;
      double d3 = (this.scratchTarget - d2) * d1;
      double d4 = this.step * 8.0D * (double)frames;
      d3 = Math.max(-d4, Math.min(d4, d3));
      double d5 = Math.max(0.0D, d2 + d3);
      if (this.decoder.lengthFrames() > 0L) {
         d5 = Math.min(d5, (double)this.decoder.lengthFrames());
      }

      double d6 = (d5 - d2) / (double)frames;
      float f = (float)Math.abs(d6 / this.step);
      float f1 = Math.min(1.0F, f / 0.15F);
      f1 = f1 * f1 * (3.0F - 2.0F * f1);
      float f2 = this.scratchEnv;
      float f3 = (f1 - f2) / (float)frames;

      for(int i = 0; i < frames; ++i) {
         double d7 = d2 + d6 * (double)i;

         double d8;
         for(d8 = d7 - (double)this.baseFrame; d8 + 1.0D >= (double)this.bufFrames && !this.eof; d8 = d7 - (double)this.baseFrame) {
            this.readPos = d8;
            if (!this.refill() && this.eof) {
               break;
            }
         }

         if (!(d8 < 0.0D) && !(d8 + 1.0D >= (double)this.bufFrames)) {
            int j = (int)d8;
            float f4 = (float)(d8 - (double)j);
            int k = j * 2;
            int l = k + 2;
            float f5 = f2 + f3 * (float)i;
            this.work[i * 2] = (this.buf[k] + (this.buf[l] - this.buf[k]) * f4) * f5;
            this.work[i * 2 + 1] = (this.buf[k + 1] + (this.buf[l + 1] - this.buf[k + 1]) * f4) * f5;
         } else {
            this.work[i * 2] = 0.0F;
            this.work[i * 2 + 1] = 0.0F;
         }
      }

      this.scratchEnv = f1;
      this.scratchPos = d5;
      this.readPos = d5 - (double)this.baseFrame;
      this.statusPositionMs = (long)(d5 * 1000.0D / (double)this.decoder.sampleRate());
   }

   void setPlaying(boolean p) {
      this.playing = p && this.decoder != null;
      this.statusPlaying = this.playing;
   }

   void seekMs(long ms) {
      if (this.decoder != null) {
         long i = Math.max(0L, ms) * (long)this.decoder.sampleRate() / 1000L;
         if (this.decoder.lengthFrames() > 0L) {
            i = Math.min(i, this.decoder.lengthFrames());
         }

         try {
            this.decoder.seek(i);
            this.baseFrame = i;
            this.bufFrames = 0;
            this.readPos = 0.0D;
            this.eof = false;
            this.lastGain = 0.0F;
            this.lastDryGain = 0.0F;
            this.statusPositionMs = this.positionMs();
         } catch (IOException ioexception) {
            DJNightclub.LOGGER.warn("No se pudo saltar en {}: {}", this.trackId, ioexception.getMessage());
            this.statusError = ioexception.getMessage();
         }

      }
   }

   long positionMs() {
      return this.decoder == null ? 0L : (long)(((double)this.baseFrame + this.readPos) * 1000.0D / (double)this.decoder.sampleRate());
   }

   void render(float[] out, float[] dry, int frames, float gain, float dryGain) {
      this.render(out, dry, frames, gain, dryGain, true);
   }

   void render(float[] out, float[] dry, int frames, float gain, float dryGain, boolean feedDry) {
      if (!this.isPlaying()) {
         this.lastGain = 0.0F;
         this.lastDryGain = 0.0F;
         this.statusPlaying = false;
         this.statusPeak *= 0.85F;
      } else {
         if (this.work.length < frames * 2) {
            this.work = new float[frames * 2];
         }

         int i = 0;
         if (this.scratching) {
            this.renderScratch(frames);
            i = frames;
         }

         double d0 = this.step * (double)this.tempo;
         long j = this.loopStartMs;
         long k = this.loopEndMs;
         double d1 = -1.0D;
         double d2 = -1.0D;
         if (k > j && this.decoder != null) {
            d1 = (double)(j * (long)this.decoder.sampleRate()) / 1000.0D;
            d2 = (double)(k * (long)this.decoder.sampleRate()) / 1000.0D;
         }

         while(i < frames) {
            if (d2 > 0.0D && (double)this.baseFrame + this.readPos >= d2) {
               this.wrapLoop(d1, d2);
            }

            if (this.readPos + 1.0D >= (double)this.bufFrames && !this.refill()) {
               break;
            }

            int l = (int)this.readPos;
            float f = (float)(this.readPos - (double)l);
            int i1 = l * 2;
            int j1 = i1 + 2;
            this.work[i * 2] = this.buf[i1] + (this.buf[j1] - this.buf[i1]) * f;
            this.work[i * 2 + 1] = this.buf[i1 + 1] + (this.buf[j1 + 1] - this.buf[i1 + 1]) * f;
            this.readPos += d0;
            ++i;
         }

         this.dsp.process(this.work, i);
         float f6 = this.lastGain;
         float f7 = (gain - f6) / (float)frames;
         float f8 = this.lastDryGain;
         float f9 = (dryGain - f8) / (float)frames;
         float f1 = this.statusPeak * 0.85F;

         for(int k1 = 0; k1 < i; ++k1) {
            float f2 = this.work[k1 * 2];
            float f3 = this.work[k1 * 2 + 1];
            float f4 = f6 + f7 * (float)k1;
            float f5 = f8 + f9 * (float)k1;
            f1 = Math.max(f1, Math.max(Math.abs(f2), Math.abs(f3)) * f5);
            out[k1 * 2] += f2 * f4;
            out[k1 * 2 + 1] += f3 * f4;
            if (feedDry) {
               dry[k1 * 2] += f2 * f5;
               dry[k1 * 2 + 1] += f3 * f5;
            }
         }

         this.statusPeak = Math.min(1.0F, f1);
         this.lastGain = gain;
         this.lastDryGain = dryGain;
         if (!this.scratching) {
            this.statusPositionMs = this.positionMs();
         }

         boolean flag;
         label57: {
            AudioDecoder audiodecoder = this.decoder;
            if (audiodecoder instanceof LiveStreamDecoder) {
               LiveStreamDecoder livestreamdecoder = (LiveStreamDecoder)audiodecoder;
               if (livestreamdecoder.isBuffering()) {
                  flag = true;
                  break label57;
               }
            }

            flag = false;
         }

         this.statusBuffering = flag;
         if (!this.scratching && this.eof && this.readPos + 1.0D >= (double)this.bufFrames) {
            this.playing = false;
            this.statusPlaying = false;
         }

      }
   }

   private void wrapLoop(double start, double end) {
      double d0 = start + ((double)this.baseFrame + this.readPos - end) % (end - start);
      if (d0 >= (double)this.baseFrame && d0 < (double)(this.baseFrame + (long)this.bufFrames - 1L)) {
         this.readPos = d0 - (double)this.baseFrame;
      } else {
         this.seekMs((long)(d0 * 1000.0D / (double)this.decoder.sampleRate()));
      }

   }

   private boolean refill() {
      if (this.eof) {
         return false;
      } else {
         int i = (int)this.readPos - this.decoder.sampleRate() * 8;
         if (i < this.decoder.sampleRate() * 2) {
            i = 0;
         }

         int j = Math.max(0, this.bufFrames - i);
         if (i > 0) {
            System.arraycopy(this.buf, i * 2, this.buf, 0, j * 2);
            this.baseFrame += (long)i;
            this.readPos -= (double)i;
            this.bufFrames = j;
         }

         int k;
         try {
            k = this.decoder.read(this.decodeBuf, 2048);
         } catch (RuntimeException | IOException ioexception) {
            DJNightclub.LOGGER.warn("Error al decodificar {}: {}", this.trackId, ioexception.getMessage());
            this.statusError = ErrorText.isEncoded(ioexception.getMessage()) ? ioexception.getMessage() : ErrorText.encode("dj_nightclub.err.decode", String.valueOf((Object)ioexception.getMessage()));
            k = 0;
         }

         if (k <= 0) {
            this.eof = true;
            return this.readPos + 1.0D < (double)this.bufFrames;
         } else {
            int l = (this.bufFrames + k) * 2;
            if (this.buf.length < l) {
               float[] afloat = new float[l];
               System.arraycopy(this.buf, 0, afloat, 0, this.bufFrames * 2);
               this.buf = afloat;
            }

            int j1 = this.bufFrames * 2;
            if (this.srcChannels == 1) {
               for(int i1 = 0; i1 < k; ++i1) {
                  float f = this.decodeBuf[i1];
                  this.buf[j1++] = f;
                  this.buf[j1++] = f;
               }
            } else {
               for(int k1 = 0; k1 < k; ++k1) {
                  int l1 = k1 * this.srcChannels;
                  this.buf[j1++] = this.decodeBuf[l1];
                  this.buf[j1++] = this.decodeBuf[l1 + 1];
               }
            }

            this.bufFrames += k;
            return this.readPos + 1.0D < (double)this.bufFrames;
         }
      }
   }
}
