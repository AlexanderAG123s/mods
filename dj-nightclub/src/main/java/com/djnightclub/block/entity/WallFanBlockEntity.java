package com.djnightclub.block.entity;

import com.djnightclub.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class WallFanBlockEntity extends BlockEntity {
   public float clientAngle;
   public long clientLastNanos;
   public float clientSpeed = 120.0F;

   public WallFanBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ModBlockEntities.WALL_FAN.get(), pos, state);
   }
}
