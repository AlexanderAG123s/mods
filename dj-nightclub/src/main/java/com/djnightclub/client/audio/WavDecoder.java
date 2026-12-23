package com.djnightclub.client.audio;

import com.djnightclub.util.ErrorText;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;

public final class WavDecoder implements AudioDecoder {
   private final Path path;
   private AudioInputStream stream;
   private final AudioFormat format;
   private final int channels;
   private final int bytesPerSample;
   private final int frameSize;
   private final long lengthFrames;
   private final WavDecoder.Encoding encoding;
   private byte[] scratch = new byte[0];

   public WavDecoder(Path path) throws IOException {
      this.path = path;
      this.stream = open(path);
      this.format = this.stream.getFormat();
      AudioFormat.Encoding encoding = this.format.getEncoding();
      if (AudioFormat.Encoding.PCM_SIGNED.equals(encoding)) {
         this.encoding = WavDecoder.Encoding.SIGNED;
      } else if (AudioFormat.Encoding.PCM_UNSIGNED.equals(encoding)) {
         this.encoding = WavDecoder.Encoding.UNSIGNED;
      } else {
         if (!AudioFormat.Encoding.PCM_FLOAT.equals(encoding)) {
            this.close();
            throw ErrorText.io("dj_nightclub.err.wav_encoding", encoding);
         }

         this.encoding = WavDecoder.Encoding.FLOAT;
      }

      this.channels = this.format.getChannels();
      int i = this.format.getSampleSizeInBits();
      this.bytesPerSample = (i + 7) / 8;
      this.frameSize = this.format.getFrameSize();
      if (this.channels > 0 && this.channels <= 8 && this.bytesPerSample >= 1 && this.bytesPerSample <= 4 && this.frameSize == this.bytesPerSample * this.channels && (this.encoding != WavDecoder.Encoding.FLOAT || this.bytesPerSample == 4) && !(this.format.getSampleRate() <= 0.0F)) {
         long j = this.stream.getFrameLength();
         this.lengthFrames = j == -1L ? -1L : j;
      } else {
         this.close();
         throw ErrorText.io("dj_nightclub.err.wav_format", this.format);
      }
   }

   private static AudioInputStream open(Path path) throws IOException {
      InputStream inputstream = new BufferedInputStream(Files.newInputStream(path), 65536);

      try {
         return AudioSystem.getAudioInputStream(inputstream);
      } catch (UnsupportedAudioFileException unsupportedaudiofileexception) {
         inputstream.close();
         throw ErrorText.io(unsupportedaudiofileexception, "dj_nightclub.err.bad_wav");
      } catch (RuntimeException | IOException ioexception) {
         inputstream.close();
         throw ioexception;
      }
   }

   public int sampleRate() {
      return Math.round(this.format.getSampleRate());
   }

   public int channels() {
      return this.channels;
   }

   public long lengthFrames() {
      return this.lengthFrames;
   }

   public int read(float[] out, int frames) throws IOException {
      if (this.stream == null) {
         return 0;
      } else {
         int i = frames * this.frameSize;
         if (this.scratch.length < i) {
            this.scratch = new byte[i];
         }

         int j;
         int k;
         for(j = 0; j < i; j += k) {
            k = this.stream.read(this.scratch, j, i - j);
            if (k < 0) {
               break;
            }
         }

         k = j / this.frameSize;
         boolean flag = this.format.isBigEndian();
         int l = k * this.channels;
         int i1 = 0;

         for(int j1 = 0; i1 < l; j1 += this.bytesPerSample) {
            out[i1] = this.decodeSample(this.scratch, j1, flag);
            ++i1;
         }

         return k;
      }
   }

   private float decodeSample(byte[] b, int o, boolean big) {
      switch (this.bytesPerSample) {
         case 1:
            int k = b[o];
            return this.encoding == WavDecoder.Encoding.UNSIGNED ? (float)((k & 255) - 128) / 128.0F : (float)k / 128.0F;
         case 2:
            int j = big ? b[o] << 8 | b[o + 1] & 255 : b[o + 1] << 8 | b[o] & 255;
            if (this.encoding == WavDecoder.Encoding.UNSIGNED) {
               j = (j & '\uffff') - '\u8000';
            }

            return (float)j / 32768.0F;
         case 3:
            int i = big ? b[o] << 16 | (b[o + 1] & 255) << 8 | b[o + 2] & 255 : b[o + 2] << 16 | (b[o + 1] & 255) << 8 | b[o] & 255;
            return (float)i / 8388608.0F;
         default:
            int l = big ? b[o] << 24 | (b[o + 1] & 255) << 16 | (b[o + 2] & 255) << 8 | b[o + 3] & 255 : b[o + 3] << 24 | (b[o + 2] & 255) << 16 | (b[o + 1] & 255) << 8 | b[o] & 255;
            if (this.encoding == WavDecoder.Encoding.FLOAT) {
               float f = Float.intBitsToFloat(l);
               return Float.isFinite(f) ? Math.max(-1.0F, Math.min(1.0F, f)) : 0.0F;
            } else {
               return (float)l / (float)Integer.MAX_VALUE;
            }
      }
   }

   public void seek(long frame) throws IOException {
      this.closeStream();
      this.stream = open(this.path);

      long j;
      for(long i = Math.max(0L, frame) * (long)this.frameSize; i > 0L; i -= j) {
         j = this.stream.skip(i);
         if (j <= 0L) {
            break;
         }
      }

   }

   private void closeStream() {
      if (this.stream != null) {
         try {
            this.stream.close();
         } catch (IOException ioexception) {
         }

         this.stream = null;
      }

   }

   public void close() {
      this.closeStream();
   }

   static boolean looksLikeWav(byte[] h) {
      return h.length >= 12 && h[0] == 82 && h[1] == 73 && h[2] == 70 && h[3] == 70 && h[8] == 87 && h[9] == 65 && h[10] == 86 && h[11] == 69;
   }

   private static enum Encoding {
      SIGNED,
      UNSIGNED,
      FLOAT;
   }
}
