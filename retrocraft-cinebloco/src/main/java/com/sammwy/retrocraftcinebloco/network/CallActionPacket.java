package com.sammwy.retrocraftcinebloco.network;

import com.sammwy.retrocraftcinebloco.call.CallManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

/**
 * Client -> Server actions for PeraPhone Voice & Video Calls.
 */
public class CallActionPacket {

    public enum Action {
        DIAL,
        DIAL_VIDEO,
        ANSWER,
        ANSWER_VIDEO,
        DECLINE,
        HANGUP,
        SET_MUTE,
        SET_SPEAKER,
        SET_VIDEO,
        ADD_PARTICIPANT,
        DTMF_TONE,
        QUICK_MESSAGE,
        REQUEST_SYNC
    }

    private final Action action;
    private final UUID targetOrCallId;
    private final boolean flagA;
    private final boolean flagB;
    private final String text;

    public CallActionPacket(Action action, UUID targetOrCallId, boolean flagA, boolean flagB, String text) {
        this.action = action;
        this.targetOrCallId = targetOrCallId != null ? targetOrCallId : new UUID(0L, 0L);
        this.flagA = flagA;
        this.flagB = flagB;
        this.text = text != null ? text : "";
    }

    public static CallActionPacket dial(UUID targetId, boolean withVideo) {
        return new CallActionPacket(withVideo ? Action.DIAL_VIDEO : Action.DIAL, targetId, withVideo, true, "");
    }

    public static CallActionPacket answer(UUID callId, boolean withVideo) {
        return new CallActionPacket(withVideo ? Action.ANSWER_VIDEO : Action.ANSWER, callId, withVideo, true, "");
    }

    public static CallActionPacket decline(UUID callId, String reason) {
        return new CallActionPacket(Action.DECLINE, callId, false, false, reason);
    }

    public static CallActionPacket hangup() {
        return new CallActionPacket(Action.HANGUP, null, false, false, "");
    }

    public static CallActionPacket setMute(boolean muted) {
        return new CallActionPacket(Action.SET_MUTE, null, muted, false, "");
    }

    public static CallActionPacket setSpeaker(boolean speaker) {
        return new CallActionPacket(Action.SET_SPEAKER, null, speaker, false, "");
    }

    public static CallActionPacket setVideo(boolean enabled, boolean frontCamera) {
        return new CallActionPacket(Action.SET_VIDEO, null, enabled, frontCamera, "");
    }

    public static CallActionPacket addParticipant(UUID targetId) {
        return new CallActionPacket(Action.ADD_PARTICIPANT, targetId, false, false, "");
    }

    public static CallActionPacket dtmfTone(String digit) {
        return new CallActionPacket(Action.DTMF_TONE, null, false, false, digit);
    }

    public static CallActionPacket quickMessage(UUID targetId, String message, boolean declineCall) {
        return new CallActionPacket(Action.QUICK_MESSAGE, targetId, declineCall, false, message);
    }

    public static CallActionPacket requestSync() {
        return new CallActionPacket(Action.REQUEST_SYNC, null, false, false, "");
    }

    public static void encode(CallActionPacket msg, FriendlyByteBuf buf) {
        buf.writeEnum(msg.action);
        buf.writeUUID(msg.targetOrCallId);
        buf.writeBoolean(msg.flagA);
        buf.writeBoolean(msg.flagB);
        buf.writeUtf(msg.text, 160);
    }

    public static CallActionPacket decode(FriendlyByteBuf buf) {
        Action act = buf.readEnum(Action.class);
        UUID id = buf.readUUID();
        boolean flagA = buf.readBoolean();
        boolean flagB = buf.readBoolean();
        String txt = buf.readUtf(160);
        return new CallActionPacket(act, id, flagA, flagB, txt);
    }

    private static boolean isValidUuid(UUID u) {
        return u != null && (u.getMostSignificantBits() != 0L || u.getLeastSignificantBits() != 0L);
    }

    public static void handle(CallActionPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sender = ctx.get().getSender();
            if (sender == null) return;

            UUID id = isValidUuid(msg.targetOrCallId) ? msg.targetOrCallId : null;
            CallManager mgr = CallManager.get();

            switch (msg.action) {
                case DIAL -> mgr.dial(sender, id, false);
                case DIAL_VIDEO -> mgr.dial(sender, id, true);
                case ANSWER -> mgr.answer(sender, id, false);
                case ANSWER_VIDEO -> mgr.answer(sender, id, true);
                case DECLINE -> mgr.decline(sender, id, msg.text);
                case HANGUP -> mgr.hangup(sender);
                case SET_MUTE -> mgr.setMuted(sender, msg.flagA);
                case SET_SPEAKER -> mgr.setSpeaker(sender, msg.flagA);
                case SET_VIDEO -> mgr.setVideo(sender, msg.flagA, msg.flagB);
                case ADD_PARTICIPANT -> mgr.addParticipant(sender, id);
                case DTMF_TONE -> mgr.sendDtmfTone(sender, msg.text);
                case QUICK_MESSAGE -> mgr.sendQuickMessage(sender, id, msg.text, msg.flagA);
                case REQUEST_SYNC -> mgr.syncToPlayer(sender, "", "");
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
