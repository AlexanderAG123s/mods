package com.sammwy.peralove.social;

import com.sammwy.peralove.client.PeraLoveClientCache;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SyncSocialStatsPacket {

    private final PlayerSocialStats stats;

    public SyncSocialStatsPacket(PlayerSocialStats stats) {
        this.stats = stats != null ? stats : new PlayerSocialStats();
    }

    public static void encode(SyncSocialStatsPacket msg, FriendlyByteBuf buf) {
        msg.stats.encode(buf);
    }

    public static SyncSocialStatsPacket decode(FriendlyByteBuf buf) {
        return new SyncSocialStatsPacket(PlayerSocialStats.decode(buf));
    }

    public static void handle(SyncSocialStatsPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            PeraLoveClientCache.setMyStats(msg.stats);
        });
        ctx.get().setPacketHandled(true);
    }
}

