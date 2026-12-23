package com.djnightclub.block;

import com.djnightclub.entity.SeatEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class BarStoolBlock extends Block {
   private static final VoxelShape SHAPE = Shapes.or(Block.box(4.0D, 0.0D, 4.0D, 12.0D, 1.0D, 12.0D), new VoxelShape[]{Block.box(7.0D, 1.0D, 7.0D, 9.0D, 10.0D, 9.0D), Block.box(3.0D, 10.0D, 3.0D, 13.0D, 12.0D, 13.0D)});

   public BarStoolBlock(BlockBehaviour.Properties props) {
      super(props);
   }

   public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (level.isClientSide) {
         return InteractionResult.SUCCESS;
      } else {
         return SeatEntity.sit(level, pos, player) ? InteractionResult.CONSUME : InteractionResult.PASS;
      }
   }

   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
      return SHAPE;
   }
}
