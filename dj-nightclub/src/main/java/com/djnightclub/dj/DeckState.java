package com.djnightclub.dj;

import com.djnightclub.share.SharedTracks;
import java.util.Arrays;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;

public final class DeckState {
   public static final long MS_PER_TICK = 50L;
   public static final float MIN_TEMPO = 0.75F;
   public static final float MAX_TEMPO = 1.25F;
   private SourceType source = SourceType.NONE;
   private String trackId = "";
   private String title = "";
   private long durationMs;
   private PlayState state = PlayState.STOPPED;
   private long anchorPositionMs;
   private long anchorTick;
   private float volume = 0.8F;
   private int revision;
   private boolean live;
   private float tempo = 1.0F;
   private String hash = "";
   private boolean shared;
   private ChannelSettings channel = ChannelSettings.DEFAULT;
   private long loopStartMs;
   private long loopEndMs;
   public static final int CUES = 8;
   private final long[] cues = new long[]{-1L, -1L, -1L, -1L, -1L, -1L, -1L, -1L};
   public static final int[] CUE_COLORS = new int[]{-50373, -26082, -7859, -8585392, -16718337, -12878849, -5226241, -55096};
   public static final long MIN_LOOP_MS = 15L;
   public static final long MAX_LOOP_MS = 32000L;
   private float bpm;
   private long firstBeatMs;
   private RepeatMode repeat = RepeatMode.OFF;
   private boolean autoNext;

   public SourceType source() {
      return this.source;
   }

   public String trackId() {
      return this.trackId;
   }

   public String title() {
      return this.title;
   }

   public long durationMs() {
      return this.durationMs;
   }

   public PlayState state() {
      return this.state;
   }

   public float volume() {
      return this.volume;
   }

   public int revision() {
      return this.revision;
   }

   public boolean isLive() {
      return this.live;
   }

   public float tempo() {
      return this.tempo;
   }

   public RepeatMode repeat() {
      return this.repeat;
   }

   public boolean autoNext() {
      return this.autoNext;
   }

   public void setRepeat(RepeatMode r) {
      this.repeat = r == null ? RepeatMode.OFF : r;
   }

   public void setAutoNext(boolean on) {
      this.autoNext = on;
   }

   public void setTempo(float t, long gameTime) {
      float f = Float.isFinite(t) ? Mth.clamp(t, 0.75F, 1.25F) : 1.0F;
      if (Math.abs(f - 1.0F) < 0.0015F) {
         f = 1.0F;
      }

      if (f != this.tempo && !this.live) {
         long i = this.positionMs(gameTime);
         this.tempo = f;
         this.reanchor(i, gameTime);
      }
   }

   public String hash() {
      return this.hash;
   }

   public boolean isShared() {
      return this.shared;
   }

   public void setShared(boolean s) {
      this.shared = s && SharedTracks.isValidHash(this.hash);
   }

   public boolean isPlayable() {
      return this.source == SourceType.LOCAL_FILE || this.source == SourceType.URL;
   }

   public ChannelSettings channel() {
      return this.channel;
   }

   public void setChannel(ChannelSettings settings) {
      this.channel = settings == null ? ChannelSettings.DEFAULT : settings;
   }

   public boolean hasTrack() {
      return this.source != SourceType.NONE;
   }

   public boolean isPlaying() {
      return this.state == PlayState.PLAYING;
   }

   public long positionMs(long gameTime) {
      long i = this.anchorPositionMs;
      if (this.state == PlayState.PLAYING) {
         i += Math.round((double)(Math.max(0L, gameTime - this.anchorTick) * 50L) * (double)this.tempo);
      }

      if (this.hasLoop() && i >= this.loopEndMs) {
         i = this.loopStartMs + (i - this.loopStartMs) % (this.loopEndMs - this.loopStartMs);
      }

      if (this.durationMs > 0L) {
         i = Math.min(i, this.durationMs);
      }

      return Math.max(0L, i);
   }

