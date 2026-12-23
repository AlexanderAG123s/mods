package com.sammwy.peraupdater.network;

import com.sammwy.peraupdater.client.UpdaterClientEvents;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Sent from server to client on join or when an admin runs /peraupdate push.
 */
public class UpdatePushPacket {

    private final String manifestUrl;
    private final boolean forceOpenScreen;

    public UpdatePushPacket(String manifestUrl, boolean forceOpenScreen) {
        this.manifestUrl = manifestUrl != null ? manifestUrl : "";
        this.forceOpenScreen = forceOpenScreen;
    }

    public static void encode(UpdatePushPacket msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.manifestUrl, 512);
        buf.writeBoolean(msg.forceOpenScreen);
    }

    public static UpdatePushPacket decode(FriendlyByteBuf buf) {
        String url = buf.readUtf(512);
        boolean force = buf.readBoolean();
        return new UpdatePushPacket(url, force);
    }

    public static void handle(UpdatePushPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                UpdaterClientEvents.handleServerPush(msg.manifestUrl, msg.forceOpenScreen)
        ));
        ctx.get().setPacketHandled(true);
    }
}
