package com.djnightclub.item;

import com.djnightclub.advancement.ModAdvancements;
import com.djnightclub.client.ClientScreens;
import com.djnightclub.util.Sides;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class GuideBookItem extends Item {
   public GuideBookItem(Item.Properties props) {
      super(props);
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      if (level.isClientSide) {
         Sides.runOnClient(() -> {
            return () -> {
               ClientScreens.openGuide();
            };
         });
      } else if (player instanceof ServerPlayer) {
         ServerPlayer serverplayer = (ServerPlayer)player;
         ModAdvancements.award(serverplayer, "dj_academy");
      }

      return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
   }
}
