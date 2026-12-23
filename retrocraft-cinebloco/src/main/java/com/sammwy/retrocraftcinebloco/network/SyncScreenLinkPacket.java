package com.sammwy.retrocraftcinebloco.network;

import com.sammwy.retrocraftcinebloco.client.gui.CineBlocoScreenConfigGui;
import com.sammwy.retrocraftcinebloco.link.CineBlocoLinkManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SyncScreenLinkPacket {

    private final BlockPos masterPos;
    private final CineBlocoLinkManager.ScreenLinkConfig config;
    private final boolean openGui;

    public SyncScreenLinkPacket(BlockPos masterPos, CineBlocoLinkManager.ScreenLinkConfig config, boolean openGui) {
        this.masterPos = masterPos;
        this.config = config;
        this.openGui = openGui;
    }

    public static void encode(SyncScreenLinkPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.masterPos);
        msg.config.writeToBuf(buf);
        buf.writeBoolean(msg.openGui);
    }

    public static SyncScreenLinkPacket decode(FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        CineBlocoLinkManager.ScreenLinkConfig cfg = CineBlocoLinkManager.ScreenLinkConfig.readFromBuf(buf);
        boolean open = buf.readBoolean();
        return new SyncScreenLinkPacket(pos, cfg, open);
    }

    public static void handle(SyncScreenLinkPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            CineBlocoLinkManager.setClientConfig(msg.masterPos, msg.config);
            if (msg.openGui) {
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> CineBlocoScreenConfigGui.openOnClient(msg.masterPos));
            }
        });
        ctx.setPacketHandled(true);
    }
}

