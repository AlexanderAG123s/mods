package com.sammwy.retrocraftcinebloco.chat;

import com.sammwy.retrocraftcinebloco.client.hud.DynamicIslandHud;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.sounds.SoundSource;

import java.io.File;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public final class ChatClientCache {

    private static final List<ChatConversation> conversations = new CopyOnWriteArrayList<>();
    private static final Set<String> contacts = ConcurrentHashMap.newKeySet();
    private static final Map<String, Long> localReadTimestamps = new ConcurrentHashMap<>();
    private static NotificationTone activeTone = NotificationTone.WHATSAPP;
    private static String activeConversationId = null;
    private static long lastKnownMessageTime = 0;

    static {
        loadSettings();
    }

    private ChatClientCache() {}

    public static List<ChatConversation> getConversations() {
        return Collections.unmodifiableList(conversations);
    }

    public static void setConversations(List<ChatConversation> list) {
        conversations.clear();
        if (list != null) {
            conversations.addAll(list);
            checkIncomingNotification(list);
        }
    }

    public static void markLocallyRead(String convId) {
        if (convId == null) return;
        localReadTimestamps.put(convId, System.currentTimeMillis());
    }

    public static int getUnreadCount(ChatConversation conv, String me) {
        if (conv == null) return 0;
        if (conv.isGroup() || conv.isAnnouncements()) {
            long lastRead = localReadTimestamps.getOrDefault(conv.id, 0L);
            int count = 0;
            for (ChatMessage m : conv.messages) {
                if (m.type == ChatMessage.Type.SYSTEM) continue;
                if (m.sender.equalsIgnoreCase(me)) continue;
                if (m.timestamp > lastRead) count++;
            }
            return count;
        }
        return conv.getUnreadCount(me);
    }

    private static void checkIncomingNotification(List<ChatConversation> list) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        String myName = mc.player.getGameProfile().getName();

        long maxTime = lastKnownMessageTime;
        ChatConversation newestConv = null;
        ChatMessage newestMsg = null;

        for (ChatConversation c : list) {
            ChatMessage last = c.getLastMessage();
            if (last != null && last.timestamp > lastKnownMessageTime) {
                boolean isSystem = last.type == ChatMessage.Type.SYSTEM;
                boolean isAviso = c.isAnnouncements() || last.type == ChatMessage.Type.ANNOUNCEMENT;
                // Announcements notify EVERYONE (including author so iOS top banner confirms broadcast);
                // DMs and groups notify recipients other than the sender.
                if (!isSystem && (isAviso || !last.sender.equalsIgnoreCase(myName))) {
                    if (newestMsg == null || last.timestamp > newestMsg.timestamp) {
                        newestMsg = last;
                        newestConv = c;
                    }
                }
                if (last.timestamp > maxTime) {
                    maxTime = last.timestamp;
                }
            }
        }

        if (newestMsg != null && newestConv != null && lastKnownMessageTime > 0) {
            String snippet = newestMsg.type == ChatMessage.Type.PHOTO ? "[Foto]" :
                    (newestMsg.type == ChatMessage.Type.PERACASH ? "[PeraCash $" + newestMsg.peraCashAmount + "]" : newestMsg.text);
            if (snippet.length() > 42) snippet = snippet.substring(0, 39) + "...";

            if (newestConv.isAnnouncements() || newestMsg.type == ChatMessage.Type.ANNOUNCEMENT) {
                // Authentic iOS Top Push Notification Banner for Global Announcements
                DynamicIslandHud.toast("AVISO", "@" + newestMsg.sender, snippet, 0xFFF59E0B, 150);
            } else if (newestConv.isGroup()) {
                playNotificationSound();
                String gTitle = newestConv.title != null && !newestConv.title.isBlank() ? newestConv.title : "Grupo";
                String sub = "@" + newestMsg.sender + ": " + snippet;
                if (sub.length() > 44) sub = sub.substring(0, 41) + "...";
                DynamicIslandHud.toast("GRUPO", gTitle, sub, 0xFF38BDF8, 120);
            } else {
                playNotificationSound();
                DynamicIslandHud.toast("CHAT", "@" + newestMsg.sender, snippet, 0xFF25D366, 110);
            }
        }

        if (lastKnownMessageTime == 0) {
            // Seed initial read timestamps on login so old announcements don't show as unread spam
            long seedNow = System.currentTimeMillis();
            for (ChatConversation c : list) {
                if (c.isGroup() || c.isAnnouncements()) {
                    localReadTimestamps.putIfAbsent(c.id, seedNow);
                }
            }
        }

        lastKnownMessageTime = Math.max(lastKnownMessageTime, maxTime);
    }

    public static void playNotificationSound() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.level().playSound(mc.player, mc.player.blockPosition(), activeTone.getSound(), SoundSource.PLAYERS, 0.9f, activeTone.pitch);
        }
    }

    public static ChatConversation getConversation(String id) {
        if (id == null) return null;
        for (ChatConversation c : conversations) {
            if (id.equals(c.id)) {
                return c;
            }
        }
        return null;
    }

    public static ChatConversation getOrCreateLocalConversation(String id, String userA, String userB) {
        if (id == null) return null;
        for (ChatConversation c : conversations) {
            if (id.equals(c.id)) {
                return c;
            }
        }
        ChatConversation newConv = new ChatConversation(id);
        newConv.participants.add(userA.toLowerCase(Locale.ROOT));
        newConv.participants.add(userB.toLowerCase(Locale.ROOT));
        conversations.add(newConv);
        return newConv;
    }

    public static void addLocalMessage(String convId, ChatMessage msg) {
        if (convId == null || msg == null) return;
        ChatConversation conv = getConversation(convId);
        if (conv == null) {
            conv = getOrCreateLocalConversation(convId, msg.sender, msg.recipient);
        }
        conv.messages.add(msg);
        conv.lastActivity = System.currentTimeMillis();
    }

    public static String getActiveConversationId() {
        return activeConversationId;
    }

    public static void setActiveConversationId(String id) {
        activeConversationId = id;
    }

    // --- Contacts Management ---
    public static Set<String> getContacts() {
        return Collections.unmodifiableSet(contacts);
    }

    public static void addContact(String username) {
        if (username != null && !username.isBlank()) {
            contacts.add(username.trim());
            saveSettings();
        }
    }

    public static void removeContact(String username) {
        if (username != null) {
            contacts.remove(username.trim());
            saveSettings();
        }
    }

    public static boolean hasContact(String username) {
        return username != null && contacts.contains(username.trim());
    }

    // --- Tone Preference ---
    public static NotificationTone getActiveTone() {
        return activeTone;
    }

    public static void setActiveTone(NotificationTone tone) {
        if (tone != null) {
            activeTone = tone;
            saveSettings();
        }
    }

    // --- Persistence ---
    private static File getFile() {
        try {
            return new File(Minecraft.getInstance().gameDirectory, "perachat_settings.nbt");
        } catch (Throwable t) {
            return new File("perachat_settings.nbt");
        }
    }

    public static void saveSettings() {
        try {
            CompoundTag tag = new CompoundTag();
            tag.putString("Tone", activeTone.name());
            ListTag list = new ListTag();
            for (String c : contacts) {
                list.add(StringTag.valueOf(c));
            }
            tag.put("Contacts", list);
            NbtIo.write(tag, getFile());
        } catch (Exception ignored) {}
    }

    public static void loadSettings() {
        try {
            File f = getFile();
            if (f.exists()) {
                CompoundTag tag = NbtIo.read(f);
                if (tag != null) {
                    if (tag.contains("Tone")) {
                        try {
                            activeTone = NotificationTone.valueOf(tag.getString("Tone"));
                        } catch (Exception ignored) {}
                    }
                    if (tag.contains("Contacts", Tag.TAG_LIST)) {
                        contacts.clear();
                        ListTag list = tag.getList("Contacts", Tag.TAG_STRING);
                        for (int i = 0; i < list.size(); i++) {
                            contacts.add(list.getString(i));
                        }
                    }
                }
            }
        } catch (Exception ignored) {}
    }
}
