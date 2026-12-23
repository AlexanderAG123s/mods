package com.djnightclub.client.audio;

import com.djnightclub.util.ErrorText;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import javazoom.jl.decoder.Bitstream;
import javazoom.jl.decoder.BitstreamException;
import javazoom.jl.decoder.Decoder;
import javazoom.jl.decoder.Header;
import javazoom.jl.decoder.JavaLayerException;
import javazoom.jl.decoder.SampleBuffer;

public final class LiveStreamDecoder implements AudioDecoder {
   private static final double RING_SECONDS = 10.0D;
   private static final double PREBUFFER_SECONDS = 1.5D;
   private static final double REBUFFER_SECONDS = 1.0D;
   private static final double LIVE_EDGE_SECONDS = 0.75D;
   private final InputStream in;
   private final Bitstream bitstream;
   private final Decoder decoder = new Decoder();
   private final int sampleRate;
   private final int channels;
   private final int capacity;
   private final float[] ring;
   private final Object lock = new Object();
   private long written;
   private long consumed;
   private boolean buffering = true;
   private int prebufferFrames;
   private volatile boolean running = true;
   private volatile boolean ended;
   private volatile String error;
   private Header first;

   public LiveStreamDecoder(InputStream in) throws IOException {
      this.in = in;
      this.bitstream = new Bitstream(in);

      try {
         this.first = this.bitstream.readFrame();
      } catch (BitstreamException bitstreamexception) {
         this.closeQuietly();
         throw ErrorText.io(bitstreamexception, "dj_nightclub.err.stream_not_mp3");
      }

      if (this.first == null) {
         this.closeQuietly();
         throw ErrorText.io("dj_nightclub.err.stream_not_mp3");
      } else {
         this.sampleRate = this.first.frequency();
         this.channels = this.first.mode() == 3 ? 1 : 2;
         this.capacity = (int)((double)this.sampleRate * 10.0D);
         this.ring = new float[this.capacity * this.channels];
         this.prebufferFrames = (int)((double)this.sampleRate * 1.5D);
         Thread thread = new Thread(this::pump, "DJNightclub-Stream");
         thread.setDaemon(true);
         thread.start();
      }
   }

   private void pump() {
      Header header = this.first;
      this.first = null;

      try {
         while(this.running) {
            if (header == null) {
               header = this.bitstream.readFrame();
            }

            if (header == null) {
               break;
            }

            SampleBuffer samplebuffer = (SampleBuffer)this.decoder.decodeFrame(header, this.bitstream);
            this.bitstream.closeFrame();
            header = null;
            this.push(samplebuffer.getBuffer(), samplebuffer.getBufferLength(), Math.max(1, samplebuffer.getChannelCount()));
         }
      } catch (RuntimeException | JavaLayerException javalayerexception) {
         if (this.running) {
            this.error = ErrorText.encode("dj_nightclub.err.stream_cut");
         }
      } finally {
         this.ended = true;
      }

   }

   private void push(short[] pcm, int len, int srcChannels) {
      int i = len / srcChannels;
      synchronized(this.lock) {
         for(int j = 0; j < i; ++j) {
            int k = (int)(this.written % (long)this.capacity) * this.channels;
            int l = j * srcChannels;
            if (srcChannels == this.channels) {
               for(int j1 = 0; j1 < this.channels; ++j1) {
                  this.ring[k + j1] = (float)pcm[l + j1] / 32768.0F;
               }
            } else {
               float f = 0.0F;

               for(int i1 = 0; i1 < srcChannels; ++i1) {
                  f += (float)pcm[l + i1] / 32768.0F;
               }

               f /= (float)srcChannels;

               for(int k1 = 0; k1 < this.channels; ++k1) {
                  this.ring[k + k1] = f;
               }
            }

            ++this.written;
         }

         if (this.written - this.consumed > (long)this.capacity) {
            this.consumed = this.written - (long)this.capacity;
         }

      }
   }

   public int sampleRate() {
      return this.sampleRate;
   }

   public int channels() {
      return this.channels;
   }

   public long lengthFrames() {
      return -1L;
   }

   public boolean isBuffering() {
      synchronized(this.lock) {
         return this.buffering && !this.ended;
      }
   }

   public long bufferedFrames() {
      synchronized(this.lock) {
         return this.written - this.consumed;
      }
   }

   public boolean isEnded() {
      return this.ended;
   }

   public int read(float[] out, int frames) throws IOException {
      synchronized(this.lock) {
         long i = this.written - this.consumed;
         if (this.buffering) {
            if (i < (long)this.prebufferFrames && (!this.ended || i <= 0L)) {
               if (!this.ended) {
                  Arrays.fill(out, 0, frames * this.channels, 0.0F);
                  return frames;
               }
            } else {
               this.buffering = false;
            }
         }

         int j = (int)Math.min(i, (long)frames);

         for(int k = 0; k < j; ++k) {
            int l = (int)((this.consumed + (long)k) % (long)this.capacity) * this.channels;
            System.arraycopy(this.ring, l, out, k * this.channels, this.channels);
         }

         this.consumed += (long)j;
         if (j == frames) {
            return j;
         } else if (this.ended) {
            if (j == 0 && this.error != null) {
               throw new IOException(this.error);
            } else {
               return j;
            }
         } else {
            Arrays.fill(out, j * this.channels, frames * this.channels, 0.0F);
            this.buffering = true;
            this.prebufferFrames = (int)((double)this.sampleRate * 1.0D);
            return frames;
         }
      }
   }

   public void seek(long frame) {
      synchronized(this.lock) {
         long i = (long)((double)this.sampleRate * 0.75D);
         if (this.written - this.consumed > i) {
            this.consumed = this.written - i;
         }

      }
   }

   public void close() {
      this.running = false;
      this.closeQuietly();
   }

   private void closeQuietly() {
      try {
         this.bitstream.close();
      } catch (RuntimeException | BitstreamException bitstreamexception) {
      }

      try {
         this.in.close();
      } catch (RuntimeException | IOException ioexception) {
      }

   }
}
