package com.sammwy.peralove.network;

import com.sammwy.peralove.relationship.RelationshipManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class MatchActionPacket {

    public enum Type {
        SWIPE_RIGHT,
        SWIPE_LEFT,
        SUPER_LIKE,
        PROPOSE_MARRIAGE,
        REQUEST_SYNC
    }

    private final Type type;
    private final String npcId;

    public MatchActionPacket(Type type, String npcId) {
        this.type = type != null ? type : Type.REQUEST_SYNC;
        this.npcId = npcId != null ? npcId : "";
    }

    public static MatchActionPacket swipeRight(String npcId) {
        return new MatchActionPacket(Type.SWIPE_RIGHT, npcId);
    }

    public static MatchActionPacket swipeLeft(String npcId) {
        return new MatchActionPacket(Type.SWIPE_LEFT, npcId);
    }

    public static MatchActionPacket superLike(String npcId) {
        return new MatchActionPacket(Type.SUPER_LIKE, npcId);
    }

    public static MatchActionPacket propose(String npcId) {
        return new MatchActionPacket(Type.PROPOSE_MARRIAGE, npcId);
    }

    public static MatchActionPacket requestSync() {
        return new MatchActionPacket(Type.REQUEST_SYNC, "");
    }

    public static void encode(MatchActionPacket msg, FriendlyByteBuf buf) {
        buf.writeEnum(msg.type);
        buf.writeUtf(msg.npcId);
    }

    public static MatchActionPacket decode(FriendlyByteBuf buf) {
        Type type = buf.readEnum(Type.class);
        String npcId = buf.readUtf();
        return new MatchActionPacket(type, npcId);
    }

    public static void handle(MatchActionPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;

            RelationshipManager rm = RelationshipManager.get();

            switch (msg.type) {
                case SWIPE_RIGHT -> rm.swipeRight(player, msg.npcId);
                case SWIPE_LEFT -> rm.swipeLeft(player, msg.npcId);
                case SUPER_LIKE -> rm.superLike(player, msg.npcId);
                case PROPOSE_MARRIAGE -> rm.proposeMarriage(player, msg.npcId);
                case REQUEST_SYNC -> rm.syncToPlayer(player);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}

