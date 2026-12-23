package com.sammwy.retrocraftcinebloco.tournament;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Server -> Client packet synchronizing whether the player has access to the EVO Admin app.
 */
public class SyncEvoPermissionsPacket {

    private final boolean hasAdminApp;

    public SyncEvoPermissionsPacket(boolean hasAdminApp) {
        this.hasAdminApp = hasAdminApp;
    }

    public static void encode(SyncEvoPermissionsPacket msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.hasAdminApp);
    }

    public static SyncEvoPermissionsPacket decode(FriendlyByteBuf buf) {
        return new SyncEvoPermissionsPacket(buf.readBoolean());
    }

    public static void handle(SyncEvoPermissionsPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(
                net.minecraftforge.api.distmarker.Dist.CLIENT,
                () -> () -> EvoClientPermissions.setAdminApp(msg.hasAdminApp)
        ));
        ctx.setPacketHandled(true);
    }
}

