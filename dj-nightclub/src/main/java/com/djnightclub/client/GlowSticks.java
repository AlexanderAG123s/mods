package com.djnightclub.client;

import com.djnightclub.client.audio.AudioAnalysis;
import com.djnightclub.client.gui.GlowStickScreen;
import com.djnightclub.client.lighting.MusicContext;
import com.djnightclub.item.GlowStickItem;
import com.djnightclub.light.LightColors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class GlowSticks {
   public static final int SEGMENTS = 4;

   private GlowSticks() {
   }

   public static void onUse(InteractionHand hand) {
      if (Screen.hasControlDown()) {
         Minecraft minecraft = Minecraft.getInstance();
         minecraft.setScreen(new GlowStickScreen(hand));
      }
   }

   public static int color(ItemStack stack, int segment) {
      GlowStickItem.Settings glowstickitem$settings = GlowStickItem.settings(stack);
      int[] aint = glowstickitem$settings.colors();
      int i = aint.length;
      Minecraft minecraft = Minecraft.getInstance();
      double d0 = minecraft.level == null ? 0.0D : (double)((float)minecraft.level.getGameTime() + minecraft.getFrameTime()) / 20.0D;
      int l1;
      switch (glowstickitem$settings.mode()) {
         case 1:
            if (i == 1) {
               float[] afloat1 = LightColors.rgbToHsv(aint[0]);
               l1 = LightColors.hsvToRgb((float)(((double)afloat1[0] + d0 * 0.12D) % 1.0D), Math.max(0.7F, afloat1[1]), 1.0F);
            } else {
               int i1 = (int)Math.floor(d0 * 2.0D);
               l1 = aint[Math.floorMod(segment + i1, i)];
            }
            break;
         case 2:
            Player player1 = minecraft.player;
            AudioAnalysis audioanalysis1 = player1 == null ? AudioAnalysis.SILENT : MusicContext.near(player1.blockPosition());
            if (audioanalysis1.isSilent() && audioanalysis1.beatCount() == 0) {
               l1 = aint[Math.floorMod(segment, i)];
            } else {
               float f1 = Math.min(1.0F, 0.45F + 0.55F * Math.max(audioanalysis1.beatPulse(), Math.min(1.0F, audioanalysis1.level() * 1.5F)));
               if (i == 1) {
                  float[] afloat2 = LightColors.rgbToHsv(aint[0]);
                  l1 = LightColors.hsvToRgb((afloat2[0] + (float)audioanalysis1.beatCount() * 0.618034F) % 1.0F, Math.max(0.6F, afloat2[1]), f1);
               } else {
                  int k1 = aint[Math.floorMod(segment + audioanalysis1.beatCount(), i)];
                  float[] afloat = LightColors.rgbToHsv(k1);
                  l1 = LightColors.hsvToRgb(afloat[0], afloat[1], afloat[2] * f1);
               }
            }
            break;
         case 3:
            long l = (long)Math.floor(d0 * 2.0D);
            long j1 = l * -7046029254386353131L + (long)segment * -4417276706812531889L;
            j1 ^= j1 >>> 29;
            j1 *= -4658895280553007687L;
            j1 ^= j1 >>> 32;
            l1 = LightColors.hsvToRgb((float)(j1 & 65535L) / 65536.0F, 1.0F, 1.0F);
            break;
         case 4:
            l1 = LightColors.hsvToRgb((float)((d0 * 0.35D - (double)segment * 0.22D) % 1.0D + 1.0D) % 1.0F, 1.0F, 1.0F);
            break;
         case 5:
            Player player = minecraft.player;
            AudioAnalysis audioanalysis = player == null ? AudioAnalysis.SILENT : MusicContext.near(player.blockPosition());
            boolean flag = !audioanalysis.isSilent() || audioanalysis.beatCount() != 0;
            long j = flag ? (long)audioanalysis.beatCount() : (long)Math.floor(d0);
            long k = j * -7046029254386353131L + (long)segment * -4417276706812531889L + 25214903917L;
            k ^= k >>> 29;
            k *= -4658895280553007687L;
            k ^= k >>> 32;
            float f = flag ? Math.min(1.0F, 0.45F + 0.55F * Math.max(audioanalysis.beatPulse(), Math.min(1.0F, audioanalysis.level() * 1.5F))) : 1.0F;
            l1 = LightColors.hsvToRgb((float)(k & 65535L) / 65536.0F, 1.0F, f);
            break;
         default:
            l1 = aint[Math.floorMod(segment, i)];
      }

      return l1;
   }

   public static int lightColor(ItemStack stack) {
      int i = 0;
      int j = 0;
      int k = 0;

      for(int l = 0; l < 4; ++l) {
         int i1 = color(stack, l);
         i += i1 >> 16 & 255;
         j += i1 >> 8 & 255;
         k += i1 & 255;
      }

      return i / 4 << 16 | j / 4 << 8 | k / 4;
   }
}
