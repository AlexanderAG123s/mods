package com.djnightclub.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class VentDuctBlock extends Block {
   public static final BooleanProperty NORTH = PipeBlock.NORTH;
   public static final BooleanProperty EAST = PipeBlock.EAST;
   public static final BooleanProperty SOUTH = PipeBlock.SOUTH;
   public static final BooleanProperty WEST = PipeBlock.WEST;
   public static final BooleanProperty UP = PipeBlock.UP;
   public static final BooleanProperty DOWN = PipeBlock.DOWN;
   private static final VoxelShape CORE = Block.box(2.0D, 2.0D, 2.0D, 14.0D, 14.0D, 14.0D);
   private static final VoxelShape[] ARMS = new VoxelShape[]{Block.box(2.0D, 0.0D, 2.0D, 14.0D, 2.0D, 14.0D), Block.box(2.0D, 14.0D, 2.0D, 14.0D, 16.0D, 14.0D), Block.box(2.0D, 2.0D, 0.0D, 14.0D, 14.0D, 2.0D), Block.box(2.0D, 2.0D, 14.0D, 14.0D, 14.0D, 16.0D), Block.box(0.0D, 2.0D, 2.0D, 2.0D, 14.0D, 14.0D), Block.box(14.0D, 2.0D, 2.0D, 16.0D, 14.0D, 14.0D)};
   private static final VoxelShape[] SHAPES = new VoxelShape[64];

   public VentDuctBlock(BlockBehaviour.Properties props) {
      super(props);
      this.registerDefaultState((BlockState)((BlockState)((BlockState)((BlockState)((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(NORTH, false)).setValue(EAST, false)).setValue(SOUTH, false)).setValue(WEST, false)).setValue(UP, false)).setValue(DOWN, false));
   }

   protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
      builder.add(new Property[]{NORTH, EAST, SOUTH, WEST, UP, DOWN});
   }

   public static boolean connects(BlockGetter level, BlockPos pos, Direction towardOther) {
      BlockPos blockpos = pos.relative(towardOther);
      BlockState blockstate = level.getBlockState(blockpos);
      if (blockstate.getBlock() instanceof VentDuctBlock) {
         return true;
      } else if (blockstate.getBlock() instanceof WallFanBlock) {
         return blockstate.getValue(WallFanBlock.FACING) == towardOther;
      } else {
         return blockstate.isFaceSturdy(level, blockpos, towardOther.getOpposite());
      }
   }

   private BlockState withConnections(BlockState state, BlockGetter level, BlockPos pos) {
      for(Direction direction : Direction.values()) {
         state = (BlockState)state.setValue((Property)PipeBlock.PROPERTY_BY_DIRECTION.get(direction), connects(level, pos, direction));
      }

      return state;
   }

   public BlockState getStateForPlacement(BlockPlaceContext ctx) {
      return this.withConnections(this.defaultBlockState(), ctx.getLevel(), ctx.getClickedPos());
   }

   public BlockState updateShape(BlockState state, Direction dir, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
      return (BlockState)state.setValue((Property)PipeBlock.PROPERTY_BY_DIRECTION.get(dir), connects(level, pos, dir));
   }

   private static int mask(BlockState s) {
      int i = 0;
      if (s.getValue(DOWN)) {
         i |= 1;
      }

      if (s.getValue(UP)) {
         i |= 2;
      }

      if (s.getValue(NORTH)) {
         i |= 4;
      }

      if (s.getValue(SOUTH)) {
         i |= 8;
      }

      if (s.getValue(WEST)) {
         i |= 16;
      }

      if (s.getValue(EAST)) {
         i |= 32;
      }

      return i;
   }

   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
      return SHAPES[mask(state)];
   }

   public BlockState rotate(BlockState state, Rotation rot) {
      BlockState blockstate = state;

      for(Direction direction : Plane.HORIZONTAL) {
         blockstate = (BlockState)blockstate.setValue((Property)PipeBlock.PROPERTY_BY_DIRECTION.get(rot.rotate(direction)), (Boolean)state.getValue((Property)PipeBlock.PROPERTY_BY_DIRECTION.get(direction)));
      }

      return blockstate;
   }

   public BlockState mirror(BlockState state, Mirror mirror) {
      BlockState blockstate = state;

      for(Direction direction : Plane.HORIZONTAL) {
         blockstate = (BlockState)blockstate.setValue((Property)PipeBlock.PROPERTY_BY_DIRECTION.get(mirror.mirror(direction)), (Boolean)state.getValue((Property)PipeBlock.PROPERTY_BY_DIRECTION.get(direction)));
      }

      return blockstate;
   }

   static {
      for(int i = 0; i < 64; ++i) {
         VoxelShape voxelshape = CORE;

         for(int j = 0; j < 6; ++j) {
            if ((i & 1 << j) != 0) {
               voxelshape = Shapes.or(voxelshape, ARMS[j]);
            }
         }

         SHAPES[i] = voxelshape;
      }

   }
}
