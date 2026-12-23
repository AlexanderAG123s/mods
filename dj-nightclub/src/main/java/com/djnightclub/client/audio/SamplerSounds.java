package com.djnightclub.client.audio;

import com.djnightclub.DJNightclub;
import com.djnightclub.block.entity.ClientTrackedBlockEntities;
import com.djnightclub.block.entity.DJTableBlockEntity;
import com.djnightclub.client.share.ShareClient;
import com.djnightclub.compat.SubLevels;
import com.djnightclub.dj.SamplerPad;
import com.djnightclub.share.SharedTracks;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;

public final class SamplerSounds {
   private static final int CACHE = 32;
   private static final Map<String, float[]> LOADED = new LinkedHashMap<String, float[]>(16, 0.75F, true) {
      protected boolean removeEldestEntry(Map.Entry<String, float[]> e) {
         return this.size() > 32;
      }
   };
   private static final Set<String> LOADING = ConcurrentHashMap.newKeySet();
   private static final ExecutorService DECODER = Executors.newSingleThreadExecutor((r) -> {
      Thread thread = new Thread(r, "DJNightclub-Sampler");
      thread.setDaemon(true);
      return thread;
   });
   private static int ticks;

   private SamplerSounds() {
   }

   public static void play(BlockPos pos, int pad, boolean down) {
      if (!down) {
         TableChannel tablechannel = AudioEngine.get().getChannel(pos);
         if (tablechannel != null) {
            tablechannel.release(pad);
         }

      } else {
         Minecraft minecraft = Minecraft.getInstance();
         if (minecraft.level != null) {
            BlockEntity slot = minecraft.level.getBlockEntity(pos);
            if (slot instanceof DJTableBlockEntity) {
               DJTableBlockEntity djtableblockentity = (DJTableBlockEntity)slot;
               SamplerPad.Slot samplerpad$slot = djtableblockentity.pad(pad);
               if (samplerpad$slot.isEmpty()) {
                  return;
               }

               float f = ClientAudioSync.distanceGainTo(pos);
               if (f <= 0.0F) {
                  return;
               }

               float[] afloat;
               synchronized(LOADED) {
                  afloat = LOADED.get(samplerpad$slot.hash());
               }

               if (afloat == null) {
                  prepare(samplerpad$slot.hash());
                  return;
               }

               TableChannel tablechannel1 = AudioEngine.get().channel(pos);
               tablechannel1.distanceGain = f;
               tablechannel1.trigger(afloat, pad, (float)samplerpad$slot.volume() / 100.0F, samplerpad$slot.hold());
               return;
            }
         }

      }
   }

   public static void preview(BlockPos pos, Path file) {
      CompletableFuture.runAsync(() -> {
         try {
            float[] afloat = decode(file);
            Minecraft.getInstance().execute(() -> {
               TableChannel tablechannel = AudioEngine.get().channel(pos);
               tablechannel.distanceGain = 1.0F;
               tablechannel.trigger(afloat, -1, 1.0F, false);
            });
         } catch (LinkageError | Exception exception) {
            DJNightclub.LOGGER.warn("No se pudo escuchar {}: {}", file.getFileName(), exception.toString());
         }

      }, DECODER);
   }

   public static boolean isReady(String hash) {
      synchronized(LOADED) {
         return LOADED.containsKey(hash);
      }
   }

   public static void tick() {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.level != null && minecraft.player != null && ++ticks % 40 == 0) {
         for(DJTableBlockEntity djtableblockentity : ClientTrackedBlockEntities.tables()) {
            if (djtableblockentity.getLevel() == minecraft.level && !(minecraft.player.position().distanceToSqr(SubLevels.toWorld(minecraft.level, djtableblockentity.getBlockPos())) > 9216.0D)) {
               for(int i = 0; i < 8; ++i) {
                  SamplerPad.Slot samplerpad$slot = djtableblockentity.pad(i);
                  if (!samplerpad$slot.isEmpty() && !isReady(samplerpad$slot.hash())) {
                     prepare(samplerpad$slot.hash());
                  }
               }
            }
         }

      }
   }

   public static void warm(String hash) {
      prepare(hash);
   }

   private static void prepare(String hash) {
      if (SharedTracks.isValidHash(hash) && !LOADING.contains(hash)) {
         Optional<Path> optional = find(hash);
         if (optional.isEmpty()) {
            ShareClient.request(hash);
         } else {
            LOADING.add(hash);
            CompletableFuture.runAsync(() -> {
               try {
                  float[] afloat = decode(optional.get());
                  synchronized(LOADED) {
                     LOADED.put(hash, afloat);
                  }
               } catch (LinkageError | Exception exception) {
                  DJNightclub.LOGGER.warn("No se pudo cargar el sonido del sampler {}: {}", optional.get().getFileName(), exception.toString());
               } finally {
                  LOADING.remove(hash);
               }

            }, DECODER);
         }
      }
   }

   private static Optional<Path> find(String hash) {
      Optional<Path> optional = ShareClient.localPath(hash);
      return optional.isPresent() ? optional : SharedTracks.find(hash);
   }

   public static void clear() {
      synchronized(LOADED) {
         LOADED.clear();
      }
   }

   static float[] decode(Path file) throws Exception {
      if (Files.size(file) > 4194304L) {
         throw new IOException("archivo demasiado grande para un pad");
      } else {
         try (AudioDecoder audiodecoder = DecoderFactory.open(file)) {
            int i = Math.max(1, audiodecoder.channels());
            int j = audiodecoder.sampleRate() * 20;
            float[] afloat = new float[Math.min(j, 65536)];
            int k = 0;

            int l;
            for(float[] afloat1 = new float[4096 * i]; k < j; k += l) {
               l = audiodecoder.read(afloat1, Math.min(4096, j - k));
               if (l <= 0) {
                  break;
               }

               if (k + l > afloat.length) {
                  afloat = Arrays.copyOf(afloat, Math.min(j, Math.max(afloat.length * 2, k + l)));
               }

               for(int i1 = 0; i1 < l; ++i1) {
                  float f = 0.0F;

                  for(int j1 = 0; j1 < i; ++j1) {
                     f += afloat1[i1 * i + j1];
                  }

                  afloat[k + i1] = f / (float)i;
               }
            }

            return resample(Arrays.copyOf(afloat, k), audiodecoder.sampleRate());
         }
      }
   }

   static float[] resample(float[] mono, int rate) {
      double d0 = (double)rate / 44100.0D;
      if (Math.abs(d0 - 1.0D) < 1.0E-6D) {
         return mono;
      } else {
         int i = mono.length;
         float[] afloat = new float[(int)((double)i / d0)];

         for(int j = 0; j < afloat.length; ++j) {
            double d1 = (double)j * d0;
            int k = (int)d1;
            float f = (float)(d1 - (double)k);
            afloat[j] = k + 1 < i ? mono[k] + (mono[k + 1] - mono[k]) * f : mono[Math.min(k, i - 1)];
         }

         return afloat;
      }
   }
}
