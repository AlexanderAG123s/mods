package com.djnightclub.block.entity;

import com.djnightclub.light.ColorMode;
import com.djnightclub.light.LightType;
import com.djnightclub.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class StrobeBlockEntity extends ColoredLightBlockEntity {
   public StrobeBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ModBlockEntities.STROBE.get(), pos, state);
      this.setColor(16777215);
      this.setColorMode(ColorMode.STROBE);
      this.setIntensity(100);
   }

   public LightType lightType() {
      return LightType.STROBE;
   }

   public float colorRadius() {
      return 4.0F + (float)this.getIntensity() / 100.0F * 12.0F;
   }
}
