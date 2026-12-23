package com.djnightclub.block;

import com.djnightclub.block.entity.LedScreenBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class LedScreenBlock extends LightPanelBlock {

   public LedScreenBlock(BlockBehaviour.Properties props) {
      super(props);
   }

   public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return new LedScreenBlockEntity(pos, state);
   }

   public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
      super.setPlacedBy(level, pos, state, placer, stack);
      if (!level.isClientSide) {
         BlockEntity blockentity = level.getBlockEntity(pos);
         if (blockentity instanceof LedScreenBlockEntity) {
            LedScreenBlockEntity ledscreenblockentity = (LedScreenBlockEntity)blockentity;
            ledscreenblockentity.onPlaced(placer != null && placer.isShiftKeyDown());
         }
      }

   }
}
