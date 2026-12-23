package com.djnightclub.client.audio;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.core.BlockPos;

public final class TableChannel {
   final BlockPos pos;
   final DeckPlayer[] decks = new DeckPlayer[]{new DeckPlayer(), new DeckPlayer()};
   final SpectrumAnalyzer analyzer;
   volatile float volumeA = 0.8F;
   volatile float volumeB = 0.8F;
   volatile float crossfader = 0.5F;
   volatile float master = 0.8F;
   volatile float distanceGain = 1.0F;
   volatile BlockPos source;
   volatile float gameVolume = 1.0F;
   final int[] cueMode = new int[2];
   volatile float cueGain = 0.9F;
   final int[] appliedRevision = new int[]{Integer.MIN_VALUE, Integer.MIN_VALUE};
   final boolean[] scratching = new boolean[2];
   final long[] scratchUpdated = new long[2];
   final String[] requestedTrack = new String[]{"", ""};
   private final ConcurrentLinkedQueue<TableChannel.Voice> pendingPads = new ConcurrentLinkedQueue<>();
   private final ConcurrentLinkedQueue<Integer> releasedPads = new ConcurrentLinkedQueue<>();
   private final List<TableChannel.Voice> voices = new ArrayList<>();
   private static final int MAX_VOICES = 8;
   static final int RELEASE_FADE = 529;
   volatile boolean padsActive;
   volatile float occlusion;
   private float occlusionNow;
   private float[] own = new float[0];
   private final ChannelDsp.Biquad[] wallA = new ChannelDsp.Biquad[]{new ChannelDsp.Biquad(), new ChannelDsp.Biquad()};
   private final ChannelDsp.Biquad[] wallB = new ChannelDsp.Biquad[]{new ChannelDsp.Biquad(), new ChannelDsp.Biquad()};
   static final double WALL_CUTOFF = 250.0D;
   static final float WALL_GAIN = 0.55F;

   public boolean isScratching(int deck) {
      return this.scratching[deck];
   }

   void trigger(float[] mono, int pad, float gain, boolean loop) {
      this.pendingPads.add(new TableChannel.Voice(mono, pad, gain, loop));
      this.padsActive = true;
   }

   void release(int pad) {
      this.releasedPads.add(pad);
   }

   public boolean hasPads() {
      return this.padsActive;
   }

   TableChannel(BlockPos pos, int sampleRate) {
      for(int i = 0; i < 2; ++i) {
         this.wallA[i].lowPass(44100.0D, 250.0D, 0.707D);
         this.wallB[i].lowPass(44100.0D, 250.0D, 0.707D);
      }

      this.pos = pos.immutable();
      this.analyzer = new SpectrumAnalyzer(sampleRate);
   }

   public BlockPos pos() {
      return this.pos;
   }

   public static float crossfadeGain(int deck, float x) {
      double d0 = (double)x * Math.PI / 2.0D;
      return (float)(deck == 0 ? Math.cos(d0) : Math.sin(d0));
   }

   boolean isActive() {
      return this.decks[0].isPlaying() || this.decks[1].isPlaying() || this.padsActive;
   }

   void render(float[] out, float[] dry, int frames) {
      float f = this.crossfader;
      float f1 = this.master;
      float f2 = this.distanceGain * this.gameVolume;
      float f3 = this.volumeA * crossfadeGain(0, f) * f1;
      float f4 = this.volumeB * crossfadeGain(1, f) * f1;
      Arrays.fill(dry, 0, frames * 2, 0.0F);
      boolean flag = this.occlusion > 0.001F || this.occlusionNow > 0.001F;
      float[] afloat = out;
      if (flag) {
         if (this.own.length < frames * 2) {
            this.own = new float[frames * 2];
         }

         Arrays.fill(this.own, 0, frames * 2, 0.0F);
         afloat = this.own;
      }

      this.renderDeck(0, afloat, dry, frames, f3 * f2, f3);
      this.renderDeck(1, afloat, dry, frames, f4 * f2, f4);
      this.renderPads(afloat, dry, frames, f1 * f2, f1);
      if (flag) {
         this.muffle(this.own, out, frames);
      }

      SessionRecorder.tap(this.pos, dry, frames);
      if (this.isActive()) {
         this.analyzer.feed(dry, frames);
      } else {
         this.analyzer.feedSilence(frames);
      }

   }

