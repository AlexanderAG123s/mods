package com.djnightclub.client.render;

import com.djnightclub.DJNightclub;
import com.djnightclub.registry.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HeadedModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class HeadphonesLayer<T extends LivingEntity, M extends EntityModel<T> & HeadedModel> extends RenderLayer<T, M> {
   private static final ResourceLocation TEXTURE = DJNightclub.id("textures/models/headphones.png");
   private static ModelPart shell;
   private static ModelPart details;

   public HeadphonesLayer(RenderLayerParent<T, M> parent) {
      super(parent);
      if (shell == null) {
         shell = shellMesh().bakeRoot();
         details = detailMesh().bakeRoot();
      }
   }

   @SuppressWarnings({"unchecked", "rawtypes"})
   public static void addTo(EntityRenderer<?> renderer) {
      if (renderer instanceof LivingEntityRenderer livingentityrenderer) {
         if (livingentityrenderer.getModel() instanceof HeadedModel) {
            livingentityrenderer.addLayer(new HeadphonesLayer(livingentityrenderer));
         }
      }
   }

   private static LayerDefinition shellMesh() {
      MeshDefinition meshdefinition = new MeshDefinition();
      PartDefinition partdefinition = meshdefinition.getRoot();
      partdefinition.addOrReplaceChild("band_top", CubeListBuilder.create().texOffs(0, 0).addBox(-5.0F, -9.6F, -1.0F, 10.0F, 1.0F, 2.0F), PartPose.ZERO);
      partdefinition.addOrReplaceChild("band_l", CubeListBuilder.create().texOffs(0, 3).addBox(4.4F, -9.0F, -1.0F, 1.0F, 4.0F, 2.0F), PartPose.ZERO);
      partdefinition.addOrReplaceChild("band_r", CubeListBuilder.create().texOffs(6, 3).addBox(-5.4F, -9.0F, -1.0F, 1.0F, 4.0F, 2.0F), PartPose.ZERO);
      partdefinition.addOrReplaceChild("cup_l", CubeListBuilder.create().texOffs(0, 9).addBox(4.6F, -5.6F, -2.2F, 2.0F, 5.0F, 4.4F, new CubeDeformation(0.0F)), PartPose.ZERO);
      partdefinition.addOrReplaceChild("cup_r", CubeListBuilder.create().texOffs(14, 9).addBox(-6.6F, -5.6F, -2.2F, 2.0F, 5.0F, 4.4F, new CubeDeformation(0.0F)), PartPose.ZERO);
      return LayerDefinition.create(meshdefinition, 32, 32);
   }

   private static LayerDefinition detailMesh() {
      MeshDefinition meshdefinition = new MeshDefinition();
      PartDefinition partdefinition = meshdefinition.getRoot();
      partdefinition.addOrReplaceChild("pad_l", CubeListBuilder.create().texOffs(0, 20).addBox(4.05F, -5.1F, -1.7F, 0.6F, 4.0F, 3.4F), PartPose.ZERO);
      partdefinition.addOrReplaceChild("pad_r", CubeListBuilder.create().texOffs(10, 20).addBox(-4.65F, -5.1F, -1.7F, 0.6F, 4.0F, 3.4F), PartPose.ZERO);
      partdefinition.addOrReplaceChild("slide_l", CubeListBuilder.create().texOffs(20, 20).addBox(4.3F, -6.2F, -0.6F, 1.2F, 0.8F, 1.2F), PartPose.ZERO);
      partdefinition.addOrReplaceChild("slide_r", CubeListBuilder.create().texOffs(20, 23).addBox(-5.5F, -6.2F, -0.6F, 1.2F, 0.8F, 1.2F), PartPose.ZERO);
      partdefinition.addOrReplaceChild("logo_l", CubeListBuilder.create().texOffs(26, 20).addBox(6.6F, -3.9F, -0.9F, 0.2F, 1.6F, 1.8F), PartPose.ZERO);
      partdefinition.addOrReplaceChild("logo_r", CubeListBuilder.create().texOffs(26, 24).addBox(-6.8F, -3.9F, -0.9F, 0.2F, 1.6F, 1.8F), PartPose.ZERO);
      return LayerDefinition.create(meshdefinition, 32, 32);
   }

   public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity, float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
      ItemStack itemstack = entity.getItemBySlot(EquipmentSlot.HEAD);
      if (itemstack.is((Item)ModItems.HEADPHONES.get())) {
         pose.pushPose();
         ((HeadedModel)this.getParentModel()).getHead().translateAndRotate(pose);
         VertexConsumer vertexconsumer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
         int i = ModItems.getHeadphonesColor(itemstack);
         float r = (float)(i >> 16 & 255) / 255.0F;
         float g = (float)(i >> 8 & 255) / 255.0F;
         float b = (float)(i & 255) / 255.0F;
         int j = OverlayTexture.NO_OVERLAY;
         shell.render(pose, vertexconsumer, light, j, r, g, b, 1.0F);
         details.render(pose, vertexconsumer, light, j, 1.0F, 1.0F, 1.0F, 1.0F);
         if (itemstack.hasFoil()) {
            VertexConsumer vertexconsumer1 = buffers.getBuffer(RenderType.armorEntityGlint());
            shell.render(pose, vertexconsumer1, light, j, 1.0F, 1.0F, 1.0F, 1.0F);
         }

         pose.popPose();
      }
   }
}
