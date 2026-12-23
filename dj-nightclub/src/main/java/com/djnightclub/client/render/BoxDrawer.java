package com.djnightclub.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;

public final class BoxDrawer {
   private BoxDrawer() {
   }

   public static void box(PoseStack.Pose pose, VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1, float r, float g, float b, float a, int light) {
      x0 /= 16.0F;
      y0 /= 16.0F;
      z0 /= 16.0F;
      x1 /= 16.0F;
      y1 /= 16.0F;
      z1 /= 16.0F;
      quad(pose, vc, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, 0.0F, 1.0F, 0.0F, r, g, b, a, light);
      quad(pose, vc, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0.0F, -1.0F, 0.0F, r, g, b, a, light);
      quad(pose, vc, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, 0.0F, 0.0F, -1.0F, r, g, b, a, light);
      quad(pose, vc, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, 0.0F, 0.0F, 1.0F, r, g, b, a, light);
      quad(pose, vc, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, -1.0F, 0.0F, 0.0F, r, g, b, a, light);
      quad(pose, vc, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, 1.0F, 0.0F, 0.0F, r, g, b, a, light);
   }

   public static void topQuad(PoseStack.Pose pose, VertexConsumer vc, float x0, float z0, float x1, float z1, float y, float r, float g, float b, float a, int light) {
      quad(pose, vc, x0, y, z0, x0, y, z1, x1, y, z1, x1, y, z0, 0.0F, 1.0F, 0.0F, r, g, b, a, light);
   }

   public static void quad(PoseStack.Pose pose, VertexConsumer vc, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz, float nx, float ny, float nz, float r, float g, float b, float a, int light) {
      vertex(pose, vc, ax, ay, az, 0.0F, 0.0F, nx, ny, nz, r, g, b, a, light);
      vertex(pose, vc, bx, by, bz, 0.0F, 1.0F, nx, ny, nz, r, g, b, a, light);
      vertex(pose, vc, cx, cy, cz, 1.0F, 1.0F, nx, ny, nz, r, g, b, a, light);
      vertex(pose, vc, dx, dy, dz, 1.0F, 0.0F, nx, ny, nz, r, g, b, a, light);
   }

   private static void vertex(PoseStack.Pose pose, VertexConsumer vc, float x, float y, float z, float u, float v, float nx, float ny, float nz, float r, float g, float b, float a, int light) {
      vc.vertex(pose.pose(), x, y, z).color(r, g, b, a).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(pose.normal(), nx, ny, nz).endVertex();
   }
}
