package com.djnightclub.compat;

import com.djnightclub.DJNightclub;
import java.lang.reflect.Method;
import java.net.URI;
import java.util.concurrent.Executor;
import java.util.function.Supplier;

final class WaterMedia3 {
   private static boolean checked;
   private static boolean present;
   private static Class<?> mrlClass;
   private static Method mrl;
   private static Method player;
   private static Method glEngine;
   private static Method alEngine;
   private static Method mrlStatus;
   private static Method start;
   private static Method startPaused;
   private static Method resume;
   private static Method pause;
   private static Method status;
   private static Method seek;
   private static Method time;
   private static Method duration;
   private static Method volume;
   private static Method mute;
   private static Method repeat;
   private static Method release;
   private static Method ended;
   private static Method live;
   private static Method canSeek;
   private static Method canPlay;
   private static Method playing;
   private static Method error;
   private static Method texture;
   private static Method width;
   private static Method height;

   private WaterMedia3() {
   }

   static boolean available() {
      if (!checked) {
         checked = true;

         try {
            Class<?> oclass = Class.forName("org.watermedia.api.player.PlayerAPI");
            Class<?> oclass1 = Class.forName("org.watermedia.api.player.MediaPlayer");
            mrlClass = Class.forName("org.watermedia.api.player.MRL");
            mrl = oclass.getMethod("mrl", URI.class);
            player = oclass.getMethod("player", mrlClass, Supplier.class, Supplier.class);
            glEngine = oclass.getMethod("glEngine", Thread.class, Executor.class);
            alEngine = oclass.getMethod("alEngine");
            mrlStatus = mrlClass.getMethod("status");
            start = oclass1.getMethod("start");
            startPaused = oclass1.getMethod("startPaused");
            status = oclass1.getMethod("status");
            resume = oclass1.getMethod("resume");
            pause = oclass1.getMethod("pause");
            seek = oclass1.getMethod("seek", Long.TYPE);
            time = oclass1.getMethod("time");
            duration = oclass1.getMethod("duration");
            volume = oclass1.getMethod("volume", Integer.TYPE);
            mute = oclass1.getMethod("mute", Boolean.TYPE);
            repeat = oclass1.getMethod("repeat", Boolean.TYPE);
            release = oclass1.getMethod("release");
            ended = oclass1.getMethod("ended");
            live = oclass1.getMethod("live");
            canSeek = oclass1.getMethod("canSeek");
            canPlay = oclass1.getMethod("canPlay");
            playing = oclass1.getMethod("playing");
            error = oclass1.getMethod("error");
            texture = oclass1.getMethod("texture");
            width = oclass1.getMethod("width");
            height = oclass1.getMethod("height");
            present = true;
            DJNightclub.LOGGER.info("WATERMeDIA 3 encontrado: YouTube y v\u00eddeos con su API nueva (el sonido va directo)");
         } catch (Throwable throwable) {
            present = false;
         }
      }

      return present;
   }

   static final class Handle {
      private final Object mrlObj;
      private final boolean video;
      private final Executor renderEx;
      private final Thread renderThread;
      private Object raw;
      private boolean started;
      private boolean wantPlaying;
      private boolean muted;
      private boolean loop;
      private boolean failed;
      private int vol = 100;

      Handle(URI url, boolean video, Executor renderEx) throws Exception {
         this.mrlObj = WaterMedia3.mrl.invoke((Object)null, url);
         this.video = video;
         this.renderEx = renderEx;
         this.renderThread = video ? Thread.currentThread() : null;
      }

      private Object raw() {
         if (this.raw == null && !this.failed) {
            try {
               Supplier<Object> supplier = () -> {
                  return invokeStatic(WaterMedia3.alEngine);
               };
               Supplier<Object> supplier1 = this.video ? () -> {
                  return invokeStatic(WaterMedia3.glEngine, this.renderThread, this.renderEx);
               } : () -> {
                  return null;
               };
               Object object = WaterMedia3.player.invoke((Object)null, this.mrlObj, supplier1, supplier);
               if (object == null) {
                  Object object1 = WaterMedia3.mrlStatus.invoke(this.mrlObj);
                  if (object1 != null && object1.toString().equalsIgnoreCase("ERROR")) {
                     this.failed = true;
                  }

                  return null;
               }

               this.raw = object;
               this.call(WaterMedia3.volume, this.vol);
               if (this.muted) {
                  this.call(WaterMedia3.mute, true);
               }

               if (this.loop) {
                  this.call(WaterMedia3.repeat, true);
               }

               this.started = true;
               this.call(this.wantPlaying ? WaterMedia3.start : WaterMedia3.startPaused);
            } catch (Throwable throwable) {
               this.failed = true;
               DJNightclub.LOGGER.warn("WATERMeDIA 3 no pudo crear el reproductor: {}", throwable.toString());
            }

            return this.raw;
         } else {
            return this.raw;
         }
      }

      private static Object invokeStatic(Method m, Object... args) {
         try {
            return m.invoke((Object)null, args);
         } catch (Throwable throwable) {
            throw new IllegalStateException(throwable);
         }
      }

      private Object call(Method m, Object... args) {
         Object object = this.raw();
         if (object == null) {
            return null;
         } else {
            try {
               return m.invoke(object, args);
            } catch (Throwable throwable) {
               return null;
            }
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

      void play() {
         this.wantPlaying = true;
         if (this.raw() != null) {
            String s = String.valueOf(this.call(WaterMedia3.status));
            if (this.started && !s.equals("STOPPED") && !s.equals("ENDED") && !s.equals("ERROR")) {
               if (!s.equals("PLAYING")) {
                  this.call(WaterMedia3.resume);
               }
            } else {
               this.started = true;
               this.call(WaterMedia3.start);
            }

         }
      }

      void pause() {
         this.wantPlaying = false;
         this.call(WaterMedia3.pause);
      }

      void seekTo(long ms) {
         this.call(WaterMedia3.seek, Math.max(0L, ms));
      }

      void setVolume(int v) {
         this.vol = Math.max(0, Math.min(100, v));
         this.call(WaterMedia3.volume, this.vol);
      }

      void mute(boolean m) {
         this.muted = m;
         this.call(WaterMedia3.mute, m);
      }

      void repeat(boolean r) {
         this.loop = r;
         this.call(WaterMedia3.repeat, r);
      }

      long time() {
         return Math.max(0L, this.number(WaterMedia3.time));
      }

      long duration() {
         return Math.max(0L, this.number(WaterMedia3.duration));
      }

      boolean ready() {
         return this.raw() != null && this.flag(WaterMedia3.canPlay);
      }

      boolean playing() {
         return this.flag(WaterMedia3.playing);
      }

      boolean seekable() {
         return this.flag(WaterMedia3.canSeek);
      }

      boolean live() {
         return this.flag(WaterMedia3.live);
      }

      boolean ended() {
         return this.flag(WaterMedia3.ended);
      }

      boolean broken() {
         return this.failed || this.flag(WaterMedia3.error);
      }

      int texture() {
         return (int)this.number(WaterMedia3.texture);
      }

      int width() {
         return (int)this.number(WaterMedia3.width);
      }

      int height() {
         return (int)this.number(WaterMedia3.height);
      }

      void restart() {
         this.wantPlaying = true;
         this.started = true;
         this.call(WaterMedia3.start);
      }

      void release() {
         Object object = this.raw;
         this.raw = null;
         this.failed = true;
         if (object != null) {
            try {
               WaterMedia3.release.invoke(object);
            } catch (Throwable throwable) {
            }
         }

      }
   }
}
