package com.sammwy.retrocraftcinebloco.network;

import com.sammwy.retrocraftcinebloco.chat.ChatConversation;
import com.sammwy.retrocraftcinebloco.chat.ChatMessage;
import com.sammwy.retrocraftcinebloco.chat.ChatManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SendChatMessagePacket {

    private final String recipient;
    private final String text;
    private final ChatMessage.Type type;
    private final int peraCashAmount;

    public SendChatMessagePacket(String recipient, String text, ChatMessage.Type type, int peraCashAmount) {
        this.recipient = recipient;
        this.text = text;
        this.type = type != null ? type : ChatMessage.Type.TEXT;
        this.peraCashAmount = peraCashAmount;
    }

    public static SendChatMessagePacket text(String recipientOrConvId, String text) {
        return new SendChatMessagePacket(recipientOrConvId, text, ChatMessage.Type.TEXT, 0);
    }

    public static SendChatMessagePacket peraCash(String recipient, int amount, String note) {
        return new SendChatMessagePacket(recipient, note, ChatMessage.Type.PERACASH, amount);
    }

    public static SendChatMessagePacket photo(String recipientOrConvId, String photoId) {
        return new SendChatMessagePacket(recipientOrConvId, photoId, ChatMessage.Type.PHOTO, 0);
    }

    public static SendChatMessagePacket announcement(String text) {
        return new SendChatMessagePacket(ChatConversation.ANNOUNCEMENTS_ID, text, ChatMessage.Type.ANNOUNCEMENT, 0);
    }

    public static void encode(SendChatMessagePacket msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.recipient);
        buf.writeUtf(msg.text);
        buf.writeEnum(msg.type);
        buf.writeVarInt(msg.peraCashAmount);
    }

    public static SendChatMessagePacket decode(FriendlyByteBuf buf) {
        String recipient = buf.readUtf();
        String text = buf.readUtf();
        ChatMessage.Type type = buf.readEnum(ChatMessage.Type.class);
        int amount = buf.readVarInt();
        return new SendChatMessagePacket(recipient, text, type, amount);
    }

    public static void handle(SendChatMessagePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sender = ctx.get().getSender();
            if (sender != null) {
                ChatManager.get().sendMessage(sender, msg.recipient, msg.text, msg.type, msg.peraCashAmount);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
