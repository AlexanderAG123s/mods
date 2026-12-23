package com.djnightclub.block;

import com.djnightclub.block.entity.ColoredLightBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public class RgbWallTorchBlock extends WallTorchBlock implements EntityBlock {

   public RgbWallTorchBlock(BlockBehaviour.Properties props) {
      super(props, ParticleTypes.END_ROD);
      this.registerDefaultState((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH)).setValue(LightBlockHelper.LIGHT, 0));
   }

   protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
      super.createBlockStateDefinition(builder);
      builder.add(new Property[]{LightBlockHelper.LIGHT});
   }

   public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
   }

   public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return new ColoredLightBlockEntity(pos, state);
   }

   public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      return LightBlockHelper.use(player.getItemInHand(hand), level, pos, player);
   }
}
