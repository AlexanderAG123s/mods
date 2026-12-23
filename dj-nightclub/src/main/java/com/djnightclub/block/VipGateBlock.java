package com.djnightclub.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class VipGateBlock extends HorizontalDirectionalBlock {
   public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
   public static final BooleanProperty SECOND = BooleanProperty.create("second");
   private static final VoxelShape[] SHAPES = new VoxelShape[16];
   private static final VoxelShape[] COLLISIONS = new VoxelShape[16];

   public VipGateBlock(BlockBehaviour.Properties props) {
      super(props);
      this.registerDefaultState((BlockState)((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH)).setValue(OPEN, false)).setValue(SECOND, false));
   }

   protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
      builder.add(new Property[]{FACING, OPEN, SECOND});
   }

   public static Direction.Axis ropeAxis(BlockState state) {
      return ((Direction)state.getValue(FACING)).getClockWise().getAxis();
   }

   private static Direction toPartner(BlockState state) {
      Direction direction = ((Direction)state.getValue(FACING)).getClockWise();
      return state.getValue(SECOND) ? direction.getOpposite() : direction;
   }

   public BlockState getStateForPlacement(BlockPlaceContext ctx) {
      Direction direction = ctx.getHorizontalDirection();
      BlockPos blockpos = ctx.getClickedPos().relative(direction.getClockWise());
      Level level = ctx.getLevel();
      return level.getBlockState(blockpos).canBeReplaced(ctx) && level.getWorldBorder().isWithinBounds(blockpos) ? (BlockState)this.defaultBlockState().setValue(FACING, direction) : null;
   }

   public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
      super.setPlacedBy(level, pos, state, placer, stack);
      if (!level.isClientSide) {
         level.setBlock(pos.relative(toPartner(state)), (BlockState)state.setValue(SECOND, true), 3);
      }

   }

   public BlockState updateShape(BlockState state, Direction dir, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
      if (dir != toPartner(state)) {
         return state;
      } else {
         boolean flag = neighbor.is(this) && neighbor.getValue(SECOND) != state.getValue(SECOND) && neighbor.getValue(FACING) == state.getValue(FACING);
         return !flag ? Blocks.AIR.defaultBlockState() : (BlockState)state.setValue(OPEN, (Boolean)neighbor.getValue(OPEN));
      }
   }

   public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
      if (!level.isClientSide && player.isCreative() && state.getValue(SECOND)) {
         BlockPos blockpos = pos.relative(toPartner(state));
         if (level.getBlockState(blockpos).is(this)) {
            level.setBlock(blockpos, Blocks.AIR.defaultBlockState(), 35);
         }
      }

      super.playerWillDestroy(level, pos, state, player);
   }

   private static int index(Direction f, boolean second, boolean open) {
      return f.get2DDataValue() * 4 + (second ? 2 : 0) + (open ? 1 : 0);
   }

   private static VoxelShape box(Direction f, double x0, double y0, double z0, double x1, double y1, double z1) {
      VoxelShape voxelshape;
      switch (f) {
         case SOUTH:
            voxelshape = Block.box(16.0D - x1, y0, 16.0D - z1, 16.0D - x0, y1, 16.0D - z0);
            break;
         case EAST:
            voxelshape = Block.box(16.0D - z1, y0, x0, 16.0D - z0, y1, x1);
            break;
         case WEST:
            voxelshape = Block.box(z0, y0, 16.0D - x1, z1, y1, 16.0D - x0);
            break;
         default:
            voxelshape = Block.box(x0, y0, z0, x1, y1, z1);
      }

      return voxelshape;
   }

   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
      return SHAPES[index((Direction)state.getValue(FACING), state.getValue(SECOND), state.getValue(OPEN))];
   }

   public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
      return COLLISIONS[index((Direction)state.getValue(FACING), state.getValue(SECOND), state.getValue(OPEN))];
   }

   public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (!level.isClientSide) {
         boolean flag = !state.getValue(OPEN);
         level.setBlock(pos, (BlockState)state.setValue(OPEN, flag), 3);
         BlockPos blockpos = pos.relative(toPartner(state));
         BlockState blockstate = level.getBlockState(blockpos);
         if (blockstate.is(this)) {
            level.setBlock(blockpos, (BlockState)blockstate.setValue(OPEN, flag), 3);
         }

         level.playSound((Player)null, pos, flag ? SoundEvents.CHAIN_BREAK : SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 0.7F, flag ? 1.3F : 1.1F);
      }

      return InteractionResult.sidedSuccess(level.isClientSide);
   }

   static {
      for(Direction direction : Plane.HORIZONTAL) {
         for(int i = 0; i < 2; ++i) {
            for(int j = 0; j < 2; ++j) {
               boolean flag = i == 1;
               boolean flag1 = j == 1;
               double d0 = flag ? 13.5D : 0.5D;
               double d1 = flag ? 15.5D : 2.5D;
               VoxelShape voxelshape = box(direction, d0, 0.0D, 7.0D, d1, 14.0D, 9.0D);
               VoxelShape voxelshape1 = flag ? box(direction, 0.0D, 8.0D, 7.5D, 13.5D, 12.0D, 8.5D) : box(direction, 2.5D, 8.0D, 7.5D, 16.0D, 12.0D, 8.5D);
               int k = index(direction, flag, flag1);
               SHAPES[k] = flag1 ? voxelshape : Shapes.or(voxelshape, voxelshape1);
               VoxelShape voxelshape2 = box(direction, d0, 0.0D, 7.0D, d1, 24.0D, 9.0D);
               VoxelShape voxelshape3 = flag ? box(direction, 0.0D, 0.0D, 7.0D, 13.5D, 24.0D, 9.0D) : box(direction, 2.5D, 0.0D, 7.0D, 16.0D, 24.0D, 9.0D);
               COLLISIONS[k] = flag1 ? voxelshape : Shapes.or(voxelshape2, voxelshape3);
            }
         }
      }

   }
}
