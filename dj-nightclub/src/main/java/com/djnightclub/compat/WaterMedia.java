package com.djnightclub.compat;

import com.djnightclub.DJNightclub;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.net.URI;
import java.util.Optional;
import java.util.concurrent.Executor;

public final class WaterMedia {
   private static boolean checked;
   private static boolean present;
   private static boolean v3;
   private static volatile boolean capture;
   private static Method rawComponent;
   private static Method mediaPlayer;
   private static Method audio;
   private static Method callback;
   private static Method readShorts;
   private static Class<?> audioCallback;
   private static Constructor<?> ctor;
   private static Method ready;
   private static Method start;
   private static Method play;
   private static Method pause;
   private static Method seekTo;
   private static Method setVolume;
   private static Method getTime;
   private static Method isPlaying;
   private static Method isPlayerReady;
   private static Method isSeekAble;
   private static Method isLive;
   private static Method release;
   private static Method getDuration;
   private static Method isEnded;

   private WaterMedia() {
   }

   public static boolean available() {
      if (!checked) {
         checked = true;

         try {
            Class<?> oclass = Class.forName("org.watermedia.api.player.PlayerAPI");
            Class<?> oclass1 = Class.forName("org.watermedia.api.player.videolan.MusicPlayer");
            ready = oclass.getMethod("isReady");
            ctor = oclass1.getConstructor();
            start = oclass1.getMethod("start", URI.class);
            play = oclass1.getMethod("play");
            pause = oclass1.getMethod("pause");
            seekTo = oclass1.getMethod("seekTo", Long.TYPE);
            setVolume = oclass1.getMethod("setVolume", Integer.TYPE);
            getTime = oclass1.getMethod("getTime");
            isPlaying = oclass1.getMethod("isPlaying");
            isPlayerReady = oclass1.getMethod("isReady");
            isSeekAble = oclass1.getMethod("isSeekAble");
            isLive = oclass1.getMethod("isLive");
            release = oclass1.getMethod("release");

            try {
               getDuration = oclass1.getMethod("getDuration");
            } catch (NoSuchMethodException nosuchmethodexception1) {
               getDuration = null;
            }

            try {
               isEnded = oclass1.getMethod("isEnded");
            } catch (NoSuchMethodException nosuchmethodexception) {
               isEnded = null;
            }

            present = true;

            try {
               ClassLoader classloader = oclass1.getClassLoader();
               rawComponent = oclass1.getMethod("raw");
               audioCallback = Class.forName("org.watermedia.videolan4j.player.base.callback.AudioCallback", false, classloader);
               Class<?> oclass2 = Class.forName("org.watermedia.videolan4j.player.component.CallbackMediaPlayerComponent", false, classloader);
               mediaPlayer = oclass2.getMethod("mediaPlayer");
               audio = mediaPlayer.getReturnType().getMethod("audio");
               callback = audio.getReturnType().getMethod("callback", String.class, Integer.TYPE, Integer.TYPE, audioCallback);
               capture = true;
            } catch (Throwable throwable1) {
               capture = false;
            }

            DJNightclub.LOGGER.info("WaterMedia encontrado: los decks de YouTube suenan con su reproductor");
         } catch (Throwable throwable2) {
            present = false;
         }

         if (!present && WaterMedia3.available()) {
            v3 = true;
            present = true;
            capture = false;
         }
      }

      if (!present) {
         return false;
      } else if (v3) {
         return true;
      } else {
         try {
            return (boolean)ready.invoke((Object)null);
         } catch (Throwable throwable) {
            return false;
         }
      }
   }

   public static boolean canCapture() {
      return available() && capture;
   }

   public static void disableCapture(Throwable why) {
      if (capture) {
         DJNightclub.LOGGER.warn("WaterMedia: no se puede recibir el sonido ({}); se reproduce directamente", why.toString());
      }

      capture = false;
   }

   public static final class Player {
      private final Object raw;
      private WaterMedia3.Handle h3;

      private Player(Object raw) {
         this.raw = raw;
      }

