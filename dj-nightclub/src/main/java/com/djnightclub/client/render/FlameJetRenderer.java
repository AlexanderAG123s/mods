package com.djnightclub.client.render;

import com.djnightclub.DJNightclub;
import com.djnightclub.block.entity.PyroMachineBlockEntity;
import com.djnightclub.pyro.PyroType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class FlameJetRenderer implements BlockEntityRenderer<PyroMachineBlockEntity> {
   private static final ResourceLocation TEXTURE = DJNightclub.id("textures/entity/flame_jet.png");
   private static final int FRAMES = 8;
   private static final float HALF_WIDTH = 0.5F;
   private static final float GROW_TICKS = 4.0F;

   public AABB getRenderBoundingBox(PyroMachineBlockEntity be) {
      return be.getRenderBoundingBox();
   }

   public FlameJetRenderer(BlockEntityRendererProvider.Context ctx) {
   }

   public void render(PyroMachineBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight, int overlay) {
      if (be.getLevel() != null && be.pyroType() == PyroType.FLAME) {
         long i = be.getLevel().getGameTime();
         if (!be.isActive(i)) {
            be.clientFlameStart = -1L;
         } else {
            if (be.clientFlameStart < 0L) {
               be.clientFlameStart = i;
            }

            float f = (float)i + partialTick;
            float f1 = Mth.clamp((f - (float)be.clientFlameStart) / 4.0F, 0.15F, 1.0F);
            float f2 = 0.93F + 0.07F * Mth.sin(f * 1.7F + (float)be.getBlockPos().hashCode()) + 0.04F * Mth.sin(f * 4.3F);
            float f3 = 6.2F * f1 * f2;
            Direction direction = be.facing();
            Vec3 vec3 = new Vec3((double)direction.getStepX(), (double)direction.getStepY(), (double)direction.getStepZ());
            Vec3 vec31 = (new Vec3(0.5D, 0.5D, 0.5D)).add(vec3.scale(0.45D));
            Vec3 vec32 = vec31.add(vec3.scale((double)f3));
            Vec3 vec33 = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract((double)be.getBlockPos().getX(), (double)be.getBlockPos().getY(), (double)be.getBlockPos().getZ());
            Vec3 vec34 = vec33.subtract(vec31.add(vec32).scale(0.5D));
            Vec3 vec35 = vec3.cross(vec34);
            if (vec35.lengthSqr() < 1.0E-4D) {
               vec35 = vec3.cross(direction.getAxis() == Axis.Y ? new Vec3(1.0D, 0.0D, 0.0D) : new Vec3(0.0D, 1.0D, 0.0D));
            }

            vec35 = vec35.normalize();
            Vec3 vec36 = vec3.cross(vec35).normalize();
            int j = (int)(f * 0.75F) % 8;
            float f4 = (float)j / 8.0F;
            float f5 = (float)(j + 1) / 8.0F;
            VertexConsumer vertexconsumer = buffers.getBuffer(RenderType.eyes(TEXTURE));
            PoseStack.Pose lastPose = pose.last();
            float f6 = 0.5F * (0.7F + 0.3F * f1);
            quad(vertexconsumer, lastPose, vec31, vec32, vec35.scale((double)f6), f4, f5, 1.0F);
            quad(vertexconsumer, lastPose, vec31, vec32, vec36.scale((double)(f6 * 0.85F)), f5, f4, 0.75F);
         }
      }
   }

   private static void quad(VertexConsumer vc, PoseStack.Pose pose, Vec3 base, Vec3 tip, Vec3 half, float u0, float u1, float alpha) {
      vertex(vc, pose, base.subtract(half), u0, 1.0F, alpha);
      vertex(vc, pose, base.add(half), u1, 1.0F, alpha);
      vertex(vc, pose, tip.add(half), u1, 0.0F, alpha);
      vertex(vc, pose, tip.subtract(half), u0, 0.0F, alpha);
   }

   private static void vertex(VertexConsumer vc, PoseStack.Pose pose, Vec3 p, float u, float v, float alpha) {
      vc.vertex(pose.pose(), (float)p.x, (float)p.y, (float)p.z).color(1.0F, 1.0F, 1.0F, alpha).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(15728880).normal(pose.normal(), 0.0F, 1.0F, 0.0F).endVertex();
   }

   public boolean shouldRenderOffScreen(PyroMachineBlockEntity be) {
      return true;
   }
}
