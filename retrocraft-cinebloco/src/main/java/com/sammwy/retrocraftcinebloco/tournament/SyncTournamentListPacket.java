package com.sammwy.retrocraftcinebloco.tournament;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Server -> Client packet syncing all active EVO Tournaments.
 */
public class SyncTournamentListPacket {

    private final List<EvoTournament> tournaments;

    public SyncTournamentListPacket(List<EvoTournament> tournaments) {
        this.tournaments = tournaments != null ? tournaments : new ArrayList<>();
    }

    public static void encode(SyncTournamentListPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.tournaments.size());
        for (EvoTournament t : msg.tournaments) {
            t.writeToBuf(buf);
        }
    }

    public static SyncTournamentListPacket decode(FriendlyByteBuf buf) {
        int count = buf.readVarInt();
        List<EvoTournament> list = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            list.add(EvoTournament.readFromBuf(buf));
        }
        return new SyncTournamentListPacket(list);
    }

    public static void handle(SyncTournamentListPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            TournamentRegistry.setClientTournaments(msg.tournaments);
        });
        ctx.setPacketHandled(true);
    }
}

