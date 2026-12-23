package com.djnightclub.block;

import com.djnightclub.block.entity.WashLightBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class WashLightBlock extends DiscoSpotlightBlock {

   public WashLightBlock(BlockBehaviour.Properties props) {
      super(props);
   }

   public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return new WashLightBlockEntity(pos, state);
   }
}
