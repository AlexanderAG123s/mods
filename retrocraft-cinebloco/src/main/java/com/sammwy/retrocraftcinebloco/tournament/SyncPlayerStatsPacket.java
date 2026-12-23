package com.sammwy.retrocraftcinebloco.tournament;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Server-to-client packet to synchronize tournament competitor stats and server leaderboard.
 */
public class SyncPlayerStatsPacket {

    private final TournamentPlayerStats myStats;
    private final List<TournamentPlayerStats> leaderboard;

    public SyncPlayerStatsPacket(TournamentPlayerStats myStats, List<TournamentPlayerStats> leaderboard) {
        this.myStats = myStats;
        this.leaderboard = leaderboard != null ? leaderboard : new ArrayList<>();
    }

    public static void encode(SyncPlayerStatsPacket msg, FriendlyByteBuf buf) {
        msg.myStats.writeToBuf(buf);
        buf.writeVarInt(msg.leaderboard.size());
        for (TournamentPlayerStats s : msg.leaderboard) {
            s.writeToBuf(buf);
        }
    }

    public static SyncPlayerStatsPacket decode(FriendlyByteBuf buf) {
        TournamentPlayerStats my = TournamentPlayerStats.readFromBuf(buf);
        int lCount = buf.readVarInt();
        List<TournamentPlayerStats> lead = new ArrayList<>(lCount);
        for (int i = 0; i < lCount; i++) {
            lead.add(TournamentPlayerStats.readFromBuf(buf));
        }
        return new SyncPlayerStatsPacket(my, lead);
    }

    public static void handle(SyncPlayerStatsPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            // Update client-side stats in TournamentStatsManager
            TournamentStatsManager mgr = TournamentStatsManager.get();
            mgr.getOrCreateStats(msg.myStats.playerName);
            for (TournamentPlayerStats s : msg.leaderboard) {
                mgr.getOrCreateStats(s.playerName);
            }
        });
        ctx.setPacketHandled(true);
    }
}

