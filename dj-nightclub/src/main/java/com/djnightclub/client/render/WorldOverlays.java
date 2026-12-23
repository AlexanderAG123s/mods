package com.djnightclub.client.render;

import com.djnightclub.block.entity.ClientTrackedBlockEntities;
import com.djnightclub.block.entity.ColoredLightBlockEntity;
import com.djnightclub.block.entity.LightControllerBlockEntity;
import com.djnightclub.block.entity.PyroControllerBlockEntity;
import com.djnightclub.block.entity.SpeakerBlockEntity;
import com.djnightclub.compat.SubLevels;
import com.djnightclub.item.AudioCableItem;
import com.djnightclub.item.LightRemoteItem;
import com.djnightclub.light.LightGroupService;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class WorldOverlays {
   private static final Map<BlockPos, Integer> AREAS = new ConcurrentHashMap<>();

   private WorldOverlays() {
   }

   public static boolean isShowingArea(BlockPos controller) {
      return AREAS.containsKey(controller);
   }

   public static void toggleArea(BlockPos controller, int color) {
      if (AREAS.remove(controller) == null) {
         AREAS.put(controller.immutable(), color);
      }

   }

   public static void clear() {
      AREAS.clear();
   }

   public static void render(Camera camera) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.level != null && minecraft.player != null) {
         Vec3 vec3 = camera.getPosition();
         MultiBufferSource.BufferSource buffersource = minecraft.renderBuffers().bufferSource();
         PoseStack posestack = new PoseStack();
         posestack.translate(-vec3.x, -vec3.y, -vec3.z);
         AREAS.keySet().removeIf((p) -> {
            return minecraft.level.isLoaded(p) && !(minecraft.level.getBlockEntity(p) instanceof LightControllerBlockEntity) && !(minecraft.level.getBlockEntity(p) instanceof PyroControllerBlockEntity);
         });
         if (!AREAS.isEmpty()) {
            renderAreas(vec3);
         }

         if (holdsCable(minecraft)) {
            renderCables(minecraft, vec3);
         }

         Optional<LightRemoteItem.Link> optional = heldRemoteLink(minecraft);
         if (optional.isPresent() && optional.get().dimension().equals(minecraft.level.dimension().location())) {
            renderNumbers(minecraft, camera, buffersource, optional.get().pos());
         }

      }
   }

   private static void renderAreas(Vec3 cam) {
      int i = LightGroupService.range();
      List<WorldOverlays.Line> list = new ArrayList<>();
      List<WorldOverlays.Line> list1 = new ArrayList<>();
      List<WorldOverlays.Line> list2 = new ArrayList<>();

      for(Map.Entry<BlockPos, Integer> entry : AREAS.entrySet()) {
         BlockPos blockpos = (BlockPos)entry.getKey();
         int j = entry.getValue();
         float f = (float)(j >> 16 & 255) / 255.0F;
         float f1 = (float)(j >> 8 & 255) / 255.0F;
         float f2 = (float)(j & 255) / 255.0F;
         double d0 = (double)(blockpos.getX() - i);
         double d1 = (double)(blockpos.getY() - i);
         double d2 = (double)(blockpos.getZ() - i);
         double d3 = (double)(blockpos.getX() + i + 1);
         double d4 = (double)(blockpos.getY() + i + 1);
         double d5 = (double)(blockpos.getZ() + i + 1);
         double[][] adouble = new double[][]{{d0, d1, d2}, {d3, d1, d2}, {d3, d1, d5}, {d0, d1, d5}, {d0, d4, d2}, {d3, d4, d2}, {d3, d4, d5}, {d0, d4, d5}};
         int[][] aint = new int[][]{{0, 1}, {1, 2}, {2, 3}, {3, 0}, {4, 5}, {5, 6}, {6, 7}, {7, 4}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};

         for(int[] aint1 : aint) {
            list.add(new WorldOverlays.Line(new Vec3(adouble[aint1[0]][0], adouble[aint1[0]][1], adouble[aint1[0]][2]), new Vec3(adouble[aint1[1]][0], adouble[aint1[1]][1], adouble[aint1[1]][2]), 0.06F, f, f1, f2, 0.9F));
         }

         double d8 = (double)blockpos.getY() + 0.03D;
         Vec3[] avec3 = new Vec3[]{new Vec3(d0, d8, d2), new Vec3(d3, d8, d2), new Vec3(d3, d8, d5), new Vec3(d0, d8, d5)};

         for(int k = 0; k < 4; ++k) {
            list.add(new WorldOverlays.Line(avec3[k], avec3[(k + 1) % 4], 0.07F, f, f1, f2, 1.0F));
         }

         for(int l = 0; l < 4; ++l) {
            list2.add(new WorldOverlays.Line(avec3[l], avec3[(l + 1) % 4], 0.07F, f, f1, f2, 0.35F));
            list2.add(new WorldOverlays.Line(avec3[l], new Vec3(avec3[l].x, d4, avec3[l].z), 0.05F, f, f1, f2, 0.2F));
            Vec3 vec3 = new Vec3(avec3[l].x, d4, avec3[l].z);
            Vec3 vec31 = new Vec3(avec3[(l + 1) % 4].x, d4, avec3[(l + 1) % 4].z);
            list2.add(new WorldOverlays.Line(vec3, vec31, 0.05F, f, f1, f2, 0.2F));
         }

         for(double d9 = 5.0D; d9 < (double)(i * 2 + 1); d9 += 5.0D) {
            double d10 = d0 + d9;
            double d6 = d2 + d9;
            double d7 = d1 + d9;
            list1.add(new WorldOverlays.Line(new Vec3(d10, d1, d2), new Vec3(d10, d4, d2), 0.025F, f, f1, f2, 0.35F));
            list1.add(new WorldOverlays.Line(new Vec3(d10, d1, d5), new Vec3(d10, d4, d5), 0.025F, f, f1, f2, 0.35F));
            list1.add(new WorldOverlays.Line(new Vec3(d0, d1, d6), new Vec3(d0, d4, d6), 0.025F, f, f1, f2, 0.35F));
            list1.add(new WorldOverlays.Line(new Vec3(d3, d1, d6), new Vec3(d3, d4, d6), 0.025F, f, f1, f2, 0.35F));
            list1.add(new WorldOverlays.Line(new Vec3(d0, d7, d2), new Vec3(d3, d7, d2), 0.025F, f, f1, f2, 0.35F));
            list1.add(new WorldOverlays.Line(new Vec3(d0, d7, d5), new Vec3(d3, d7, d5), 0.025F, f, f1, f2, 0.35F));
            list1.add(new WorldOverlays.Line(new Vec3(d0, d7, d2), new Vec3(d0, d7, d5), 0.025F, f, f1, f2, 0.35F));
            list1.add(new WorldOverlays.Line(new Vec3(d3, d7, d2), new Vec3(d3, d7, d5), 0.025F, f, f1, f2, 0.35F));
         }
      }

      RenderSystem.setShader(GameRenderer::getPositionColorShader);
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.depthMask(false);
      RenderSystem.disableCull();
      RenderSystem.disableDepthTest();
      draw(list2, cam, 1.0F);
      RenderSystem.enableDepthTest();
      RenderSystem.depthFunc(515);
      List<WorldOverlays.Line> list3 = new ArrayList<>(list1);
      list3.addAll(list);
      draw(list3, cam, 1.0F);
      RenderSystem.enableCull();
      RenderSystem.depthMask(true);
      RenderSystem.disableBlend();
   }

   private static void draw(List<WorldOverlays.Line> lines, Vec3 cam, float alphaScale) {
      BufferBuilder bufferbuilder = Tesselator.getInstance().getBuilder();
      bufferbuilder.begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

      for(WorldOverlays.Line worldoverlays$line : lines) {
         Vec3 vec3 = worldoverlays$line.b().subtract(worldoverlays$line.a());
         int i = Math.max(1, (int)Math.ceil(vec3.length()));

         for(int j = 0; j < i; ++j) {
            strip(bufferbuilder, cam, worldoverlays$line.a().add(vec3.scale((double)j / (double)i)), worldoverlays$line.a().add(vec3.scale((double)(j + 1) / (double)i)), worldoverlays$line.width(), worldoverlays$line.r(), worldoverlays$line.g(), worldoverlays$line.bl(), worldoverlays$line.alpha() * alphaScale);
         }
      }

      BufferBuilder.RenderedBuffer meshdata = bufferbuilder.endOrDiscardIfEmpty();
      if (meshdata != null) {
         BufferUploader.drawWithShader(meshdata);
      }

   }

   private static void strip(BufferBuilder bb, Vec3 cam, Vec3 a, Vec3 b, float width, float r, float g, float bl, float alpha) {
      Vec3 vec3 = b.subtract(a);
      Vec3 vec31 = a.add(b).scale(0.5D).subtract(cam);
      Vec3 vec32 = vec3.cross(vec31);
      if (!(vec32.lengthSqr() < 1.0E-8D)) {
         double d0 = vec31.length();
         vec32 = vec32.normalize().scale((double)width * Mth.clamp(d0 / 8.0D, 1.0D, 5.0D));
         Vec3[] avec3 = new Vec3[]{a.add(vec32), a.subtract(vec32), b.subtract(vec32), b.add(vec32)};

         for(Vec3 vec33 : avec3) {
            bb.vertex(vec33.x - cam.x, vec33.y - cam.y, vec33.z - cam.z).color(r, g, bl, alpha).endVertex();
         }

      }
   }

   private static boolean holdsCable(Minecraft mc) {
      for(InteractionHand interactionhand : InteractionHand.values()) {
         if (mc.player.getItemInHand(interactionhand).getItem() instanceof AudioCableItem) {
            return true;
         }
      }

      return false;
   }

   private static void renderCables(Minecraft mc, Vec3 cam) {
      List<WorldOverlays.Line> list = new ArrayList<>();
      Set<BlockPos> set = new HashSet();

      for(InteractionHand interactionhand : InteractionHand.values()) {
         AudioCableItem.link(mc.player.getItemInHand(interactionhand)).filter((l) -> {
            return l.dimension().equals(mc.level.dimension().location());
         }).ifPresent((l) -> {
            set.add(l.pos());
         });
      }

      for(SpeakerBlockEntity speakerblockentity : ClientTrackedBlockEntities.speakers()) {
         if (!speakerblockentity.isRemoved() && speakerblockentity.getLevel() == mc.level && speakerblockentity.table() != null && set.contains(speakerblockentity.table())) {
            Vec3 vec32 = SubLevels.toWorld(mc.level, speakerblockentity.getBlockPos());
            Vec3 vec33 = SubLevels.toWorld(mc.level, speakerblockentity.table());
            if (!(vec32.distanceToSqr(cam) > 4096.0D) || !(vec33.distanceToSqr(cam) > 4096.0D)) {
               Vec3 vec3 = vec32;

               for(int i = 1; i <= 12; ++i) {
                  double d0 = (double)i / 12.0D;
                  Vec3 vec31 = vec32.lerp(vec33, d0).add(0.0D, -Math.sin(Math.PI * d0) * Math.min(2.0D, vec32.distanceTo(vec33) * 0.08D), 0.0D);
                  list.add(new WorldOverlays.Line(vec3, vec31, 0.03F, 0.0F, 0.9F, 1.0F, 0.85F));
                  vec3 = vec31;
               }
            }
         }
      }

      for(InteractionHand interactionhand1 : InteractionHand.values()) {
         AudioCableItem.link(mc.player.getItemInHand(interactionhand1)).ifPresent((l) -> {
            if (l.dimension().equals(mc.level.dimension().location())) {
               Vec3 vec34 = SubLevels.toWorld(mc.level, l.pos());
               double d1 = 0.55D;
               Vec3[] avec3 = new Vec3[]{vec34.add(-d1, -d1, -d1), vec34.add(d1, -d1, -d1), vec34.add(d1, -d1, d1), vec34.add(-d1, -d1, d1), vec34.add(-d1, d1, -d1), vec34.add(d1, d1, -d1), vec34.add(d1, d1, d1), vec34.add(-d1, d1, d1)};
               int[][] aint = new int[][]{{0, 1}, {1, 2}, {2, 3}, {3, 0}, {4, 5}, {5, 6}, {6, 7}, {7, 4}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};

               for(int[] aint1 : aint) {
                  list.add(new WorldOverlays.Line(avec3[aint1[0]], avec3[aint1[1]], 0.03F, 1.0F, 0.16F, 0.78F, 0.95F));
               }

            }
         });
      }

      if (!list.isEmpty()) {
         RenderSystem.setShader(GameRenderer::getPositionColorShader);
         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
         RenderSystem.depthMask(false);
         RenderSystem.disableCull();
         RenderSystem.disableDepthTest();
         draw(list, cam, 1.0F);
         RenderSystem.enableDepthTest();
         RenderSystem.enableCull();
         RenderSystem.depthMask(true);
         RenderSystem.disableBlend();
      }
   }

   private static Optional<LightRemoteItem.Link> heldRemoteLink(Minecraft mc) {
      for(InteractionHand interactionhand : InteractionHand.values()) {
         ItemStack itemstack = mc.player.getItemInHand(interactionhand);
         if (itemstack.getItem() instanceof LightRemoteItem) {
            return LightRemoteItem.link(itemstack);
         }
      }

      return Optional.empty();
   }

   private static void renderNumbers(Minecraft mc, Camera camera, MultiBufferSource.BufferSource buffers, BlockPos controller) {
      Font font = mc.font;
      Vec3 vec3 = camera.getPosition();
      int i = LightGroupService.range();

      for(ColoredLightBlockEntity coloredlightblockentity : ClientTrackedBlockEntities.lights()) {
         if (!coloredlightblockentity.isRemoved() && coloredlightblockentity.getLevel() == mc.level) {
            BlockPos blockpos = coloredlightblockentity.getBlockPos();
            if (LightGroupService.inArea(mc.level, controller, blockpos, i)) {
               Vec3 vec31 = SubLevels.toWorld(mc.level, blockpos).add(0.0D, 0.85D, 0.0D);
               double d0 = vec31.distanceTo(vec3);
               if (!(d0 > 48.0D)) {
                  String s = coloredlightblockentity.getNumber() > 0 ? "#" + coloredlightblockentity.getNumber() : "#?";
                  Component component = Component.literal(s);
                  Component component1 = Component.translatable(coloredlightblockentity.lightType().translationKey());
                  PoseStack posestack = new PoseStack();
                  posestack.translate(vec31.x - vec3.x, vec31.y - vec3.y, vec31.z - vec3.z);
                  posestack.mulPose(camera.rotation());
                  float f = 0.025F * (float)Math.max(0.35D, Math.min(3.0D, d0 / 6.0D));
                  posestack.scale(f, -f, f);
                  Matrix4f matrix4f = posestack.last().pose();
                  float f1 = (float)font.width(component);
                  font.drawInBatch(component, -f1 / 2.0F, -10.0F, -1, false, matrix4f, buffers, DisplayMode.SEE_THROUGH, -1610612736, 15728880);
                  float f2 = (float)font.width(component1) * 0.75F;
                  posestack.scale(0.75F, 0.75F, 0.75F);
                  font.drawInBatch(component1, -f2 / 0.75F / 2.0F, 2.0F, -2236963, false, posestack.last().pose(), buffers, DisplayMode.SEE_THROUGH, Integer.MIN_VALUE, 15728880);
               }
            }
         }
      }

      buffers.endBatch();
   }

   private static record Line(Vec3 a, Vec3 b, float width, float r, float g, float bl, float alpha) {
   }
}
