package com.djnightclub.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;

public class AcousticDoorBlock extends DoorBlock {
   public AcousticDoorBlock(BlockSetType type, BlockBehaviour.Properties properties) {
      super(properties, type);
   }

   public int getLightBlock(BlockState state, BlockGetter level, BlockPos pos) {
      return state.getValue(OPEN) ? super.getLightBlock(state, level, pos) : level.getMaxLightLevel();
   }

   public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
      return state.getValue(OPEN) && super.propagatesSkylightDown(state, level, pos);
   }
}
