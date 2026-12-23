package com.djnightclub.client;

import com.djnightclub.config.DJNightclubConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.LivingEntity;

public final class PartyDeform {
   private static final Map<Integer, PartyDeform.Dance> DANCES = new ConcurrentHashMap<>();
   private static final int FADE = 20;

   private PartyDeform() {
   }

   public static void start(int entityId, int kind, int ticks, int tipsy) {
      ClientLevel clientlevel = Minecraft.getInstance().level;
      if (clientlevel != null) {
         long i = clientlevel.getGameTime();
         DANCES.put(entityId, new PartyDeform.Dance(kind, i, i + (long)ticks, tipsy));
      }
   }

   public static void clear() {
      DANCES.clear();
   }

   public static void beforeRender(LivingEntity entity, PoseStack pose) {
      if (!DANCES.isEmpty() && DJNightclubConfig.COCKTAIL_VISUALS.get()) {
         PartyDeform.Dance partydeform$dance = DANCES.get(entity.getId());
         if (partydeform$dance != null) {
            ClientLevel clientlevel = Minecraft.getInstance().level;
            if (clientlevel != null) {
               long i = clientlevel.getGameTime();
               if (i >= partydeform$dance.end()) {
                  DANCES.remove(entity.getId());
               } else {
                  float f = (float)i + Minecraft.getInstance().getFrameTime();
                  float f1 = Math.min(1.0F, Math.min((f - (float)partydeform$dance.start()) / 20.0F, ((float)partydeform$dance.end() - f) / 20.0F));
                  if (!(f1 <= 0.0F)) {
                     apply(pose, partydeform$dance.kind(), partydeform$dance.tipsy(), f, f1);
                  }
               }
            }
         }
      }
   }

   static void apply(PoseStack pose, int kind, int tipsy, float t, float k) {
      switch (kind) {
         case 0:
            pose.mulPose(Axis.ZP.rotationDegrees((float)Math.sin((double)t * 0.22D) * 14.0F * k));
            break;
         case 1:
            float f = (float)Math.sin((double)t * 0.3D) * 0.28F * k;
            pose.scale(1.0F - f * 0.45F, 1.0F + f, 1.0F - f * 0.45F);
            break;
         default:
            float f2 = (float)Math.abs(Math.sin((double)t * 0.35D));
            float f1 = (1.0F - f2) * 0.3F * k;
            pose.translate(0.0F, f2 * 0.35F * k, 0.0F);
            pose.scale(1.0F + f1 * 0.6F, 1.0F - f1, 1.0F + f1 * 0.6F);
      }

      if (tipsy >= 2) {
         float f3 = Math.min(1.0F, (float)(tipsy - 1) / 3.0F) * k;
         pose.mulPose(Axis.XP.rotationDegrees((float)Math.sin((double)t * 0.09D) * 12.0F * f3));
         pose.mulPose(Axis.ZP.rotationDegrees((float)Math.sin((double)t * 0.13D + 1.3D) * 16.0F * f3));
      }

   }

   private static record Dance(int kind, long start, long end, int tipsy) {
   }
}
