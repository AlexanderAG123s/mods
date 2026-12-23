package com.sammwy.retrocraftcinebloco.tournament;

import com.sammwy.retrocraftcinebloco.network.BridgeNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Client-to-server request for fresh tournament stats and leaderboard.
 */
public class RequestPlayerStatsPacket {

    private final String playerName;

    public RequestPlayerStatsPacket(String playerName) {
        this.playerName = playerName != null ? playerName : "Player";
    }

    public static void encode(RequestPlayerStatsPacket msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.playerName, 64);
    }

    public static RequestPlayerStatsPacket decode(FriendlyByteBuf buf) {
        return new RequestPlayerStatsPacket(buf.readUtf(64));
    }

    public static void handle(RequestPlayerStatsPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer sender = ctx.getSender();
            if (sender == null) return;
            TournamentStatsManager mgr = TournamentStatsManager.get();
            TournamentPlayerStats stats = mgr.getOrCreateStats(msg.playerName);
            BridgeNetworking.sendToPlayer(new SyncPlayerStatsPacket(stats, mgr.getLeaderboard()), sender);
        });
        ctx.setPacketHandled(true);
    }
}

