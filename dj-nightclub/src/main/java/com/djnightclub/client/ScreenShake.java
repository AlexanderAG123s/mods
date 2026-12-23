package com.djnightclub.client;

import com.djnightclub.client.audio.AudioAnalysis;
import com.djnightclub.client.audio.AudioEngine;
import com.djnightclub.client.lighting.MusicContext;
import com.djnightclub.config.DJNightclubConfig;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;

public final class ScreenShake {
   private static final float PIXELS = 2.2F;
   private static final float ATTACK = 0.035F;
   private static final float DECAY = 0.11F;
   private static int lastBeat = Integer.MIN_VALUE;
   private static long kickNanos;
   private static float kickAmp;
   private static float kickSide;

   private ScreenShake() {
   }

   private static float pixelDegrees(Minecraft mc) {
      int i = Math.max(1, mc.getWindow().getHeight());
      return (float)((Integer)mc.options.fov().get()).intValue() / (float)i;
   }

   public static float[] offset() {
      Minecraft minecraft = Minecraft.getInstance();
      int i = DJNightclubConfig.SCREEN_SHAKE_STRENGTH.get();
      if (i > 0 && minecraft.level != null && minecraft.player != null && !minecraft.isPaused()) {
         long j = System.nanoTime();
         AudioAnalysis audioanalysis = MusicContext.near(minecraft.player.blockPosition());
         int k = audioanalysis.beatCount();
         if (k != lastBeat) {
            boolean flag = lastBeat == Integer.MIN_VALUE;
            lastBeat = k;
            float f = AudioEngine.get().outputDb() - (float)DJNightclubConfig.SCREEN_SHAKE_DB.get().intValue();
            if (!flag && !audioanalysis.isSilent() && f > 0.0F) {
               kickAmp = pixelDegrees(minecraft) * 2.2F * (float)i / 100.0F * (0.5F + 0.5F * Math.min(1.0F, f / 6.0F));
               kickNanos = j;
               kickSide = ThreadLocalRandom.current().nextFloat() * 2.0F - 1.0F;
            }
         }

         if (kickAmp <= 0.0F) {
            return new float[]{0.0F, 0.0F};
         } else {
            float f2 = (float)(j - kickNanos) / 1.0E9F;
            float f3 = f2 < 0.035F ? f2 / 0.035F : (float)Math.exp((double)(-(f2 - 0.035F) / 0.11F));
            if (f2 > 0.695F) {
               kickAmp = 0.0F;
               return new float[]{0.0F, 0.0F};
            } else {
               float f1 = kickAmp * f3;
               return new float[]{kickAmp * f3 * 0.25F * kickSide, f1};
            }
         }
      } else {
         kickAmp = 0.0F;
         return new float[]{0.0F, 0.0F};
      }
   }
}
