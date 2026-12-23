package com.djnightclub.client.audio;

import com.djnightclub.DJNightclub;
import com.djnightclub.dj.YouTubeLinks;
import com.djnightclub.util.ModPaths;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

public final class YtDlpAudio {
   private static final int MAX_CACHED_FILES = 150;
   private static final Map<String, Object> LOCKS = new ConcurrentHashMap<>();
   private static volatile boolean checked;
   private static volatile boolean ok;
   private static volatile String ytDlpCmd = "yt-dlp";
   private static volatile Path ffmpegDir;

   private YtDlpAudio() {
   }

   public static boolean available() {
      if (!checked) {
         detect();
      }
      return ok;
   }

   private static synchronized void detect() {
      if (checked) {
         return;
      }
      checked = true;
      boolean windows = System.getProperty("os.name", "").toLowerCase().contains("win");
      String ytdlpName = windows ? "yt-dlp.exe" : "yt-dlp";
      String ffmpegName = windows ? "ffmpeg.exe" : "ffmpeg";

      Path toolsDir = ModPaths.root().resolve("tools");
      Path localYtDlp = toolsDir.resolve(ytdlpName);
      Path localFfmpeg = toolsDir.resolve(ffmpegName);

      if (Files.isRegularFile(localFfmpeg)) {
         ffmpegDir = toolsDir;
      }

      if (Files.isRegularFile(localYtDlp)) {
         ytDlpCmd = localYtDlp.toAbsolutePath().toString();
         ok = probe(ytDlpCmd);
      } else {
         ytDlpCmd = windows ? "yt-dlp.exe" : "yt-dlp";
         ok = probe(ytDlpCmd);
         if (!ok && windows) {
            ytDlpCmd = "yt-dlp";
            ok = probe(ytDlpCmd);
         }
      }

      if (ok) {
         DJNightclub.LOGGER.info("YtDlpAudio disponible ({}): YouTube y Spotify usar\u00e1n el motor de audio nativo (con EQ, scratch y waveform)", ytDlpCmd);
      } else {
         DJNightclub.LOGGER.info("yt-dlp no encontrado en PATH ni en {}", toolsDir);
      }
   }

   private static boolean probe(String cmd) {
      try {
         Process p = new ProcessBuilder(cmd, "--version").redirectErrorStream(true).start();
         boolean finished = p.waitFor(4L, TimeUnit.SECONDS);
         if (!finished) {
            p.destroyForcibly();
            return false;
         }
         return p.exitValue() == 0;
      } catch (Throwable t) {
         return false;
      }
   }

   public static Path cacheDir() {
      return ModPaths.root().resolve("yt_cache");
   }

   public static Optional<Path> cachedFile(String videoId) {
      if (!YouTubeLinks.isValidVideoId(videoId)) {
         return Optional.empty();
      }
      Path p = cacheDir().resolve(videoId + ".mp3");
      try {
         if (Files.isRegularFile(p) && Files.size(p) > 1024L) {
            return Optional.of(p);
         }
      } catch (IOException ignored) {
      }
      return Optional.empty();
   }

   public static AudioDecoder open(String videoId) throws IOException {
      if (!YouTubeLinks.isValidVideoId(videoId)) {
         throw new IOException("ID de YouTube no v\u00e1lido");
      }
      if (!available()) {
         throw new IOException("yt-dlp no est\u00e1 disponible");
      }

      Path file = ensureCached(videoId);
      return DecoderFactory.open(file);
   }

