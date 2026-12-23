package com.djnightclub.block.entity;

import com.djnightclub.light.ColorMode;
import com.djnightclub.light.LightType;
import com.djnightclub.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class NeonSignBlockEntity extends ColoredLightBlockEntity {
   public static final int MAX_TEXT = 24;
   private String text = "DJ NIGHTCLUB";

   public NeonSignBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ModBlockEntities.NEON_SIGN.get(), pos, state);
      this.setColor(16720072);
      this.setColorMode(ColorMode.FIXED);
      this.setIntensity(90);
   }

   public LightType lightType() {
      return LightType.NEON;
   }

   public String text() {
      return this.text;
   }

   public void setText(String t) {
      this.text = sanitize(t);
   }

   public static String sanitize(String t) {
      if (t == null) {
         return "";
      } else {
         StringBuilder stringbuilder = new StringBuilder();

         for(int i = 0; i < t.length() && stringbuilder.length() < 24; ++i) {
            char c0 = t.charAt(i);
            if (c0 >= ' ' && c0 != 127 && c0 != 167) {
               stringbuilder.append(c0);
            }
         }

         return stringbuilder.toString().strip();
      }
   }

   public float colorRadius() {
      return 2.5F + (float)this.getIntensity() / 100.0F * 4.0F;
   }

   protected void saveAdditional(CompoundTag tag) {
      super.saveAdditional(tag);
      tag.putString("Text", this.text);
   }

   public void load(CompoundTag tag) {
      super.load(tag);
      if (tag.contains("Text")) {
         this.text = sanitize(tag.getString("Text"));
      }

   }
}
