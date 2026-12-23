package com.djnightclub.client.external;

import com.djnightclub.DJNightclub;
import com.djnightclub.client.audio.AudioDecoder;
import com.djnightclub.client.audio.DecoderFactory;
import com.djnightclub.client.audio.LiveStreamDecoder;
import com.djnightclub.client.audio.Mp3Decoder;
import com.djnightclub.config.DJNightclubConfig;
import com.djnightclub.dj.AudioUrls;
import com.djnightclub.dj.YouTubeLinks;
import com.djnightclub.util.ErrorText;
import com.djnightclub.util.ModPaths;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpHeaders;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpClient.Version;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileTime;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.OptionalLong;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Stream;

public final class UrlAudio {
   private static final int MAX_REDIRECTS = 5;
   private static final long STALL_TIMEOUT_MS = 20000L;
   private static final int PLAYLIST_MAX_BYTES = 32768;
   private static final String USER_AGENT = "DJNightclub-Minecraft-Mod";
   private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8L)).followRedirects(Redirect.NEVER).version(Version.HTTP_1_1).build();
   private static final ExecutorService IO = Executors.newFixedThreadPool(2, (r) -> {
      Thread thread = new Thread(r, "DJNightclub-Download");
      thread.setDaemon(true);
      return thread;
   });
   private static final ScheduledExecutorService WATCHDOG = Executors.newSingleThreadScheduledExecutor((r) -> {
      Thread thread = new Thread(r, "DJNightclub-DownloadWatchdog");
      thread.setDaemon(true);
      return thread;
   });
   private static final Map<String, CompletableFuture<Path>> downloads = new ConcurrentHashMap<>();
   private static final Map<String, Integer> progress = new ConcurrentHashMap<>();
   public static final String YOUTUBE_MESSAGE = ErrorText.encode("dj_nightclub.err.youtube");

   private UrlAudio() {
   }

   public static ExecutorService executor() {
      return IO;
   }

   public static OptionalInt progress(String url) {
      Integer integer = progress.get(url);
      return integer == null ? OptionalInt.empty() : OptionalInt.of(integer);
   }

   public static Optional<Path> cachedFile(String url) {
      Path path = cacheFile(url, UrlAudio.Settings.fromConfig());
      return Files.isRegularFile(path) ? Optional.of(path) : Optional.empty();
   }

   public static CompletableFuture<UrlAudio.Prepared> prepare(String input) {
      UrlAudio.Settings urlaudio$settings = UrlAudio.Settings.fromConfig();
      return CompletableFuture.supplyAsync(() -> {
         try {
            return prepare(input, urlaudio$settings);
         } catch (IOException ioexception) {
            throw new CompletionException(ioexception);
         }
      }, IO);
   }

   static UrlAudio.Prepared prepare(String input, UrlAudio.Settings cfg) throws IOException {
      String s = validate(input, cfg);
      UrlAudio.Source urlaudio$source = openSource(s, cfg);

      UrlAudio.Prepared urlaudio$prepared;
      try (AudioDecoder audiodecoder = urlaudio$source.decoder().get()) {
         long i = urlaudio$source.live() ? -1L : Math.max(0L, audiodecoder.lengthMs());
         urlaudio$prepared = new UrlAudio.Prepared(s, urlaudio$source.title(), i, urlaudio$source.live());
      }

      return urlaudio$prepared;
   }

   public static AudioDecoder open(String url) throws IOException {
      return open(url, UrlAudio.Settings.fromConfig());
   }

   static AudioDecoder open(String url, UrlAudio.Settings cfg) throws IOException {
      return openSource(validate(url, cfg), cfg).decoder().get();
   }

   private static String validate(String input, UrlAudio.Settings cfg) throws IOException {
      if (AudioUrls.isYouTube(input)) {
         throw new IOException(YOUTUBE_MESSAGE);
      } else {
         String s = AudioUrls.normalize(input).orElseThrow(() -> {
            return ErrorText.io("dj_nightclub.err.bad_link");
         });
         if (!cfg.enabled()) {
            throw ErrorText.io("dj_nightclub.err.links_disabled");
         } else {
            return s;
         }
      }
   }

   private static UrlAudio.Source openSource(String url, UrlAudio.Settings cfg) throws IOException {
      Path path = cacheFile(url, cfg);
      if (Files.isRegularFile(path)) {
         touch(path);
         return new UrlAudio.Source(AudioUrls.defaultTitle(url), false, () -> {
            return DecoderFactory.open(path);
         });
      } else {
         return openSource(url, cfg, 0);
      }
   }

   private static UrlAudio.Source openSource(String url, UrlAudio.Settings cfg, int playlistDepth) throws IOException {
      HttpResponse<InputStream> httpresponse = connect(url, cfg);
      HttpHeaders httpheaders = httpresponse.headers();
      String s = httpheaders.firstValue("content-type").orElse("").toLowerCase(Locale.ROOT);
      int i = s.indexOf(59);
      if (i >= 0) {
         s = s.substring(0, i).trim();
      }

      String s1 = URI.create(url).getPath().toLowerCase(Locale.ROOT);
      InputStream inputstream = new BufferedInputStream(httpresponse.body(), 65536);

      UrlAudio.Source icy;
      try {
         if (s.startsWith("text/html") || s.startsWith("application/xhtml")) {
            throw ErrorText.io("dj_nightclub.err.web_page_link");
         }

         if (!isPlaylist(s, s1)) {
            byte[] abyte = peek(inputstream, 12);
            if (!startsWith(abyte, "#EXTM3U") && !startsWith(abyte, "[playlist]")) {
               boolean flag1 = httpheaders.map().keySet().stream().anyMatch((k) -> {
                  return k.toLowerCase(Locale.ROOT).startsWith("icy-");
               });
               OptionalLong optionallong = httpheaders.firstValueAsLong("content-length");
               boolean flag = flag1 || optionallong.isEmpty() && (s.startsWith("audio/") || s.equals("application/ogg"));
               String s3 = httpheaders.firstValue("icy-name").map(YouTubeLinks::sanitizeTitle).filter((v) -> {
                  return !v.isBlank();
               }).orElseGet(() -> {
                  return contentDispositionName(httpheaders).orElseGet(() -> {
                     return AudioUrls.defaultTitle(url);
                  });
               });
               if (!flag) {
                  Path path = download(url, inputstream, optionallong, cfg);
                  inputstream = null;
                  return new UrlAudio.Source(s3, false, () -> {
                     try {
                        return DecoderFactory.open(path);
                     } catch (IOException ioexception) {
                        deleteQuietly(path);
                        throw ioexception;
                     }
                  });
               }

               if (startsWith(abyte, "OggS")) {
                  throw ErrorText.io("dj_nightclub.err.radio_ogg");
               }

               if (Mp3Decoder.looksLikeAdts(abyte)) {
                  throw ErrorText.io("dj_nightclub.err.radio_aac");
               }

               if (!Mp3Decoder.looksLikeMp3(abyte)) {
                  throw ErrorText.io("dj_nightclub.err.stream_not_mp3");
               }

               InputStream inputstream1 = inputstream;
               inputstream = null;
               return new UrlAudio.Source(s3, true, () -> {
                  return new LiveStreamDecoder(inputstream1);
               });
            }

            String s4 = readPlaylist(inputstream);
            inputstream.close();
            if (playlistDepth > 0) {
               throw ErrorText.io("dj_nightclub.err.nested_playlist");
            }

            return openSource(s4, cfg, playlistDepth + 1);
         }

         if (playlistDepth > 0) {
            throw ErrorText.io("dj_nightclub.err.nested_playlist");
         }

         String s2 = readPlaylist(inputstream);
         inputstream.close();
         icy = openSource(s2, cfg, playlistDepth + 1);
      } finally {
         if (inputstream != null) {
            inputstream.close();
         }

      }

      return icy;
   }

   private static HttpResponse<InputStream> connect(String url, UrlAudio.Settings cfg) throws IOException {
      String s = url;

      for(int i = 0; i <= 5; ++i) {
         if (AudioUrls.isBlockedHost(AudioUrls.host(s))) {
            throw new IOException(YOUTUBE_MESSAGE);
         }

         NetworkGuard.checkHost(AudioUrls.host(s), cfg.allowPrivate());
         HttpRequest httprequest = HttpRequest.newBuilder(URI.create(s)).timeout(Duration.ofSeconds(15L)).header("User-Agent", "DJNightclub-Minecraft-Mod").header("Accept", "audio/*, application/ogg;q=0.9, */*;q=0.5").GET().build();

         HttpResponse<InputStream> httpresponse;
         try {
            httpresponse = HTTP.send(httprequest, BodyHandlers.ofInputStream());
         } catch (InterruptedException interruptedexception) {
            Thread.currentThread().interrupt();
            throw ErrorText.io("dj_nightclub.err.interrupted");
         } catch (HttpTimeoutException httptimeoutexception) {
            throw ErrorText.io("dj_nightclub.err.timeout");
         } catch (IOException ioexception) {
            throw ErrorText.io(ioexception, "dj_nightclub.err.connect", AudioUrls.host(s));
         }

         int j = httpresponse.statusCode();
         if (j < 300 || j >= 400) {
            if (j != 200) {
               httpresponse.body().close();
               String s3;
               switch (j) {
                  case 401:
                  case 403:
                     s3 = "dj_nightclub.err.http_forbidden";
                     break;
                  case 402:
                  case 405:
                  case 406:
                  case 407:
                  case 408:
                  case 409:
                  default:
                     s3 = "dj_nightclub.err.http_other";
                     break;
                  case 404:
                  case 410:
                     s3 = "dj_nightclub.err.http_not_found";
               }

               throw ErrorText.io(s3, j);
            }

            return httpresponse;
         }

         httpresponse.body().close();
         String s1 = httpresponse.headers().firstValue("location").orElseThrow(() -> {
            return ErrorText.io("dj_nightclub.err.bad_redirect");
         });

         String s2;
         try {
            s2 = URI.create(s).resolve(s1.trim()).toString();
         } catch (IllegalArgumentException illegalargumentexception) {
            throw ErrorText.io("dj_nightclub.err.bad_redirect");
         }

         s = AudioUrls.normalize(s2).orElseThrow(() -> {
            return ErrorText.io("dj_nightclub.err.bad_redirect");
         });
      }

      throw ErrorText.io("dj_nightclub.err.too_many_redirects");
   }

   private static Path download(String url, InputStream body, OptionalLong length, UrlAudio.Settings cfg) throws IOException {
      long i = cfg.maxBytes();
      if (length.isPresent() && length.getAsLong() > i) {
         body.close();
         throw ErrorText.io("dj_nightclub.err.too_big", i / 1048576L);
      } else {
         Path path = cacheFile(url, cfg);
         CompletableFuture<Path> completablefuture = new CompletableFuture<>();
         CompletableFuture<Path> completablefuture1 = downloads.putIfAbsent(url, completablefuture);
         if (completablefuture1 != null) {
            body.close();

            try {
               return completablefuture1.get(10L, TimeUnit.MINUTES);
            } catch (Exception exception) {
               Throwable throwable2 = (Throwable)(exception.getCause() != null ? exception.getCause() : exception);
               IOException ioexception4;
               if (throwable2 instanceof IOException) {
                  IOException ioexception3 = (IOException)throwable2;
                  ioexception4 = ioexception3;
               } else {
                  ioexception4 = new IOException(throwable2.getMessage(), throwable2);
               }

               throw ioexception4;
            }
         } else {
            Path path1 = null;

            Path path2;
            try {
               Files.createDirectories(path.getParent());
               path1 = Files.createTempFile(path.getParent(), "dl-", ".part");
               AtomicLong atomiclong = new AtomicLong(System.currentTimeMillis());
               ScheduledFuture<?> scheduledfuture = WATCHDOG.scheduleAtFixedRate(() -> {
                  if (System.currentTimeMillis() - atomiclong.get() > 20000L) {
                     try {
                        body.close();
                     } catch (IOException ioexception5) {
                     }
                  }

               }, 2L, 2L, TimeUnit.SECONDS);
               long j = 0L;

               try {
                  InputStream inputstream = body;

                  try (OutputStream outputstream = Files.newOutputStream(path1)) {
                     byte[] abyte = new byte[65536];
                     progress.put(url, 0);

                     int k;
                     while((k = inputstream.read(abyte)) > 0) {
                        atomiclong.set(System.currentTimeMillis());
                        j += (long)k;
                        if (j > i) {
                           throw ErrorText.io("dj_nightclub.err.too_big", i / 1048576L);
                        }

                        outputstream.write(abyte, 0, k);
                        if (length.isPresent()) {
                           progress.put(url, (int)(j * 100L / Math.max(1L, length.getAsLong())));
                        }
                     }
                  } catch (Throwable throwable1) {
                     if (body != null) {
                        try {
                           inputstream.close();
                        } catch (Throwable throwable) {
                           throwable1.addSuppressed(throwable);
                        }
                     }

                     throw throwable1;
                  }

                  if (inputstream != null) {
                     inputstream.close();
                  }
               } catch (IOException ioexception1) {
                  if (System.currentTimeMillis() - atomiclong.get() > 20000L) {
                     throw ErrorText.io("dj_nightclub.err.stalled");
                  }

                  throw ioexception1;
               } finally {
                  scheduledfuture.cancel(false);
               }

               if (length.isPresent() && j < length.getAsLong()) {
                  throw ErrorText.io("dj_nightclub.err.incomplete");
               }

               if (j == 0L) {
                  throw ErrorText.io("dj_nightclub.err.empty_file");
               }

               try {
                  Files.move(path1, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
               } catch (IOException ioexception) {
                  Files.move(path1, path, StandardCopyOption.REPLACE_EXISTING);
               }

               path1 = null;
               DJNightclub.LOGGER.info("Audio descargado: {} ({} KB)", AudioUrls.host(url), j / 1024L);
               completablefuture.complete(path);
               trimCache(path, cfg);
               path2 = path;
            } catch (RuntimeException | IOException ioexception2) {
               completablefuture.completeExceptionally(ioexception2);
               throw ioexception2;
            } finally {
               downloads.remove(url, completablefuture);
               progress.remove(url);
               if (path1 != null) {
                  deleteQuietly(path1);
               }

            }

            return path2;
         }
      }
   }

   static Path cacheFile(String url, UrlAudio.Settings cfg) {
      try {
         byte[] abyte = MessageDigest.getInstance("SHA-256").digest(url.getBytes(StandardCharsets.UTF_8));
         return cfg.cacheDir().resolve(HexFormat.of().formatHex(abyte, 0, 16) + ".audio");
      } catch (NoSuchAlgorithmException nosuchalgorithmexception) {
         throw new IllegalStateException(nosuchalgorithmexception);
      }
   }

   private static void trimCache(Path keep, UrlAudio.Settings cfg) {
      long i = cfg.cacheLimitBytes();

      try (Stream<Path> stream = Files.list(cfg.cacheDir())) {
         List<Path> list = stream.filter((px) -> {
            return px.getFileName().toString().endsWith(".audio");
         }).sorted(Comparator.comparing(UrlAudio::modified)).toList();
         long j = 0L;

         for(Path path : list) {
            j += Files.size(path);
         }

         for(Path path1 : list) {
            if (j <= i) {
               break;
            }

            if (!path1.equals(keep)) {
               long k = Files.size(path1);

               try {
                  Files.delete(path1);
                  j -= k;
               } catch (IOException ioexception) {
               }
            }
         }
      } catch (IOException ioexception1) {
         DJNightclub.LOGGER.debug("No se pudo limpiar la cach\u00e9 de audio", ioexception1);
      }

   }

   private static FileTime modified(Path p) {
      try {
         return Files.getLastModifiedTime(p);
      } catch (IOException ioexception) {
         return FileTime.fromMillis(0L);
      }
   }

   private static void touch(Path p) {
      try {
         Files.setLastModifiedTime(p, FileTime.fromMillis(System.currentTimeMillis()));
      } catch (IOException ioexception) {
      }

   }

   private static void deleteQuietly(Path p) {
      try {
         Files.deleteIfExists(p);
      } catch (IOException ioexception) {
      }

   }

   private static boolean isPlaylist(String type, String path) {
      return type.equals("audio/x-mpegurl") || type.equals("audio/mpegurl") || type.equals("application/x-mpegurl") || type.equals("application/vnd.apple.mpegurl") || type.equals("audio/x-scpls") || path.endsWith(".m3u") || path.endsWith(".m3u8") || path.endsWith(".pls");
   }

   static String readPlaylist(InputStream in) throws IOException {
      byte[] abyte = in.readNBytes(32768);
      String s = new String(abyte, StandardCharsets.UTF_8);
      if (s.contains("#EXT-X-")) {
         throw ErrorText.io("dj_nightclub.err.hls");
      } else {
         for(String s1 : s.split("\\r?\\n")) {
            String s2 = s1.trim();
            if (s2.regionMatches(true, 0, "File", 0, 4) && s2.indexOf(61) > 0) {
               s2 = s2.substring(s2.indexOf(61) + 1).trim();
            }

            if (s2.startsWith("http://") || s2.startsWith("https://")) {
               return AudioUrls.normalize(s2).orElseThrow(() -> {
                  return ErrorText.io("dj_nightclub.err.bad_link");
               });
            }
         }

         throw ErrorText.io("dj_nightclub.err.empty_playlist");
      }
   }

   private static byte[] peek(InputStream in, int n) throws IOException {
      in.mark(n);
      byte[] abyte = in.readNBytes(n);
      in.reset();
      return abyte;
   }

   private static boolean startsWith(byte[] data, String prefix) {
      if (data.length < prefix.length()) {
         return false;
      } else {
         for(int i = 0; i < prefix.length(); ++i) {
            if (data[i] != prefix.charAt(i)) {
               return false;
            }
         }

         return true;
      }
   }

   private static Optional<String> contentDispositionName(HttpHeaders h) {
      return h.firstValue("content-disposition").flatMap((v) -> {
         int i = v.toLowerCase(Locale.ROOT).indexOf("filename=");
         if (i < 0) {
            return Optional.empty();
         } else {
            String s = v.substring(i + 9).trim();
            int j = s.indexOf(59);
            if (j >= 0) {
               s = s.substring(0, j);
            }

            s = s.replace("\"", "").trim();
            int k = s.lastIndexOf(46);
            if (k > 0) {
               s = s.substring(0, k);
            }

            s = YouTubeLinks.sanitizeTitle(s);
            return s.isBlank() ? Optional.empty() : Optional.of(s);
         }
      });
   }

   @FunctionalInterface
   private interface IOSupplier {
      AudioDecoder get() throws IOException;
   }

   public static record Prepared(String url, String title, long durationMs, boolean live) {
   }

   public static record Settings(boolean enabled, boolean allowPrivate, long maxBytes, long cacheLimitBytes, Path cacheDir) {
      public static UrlAudio.Settings fromConfig() {
         return new UrlAudio.Settings(DJNightclubConfig.URL_AUDIO.get(), DJNightclubConfig.URL_ALLOW_PRIVATE.get(), (long)DJNightclubConfig.URL_MAX_DOWNLOAD_MB.get().intValue() * 1024L * 1024L, (long)DJNightclubConfig.URL_CACHE_MB.get().intValue() * 1024L * 1024L, ModPaths.cache());
      }
   }

   private static record Source(String title, boolean live, UrlAudio.IOSupplier decoder) {
   }
}
