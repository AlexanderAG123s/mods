package com.djnightclub.item;

import com.djnightclub.block.entity.DJTableBlockEntity;
import com.djnightclub.block.entity.SpeakerBlockEntity;
import com.djnightclub.compat.SubLevels;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

public class AudioCableItem extends Item {
   private static final String KEY_POS = "CableTable";
   private static final String KEY_DIM = "CableDimension";

   public AudioCableItem(Item.Properties props) {
      super(props);
   }

   public static Optional<AudioCableItem.Link> link(ItemStack stack) {
      CompoundTag compoundtag = stack.getTag();
      if (compoundtag == null || !compoundtag.contains("CableTable")) {
         return Optional.empty();
      } else {
         ResourceLocation resourcelocation = ResourceLocation.tryParse(compoundtag.getString("CableDimension"));
         return resourcelocation == null ? Optional.empty() : Optional.of(new AudioCableItem.Link(BlockPos.of(compoundtag.getLong("CableTable")), resourcelocation));
      }
   }

   public static void setLink(ItemStack stack, BlockPos pos, ResourceLocation dimension) {
      CompoundTag compoundtag = stack.getOrCreateTag();
      compoundtag.putLong("CableTable", pos.asLong());
      compoundtag.putString("CableDimension", dimension.toString());
   }

   private static void clearLink(ItemStack stack) {
      CompoundTag tag = stack.getTag();
      if (tag != null) {
         tag.remove("CableTable");
         tag.remove("CableDimension");
         if (tag.isEmpty()) {
            stack.setTag(null);
         }
      }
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
      BlockEntity blockentity = level.getBlockEntity(blockpos);
      if (!(blockentity instanceof DJTableBlockEntity djtableblockentity)) {
         if (blockentity instanceof SpeakerBlockEntity speakerblockentity) {
            if (!level.isClientSide && player != null) {
               if (player.isShiftKeyDown()) {
                  disconnect(level, player, speakerblockentity);
               } else {
                  connect(level, player, itemstack, speakerblockentity);
               }
            }

            return InteractionResult.sidedSuccess(level.isClientSide);
         } else {
            return InteractionResult.PASS;
         }
      } else {
         if (!level.isClientSide) {
            if (player != null && !djtableblockentity.lock().canUse(player)) {
               message(player, Component.translatable("dj_nightclub.cable.locked"), ChatFormatting.RED);
            } else {
               setLink(itemstack, blockpos, level.dimension().location());
               level.playSound((Player)null, blockpos, SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 0.8F, 1.6F);
               if (player != null) {
                  message(player, Component.translatable("dj_nightclub.cable.table", new Object[]{blockpos.getX(), blockpos.getY(), blockpos.getZ()}), ChatFormatting.AQUA);
               }
            }
         }

         return InteractionResult.sidedSuccess(level.isClientSide);
      }
   }

   public static void disconnect(Level level, Player player, SpeakerBlockEntity speaker) {
      if (speaker.table() == null) {
         message(player, Component.translatable("dj_nightclub.cable.not_connected"), ChatFormatting.GRAY);
      } else {
         speaker.setTable((BlockPos)null);
         level.playSound((Player)null, speaker.getBlockPos(), SoundEvents.CHAIN_BREAK, SoundSource.PLAYERS, 0.8F, 1.4F);
         message(player, Component.translatable("dj_nightclub.cable.disconnected"), ChatFormatting.GRAY);
      }
   }

   public static boolean connect(Level level, Player player, ItemStack stack, SpeakerBlockEntity speaker) {
      BlockPos blockpos = speaker.getBlockPos();
      Optional<AudioCableItem.Link> optional = link(stack);
      if (optional.isPresent() && optional.get().pos().equals(speaker.table())) {
         speaker.setTable((BlockPos)null);
         level.playSound((Player)null, blockpos, SoundEvents.CHAIN_BREAK, SoundSource.PLAYERS, 0.8F, 1.4F);
         message(player, Component.translatable("dj_nightclub.cable.disconnected"), ChatFormatting.GRAY);
         return false;
      } else if (!optional.isEmpty() && optional.get().dimension().equals(level.dimension().location())) {
         BlockPos blockpos1 = optional.get().pos();
         if (!(level.getBlockEntity(blockpos1) instanceof DJTableBlockEntity)) {
            clearLink(stack);
            message(player, Component.translatable("dj_nightclub.cable.table_gone"), ChatFormatting.RED);
            return false;
         } else if (SubLevels.distSq(level, blockpos, blockpos1) > 2304.0D) {
            message(player, Component.translatable("dj_nightclub.cable.too_far", new Object[]{48}), ChatFormatting.RED);
            return false;
         } else {
            speaker.setTable(blockpos1);
            level.playSound((Player)null, blockpos, SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 0.8F, 1.2F);
            message(player, Component.translatable("dj_nightclub.cable.connected"), ChatFormatting.AQUA);
            return true;
         }
      } else {
         message(player, Component.translatable("dj_nightclub.cable.no_table"), ChatFormatting.RED);
         return false;
      }
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack itemstack = player.getItemInHand(hand);
      if (player.isShiftKeyDown() && link(itemstack).isPresent()) {
         if (!level.isClientSide) {
            clearLink(itemstack);
            message(player, Component.translatable("dj_nightclub.cable.cleared"), ChatFormatting.GRAY);
         }

         return InteractionResultHolder.sidedSuccess(itemstack, level.isClientSide);
      } else {
         return InteractionResultHolder.pass(itemstack);
      }
   }

   private static void message(Player player, Component text, ChatFormatting color) {
      player.displayClientMessage(text.copy().withStyle(color), true);
   }

   public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
      link(stack).ifPresentOrElse((l) -> {
         tooltip.add(Component.translatable("dj_nightclub.cable.tooltip_linked", new Object[]{l.pos().getX(), l.pos().getY(), l.pos().getZ()}).withStyle(ChatFormatting.AQUA));
      }, () -> {
         tooltip.add(Component.translatable("dj_nightclub.cable.tooltip").withStyle(ChatFormatting.GRAY));
      });
   }

   public static record Link(BlockPos pos, ResourceLocation dimension) {
   }
}
