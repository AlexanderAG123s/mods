package com.djnightclub.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;

public class TrussBlock extends RotatedPillarBlock {
   public static final BooleanProperty JOIN_NEG = BooleanProperty.create("join_neg");
   public static final BooleanProperty JOIN_POS = BooleanProperty.create("join_pos");

   public TrussBlock(BlockBehaviour.Properties props) {
      super(props);
      this.registerDefaultState((BlockState)((BlockState)this.defaultBlockState().setValue(JOIN_NEG, false)).setValue(JOIN_POS, false));
   }

   protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
      super.createBlockStateDefinition(builder);
      builder.add(new Property[]{JOIN_NEG, JOIN_POS});
   }

   public BlockState getStateForPlacement(BlockPlaceContext ctx) {
      return joins(super.getStateForPlacement(ctx), ctx.getLevel(), ctx.getClickedPos());
   }

   public BlockState updateShape(BlockState state, Direction dir, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
      return dir.getAxis() != state.getValue(AXIS) ? state : (BlockState)state.setValue(dir.getAxisDirection() == AxisDirection.POSITIVE ? JOIN_POS : JOIN_NEG, joinsTo(state, neighbor));
   }

   private static BlockState joins(BlockState state, BlockGetter level, BlockPos pos) {
      Direction.Axis axis = (Direction.Axis)state.getValue(AXIS);
      BlockState blockstate = level.getBlockState(pos.relative(Direction.fromAxisAndDirection(axis, AxisDirection.NEGATIVE)));
      BlockState blockstate1 = level.getBlockState(pos.relative(Direction.fromAxisAndDirection(axis, AxisDirection.POSITIVE)));
      return (BlockState)((BlockState)state.setValue(JOIN_NEG, joinsTo(state, blockstate))).setValue(JOIN_POS, joinsTo(state, blockstate1));
   }

   static boolean joinsTo(BlockState self, BlockState other) {
      return other.getBlock() instanceof TrussBlock && other.getValue(AXIS) != self.getValue(AXIS);
   }
}
