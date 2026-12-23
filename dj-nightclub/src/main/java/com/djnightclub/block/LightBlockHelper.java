package com.djnightclub.block;

import com.djnightclub.block.entity.ColoredLightBlockEntity;
import com.djnightclub.client.ClientScreens;
import com.djnightclub.item.LightRemoteItem;
import com.djnightclub.light.LightColors;
import com.djnightclub.util.Sides;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

public final class LightBlockHelper {
   public static final IntegerProperty LIGHT = BlockStateProperties.LEVEL;

   private LightBlockHelper() {
   }

   public static int lightEmission(BlockState state) {
      return state.hasProperty(LIGHT) ? state.getValue(LIGHT) : 0;
   }

   public static void updateLightState(Level level, BlockPos pos, int lightLevel) {
      BlockState blockstate = level.getBlockState(pos);
      if (blockstate.hasProperty(LIGHT) && blockstate.getValue(LIGHT) != lightLevel) {
         level.setBlock(pos, (BlockState)blockstate.setValue(LIGHT, lightLevel), 3);
      }
   }

   public static InteractionResult use(ItemStack stack, Level level, BlockPos pos, Player player) {
      if (stack.getItem() instanceof LightRemoteItem) {
         return InteractionResult.PASS;
      }
      Item item = stack.getItem();
      if (item instanceof DyeItem dyeitem) {
         BlockEntity blockentity = level.getBlockEntity(pos);
         if (blockentity instanceof ColoredLightBlockEntity coloredlightblockentity) {
            if (!level.isClientSide) {
               coloredlightblockentity.setColor(LightColors.fromDye(LightColors.dyeRgb(dyeitem.getDyeColor())));
               coloredlightblockentity.setOn(true);
               coloredlightblockentity.commit();
               level.playSound((Player)null, pos, SoundEvents.DYE_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
               if (!player.getAbilities().instabuild) {
                  stack.shrink(1);
               }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
         }
         return InteractionResult.FAIL;
      }
      return useWithoutItem(level, pos, player);
   }

   public static InteractionResult useWithoutItem(Level level, BlockPos pos, Player player) {
      BlockEntity blockentity = level.getBlockEntity(pos);
      if (blockentity instanceof ColoredLightBlockEntity coloredlightblockentity) {
         if (player.isShiftKeyDown()) {
            if (!level.isClientSide) {
               coloredlightblockentity.setOn(!coloredlightblockentity.isOn());
               coloredlightblockentity.commit();
               level.playSound((Player)null, pos, SoundEvents.STONE_BUTTON_CLICK_ON, SoundSource.BLOCKS, 0.5F, coloredlightblockentity.isOn() ? 1.2F : 0.8F);
               player.displayClientMessage(Component.translatable(coloredlightblockentity.isOn() ? "dj_nightclub.message.light_on" : "dj_nightclub.message.light_off"), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
         } else {
            if (level.isClientSide) {
               Sides.runOnClient(() -> {
                  return () -> {
                     ClientScreens.openLightConfig(pos);
                  };
               });
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
         }
      } else {
         return InteractionResult.PASS;
      }
   }
}