   public float bpm() {
      return this.bpm;
   }

   public long firstBeatMs() {
      return this.firstBeatMs;
   }

   public double beatMs() {
      return this.bpm > 0.0F ? 60000.0D / (double)this.bpm : 0.0D;
   }

   public long beatIndex(long gameTime) {
      if (!(this.bpm <= 0.0F) && this.isPlaying()) {
         long i = this.positionMs(gameTime) - this.firstBeatMs;
         return i < 0L ? -1L : (long)((double)i / this.beatMs());
      } else {
         return -1L;
      }
   }

   public void setBeatGrid(float newBpm, long first) {
      if (Float.isFinite(newBpm) && !(newBpm < 40.0F) && !(newBpm > 250.0F) && first >= 0L && this.isPlayable() && !this.live) {
         this.bpm = newBpm;
         this.firstBeatMs = this.durationMs > 0L ? Math.min(first, this.durationMs) : first;
      }
   }

   public boolean hasLoop() {
      return this.loopEndMs > this.loopStartMs;
   }

   public long loopStartMs() {
      return this.loopStartMs;
   }

   public long loopEndMs() {
      return this.loopEndMs;
   }

   public long cue(int i) {
      return i >= 0 && i < 8 ? this.cues[i] : -1L;
   }

   public void setLoop(long startMs, long lengthMs, long gameTime) {
      if (this.isTimed() && !this.live) {
         long i = Math.max(15L, Math.min(32000L, lengthMs));
         long j = this.positionMs(gameTime);
         long k = startMs <= j && startMs > j - i ? Math.max(0L, startMs) : j;
         long l = k + i;
         if (this.durationMs <= 0L || l <= this.durationMs) {
            this.reanchor(j, gameTime);
            this.loopStartMs = k;
            this.loopEndMs = l;
         }
      }
   }

   public void clearLoop(long gameTime) {
      if (this.hasLoop()) {
         long i = this.positionMs(gameTime);
         this.loopStartMs = this.loopEndMs = 0L;
         this.reanchor(i, gameTime);
      }
   }

   public void setCue(int i, long gameTime) {
      if (i >= 0 && i < 8 && this.isTimed() && !this.live) {
         this.cues[i] = this.positionMs(gameTime);
         ++this.revision;
      }

   }

   public void clearCue(int i) {
      if (i >= 0 && i < 8 && this.cues[i] >= 0L) {
         this.cues[i] = -1L;
         ++this.revision;
      }

   }

   public void setCues(long[] values) {
      if (this.isTimed() && !this.live) {
         for(int i = 0; i < 8; ++i) {
            long j = i < values.length ? values[i] : -1L;
            this.cues[i] = j < 0L || this.durationMs > 0L && j >= this.durationMs ? -1L : j;
         }

         ++this.revision;
      }
   }

   public void jumpToCue(int i, long gameTime) {
      if (i >= 0 && i < 8 && this.cues[i] >= 0L) {
         this.seek(this.cues[i], gameTime);
      }

   }

   private void clearLoopAndCues() {
      this.loopStartMs = this.loopEndMs = 0L;
      Arrays.fill(this.cues, -1L);
      this.bpm = 0.0F;
      this.firstBeatMs = 0L;
   }

   public String displayName() {
      String s;
      switch (this.source) {
         case LOCAL_FILE:
            s = TrackIds.displayName(this.trackId);
            break;
         case YOUTUBE:
            s = this.title.isEmpty() ? this.trackId : this.title;
            break;
         case URL:
            s = this.title.isEmpty() ? AudioUrls.defaultTitle(this.trackId) : this.title;
            break;
         case NONE:
            s = "";
            break;
         default:
            throw new IllegalStateException();
      }

      return s;
   }

   public void loadLocal(String id, long duration) {
      this.loadLocal(id, duration, "");
   }

