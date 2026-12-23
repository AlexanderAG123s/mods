package com.djnightclub.client.audio;

import com.djnightclub.compat.WaterMedia;
import com.djnightclub.dj.YouTubeLinks;
import java.io.IOException;
import java.net.URI;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;

final class WaterMediaStream implements AudioDecoder, WaterMedia.Sink {
   private static final int RATE = 44100;
   private static final int CAPACITY = 176400;
   private static final long TOLERANCE_MS = 60L;
   static final Map<WaterMediaStream.Key, WaterMediaStream> OPEN = new ConcurrentHashMap<>();
   private final WaterMediaStream.Key key;
   final String videoId;
   final WaterMedia.Player player;
   private final float[] ring = new float[352800];
   private final Object lock = new Object();
   private long written;
   private long consumed;
   private long ringStart = -1L;
   private long position;

   private WaterMediaStream(WaterMediaStream.Key key, String videoId) throws IOException {
      this.key = key;
      this.videoId = videoId;

      try {
         this.player = WaterMedia.Player.openCapture(44100, this);
      } catch (Throwable throwable) {
         WaterMedia.disableCapture(throwable);
         throw new IOException("watermedia");
      }

      this.player.start(URI.create(YouTubeLinks.watchUrl(videoId)));
   }

   static WaterMediaStream open(BlockPos pos, int deck, String videoId) throws IOException {
      WaterMediaStream.Key watermediastream$key = new WaterMediaStream.Key(pos.immutable(), deck);
      WaterMediaStream watermediastream = new WaterMediaStream(watermediastream$key, videoId);
      WaterMediaStream watermediastream1 = OPEN.put(watermediastream$key, watermediastream);
      if (watermediastream1 != null) {
         watermediastream1.close();
      }

      return watermediastream;
   }

   public void samples(short[] pcm, int frames) {
      long i = this.player.time();
      synchronized(this.lock) {
         long j = this.written - this.consumed;
         if (j == 0L) {
            this.ringStart = Math.max(0L, i * 44100L / 1000L - (long)frames);
         }

         for(int k = 0; k < frames; ++k) {
            int l = (int)(this.written % 176400L * 2L);
            this.ring[l] = (float)pcm[k * 2] / 32768.0F;
            this.ring[l + 1] = (float)pcm[k * 2 + 1] / 32768.0F;
            ++this.written;
         }

         long i1 = this.written - this.consumed - 176400L;
         if (i1 > 0L) {
            this.drop(i1);
         }

      }
   }

   public void flush() {
      synchronized(this.lock) {
         this.consumed = this.written;
         this.ringStart = -1L;
      }
   }

   private void drop(long frames) {
      this.consumed += frames;
      this.ringStart += frames;
      if (this.consumed >= this.written) {
         this.ringStart = -1L;
      }

   }

   public int sampleRate() {
      return 44100;
   }

   public int channels() {
      return 2;
   }

   public long lengthFrames() {
      return -1L;
   }

   public int read(float[] out, int frames) {
      long i = 2646L;
      synchronized(this.lock) {
         if (this.ringStart >= 0L && this.position - this.ringStart > i) {
            this.drop(Math.min(this.written - this.consumed, this.position - this.ringStart));
         }

         long j = this.ringStart < 0L ? (long)frames : this.ringStart - this.position;
         int k = j > i ? (int)Math.min((long)frames, j) : 0;

         int l;
         for(l = 0; l < k; ++l) {
            out[l * 2] = 0.0F;
            out[l * 2 + 1] = 0.0F;
         }

         int i1;
         for(i1 = 0; l < frames && this.consumed < this.written; ++i1) {
            int j1 = (int)(this.consumed % 176400L * 2L);
            out[l * 2] = this.ring[j1];
            out[l * 2 + 1] = this.ring[j1 + 1];
            ++this.consumed;
            ++l;
         }

         if (i1 > 0) {
            this.ringStart = this.consumed >= this.written ? -1L : this.ringStart + (long)i1;
         }

         while(l < frames) {
            out[l * 2] = 0.0F;
            out[l * 2 + 1] = 0.0F;
            ++l;
         }

         this.position += (long)frames;
         return frames;
      }
   }

   public void seek(long frame) {
      synchronized(this.lock) {
         this.position = Math.max(0L, frame);
         this.consumed = this.written;
         this.ringStart = -1L;
      }

      long i = frame * 1000L / 44100L;
      if (this.player.ended() || !this.player.seekable() && i < 2000L) {
         this.player.start(URI.create(YouTubeLinks.watchUrl(this.videoId)));
         if (i > 1000L) {
            this.player.seekTo(i);
         }

      } else {
         this.player.seekTo(i);
      }
   }

   public void close() {
      OPEN.remove(this.key, this);
      this.player.release();
   }

   static record Key(BlockPos pos, int deck) {
   }
}
