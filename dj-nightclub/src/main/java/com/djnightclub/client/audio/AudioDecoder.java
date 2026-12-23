package com.djnightclub.client.audio;

import java.io.IOException;

public interface AudioDecoder extends AutoCloseable {
   int sampleRate();

   int channels();

   long lengthFrames();

   int read(float[] var1, int var2) throws IOException;

   void seek(long var1) throws IOException;

   void close();

   default long lengthMs() {
      long i = this.lengthFrames();
      return i < 0L ? -1L : i * 1000L / (long)this.sampleRate();
   }
}