   public float occlusion() {
      return this.occlusion;
   }

   void muffle(float[] in, float[] out, int frames) {
      float f = this.occlusion;

      for(int i = 0; i < frames; ++i) {
         this.occlusionNow += (f - this.occlusionNow) * 5.0E-5F;
         float f1 = this.occlusionNow;
         float f2 = 1.0F - 0.45F * f1;

         for(int j = 0; j < 2; ++j) {
            float f3 = in[i * 2 + j];
            float f4 = this.wallB[j].process(this.wallA[j].process(f3));
            out[i * 2 + j] += (f3 + (f4 - f3) * f1) * f2;
         }
      }

   }

   private void renderPads(float[] out, float[] dry, int frames, float gain, float dryGain) {
      Integer integer;
      while((integer = this.releasedPads.poll()) != null) {
         this.releaseVoices(integer);
      }

      TableChannel.Voice tablechannel$voice;
      for(; (tablechannel$voice = this.pendingPads.poll()) != null; this.voices.add(tablechannel$voice)) {
         if (tablechannel$voice.loop) {
            this.releaseVoices(tablechannel$voice.pad);
         }

         if (this.voices.size() >= 8) {
            this.voices.remove(0);
         }
      }

      for(int i = this.voices.size() - 1; i >= 0; --i) {
         if (mixVoice(this.voices.get(i), out, dry, frames, gain, dryGain)) {
            this.voices.remove(i);
         }
      }

      this.padsActive = !this.voices.isEmpty() || !this.pendingPads.isEmpty();
   }

   private void releaseVoices(int pad) {
      for(TableChannel.Voice tablechannel$voice : this.voices) {
         if (tablechannel$voice.pad == pad && tablechannel$voice.loop && tablechannel$voice.fade < 0) {
            tablechannel$voice.fade = 529;
         }
      }

   }

   static boolean mixVoice(TableChannel.Voice v, float[] out, float[] dry, int frames, float gain, float dryGain) {
      float[] afloat = v.data;
      if (afloat.length == 0) {
         return true;
      } else {
         for(int i = 0; i < frames; ++i) {
            if (v.pos >= afloat.length) {
               if (!v.loop || v.fade == 0) {
                  return true;
               }

               v.pos = 0;
            }

            float f = 1.0F;
            if (v.fade >= 0) {
               if (v.fade == 0) {
                  return true;
               }

               f = (float)(v.fade--) / 529.0F;
            }

            float f1 = afloat[v.pos++] * 0.8F * v.gain * f;
            out[i * 2] += f1 * gain;
            out[i * 2 + 1] += f1 * gain;
            dry[i * 2] += f1 * dryGain;
            dry[i * 2 + 1] += f1 * dryGain;
         }

         return !v.loop && v.pos >= afloat.length || v.fade == 0;
      }
   }

   private void renderDeck(int d, float[] out, float[] dry, int frames, float gain, float dryGain) {
      int i = this.cueMode[d];
      if (i == 0) {
         this.decks[d].render(out, dry, frames, gain, dryGain);
      } else if (i == 1) {
         this.decks[d].render(out, dry, frames, this.cueGain, dryGain);
      } else {
         this.decks[d].render(out, dry, frames, this.cueGain, this.cueGain, false);
      }

   }

   void releaseAll() {
      this.decks[0].detach();
      this.decks[1].detach();
   }

   public AudioAnalysis analysis() {
      return this.analyzer.latest();
   }

   public TableChannel.DeckStatus status(int deck) {
      DeckPlayer deckplayer = this.decks[deck];
      return new TableChannel.DeckStatus(deckplayer.statusTrack, deckplayer.statusLoaded, deckplayer.statusPlaying, deckplayer.statusPositionMs, deckplayer.statusLengthMs, deckplayer.statusError, deckplayer.statusPeak, deckplayer.statusBuffering);
   }

   public static record DeckStatus(String track, boolean loaded, boolean playing, long positionMs, long lengthMs, String error, float peak, boolean buffering) {
   }

   static final class Voice {
      final float[] data;
      final int pad;
      final float gain;
      boolean loop;
      int pos;
      int fade = -1;

      Voice(float[] data, int pad, float gain, boolean loop) {
         this.data = data;
         this.pad = pad;
         this.gain = gain;
         this.loop = loop;
      }
   }
}
