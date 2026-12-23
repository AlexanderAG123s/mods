package com.djnightclub.client.external;

import com.djnightclub.DJNightclub;
import com.djnightclub.dj.SpotifyLinks;
import com.djnightclub.dj.YouTubeLinks;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiConsumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class SpotifyResolver {
   private static final int MAX_PLAYLIST_TRACKS = 100;
   private static final String USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36";
   private static final Pattern NEXT_DATA_PATTERN = Pattern.compile("<script id=\"__NEXT_DATA__\" type=\"application/json\">(.*?)</script>", Pattern.DOTALL);
   private static final Pattern YT_VIDEO_ID_PATTERN = Pattern.compile("\"videoRenderer\":\\{\"videoId\":\"([A-Za-z0-9_-]{11})\"");

   private static final HttpClient CLIENT = HttpClient.newBuilder()
      .connectTimeout(Duration.ofSeconds(8L))
      .followRedirects(Redirect.NORMAL)
      .build();

   private static final ExecutorService POOL = Executors.newFixedThreadPool(4, (r) -> {
      Thread t = new Thread(r, "dj-nightclub-spotify");
      t.setDaemon(true);
      return t;
   });

   private static final Map<String, String> YT_CACHE = new ConcurrentHashMap<>();

   private SpotifyResolver() {
   }

   public static CompletableFuture<ResolvedResult> resolve(SpotifyLinks.Ref ref, BiConsumer<Integer, Integer> onProgress) {
      return CompletableFuture.supplyAsync(() -> {
         SpotifyCollection collection = fetchSpotifyMetadata(ref);
         List<SpotifyTrack> tracks = collection.tracks();
         if (tracks.isEmpty()) {
            throw new IllegalStateException("No se encontraron canciones en este enlace de Spotify");
         }

         int total = tracks.size();
         if (onProgress != null) {
            onProgress.accept(0, total);
         }

         if (total == 1) {
            SpotifyTrack t = tracks.get(0);
            String vid = searchYouTube(t).orElseThrow(() -> new IllegalStateException("No se encontr\u00f3 audio en YouTube para: " + t.displayTitle()));
            if (onProgress != null) {
               onProgress.accept(1, 1);
            }
            return new ResolvedResult(collection.name(), List.of(new ResolvedTrack(vid, t.displayTitle(), t.durationMs())));
         }

         // Resolve playlist / album tracks concurrently preserving original order
         ResolvedTrack[] resolved = new ResolvedTrack[total];
         AtomicInteger done = new AtomicInteger(0);
         List<CompletableFuture<Void>> futures = new ArrayList<>(total);

         for(int i = 0; i < total; ++i) {
            final int idx = i;
            final SpotifyTrack track = tracks.get(i);
            futures.add(CompletableFuture.runAsync(() -> {
               try {
                  Optional<String> vid = searchYouTube(track);
                  if (vid.isPresent()) {
                     resolved[idx] = new ResolvedTrack(vid.get(), track.displayTitle(), track.durationMs());
                  }
               } catch (Exception ex) {
                  DJNightclub.LOGGER.debug("Spotify track YouTube lookup failed for {}: {}", track.displayTitle(), ex.getMessage());
               } finally {
                  int current = done.incrementAndGet();
                  if (onProgress != null) {
                     onProgress.accept(current, total);
                  }
               }
            }, POOL));
         }

         CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();

         List<ResolvedTrack> list = new ArrayList<>(total);
         for(ResolvedTrack rt : resolved) {
            if (rt != null) {
               list.add(rt);
            }
         }

         if (list.isEmpty()) {
            throw new IllegalStateException("No se pudo resolver ninguna canci\u00f3n de la lista en YouTube");
         }

         return new ResolvedResult(collection.name(), list);
      }, POOL);
   }

   private static SpotifyCollection fetchSpotifyMetadata(SpotifyLinks.Ref ref) {
      try {
         HttpRequest req = HttpRequest.newBuilder(URI.create(ref.embedUrl()))
            .timeout(Duration.ofSeconds(12L))
            .header("User-Agent", USER_AGENT)
            .header("Accept-Language", "es-ES,es;q=0.9,en;q=0.8")
            .GET()
            .build();

         HttpResponse<String> resp = CLIENT.send(req, BodyHandlers.ofString(StandardCharsets.UTF_8));
         if (resp.statusCode() != 200) {
            if (ref.kind() == SpotifyLinks.Kind.TRACK) {
               return fetchTrackOEmbedFallback(ref);
            }
            throw new IllegalStateException("Spotify respondi\u00f3 HTTP " + resp.statusCode() + " (verifica que la playlist sea p\u00fablica)");
         }

         Matcher matcher = NEXT_DATA_PATTERN.matcher(resp.body());
         if (!matcher.find()) {
            if (ref.kind() == SpotifyLinks.Kind.TRACK) {
               return fetchTrackOEmbedFallback(ref);
            }
            throw new IllegalStateException("No se pudieron leer los datos de Spotify");
         }

         JsonObject root = JsonParser.parseString(matcher.group(1)).getAsJsonObject();
         JsonObject entity = root
            .getAsJsonObject("props")
            .getAsJsonObject("pageProps")
            .getAsJsonObject("state")
            .getAsJsonObject("data")
            .getAsJsonObject("entity");

         if (entity == null) {
            throw new IllegalStateException("Enlace de Spotify vac\u00edo o privado");
         }

         String collectionName = cleanText(getString(entity, "name"));
         List<SpotifyTrack> tracks = new ArrayList<>();

         if (ref.kind() == SpotifyLinks.Kind.TRACK) {
            String title = collectionName;
            String artist = extractArtists(entity);
            long duration = getLong(entity, "duration");
            if (!title.isEmpty()) {
               tracks.add(new SpotifyTrack(title, artist, duration));
            }
         } else {
            JsonArray trackList = entity.has("trackList") && entity.get("trackList").isJsonArray()
               ? entity.getAsJsonArray("trackList")
               : null;
            if (trackList != null) {
               int limit = Math.min(trackList.size(), MAX_PLAYLIST_TRACKS);
               for(int i = 0; i < limit; ++i) {
                  JsonElement el = trackList.get(i);
                  if (el.isJsonObject()) {
                     JsonObject t = el.getAsJsonObject();
                     String title = cleanText(getString(t, "title"));
                     String subtitle = cleanText(getString(t, "subtitle"));
                     long duration = getLong(t, "duration");
                     if (!title.isEmpty()) {
                        tracks.add(new SpotifyTrack(title, subtitle, duration));
                     }
                  }
               }
            }
         }

         return new SpotifyCollection(collectionName, tracks);
      } catch (IllegalStateException ex) {
         throw ex;
      } catch (Exception ex) {
         DJNightclub.LOGGER.warn("Error leyendo Spotify ({}): {}", ref.openUrl(), ex.toString());
         if (ref.kind() == SpotifyLinks.Kind.TRACK) {
            try {
               return fetchTrackOEmbedFallback(ref);
            } catch (Exception ignored) {
            }
         }
         throw new IllegalStateException("No se pudo leer Spotify: " + ex.getMessage());
      }
   }

   private static SpotifyCollection fetchTrackOEmbedFallback(SpotifyLinks.Ref ref) throws Exception {
      URI uri = URI.create("https://open.spotify.com/oembed?url=" + URLEncoder.encode(ref.openUrl(), StandardCharsets.UTF_8));
      HttpRequest req = HttpRequest.newBuilder(uri)
         .timeout(Duration.ofSeconds(10L))
         .header("User-Agent", USER_AGENT)
         .GET()
         .build();
      HttpResponse<String> resp = CLIENT.send(req, BodyHandlers.ofString(StandardCharsets.UTF_8));
      if (resp.statusCode() != 200) {
         throw new IllegalStateException("Spotify respondi\u00f3 " + resp.statusCode());
      }
      JsonObject o = JsonParser.parseString(resp.body()).getAsJsonObject();
      String title = cleanText(getString(o, "title"));
      if (title.isEmpty()) {
         throw new IllegalStateException("No se pudo obtener el t\u00edtulo de Spotify");
      }
      return new SpotifyCollection(title, List.of(new SpotifyTrack(title, "", 0L)));
   }

   private static Optional<String> searchYouTube(SpotifyTrack track) {
      String query = track.searchQuery();
      String cacheKey = query.toLowerCase(Locale.ROOT);
      String cached = YT_CACHE.get(cacheKey);
      if (cached != null) {
         return Optional.of(cached);
      }

      try {
         URI uri = URI.create("https://www.youtube.com/results?search_query=" + URLEncoder.encode(query, StandardCharsets.UTF_8));
         HttpRequest req = HttpRequest.newBuilder(uri)
            .timeout(Duration.ofSeconds(10L))
            .header("User-Agent", USER_AGENT)
            .header("Accept-Language", "en-US,en;q=0.9")
            .GET()
            .build();
         HttpResponse<String> resp = CLIENT.send(req, BodyHandlers.ofString(StandardCharsets.UTF_8));
         if (resp.statusCode() != 200) {
            return Optional.empty();
         }

         Matcher m = YT_VIDEO_ID_PATTERN.matcher(resp.body());
         if (m.find()) {
            String videoId = m.group(1);
            if (YouTubeLinks.isValidVideoId(videoId)) {
               if (YT_CACHE.size() > 512) {
                  YT_CACHE.clear();
               }
               YT_CACHE.put(cacheKey, videoId);
               return Optional.of(videoId);
            }
         }
         return Optional.empty();
      } catch (Exception ex) {
         DJNightclub.LOGGER.debug("YouTube search failed for '{}': {}", query, ex.getMessage());
         return Optional.empty();
      }
   }

   private static String extractArtists(JsonObject entity) {
      if (entity.has("artists") && entity.get("artists").isJsonArray()) {
         JsonArray arr = entity.getAsJsonArray("artists");
         List<String> names = new ArrayList<>();
         for(JsonElement el : arr) {
            if (el.isJsonObject()) {
               String n = cleanText(getString(el.getAsJsonObject(), "name"));
               if (!n.isEmpty()) {
                  names.add(n);
               }
            }
         }
         if (!names.isEmpty()) {
            return String.join(", ", names);
         }
      }
      return cleanText(getString(entity, "subtitle"));
   }

   private static String getString(JsonObject o, String key) {
      return o != null && o.has(key) && !o.get(key).isJsonNull() ? o.get(key).getAsString() : "";
   }

   private static long getLong(JsonObject o, String key) {
      try {
         return o != null && o.has(key) && !o.get(key).isJsonNull() ? o.get(key).getAsLong() : 0L;
      } catch (Exception ex) {
         return 0L;
      }
   }

   private static String cleanText(String s) {
      if (s == null) {
         return "";
      }
      return s.replace('\u00a0', ' ').replaceAll("\\s+", " ").trim();
   }

   public static record SpotifyTrack(String title, String artist, long durationMs) {
      public String displayTitle() {
         String combined = this.artist.isEmpty() ? this.title : this.artist + " - " + this.title;
         return YouTubeLinks.sanitizeTitle(combined);
      }

      public String searchQuery() {
         return (this.artist.isEmpty() ? this.title : this.artist + " - " + this.title) + " audio";
      }
   }

   public static record SpotifyCollection(String name, List<SpotifyTrack> tracks) {
   }

   public static record ResolvedTrack(String videoId, String title, long durationMs) {
   }

   public static record ResolvedResult(String collectionName, List<ResolvedTrack> tracks) {
   }
}
