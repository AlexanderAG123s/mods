package com.djnightclub.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class VipPostBlock extends Block {
   public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
   public static final BooleanProperty EAST = BlockStateProperties.EAST;
   public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
   public static final BooleanProperty WEST = BlockStateProperties.WEST;
   private static final VoxelShape POST = Block.box(6.0D, 0.0D, 6.0D, 10.0D, 14.0D, 10.0D);
   private static final VoxelShape ROPE_N = Block.box(7.0D, 5.0D, 0.0D, 9.0D, 12.0D, 6.0D);
   private static final VoxelShape ROPE_S = Block.box(7.0D, 5.0D, 10.0D, 9.0D, 12.0D, 16.0D);
   private static final VoxelShape ROPE_W = Block.box(0.0D, 5.0D, 7.0D, 6.0D, 12.0D, 9.0D);
   private static final VoxelShape ROPE_E = Block.box(10.0D, 5.0D, 7.0D, 16.0D, 12.0D, 9.0D);

   public VipPostBlock(BlockBehaviour.Properties props) {
      super(props);
      this.registerDefaultState((BlockState)((BlockState)((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(NORTH, false)).setValue(EAST, false)).setValue(SOUTH, false)).setValue(WEST, false));
   }

   protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
      builder.add(new Property[]{NORTH, EAST, SOUTH, WEST});
   }

   private static BooleanProperty side(Direction d) {
      BooleanProperty booleanproperty;
      switch (d) {
         case NORTH:
            booleanproperty = NORTH;
            break;
         case SOUTH:
            booleanproperty = SOUTH;
            break;
         case EAST:
            booleanproperty = EAST;
            break;
         default:
            booleanproperty = WEST;
      }

      return booleanproperty;
   }

   private BlockState connect(BlockState state, BlockGetter level, BlockPos pos) {
      for(Direction direction : Plane.HORIZONTAL) {
         state = (BlockState)state.setValue(side(direction), this.connectsTo(level.getBlockState(pos.relative(direction)), direction));
      }

      return state;
   }

   private boolean connectsTo(BlockState neighbor, Direction d) {
      if (neighbor.is(this)) {
         return true;
      } else {
         return neighbor.getBlock() instanceof VipGateBlock && VipGateBlock.ropeAxis(neighbor) == d.getAxis();
      }
   }

   public BlockState getStateForPlacement(BlockPlaceContext ctx) {
      return this.connect(this.defaultBlockState(), ctx.getLevel(), ctx.getClickedPos());
   }

   public BlockState updateShape(BlockState state, Direction dir, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
      return dir.getAxis().isHorizontal() ? (BlockState)state.setValue(side(dir), this.connectsTo(neighbor, dir)) : state;
   }

   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
      VoxelShape voxelshape = POST;
      if (state.getValue(NORTH)) {
         voxelshape = Shapes.or(voxelshape, ROPE_N);
      }

      if (state.getValue(SOUTH)) {
         voxelshape = Shapes.or(voxelshape, ROPE_S);
      }

      if (state.getValue(WEST)) {
         voxelshape = Shapes.or(voxelshape, ROPE_W);
      }

      if (state.getValue(EAST)) {
         voxelshape = Shapes.or(voxelshape, ROPE_E);
      }

      return voxelshape;
   }

   public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
      VoxelShape voxelshape = Block.box(6.0D, 0.0D, 6.0D, 10.0D, 24.0D, 10.0D);
      if (state.getValue(NORTH)) {
         voxelshape = Shapes.or(voxelshape, Block.box(7.0D, 0.0D, 0.0D, 9.0D, 24.0D, 6.0D));
      }

      if (state.getValue(SOUTH)) {
         voxelshape = Shapes.or(voxelshape, Block.box(7.0D, 0.0D, 10.0D, 9.0D, 24.0D, 16.0D));
      }

      if (state.getValue(WEST)) {
         voxelshape = Shapes.or(voxelshape, Block.box(0.0D, 0.0D, 7.0D, 6.0D, 24.0D, 9.0D));
      }

      if (state.getValue(EAST)) {
         voxelshape = Shapes.or(voxelshape, Block.box(10.0D, 0.0D, 7.0D, 16.0D, 24.0D, 9.0D));
      }

      return voxelshape;
   }
}
