package com.djnightclub.client.render;

import com.djnightclub.DJNightclub;
import com.djnightclub.block.CocktailShakerBlock;
import com.djnightclub.block.entity.CocktailShakerBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;

public class CocktailShakerRenderer implements BlockEntityRenderer<CocktailShakerBlockEntity> {
   private static final ResourceLocation CHROME = DJNightclub.id("textures/block/cocktail_shaker_steel.png");
   private static final ResourceLocation CAP = DJNightclub.id("textures/block/cocktail_shaker_cap.png");

   public CocktailShakerRenderer(BlockEntityRendererProvider.Context ctx) {
   }

   public void render(CocktailShakerBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
      Level level = be.getLevel();
      float f = level == null ? 0.0F : (float)level.getGameTime() + partialTick;
      float f1 = (float)be.clientShakeUntil - f;
      pose.pushPose();
      pose.translate(0.5D, 0.0D, 0.5D);
      pose.mulPose(Axis.YP.rotationDegrees(180.0F - ((Direction)be.getBlockState().getValue(CocktailShakerBlock.FACING)).toYRot()));
      pose.translate(-0.5D, 0.0D, -0.5D);
      pose.pushPose();
      pose.translate(0.5F, 0.09375F, 0.46875F);
      if (f1 > 0.0F) {
         float f2 = (float)Math.sin((double)f * 1.9D);
         pose.translate(0.0F, 0.12F + Math.abs(f2) * 0.05F, 0.0F);
         pose.mulPose(Axis.XP.rotationDegrees(f2 * 28.0F));
      }

      VertexConsumer vertexconsumer = buffers.getBuffer(RenderType.entityCutoutNoCull(CHROME));
      BoxDrawer.box(pose.last(), vertexconsumer, -1.6F, 0.0F, -1.6F, 1.6F, 6.0F, 1.6F, 1.0F, 1.0F, 1.0F, 1.0F, light);
      BoxDrawer.box(pose.last(), vertexconsumer, -1.3F, 6.0F, -1.3F, 1.3F, 7.2F, 1.3F, 0.9F, 0.9F, 0.95F, 1.0F, light);
      BoxDrawer.box(pose.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(CAP)), -0.6F, 7.2F, -0.6F, 0.6F, 8.2F, 0.6F, 1.0F, 1.0F, 1.0F, 1.0F, light);
      pose.popPose();
      List<Item> list = be.ingredients();
      ItemRenderer itemrenderer = Minecraft.getInstance().getItemRenderer();

      for(int i = 0; i < list.size(); ++i) {
         pose.pushPose();
         pose.translate((float)(4 + i * 4) / 16.0F, 0.1F, 0.2F);
         pose.mulPose(Axis.XP.rotationDegrees(90.0F));
         pose.mulPose(Axis.ZP.rotationDegrees((float)(i * 37 - 30)));
         pose.scale(0.28F, 0.28F, 0.28F);
         itemrenderer.renderStatic(new ItemStack((ItemLike)list.get(i)), ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, level, 0);
         pose.popPose();
      }

      pose.popPose();
   }
}