   public void loadLocal(String id, long duration, String fileHash) {
      this.source = SourceType.LOCAL_FILE;
      this.trackId = id;
      this.title = "";
      this.live = false;
      this.hash = SharedTracks.isValidHash(fileHash) ? fileHash : "";
      this.shared = false;
      this.durationMs = Math.max(0L, duration);
      this.clearLoopAndCues();
      this.resetTo(PlayState.STOPPED, 0L, 0L);
   }

   public void setDuration(long ms) {
      if (this.source == SourceType.YOUTUBE && this.durationMs == 0L && ms > 0L) {
         this.durationMs = Math.min(ms, 86400000L);
      }

   }

   public void loadYouTube(String videoId, String videoTitle) {
      this.source = SourceType.YOUTUBE;
      this.trackId = videoId;
      this.title = YouTubeLinks.sanitizeTitle(videoTitle);
      this.live = false;
      this.hash = "";
      this.shared = false;
      this.durationMs = 0L;
      this.clearLoopAndCues();
      this.resetTo(PlayState.STOPPED, 0L, 0L);
   }

   public void loadUrl(String url, String urlTitle, long duration, boolean isLive) {
      this.source = SourceType.URL;
      this.trackId = url;
      this.title = YouTubeLinks.sanitizeTitle(urlTitle);
      this.live = isLive;
      this.hash = "";
      this.shared = false;
      this.durationMs = isLive ? 0L : Math.max(0L, duration);
      this.clearLoopAndCues();
      this.resetTo(PlayState.STOPPED, 0L, 0L);
   }

   public void eject() {
      this.source = SourceType.NONE;
      this.trackId = "";
      this.title = "";
      this.live = false;
      this.hash = "";
      this.shared = false;
      this.durationMs = 0L;
      this.clearLoopAndCues();
      this.resetTo(PlayState.STOPPED, 0L, 0L);
   }

   private boolean isTimed() {
      return this.isPlayable() || this.source == SourceType.YOUTUBE;
   }

   public void play(long gameTime) {
      if (this.isTimed() && this.state != PlayState.PLAYING) {
         if (this.live) {
            this.resetTo(PlayState.PLAYING, 0L, gameTime);
         } else {
            long i = this.positionMs(gameTime);
            if (this.durationMs > 0L && i >= this.durationMs) {
               i = 0L;
            }

            this.resetTo(PlayState.PLAYING, i, gameTime);
         }
      }
   }

   public void pause(long gameTime) {
      if (this.state == PlayState.PLAYING) {
         this.resetTo(PlayState.PAUSED, this.positionMs(gameTime), gameTime);
      }
   }

   public void stop() {
      this.loopStartMs = this.loopEndMs = 0L;
      this.resetTo(PlayState.STOPPED, 0L, 0L);
   }

   public void seek(long positionMs, long gameTime) {
      if (this.isTimed() && !this.live) {
         long i = this.durationMs > 0L ? this.durationMs : Long.MAX_VALUE;
         long j = Math.max(0L, Math.min(i, positionMs));
         if (this.hasLoop() && (j < this.loopStartMs || j >= this.loopEndMs)) {
            this.loopStartMs = this.loopEndMs = 0L;
         }

         this.resetTo(this.state, j, gameTime);
      }
   }

   public void setVolume(float v) {
      this.volume = Float.isNaN(v) ? 0.8F : Mth.clamp(v, 0.0F, 1.0F);
   }

   public boolean tickEnd(long gameTime) {
      if (this.state == PlayState.PLAYING && this.durationMs > 0L && this.positionMs(gameTime) >= this.durationMs) {
         this.stop();
         return true;
      } else {
         return false;
      }
   }

   private void reanchor(long pos, long tick) {
      this.anchorPositionMs = pos;
      this.anchorTick = tick;
   }

   private void resetTo(PlayState newState, long pos, long tick) {
      this.state = newState;
      this.anchorPositionMs = pos;
      this.anchorTick = tick;
      ++this.revision;
   }

