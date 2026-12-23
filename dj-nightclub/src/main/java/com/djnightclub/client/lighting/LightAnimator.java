package com.djnightclub.client.lighting;

import com.djnightclub.block.entity.ColoredLightBlockEntity;
import com.djnightclub.block.entity.FloorPadBlockEntity;
import com.djnightclub.client.audio.AudioAnalysis;
import com.djnightclub.config.DJNightclubConfig;
import com.djnightclub.light.ColorMode;
import com.djnightclub.light.LightColors;
import com.djnightclub.light.LightType;

public final class LightAnimator {
   public static final double CALM_HZ = 1.5D;
   private static final float[] PAD_TMP = new float[2];

   private LightAnimator() {
   }

   public static boolean calm() {
      return DJNightclubConfig.REDUCE_FLASHING.get();
   }

   private static float softPulse(double seconds, double hz, float low) {
      double d0 = 0.5D + 0.5D * Math.sin(seconds * hz * Math.PI * 2.0D);
      return (float)((double)low + (double)(1.0F - low) * d0);
   }

   public static void evaluate(ColoredLightBlockEntity light, double seconds, LightAnimator.State out) {
      if (light.isOn() && light.getIntensity() > 0) {
         float f = (float)light.getIntensity() / 100.0F;
         float f1 = light.getSpeed();
         long i = light.getBlockPos().asLong();
         boolean flag = light.lightType() == LightType.LED_SCREEN || light.lightType() == LightType.LED_BAR;
         float f2 = !flag && !MusicContext.deskFor(light.getBlockPos()).isPresent() ? (float)(i & 1023L) / 1024.0F * 0.15F : 0.0F;
         switch (light.getColorMode()) {
            case FIXED:
               setRgb(out, light.getColor());
               out.brightness = f;
               break;
            case CYCLE:
               float f7 = LightColors.rgbToHsv(light.getColor())[0] + (float)(seconds * (double)f1 * 0.08D) + f2;
               setRgb(out, LightColors.hsvToRgb(f7, 1.0F, 1.0F));
               out.brightness = f;
               break;
            case STROBE:
               setRgb(out, light.getColor());
               if (calm()) {
                  out.brightness = f * softPulse(seconds, Math.min(1.5D, (double)f1 * 6.0D), 0.35F);
               } else {
                  double d1 = seconds * (double)f1 * 6.0D;
                  boolean flag3 = d1 - Math.floor(d1) < 0.3D;
                  out.brightness = flag3 ? f : 0.04F * f;
               }
               break;
            case MUSIC_STROBE:
               AudioAnalysis audioanalysis1 = MusicContext.forLight(light.getBlockPos());
               float f8 = LightColors.rgbToHsv(light.getColor())[0];
               double d2 = seconds * (double)f1 * 6.0D;
               boolean flag1 = d2 - Math.floor(d2) < 0.35D;
               if (calm()) {
                  float f6 = f8 + (audioanalysis1.isSilent() ? 0.0F : (float)audioanalysis1.beatCount() * 0.37F) + f2;
                  setRgb(out, audioanalysis1.isSilent() ? LightColors.hsvToRgb(f8, 1.0F, 1.0F) : LightColors.hsvToRgb(f6, 1.0F, 1.0F));
                  out.brightness = audioanalysis1.isSilent() ? f * softPulse(seconds, 1.5D, 0.35F) : f * Math.min(1.0F, 0.45F + audioanalysis1.level() * 0.5F);
               } else if (audioanalysis1.isSilent()) {
                  setRgb(out, light.getColor());
                  out.brightness = flag1 ? f : 0.04F * f;
               } else {
                  float f10 = f8 + (float)audioanalysis1.beatCount() * 0.37F + f2;
                  setRgb(out, LightColors.hsvToRgb(f10, 1.0F, 1.0F));
                  boolean flag2 = audioanalysis1.beatPulse() > 0.25F;
                  out.brightness = flag2 ? (flag1 ? f : 0.15F * f) : f * Math.min(0.12F, audioanalysis1.level() * 0.2F);
               }
               break;
            case BLINK:
               double d0 = seconds * (double)f1;
               setRgb(out, light.getColor());
               if (calm()) {
                  out.brightness = f * softPulse(seconds, Math.min(1.5D, (double)f1), 0.1F);
               } else {
                  out.brightness = d0 - Math.floor(d0) < 0.5D ? f : 0.0F;
               }
               break;
            case MUSIC:
               AudioAnalysis audioanalysis = MusicContext.forLight(light.getBlockPos());
               float f3 = LightColors.rgbToHsv(light.getColor())[0];
               if (audioanalysis.isSilent()) {
                  float f4 = f3 + (float)(seconds * 0.03D) + f2;
                  setRgb(out, LightColors.hsvToRgb(f4, 1.0F, 1.0F));
                  out.brightness = f * 0.6F;
               } else {
                  float f9 = f3 + (float)audioanalysis.beatCount() * 0.137F * Math.max(0.3F, f1) + f2;
                  setRgb(out, LightColors.hsvToRgb(f9, 1.0F, 1.0F));
                  float f5 = calm() ? audioanalysis.beatPulse() * 0.12F : audioanalysis.beatPulse() * 0.5F;
                  out.brightness = f * Math.min(1.0F, 0.35F + audioanalysis.level() * 0.6F + f5);
               }
         }

      } else {
         setRgb(out, light.getColor());
         out.brightness = 0.0F;
      }
   }

