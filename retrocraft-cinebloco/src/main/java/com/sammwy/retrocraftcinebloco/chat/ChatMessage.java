package com.sammwy.retrocraftcinebloco.chat;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;

import java.util.UUID;

public class ChatMessage {

    public enum Type {
        TEXT,
        PERACASH,
        WEDDING_INVITE,
        PHOTO,
        ANNOUNCEMENT,
        SYSTEM
    }

    public final String id;
    public final String sender;
    public final String recipient;
    public final String text;
    public final Type type;
    public final int peraCashAmount;
    public final long timestamp;
    public boolean read;

    public ChatMessage(String id, String sender, String recipient, String text, Type type, int peraCashAmount, long timestamp, boolean read) {
        this.id = id != null ? id : UUID.randomUUID().toString().substring(0, 8);
        this.sender = sender != null ? sender : "Anon";
        this.recipient = recipient != null ? recipient : "Anon";
        this.text = text != null ? text : "";
        this.type = type != null ? type : Type.TEXT;
        this.peraCashAmount = peraCashAmount;
        this.timestamp = timestamp;
        this.read = read;
    }

    public static ChatMessage text(String sender, String recipient, String text) {
        return new ChatMessage(null, sender, recipient, text, Type.TEXT, 0, System.currentTimeMillis(), false);
    }

    public static ChatMessage peraCash(String sender, String recipient, int amount, String note) {
        return new ChatMessage(null, sender, recipient, note, Type.PERACASH, amount, System.currentTimeMillis(), false);
    }

    public static ChatMessage photo(String sender, String recipient, String photoId) {
        return new ChatMessage(null, sender, recipient, photoId, Type.PHOTO, 0, System.currentTimeMillis(), false);
    }

    public static ChatMessage announcement(String sender, String text) {
        return new ChatMessage(null, sender, ChatConversation.ANNOUNCEMENTS_ID, text, Type.ANNOUNCEMENT, 0, System.currentTimeMillis(), false);
    }

    public static ChatMessage system(String convId, String text) {
        return new ChatMessage(null, "Sistema", convId, text, Type.SYSTEM, 0, System.currentTimeMillis(), true);
    }

    public static ChatMessage weddingInvite(String sender, String recipient, String coupleNames, String venue) {
        String content = coupleNames + "|" + venue;
        return new ChatMessage(null, sender, recipient, content, Type.WEDDING_INVITE, 0, System.currentTimeMillis(), false);
    }

    public CompoundTag toNbt() {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", id);
        tag.putString("sender", sender);
        tag.putString("recipient", recipient);
        tag.putString("text", text);
        tag.putString("type", type.name());
        tag.putInt("peraCashAmount", peraCashAmount);
        tag.putLong("timestamp", timestamp);
        tag.putBoolean("read", read);
        return tag;
    }

    public static ChatMessage fromNbt(CompoundTag tag) {
        String id = tag.getString("id");
        String sender = tag.getString("sender");
        String recipient = tag.getString("recipient");
        String text = tag.getString("text");
        Type type = Type.TEXT;
        try {
            type = Type.valueOf(tag.getString("type"));
        } catch (Exception ignored) {}
        int amount = tag.getInt("peraCashAmount");
        long timestamp = tag.getLong("timestamp");
        boolean read = tag.getBoolean("read");
        return new ChatMessage(id, sender, recipient, text, type, amount, timestamp, read);
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(id);
        buf.writeUtf(sender);
        buf.writeUtf(recipient);
        buf.writeUtf(text);
        buf.writeEnum(type);
        buf.writeVarInt(peraCashAmount);
        buf.writeLong(timestamp);
        buf.writeBoolean(read);
    }

    public static ChatMessage decode(FriendlyByteBuf buf) {
        String id = buf.readUtf();
        String sender = buf.readUtf();
        String recipient = buf.readUtf();
        String text = buf.readUtf();
        Type type = buf.readEnum(Type.class);
        int amount = buf.readVarInt();
        long timestamp = buf.readLong();
        boolean read = buf.readBoolean();
        return new ChatMessage(id, sender, recipient, text, type, amount, timestamp, read);
    }
}
