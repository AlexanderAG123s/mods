package com.djnightclub.client.library;

import com.djnightclub.DJNightclub;
import com.djnightclub.client.external.UrlAudio;
import com.djnightclub.config.DJNightclubConfig;
import com.djnightclub.dj.DeckState;
import com.djnightclub.dj.QueueEntry;
import com.djnightclub.dj.SourceType;
import com.djnightclub.dj.YouTubeLinks;
import com.djnightclub.share.SharedTracks;
import com.mojang.blaze3d.platform.NativeImage;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

public final class CoverArt {
   public static final int SIZE = 64;
   private static final int MAX_TEXTURES = 256;
   private static final Map<String, CoverArt.Entry> CACHE = new LinkedHashMap<>(64, 0.75F, true);
   private static int counter;
   private static final ExecutorService EXEC = Executors.newSingleThreadExecutor((r) -> {
      Thread thread = new Thread(r, "DJNightclub-Covers");
      thread.setDaemon(true);
      thread.setPriority(1);
      return thread;
   });
   private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(6L)).followRedirects(Redirect.NORMAL).build();

   private CoverArt() {
   }

   public static boolean enabled() {
      return DJNightclubConfig.COVER_ART.get();
   }

   public static Optional<ResourceLocation> local(String trackId, String hash) {
      return enabled() && !trackId.isEmpty() ? get("local:" + trackId, () -> {
         Optional<Path> optional = MusicLibrary.get().resolve(trackId);
         if (optional.isEmpty() && SharedTracks.isValidHash(hash)) {
            optional = SharedTracks.find(hash);
         }

         return optional.flatMap(CoverExtractor::read).orElse((byte[])null);
      }, false) : Optional.empty();
   }

   public static Optional<ResourceLocation> url(String url) {
      return enabled() && !url.isEmpty() ? get("url:" + url, () -> {
         return UrlAudio.cachedFile(url).flatMap(CoverExtractor::read).orElse((byte[])null);
      }, true) : Optional.empty();
   }

   public static Optional<ResourceLocation> youtube(String videoId) {
      return enabled() && YouTubeLinks.isValidVideoId(videoId) ? get("yt:" + videoId, () -> {
         try {
            HttpRequest httprequest = HttpRequest.newBuilder(URI.create("https://i.ytimg.com/vi/" + videoId + "/mqdefault.jpg")).timeout(Duration.ofSeconds(10L)).GET().build();
            HttpResponse<byte[]> httpresponse = HTTP.send(httprequest, BodyHandlers.ofByteArray());
            return httpresponse.statusCode() == 200 && ((byte[])httpresponse.body()).length < 4194304 ? httpresponse.body() : null;
         } catch (Exception exception) {
            return null;
         }
      }, false) : Optional.empty();
   }

   public static Optional<ResourceLocation> forDeck(DeckState s) {
      Optional optional;
      switch (s.source()) {
         case LOCAL_FILE:
            optional = local(s.trackId(), s.hash());
            break;
         case URL:
            optional = s.isLive() ? Optional.empty() : url(s.trackId());
            break;
         case YOUTUBE:
            optional = youtube(s.trackId());
            break;
         default:
            optional = Optional.empty();
      }

      return optional;
   }

   public static Optional<ResourceLocation> forEntry(QueueEntry e) {
      Optional optional;
      switch (e.source()) {
         case LOCAL_FILE:
            optional = local(e.id(), e.hash());
            break;
         case URL:
            optional = url(e.id());
            break;
         case YOUTUBE:
            optional = youtube(e.id());
            break;
         default:
            optional = Optional.empty();
      }

      return optional;
   }

   public static String label(SourceType source, String id) {
      if (source == SourceType.YOUTUBE) {
         return "YT";
      } else {
         String s = id;
         int i = id.indexOf(63);
         if (i >= 0) {
            s = id.substring(0, i);
         }

         int j = s.lastIndexOf(46);
         String s1 = j >= 0 && j > s.lastIndexOf(47) ? s.substring(j + 1).toUpperCase(Locale.ROOT) : "";
         if (s1.length() >= 2 && s1.length() <= 4) {
            return s1;
         } else {
            return source == SourceType.URL ? "URL" : "?";
         }
      }
   }

   private static Optional<ResourceLocation> get(String key, Supplier<byte[]> loader, boolean retryIfMissing) {
      CoverArt.Entry coverart$entry = CACHE.get(key);
      long i = System.currentTimeMillis();
      if (coverart$entry == null || coverart$entry.state == CoverArt.State.NONE && coverart$entry.retryAt > 0L && i >= coverart$entry.retryAt) {
         if (coverart$entry == null) {
            coverart$entry = new CoverArt.Entry();
            CACHE.put(key, coverart$entry);
            evict();
         }

         coverart$entry.state = CoverArt.State.LOADING;
         CoverArt.Entry coverart$entry1 = coverart$entry;
         EXEC.submit(() -> {
            load(key, coverart$entry1, loader, retryIfMissing);
         });
      }

      return coverart$entry.state == CoverArt.State.READY ? Optional.of(coverart$entry.texture) : Optional.empty();
   }

   private static void load(String key, CoverArt.Entry entry, Supplier<byte[]> loader, boolean retryIfMissing) {
      int[] aint = null;

      try {
         byte[] abyte = loader.get();
         if (abyte != null) {
            aint = decode(abyte);
         }
      } catch (Throwable throwable) {
         DJNightclub.LOGGER.debug("Car\u00e1tula de {} no v\u00e1lida: {}", key, throwable.toString());
      }

      int[] aint1 = aint;
      Minecraft.getInstance().execute(() -> {
         if (CACHE.get(key) == entry) {
            if (aint1 == null) {
               entry.state = CoverArt.State.NONE;
               entry.retryAt = retryIfMissing ? System.currentTimeMillis() + 10000L : 0L;
            } else {
               NativeImage nativeimage = new NativeImage(64, 64, false);

               for(int i = 0; i < 64; ++i) {
                  for(int j = 0; j < 64; ++j) {
                     nativeimage.setPixelRGBA(j, i, aint1[i * 64 + j]);
                  }
               }

               ResourceLocation resourcelocation = new ResourceLocation("dj_nightclub", "cover/" + counter++);
               Minecraft.getInstance().getTextureManager().register(resourcelocation, new DynamicTexture(nativeimage));
               entry.texture = resourcelocation;
               entry.state = CoverArt.State.READY;
            }
         }
      });
   }

   static int[] decode(byte[] bytes) {
      ByteBuffer bytebuffer = MemoryUtil.memAlloc(bytes.length);

      Object object1;
      try {
         MemoryStack memorystack;
         label348: {
            memorystack = MemoryStack.stackPush();

            int[] aint1;
            label349: {
               Object side;
               try {
                  bytebuffer.put(bytes).flip();
                  IntBuffer intbuffer = memorystack.mallocInt(1);
                  IntBuffer intbuffer1 = memorystack.mallocInt(1);
                  IntBuffer intbuffer2 = memorystack.mallocInt(1);
                  ByteBuffer bytebuffer1 = STBImage.stbi_load_from_memory(bytebuffer, intbuffer, intbuffer1, intbuffer2, 4);
                  if (bytebuffer1 == null) {
                     object1 = null;
                     break label348;
                  }

                  try {
                     int i = intbuffer.get(0);
                     int j = intbuffer1.get(0);
                     if (i > 0 && j > 0) {
                        int j4 = Math.min(i, j);
                        int k = (i - j4) / 2;
                        int l = (j - j4) / 2;
                        int[] aint = new int[4096];

                        for(int i1 = 0; i1 < 64; ++i1) {
                           int j1 = l + i1 * j4 / 64;
                           int k1 = Math.max(j1 + 1, l + (i1 + 1) * j4 / 64);

                           for(int l1 = 0; l1 < 64; ++l1) {
                              int i2 = k + l1 * j4 / 64;
                              int j2 = Math.max(i2 + 1, k + (l1 + 1) * j4 / 64);
                              long k2 = 0L;
                              long l2 = 0L;
                              long i3 = 0L;
                              long j3 = 0L;

                              for(int k3 = j1; k3 < k1; ++k3) {
                                 for(int l3 = i2; l3 < j2; ++l3) {
                                    int i4 = (k3 * i + l3) * 4;
                                    k2 += (long)(bytebuffer1.get(i4) & 255);
                                    l2 += (long)(bytebuffer1.get(i4 + 1) & 255);
                                    i3 += (long)(bytebuffer1.get(i4 + 2) & 255);
                                    ++j3;
                                 }
                              }

                              aint[i1 * 64 + l1] = -16777216 | (int)(i3 / j3) << 16 | (int)(l2 / j3) << 8 | (int)(k2 / j3);
                           }
                        }

                        aint1 = aint;
                        break label349;
                     }

                     side = null;
                  } finally {
                     STBImage.stbi_image_free(bytebuffer1);
                  }
               } catch (Throwable throwable1) {
                  if (memorystack != null) {
                     try {
                        memorystack.close();
                     } catch (Throwable throwable) {
                        throwable1.addSuppressed(throwable);
                     }
                  }

                  throw throwable1;
               }

               if (memorystack != null) {
                  memorystack.close();
               }

               return (int[])side;
            }

            if (memorystack != null) {
               memorystack.close();
            }

            return aint1;
         }

         if (memorystack != null) {
            memorystack.close();
         }
      } finally {
         MemoryUtil.memFree(bytebuffer);
      }

      return (int[])object1;
   }

   private static void evict() {
      while(CACHE.size() > 256) {
         Iterator<Map.Entry<String, CoverArt.Entry>> iterator = CACHE.entrySet().iterator();
         CoverArt.Entry coverart$entry = iterator.next().getValue();
         iterator.remove();
         if (coverart$entry.texture != null) {
            Minecraft.getInstance().getTextureManager().release(coverart$entry.texture);
         }
      }

   }

   public static void clear() {
      for(CoverArt.Entry coverart$entry : CACHE.values()) {
         if (coverart$entry.texture != null) {
            Minecraft.getInstance().getTextureManager().release(coverart$entry.texture);
         }
      }

      CACHE.clear();
   }

   private static final class Entry {
      CoverArt.State state = CoverArt.State.LOADING;
      ResourceLocation texture;
      long retryAt;
   }

   private static enum State {
      LOADING,
      NONE,
      READY;
   }
}
