package com.djnightclub.block.entity;

import com.djnightclub.light.ColorMode;
import com.djnightclub.light.LedBarPattern;
import com.djnightclub.light.LightType;
import com.djnightclub.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class LedBarBlockEntity extends ColoredLightBlockEntity {
   public static final int SEGMENTS = 4;

   public LedBarBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ModBlockEntities.LED_BAR.get(), pos, state);
      this.setColor(58879);
      this.setColorMode(ColorMode.CYCLE);
      this.setVariant(LedBarPattern.CHASE.ordinal());
      this.setIntensity(85);
   }

   public LightType lightType() {
      return LightType.LED_BAR;
   }

   public LedBarPattern pattern() {
      return LedBarPattern.byId(this.getVariant());
   }

   public float colorRadius() {
      return 2.5F + (float)this.getIntensity() / 100.0F * 3.5F;
   }
}
