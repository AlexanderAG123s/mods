package com.djnightclub.client.screen;

import com.djnightclub.DJNightclub;
import com.djnightclub.client.external.TrustedHosts;
import com.djnightclub.compat.WaterMediaVideo;
import com.djnightclub.config.DJNightclubConfig;
import com.djnightclub.dj.AudioUrls;
import com.djnightclub.dj.YouTubeLinks;
import com.djnightclub.screen.ScreenContent;
import java.net.URI;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

public final class ScreenVideos {
   public static final int MAX_PLAYERS = 4;
   private static final long FORGET_MS = 5000L;
   private static final Map<ScreenVideos.Key, ScreenVideos.Entry> OPEN = new HashMap<>();
   private static int nextId;

   private ScreenVideos() {
   }

   public static ScreenVideos.Result frame(ScreenContent.Image item, String session, long positionMs, boolean paused) {
      if (!WaterMediaVideo.available()) {
         return ScreenVideos.Result.of(ScreenVideos.State.NO_WATERMEDIA);
      } else if (!DJNightclubConfig.SCREEN_SHOW_IMAGES.get()) {
         return ScreenVideos.Result.of(ScreenVideos.State.DISABLED);
      } else {
         URI uri;
         if (item.url()) {
            if (!DJNightclubConfig.URL_AUDIO.get()) {
               return ScreenVideos.Result.of(ScreenVideos.State.DISABLED);
            }

            if (!isYouTube(item.id()) && !TrustedHosts.isTrusted(AudioUrls.host(item.id()))) {
               return ScreenVideos.Result.of(ScreenVideos.State.UNTRUSTED);
            }

            uri = URI.create(item.id());
         } else {
            Optional<Path> optional = ScreenImages.localFile(item);
            if (optional.isEmpty()) {
               return ScreenVideos.Result.of(ScreenVideos.State.LOADING);
            }

            uri = optional.get().toUri();
         }

         ScreenVideos.Key screenvideos$key = new ScreenVideos.Key(item, session);
         ScreenVideos.Entry screenvideos$entry = OPEN.get(screenvideos$key);
         if (screenvideos$entry == null) {
            if (OPEN.size() >= 4) {
               return ScreenVideos.Result.of(ScreenVideos.State.TOO_MANY);
            }

            Minecraft minecraft = Minecraft.getInstance();
            Optional<WaterMediaVideo.Player> optional1 = WaterMediaVideo.Player.open(uri, minecraft);
            if (optional1.isEmpty()) {
               return ScreenVideos.Result.of(ScreenVideos.State.FAILED);
            }

            ResourceLocation resourcelocation = DJNightclub.id("screen_video/" + nextId++);
            minecraft.getTextureManager().register(resourcelocation, new ScreenVideos.Borrowed(optional1.get()));
            screenvideos$entry = new ScreenVideos.Entry(optional1.get(), resourcelocation);
            OPEN.put(screenvideos$key, screenvideos$entry);
         }

         screenvideos$entry.lastSeen = System.currentTimeMillis();
         WaterMediaVideo.Player watermediavideo$player = screenvideos$entry.player;
         if (watermediavideo$player.broken()) {
            return ScreenVideos.Result.of(ScreenVideos.State.FAILED);
         } else {
            if (watermediavideo$player.ready() && (!screenvideos$entry.synced || paused != screenvideos$entry.paused)) {
               screenvideos$entry.synced = true;
               screenvideos$entry.paused = paused;
               long i = watermediavideo$player.duration();
               if (positionMs >= 0L && !watermediavideo$player.live() && watermediavideo$player.seekable() && (positionMs > 1000L || paused)) {
                  watermediavideo$player.seekTo(i > 2000L ? positionMs % i : positionMs);
               }

               if (paused) {
                  watermediavideo$player.pause();
               } else {
                  watermediavideo$player.play();
               }

               watermediavideo$player.keepMuted();
            }

            if (!paused && watermediavideo$player.ended()) {
               watermediavideo$player.play();
            }

            return watermediavideo$player.ready() && watermediavideo$player.width() > 1 && watermediavideo$player.height() > 1 ? new ScreenVideos.Result(ScreenVideos.State.READY, new ScreenVideos.Frame(screenvideos$entry.texture, watermediavideo$player.width(), watermediavideo$player.height())) : ScreenVideos.Result.of(ScreenVideos.State.LOADING);
         }
      }
   }

   public static boolean isYouTube(String url) {
      return YouTubeLinks.extractVideoId(url).isPresent();
   }

   public static void tick() {
      if (!OPEN.isEmpty()) {
         long i = System.currentTimeMillis();
         Iterator<Map.Entry<ScreenVideos.Key, ScreenVideos.Entry>> iterator = OPEN.entrySet().iterator();

         while(iterator.hasNext()) {
            Map.Entry<ScreenVideos.Key, ScreenVideos.Entry> entry = iterator.next();
            if (i - (entry.getValue()).lastSeen > 5000L) {
               release(entry.getValue());
               iterator.remove();
            } else {
               (entry.getValue()).player.keepMuted();
            }
         }

      }
   }

   private static void release(ScreenVideos.Entry e) {
      Minecraft.getInstance().getTextureManager().release(e.texture);
      e.player.release();
   }

   public static void clear() {
      for(ScreenVideos.Entry screenvideos$entry : OPEN.values()) {
         release(screenvideos$entry);
      }

      OPEN.clear();
   }

   private static final class Borrowed extends AbstractTexture {
      private final WaterMediaVideo.Player player;

      Borrowed(WaterMediaVideo.Player player) {
         this.player = player;
         this.id = player.textureId();
      }

      public int getId() {
         int i = this.player.textureId();
         if (i > 0) {
            this.id = i;
         }

         return this.id;
      }

      public void load(ResourceManager manager) {
      }

      public void releaseId() {
         this.id = -1;
      }
   }

   private static final class Entry {
      final WaterMediaVideo.Player player;
      final ResourceLocation texture;
      long lastSeen;
      boolean synced;
      boolean paused;

      Entry(WaterMediaVideo.Player player, ResourceLocation texture) {
         this.player = player;
         this.texture = texture;
      }
   }

   public static record Frame(ResourceLocation texture, int width, int height) {
   }

   private static record Key(ScreenContent.Image item, String session) {
   }

   public static record Result(ScreenVideos.State state, ScreenVideos.Frame frame) {
      static ScreenVideos.Result of(ScreenVideos.State s) {
         return new ScreenVideos.Result(s, (ScreenVideos.Frame)null);
      }
   }

   public static enum State {
      NO_WATERMEDIA,
      DISABLED,
      UNTRUSTED,
      LOADING,
      READY,
      FAILED,
      TOO_MANY;
   }
}
