package com.djnightclub;

import com.djnightclub.command.DJNightclubCommands;
import com.djnightclub.config.DJNightclubConfig;
import com.djnightclub.dj.VideoWaveStore;
import com.djnightclub.network.AudioRangePacket;
import com.djnightclub.network.ModNetwork;
import com.djnightclub.network.RateLimiter;
import com.djnightclub.share.ShareServer;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class ServerHooks {
   private ServerHooks() {
   }

   public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
      DJNightclubCommands.register(dispatcher);
   }

   public static void onServerTick(MinecraftServer server) {
      ShareServer.onServerTick(server);
   }

   public static void onServerStopping(MinecraftServer server) {
      VideoWaveStore.save();
   }

   public static void onPlayerLogin(ServerPlayer player) {
      DJNightclubCommands.onLogin(player);
      ModNetwork.sendToPlayer(player, new AudioRangePacket(DJNightclubConfig.TABLE_AUDIO_DISTANCE.get(), DJNightclubConfig.SPEAKER_AUDIO_DISTANCE.get(), DJNightclubConfig.MAX_AUDIBLE_TABLES.get()));
   }

   public static void onPlayerLogout(ServerPlayer player) {
      RateLimiter.onLogout(player.getUUID());
      ShareServer.onLogout(player.getUUID());
   }
}
