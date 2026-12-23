package com.djnightclub.client.render;

import com.djnightclub.DJNightclub;
import com.djnightclub.block.SpeakerBlock;
import com.djnightclub.block.SubwooferBlock;
import com.djnightclub.block.entity.DiscoBallBlockEntity;
import com.djnightclub.block.entity.FloorPadBlockEntity;
import com.djnightclub.block.entity.LaserBlockEntity;
import com.djnightclub.block.entity.SpeakerBlockEntity;
import com.djnightclub.client.audio.AudioAnalysis;
import com.djnightclub.client.audio.AudioEngine;
import com.djnightclub.client.audio.TableChannel;
import com.djnightclub.client.lighting.ColoredLightManager;
import com.djnightclub.client.lighting.SpotlightAnimator;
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

public final class NewLightRenderers {
   private static final ResourceLocation GLOW = DJNightclub.id("textures/block/rgb_torch_head.png");
   private static final ResourceLocation PAD_FACE = DJNightclub.id("textures/block/floor_pad_face.png");
   private static final ResourceLocation BALL = DJNightclub.id("textures/block/disco_ball.png");
   private static final ResourceLocation CONE = DJNightclub.id("textures/block/speaker_cone.png");

   private NewLightRenderers() {
   }

   public static class DiscoBall implements BlockEntityRenderer<DiscoBallBlockEntity> {
      public AABB getRenderBoundingBox(DiscoBallBlockEntity be) {
         return be.getRenderBoundingBox();
      }

      public DiscoBall(BlockEntityRendererProvider.Context ctx) {
      }

      public void render(DiscoBallBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight, int overlay) {
         double d0 = be.getLevel() == null ? 0.0D : (double)((float)be.getLevel().getGameTime() + partialTick) / 20.0D;
         pose.pushPose();
         pose.translate(0.5D, 0.375D, 0.5D);
         pose.mulPose(Axis.YP.rotationDegrees(ColoredLightManager.discoBallAngle(be, d0)));
         pose.mulPose(Axis.XP.rotationDegrees(12.0F));
         pose.translate(-0.5D, -0.375D, -0.5D);
         boolean flag = be.clientBrightness > 0.01F;
         float f = flag ? 0.75F + 0.25F * (float)Math.sin(d0 * 9.0D) : 0.6F;
         VertexConsumer vertexconsumer = buffers.getBuffer(RenderType.entityCutoutNoCull(NewLightRenderers.BALL));
         BoxDrawer.box(pose.last(), vertexconsumer, 4.5F, 2.5F, 4.5F, 11.5F, 9.5F, 11.5F, f, f, f, 1.0F, flag ? 15728880 : packedLight);
         BoxDrawer.box(pose.last(), vertexconsumer, 5.5F, 1.5F, 5.5F, 10.5F, 10.5F, 10.5F, f, f, f, 1.0F, flag ? 15728880 : packedLight);
         pose.popPose();
      }
   }

   public static class FloorPad implements BlockEntityRenderer<FloorPadBlockEntity> {
      public FloorPad(BlockEntityRendererProvider.Context ctx) {
      }

      public void render(FloorPadBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight, int overlay) {
         float f = Math.max(0.06F, Math.min(1.0F, be.clientBrightness));
         VertexConsumer vertexconsumer = buffers.getBuffer(RenderType.entityCutoutNoCull(NewLightRenderers.PAD_FACE));
         BoxDrawer.topQuad(pose.last(), vertexconsumer, 0.0625F, 0.0625F, 0.9375F, 0.9375F, 1.002F, be.clientR * f, be.clientG * f, be.clientB * f, 1.0F, 15728880);
      }
   }

   public static class Laser implements BlockEntityRenderer<LaserBlockEntity> {
      public Laser(BlockEntityRendererProvider.Context ctx) {
      }

      public void render(LaserBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight, int overlay) {
         Direction direction = SpotlightAnimator.axis(be);
         pose.pushPose();
         pose.translate(0.5D, 0.5D, 0.5D);
         pose.mulPose(direction.getRotation());
         pose.translate(-0.5D, -0.5D, -0.5D);
         float f = be.clientBrightness > 0.01F ? 0.6F + 0.4F * Math.min(1.0F, be.clientBrightness) : 0.2F;
         VertexConsumer vertexconsumer = buffers.getBuffer(RenderType.entityCutoutNoCull(NewLightRenderers.GLOW));
         BoxDrawer.box(pose.last(), vertexconsumer, 6.0F, 6.0F, 6.0F, 10.0F, 6.4F, 10.0F, be.clientR * f, be.clientG * f, be.clientB * f, 1.0F, be.clientBrightness > 0.01F ? 15728880 : packedLight);
         pose.popPose();
      }
   }

   public static class Speaker implements BlockEntityRenderer<SpeakerBlockEntity> {
      public Speaker(BlockEntityRendererProvider.Context ctx) {
      }

      public void render(SpeakerBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight, int overlay) {
         TableChannel tablechannel = be.table() == null ? null : AudioEngine.get().getChannel(be.table());
         AudioAnalysis audioanalysis = tablechannel != null ? tablechannel.analysis() : null;
         float f = audioanalysis != null && !audioanalysis.isSilent() ? Mth.clamp(audioanalysis.bass() * 0.7F + audioanalysis.beatPulse() * 0.6F, 0.0F, 1.0F) : 0.0F;
         be.clientPump += (f - be.clientPump) * 0.35F;
         Direction direction = (Direction)be.getBlockState().getValue(SpeakerBlock.FACING);
         pose.pushPose();
         pose.translate(0.5D, 0.0D, 0.5D);
         pose.mulPose(Axis.YP.rotationDegrees(180.0F - direction.toYRot()));
         pose.translate(-0.5D, 0.0D, -0.5D);
         float f1 = be.clientPump * 1.2F;
         VertexConsumer vertexconsumer = buffers.getBuffer(RenderType.entityCutoutNoCull(NewLightRenderers.CONE));
         if (be.getBlockState().getBlock() instanceof SubwooferBlock) {
            float f4 = -0.05F - f1 * 1.6F;
            BoxDrawer.quad(pose.last(), vertexconsumer, 0.90625F, 0.90625F, f4 / 16.0F, 0.90625F, 0.09375F, f4 / 16.0F, 0.09375F, 0.09375F, f4 / 16.0F, 0.09375F, 0.90625F, f4 / 16.0F, 0.0F, 0.0F, -1.0F, 1.0F, 1.0F, 1.0F, 1.0F, packedLight);
            pose.popPose();
         } else {
            float f2 = -0.05F - f1;
            BoxDrawer.quad(pose.last(), vertexconsumer, 0.8125F, 0.65625F, f2 / 16.0F, 0.8125F, 0.09375F, f2 / 16.0F, 0.1875F, 0.09375F, f2 / 16.0F, 0.1875F, 0.65625F, f2 / 16.0F, 0.0F, 0.0F, -1.0F, 1.0F, 1.0F, 1.0F, 1.0F, packedLight);
            float f3 = -0.05F - f1 * 0.4F;
            BoxDrawer.quad(pose.last(), vertexconsumer, 0.65625F, 0.90625F, f3 / 16.0F, 0.65625F, 0.71875F, f3 / 16.0F, 0.34375F, 0.71875F, f3 / 16.0F, 0.34375F, 0.90625F, f3 / 16.0F, 0.0F, 0.0F, -1.0F, 1.0F, 1.0F, 1.0F, 1.0F, packedLight);
            pose.popPose();
         }
      }
   }
}
