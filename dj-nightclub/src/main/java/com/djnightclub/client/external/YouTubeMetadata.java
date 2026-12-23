package com.djnightclub.client.external;

import com.djnightclub.DJNightclub;
import com.djnightclub.dj.YouTubeLinks;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;

public final class YouTubeMetadata {
   private static final HttpClient CLIENT = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5L)).followRedirects(Redirect.NORMAL).build();

   private YouTubeMetadata() {
   }

   public static CompletableFuture<YouTubeMetadata.Info> fetch(String videoId) {
      if (!YouTubeLinks.isValidVideoId(videoId)) {
         return CompletableFuture.failedFuture(new IllegalArgumentException("ID de v\u00eddeo no v\u00e1lido"));
      } else {
         String s = YouTubeLinks.watchUrl(videoId);
         URI uri = URI.create("https://www.youtube.com/oembed?format=json&url=" + URLEncoder.encode(s, StandardCharsets.UTF_8));
         HttpRequest httprequest = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(8L)).header("User-Agent", "DJNightclub-Minecraft-Mod").GET().build();
         return CLIENT.sendAsync(httprequest, BodyHandlers.ofString()).thenApply((resp) -> {
            if (resp.statusCode() != 401 && resp.statusCode() != 403) {
               if (resp.statusCode() != 404 && resp.statusCode() != 400) {
                  if (resp.statusCode() != 200) {
                     throw new IllegalStateException("YouTube respondi\u00f3 " + resp.statusCode());
                  } else {
                     String s1 = resp.body();
                     if (s1.length() > 65536) {
                        throw new IllegalStateException("Respuesta demasiado grande");
                     } else {
                        JsonObject jsonobject = JsonParser.parseString(s1).getAsJsonObject();
                        String s2 = jsonobject.has("title") ? jsonobject.get("title").getAsString() : "";
                        String s3 = jsonobject.has("author_name") ? jsonobject.get("author_name").getAsString() : "";
                        return new YouTubeMetadata.Info(videoId, YouTubeLinks.sanitizeTitle(s2), YouTubeLinks.sanitizeTitle(s3));
                     }
                  }
               } else {
                  throw new IllegalStateException("V\u00eddeo no encontrado");
               }
            } else {
               throw new IllegalStateException("El v\u00eddeo no permite reproducci\u00f3n insertada o es privado");
            }
         }).whenComplete((info, err) -> {
            if (err != null) {
               DJNightclub.LOGGER.info("oEmbed de YouTube fall\u00f3 para {}: {}", videoId, err.getMessage());
            }

         });
      }
   }

   public static record Info(String videoId, String title, String author) {
   }
}
