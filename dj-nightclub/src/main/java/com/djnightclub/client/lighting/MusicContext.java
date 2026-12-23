package com.djnightclub.client.lighting;

import com.djnightclub.block.entity.ClientTrackedBlockEntities;
import com.djnightclub.block.entity.LightControllerBlockEntity;
import com.djnightclub.client.audio.AudioAnalysis;
import com.djnightclub.client.audio.AudioEngine;
import com.djnightclub.client.audio.TableChannel;
import com.djnightclub.compat.SubLevels;
import com.djnightclub.light.LightGroupService;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;

public final class MusicContext {
   private static final double RANGE_SQ = 1600.0D;
   private static final int RANGE = 40;
   private static final Map<BlockPos, Optional<BlockPos>> DESK = new HashMap<>();
   private static long deskCacheTick = Long.MIN_VALUE;

   private MusicContext() {
   }

   public static Optional<BlockPos> deskFor(BlockPos light) {
      ClientLevel clientlevel = Minecraft.getInstance().level;
      if (clientlevel == null) {
         return Optional.empty();
      } else {
         long i = clientlevel.getGameTime() / 20L;
         if (i != deskCacheTick) {
            DESK.clear();
            deskCacheTick = i;
         }

         return DESK.computeIfAbsent(light.immutable(), (p) -> {
            int j = LightGroupService.range();
            BlockPos blockpos = null;
            double d0 = Double.MAX_VALUE;

            for(LightControllerBlockEntity lightcontrollerblockentity : ClientTrackedBlockEntities.controllers()) {
               if (!lightcontrollerblockentity.isRemoved() && LightGroupService.inArea(clientlevel, lightcontrollerblockentity.getBlockPos(), p, j)) {
                  double d1 = lightcontrollerblockentity.getBlockPos().distSqr(p);
                  if (d1 < d0) {
                     d0 = d1;
                     blockpos = lightcontrollerblockentity.getBlockPos();
                  }
               }
            }

            return Optional.ofNullable(blockpos);
         });
      }
   }

   public static AudioAnalysis forLight(BlockPos light) {
      Optional<BlockPos> optional = deskFor(light);
      return optional.isPresent() ? forDesk((BlockPos)optional.get()) : near(light);
   }

   private static AudioAnalysis forDesk(BlockPos desk) {
      int i = LightGroupService.range();
      AudioAnalysis audioanalysis = AudioAnalysis.SILENT;
      double d0 = Double.MAX_VALUE;

      for(TableChannel tablechannel : AudioEngine.get().channels()) {
         BlockPos blockpos = tablechannel.pos();
         double d1 = (double)Math.max(0, Math.abs(blockpos.getX() - desk.getX()) - i);
         double d2 = (double)Math.max(0, Math.abs(blockpos.getY() - desk.getY()) - i);
         double d3 = (double)Math.max(0, Math.abs(blockpos.getZ() - desk.getZ()) - i);
         if (!(d1 * d1 + d2 * d2 + d3 * d3 > 1600.0D)) {
            double d4 = blockpos.distSqr(desk);
            if (!(d4 >= d0)) {
               AudioAnalysis audioanalysis1 = tablechannel.analysis();
               if (!audioanalysis1.isSilent() || audioanalysis1.beatCount() != 0) {
                  audioanalysis = audioanalysis1;
                  d0 = d4;
               }
            }
         }
      }

      return audioanalysis;
   }

   public static AudioAnalysis near(BlockPos pos) {
      AudioAnalysis audioanalysis = AudioAnalysis.SILENT;
      double d0 = Double.MAX_VALUE;
      ClientLevel clientlevel = Minecraft.getInstance().level;

      for(TableChannel tablechannel : AudioEngine.get().channels()) {
         double d1 = SubLevels.active() ? SubLevels.distSq(clientlevel, tablechannel.pos(), pos) : tablechannel.pos().distSqr(pos);
         if (!(d1 > 1600.0D) && !(d1 >= d0)) {
            AudioAnalysis audioanalysis1 = tablechannel.analysis();
            if (!audioanalysis1.isSilent() || audioanalysis1.beatCount() != 0) {
               audioanalysis = audioanalysis1;
               d0 = d1;
            }
         }
      }

      return audioanalysis;
   }
}
