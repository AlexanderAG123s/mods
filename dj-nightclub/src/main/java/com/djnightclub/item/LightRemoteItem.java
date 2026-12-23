package com.djnightclub.item;

import com.djnightclub.block.LightControllerBlock;
import com.djnightclub.block.entity.ColoredLightBlockEntity;
import com.djnightclub.client.ClientScreens;
import com.djnightclub.light.LightGroupService;
import com.djnightclub.util.Sides;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

public class LightRemoteItem extends Item {
   private static final String KEY_POS = "LinkedController";
   private static final String KEY_DIM = "LinkedDimension";

   public LightRemoteItem(Item.Properties props) {
      super(props);
   }

   public static Optional<LightRemoteItem.Link> link(ItemStack stack) {
      CompoundTag compoundtag = stack.getTag();
      if (compoundtag == null || !compoundtag.contains("LinkedController")) {
         return Optional.empty();
      } else {
         ResourceLocation resourcelocation = ResourceLocation.tryParse(compoundtag.getString("LinkedDimension"));
         return resourcelocation == null ? Optional.empty() : Optional.of(new LightRemoteItem.Link(BlockPos.of(compoundtag.getLong("LinkedController")), resourcelocation));
      }
   }

   public static void setLink(ItemStack stack, BlockPos pos, ResourceLocation dimension) {
      CompoundTag compoundtag = stack.getOrCreateTag();
      compoundtag.putLong("LinkedController", pos.asLong());
      compoundtag.putString("LinkedDimension", dimension.toString());
   }

   @Override
   public boolean isFoil(ItemStack stack) {
      return link(stack).isPresent() || super.isFoil(stack);
   }

   public InteractionResult useOn(UseOnContext ctx) {
      Level level = ctx.getLevel();
      BlockPos blockpos = ctx.getClickedPos();
      Player player = ctx.getPlayer();
      ItemStack itemstack = ctx.getItemInHand();
      if (level.getBlockState(blockpos).getBlock() instanceof LightControllerBlock) {
         if (player != null && player.isShiftKeyDown()) {
            if (!level.isClientSide) {
               setLink(itemstack, blockpos, level.dimension().location());
               level.playSound((Player)null, blockpos, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.8F, 1.4F);
               player.displayClientMessage(Component.translatable("dj_nightclub.remote.linked", new Object[]{blockpos.getX(), blockpos.getY(), blockpos.getZ()}).withStyle(ChatFormatting.AQUA), true);
            }

            return InteractionResult.sidedSuccess(level.isClientSide);
         } else {
            return InteractionResult.PASS;
         }
      } else {
         BlockEntity link = level.getBlockEntity(blockpos);
         if (link instanceof ColoredLightBlockEntity coloredlightblockentity) {
            Optional<LightRemoteItem.Link> optional = link(itemstack);
            if (!optional.isEmpty() && optional.get().dimension().equals(level.dimension().location())) {
               BlockPos blockpos1 = optional.get().pos();
               if (!LightGroupService.inArea(level, blockpos1, blockpos, LightGroupService.range())) {
                  if (player != null && level.isClientSide) {
                     player.displayClientMessage(Component.translatable("dj_nightclub.remote.out_of_area").withStyle(ChatFormatting.RED), true);
                  }

                  return InteractionResult.sidedSuccess(level.isClientSide);
               } else {
                  if (level.isClientSide) {
                     Sides.runOnClient(() -> {
                        return () -> {
                           ClientScreens.openRenumber(blockpos1, blockpos, coloredlightblockentity);
                        };
                     });
                  }

                  return InteractionResult.sidedSuccess(level.isClientSide);
               }
            } else {
               if (player != null && level.isClientSide) {
                  player.displayClientMessage(Component.translatable("dj_nightclub.remote.not_linked").withStyle(ChatFormatting.RED), true);
               }

               return InteractionResult.sidedSuccess(level.isClientSide);
            }
         } else {
            return InteractionResult.PASS;
         }
      }
   }

   public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
      Optional<LightRemoteItem.Link> optional = link(stack);
      if (optional.isPresent()) {
         BlockPos blockpos = optional.get().pos();
         tooltip.add(Component.translatable("dj_nightclub.remote.tooltip_linked", new Object[]{blockpos.getX(), blockpos.getY(), blockpos.getZ()}).withStyle(ChatFormatting.AQUA));
         tooltip.add(Component.translatable("dj_nightclub.remote.tooltip_use").withStyle(ChatFormatting.GRAY));
      } else {
         tooltip.add(Component.translatable("dj_nightclub.remote.tooltip_unlinked").withStyle(ChatFormatting.GRAY));
      }
   }

   public static record Link(BlockPos pos, ResourceLocation dimension) {
   }
}
