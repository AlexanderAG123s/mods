package com.djnightclub.client;

import com.djnightclub.client.audio.AudioAnalysis;
import com.djnightclub.client.audio.AudioEngine;
import com.djnightclub.client.audio.TableChannel;
import com.djnightclub.compat.SubLevels;
import com.djnightclub.config.DJNightclubConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.AbstractVillager;

public final class VillagerDance {
   private static final double RANGE_SQ = 400.0D;
   private static final float MAX_SQUASH = 0.28F;
   private static final double RECOVER = 0.65D;
   private static final Map<BlockPos, VillagerDance.Beat> LAST_BEAT = new HashMap<>();
   public static float forceForTest = -1.0F;

   private VillagerDance() {
   }

   public static void beforeRender(LivingEntity entity, PoseStack pose) {
      if (entity instanceof AbstractVillager && DJNightclubConfig.DANCING_VILLAGERS.get()) {
         float f = forceForTest >= 0.0F ? forceForTest : squash(entity.blockPosition());
         if (!(f <= 0.002F)) {
            pose.scale(1.0F + f * 0.5F, 1.0F - f, 1.0F + f * 0.5F);
         }
      }
   }

   static float squash(BlockPos pos) {
      float f = 0.0F;
      long i = System.nanoTime();

      for(TableChannel tablechannel : AudioEngine.get().channels()) {
         double d0 = SubLevels.active() ? SubLevels.distSq(Minecraft.getInstance().level, tablechannel.pos(), pos) : tablechannel.pos().distSqr(pos);
         if (!(d0 > 400.0D)) {
            AudioAnalysis audioanalysis = tablechannel.analysis();
            if (!audioanalysis.isSilent()) {
               VillagerDance.Beat villagerdance$beat = LAST_BEAT.get(tablechannel.pos());
               if (villagerdance$beat == null || villagerdance$beat.count() != audioanalysis.beatCount()) {
                  villagerdance$beat = new VillagerDance.Beat(audioanalysis.beatCount(), i);
                  LAST_BEAT.put(tablechannel.pos(), villagerdance$beat);
               }

               double d1 = audioanalysis.bpm() > 40.0F ? 60.0D / (double)audioanalysis.bpm() : 0.5D;
               double d2 = (double)(i - villagerdance$beat.nanos()) / 1.0E9D / d1;
               if (!(d2 >= 0.65D)) {
                  double d3 = 1.0D - d2 / 0.65D;
                  f = Math.max(f, (float)((double)0.28F * d3 * d3));
               }
            }
         }
      }

      return f;
   }

   public static void clear() {
      LAST_BEAT.clear();
   }

   private static record Beat(int count, long nanos) {
   }
}
