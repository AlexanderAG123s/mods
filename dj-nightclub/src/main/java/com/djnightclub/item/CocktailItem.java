package com.djnightclub.item;

import com.djnightclub.cocktail.Cocktail;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public class CocktailItem extends Item {
   private final Cocktail cocktail;

   public CocktailItem(Cocktail cocktail, Item.Properties props) {
      super(props);
      this.cocktail = cocktail;
   }

   public Cocktail cocktail() {
      return this.cocktail;
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      return ItemUtils.startUsingInstantly(level, player, hand);
   }

   public UseAnim getUseAnimation(ItemStack stack) {
      return UseAnim.DRINK;
   }

   public int getUseDuration(ItemStack stack) {
      return 32;
   }

   public SoundEvent getDrinkingSound() {
      return SoundEvents.GENERIC_DRINK;
   }

   public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
      if (entity instanceof ServerPlayer serverplayer) {
         this.cocktail.drink(serverplayer);
         serverplayer.awardStat(Stats.ITEM_USED.get(this));
      }

      if (entity instanceof Player player) {
         if (player.getAbilities().instabuild) {
            return stack;
         }
      }

      stack.shrink(1);
      if (stack.isEmpty()) {
         return new ItemStack(Items.GLASS_BOTTLE);
      } else {
         if (entity instanceof Player player1) {
            if (!player1.getInventory().add(new ItemStack(Items.GLASS_BOTTLE))) {
               player1.drop(new ItemStack(Items.GLASS_BOTTLE), false);
            }
         }

         return stack;
      }
   }

   public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
      tooltip.add(Component.translatable("item.dj_nightclub." + this.cocktail.id() + ".desc").withStyle(ChatFormatting.GRAY));
   }
}