      public static Optional<WaterMedia.Player> open(URI url) {
         if (!WaterMedia.available()) {
            return Optional.empty();
         } else if (WaterMedia.v3) {
            try {
               WaterMedia.Player watermedia$player = new WaterMedia.Player((Object)null);
               watermedia$player.h3 = new WaterMedia3.Handle(url, false, (Executor)null);
               return Optional.of(watermedia$player);
            } catch (Throwable throwable) {
               DJNightclub.LOGGER.warn("WATERMeDIA 3 no pudo abrir {}: {}", url, throwable.toString());
               return Optional.empty();
            }
         } else {
            try {
               Object object = WaterMedia.ctor.newInstance();
               WaterMedia.start.invoke(object, url);
               return Optional.of(new WaterMedia.Player(object));
            } catch (Throwable throwable1) {
               DJNightclub.LOGGER.warn("WaterMedia no pudo abrir {}: {}", url, throwable1.toString());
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

      public void play() {
         if (this.h3 != null) {
            this.h3.play();
         } else {
            this.call(WaterMedia.play);
         }

      }

      public void pause() {
         if (this.h3 != null) {
            this.h3.pause();
         } else {
            this.call(WaterMedia.pause);
         }

      }

      public void seekTo(long ms) {
         if (this.h3 != null) {
            this.h3.seekTo(ms);
         } else {
            this.call(WaterMedia.seekTo, ms);
         }

      }

      public void setVolume(int v) {
         if (this.h3 != null) {
            this.h3.setVolume(v);
         } else {
            this.call(WaterMedia.setVolume, v);
         }

      }

      public long time() {
         long i;
         if (this.h3 != null) {
            i = this.h3.time();
         } else {
            Object object = this.call(WaterMedia.getTime);
            if (object instanceof Long) {
               Long olong = (Long)object;
               i = olong;
            } else {
               i = 0L;
            }
         }

         return i;
      }

      public boolean playing() {
         return this.h3 != null ? this.h3.playing() : Boolean.TRUE.equals(this.call(WaterMedia.isPlaying));
      }

      public boolean ready() {
         return this.h3 != null ? this.h3.ready() : Boolean.TRUE.equals(this.call(WaterMedia.isPlayerReady));
      }

      public boolean seekable() {
         return this.h3 != null ? this.h3.seekable() : Boolean.TRUE.equals(this.call(WaterMedia.isSeekAble));
      }

      public boolean live() {
         return this.h3 != null ? this.h3.live() : Boolean.TRUE.equals(this.call(WaterMedia.isLive));
      }

      public void release() {
         if (this.h3 != null) {
            this.h3.release();
         } else {
            this.call(WaterMedia.release);
         }

      }

      public boolean ended() {
         return this.h3 != null ? this.h3.ended() : WaterMedia.isEnded != null && Boolean.TRUE.equals(this.call(WaterMedia.isEnded));
      }

      public long duration() {
         if (this.h3 != null) {
            return this.h3.duration();
         } else {
            if (WaterMedia.getDuration != null) {
               Object object = this.call(WaterMedia.getDuration);
               if (object instanceof Long) {
                  Long olong = (Long)object;
                  if (olong > 0L) {
                     return olong;
                  }
               }
            }

            return 0L;
         }
      }

      public void start(URI url) {
         if (this.h3 != null) {
            this.h3.restart();
         } else {
            this.call(WaterMedia.start, url);
         }

      }

      public static WaterMedia.Player openCapture(int rate, WaterMedia.Sink sink) throws Exception {
         if (!WaterMedia.canCapture()) {
            throw new IllegalStateException("captura no disponible");
         } else {
            Object object = WaterMedia.ctor.newInstance();
            Object object1 = WaterMedia.rawComponent.invoke(object);
            if (object1 == null) {
               throw new IllegalStateException("sin reproductor de VLC");
            } else {
               Object object2 = WaterMedia.audio.invoke(WaterMedia.mediaPlayer.invoke(object1));
               Object object3 = Proxy.newProxyInstance(WaterMedia.audioCallback.getClassLoader(), new Class[]{WaterMedia.audioCallback}, (proxy, m, args) -> {
                  switch (m.getName()) {
                     case "play":
                        int i = (Integer)args[2];
                        short[] ashort = new short[i * 2];
                        Object object4 = args[1];
                        Method method = WaterMedia.readShorts;
                        if (method == null) {
                           method = object4.getClass().getMethod("read", Long.TYPE, short[].class, Integer.TYPE, Integer.TYPE);
                           WaterMedia.readShorts = method;
                        }

                        method.invoke(object4, 0L, ashort, 0, ashort.length);
                        sink.samples(ashort, i);
                        break;
                     case "flush":
                        sink.flush();
                        break;
                     case "hashCode":
                        return System.identityHashCode(proxy);
                     case "equals":
                        return proxy == args[0];
                     case "toString":
                        return "DJNightclubAudioCallback";
                  }

                  return null;
               });
               WaterMedia.callback.invoke(object2, "S16N", rate, 2, object3);
               WaterMedia.Player watermedia$player = new WaterMedia.Player(object);
               watermedia$player.setVolume(100);
               return watermedia$player;
            }
         }
      }
   }

   public interface Sink {
      void samples(short[] var1, int var2);

      void flush();
   }
}
