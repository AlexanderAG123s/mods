package com.djnightclub.command;

import com.djnightclub.DJNightclub;
import com.djnightclub.dj.VideoWaveStore;
import com.djnightclub.item.LightRemoteItem;
import com.djnightclub.registry.ModItems;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.Set;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.ItemLike;

public final class DJNightclubCommands {
   private static BlockPos autodemoCenter;

   private DJNightclubCommands() {
   }

   public static void register(CommandDispatcher<CommandSourceStack> d) {
      d.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("dj-nightclub").then(((LiteralArgumentBuilder)Commands.literal("demo").requires((src) -> {
         return src.hasPermission(2);
      })).executes((ctx) -> {
         ServerPlayer serverplayer = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
         BlockPos blockpos = serverplayer.blockPosition().offset(0, 0, -9);
         DemoStage.build(serverplayer.serverLevel(), blockpos);
         DemoStage.placePlayer(serverplayer, serverplayer.serverLevel(), blockpos);
         ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> {
            return Component.translatable("dj_nightclub.command.demo_built");
         }, true);
         return 1;
      }))).then(((LiteralArgumentBuilder)Commands.literal("clear-video-waves").requires((src) -> {
         return src.hasPermission(2);
      })).executes((ctx) -> {
         int i = VideoWaveStore.clear(((CommandSourceStack)ctx.getSource()).getServer());
         ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> {
            return Component.translatable("dj_nightclub.command.video_waves_cleared", new Object[]{i});
         }, true);
         return i;
      })));
   }

   public static void onLogin(ServerPlayer player) {
      if (Boolean.getBoolean("dj_nightclub.autodemo")) {
         if (autodemoCenter != null) {
            player.teleportTo(player.serverLevel(), (double)autodemoCenter.getX() + 2.5D, (double)autodemoCenter.getY(), (double)autodemoCenter.getZ() + 2.5D, Set.of(), 160.0F, 10.0F);
         } else {
            if (player.getServer() != null && player.getServer().isSingleplayer()) {
               BlockPos blockpos = new BlockPos(player.blockPosition().getX(), 120, player.blockPosition().getZ());
               DemoStage.build(player.serverLevel(), blockpos);
               DemoStage.placePlayer(player, player.serverLevel(), blockpos);
               autodemoCenter = blockpos;
               ItemStack itemstack = new ItemStack((ItemLike)ModItems.LIGHT_REMOTE.get());
               LightRemoteItem.setLink(itemstack, blockpos.offset(2, 0, -4), player.level().dimension().location());
               player.getInventory().setItem(1, itemstack);
               player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack((ItemLike)ModItems.RGB_TORCH.get()));
               ((GameRules.BooleanValue)player.getServer().getGameRules().getRule(GameRules.RULE_DAYLIGHT)).set(false, player.getServer());
               DJNightclub.LOGGER.info("[autodemo] Sala de demostraci\u00f3n construida en {}", blockpos);
            }

         }
      }
   }
}
