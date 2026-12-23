package com.djnightclub.forge;

import com.djnightclub.ServerHooks;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "dj_nightclub",
   bus = Bus.FORGE
)
public final class ForgeEvents {
   private ForgeEvents() {
   }

   @SubscribeEvent
   public static void registerCommands(RegisterCommandsEvent event) {
      ServerHooks.registerCommands(event.getDispatcher());
   }

   @SubscribeEvent
   public static void onServerTick(TickEvent.ServerTickEvent event) {
      if (event.phase == TickEvent.Phase.END) {
         ServerHooks.onServerTick(event.getServer());
      }
   }

   @SubscribeEvent
   public static void onServerStopping(ServerStoppingEvent event) {
      ServerHooks.onServerStopping(event.getServer());
   }

   @SubscribeEvent
   public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
      Player player1 = event.getEntity();
      if (player1 instanceof ServerPlayer serverplayer) {
         ServerHooks.onPlayerLogin(serverplayer);
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
      Player player1 = event.getEntity();
      if (player1 instanceof ServerPlayer serverplayer) {
         ServerHooks.onPlayerLogout(serverplayer);
      }
   }
}
