package com.sammwy.retrocraftcinebloco.chat;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class ChatConversation {

    public enum Kind {
        DIRECT,
        GROUP,
        ANNOUNCEMENTS
    }

    public static final String ANNOUNCEMENTS_ID = "channel_avisos";

    public final String id;
    public Kind kind = Kind.DIRECT;
    public String title = "";
    public String owner = "";
    public final List<String> participants = new ArrayList<>();
    public final List<ChatMessage> messages = new ArrayList<>();
    public long lastActivity;

    public ChatConversation(String id) {
        this.id = id;
        this.lastActivity = System.currentTimeMillis();
        if (ANNOUNCEMENTS_ID.equals(id)) {
            this.kind = Kind.ANNOUNCEMENTS;
            this.title = "Avisos";
        } else if (id != null && id.startsWith("grp_")) {
            this.kind = Kind.GROUP;
        }
    }

    public static String buildDirectId(String userA, String userB) {
        String u1 = userA.toLowerCase(Locale.ROOT).trim();
        String u2 = userB.toLowerCase(Locale.ROOT).trim();
        return u1.compareTo(u2) < 0 ? "dm_" + u1 + "_" + u2 : "dm_" + u2 + "_" + u1;
    }

    public static String buildGroupId() {
        return "grp_" + UUID.randomUUID().toString().substring(0, 8);
    }

    public boolean isGroup() {
        return kind == Kind.GROUP;
    }

    public boolean isAnnouncements() {
        return kind == Kind.ANNOUNCEMENTS || ANNOUNCEMENTS_ID.equals(id);
    }

    public boolean hasParticipant(String username) {
        if (username == null) return false;
        for (String p : participants) {
            if (p.equalsIgnoreCase(username)) return true;
        }
        return false;
    }

    public String getDisplayName(String me) {
        if (isAnnouncements()) return "Avisos";
        if (isGroup()) return (title != null && !title.isBlank()) ? title : "Grupo";
        return getCounterparty(me);
    }

    public String getCounterparty(String me) {
        if (isAnnouncements()) return "Avisos";
        if (isGroup()) return (title != null && !title.isBlank()) ? title : "Grupo";
        for (String p : participants) {
            if (!p.equalsIgnoreCase(me)) {
                return p;
            }
        }
        return !participants.isEmpty() ? participants.get(0) : "Desconocido";
    }

    public ChatMessage getLastMessage() {
        if (messages.isEmpty()) return null;
        return messages.get(messages.size() - 1);
    }

    public int getUnreadCount(String me) {
        int count = 0;
        for (ChatMessage m : messages) {
            if (!m.read && !m.sender.equalsIgnoreCase(me) && m.type != ChatMessage.Type.SYSTEM) {
                count++;
            }
        }
        return count;
    }

    public CompoundTag toNbt() {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", id);
        tag.putString("kind", kind.name());
        tag.putString("title", title != null ? title : "");
        tag.putString("owner", owner != null ? owner : "");
        tag.putLong("lastActivity", lastActivity);

        ListTag partList = new ListTag();
        for (String p : participants) {
            partList.add(StringTag.valueOf(p));
        }
        tag.put("participants", partList);

        ListTag msgList = new ListTag();
        for (ChatMessage m : messages) {
            msgList.add(m.toNbt());
        }
        tag.put("messages", msgList);

        return tag;
    }

    public static ChatConversation fromNbt(CompoundTag tag) {
        ChatConversation conv = new ChatConversation(tag.getString("id"));
        if (tag.contains("kind")) {
            try {
                conv.kind = Kind.valueOf(tag.getString("kind"));
            } catch (Exception ignored) {}
        }
        if (tag.contains("title")) {
            conv.title = tag.getString("title");
        }
        if (tag.contains("owner")) {
            conv.owner = tag.getString("owner");
        }
        conv.lastActivity = tag.getLong("lastActivity");

        ListTag partList = tag.getList("participants", Tag.TAG_STRING);
        for (int i = 0; i < partList.size(); i++) {
            conv.participants.add(partList.getString(i));
        }

        ListTag msgList = tag.getList("messages", Tag.TAG_COMPOUND);
        for (int i = 0; i < msgList.size(); i++) {
            conv.messages.add(ChatMessage.fromNbt(msgList.getCompound(i)));
        }

        return conv;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(id);
        buf.writeEnum(kind);
        buf.writeUtf(title != null ? title : "", 64);
        buf.writeUtf(owner != null ? owner : "", 32);
        buf.writeLong(lastActivity);

        buf.writeVarInt(participants.size());
        for (String p : participants) {
            buf.writeUtf(p);
        }

        buf.writeVarInt(messages.size());
        for (ChatMessage m : messages) {
            m.encode(buf);
        }
    }

    public static ChatConversation decode(FriendlyByteBuf buf) {
        String id = buf.readUtf();
        ChatConversation conv = new ChatConversation(id);
        conv.kind = buf.readEnum(Kind.class);
        conv.title = buf.readUtf(64);
        conv.owner = buf.readUtf(32);
        conv.lastActivity = buf.readLong();

        int partCount = buf.readVarInt();
        for (int i = 0; i < partCount; i++) {
            conv.participants.add(buf.readUtf());
        }

        int msgCount = buf.readVarInt();
        for (int i = 0; i < msgCount; i++) {
            conv.messages.add(ChatMessage.decode(buf));
        }

        return conv;
    }
}
