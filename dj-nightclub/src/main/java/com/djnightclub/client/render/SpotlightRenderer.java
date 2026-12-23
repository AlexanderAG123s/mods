package com.djnightclub.client.render;

import com.djnightclub.DJNightclub;
import com.djnightclub.block.entity.DiscoSpotlightBlockEntity;
import com.djnightclub.client.lighting.SpotlightAnimator;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;

public class SpotlightRenderer implements BlockEntityRenderer<DiscoSpotlightBlockEntity> {
   private static final ResourceLocation HEAD = DJNightclub.id("textures/block/disco_spotlight_head.png");
   private static final ResourceLocation LENS = DJNightclub.id("textures/block/disco_spotlight_lens.png");

   public AABB getRenderBoundingBox(DiscoSpotlightBlockEntity be) {
      return be.getRenderBoundingBox();
   }

   public SpotlightRenderer(BlockEntityRendererProvider.Context ctx) {
   }

   public void render(DiscoSpotlightBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight, int overlay) {
      Direction direction = SpotlightAnimator.axis(be);
      pose.pushPose();
      pose.translate(0.5D + (double)direction.getStepX() * 0.125D, 0.5D + (double)direction.getStepY() * 0.125D, 0.5D + (double)direction.getStepZ() * 0.125D);
      pose.mulPose(SpotlightAnimator.headRotation(be));
      VertexConsumer vertexconsumer = buffers.getBuffer(RenderType.entityCutoutNoCull(HEAD));
      BoxDrawer.box(pose.last(), vertexconsumer, -3.0F, -3.5F, -3.0F, 3.0F, 4.5F, 3.0F, 1.0F, 1.0F, 1.0F, 1.0F, packedLight);
      float f = be.clientBrightness;
      boolean flag = f > 0.01F;
      float f1 = flag ? 0.5F + 0.5F * Math.min(1.0F, f) : 0.25F;
      VertexConsumer vertexconsumer1 = buffers.getBuffer(RenderType.entityCutoutNoCull(LENS));
      BoxDrawer.box(pose.last(), vertexconsumer1, -2.5F, 4.5F, -2.5F, 2.5F, 4.8F, 2.5F, be.clientR * f1, be.clientG * f1, be.clientB * f1, 1.0F, flag ? 15728880 : packedLight);
      pose.popPose();
   }

   public boolean shouldRenderOffScreen(DiscoSpotlightBlockEntity be) {
      return false;
   }
}
