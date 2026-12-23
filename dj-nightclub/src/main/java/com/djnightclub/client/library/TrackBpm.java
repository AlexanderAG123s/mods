package com.djnightclub.client.library;

import com.djnightclub.DJNightclub;
import com.djnightclub.client.audio.AudioDecoder;
import com.djnightclub.client.audio.BeatDetector;
import com.djnightclub.client.audio.DecoderFactory;
import com.djnightclub.client.audio.KeyDetector;
import com.djnightclub.util.ModPaths;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class TrackBpm {
   private static final Gson GSON = (new GsonBuilder()).setPrettyPrinting().create();
   private static final Map<String, BeatDetector.Result> KNOWN = new HashMap<>();
   private static final Map<String, Integer> TONALITY = new HashMap<>();
   private static final Set<String> QUEUED = new HashSet<>();
   private static final Map<TrackInfo, String> KEYS = new HashMap<>();
   private static final Map<TrackInfo, Path> FILES = new HashMap<>();
   private static boolean loaded;
   private static boolean dirty;
   private static final ExecutorService WORKER = Executors.newSingleThreadExecutor((r) -> {
      Thread thread = new Thread(r, "DJNightclub-Bpm");
      thread.setDaemon(true);
      thread.setPriority(1);
      return thread;
   });

   private TrackBpm() {
   }

   private static Path file() {
      return ModPaths.cache().resolve("bpm.json");
   }

   static String key(TrackInfo t, Path p) {
      try {
         return t.id() + "|" + t.sizeBytes() + "|" + Files.getLastModifiedTime(p).toMillis();
      } catch (IOException ioexception) {
         return t.id() + "|" + t.sizeBytes();
      }
   }

   private static String cacheKey(TrackInfo t) {
      String s = KEYS.get(t);
      if (s == null) {
         Optional<Path> optional = MusicLibrary.get().resolve(t.id());
         if (optional.isEmpty()) {
            return null;
         }

         s = key(t, optional.get());
         if (KEYS.size() > 5000) {
            KEYS.clear();
            FILES.clear();
         }

         KEYS.put(t, s);
         FILES.put(t, optional.get());
      }

      return s;
   }

   private static void queue(TrackInfo t, String key) {
      if (QUEUED.add(key)) {
         Path path = FILES.get(t);
         WORKER.execute(() -> {
            TrackBpm.Analysis trackbpm$analysis = analyze(path);
            synchronized(TrackBpm.class) {
               KNOWN.put(key, trackbpm$analysis.beat());
               TONALITY.put(key, trackbpm$analysis.key());
               QUEUED.remove(key);
               dirty = true;
            }

            save();
         });
      }
   }

   public static synchronized Optional<BeatDetector.Result> get(TrackInfo t) {
      if (!t.playable()) {
         return Optional.empty();
      } else {
         load();
         String s = cacheKey(t);
         if (s == null) {
            return Optional.empty();
         } else {
            BeatDetector.Result beatdetector$result = KNOWN.get(s);
            if (beatdetector$result != null) {
               return beatdetector$result.known() ? Optional.of(beatdetector$result) : Optional.empty();
            } else {
               queue(t, s);
               return Optional.empty();
            }
         }
      }
   }

   public static synchronized int key(TrackInfo t) {
      if (!t.playable()) {
         return -1;
      } else {
         load();
         String s = cacheKey(t);
         if (s == null) {
            return -1;
         } else {
            Integer integer = TONALITY.get(s);
            if (integer != null) {
               return integer;
            } else {
               queue(t, s);
               return -1;
            }
         }
      }
   }

   public static synchronized void remember(TrackInfo t, BeatDetector.Result r) {
      load();
      MusicLibrary.get().resolve(t.id()).ifPresent((p) -> {
         KNOWN.put(key(t, p), r);
         dirty = true;
      });
   }

   static TrackBpm.Analysis analyze(Path file) {
      try (AudioDecoder audiodecoder = DecoderFactory.open(file)) {
         BeatDetector beatdetector = new BeatDetector(audiodecoder.sampleRate());
         KeyDetector keydetector = new KeyDetector(audiodecoder.sampleRate());
         int i = audiodecoder.channels();
         float[] afloat = new float[4096 * i];

         int j;
         while((j = audiodecoder.read(afloat, 4096)) > 0) {
            for(int k = 0; k < j; ++k) {
               float f = 0.0F;

               for(int l = 0; l < i; ++l) {
                  f += afloat[k * i + l];
               }

               f /= (float)i;
               beatdetector.feed(f);
               keydetector.feed(f);
            }
         }

         return new TrackBpm.Analysis(beatdetector.result(), keydetector.result());
      } catch (Throwable throwable) {
         DJNightclub.LOGGER.debug("Sin BPM para {}: {}", file.getFileName(), throwable.toString());
         return new TrackBpm.Analysis(BeatDetector.Result.NONE, -1);
      }
   }

   private static void load() {
      if (!loaded) {
         loaded = true;
         Path path = file();
         if (Files.isRegularFile(path)) {
            try {
               JsonObject jsonobject = JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8)).getAsJsonObject();

               for(Map.Entry<String, JsonElement> entry : jsonobject.entrySet()) {
                  JsonObject jsonobject1 = ((JsonElement)entry.getValue()).getAsJsonObject();
                  KNOWN.put(entry.getKey(), new BeatDetector.Result(jsonobject1.get("bpm").getAsFloat(), jsonobject1.get("firstBeatMs").getAsLong()));
                  if (jsonobject1.has("key")) {
                     TONALITY.put(entry.getKey(), jsonobject1.get("key").getAsInt());
                  }
               }
            } catch (Exception exception) {
               DJNightclub.LOGGER.warn("Cach\u00e9 de BPM no v\u00e1lida ({}): se vuelve a calcular", exception.toString());
            }

         }
      }
   }

   private static void save() {
      JsonObject jsonobject = new JsonObject();
      synchronized(TrackBpm.class) {
         if (!dirty) {
            return;
         }

         dirty = false;

         for(Map.Entry<String, BeatDetector.Result> entry : KNOWN.entrySet()) {
            JsonObject jsonobject1 = new JsonObject();
            jsonobject1.addProperty("bpm", entry.getValue().bpm());
            jsonobject1.addProperty("firstBeatMs", entry.getValue().firstBeatMs());
            Integer integer = TONALITY.get(entry.getKey());
            if (integer != null) {
               jsonobject1.addProperty("key", integer);
            }

            jsonobject.add(entry.getKey(), jsonobject1);
         }
      }

      try {
         Files.createDirectories(file().getParent());
         Path path = file().resolveSibling("bpm.json.tmp");
         Files.writeString(path, GSON.toJson(jsonobject), StandardCharsets.UTF_8);
         Files.move(path, file(), StandardCopyOption.REPLACE_EXISTING);
      } catch (IOException ioexception) {
         DJNightclub.LOGGER.warn("No se pudo guardar la cach\u00e9 de BPM: {}", ioexception.getMessage());
      }

   }

   static record Analysis(BeatDetector.Result beat, int key) {
   }
}
