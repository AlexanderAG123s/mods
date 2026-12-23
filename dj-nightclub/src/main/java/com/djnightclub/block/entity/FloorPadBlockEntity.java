package com.djnightclub.block.entity;

import com.djnightclub.light.ColorMode;
import com.djnightclub.light.LightType;
import com.djnightclub.light.PadPattern;
import com.djnightclub.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class FloorPadBlockEntity extends ColoredLightBlockEntity {
   public FloorPadBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ModBlockEntities.FLOOR_PAD.get(), pos, state);
      this.setColor(16720072);
      this.setColorMode(ColorMode.CYCLE);
      this.setVariant(PadPattern.CHECKER.ordinal());
      this.setIntensity(85);
   }

   public LightType lightType() {
      return LightType.FLOOR_PAD;
   }

   public PadPattern pattern() {
      return PadPattern.byId(this.getVariant());
   }

   public float colorRadius() {
      return 3.5F;
   }
}
