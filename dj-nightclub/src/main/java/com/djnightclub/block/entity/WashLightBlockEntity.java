package com.djnightclub.block.entity;

import com.djnightclub.light.LightType;
import com.djnightclub.light.WashPattern;
import com.djnightclub.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class WashLightBlockEntity extends DiscoSpotlightBlockEntity {
   public WashLightBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ModBlockEntities.WASH_LIGHT.get(), pos, state);
      this.setBeamWidth(22.0F);
   }

   public LightType lightType() {
      return LightType.WASH;
   }

   public WashPattern pattern() {
      return WashPattern.byId(this.getVariant());
   }

   public float colorRadius() {
      return super.colorRadius() * 1.4F;
   }
}
