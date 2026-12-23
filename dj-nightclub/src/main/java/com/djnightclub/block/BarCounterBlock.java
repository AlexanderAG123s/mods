package com.djnightclub.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class BarCounterBlock extends FacingDecorBlock {
   public static final EnumProperty<StairsShape> SHAPE = BlockStateProperties.STAIRS_SHAPE;
   private static final VoxelShape TOP = Block.box(0.0D, 13.0D, 0.0D, 16.0D, 16.0D, 16.0D);
   private static final VoxelShape NORTH = Shapes.or(TOP, Block.box(0.0D, 0.0D, 2.0D, 16.0D, 13.0D, 15.0D));
   private static final VoxelShape SOUTH = Shapes.or(TOP, Block.box(0.0D, 0.0D, 1.0D, 16.0D, 13.0D, 14.0D));
   private static final VoxelShape EAST = Shapes.or(TOP, Block.box(1.0D, 0.0D, 0.0D, 14.0D, 13.0D, 16.0D));
   private static final VoxelShape WEST = Shapes.or(TOP, Block.box(2.0D, 0.0D, 0.0D, 15.0D, 13.0D, 16.0D));
   private static final VoxelShape CORNER = Shapes.or(TOP, Block.box(1.0D, 0.0D, 1.0D, 15.0D, 13.0D, 15.0D));

   public BarCounterBlock(BlockBehaviour.Properties props) {
      super(props);
      this.registerDefaultState((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH)).setValue(SHAPE, StairsShape.STRAIGHT));
   }

   protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
      super.createBlockStateDefinition(builder);
      builder.add(new Property[]{SHAPE});
   }

   public BlockState getStateForPlacement(BlockPlaceContext ctx) {
      BlockState blockstate = super.getStateForPlacement(ctx);
      return (BlockState)blockstate.setValue(SHAPE, shapeAt(blockstate, ctx.getLevel(), ctx.getClickedPos()));
   }

   public BlockState updateShape(BlockState state, Direction dir, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
      return dir.getAxis().isHorizontal() ? (BlockState)state.setValue(SHAPE, shapeAt(state, level, pos)) : state;
   }

   private static Direction back(BlockState s) {
      return ((Direction)s.getValue(FACING)).getOpposite();
   }

   private static boolean isBar(BlockState s) {
      return s.getBlock() instanceof BarCounterBlock;
   }

   public static StairsShape shapeAt(BlockState state, BlockGetter level, BlockPos pos) {
      Direction direction = back(state);
      BlockState blockstate = level.getBlockState(pos.relative(direction));
      if (isBar(blockstate)) {
         Direction direction1 = back(blockstate);
         if (direction1.getAxis() != direction.getAxis() && canTakeShape(state, level, pos, direction1.getOpposite())) {
            return direction1 == direction.getCounterClockWise() ? StairsShape.OUTER_LEFT : StairsShape.OUTER_RIGHT;
         }
      }

      BlockState blockstate1 = level.getBlockState(pos.relative(direction.getOpposite()));
      if (isBar(blockstate1)) {
         Direction direction2 = back(blockstate1);
         if (direction2.getAxis() != direction.getAxis() && canTakeShape(state, level, pos, direction2)) {
            return direction2 == direction.getCounterClockWise() ? StairsShape.INNER_LEFT : StairsShape.INNER_RIGHT;
         }
      }

      return StairsShape.STRAIGHT;
   }

   private static boolean canTakeShape(BlockState state, BlockGetter level, BlockPos pos, Direction face) {
      BlockState blockstate = level.getBlockState(pos.relative(face));
      return !isBar(blockstate) || blockstate.getValue(FACING) != state.getValue(FACING);
   }

   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
      if (state.getValue(SHAPE) != StairsShape.STRAIGHT) {
         return CORNER;
      } else {
         Direction direction = (Direction)state.getValue(FACING);
         VoxelShape voxelshape;
         switch (direction) {
            case SOUTH:
               voxelshape = SOUTH;
               break;
            case EAST:
               voxelshape = EAST;
               break;
            case WEST:
               voxelshape = WEST;
               break;
            default:
               voxelshape = NORTH;
         }

         return voxelshape;
      }
   }
}
