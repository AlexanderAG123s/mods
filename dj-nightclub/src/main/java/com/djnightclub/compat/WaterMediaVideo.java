package com.djnightclub.compat;

import com.djnightclub.DJNightclub;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.net.URI;
import java.util.Optional;
import java.util.concurrent.Executor;

public final class WaterMediaVideo {
   private static boolean checked;
   private static boolean present;
   private static boolean v3;
   private static Constructor<?> ctor;
   private static Method start;
   private static Method play;
   private static Method pause;
   private static Method release;
   private static Method texture;
   private static Method width;
   private static Method height;
   private static Method mute;
   private static Method setVolume;
   private static Method setRepeat;
   private static Method isReady;
   private static Method isPlaying;
   private static Method isBroken;
   private static Method isLive;
   private static Method isSeekAble;
   private static Method seekTo;
   private static Method getDuration;
   private static Method getTime;
   private static Method isEnded;

   private WaterMediaVideo() {
   }

   public static boolean available() {
      if (!checked) {
         checked = true;

         try {
            Class<?> oclass = Class.forName("org.watermedia.api.player.videolan.VideoPlayer");
            ctor = oclass.getConstructor(Executor.class);
            start = oclass.getMethod("start", URI.class);
            play = oclass.getMethod("play");
            pause = oclass.getMethod("pause");
            release = oclass.getMethod("release");
            texture = oclass.getMethod("texture");
            width = oclass.getMethod("width");
            height = oclass.getMethod("height");
            mute = oclass.getMethod("mute");
            setVolume = oclass.getMethod("setVolume", Integer.TYPE);
            setRepeat = oclass.getMethod("setRepeatMode", Boolean.TYPE);
            isReady = oclass.getMethod("isReady");
            isPlaying = oclass.getMethod("isPlaying");
            isBroken = oclass.getMethod("isBroken");
            isLive = oclass.getMethod("isLive");
            isSeekAble = oclass.getMethod("isSeekAble");
            seekTo = oclass.getMethod("seekTo", Long.TYPE);
            getDuration = oclass.getMethod("getDuration");
            getTime = oclass.getMethod("getTime");
            isEnded = oclass.getMethod("isEnded");
            present = true;
            DJNightclub.LOGGER.info("WaterMedia encontrado: las Pantallas de v\u00eddeo pueden poner v\u00eddeos");
         } catch (Throwable throwable) {
            present = false;
         }

         if (!present && WaterMedia3.available()) {
            v3 = true;
            present = true;
            DJNightclub.LOGGER.info("WATERMeDIA 3 encontrado: las Pantallas de v\u00eddeo pueden poner v\u00eddeos");
         }
      }

      return present && WaterMedia.available();
   }

   public static final class Player {
      private final Object raw;
      private WaterMedia3.Handle h3;

      private Player(Object raw) {
         this.raw = raw;
      }

      public static Optional<WaterMediaVideo.Player> open(URI url, Executor renderThread) {
         if (!WaterMediaVideo.available()) {
            return Optional.empty();
         } else if (WaterMediaVideo.v3) {
            try {
               WaterMediaVideo.Player watermediavideo$player1 = new WaterMediaVideo.Player((Object)null);
               watermediavideo$player1.h3 = new WaterMedia3.Handle(url, true, renderThread);
               watermediavideo$player1.h3.mute(true);
               watermediavideo$player1.h3.setVolume(0);
               watermediavideo$player1.h3.repeat(true);
               watermediavideo$player1.h3.play();
               return Optional.of(watermediavideo$player1);
            } catch (Throwable throwable) {
               DJNightclub.LOGGER.warn("WATERMeDIA 3 no pudo abrir el v\u00eddeo {}: {}", url, throwable.toString());
               return Optional.empty();
            }
         } else {
            try {
               WaterMediaVideo.Player watermediavideo$player = new WaterMediaVideo.Player(WaterMediaVideo.ctor.newInstance(renderThread));
               if (watermediavideo$player.textureId() <= 0) {
                  watermediavideo$player.release();
                  return Optional.empty();
               } else {
                  watermediavideo$player.call(WaterMediaVideo.mute);
                  watermediavideo$player.call(WaterMediaVideo.setVolume, 0);
                  watermediavideo$player.call(WaterMediaVideo.setRepeat, true);
                  watermediavideo$player.call(WaterMediaVideo.start, url);
                  return Optional.of(watermediavideo$player);
               }
            } catch (Throwable throwable1) {
               DJNightclub.LOGGER.warn("WaterMedia no pudo abrir el v\u00eddeo {}: {}", url, throwable1.toString());
               return Optional.empty();
            }
         }
      }

      private Object call(Method m, Object... args) {
         try {
            return m.invoke(this.raw, args);
         } catch (Throwable throwable) {
            return null;
         }
      }

      private boolean flag(Method m) {
         return Boolean.TRUE.equals(this.call(m));
      }

      private long number(Method m) {
         Object object = this.call(m);
         long i;
         if (object instanceof Number number) {
            i = number.longValue();
         } else {
            i = 0L;
         }

         return i;
      }

      public int textureId() {
         return this.h3 != null ? this.h3.texture() : (int)this.number(WaterMediaVideo.texture);
      }

      public int width() {
         return this.h3 != null ? this.h3.width() : (int)this.number(WaterMediaVideo.width);
      }

      public int height() {
         return this.h3 != null ? this.h3.height() : (int)this.number(WaterMediaVideo.height);
      }

      public boolean ready() {
         return this.h3 != null ? this.h3.ready() : this.flag(WaterMediaVideo.isReady);
      }

      public boolean playing() {
         return this.h3 != null ? this.h3.playing() : this.flag(WaterMediaVideo.isPlaying);
      }

      public boolean broken() {
         return this.h3 != null ? this.h3.broken() : this.flag(WaterMediaVideo.isBroken);
      }

      public boolean live() {
         return this.h3 != null ? this.h3.live() : this.flag(WaterMediaVideo.isLive);
      }

      public boolean seekable() {
         return this.h3 != null ? this.h3.seekable() : this.flag(WaterMediaVideo.isSeekAble);
      }

      public boolean ended() {
         return this.h3 != null ? this.h3.ended() : this.flag(WaterMediaVideo.isEnded);
      }

      public long duration() {
         return this.h3 != null ? this.h3.duration() : Math.max(0L, this.number(WaterMediaVideo.getDuration));
      }

      public long time() {
         return this.h3 != null ? this.h3.time() : Math.max(0L, this.number(WaterMediaVideo.getTime));
      }

      public void seekTo(long ms) {
         if (this.h3 != null) {
            this.h3.seekTo(ms);
         } else {
            this.call(WaterMediaVideo.seekTo, ms);
         }

      }

      public void play() {
         if (this.h3 != null) {
            this.h3.play();
         } else {
            this.call(WaterMediaVideo.play);
         }

      }

      public void pause() {
         if (this.h3 != null) {
            this.h3.pause();
         } else {
            this.call(WaterMediaVideo.pause);
         }

      }

      public void keepMuted() {
         if (this.h3 != null) {
            this.h3.mute(true);
         } else {
            this.call(WaterMediaVideo.mute);
            this.call(WaterMediaVideo.setVolume, 0);
         }
      }

      public void release() {
         if (this.h3 != null) {
            this.h3.release();
         } else {
            this.call(WaterMediaVideo.release);
         }

      }
   }
}
