package com.djnightclub.block;

import com.djnightclub.block.entity.LedBarBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class LedBarBlock extends BaseEntityBlock {
   public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.AXIS;
   private static final VoxelShape X = Block.box(0.0D, 6.0D, 6.0D, 16.0D, 10.0D, 10.0D);
   private static final VoxelShape Y = Block.box(6.0D, 0.0D, 6.0D, 10.0D, 16.0D, 10.0D);
   private static final VoxelShape Z = Block.box(6.0D, 6.0D, 0.0D, 10.0D, 10.0D, 16.0D);

   public LedBarBlock(BlockBehaviour.Properties props) {
      super(props);
      this.registerDefaultState((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(AXIS, Axis.X)).setValue(LightBlockHelper.LIGHT, 0));
   }

   protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
      builder.add(new Property[]{AXIS, LightBlockHelper.LIGHT});
   }

   public BlockState getStateForPlacement(BlockPlaceContext ctx) {
      return (BlockState)this.defaultBlockState().setValue(AXIS, placementAxis(ctx));
   }

   static Direction.Axis placementAxis(BlockPlaceContext ctx) {
      Level level = ctx.getLevel();
      BlockPos blockpos = ctx.getClickedPos();
      Direction direction = ctx.getClickedFace();
      BlockState blockstate = level.getBlockState(blockpos.relative(direction.getOpposite()));
      if (blockstate.getBlock() instanceof LedBarBlock) {
         return (Direction.Axis)blockstate.getValue(AXIS);
      } else {
         for(Direction direction1 : Direction.values()) {
            BlockState blockstate1 = level.getBlockState(blockpos.relative(direction1));
            if (blockstate1.getBlock() instanceof LedBarBlock && blockstate1.getValue(AXIS) == direction1.getAxis()) {
               return direction1.getAxis();
            }
         }

         Player player = ctx.getPlayer();
         if (player != null && player.isShiftKeyDown()) {
            return Axis.Y;
         } else if (direction.getAxis() == Axis.Y) {
            return ctx.getHorizontalDirection().getAxis();
         } else if (player != null && Math.abs(player.getXRot()) > 55.0F) {
            return Axis.Y;
         } else {
            return direction.getAxis() == Axis.X ? Axis.Z : Axis.X;
         }
      }
   }

   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
      VoxelShape voxelshape;
      switch ((Direction.Axis)state.getValue(AXIS)) {
         case X:
            voxelshape = X;
            break;
         case Y:
            voxelshape = Y;
            break;
         case Z:
            voxelshape = Z;
            break;
         default:
            throw new IllegalStateException();
      }

      return voxelshape;
   }

   public BlockState rotate(BlockState state, Rotation rotation) {
      if (rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90) {
         Direction.Axis axis = (Direction.Axis)state.getValue(AXIS);
         if (axis != Axis.Y) {
            return (BlockState)state.setValue(AXIS, axis == Axis.X ? Axis.Z : Axis.X);
         }
      }

      return state;
   }

   public RenderShape getRenderShape(BlockState state) {
      return RenderShape.MODEL;
   }

   public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return new LedBarBlockEntity(pos, state);
   }

   public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      return LightBlockHelper.use(player.getItemInHand(hand), level, pos, player);
   }
}
