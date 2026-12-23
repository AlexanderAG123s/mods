package com.djnightclub.client.render;

import com.djnightclub.DJNightclub;
import com.djnightclub.block.WallFanBlock;
import com.djnightclub.block.entity.WallFanBlockEntity;
import com.djnightclub.client.audio.AudioAnalysis;
import com.djnightclub.client.lighting.MusicContext;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

public class WallFanRenderer implements BlockEntityRenderer<WallFanBlockEntity> {
   private static final ResourceLocation BLADE = DJNightclub.id("block/wall_fan_blade");

   public WallFanRenderer(BlockEntityRendererProvider.Context ctx) {
   }

   public void render(WallFanBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
      if (be.getLevel() != null) {
         Direction direction = (Direction)be.getBlockState().getValue(WallFanBlock.FACING);
         AudioAnalysis audioanalysis = MusicContext.near(be.getBlockPos());
         float f = 120.0F + 900.0F * Math.min(1.0F, audioanalysis.bass() * 1.3F) + 300.0F * audioanalysis.beatPulse();
         long i = System.nanoTime();
         float f1 = be.clientLastNanos == 0L ? 0.0F : Math.min(0.1F, (float)(i - be.clientLastNanos) / 1.0E9F);
         be.clientLastNanos = i;
         be.clientSpeed += (f - be.clientSpeed) * Math.min(1.0F, f1 * 3.0F);
         be.clientAngle = (be.clientAngle + be.clientSpeed * f1) % 360.0F;
         TextureAtlasSprite textureatlassprite = (TextureAtlasSprite)Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(BLADE);
         VertexConsumer vertexconsumer = buffers.getBuffer(RenderType.entityCutout(TextureAtlas.LOCATION_BLOCKS));
         pose.pushPose();
         pose.translate(0.5D, 0.5D, 0.5D);
         switch (direction) {
            case SOUTH:
               pose.mulPose(Axis.YP.rotationDegrees(180.0F));
               break;
            case EAST:
               pose.mulPose(Axis.YP.rotationDegrees(-90.0F));
               break;
            case WEST:
               pose.mulPose(Axis.YP.rotationDegrees(90.0F));
               break;
            case UP:
               pose.mulPose(Axis.XP.rotationDegrees(90.0F));
               break;
            case DOWN:
               pose.mulPose(Axis.XP.rotationDegrees(-90.0F));
         }

         pose.translate(0.0D, 0.0D, 0.23D);
         pose.mulPose(Axis.ZP.rotationDegrees(be.clientAngle));
         Matrix4f matrix4f = pose.last().pose();

         for(int j = 0; j < 4; ++j) {
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees((float)j * 90.0F + 12.0F));
            Matrix4f matrix4f1 = pose.last().pose();
            blade(vertexconsumer, matrix4f1, textureatlassprite, light, pose);
            pose.popPose();
         }

         quad(vertexconsumer, matrix4f, textureatlassprite, -0.07F, -0.07F, 0.07F, 0.07F, -0.005F, light, pose, 0.55F);
         pose.popPose();
      }
   }

   private static void blade(VertexConsumer vc, Matrix4f m, TextureAtlasSprite s, int light, PoseStack pose) {
      float f = 0.04F;
      float f1 = 0.4F;
      float f2 = 0.05F;
      float f3 = 0.11F;
      float f4 = s.getU0();
      float f5 = s.getU1();
      float f6 = s.getV0();
      float f7 = s.getV1();
      PoseStack.Pose lastPose = pose.last();

      for(int i = 0; i < 2; ++i) {
         float f8 = i == 0 ? 0.0F : 0.001F;
         float f9 = i == 0 ? -1.0F : 1.0F;
         float[][] afloat = new float[][]{{f, -f2}, {f1, -f3}, {f1, f3}, {f, f2}};
         if (i == 1) {
            afloat = new float[][]{afloat[3], afloat[2], afloat[1], afloat[0]};
         }

         float[][] afloat1 = new float[][]{{f4, f6}, {f5, f6}, {f5, f7}, {f4, f7}};

         for(int j = 0; j < 4; ++j) {
            vc.vertex(m, afloat[j][0], afloat[j][1], f8).color(255, 255, 255, 255).uv(afloat1[j][0], afloat1[j][1]).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(lastPose.normal(), 0.0F, 0.0F, f9).endVertex();
         }
      }

   }

   private static void quad(VertexConsumer vc, Matrix4f m, TextureAtlasSprite s, float x0, float y0, float x1, float y1, float z, int light, PoseStack pose, float k) {
      int i = (int)(255.0F * k);
      PoseStack.Pose lastPose = pose.last();
      float f = s.getU0();
      float f1 = s.getU1();
      float f2 = s.getV0();
      float f3 = s.getV1();
      vc.vertex(m, x0, y0, z).color(i, i, i, 255).uv(f, f2).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(lastPose.normal(), 0.0F, 0.0F, -1.0F).endVertex();
      vc.vertex(m, x1, y0, z).color(i, i, i, 255).uv(f1, f2).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(lastPose.normal(), 0.0F, 0.0F, -1.0F).endVertex();
      vc.vertex(m, x1, y1, z).color(i, i, i, 255).uv(f1, f3).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(lastPose.normal(), 0.0F, 0.0F, -1.0F).endVertex();
      vc.vertex(m, x0, y1, z).color(i, i, i, 255).uv(f, f3).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(lastPose.normal(), 0.0F, 0.0F, -1.0F).endVertex();
   }
}
