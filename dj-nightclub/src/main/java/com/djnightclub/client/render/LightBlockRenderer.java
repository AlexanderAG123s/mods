package com.djnightclub.client.render;

import com.djnightclub.DJNightclub;
import com.djnightclub.block.LightPanelBlock;
import com.djnightclub.block.RgbLampBlock;
import com.djnightclub.block.RgbTorchBlock;
import com.djnightclub.block.RgbWallTorchBlock;
import com.djnightclub.block.entity.ColoredLightBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockState;

public class LightBlockRenderer implements BlockEntityRenderer<ColoredLightBlockEntity> {
   private static final ResourceLocation LAMP_ON = DJNightclub.id("textures/block/rgb_lamp_on.png");
   private static final ResourceLocation LAMP_OFF = DJNightclub.id("textures/block/rgb_lamp_off.png");
   private static final ResourceLocation HEAD = DJNightclub.id("textures/block/rgb_torch_head.png");
   private static final ResourceLocation PANEL = DJNightclub.id("textures/block/light_panel_face.png");

   public LightBlockRenderer(BlockEntityRendererProvider.Context ctx) {
   }

   public void render(ColoredLightBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight, int overlay) {
      BlockState blockstate = be.getBlockState();
      float f = be.clientBrightness;
      boolean flag = f > 0.01F;
      float f1 = flag ? 0.45F + 0.55F * Math.min(1.0F, f) : 0.35F;
      float f2 = be.clientR * f1;
      float f3 = be.clientG * f1;
      float f4 = be.clientB * f1;
      int i = flag ? 15728880 : packedLight;
      if (blockstate.getBlock() instanceof RgbLampBlock) {
         VertexConsumer vertexconsumer = buffers.getBuffer(RenderType.entityCutoutNoCull(flag ? LAMP_ON : LAMP_OFF));
         BoxDrawer.box(pose.last(), vertexconsumer, 1.2F, 1.2F, 1.2F, 14.8F, 14.8F, 14.8F, f2, f3, f4, 1.0F, i);
      } else if (blockstate.getBlock() instanceof RgbWallTorchBlock) {
         Direction direction = ((Direction)blockstate.getValue(WallTorchBlock.FACING)).getOpposite();
         float f5 = 8.0F + (float)direction.getStepX() * 4.3F;
         float f6 = 8.0F + (float)direction.getStepZ() * 4.3F;
         float f7 = 13.2F;
         torchHead(pose, buffers, f5, f7, f6, f2, f3, f4, flag, i);
      } else if (blockstate.getBlock() instanceof RgbTorchBlock) {
         torchHead(pose, buffers, 8.0F, 10.6F, 8.0F, f2, f3, f4, flag, i);
      } else if (blockstate.getBlock() instanceof LightPanelBlock) {
         Direction direction1 = (Direction)blockstate.getValue(LightPanelBlock.FACING);
         pose.pushPose();
         pose.translate(0.5D, 0.5D, 0.5D);
         pose.mulPose(direction1.getRotation());
         pose.translate(-0.5D, -0.5D, -0.5D);
         VertexConsumer vertexconsumer1 = buffers.getBuffer(RenderType.entityCutoutNoCull(PANEL));
         BoxDrawer.box(pose.last(), vertexconsumer1, 1.0F, 2.0F, 1.0F, 15.0F, 2.35F, 15.0F, f2, f3, f4, 1.0F, i);
         pose.popPose();
      }

   }

   private static void torchHead(PoseStack pose, MultiBufferSource buffers, float cx, float cy, float cz, float r, float g, float b, boolean lit, int light) {
      VertexConsumer vertexconsumer = buffers.getBuffer(RenderType.entityCutoutNoCull(HEAD));
      BoxDrawer.box(pose.last(), vertexconsumer, cx - 1.1F, cy - 1.4F, cz - 1.1F, cx + 1.1F, cy + 1.2F, cz + 1.1F, r, g, b, 1.0F, light);
      if (lit) {
         VertexConsumer vertexconsumer1 = buffers.getBuffer(RenderType.entityTranslucentEmissive(HEAD));
         BoxDrawer.box(pose.last(), vertexconsumer1, cx - 2.2F, cy - 2.4F, cz - 2.2F, cx + 2.2F, cy + 2.2F, cz + 2.2F, r, g, b, 0.28F, light);
      }

   }
}
