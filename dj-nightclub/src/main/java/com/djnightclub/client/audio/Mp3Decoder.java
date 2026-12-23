package com.djnightclub.client.audio;

import com.djnightclub.util.ErrorText;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import javazoom.jl.decoder.Bitstream;
import javazoom.jl.decoder.BitstreamException;
import javazoom.jl.decoder.Decoder;
import javazoom.jl.decoder.Header;
import javazoom.jl.decoder.JavaLayerException;
import javazoom.jl.decoder.SampleBuffer;

public final class Mp3Decoder implements AudioDecoder {
   private static final double PREROLL_MS = 300.0D;
   private final Path path;
   private InputStream in;
   private Bitstream bitstream;
   private Decoder decoder;
   private final int sampleRate;
   private final int channels;
   private final long lengthFrames;
   private Header held;
   private short[] pending = new short[0];
   private int pendingPos;
   private int pendingLen;
   private int pendingChannels;

   public Mp3Decoder(Path path) throws IOException {
      this.path = path;

      Header header;
      try {
         this.open();
         header = this.bitstream.readFrame();
         if (header == null) {
            throw ErrorText.io("dj_nightclub.err.bad_mp3");
         }

         this.held = header;
      } catch (BitstreamException bitstreamexception) {
         this.close();
         throw ErrorText.io(bitstreamexception, "dj_nightclub.err.bad_mp3");
      } catch (RuntimeException | IOException ioexception) {
         this.close();
         throw ioexception;
      }

      this.sampleRate = header.frequency();
      this.channels = header.mode() == 3 ? 1 : 2;
      this.lengthFrames = scanLength(path, this.sampleRate);
   }

   private void open() throws IOException {
      this.in = new BufferedInputStream(Files.newInputStream(this.path), 65536);
      this.bitstream = new Bitstream(this.in);
      this.decoder = new Decoder();
      this.held = null;
      this.pendingPos = this.pendingLen = 0;
   }

   private static long scanLength(Path path, int rate) {
      double d0 = 0.0D;

      try (InputStream inputstream = new BufferedInputStream(Files.newInputStream(path), 65536)) {
         Bitstream bitstream = new Bitstream(inputstream);
         int i = 0;

         Header header;
         while((header = bitstream.readFrame()) != null && i++ < 2000000) {
            d0 += (double)header.ms_per_frame();
            bitstream.closeFrame();
         }
      } catch (BitstreamException | RuntimeException | IOException ioexception) {
      }

      return d0 <= 0.0D ? -1L : Math.round(d0 * (double)rate / 1000.0D);
   }

   public int sampleRate() {
      return this.sampleRate;
   }

   public int channels() {
      return this.channels;
   }

   public long lengthFrames() {
      return this.lengthFrames;
   }

   public int read(float[] out, int frames) throws IOException {
      int i = 0;

      while(i < frames && (this.pendingPos < this.pendingLen || this.decodeNext())) {
         while(i < frames && this.pendingPos < this.pendingLen) {
            if (this.pendingChannels == this.channels) {
               for(int k = 0; k < this.channels; ++k) {
                  out[i * this.channels + k] = (float)this.pending[this.pendingPos + k] / 32768.0F;
               }
            } else {
               float f = 0.0F;

               for(int j = 0; j < this.pendingChannels; ++j) {
                  f += (float)this.pending[this.pendingPos + j] / 32768.0F;
               }

               f /= (float)this.pendingChannels;

               for(int l = 0; l < this.channels; ++l) {
                  out[i * this.channels + l] = f;
               }
            }

            this.pendingPos += this.pendingChannels;
            ++i;
         }
      }

      return i;
   }

   private boolean decodeNext() throws IOException {
      if (this.bitstream == null) {
         return false;
      } else {
         try {
            Header header = this.held != null ? this.held : this.bitstream.readFrame();
            this.held = null;
            if (header == null) {
               return false;
            } else {
               SampleBuffer samplebuffer = (SampleBuffer)this.decoder.decodeFrame(header, this.bitstream);
               this.bitstream.closeFrame();
               this.pendingChannels = Math.max(1, samplebuffer.getChannelCount());
               int i = Math.round(header.ms_per_frame() * (float)this.sampleRate / 1000.0F) * this.pendingChannels;
               int j = samplebuffer.getBufferLength();
               if (j < i && i > 0) {
                  if (this.pending.length < i || this.pending == samplebuffer.getBuffer()) {
                     this.pending = new short[i];
                  }

                  System.arraycopy(samplebuffer.getBuffer(), 0, this.pending, 0, j);
                  Arrays.fill(this.pending, j, i, (short)0);
                  this.pendingLen = i;
               } else {
                  this.pending = samplebuffer.getBuffer();
                  this.pendingLen = j;
               }

               this.pendingPos = 0;
               return true;
            }
         } catch (BitstreamException bitstreamexception) {
            return false;
         } catch (RuntimeException | JavaLayerException javalayerexception) {
            throw ErrorText.io(javalayerexception, "dj_nightclub.err.bad_mp3");
         }
      }
   }

   public void seek(long frame) throws IOException {
      this.closeStreams();
      this.open();
      double d0 = (double)Math.max(0L, frame) * 1000.0D / (double)this.sampleRate;
      double d1 = 0.0D;

      Header header;
      try {
         while((header = this.bitstream.readFrame()) != null) {
            double d2 = d1 + (double)header.ms_per_frame();
            if (d2 > d0 - 300.0D) {
               this.held = header;
               break;
            }

            d1 = d2;
            this.bitstream.closeFrame();
         }
      } catch (BitstreamException bitstreamexception) {
         throw ErrorText.io(bitstreamexception, "dj_nightclub.err.seek");
      }

      long j = Math.round((d0 - d1) * (double)this.sampleRate / 1000.0D);

      int i;
      for(float[] afloat = new float[1024 * this.channels]; j > 0L; j -= (long)i) {
         i = this.read(afloat, (int)Math.min(1024L, j));
         if (i <= 0) {
            break;
         }
      }

   }

   private void closeStreams() {
      if (this.bitstream != null) {
         try {
            this.bitstream.close();
         } catch (BitstreamException bitstreamexception) {
         }

         this.bitstream = null;
      }

      if (this.in != null) {
         try {
            this.in.close();
         } catch (IOException ioexception) {
         }

         this.in = null;
      }

   }

   public void close() {
      this.closeStreams();
      this.decoder = null;
   }

   public static boolean looksLikeMp3(byte[] h) {
      if (h.length >= 3 && h[0] == 73 && h[1] == 68 && h[2] == 51) {
         return true;
      } else {
         return h.length >= 2 && (h[0] & 255) == 255 && (h[1] & 224) == 224 && (h[1] & 6) != 0;
      }
   }

   public static boolean looksLikeAdts(byte[] h) {
      return h.length >= 2 && (h[0] & 255) == 255 && (h[1] & 246) == 240;
   }
}
