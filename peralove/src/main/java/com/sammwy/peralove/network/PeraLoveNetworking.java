package com.sammwy.peralove.network;

import com.sammwy.peralove.PeraLoveMod;
import com.sammwy.peralove.social.SyncSocialStatsPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

public final class PeraLoveNetworking {

    private static final String PROTOCOL_VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(PeraLoveMod.MOD_ID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    private static int packetId = 0;

    private PeraLoveNetworking() {}

    public static void register() {
        CHANNEL.registerMessage(
                packetId++,
                SyncProfilesPacket.class,
                SyncProfilesPacket::encode,
                SyncProfilesPacket::decode,
                SyncProfilesPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT)
        );

        CHANNEL.registerMessage(
                packetId++,
                MatchActionPacket.class,
                MatchActionPacket::encode,
                MatchActionPacket::decode,
                MatchActionPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER)
        );

        CHANNEL.registerMessage(
                packetId++,
                LlmChatPacket.class,
                LlmChatPacket::encode,
                LlmChatPacket::decode,
                LlmChatPacket::handle,
                Optional.empty()
        );

        CHANNEL.registerMessage(
                packetId++,
                FamilyActionPacket.class,
                FamilyActionPacket::encode,
                FamilyActionPacket::decode,
                FamilyActionPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER)
        );

        CHANNEL.registerMessage(
                packetId++,
                SyncSocialStatsPacket.class,
                SyncSocialStatsPacket::encode,
                SyncSocialStatsPacket::decode,
                SyncSocialStatsPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT)
        );
    }

    public static void sendToPlayer(Object msg, ServerPlayer player) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), msg);
    }

    public static void sendToServer(Object msg) {
        CHANNEL.sendToServer(msg);
    }
}