   public static Path ensureCached(String videoId) throws IOException {
      Optional<Path> existing = cachedFile(videoId);
      if (existing.isPresent()) {
         return existing.get();
      }

      Object lock = LOCKS.computeIfAbsent(videoId, (k) -> new Object());
      synchronized(lock) {
         existing = cachedFile(videoId);
         if (existing.isPresent()) {
            return existing.get();
         }

         Path dir = cacheDir();
         Files.createDirectories(dir);
         Path target = dir.resolve(videoId + ".mp3");
         Path tmpBase = dir.resolve(videoId + ".tmp");
         Path tmpMp3 = dir.resolve(videoId + ".tmp.mp3");

         cleanupTempFiles(dir, videoId + ".tmp");

         List<String> cmd = new ArrayList<>();
         cmd.add(ytDlpCmd);
         cmd.add("--no-playlist");
         cmd.add("--no-warnings");
         cmd.add("--quiet");
         cmd.add("-x");
         cmd.add("--audio-format");
         cmd.add("mp3");
         cmd.add("--audio-quality");
         cmd.add("5");
         if (ffmpegDir != null) {
            cmd.add("--ffmpeg-location");
            cmd.add(ffmpegDir.toAbsolutePath().toString());
         }
         cmd.add("-o");
         cmd.add(tmpBase.toAbsolutePath().toString() + ".%(ext)s");
         cmd.add(YouTubeLinks.watchUrl(videoId));

         DJNightclub.LOGGER.info("YtDlpAudio descargando audio para {}...", videoId);
         ProcessBuilder pb = new ProcessBuilder(cmd);
         pb.redirectErrorStream(true);
         Process proc = pb.start();

         StringBuilder output = new StringBuilder();
         try (BufferedReader reader = new BufferedReader(new InputStreamReader(proc.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while((line = reader.readLine()) != null) {
               if (output.length() < 400) {
                  output.append(line).append(' ');
               }
            }
         }

         try {
            if (!proc.waitFor(90L, TimeUnit.SECONDS)) {
               proc.destroyForcibly();
               cleanupTempFiles(dir, videoId + ".tmp");
               throw new IOException("Tiempo agotado descargando audio de YouTube");
            }
         } catch (InterruptedException ex) {
            proc.destroyForcibly();
            Thread.currentThread().interrupt();
            throw new IOException("Descarga interrumpida");
         }

         if (proc.exitValue() != 0 || !Files.isRegularFile(tmpMp3)) {
            cleanupTempFiles(dir, videoId + ".tmp");
            String detail = output.toString().trim();
            DJNightclub.LOGGER.warn("yt-dlp fall\u00f3 para {} (exit {}): {}", videoId, proc.exitValue(), detail);
            throw new IOException("yt-dlp error: " + (detail.isEmpty() ? "c\u00f3digo " + proc.exitValue() : detail));
         }

         Files.move(tmpMp3, target, StandardCopyOption.REPLACE_EXISTING);
         cleanupTempFiles(dir, videoId + ".tmp");
         evictOldFiles(dir);
         return target;
      }
   }

   private static void cleanupTempFiles(Path dir, String prefix) {
      try (Stream<Path> s = Files.list(dir)) {
         s.filter((p) -> p.getFileName().toString().startsWith(prefix)).forEach((p) -> {
            try {
               Files.deleteIfExists(p);
            } catch (IOException ignored) {
            }
         });
      } catch (IOException ignored) {
      }
   }

   private static void evictOldFiles(Path dir) {
      try (Stream<Path> s = Files.list(dir)) {
         List<Path> files = s.filter((p) -> p.getFileName().toString().endsWith(".mp3")).toList();
         if (files.size() <= MAX_CACHED_FILES) {
            return;
         }
         List<Path> sorted = new ArrayList<>(files);
         sorted.sort(Comparator.comparingLong((p) -> {
            try {
               return Files.getLastModifiedTime(p).toMillis();
            } catch (IOException ex) {
               return 0L;
            }
         }));
         int toDelete = sorted.size() - MAX_CACHED_FILES;
         for(int i = 0; i < toDelete; ++i) {
            try {
               Files.deleteIfExists(sorted.get(i));
            } catch (IOException ignored) {
            }
         }
      } catch (IOException ignored) {
      }
   }
}
