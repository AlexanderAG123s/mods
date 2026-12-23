package com.djnightclub.client.screen;

import com.djnightclub.DJNightclub;
import com.djnightclub.client.external.TrustedHosts;
import com.djnightclub.client.share.ShareClient;
import com.djnightclub.config.DJNightclubConfig;
import com.djnightclub.dj.AudioUrls;
import com.djnightclub.screen.ScreenContent;
import com.djnightclub.share.SharedTracks;
import com.djnightclub.util.ModPaths;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.PointerBuffer;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

public final class ScreenImages {
   private static final int MAX_SIDE = 512;
   private static final int MAX_GIF_SIDE = 256;
   private static final int MAX_FRAMES = 150;
   private static final long MAX_BYTES = 16777216L;
   private static final int MAX_CACHED = 64;
   private static final Map<String, ScreenImages.Entry> CACHE = new LinkedHashMap<>(16, 0.75F, true);
   private static int counter;
   private static final ExecutorService EXEC = Executors.newSingleThreadExecutor((r) -> {
      Thread thread = new Thread(r, "DJNightclub-ScreenImages");
      thread.setDaemon(true);
      thread.setPriority(1);
      return thread;
   });
   private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8L)).followRedirects(Redirect.NORMAL).build();
   private static long retryAt;

   private ScreenImages() {
   }

   public static Path directory() {
      return ModPaths.root().resolve("images");
   }

   public static List<String> listLocal() {
      List<String> list = new ArrayList<>();
      Path path = directory();
      if (!Files.isDirectory(path)) {
         return list;
      } else {
         try (Stream<Path> stream = Files.walk(path, 4)) {
            stream.filter((x$0) -> {
               return Files.isRegularFile(x$0);
            }).forEach((p) -> {
               String s = path.relativize(p).toString().replace('\\', '/');
               if (ScreenContent.Image.isValidName(s)) {
                  list.add(s);
               }

            });
         } catch (Exception exception) {
         }

         list.sort(String.CASE_INSENSITIVE_ORDER);
         return list;
      }
   }

   public static Optional<Path> resolveLocal(String name) {
      if (!ScreenContent.Image.isValidName(name)) {
         return Optional.empty();
      } else {
         Path path = directory().resolve(name).normalize();
         return path.startsWith(directory().normalize()) && Files.isRegularFile(path) ? Optional.of(path) : Optional.empty();
      }
   }

   public static Optional<Path> localFile(ScreenContent.Image img) {
      if (img.url()) {
         return Optional.empty();
      } else {
         if (!img.hash().isEmpty()) {
            Optional<Path> optional = SharedTracks.find(img.hash());
            if (optional.isPresent()) {
               return optional;
            }
         }

         Optional<Path> optional1 = resolveLocal(img.id());
         if (optional1.isPresent()) {
            return optional1;
         } else {
            if (!img.hash().isEmpty()) {
               ShareClient.request(img.hash());
            }

            return Optional.empty();
         }
      }
   }

   private static ScreenImages.Entry entry(ScreenContent.Image img) {
      String s = (img.url() ? "url:" : "file:") + img.id() + "#" + img.hash();
      ScreenImages.Entry screenimages$entry = CACHE.get(s);
      if (screenimages$entry != null) {
         return screenimages$entry;
      } else {
         screenimages$entry = new ScreenImages.Entry();
         CACHE.put(s, screenimages$entry);
         evict();
         if (!DJNightclubConfig.SCREEN_SHOW_IMAGES.get()) {
            screenimages$entry.state = ScreenImages.State.DISABLED;
            return screenimages$entry;
         } else {
            if (img.url()) {
               String s1 = AudioUrls.host(img.id());
               screenimages$entry.host = s1;
               if (!DJNightclubConfig.URL_AUDIO.get()) {
                  screenimages$entry.state = ScreenImages.State.DISABLED;
                  return screenimages$entry;
               }

               if (!TrustedHosts.isTrusted(s1)) {
                  screenimages$entry.state = ScreenImages.State.UNTRUSTED;
                  return screenimages$entry;
               }
            }

            final ScreenImages.Entry fentry = screenimages$entry;
            EXEC.submit(() -> {
               load(s, fentry, img);
            });
            return screenimages$entry;
         }
      }
   }

   public static ScreenImages.State state(ScreenContent.Image img) {
      return entry(img).state;
   }

   public static Optional<ScreenImages.Frames> frames(ScreenContent.Image img) {
      ScreenImages.Entry screenimages$entry = entry(img);
      return screenimages$entry.state == ScreenImages.State.READY ? Optional.of(screenimages$entry.frames) : Optional.empty();
   }

   public static String untrustedHost(ScreenContent.Image img) {
      return entry(img).host;
   }

   public static void retryMissing() {
      CACHE.values().removeIf((e) -> {
         return e.state == ScreenImages.State.UNTRUSTED || e.state == ScreenImages.State.FAILED || e.state == ScreenImages.State.DISABLED;
      });
   }

   private static byte[] read(ScreenContent.Image img) throws Exception {
      if (!img.url()) {
         Optional<Path> optional = localFile(img);
         return optional.isPresent() && Files.size(optional.get()) <= 16777216L ? Files.readAllBytes(optional.get()) : null;
      } else {
         HttpRequest httprequest = HttpRequest.newBuilder(URI.create(img.id())).timeout(Duration.ofSeconds(20L)).GET().build();
         HttpResponse<InputStream> httpresponse = HTTP.send(httprequest, BodyHandlers.ofInputStream());
         if (httpresponse.statusCode() != 200) {
            throw new IOException("HTTP " + httpresponse.statusCode());
         } else {
            try (InputStream inputstream = httpresponse.body()) {
               byte[] abyte = inputstream.readNBytes(16777217);
               if ((long)abyte.length > 16777216L) {
                  throw new IOException("too big");
               } else {
                  return abyte;
               }
            }
         }
      }
   }

   private static void load(String key, ScreenImages.Entry entry, ScreenContent.Image img) {
      new ArrayList();

      List<int[]> frames;
      int[] aint;
      int i;
      int j;
      try {
         byte[] abyte = read(img);
         if (abyte == null) {
            Minecraft.getInstance().execute(() -> {
               entry.state = ScreenImages.State.FAILED;
               retryLater();
            });
            return;
         }

         boolean flag = abyte.length > 3 && abyte[0] == 71 && abyte[1] == 73 && abyte[2] == 70;
         ScreenImages.Decoded screenimages$decoded = flag ? decodeGif(abyte) : decodeStill(abyte);
         if (screenimages$decoded == null) {
            throw new IOException("decode");
         }

         frames = screenimages$decoded.frames;
         aint = screenimages$decoded.delays;
         i = screenimages$decoded.w;
         j = screenimages$decoded.h;
      } catch (Throwable throwable) {
         DJNightclub.LOGGER.debug("Imagen de pantalla {} no v\u00e1lida: {}", img.id(), throwable.toString());
         Minecraft.getInstance().execute(() -> {
            entry.state = ScreenImages.State.FAILED;
         });
         return;
      }

      Minecraft.getInstance().execute(() -> {
         if (CACHE.get(key) == entry) {
            List<ResourceLocation> list1 = new ArrayList();

            for(int[] aint1 : frames) {
               NativeImage nativeimage = new NativeImage(i, j, false);

               for(int k = 0; k < j; ++k) {
                  for(int l = 0; l < i; ++l) {
                     nativeimage.setPixelRGBA(l, k, aint1[k * i + l]);
                  }
               }

               ResourceLocation resourcelocation = new ResourceLocation("dj_nightclub", "screen/" + counter++);
               Minecraft.getInstance().getTextureManager().register(resourcelocation, new DynamicTexture(nativeimage));
               list1.add(resourcelocation);
            }

            int i1 = 0;

            for(int j1 : aint) {
               i1 += j1;
            }

            entry.frames = new ScreenImages.Frames(list1, aint, i1, i, j);
            entry.state = ScreenImages.State.READY;
         }
      });
   }

   private static void retryLater() {
      retryAt = System.currentTimeMillis() + 4000L;
   }

   public static void tick() {
      if (retryAt > 0L && System.currentTimeMillis() >= retryAt) {
         retryAt = 0L;
         CACHE.values().removeIf((e) -> {
            return e.state == ScreenImages.State.FAILED;
         });
      }

   }

   private static ScreenImages.Decoded decodeStill(byte[] bytes) {
      ByteBuffer bytebuffer = MemoryUtil.memAlloc(bytes.length);

      Object object;
      try {
         MemoryStack memorystack = MemoryStack.stackPush();

         label174: {
            ScreenImages.Decoded screenimages$decoded;
            try {
               bytebuffer.put(bytes).flip();
               IntBuffer intbuffer = memorystack.mallocInt(1);
               IntBuffer intbuffer1 = memorystack.mallocInt(1);
               IntBuffer intbuffer2 = memorystack.mallocInt(1);
               ByteBuffer bytebuffer1 = STBImage.stbi_load_from_memory(bytebuffer, intbuffer, intbuffer1, intbuffer2, 4);
               if (bytebuffer1 == null) {
                  object = null;
                  break label174;
               }

               try {
                  int[] aint = fit(intbuffer.get(0), intbuffer1.get(0), 512);
                  screenimages$decoded = new ScreenImages.Decoded(List.of(scale(bytebuffer1, 0, intbuffer.get(0), intbuffer1.get(0), aint[0], aint[1])), new int[]{0}, aint[0], aint[1]);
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

            return screenimages$decoded;
         }

         if (memorystack != null) {
            memorystack.close();
         }
      } finally {
         MemoryUtil.memFree(bytebuffer);
      }

      return (ScreenImages.Decoded)object;
   }

   private static ScreenImages.Decoded decodeGif(byte[] bytes) {
      ByteBuffer bytebuffer = MemoryUtil.memAlloc(bytes.length);

      Object object;
      try {
         MemoryStack memorystack = MemoryStack.stackPush();

         label228: {
            ScreenImages.Decoded screenimages$decoded;
            try {
               bytebuffer.put(bytes).flip();
               PointerBuffer pointerbuffer = memorystack.mallocPointer(1);
               IntBuffer intbuffer = memorystack.mallocInt(1);
               IntBuffer intbuffer1 = memorystack.mallocInt(1);
               IntBuffer intbuffer2 = memorystack.mallocInt(1);
               IntBuffer intbuffer3 = memorystack.mallocInt(1);
               ByteBuffer bytebuffer1 = STBImage.stbi_load_gif_from_memory(bytebuffer, pointerbuffer, intbuffer, intbuffer1, intbuffer2, intbuffer3, 4);
               if (bytebuffer1 == null) {
                  object = null;
                  break label228;
               }

               try {
                  int i = intbuffer.get(0);
                  int j = intbuffer1.get(0);
                  int k = Math.min(intbuffer2.get(0), 150);
                  IntBuffer intbuffer4 = MemoryUtil.memIntBuffer(pointerbuffer.get(0), intbuffer2.get(0));
                  int[] aint = fit(i, j, 256);
                  List<int[]> list = new ArrayList<>();
                  int[] aint1 = new int[k];

                  for(int l = 0; l < k; ++l) {
                     list.add(scale(bytebuffer1, l * i * j * 4, i, j, aint[0], aint[1]));
                     int i1 = intbuffer4.get(l);
                     aint1[l] = i1 <= 10 ? 100 : i1;
                  }

                  STBImage.nstbi_image_free(pointerbuffer.get(0));
                  screenimages$decoded = new ScreenImages.Decoded(list, aint1, aint[0], aint[1]);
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

            return screenimages$decoded;
         }

         if (memorystack != null) {
            memorystack.close();
         }
      } finally {
         MemoryUtil.memFree(bytebuffer);
      }

      return (ScreenImages.Decoded)object;
   }

   private static int[] fit(int w, int h, int max) {
      if (w <= max && h <= max) {
         return new int[]{w, h};
      } else {
         double d0 = Math.min((double)max / (double)w, (double)max / (double)h);
         return new int[]{Math.max(1, (int)Math.round((double)w * d0)), Math.max(1, (int)Math.round((double)h * d0))};
      }
   }

   private static int[] scale(ByteBuffer data, int offset, int sw, int sh, int dw, int dh) {
      int[] aint = new int[dw * dh];

      for(int i = 0; i < dh; ++i) {
         int j = i * sh / dh;
         int k = Math.max(j + 1, (i + 1) * sh / dh);

         for(int l = 0; l < dw; ++l) {
            int i1 = l * sw / dw;
            int j1 = Math.max(i1 + 1, (l + 1) * sw / dw);
            long k1 = 0L;
            long l1 = 0L;
            long i2 = 0L;
            long j2 = 0L;
            long k2 = 0L;

            for(int l2 = j; l2 < k; ++l2) {
               for(int i3 = i1; i3 < j1; ++i3) {
                  int j3 = offset + (l2 * sw + i3) * 4;
                  k1 += (long)(data.get(j3) & 255);
                  l1 += (long)(data.get(j3 + 1) & 255);
                  i2 += (long)(data.get(j3 + 2) & 255);
                  j2 += (long)(data.get(j3 + 3) & 255);
                  ++k2;
               }
            }

            aint[i * dw + l] = (int)(j2 / k2) << 24 | (int)(i2 / k2) << 16 | (int)(l1 / k2) << 8 | (int)(k1 / k2);
         }
      }

      return aint;
   }

   private static void evict() {
      label19:
      while(true) {
         if (CACHE.size() > 64) {
            Iterator<Map.Entry<String, ScreenImages.Entry>> iterator = CACHE.entrySet().iterator();
            ScreenImages.Entry screenimages$entry = iterator.next().getValue();
            iterator.remove();
            if (screenimages$entry.frames == null) {
               continue;
            }

            Iterator iterator1 = screenimages$entry.frames.textures().iterator();

            while(true) {
               if (!iterator1.hasNext()) {
                  continue label19;
               }

               ResourceLocation resourcelocation = (ResourceLocation)iterator1.next();
               Minecraft.getInstance().getTextureManager().release(resourcelocation);
            }
         }

         return;
      }
   }

   public static void clear() {
      for(ScreenImages.Entry screenimages$entry : CACHE.values()) {
         if (screenimages$entry.frames != null) {
            for(ResourceLocation resourcelocation : screenimages$entry.frames.textures()) {
               Minecraft.getInstance().getTextureManager().release(resourcelocation);
            }
         }
      }

      CACHE.clear();
   }

   private static record Decoded(List<int[]> frames, int[] delays, int w, int h) {
   }

   private static final class Entry {
      volatile ScreenImages.State state = ScreenImages.State.LOADING;
      ScreenImages.Frames frames;
      String host = "";
   }

   public static record Frames(List<ResourceLocation> textures, int[] delaysMs, int totalMs, int width, int height) {
      public ResourceLocation at(long ms) {
         if (this.textures.size() != 1 && this.totalMs > 0) {
            long i = (long)Math.floorMod(ms, this.totalMs);

            for(int j = 0; j < this.delaysMs.length; ++j) {
               i -= (long)this.delaysMs[j];
               if (i < 0L) {
                  return (ResourceLocation)this.textures.get(j);
               }
            }

            return (ResourceLocation)this.textures.get(this.textures.size() - 1);
         } else {
            return (ResourceLocation)this.textures.get(0);
         }
      }
   }

   public static enum State {
      LOADING,
      READY,
      FAILED,
      UNTRUSTED,
      DISABLED;
   }
}
