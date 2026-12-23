package com.sammwy.retrocraftcinebloco.network;

import com.sammwy.retrocraftcinebloco.RetrocraftCineBlocoMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.BlockPos;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

public final class BridgeNetworking {

    private static final String PROTOCOL_VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(RetrocraftCineBlocoMod.MOD_ID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    private static int packetId = 0;

    private BridgeNetworking() {}

    public static void register() {
        CHANNEL.registerMessage(
                packetId++,
                SyncScreenLinkPacket.class,
                SyncScreenLinkPacket::encode,
                SyncScreenLinkPacket::decode,
                SyncScreenLinkPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT)
        );

        CHANNEL.registerMessage(
                packetId++,
                ConfigureScreenPacket.class,
                ConfigureScreenPacket::encode,
                ConfigureScreenPacket::decode,
                ConfigureScreenPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER)
        );

        CHANNEL.registerMessage(
                packetId++,
                SocialActionPacket.class,
                SocialActionPacket::encode,
                SocialActionPacket::decode,
                SocialActionPacket::handle,
                Optional.empty()
        );

        CHANNEL.registerMessage(
                packetId++,
                com.sammwy.retrocraftcinebloco.tournament.SyncPlayerStatsPacket.class,
                com.sammwy.retrocraftcinebloco.tournament.SyncPlayerStatsPacket::encode,
                com.sammwy.retrocraftcinebloco.tournament.SyncPlayerStatsPacket::decode,
                com.sammwy.retrocraftcinebloco.tournament.SyncPlayerStatsPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT)
        );

        CHANNEL.registerMessage(
                packetId++,
                com.sammwy.retrocraftcinebloco.tournament.RequestPlayerStatsPacket.class,
                com.sammwy.retrocraftcinebloco.tournament.RequestPlayerStatsPacket::encode,
                com.sammwy.retrocraftcinebloco.tournament.RequestPlayerStatsPacket::decode,
                com.sammwy.retrocraftcinebloco.tournament.RequestPlayerStatsPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER)
        );

        CHANNEL.registerMessage(
                packetId++,
                com.sammwy.retrocraftcinebloco.tournament.SyncTournamentListPacket.class,
                com.sammwy.retrocraftcinebloco.tournament.SyncTournamentListPacket::encode,
                com.sammwy.retrocraftcinebloco.tournament.SyncTournamentListPacket::decode,
                com.sammwy.retrocraftcinebloco.tournament.SyncTournamentListPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT)
        );

        CHANNEL.registerMessage(
                packetId++,
                com.sammwy.retrocraftcinebloco.tournament.TournamentActionPacket.class,
                com.sammwy.retrocraftcinebloco.tournament.TournamentActionPacket::encode,
                com.sammwy.retrocraftcinebloco.tournament.TournamentActionPacket::decode,
                com.sammwy.retrocraftcinebloco.tournament.TournamentActionPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER)
        );

        CHANNEL.registerMessage(
                packetId++,
                com.sammwy.retrocraftcinebloco.tournament.SyncEvoPermissionsPacket.class,
                com.sammwy.retrocraftcinebloco.tournament.SyncEvoPermissionsPacket::encode,
                com.sammwy.retrocraftcinebloco.tournament.SyncEvoPermissionsPacket::decode,
                com.sammwy.retrocraftcinebloco.tournament.SyncEvoPermissionsPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT)
        );

        CHANNEL.registerMessage(
                packetId++,
                SendChatMessagePacket.class,
                SendChatMessagePacket::encode,
                SendChatMessagePacket::decode,
                SendChatMessagePacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER)
        );

        CHANNEL.registerMessage(
                packetId++,
                SyncChatListPacket.class,
                SyncChatListPacket::encode,
                SyncChatListPacket::decode,
                SyncChatListPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT)
        );

        CHANNEL.registerMessage(
                packetId++,
                ChatActionPacket.class,
                ChatActionPacket::encode,
                ChatActionPacket::decode,
                ChatActionPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER)
        );

        CHANNEL.registerMessage(
                packetId++,
                ShopActionPacket.class,
                ShopActionPacket::encode,
                ShopActionPacket::decode,
                ShopActionPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER)
        );

        CHANNEL.registerMessage(
                packetId++,
                SyncShopPacket.class,
                SyncShopPacket::encode,
                SyncShopPacket::decode,
                SyncShopPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT)
        );

        CHANNEL.registerMessage(
                packetId++,
                CryptoActionPacket.class,
                CryptoActionPacket::encode,
                CryptoActionPacket::decode,
                CryptoActionPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER)
        );

        CHANNEL.registerMessage(
                packetId++,
                SyncCryptoPacket.class,
                SyncCryptoPacket::encode,
                SyncCryptoPacket::decode,
                SyncCryptoPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT)
        );

        CHANNEL.registerMessage(
                packetId++,
                CallActionPacket.class,
                CallActionPacket::encode,
                CallActionPacket::decode,
                CallActionPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER)
        );

        CHANNEL.registerMessage(
                packetId++,
                SyncCallStatePacket.class,
                SyncCallStatePacket::encode,
                SyncCallStatePacket::decode,
                SyncCallStatePacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT)
        );

        CHANNEL.registerMessage(
                packetId++,
                VideoCallFramePacket.class,
                VideoCallFramePacket::encode,
                VideoCallFramePacket::decode,
                VideoCallFramePacket::handle,
                Optional.empty()
        );
    }

    public static void sendToPlayer(Object msg, ServerPlayer player) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), msg);
    }

    public static void sendToTracking(Object msg, ServerLevel level, BlockPos pos) {
        CHANNEL.send(PacketDistributor.TRACKING_CHUNK.with(() -> level.getChunkAt(pos)), msg);
    }

    public static void sendToServer(Object msg) {
        CHANNEL.sendToServer(msg);
    }
}

