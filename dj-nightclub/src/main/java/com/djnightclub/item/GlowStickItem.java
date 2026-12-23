package com.djnightclub.item;

import com.djnightclub.client.GlowSticks;
import com.djnightclub.util.Sides;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class GlowStickItem extends Item {
   public static final int MAX_COLORS = 4;
   public static final int MODE_FIXED = 0;
   public static final int MODE_CYCLE = 1;
   public static final int MODE_MUSIC = 2;
   public static final int MODE_RANDOM = 3;
   public static final int MODE_RAINBOW = 4;
   public static final int MODE_RANDOM_MUSIC = 5;
   public static final int MODES = 6;
   public static final int DEFAULT_COLOR = 16722120;
   private final Multimap<Attribute, AttributeModifier> defaultModifiers;

   public GlowStickItem(Item.Properties props) {
      super(props.stacksTo(1));
      ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
      builder.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier", 1.0D, Operation.ADDITION));
      this.defaultModifiers = builder.build();
   }

   @Override
   public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
      return slot == EquipmentSlot.MAINHAND ? this.defaultModifiers : super.getDefaultAttributeModifiers(slot);
   }

   public static int validCount(int n) {
      return n <= 1 ? 1 : (n == 2 ? 2 : 4);
   }

   public static GlowStickItem.Settings settings(ItemStack stack) {
      CompoundTag root = stack.getTag();
      CompoundTag compoundtag = root != null ? root.getCompound("GlowStick") : new CompoundTag();
      int[] aint = compoundtag.getIntArray("Colors");
      if (aint.length == 0) {
         aint = new int[]{16722120};
      }

      if (aint.length != validCount(aint.length)) {
         int[] aint1 = new int[validCount(aint.length)];

         for(int i = 0; i < aint1.length; ++i) {
            aint1[i] = aint[i % aint.length];
         }

         aint = aint1;
      }

      for(int j = 0; j < aint.length; ++j) {
         aint[j] &= 16777215;
      }

      int k = Math.max(0, Math.min(5, compoundtag.getInt("Mode")));
      return new GlowStickItem.Settings(aint, k);
   }

   public static void apply(ItemStack stack, int[] colors, int mode) {
      CompoundTag compoundtag = stack.getOrCreateTag();
      CompoundTag compoundtag1 = new CompoundTag();
      int i = validCount(colors.length);
      int[] aint = new int[i];

      for(int j = 0; j < i; ++j) {
         aint[j] = j < colors.length ? colors[j] & 16777215 : 16722120;
      }

      compoundtag1.putIntArray("Colors", aint);
      compoundtag1.putInt("Mode", Math.max(0, Math.min(5, mode)));
      compoundtag.put("GlowStick", compoundtag1);
   }

   public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
      return !player.isCreative();
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack itemstack = player.getItemInHand(hand);
      if (level.isClientSide) {
         Sides.runOnClient(() -> {
            return () -> {
               GlowSticks.onUse(hand);
            };
         });
      }

      return InteractionResultHolder.sidedSuccess(itemstack, level.isClientSide);
   }

   public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
      GlowStickItem.Settings glowstickitem$settings = settings(stack);
      tooltip.add(Component.translatable("dj_nightclub.glow_stick.mode." + glowstickitem$settings.mode()).withStyle(ChatFormatting.GRAY));
      tooltip.add(Component.translatable("dj_nightclub.glow_stick.hint").withStyle(ChatFormatting.DARK_GRAY));
   }

   public static record Settings(int[] colors, int mode) {
   }
}
