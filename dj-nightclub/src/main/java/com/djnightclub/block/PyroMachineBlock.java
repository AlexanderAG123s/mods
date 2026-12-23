package com.djnightclub.block;

import com.djnightclub.block.entity.PyroMachineBlockEntity;
import com.djnightclub.client.pyro.PyroEffects;
import com.djnightclub.pyro.PyroType;
import com.djnightclub.registry.ModBlockEntities;
import com.djnightclub.util.Sides;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.Property;
import org.jetbrains.annotations.Nullable;

public class PyroMachineBlock extends BaseEntityBlock {
   public static final DirectionProperty FACING = DirectionalBlock.FACING;
   private final PyroType type;

   public PyroMachineBlock(PyroType type, BlockBehaviour.Properties props) {
      super(props);
      this.type = type;
      this.registerDefaultState((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.UP));
   }

   public PyroType pyroType() {
      return this.type;
   }

   protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
      builder.add(new Property[]{FACING});
   }

   public BlockState getStateForPlacement(BlockPlaceContext ctx) {
      return (BlockState)this.defaultBlockState().setValue(FACING, ctx.getNearestLookingDirection().getOpposite());
   }

   public BlockState rotate(BlockState state, Rotation rotation) {
      return (BlockState)state.setValue(FACING, rotation.rotate((Direction)state.getValue(FACING)));
   }

   public BlockState mirror(BlockState state, Mirror mirror) {
      return state.rotate(mirror.getRotation((Direction)state.getValue(FACING)));
   }

   public RenderShape getRenderShape(BlockState state) {
      return RenderShape.MODEL;
   }

   public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean moving) {
      super.neighborChanged(state, level, pos, block, fromPos, moving);
      if (!level.isClientSide) {
         BlockEntity blockentity = level.getBlockEntity(pos);
         if (blockentity instanceof PyroMachineBlockEntity) {
            PyroMachineBlockEntity pyromachineblockentity = (PyroMachineBlockEntity)blockentity;
            pyromachineblockentity.onRedstone(level.hasNeighborSignal(pos));
         }
      }

   }

   public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return new PyroMachineBlockEntity(pos, state);
   }

   public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> blockType) {
      if (level.isClientSide) {
         return createTickerHelper(blockType, (BlockEntityType<PyroMachineBlockEntity>)ModBlockEntities.PYRO_MACHINE.get(), (l, p, s, be) -> {
            Sides.runOnClient(() -> {
               return () -> {
                  PyroEffects.tick(be);
               };
            });
         });
      } else {
         return this.type == PyroType.FLAME ? createTickerHelper(blockType, (BlockEntityType<PyroMachineBlockEntity>)ModBlockEntities.PYRO_MACHINE.get(), PyroMachineBlockEntity::serverTick) : null;
      }
   }
}