   public CompoundTag save() {
      CompoundTag compoundtag = new CompoundTag();
      compoundtag.putInt("Source", this.source.ordinal());
      compoundtag.putString("Track", this.trackId);
      compoundtag.putString("Title", this.title);
      compoundtag.putLong("Duration", this.durationMs);
      compoundtag.putInt("State", this.state.ordinal());
      compoundtag.putLong("AnchorPos", this.anchorPositionMs);
      compoundtag.putLong("AnchorTick", this.anchorTick);
      compoundtag.putFloat("Volume", this.volume);
      compoundtag.putInt("Rev", this.revision);
      compoundtag.put("Channel", this.channel.save());
      compoundtag.putBoolean("Live", this.live);
      compoundtag.putFloat("Tempo", this.tempo);
      compoundtag.putString("Hash", this.hash);
      compoundtag.putBoolean("Shared", this.shared);
      compoundtag.putLong("LoopStart", this.loopStartMs);
      compoundtag.putLong("LoopEnd", this.loopEndMs);
      compoundtag.putLongArray("Cues", (long[])this.cues.clone());
      compoundtag.putFloat("Bpm", this.bpm);
      compoundtag.putLong("FirstBeat", this.firstBeatMs);
      compoundtag.putInt("Repeat", this.repeat.ordinal());
      compoundtag.putBoolean("AutoNext", this.autoNext);
      return compoundtag;
   }

   public void load(CompoundTag t) {
      this.source = SourceType.byId(t.getInt("Source"));
      this.trackId = t.getString("Track");
      this.title = YouTubeLinks.sanitizeTitle(t.getString("Title"));
      this.durationMs = Math.max(0L, t.getLong("Duration"));
      this.state = PlayState.byId(t.getInt("State"));
      this.anchorPositionMs = Math.max(0L, t.getLong("AnchorPos"));
      this.anchorTick = t.getLong("AnchorTick");
      this.setVolume(t.contains("Volume") ? t.getFloat("Volume") : 0.8F);
      this.revision = t.getInt("Rev");
      this.channel = ChannelSettings.load(t.getCompound("Channel"));
      this.live = this.source == SourceType.URL && t.getBoolean("Live");
      float f = t.contains("Tempo") ? t.getFloat("Tempo") : 1.0F;
      this.tempo = Float.isFinite(f) ? Mth.clamp(f, 0.75F, 1.25F) : 1.0F;
      this.hash = this.source == SourceType.LOCAL_FILE && SharedTracks.isValidHash(t.getString("Hash")) ? t.getString("Hash") : "";
      this.shared = !this.hash.isEmpty() && t.getBoolean("Shared");
      this.loopStartMs = Math.max(0L, t.getLong("LoopStart"));
      this.loopEndMs = Math.max(0L, t.getLong("LoopEnd"));
      if (this.loopEndMs - this.loopStartMs > 32000L || this.loopEndMs < this.loopStartMs + 15L) {
         this.loopStartMs = this.loopEndMs = 0L;
      }

      float f1 = t.getFloat("Bpm");
      this.bpm = Float.isFinite(f1) && f1 >= 40.0F && f1 <= 250.0F ? f1 : 0.0F;
      this.firstBeatMs = Math.max(0L, t.getLong("FirstBeat"));
      this.repeat = RepeatMode.byId(t.getInt("Repeat"));
      this.autoNext = t.getBoolean("AutoNext");
      long[] along = t.getLongArray("Cues");

      for(int i = 0; i < 8; ++i) {
         this.cues[i] = i < along.length && along[i] >= 0L ? along[i] : -1L;
      }

      if (this.source == SourceType.LOCAL_FILE && !TrackIds.isValid(this.trackId)) {
         this.eject();
      }

      if (this.source == SourceType.YOUTUBE && !YouTubeLinks.isValidVideoId(this.trackId)) {
         this.eject();
      }

      if (this.source == SourceType.URL && !AudioUrls.isValid(this.trackId)) {
         this.eject();
      }

   }

   public void copyFrom(DeckState other) {
      this.load(other.save());
   }
}