   public static void evaluatePad(FloorPadBlockEntity pad, double seconds, LightAnimator.State out) {
      if (pad.isOn() && pad.getIntensity() > 0) {
         float f = (float)pad.getIntensity() / 100.0F;
         float[] afloat = LightColors.rgbToHsv(pad.getColor());
         float f1 = 0.0F;
         double d0;
         switch (pad.getColorMode()) {
            case CYCLE:
               d0 = seconds * (double)pad.getSpeed();
               f1 = (float)(seconds * (double)pad.getSpeed() * 0.05D);
               break;
            case STROBE:
               d0 = calm() ? seconds * Math.min(1.5D, (double)pad.getSpeed() * 6.0D) : Math.floor(seconds * (double)pad.getSpeed() * 6.0D);
               break;
            case MUSIC_STROBE:
               AudioAnalysis audioanalysis1 = MusicContext.forLight(pad.getBlockPos());
               d0 = audioanalysis1.isSilent() ? Math.floor(seconds * (double)pad.getSpeed() * 6.0D) : (double)audioanalysis1.beatCount();
               f1 = (float)audioanalysis1.beatCount() * 0.37F;
               double d1 = seconds * (double)pad.getSpeed() * 6.0D;
               if (!calm() && !audioanalysis1.isSilent() && (audioanalysis1.beatPulse() <= 0.25F || d1 - Math.floor(d1) >= 0.35D)) {
                  out.brightness = 0.05F * f;
                  setRgb(out, LightColors.hsvToRgb(afloat[0] + f1, 1.0F, 1.0F));
                  return;
               }
               break;
            case BLINK:
            default:
               d0 = seconds * (double)pad.getSpeed();
               break;
            case MUSIC:
               AudioAnalysis audioanalysis = MusicContext.forLight(pad.getBlockPos());
               d0 = audioanalysis.isSilent() ? seconds * 0.5D : (double)audioanalysis.beatCount() + (double)audioanalysis.beatPulse() * 0.3D;
               f1 = (float)audioanalysis.beatCount() * 0.11F;
         }

         if (pad.getColorMode() == ColorMode.BLINK) {
            double d2 = seconds * (double)pad.getSpeed();
            if (calm()) {
               f *= softPulse(seconds, Math.min(1.5D, (double)pad.getSpeed()), 0.1F);
            } else if (d2 - Math.floor(d2) >= 0.5D) {
               out.brightness = 0.0F;
               return;
            }

            d0 = 0.0D;
         }

         pad.pattern().evaluate(pad.getBlockPos().getX(), pad.getBlockPos().getZ(), d0, PAD_TMP);
         float f2 = afloat[0] + f1 + PAD_TMP[0];
         setRgb(out, LightColors.hsvToRgb(f2, Math.max(0.6F, afloat[1]), 1.0F));
         out.brightness = f * PAD_TMP[1];
      } else {
         out.brightness = 0.0F;
      }
   }

   private static void setRgb(LightAnimator.State s, int rgb) {
      s.r = (float)(rgb >> 16 & 255) / 255.0F;
      s.g = (float)(rgb >> 8 & 255) / 255.0F;
      s.b = (float)(rgb & 255) / 255.0F;
   }

   public static final class State {
      public float r;
      public float g;
      public float b;
      public float brightness;

      public int rgb() {
         return (int)(this.r * 255.0F) << 16 | (int)(this.g * 255.0F) << 8 | (int)(this.b * 255.0F);
      }
   }
}
