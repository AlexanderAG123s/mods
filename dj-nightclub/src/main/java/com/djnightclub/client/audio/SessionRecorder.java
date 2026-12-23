package com.djnightclub.client.audio;

import com.djnightclub.DJNightclub;
import com.djnightclub.util.ModPaths;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import net.minecraft.core.BlockPos;

public final class SessionRecorder {
   public static final int MAX_MINUTES = 180;
   private static final long MAX_FRAMES = 476280000L;
   private static final Map<BlockPos, SessionRecorder> ACTIVE = new ConcurrentHashMap<>();
   private final Path file;
   private final BlockingQueue<short[]> queue = new ArrayBlockingQueue<>(512);
   private final Thread writer;
   private volatile boolean stopping;
   private volatile long frames;
   private volatile long dropped;
   private volatile String error = "";

   private SessionRecorder(Path file) {
      this.file = file;
      this.writer = new Thread(this::writeLoop, "DJNightclub-Recorder");
      this.writer.setDaemon(true);
   }

   public static Path directory() {
      return ModPaths.root().resolve("recordings");
   }

   public static Optional<Path> start(BlockPos pos) {
      stop(pos);

      try {
         Files.createDirectories(directory());
         String s = "set_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss")) + ".wav";
         SessionRecorder sessionrecorder = new SessionRecorder(directory().resolve(s));

         try (RandomAccessFile randomaccessfile = new RandomAccessFile(sessionrecorder.file.toFile(), "rw")) {
            randomaccessfile.setLength(0L);
            randomaccessfile.write(header(0L));
         }

         sessionrecorder.writer.start();
         ACTIVE.put(pos.immutable(), sessionrecorder);
         DJNightclub.LOGGER.info("Grabando la sesi\u00f3n en {}", sessionrecorder.file);
         return Optional.of(sessionrecorder.file);
      } catch (IOException ioexception) {
         DJNightclub.LOGGER.warn("No se pudo empezar a grabar: {}", ioexception.getMessage());
         return Optional.empty();
      }
   }

   public static Optional<Path> stop(BlockPos pos) {
      SessionRecorder sessionrecorder = ACTIVE.remove(pos);
      if (sessionrecorder == null) {
         return Optional.empty();
      } else {
         sessionrecorder.stopping = true;

         try {
            sessionrecorder.writer.join(3000L);
         } catch (InterruptedException interruptedexception) {
            Thread.currentThread().interrupt();
         }

         DJNightclub.LOGGER.info("Grabaci\u00f3n terminada: {} ({} s{})", new Object[]{sessionrecorder.file.getFileName(), sessionrecorder.frames / 44100L, sessionrecorder.dropped > 0L ? ", " + sessionrecorder.dropped + " bloques perdidos" : ""});
         return Optional.of(sessionrecorder.file);
      }
   }

   public static Optional<SessionRecorder> active(BlockPos pos) {
      return Optional.ofNullable(ACTIVE.get(pos));
   }

   public static void stopAll() {
      for(BlockPos blockpos : ACTIVE.keySet()) {
         stop(blockpos);
      }

   }

   public long seconds() {
      return this.frames / 44100L;
   }

   public Path file() {
      return this.file;
   }

   public String error() {
      return this.error;
   }

   void write(float[] stereo, int frameCount) {
      if (!this.stopping) {
         short[] ashort = new short[frameCount * 2];

         for(int i = 0; i < ashort.length; ++i) {
            float f = Math.max(-1.0F, Math.min(1.0F, stereo[i]));
            ashort[i] = (short)Math.round(f * 32767.0F);
         }

         if (!this.queue.offer(ashort)) {
            ++this.dropped;
         }

      }
   }

   static void tap(BlockPos pos, float[] stereo, int frameCount) {
      SessionRecorder sessionrecorder = ACTIVE.get(pos);
      if (sessionrecorder != null) {
         sessionrecorder.write(stereo, frameCount);
      }

   }

   private void writeLoop() {
      try (RandomAccessFile randomaccessfile = new RandomAccessFile(this.file.toFile(), "rw")) {
         randomaccessfile.seek(44L);
         byte[] abyte = new byte[0];

         while(!this.stopping || !this.queue.isEmpty()) {
            short[] ashort = this.queue.poll(200L, TimeUnit.MILLISECONDS);
            if (ashort != null) {
               if (this.frames + (long)(ashort.length / 2) > 476280000L) {
                  this.error = "max";
                  break;
               }

               if (abyte.length != ashort.length * 2) {
                  abyte = new byte[ashort.length * 2];
               }

               for(int i = 0; i < ashort.length; ++i) {
                  abyte[i * 2] = (byte)ashort[i];
                  abyte[i * 2 + 1] = (byte)(ashort[i] >> 8);
               }

               randomaccessfile.write(abyte);
               this.frames += (long)(ashort.length / 2);
            }
         }

         randomaccessfile.seek(0L);
         randomaccessfile.write(header(this.frames));
      } catch (IOException ioexception) {
         this.error = String.valueOf((Object)ioexception.getMessage());
         DJNightclub.LOGGER.warn("Error al grabar la sesi\u00f3n: {}", ioexception.getMessage());
      } catch (InterruptedException interruptedexception) {
         Thread.currentThread().interrupt();
      }

   }

   static byte[] header(long frames) {
      long i = frames * 4L;
      ByteBuffer bytebuffer = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN);
      bytebuffer.put(new byte[]{82, 73, 70, 70}).putInt((int)(36L + i)).put(new byte[]{87, 65, 86, 69});
      bytebuffer.put(new byte[]{102, 109, 116, 32}).putInt(16).putShort((short)1).putShort((short)2).putInt(44100).putInt(176400).putShort((short)4).putShort((short)16);
      bytebuffer.put(new byte[]{100, 97, 116, 97}).putInt((int)i);
      return bytebuffer.array();
   }
}
