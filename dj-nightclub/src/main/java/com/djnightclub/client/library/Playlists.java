package com.djnightclub.client.library;

import com.djnightclub.DJNightclub;
import com.djnightclub.dj.QueueEntry;
import com.djnightclub.dj.SourceType;
import com.djnightclub.util.ModPaths;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

public final class Playlists {
   public static final int MAX_NAME = 32;
   public static final int MAX_TRACKS = 200;
   private static final Gson GSON = (new GsonBuilder()).setPrettyPrinting().create();

   private Playlists() {
   }

   public static Path directory() {
      return ModPaths.root().resolve("playlists");
   }

   public static String clean(String name) {
      StringBuilder stringbuilder = new StringBuilder();

      for(char c0 : (name == null ? "" : name.strip()).toCharArray()) {
         if (stringbuilder.length() >= 32) {
            break;
         }

         if (Character.isLetterOrDigit(c0) || c0 == ' ' || c0 == '-' || c0 == '_') {
            stringbuilder.append(c0);
         }
      }

      return stringbuilder.toString().strip();
   }

   private static Path file(String name) {
      return directory().resolve(clean(name) + ".json");
   }

   public static List<String> names() {
      List<String> list = new ArrayList<>();
      if (!Files.isDirectory(directory())) {
         return list;
      } else {
         try (Stream<Path> stream = Files.list(directory())) {
            stream.filter((p) -> {
               return p.getFileName().toString().endsWith(".json");
            }).map((p) -> {
               return p.getFileName().toString().replaceFirst("\\.json$", "");
            }).filter((n) -> {
               return !clean(n).isEmpty();
            }).sorted(String.CASE_INSENSITIVE_ORDER).forEach(list::add);
         } catch (IOException ioexception) {
            DJNightclub.LOGGER.warn("No se pudo leer la carpeta de playlists: {}", ioexception.toString());
         }

         return list;
      }
   }

   public static boolean save(String name, List<QueueEntry> entries) {
      String s = clean(name);
      if (s.isEmpty()) {
         return false;
      } else {
         JsonArray jsonarray = new JsonArray();

         for(QueueEntry queueentry : entries.subList(0, Math.min(entries.size(), 200))) {
            JsonObject jsonobject = new JsonObject();
            jsonobject.addProperty("source", queueentry.source().name());
            jsonobject.addProperty("id", queueentry.id());
            if (queueentry.durationMs() > 0L) {
               jsonobject.addProperty("durationMs", queueentry.durationMs());
            }

            if (!queueentry.title().isEmpty()) {
               jsonobject.addProperty("title", queueentry.title());
            }

            jsonarray.add(jsonobject);
         }

         JsonObject jsonobject1 = new JsonObject();
         jsonobject1.addProperty("name", s);
         jsonobject1.add("tracks", jsonarray);

         try {
            Files.createDirectories(directory());
            Files.writeString(file(s), GSON.toJson(jsonobject1), StandardCharsets.UTF_8);
            return true;
         } catch (IOException ioexception) {
            DJNightclub.LOGGER.warn("No se pudo guardar la playlist {}: {}", s, ioexception.toString());
            return false;
         }
      }
   }

   public static List<QueueEntry> load(String name) {
      List<QueueEntry> list = new ArrayList<>();
      Path path = file(name);
      if (!Files.isRegularFile(path)) {
         return list;
      } else {
         try {
            JsonElement jsonelement = JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8));
            if (!jsonelement.isJsonObject() || !jsonelement.getAsJsonObject().has("tracks")) {
               return list;
            }

            for(JsonElement jsonelement1 : jsonelement.getAsJsonObject().getAsJsonArray("tracks")) {
               if (jsonelement1.isJsonObject() && list.size() < 200) {
                  JsonObject jsonobject = jsonelement1.getAsJsonObject();

                  SourceType sourcetype;
                  try {
                     sourcetype = SourceType.valueOf(jsonobject.get("source").getAsString().toUpperCase(Locale.ROOT));
                  } catch (RuntimeException runtimeexception) {
                     continue;
                  }

                  String s = jsonobject.has("id") ? jsonobject.get("id").getAsString() : "";
                  long i = jsonobject.has("durationMs") ? jsonobject.get("durationMs").getAsLong() : 0L;
                  String s1 = jsonobject.has("title") ? jsonobject.get("title").getAsString() : "";
                  QueueEntry.of(sourcetype, s, "", i, s1).ifPresent(list::add);
               }
            }
         } catch (RuntimeException | IOException ioexception) {
            DJNightclub.LOGGER.warn("No se pudo leer la playlist {}: {}", name, ioexception.toString());
         }

         return list;
      }
   }

   public static void delete(String name) {
      try {
         Files.deleteIfExists(file(name));
      } catch (IOException ioexception) {
         DJNightclub.LOGGER.warn("No se pudo borrar la playlist {}: {}", name, ioexception.toString());
      }

   }
}
