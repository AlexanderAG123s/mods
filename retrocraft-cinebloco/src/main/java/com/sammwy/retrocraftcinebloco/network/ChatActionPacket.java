package com.sammwy.retrocraftcinebloco.network;

import com.sammwy.retrocraftcinebloco.chat.ChatManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class ChatActionPacket {

    public enum Action {
        MARK_READ,
        REQUEST_SYNC,
        CREATE_GROUP,
        ADD_MEMBER,
        LEAVE_GROUP
    }

    private final String conversationId;
    private final Action action;
    private final String payload;

    public ChatActionPacket(String conversationId, Action action, String payload) {
        this.conversationId = conversationId != null ? conversationId : "";
        this.action = action != null ? action : Action.REQUEST_SYNC;
        this.payload = payload != null ? payload : "";
    }

    public ChatActionPacket(String conversationId, Action action) {
        this(conversationId, action, "");
    }

    public static ChatActionPacket markRead(String conversationId) {
        return new ChatActionPacket(conversationId, Action.MARK_READ, "");
    }

    public static ChatActionPacket requestSync() {
        return new ChatActionPacket("", Action.REQUEST_SYNC, "");
    }

    public static ChatActionPacket createGroup(String groupName, List<String> members) {
        String csv = members != null ? String.join(",", members) : "";
        return new ChatActionPacket(groupName, Action.CREATE_GROUP, csv);
    }

    public static ChatActionPacket addMember(String convId, String username) {
        return new ChatActionPacket(convId, Action.ADD_MEMBER, username);
    }

    public static ChatActionPacket leaveGroup(String convId) {
        return new ChatActionPacket(convId, Action.LEAVE_GROUP, "");
    }

    public static void encode(ChatActionPacket msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.conversationId, 64);
        buf.writeEnum(msg.action);
        buf.writeUtf(msg.payload, 256);
    }

    public static ChatActionPacket decode(FriendlyByteBuf buf) {
        String convId = buf.readUtf(64);
        Action action = buf.readEnum(Action.class);
        String payload = buf.readUtf(256);
        return new ChatActionPacket(convId, action, payload);
    }

    public static void handle(ChatActionPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;

            switch (msg.action) {
                case MARK_READ -> ChatManager.get().markRead(player, msg.conversationId);
                case REQUEST_SYNC -> ChatManager.get().syncToPlayer(player);
                case CREATE_GROUP -> {
                    List<String> members = new ArrayList<>();
                    if (!msg.payload.isBlank()) {
                        for (String part : msg.payload.split(",")) {
                            String trimmed = part.trim();
                            if (!trimmed.isEmpty()) members.add(trimmed);
                        }
                    }
                    ChatManager.get().createGroup(player, msg.conversationId, members);
                }
                case ADD_MEMBER -> ChatManager.get().addGroupMember(player, msg.conversationId, msg.payload);
                case LEAVE_GROUP -> ChatManager.get().leaveGroup(player, msg.conversationId);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
