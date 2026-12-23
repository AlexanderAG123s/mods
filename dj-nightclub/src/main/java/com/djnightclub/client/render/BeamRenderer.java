package com.djnightclub.client.render;

import com.djnightclub.block.entity.ClientTrackedBlockEntities;
import com.djnightclub.block.entity.ColoredLightBlockEntity;
import com.djnightclub.block.entity.DiscoBallBlockEntity;
import com.djnightclub.block.entity.DiscoSpotlightBlockEntity;
import com.djnightclub.block.entity.LaserBlockEntity;
import com.djnightclub.block.entity.WashLightBlockEntity;
import com.djnightclub.client.audio.AudioAnalysis;
import com.djnightclub.client.lighting.MusicContext;
import com.djnightclub.client.lighting.SpotlightAnimator;
import com.djnightclub.compat.SubLevels;
import com.djnightclub.config.DJNightclubConfig;
import com.djnightclub.light.WashPattern;
import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class BeamRenderer {
   private static final double[][] RING = new double[33][];
   private static final int DENSITY_FREE = 60;
   private static float density = 1.0F;
   public static boolean optimize = true;
   private static final double LASER_GLOW_DISTANCE = 40.0D;

   private BeamRenderer() {
   }

   private static double maxViewDistance() {
      return (double)DJNightclubConfig.BEAM_DISTANCE.get().intValue();
   }

   public static void render(Camera camera, Frustum frustum) {
      if (DJNightclubConfig.BEAMS.get()) {
         Minecraft minecraft = Minecraft.getInstance();
         if (minecraft.level != null) {
            Vec3 vec3 = camera.getPosition();
            int i = quality();
            int j = i == 1 ? Math.min(8, DJNightclubConfig.BEAM_SEGMENTS.get()) : DJNightclubConfig.BEAM_SEGMENTS.get();
            double d0 = i == 1 ? Math.min(48.0D, maxViewDistance()) : maxViewDistance();
            double d1 = d0 * d0;
            double d2 = i == 3 ? Double.MAX_VALUE : (i == 1 ? 256.0D : 1600.0D);
            int k = countVisible(minecraft, vec3);
            density = k > 60 ? (float)Math.sqrt(60.0D / (double)k) : 1.0F;
            BufferBuilder bufferbuilder = null;

            for(ColoredLightBlockEntity coloredlightblockentity : ClientTrackedBlockEntities.lights()) {
               if (!coloredlightblockentity.isRemoved() && coloredlightblockentity.getLevel() == minecraft.level && !(coloredlightblockentity.clientBrightness <= 0.01F)) {
                  SubLevels.Pose sublevels$pose = coloredlightblockentity.clientShip;
                  if (coloredlightblockentity instanceof LaserBlockEntity) {
                     LaserBlockEntity laserblockentity = (LaserBlockEntity)coloredlightblockentity;
                     Vec3 vec37 = SubLevels.Pose.point(sublevels$pose, SpotlightAnimator.pivot(laserblockentity));
                     if (!(vec37.distanceToSqr(vec3) > d1)) {
                        if (bufferbuilder == null) {
                           bufferbuilder = Tesselator.getInstance().getBuilder();
                           bufferbuilder.begin(Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
                        }

                        Vec3[] avec3 = SpotlightAnimator.laserRays(laserblockentity);
                        float[] afloat = laserblockentity.clientRayLengths;
                        float f = Math.min(1.0F, laserblockentity.clientBrightness);
                        boolean flag = vec37.distanceToSqr(vec3) < d2;

                        for(int l = 0; l < avec3.length && l < afloat.length; ++l) {
                           Vec3 vec35 = vec37.add(SubLevels.Pose.direction(sublevels$pose, avec3[l]).scale((double)afloat[l]));
                           line(bufferbuilder, vec3, vec37, vec35, 0.018F, laserblockentity.clientR, laserblockentity.clientG, laserblockentity.clientB, 0.95F * f, 0.8F * f);
                           if (flag) {
                              line(bufferbuilder, vec3, vec37, vec35, 0.07F, laserblockentity.clientR, laserblockentity.clientG, laserblockentity.clientB, 0.22F * f, 0.12F * f);
                           }
                        }
                     }
                  } else if (coloredlightblockentity instanceof DiscoBallBlockEntity) {
                     DiscoBallBlockEntity discoballblockentity = (DiscoBallBlockEntity)coloredlightblockentity;
                     Vec3 vec36 = SubLevels.Pose.point(sublevels$pose, Vec3.atCenterOf(discoballblockentity.getBlockPos()).add(0.0D, -0.25D, 0.0D));
                     if (!(vec36.distanceToSqr(vec3) > (i == 1 ? 1024.0D : d1))) {
                        double[] adouble = discoballblockentity.clientSpots;

                        for(int i1 = 0; i1 + 2 < adouble.length; i1 += 3) {
                           if (!Double.isNaN(adouble[i1])) {
                              if (bufferbuilder == null) {
                                 bufferbuilder = Tesselator.getInstance().getBuilder();
                                 bufferbuilder.begin(Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
                              }

                              line(bufferbuilder, vec3, vec36, SubLevels.Pose.point(sublevels$pose, new Vec3(adouble[i1], adouble[i1 + 1], adouble[i1 + 2])), 0.03F, discoballblockentity.clientR, discoballblockentity.clientG, discoballblockentity.clientB, 0.18F * discoballblockentity.clientBrightness, 0.05F * discoballblockentity.clientBrightness);
                           }
                        }
                     }
                  } else if (coloredlightblockentity instanceof DiscoSpotlightBlockEntity) {
                     DiscoSpotlightBlockEntity discospotlightblockentity = (DiscoSpotlightBlockEntity)coloredlightblockentity;
                     if (!(discospotlightblockentity.clientBrightness <= 0.01F) && !(discospotlightblockentity.clientBeamLength <= 0.0F)) {
                        Vec3 vec31 = SubLevels.Pose.point(sublevels$pose, SpotlightAnimator.pivot(discospotlightblockentity));
                        if (!(vec31.distanceToSqr(vec3) > d1)) {
                           Vec3 vec32 = SubLevels.Pose.direction(sublevels$pose, SpotlightAnimator.direction(discospotlightblockentity));
                           Vec3 vec33 = vec31.add(vec32.scale(0.32D));
                           Vec3 vec34 = vec33.add(vec32.scale((double)discospotlightblockentity.clientBeamLength));
                           if (frustum == null || frustum.isVisible((new AABB(vec33, vec34)).inflate(1.0D + (double)discospotlightblockentity.clientBeamLength * 0.3D))) {
                              if (bufferbuilder == null) {
                                 bufferbuilder = Tesselator.getInstance().getBuilder();
                                 bufferbuilder.begin(Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
                              }

                              if (discospotlightblockentity instanceof WashLightBlockEntity) {
                                 WashLightBlockEntity washlightblockentity = (WashLightBlockEntity)discospotlightblockentity;
                                 if (washlightblockentity.pattern() != WashPattern.WASH) {
                                    emitDots(bufferbuilder, vec3, vec33, vec32, washlightblockentity, minecraft);
                                    continue;
                                 }
                              }

                              emitCone(bufferbuilder, vec3, vec33, vec32, discospotlightblockentity.clientBeamLength, discospotlightblockentity.getBeamWidth(), j, discospotlightblockentity.clientR, discospotlightblockentity.clientG, discospotlightblockentity.clientB, Math.min(1.0F, discospotlightblockentity.clientBrightness));
                           }
                        }
                     }
                  }
               }
            }

            if (bufferbuilder != null) {
               BufferBuilder.RenderedBuffer meshdata = bufferbuilder.endOrDiscardIfEmpty();
               if (meshdata != null) {
                  RenderSystem.setShader(GameRenderer::getPositionColorShader);
                  RenderSystem.enableBlend();
                  RenderSystem.blendFunc(SourceFactor.SRC_ALPHA, DestFactor.ONE);
                  RenderSystem.enableDepthTest();
                  RenderSystem.depthMask(false);
                  RenderSystem.disableCull();
                  BufferUploader.drawWithShader(meshdata);
                  RenderSystem.enableCull();
                  RenderSystem.depthMask(true);
                  RenderSystem.defaultBlendFunc();
                  RenderSystem.disableBlend();
               }
            }
         }
      }
   }

   private static void emitDots(BufferBuilder bb, Vec3 cam, Vec3 start, Vec3 dir, WashLightBlockEntity wash, Minecraft mc) {
      double d0 = (double)((float)mc.level.getGameTime() + mc.getFrameTime()) / 20.0D * (double)Math.max(0.05F, wash.getSpeed());
      AudioAnalysis audioanalysis = MusicContext.forLight(wash.getBlockPos());
      float[] afloat = wash.pattern().dots(d0, wash.getBeamWidth(), audioanalysis.isSilent() ? 0.0F : audioanalysis.beatPulse());
      Vec3 vec3 = Math.abs(dir.y) < 0.95D ? new Vec3(0.0D, 1.0D, 0.0D) : new Vec3(1.0D, 0.0D, 0.0D);
      Vec3 vec31 = dir.cross(vec3).normalize();
      Vec3 vec32 = dir.cross(vec31).normalize();
      float f = Math.min(1.0F, wash.clientBrightness);

      for(int i = 0; i + 1 < afloat.length; i += 2) {
         double d1 = Math.toRadians((double)afloat[i]);
         double d2 = (double)afloat[i + 1];
         Vec3 vec33 = vec31.scale(Math.cos(d2)).add(vec32.scale(Math.sin(d2)));
         Vec3 vec34 = dir.scale(Math.cos(d1)).add(vec33.scale(Math.sin(d1))).normalize();
         dotCone(bb, cam, start, vec34, wash.clientBeamLength, wash.clientR, wash.clientG, wash.clientB, f);
      }

   }

   private static void dotCone(BufferBuilder bb, Vec3 cam, Vec3 start, Vec3 dir, float length, float r, float g, float b, float brightness) {
      Vec3 vec3 = Math.abs(dir.y) < 0.95D ? new Vec3(0.0D, 1.0D, 0.0D) : new Vec3(1.0D, 0.0D, 0.0D);
      Vec3 vec31 = dir.cross(vec3).normalize();
      Vec3 vec32 = dir.cross(vec31).normalize();
      double d0 = 0.05D + Math.tan(Math.toRadians(1.6D)) * (double)length;
      layer(bb, cam, start, dir, vec31, vec32, length, 0.05D, d0, 5, r, g, b, 0.75F * brightness);
   }

   private static void line(BufferBuilder bb, Vec3 cam, Vec3 a, Vec3 b, float width, float r, float g, float bl, float alphaStart, float alphaEnd) {
      double d0 = a.x - cam.x;
      double d1 = a.y - cam.y;
      double d2 = a.z - cam.z;
      double d3 = b.x - cam.x;
      double d4 = b.y - cam.y;
      double d5 = b.z - cam.z;
      double d6 = d3 - d0;
      double d7 = d4 - d1;
      double d8 = d5 - d2;
      double d9 = Math.sqrt(d6 * d6 + d7 * d7 + d8 * d8);
      if (!(d9 < 0.001D)) {
         d6 /= d9;
         d7 /= d9;
         d8 /= d9;
         double d10 = (d0 + d3) * 0.5D;
         double d11 = (d1 + d4) * 0.5D;
         double d12 = (d2 + d5) * 0.5D;
         double d13 = Math.sqrt(d10 * d10 + d11 * d11 + d12 * d12);
         if (d13 < 1.0E-6D) {
            d13 = 1.0D;
         }

         d10 /= d13;
         d11 /= d13;
         d12 /= d13;
         double d14 = d7 * d12 - d8 * d11;
         double d15 = d8 * d10 - d6 * d12;
         double d16 = d6 * d11 - d7 * d10;
         double d17 = Math.sqrt(d14 * d14 + d15 * d15 + d16 * d16);
         if (d17 < 1.0E-6D) {
            d14 = -d8;
            d15 = 0.0D;
            d16 = d6;
            d17 = Math.sqrt(d14 * d14 + d6 * d6);
            if (d17 < 1.0E-6D) {
               return;
            }
         }

         d14 = d14 / d17 * (double)width;
         d15 = d15 / d17 * (double)width;
         d16 = d16 / d17 * (double)width;
         double d18 = d7 * d16 - d8 * d15;
         double d19 = d8 * d14 - d6 * d16;
         double d20 = d6 * d15 - d7 * d14;
         float f = alphaStart * density;
         float f1 = alphaEnd * density;
         quad(bb, d0, d1, d2, d3, d4, d5, d14, d15, d16, r, g, bl, f, f1);
         quad(bb, d0, d1, d2, d3, d4, d5, d18, d19, d20, r, g, bl, f, f1);
      }
   }

   private static void quad(BufferBuilder bb, double ax, double ay, double az, double bx, double by, double bz, double sx, double sy, double sz, float r, float g, float b, float as, float ae) {
      bb.vertex(ax + sx, ay + sy, az + sz).color(r, g, b, as).endVertex();
      bb.vertex(ax - sx, ay - sy, az - sz).color(r, g, b, as).endVertex();
      bb.vertex(bx - sx, by - sy, bz - sz).color(r, g, b, ae).endVertex();
      bb.vertex(ax + sx, ay + sy, az + sz).color(r, g, b, as).endVertex();
      bb.vertex(bx - sx, by - sy, bz - sz).color(r, g, b, ae).endVertex();
      bb.vertex(bx + sx, by + sy, bz + sz).color(r, g, b, ae).endVertex();
   }

   private static void emitCone(BufferBuilder bb, Vec3 cam, Vec3 start, Vec3 dir, float length, float halfAngleDeg, int segments, float r, float g, float b, float brightness) {
      Vec3 vec3 = Math.abs(dir.y) < 0.95D ? new Vec3(0.0D, 1.0D, 0.0D) : new Vec3(1.0D, 0.0D, 0.0D);
      Vec3 vec31 = dir.cross(vec3).normalize();
      Vec3 vec32 = dir.cross(vec31).normalize();
      double d0 = 0.12D;
      double d1 = d0 + Math.tan(Math.toRadians((double)halfAngleDeg)) * (double)length;
      layer(bb, cam, start, dir, vec31, vec32, length, d0 * 0.6D, d1 * 0.45D, segments, r, g, b, 0.55F * brightness);
      layer(bb, cam, start, dir, vec31, vec32, length, d0, d1, segments, r, g, b, 0.28F * brightness);
   }

   private static double[] ring(int segments) {
      double[] adouble = RING[segments];
      if (adouble == null) {
         adouble = new double[(segments + 1) * 2];

         for(int i = 0; i <= segments; ++i) {
            adouble[i * 2] = Math.cos((double)i * Math.PI * 2.0D / (double)segments);
            adouble[i * 2 + 1] = Math.sin((double)i * Math.PI * 2.0D / (double)segments);
         }

         RING[segments] = adouble;
      }

      return adouble;
   }

   private static void layer(BufferBuilder bb, Vec3 cam, Vec3 start, Vec3 dir, Vec3 u, Vec3 v, float length, double r0, double r1, int segments, float r, float g, float b, float alpha) {
      segments = Math.max(3, Math.min(32, segments));
      double[] adouble = ring(segments);
      double d0 = start.x - cam.x;
      double d1 = start.y - cam.y;
      double d2 = start.z - cam.z;
      double d3 = d0 + dir.x * (double)length;
      double d4 = d1 + dir.y * (double)length;
      double d5 = d2 + dir.z * (double)length;
      double d6 = u.x;
      double d7 = u.y;
      double d8 = u.z;
      double d9 = v.x;
      double d10 = v.y;
      double d11 = v.z;
      float f = alpha * density;

      for(int i = 0; i < segments; ++i) {
         double d12 = adouble[i * 2];
         double d13 = adouble[i * 2 + 1];
         double d14 = adouble[i * 2 + 2];
         double d15 = adouble[i * 2 + 3];
         double d16 = d6 * d12 + d9 * d13;
         double d17 = d7 * d12 + d10 * d13;
         double d18 = d8 * d12 + d11 * d13;
         double d19 = d6 * d14 + d9 * d15;
         double d20 = d7 * d14 + d10 * d15;
         double d21 = d8 * d14 + d11 * d15;
         double d22 = d0 + d16 * r0;
         double d23 = d1 + d17 * r0;
         double d24 = d2 + d18 * r0;
         double d25 = d0 + d19 * r0;
         double d26 = d1 + d20 * r0;
         double d27 = d2 + d21 * r0;
         float f1 = facing(d22, d23, d24, d16, d17, d18);
         float f2 = facing(d25, d26, d27, d19, d20, d21);
         float f3 = f * f1;
         float f4 = f * f2;
         float f5 = f * 0.06F * f1;
         float f6 = f * 0.06F * f2;
         float f7 = (float)(d3 + d16 * r1);
         float f8 = (float)(d4 + d17 * r1);
         float f9 = (float)(d5 + d18 * r1);
         float f10 = (float)(d3 + d19 * r1);
         float f11 = (float)(d4 + d20 * r1);
         float f12 = (float)(d5 + d21 * r1);
         bb.vertex(d22, d23, d24).color(r, g, b, f3).endVertex();
         bb.vertex((double)f7, (double)f8, (double)f9).color(r, g, b, f5).endVertex();
         bb.vertex((double)f10, (double)f11, (double)f12).color(r, g, b, f6).endVertex();
         bb.vertex(d22, d23, d24).color(r, g, b, f3).endVertex();
         bb.vertex((double)f10, (double)f11, (double)f12).color(r, g, b, f6).endVertex();
         bb.vertex(d25, d26, d27).color(r, g, b, f4).endVertex();
      }

   }

   private static float facing(double px, double py, double pz, double nx, double ny, double nz) {
      double d0 = Math.sqrt(px * px + py * py + pz * pz);
      return d0 < 1.0E-6D ? 1.0F : 0.25F + 0.75F * (float)Math.abs((px * nx + py * ny + pz * nz) / d0);
   }

   private static float facing(Vec3 cam, Vec3 p, Vec3 normal) {
      Vec3 vec3 = p.subtract(cam).normalize();
      return 0.25F + 0.75F * (float)Math.abs(vec3.dot(normal));
   }

   public static int quality() {
      return optimize ? DJNightclubConfig.BEAM_QUALITY.get() : 3;
   }

   private static int countVisible(Minecraft mc, Vec3 cam) {
      int i = 0;

      for(ColoredLightBlockEntity coloredlightblockentity : ClientTrackedBlockEntities.lights()) {
         if (!coloredlightblockentity.isRemoved() && coloredlightblockentity.getLevel() == mc.level && !(coloredlightblockentity.clientBrightness <= 0.01F) && coloredlightblockentity instanceof DiscoSpotlightBlockEntity && !(SubLevels.Pose.point(coloredlightblockentity.clientShip, Vec3.atCenterOf(coloredlightblockentity.getBlockPos())).distanceToSqr(cam) > maxViewDistance() * maxViewDistance())) {
            int j;
            if (coloredlightblockentity instanceof LaserBlockEntity) {
               LaserBlockEntity laserblockentity = (LaserBlockEntity)coloredlightblockentity;
               j = Math.max(1, laserblockentity.rays() / 2);
            } else {
               j = 1;
            }

            i += j;
         }
      }

      return i;
   }
}
