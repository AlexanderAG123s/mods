package com.sammwy.retrocraftcinebloco.network;

import com.sammwy.retrocraftcinebloco.crypto.CryptoEngine;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Client -> Server packet for all PeraTrade, HashNet Rigs, R&D Research,
 * Validator Staking, and VIP Vault actions.
 */
public class CryptoActionPacket {

    public enum Action {
        REQUEST_SYNC,
        BUY_ASSET,
        SELL_ASSET,
        CLAIM_MINED_TO_WALLET,
        CLAIM_MINED_TO_BANK,
        TOGGLE_RACK_OVERCLOCK,
        REPAIR_RACK,
        START_RESEARCH,
        STAKE_PERA,
        UNSTAKE_PERA,
        CLAIM_STAKE_REWARDS,
        BUY_VIP_OFFER,
        OPEN_FUTURES,
        CLOSE_FUTURES
    }

    private final Action action;
    private final String payload;
    private final double amount;

    public CryptoActionPacket(Action action, String payload, double amount) {
        this.action = action;
        this.payload = payload != null ? payload : "";
        this.amount = amount;
    }

    public static CryptoActionPacket requestSync() {
        return new CryptoActionPacket(Action.REQUEST_SYNC, "", 0.0);
    }

    public static CryptoActionPacket buy(String symbol, double usdAmount) {
        return new CryptoActionPacket(Action.BUY_ASSET, symbol, usdAmount);
    }

    public static CryptoActionPacket sell(String symbol, double fraction) {
        return new CryptoActionPacket(Action.SELL_ASSET, symbol, fraction);
    }

    public static CryptoActionPacket claimMined(boolean liquidateToBank) {
        return new CryptoActionPacket(
                liquidateToBank ? Action.CLAIM_MINED_TO_BANK : Action.CLAIM_MINED_TO_WALLET,
                "ALL",
                0.0
        );
    }

    public static CryptoActionPacket toggleOverclock(String serializedRigKey) {
        return new CryptoActionPacket(Action.TOGGLE_RACK_OVERCLOCK, serializedRigKey, 0.0);
    }

    public static CryptoActionPacket repairRack(String serializedRigKey) {
        return new CryptoActionPacket(Action.REPAIR_RACK, serializedRigKey, 0.0);
    }

    public static CryptoActionPacket startResearch(String branchName) {
        return new CryptoActionPacket(Action.START_RESEARCH, branchName, 0.0);
    }

    public static CryptoActionPacket stakePera(double amount) {
        return new CryptoActionPacket(Action.STAKE_PERA, "PERA", amount);
    }

    public static CryptoActionPacket unstakePera(double amount) {
        return new CryptoActionPacket(Action.UNSTAKE_PERA, "PERA", amount);
    }

    public static CryptoActionPacket claimStakeRewards() {
        return new CryptoActionPacket(Action.CLAIM_STAKE_REWARDS, "", 0.0);
    }

    public static CryptoActionPacket buyVipOffer(String offerId) {
        return new CryptoActionPacket(Action.BUY_VIP_OFFER, offerId, 0.0);
    }

    public static CryptoActionPacket openFutures(String symbol, boolean isLong, int leverage, double marginUsd) {
        String encoded = symbol + "|" + (isLong ? "L" : "S") + "|" + leverage;
        return new CryptoActionPacket(Action.OPEN_FUTURES, encoded, marginUsd);
    }

    public static CryptoActionPacket closeFutures(String positionId) {
        return new CryptoActionPacket(Action.CLOSE_FUTURES, positionId, 0.0);
    }

    public static void encode(CryptoActionPacket msg, FriendlyByteBuf buf) {
        buf.writeByte(msg.action.ordinal());
        buf.writeUtf(msg.payload, 96);
        buf.writeDouble(msg.amount);
    }

    public static CryptoActionPacket decode(FriendlyByteBuf buf) {
        int ord = buf.readByte();
        Action[] vals = Action.values();
        Action act = (ord >= 0 && ord < vals.length) ? vals[ord] : Action.REQUEST_SYNC;
        String payload = buf.readUtf(96);
        double amt = buf.readDouble();
        return new CryptoActionPacket(act, payload, amt);
    }

    public static void handle(CryptoActionPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sender = ctx.get().getSender();
            if (sender == null) return;
            CryptoEngine engine = CryptoEngine.get();
            switch (msg.action) {
                case REQUEST_SYNC -> engine.syncToPlayer(sender);
                case BUY_ASSET -> engine.buyAsset(sender, msg.payload, msg.amount);
                case SELL_ASSET -> engine.sellAsset(sender, msg.payload, msg.amount);
                case CLAIM_MINED_TO_WALLET -> engine.claimMinedPera(sender, false);
                case CLAIM_MINED_TO_BANK -> engine.claimMinedPera(sender, true);
                case TOGGLE_RACK_OVERCLOCK -> engine.toggleRackOverclock(sender, msg.payload);
                case REPAIR_RACK -> engine.repairRack(sender, msg.payload);
                case START_RESEARCH -> engine.startResearch(sender, msg.payload);
                case STAKE_PERA -> engine.stakePera(sender, msg.amount);
                case UNSTAKE_PERA -> engine.unstakePera(sender, msg.amount);
                case CLAIM_STAKE_REWARDS -> engine.claimStakeRewards(sender);
                case BUY_VIP_OFFER -> engine.purchaseVipOffer(sender, msg.payload);
                case OPEN_FUTURES -> {
                    String[] parts = msg.payload.split("\\|");
                    if (parts.length == 3) {
                        try {
                            boolean isLong = "L".equals(parts[1]);
                            int lev = Integer.parseInt(parts[2]);
                            engine.openFutures(sender, parts[0], isLong, lev, msg.amount);
                        } catch (NumberFormatException ignored) {}
                    }
                }
                case CLOSE_FUTURES -> engine.closeFutures(sender, msg.payload);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
