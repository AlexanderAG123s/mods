package com.sammwy.retrocraftcinebloco.network;

import com.sammwy.retrocraftcinebloco.shop.ShopManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class ShopActionPacket {

    public enum Action {
        SELL_TO_NPC,
        BUY_FROM_NPC,
        CREATE_LISTING,
        BUY_LISTING,
        CANCEL_LISTING,
        REQUEST_SYNC
    }

    private final Action action;
    private final String targetId;
    private final int inventorySlot;
    private final double price;

    public ShopActionPacket(Action action, String targetId, int inventorySlot, double price) {
        this.action = action;
        this.targetId = targetId != null ? targetId : "";
        this.inventorySlot = inventorySlot;
        this.price = price;
    }

    public static ShopActionPacket sellToNpc(String wholesaleId) {
        return new ShopActionPacket(Action.SELL_TO_NPC, wholesaleId, 0, 0.0);
    }

    public static ShopActionPacket buyFromNpc(String itemId) {
        return new ShopActionPacket(Action.BUY_FROM_NPC, itemId, 0, 0.0);
    }

    public static ShopActionPacket createListing(int slot, double price) {
        return new ShopActionPacket(Action.CREATE_LISTING, "", slot, price);
    }

    public static ShopActionPacket buyListing(String listingId) {
        return new ShopActionPacket(Action.BUY_LISTING, listingId, 0, 0.0);
    }

    public static ShopActionPacket cancelListing(String listingId) {
        return new ShopActionPacket(Action.CANCEL_LISTING, listingId, 0, 0.0);
    }

    public static ShopActionPacket requestSync() {
        return new ShopActionPacket(Action.REQUEST_SYNC, "", 0, 0.0);
    }

    public static void encode(ShopActionPacket msg, FriendlyByteBuf buf) {
        buf.writeEnum(msg.action);
        buf.writeUtf(msg.targetId);
        buf.writeInt(msg.inventorySlot);
        buf.writeDouble(msg.price);
    }

    public static ShopActionPacket decode(FriendlyByteBuf buf) {
        Action a = buf.readEnum(Action.class);
        String tid = buf.readUtf();
        int slot = buf.readInt();
        double p = buf.readDouble();
        return new ShopActionPacket(a, tid, slot, p);
    }

    public static void handle(ShopActionPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;

            ShopManager sm = ShopManager.get();
            switch (msg.action) {
                case SELL_TO_NPC -> sm.sellToNpc(player, msg.targetId);
                case BUY_FROM_NPC -> sm.buyFromNpc(player, msg.targetId);
                case CREATE_LISTING -> sm.createListing(player, msg.inventorySlot, msg.price);
                case BUY_LISTING -> sm.buyListing(player, msg.targetId);
                case CANCEL_LISTING -> sm.cancelListing(player, msg.targetId);
                case REQUEST_SYNC -> {}
            }

            // Sync updated shop state & real bank balance back to player
            BridgeNetworking.sendToPlayer(SyncShopPacket.createFor(player), player);
        });
        ctx.get().setPacketHandled(true);
    }
}
