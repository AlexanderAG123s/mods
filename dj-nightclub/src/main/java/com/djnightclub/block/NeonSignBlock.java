package com.djnightclub.block;

import com.djnightclub.block.entity.NeonSignBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class NeonSignBlock extends LightPanelBlock {

   public NeonSignBlock(BlockBehaviour.Properties props) {
      super(props);
   }

   public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return new NeonSignBlockEntity(pos, state);
   }
}
