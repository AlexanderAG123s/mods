package com.djnightclub.client.audio;

import com.djnightclub.DJNightclub;
import com.djnightclub.block.entity.ClientTrackedBlockEntities;
import com.djnightclub.block.entity.DJTableBlockEntity;
import com.djnightclub.dj.DeckState;
import com.djnightclub.dj.SourceType;
import com.djnightclub.dj.VideoWave;
import com.djnightclub.network.ModNetwork;
import com.djnightclub.network.VideoWavePackets;
import com.djnightclub.util.ModPaths;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;

public final class VideoWaves {
   public static final int MAX_VIDEOS = 500;
   private static Map<String, VideoWaves.Entry> waves;
   private static boolean dirty;
   private static int ticks;

   private VideoWaves() {
   }

   private static Path file() {
      return ModPaths.cache().resolve("youtube_waves.dat");
   }

   private static Map<String, VideoWaves.Entry> waves() {
      if (waves != null) {
         return waves;
      } else {
         waves = new LinkedHashMap<String, VideoWaves.Entry>(64, 0.75F, true) {
            protected boolean removeEldestEntry(Map.Entry<String, VideoWaves.Entry> eldest) {
               return this.size() > 500;
            }
         };
         Path path = file();
         if (Files.isRegularFile(path)) {
            try {
               CompoundTag compoundtag = NbtIo.readCompressed(path.toFile());

               for(String s : compoundtag.getAllKeys()) {
                  VideoWaves.Entry videowaves$entry = new VideoWaves.Entry();
                  videowaves$entry.wave.fillFrom(VideoWave.load(compoundtag.getCompound(s)));
                  waves.put(s, videowaves$entry);
               }
            } catch (Exception exception) {
               DJNightclub.LOGGER.warn("Cach\u00e9 de formas de onda de YouTube no v\u00e1lida ({}): se empieza de cero", exception.toString());
            }
         }

         return waves;
      }
   }

   public static VideoWave get(String id) {
      VideoWaves.Entry videowaves$entry = waves().get(id);
      if (videowaves$entry == null) {
         videowaves$entry = new VideoWaves.Entry();
         waves().put(id, videowaves$entry);
      }

      request(id, videowaves$entry);
      return videowaves$entry.wave.heardCount() > 0 ? videowaves$entry.wave : null;
   }

   private static void request(String id, VideoWaves.Entry e) {
      if (!e.requested && Minecraft.getInstance().getConnection() != null) {
         e.requested = true;
         ModNetwork.sendToServer(new VideoWavePackets.Request(id));
      }
   }

   public static void received(String id, VideoWave wave) {
      VideoWaves.Entry videowaves$entry = waves().computeIfAbsent(id, (k) -> {
         return new VideoWaves.Entry();
      });
      videowaves$entry.requested = true;
      if (videowaves$entry.wave.fillFrom(wave)) {
         dirty = true;
      }

   }

   public static void tick() {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.level != null) {
         ++ticks;

         for(DJTableBlockEntity djtableblockentity : ClientTrackedBlockEntities.tables()) {
            TableChannel tablechannel = AudioEngine.get().getChannel(djtableblockentity.getBlockPos());

            for(int i = 0; i < 2; ++i) {
               DeckState deckstate = djtableblockentity.deck(i);
               long j = deckstate.durationMs();
               if (deckstate.source() == SourceType.YOUTUBE && j > 0L) {
                  VideoWaves.Entry videowaves$entry = waves().computeIfAbsent(deckstate.trackId(), (k) -> {
                     return new VideoWaves.Entry();
                  });
                  request(deckstate.trackId(), videowaves$entry);
                  if (tablechannel != null && deckstate.isPlaying()) {
                     TableChannel.DeckStatus tablechannel$deckstatus = tablechannel.status(i);
                     long k = tablechannel$deckstatus.loaded() && tablechannel$deckstatus.playing() ? tablechannel$deckstatus.positionMs() : deckstate.positionMs(minecraft.level.getGameTime());
                     int l = (int)Math.max(0L, Math.min(599L, k * 600L / j));
                     if (videowaves$entry.wave.record(l, Math.min(1.0F, tablechannel$deckstatus.peak()))) {
                        videowaves$entry.unsentToServer = true;
                        dirty = true;
                     }
                  }
               }
            }
         }

         if (ticks % 400 == 0) {
            uploadAll();
         }

         if (ticks % 1200 == 0) {
            save();
         }

      }
   }

   private static void uploadAll() {
      if (waves != null && Minecraft.getInstance().getConnection() != null) {
         for(Map.Entry<String, VideoWaves.Entry> entry : waves.entrySet()) {
            if ((entry.getValue()).unsentToServer) {
               (entry.getValue()).unsentToServer = false;
               ModNetwork.sendToServer(new VideoWavePackets.Upload(entry.getKey(), (entry.getValue()).wave));
            }
         }

      }
   }

   public static void onLogout() {
      uploadAll();
      save();
      if (waves != null) {
         waves.values().forEach((e) -> {
            e.requested = false;
         });
      }

   }

   public static void save() {
      if (waves != null && dirty) {
         CompoundTag compoundtag = new CompoundTag();

         for(Map.Entry<String, VideoWaves.Entry> entry : waves.entrySet()) {
            if ((entry.getValue()).wave.heardCount() > 0) {
               compoundtag.put(entry.getKey(), (entry.getValue()).wave.save());
            }
         }

         try {
            Path path = file();
            Files.createDirectories(path.getParent());
            Path path1 = path.resolveSibling("youtube_waves.dat.tmp");
            NbtIo.writeCompressed(compoundtag, path1.toFile());
            Files.move(path1, path, StandardCopyOption.REPLACE_EXISTING);
            dirty = false;
         } catch (Exception exception) {
            DJNightclub.LOGGER.warn("No se pudo guardar la cach\u00e9 de formas de onda de YouTube: {}", exception.toString());
         }

      }
   }

   public static void clear() {
      if (waves != null) {
         waves.clear();
      }

      dirty = false;

      try {
         Files.deleteIfExists(file());
      } catch (Exception exception) {
      }

   }

   private static final class Entry {
      final VideoWave wave = new VideoWave();
      boolean unsentToServer;
      boolean requested;
   }
}
