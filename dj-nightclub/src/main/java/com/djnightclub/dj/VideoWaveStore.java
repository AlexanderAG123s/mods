package com.djnightclub.dj;

import com.djnightclub.DJNightclub;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

public final class VideoWaveStore {
   public static final int MAX_VIDEOS = 2000;
   private static Map<String, VideoWave> waves;
   private static Path loadedFrom;
   private static long lastSave;
   private static boolean dirty;

   private VideoWaveStore() {
   }

   private static Path file(MinecraftServer server) {
      return server.getWorldPath(LevelResource.ROOT).resolve("data").resolve("dj_nightclub_video_waves.dat");
   }

   private static synchronized Map<String, VideoWave> waves(MinecraftServer server) {
      Path path = file(server);
      if (waves != null && path.equals(loadedFrom)) {
         return waves;
      } else {
         if (waves != null && dirty) {
            save();
         }

         loadedFrom = path;
         dirty = false;
         waves = new LinkedHashMap<String, VideoWave>(256, 0.75F, true) {
            protected boolean removeEldestEntry(Map.Entry<String, VideoWave> eldest) {
               return this.size() > 2000;
            }
         };
         if (Files.isRegularFile(path)) {
            try {
               CompoundTag compoundtag = NbtIo.readCompressed(path.toFile());

               for(String s : compoundtag.getAllKeys()) {
                  if (YouTubeLinks.isValidVideoId(s)) {
                     waves.put(s, VideoWave.load(compoundtag.getCompound(s)));
                  }
               }
            } catch (Exception exception) {
               DJNightclub.LOGGER.warn("Formas de onda de v\u00eddeos guardadas no v\u00e1lidas ({}): se empieza de cero", exception.toString());
            }
         }

         return waves;
      }
   }

   public static synchronized VideoWave get(MinecraftServer server, String id) {
      return server != null && YouTubeLinks.isValidVideoId(id) ? waves(server).get(id) : null;
   }

   public static synchronized void add(MinecraftServer server, String id, VideoWave heard) {
      if (server != null && YouTubeLinks.isValidVideoId(id)) {
         Map<String, VideoWave> map = waves(server);
         VideoWave videowave = map.get(id);
         if (videowave == null) {
            videowave = new VideoWave();
            map.put(id, videowave);
         }

         if (videowave.fillFrom(heard)) {
            dirty = true;
         }

         if (dirty && System.currentTimeMillis() - lastSave > 30000L) {
            save();
         }

      }
   }

   public static synchronized void save() {
      if (waves != null && loadedFrom != null && dirty) {
         CompoundTag compoundtag = new CompoundTag();

         for(Map.Entry<String, VideoWave> entry : waves.entrySet()) {
            compoundtag.put(entry.getKey(), entry.getValue().save());
         }

         try {
            Files.createDirectories(loadedFrom.getParent());
            Path path = loadedFrom.resolveSibling("dj_nightclub_video_waves.dat.tmp");
            NbtIo.writeCompressed(compoundtag, path.toFile());
            Files.move(path, loadedFrom, StandardCopyOption.REPLACE_EXISTING);
            dirty = false;
            lastSave = System.currentTimeMillis();
         } catch (Exception exception) {
            DJNightclub.LOGGER.warn("No se pudieron guardar las formas de onda de los v\u00eddeos: {}", exception.toString());
         }

      }
   }

   public static synchronized int clear(MinecraftServer server) {
      Map<String, VideoWave> map = waves(server);
      int i = map.size();
      map.clear();
      dirty = true;
      save();
      return i;
   }
}
