package com.djnightclub.client.render;

import com.djnightclub.DJNightclub;
import com.djnightclub.block.DJTableBlock;
import com.djnightclub.block.entity.DJTableBlockEntity;
import com.djnightclub.client.audio.AudioAnalysis;
import com.djnightclub.client.audio.AudioEngine;
import com.djnightclub.client.audio.TableChannel;
import com.djnightclub.dj.DeckState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

public class DJTableRenderer implements BlockEntityRenderer<DJTableBlockEntity> {
   private static final ResourceLocation VINYL = DJNightclub.id("textures/gui/vinyl.png");
   private static final ResourceLocation LED = DJNightclub.id("textures/block/rgb_torch_head.png");
   private static final float RPM = 33.333332F;
   private static final float[][] PLATTERS = new float[][]{{12.25F, 8.0F}, {3.75F, 8.0F}};

   public AABB getRenderBoundingBox(DJTableBlockEntity be) {
      return be.getRenderBoundingBox();
   }

   public DJTableRenderer(BlockEntityRendererProvider.Context ctx) {
   }

   public void render(DJTableBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight, int overlay) {
      if (be.getLevel() != null) {
         Direction direction = (Direction)be.getBlockState().getValue(DJTableBlock.FACING);
         long i = be.getLevel().getGameTime();
         pose.pushPose();
         pose.translate(0.5D, 0.0D, 0.5D);
         pose.mulPose(Axis.YP.rotationDegrees(180.0F - direction.toYRot()));
         pose.translate(-0.5D, 0.0D, -0.5D);
         VertexConsumer vertexconsumer = buffers.getBuffer(RenderType.entityCutoutNoCull(VINYL));

         for(int j = 0; j < 2; ++j) {
            DeckState deckstate = be.deck(j);
            if (deckstate.hasTrack()) {
               double d0 = (double)deckstate.positionMs(i) + (deckstate.isPlaying() ? (double)partialTick * 50.0D : 0.0D);
               float f = (float)(d0 / 60000.0D * (double)33.333332F * 360.0D % 360.0D);
               pose.pushPose();
               pose.translate(PLATTERS[j][0] / 16.0F, 0.0F, PLATTERS[j][1] / 16.0F);
               pose.mulPose(Axis.YP.rotationDegrees(-f));
               float f1 = 0.1625F;
               BoxDrawer.topQuad(pose.last(), vertexconsumer, -f1, -f1, f1, f1, 0.8F, 1.0F, 1.0F, 1.0F, 1.0F, packedLight);
               pose.popPose();
            }
         }

         TableChannel tablechannel = AudioEngine.get().getChannel(be.getBlockPos());
         AudioAnalysis audioanalysis = tablechannel != null ? tablechannel.analysis() : AudioAnalysis.SILENT;
         boolean flag = be.isAnyDeckPlaying();
         VertexConsumer vertexconsumer1 = buffers.getBuffer(RenderType.entityCutoutNoCull(LED));
         float f11 = 0.06125F;

         for(int i1 = 0; i1 < 8; ++i1) {
            float f2 = flag ? Math.max(0.08F, audioanalysis.bands()[i1]) : 0.05F;
            float f3 = (2.2F + (float)i1 * 1.5F) / 16.0F;
            float f4 = f3 + 0.06875F;
            int k = Math.max(1, Math.round(f2 * 7.0F));

            for(int l = 0; l < k; ++l) {
               float f5 = (2.5F + (float)l * 1.1F) / 16.0F;
               float f6 = f5 + 0.05F;
               float f7 = (float)l / 6.0F;
               float f8 = Mth.clamp(f7 * 2.0F, 0.0F, 1.0F);
               float f9 = Mth.clamp(2.0F - f7 * 2.0F, 0.0F, 1.0F);
               float f10 = 0.15F;
               BoxDrawer.quad(pose.last(), vertexconsumer1, f4, f6, f11, f4, f5, f11, f3, f5, f11, f3, f6, f11, 0.0F, 0.0F, -1.0F, f8, f9, f10, 1.0F, 15728880);
            }
         }

         pose.popPose();
      }
   }
}
