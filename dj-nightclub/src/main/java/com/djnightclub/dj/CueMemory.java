package com.djnightclub.dj;

import com.djnightclub.DJNightclub;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

public final class CueMemory {
   private static final int MAX_SONGS = 10000;
   private static Map<String, long[]> songs;
   private static Path loadedFrom;

   private CueMemory() {
   }

   private static Path file(MinecraftServer server) {
      return server.getWorldPath(LevelResource.ROOT).resolve("data").resolve("dj_nightclub_cues.json");
   }

   public static String key(DeckState d) {
      if (d.source() == SourceType.YOUTUBE && !d.isLive() && YouTubeLinks.isValidVideoId(d.trackId())) {
         return "y:" + d.trackId();
      } else if (d.isPlayable() && !d.isLive() && !d.trackId().isEmpty()) {
         if (d.source() == SourceType.URL) {
            return "u:" + d.trackId();
         } else {
            return d.hash().isEmpty() ? "f:" + d.trackId() : "h:" + d.hash();
         }
      } else {
         return null;
      }
   }

   private static synchronized Map<String, long[]> songs(MinecraftServer server) {
      Path path = file(server);
      if (songs != null && path.equals(loadedFrom)) {
         return songs;
      } else {
         loadedFrom = path;
         songs = new LinkedHashMap<String, long[]>(256, 0.75F, true) {
            protected boolean removeEldestEntry(Map.Entry<String, long[]> eldest) {
               return this.size() > 10000;
            }
         };
         if (Files.isRegularFile(path)) {
            try {
               JsonObject jsonobject = JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8)).getAsJsonObject();

               for(Map.Entry<String, JsonElement> entry : jsonobject.entrySet()) {
                  JsonArray jsonarray = ((JsonElement)entry.getValue()).getAsJsonArray();
                  long[] along = new long[8];

                  for(int i = 0; i < along.length; ++i) {
                     along[i] = i < jsonarray.size() ? jsonarray.get(i).getAsLong() : -1L;
                  }

                  songs.put(entry.getKey(), along);
               }
            } catch (Exception exception) {
               DJNightclub.LOGGER.warn("Puntos de memoria guardados no v\u00e1lidos ({}): se empieza de cero", exception.toString());
            }
         }

         return songs;
      }
   }

   public static void restore(MinecraftServer server, DeckState d) {
      if (server != null) {
         String s = key(d);
         if (s != null) {
            for(int i = 0; i < 8; ++i) {
               if (d.cue(i) >= 0L) {
                  return;
               }
            }

            long[] along;
            synchronized(CueMemory.class) {
               along = songs(server).get(s);
            }

            if (along != null) {
               d.setCues(along);
            }

         }
      }
   }

   public static void remember(MinecraftServer server, DeckState d) {
      if (server != null) {
         String s = key(d);
         if (s != null) {
            long[] along = new long[8];
            boolean flag = false;

            for(int i = 0; i < along.length; ++i) {
               along[i] = d.cue(i);
               flag |= along[i] >= 0L;
            }

            synchronized(CueMemory.class) {
               Map<String, long[]> map = songs(server);
               if (flag) {
                  map.put(s, along);
               } else {
                  map.remove(s);
               }

               save(server, map);
            }
         }
      }
   }

   private static void save(MinecraftServer server, Map<String, long[]> m) {
      JsonObject jsonobject = new JsonObject();

      for(Map.Entry<String, long[]> entry : m.entrySet()) {
         JsonArray jsonarray = new JsonArray();

         for(long i : entry.getValue()) {
            jsonarray.add(i);
         }

         jsonobject.add(entry.getKey(), jsonarray);
      }

      Path path = file(server);

      try {
         Files.createDirectories(path.getParent());
         Path path1 = path.resolveSibling("dj_nightclub_cues.json.tmp");
         Files.writeString(path1, jsonobject.toString(), StandardCharsets.UTF_8);
         Files.move(path1, path, StandardCopyOption.REPLACE_EXISTING);
      } catch (Exception exception) {
         DJNightclub.LOGGER.warn("No se pudieron guardar los puntos de memoria: {}", exception.toString());
      }

   }
}
