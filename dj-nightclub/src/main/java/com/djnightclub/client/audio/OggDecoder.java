package com.djnightclub.client.audio;

import com.djnightclub.util.ErrorText;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import org.lwjgl.PointerBuffer;
import org.lwjgl.stb.STBVorbis;
import org.lwjgl.stb.STBVorbisAlloc;
import org.lwjgl.stb.STBVorbisComment;
import org.lwjgl.stb.STBVorbisInfo;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

public final class OggDecoder implements AudioDecoder {
   private static final long MAX_IN_MEMORY_BYTES = 268435456L;
   private long handle;
   private ByteBuffer memory;
   private final int sampleRate;
   private final int channels;
   private final long lengthFrames;
   private float[] scratch = new float[0];

   public OggDecoder(Path path) throws IOException {
      int[] aint = new int[1];
      long i = 0L;
      String s = path.toAbsolutePath().toString();
      if (isAscii(s)) {
         i = STBVorbis.stb_vorbis_open_filename(s, aint, (STBVorbisAlloc)null);
      }

      if (i == 0L) {
         this.memory = readToNative(path);
         i = STBVorbis.stb_vorbis_open_memory(this.memory, aint, (STBVorbisAlloc)null);
      }

      if (i == 0L) {
         this.freeMemory();
         throw ErrorText.io("dj_nightclub.err.bad_ogg");
      } else {
         this.handle = i;
         MemoryStack memorystack = MemoryStack.stackPush();

         try {
            STBVorbisInfo stbvorbisinfo = STBVorbisInfo.malloc(memorystack);
            STBVorbis.stb_vorbis_get_info(this.handle, stbvorbisinfo);
            this.sampleRate = stbvorbisinfo.sample_rate();
            this.channels = stbvorbisinfo.channels();
         } catch (Throwable throwable1) {
            if (memorystack != null) {
               try {
                  memorystack.close();
               } catch (Throwable throwable) {
                  throwable1.addSuppressed(throwable);
               }
            }

            throw throwable1;
         }

         if (memorystack != null) {
            memorystack.close();
         }

         if (this.sampleRate > 0 && this.channels > 0 && this.channels <= 8) {
            int j = STBVorbis.stb_vorbis_stream_length_in_samples(this.handle);
            this.lengthFrames = j > 0 ? (long)j : -1L;
         } else {
            this.close();
            throw ErrorText.io("dj_nightclub.err.bad_ogg");
         }
      }
   }

   private static boolean isAscii(String s) {
      for(int i = 0; i < s.length(); ++i) {
         if (s.charAt(i) > '~') {
            return false;
         }
      }

      return true;
   }

   private static ByteBuffer readToNative(Path path) throws IOException {
      try (FileChannel filechannel = FileChannel.open(path, StandardOpenOption.READ)) {
         long i = filechannel.size();
         if (i <= 0L || i > 268435456L) {
            throw ErrorText.io("dj_nightclub.err.ogg_size");
         } else {
            ByteBuffer bytebuffer = MemoryUtil.memAlloc((int)i);

            try {
               while(bytebuffer.hasRemaining() && filechannel.read(bytebuffer) >= 0) {
               }

               bytebuffer.flip();
               return bytebuffer;
            } catch (IOException ioexception) {
               MemoryUtil.memFree(bytebuffer);
               throw ioexception;
            }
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
      return this.lengthFrames;
   }

   public int read(float[] out, int frames) throws IOException {
      if (this.handle == 0L) {
         return 0;
      } else {
         int i = frames * this.channels;
         if (this.scratch.length != i) {
            this.scratch = new float[i];
         }

         int j = STBVorbis.stb_vorbis_get_samples_float_interleaved(this.handle, this.channels, this.scratch);
         if (j < 0) {
            throw ErrorText.io("dj_nightclub.err.bad_ogg");
         } else {
            System.arraycopy(this.scratch, 0, out, 0, j * this.channels);
            return j;
         }
      }
   }

   public void seek(long frame) throws IOException {
      if (this.handle != 0L) {
         long i = Math.max(0L, this.lengthFrames > 0L ? Math.min(frame, this.lengthFrames) : frame);
         if (!STBVorbis.stb_vorbis_seek(this.handle, (int)Math.min(2147483647L, i))) {
            throw ErrorText.io("dj_nightclub.err.seek");
         }
      }
   }

   public void close() {
      if (this.handle != 0L) {
         STBVorbis.stb_vorbis_close(this.handle);
         this.handle = 0L;
      }

      this.freeMemory();
   }

   private void freeMemory() {
      if (this.memory != null) {
         MemoryUtil.memFree(this.memory);
         this.memory = null;
      }

   }

   public Map<String, String> readComments() {
      Map<String, String> map = new HashMap<>();
      if (this.handle == 0L) {
         return map;
      } else {
         try {
            MemoryStack memorystack = MemoryStack.stackPush();

            Object object;
            label77: {
               try {
                  STBVorbisComment stbvorbiscomment = STBVorbisComment.malloc(memorystack);
                  STBVorbis.stb_vorbis_get_comment(this.handle, stbvorbiscomment);
                  int i = stbvorbiscomment.comment_list_length();
                  PointerBuffer pointerbuffer = stbvorbiscomment.comment_list();
                  if (pointerbuffer == null) {
                     object = map;
                     break label77;
                  }

                  for(int j = 0; j < i && j < 64; ++j) {
                     String s = MemoryUtil.memUTF8Safe(pointerbuffer.get(j));
                     if (s != null) {
                        int k = s.indexOf(61);
                        if (k > 0) {
                           map.putIfAbsent(s.substring(0, k).toUpperCase(Locale.ROOT), s.substring(k + 1));
                        }
                     }
                  }
               } catch (Throwable throwable1) {
                  if (memorystack != null) {
                     try {
                        memorystack.close();
                     } catch (Throwable throwable) {
                        throwable1.addSuppressed(throwable);
                     }
                  }

                  throw throwable1;
               }

               if (memorystack != null) {
                  memorystack.close();
               }

               return map;
            }

            if (memorystack != null) {
               memorystack.close();
            }

            return (Map<String, String>)object;
         } catch (Throwable throwable2) {
            return map;
         }
      }
   }

   static boolean looksLikeOgg(byte[] header) {
      return header.length >= 4 && (new String(header, 0, 4, StandardCharsets.ISO_8859_1)).equals("OggS");
   }
}
