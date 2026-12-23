package com.sammwy.retrocraftcinebloco.chat;

import com.sammwy.retrocraftcinebloco.network.BridgeNetworking;
import com.sammwy.retrocraftcinebloco.network.SyncChatListPacket;
import com.sammwy.retrocraftcinebloco.tournament.PeraPayTournamentBridge;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public final class ChatManager {

    private static final ChatManager INSTANCE = new ChatManager();
    private static final long ANNOUNCEMENT_COOLDOWN_MS = 10_000L; // 10 seconds anti-spam
    private static final int MAX_CHANNEL_MESSAGES = 80;

    public static ChatManager get() {
        return INSTANCE;
    }

    public final Map<String, ChatConversation> conversations = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastAnnouncementMs = new ConcurrentHashMap<>();
    private volatile boolean loaded = false;

    private ChatManager() {}

    public synchronized void ensureLoaded(ServerLevel level) {
        if (loaded || level == null) return;
        ServerLevel overworld = level.getServer() != null ? level.getServer().overworld() : level;
        if (overworld == null) return;
        loaded = true;
        overworld.getDataStorage().computeIfAbsent(
                ChatDataStorage::load,
                ChatDataStorage::new,
                ChatDataStorage.DATA_NAME
        );
        getOrCreateAnnouncementsChannel();
    }

    public synchronized void clearCache() {
        loaded = false;
        conversations.clear();
        lastAnnouncementMs.clear();
    }

    public synchronized ChatConversation getOrCreateAnnouncementsChannel() {
        return conversations.computeIfAbsent(ChatConversation.ANNOUNCEMENTS_ID, k -> {
            ChatConversation ch = new ChatConversation(ChatConversation.ANNOUNCEMENTS_ID);
            ch.kind = ChatConversation.Kind.ANNOUNCEMENTS;
            ch.title = "Avisos";
            ch.owner = "Servidor";
            ch.messages.add(ChatMessage.system(ChatConversation.ANNOUNCEMENTS_ID,
                    "Canal global de avisos. Lo que publiques aqui aparece en el chat y como notificacion iOS a todo el servidor."));
            ch.lastActivity = System.currentTimeMillis();
            return ch;
        });
    }

    public synchronized ChatConversation getOrCreateDirectConversation(String userA, String userB) {
        String id = ChatConversation.buildDirectId(userA, userB);
        return conversations.computeIfAbsent(id, k -> {
            ChatConversation conv = new ChatConversation(id);
            conv.kind = ChatConversation.Kind.DIRECT;
            conv.participants.add(userA.toLowerCase(Locale.ROOT));
            conv.participants.add(userB.toLowerCase(Locale.ROOT));
            return conv;
        });
    }

    public synchronized ChatConversation createGroup(ServerPlayer creator, String groupName, List<String> initialMembers) {
        if (creator == null) return null;
        ensureLoaded(creator.serverLevel());

        String cleanName = groupName != null ? groupName.trim() : "";
        if (cleanName.length() < 2) {
            creator.displayClientMessage(Component.literal("§c[PeraChat] El nombre del grupo debe tener al menos 2 caracteres."), false);
            return null;
        }
        if (cleanName.length() > 24) {
            cleanName = cleanName.substring(0, 24);
        }

        String creatorName = creator.getGameProfile().getName();
        String id = ChatConversation.buildGroupId();
        ChatConversation grp = new ChatConversation(id);
        grp.kind = ChatConversation.Kind.GROUP;
        grp.title = cleanName;
        grp.owner = creatorName;
        grp.participants.add(creatorName.toLowerCase(Locale.ROOT));

        if (initialMembers != null) {
            for (String m : initialMembers) {
                if (m == null) continue;
                String clean = m.trim().replace("@", "");
                if (clean.isEmpty() || clean.equalsIgnoreCase("PeraBot")) continue;
                if (!grp.hasParticipant(clean)) {
                    grp.participants.add(clean.toLowerCase(Locale.ROOT));
                }
            }
        }

        grp.messages.add(ChatMessage.system(id, "@" + creatorName + " creo el grupo \"" + cleanName + "\"."));
        grp.lastActivity = System.currentTimeMillis();
        conversations.put(id, grp);
        saveData(creator.serverLevel());

        MinecraftServer server = creator.serverLevel().getServer();
        for (String member : grp.participants) {
            ServerPlayer sp = server.getPlayerList().getPlayerByName(member);
            if (sp != null) {
                syncToPlayer(sp);
                if (!sp.getUUID().equals(creator.getUUID())) {
                    sp.level().playSound(null, sp.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.get(), SoundSource.PLAYERS, 0.7f, 1.5f);
                    sp.displayClientMessage(Component.literal("§b[PeraChat] §f@" + creatorName + " te agrego al grupo §e" + cleanName), false);
                }
            }
        }
        creator.displayClientMessage(Component.literal("§a[PeraChat] §fGrupo §e" + cleanName + " §fcreado (" + grp.participants.size() + " miembros)."), false);
        return grp;
    }

    public synchronized boolean addGroupMember(ServerPlayer requester, String convId, String targetUsername) {
        if (requester == null || convId == null || targetUsername == null) return false;
        ensureLoaded(requester.serverLevel());

        ChatConversation grp = conversations.get(convId);
        if (grp == null || !grp.isGroup()) return false;

        String reqName = requester.getGameProfile().getName();
        if (!grp.hasParticipant(reqName)) return false;

        String cleanTarget = targetUsername.trim().replace("@", "");
        if (cleanTarget.isEmpty() || cleanTarget.equalsIgnoreCase("PeraBot")) return false;

        if (grp.hasParticipant(cleanTarget)) {
            requester.displayClientMessage(Component.literal("§e[PeraChat] @" + cleanTarget + " ya esta en el grupo."), false);
            return false;
        }

        grp.participants.add(cleanTarget.toLowerCase(Locale.ROOT));
        grp.messages.add(ChatMessage.system(convId, "@" + reqName + " agrego a @" + cleanTarget + "."));
        grp.lastActivity = System.currentTimeMillis();
        saveData(requester.serverLevel());

        MinecraftServer server = requester.serverLevel().getServer();
        for (String member : grp.participants) {
            ServerPlayer sp = server.getPlayerList().getPlayerByName(member);
            if (sp != null) {
                syncToPlayer(sp);
                if (member.equalsIgnoreCase(cleanTarget)) {
                    sp.level().playSound(null, sp.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.get(), SoundSource.PLAYERS, 0.75f, 1.6f);
                    sp.displayClientMessage(Component.literal("§b[PeraChat] §f@" + reqName + " te agrego al grupo §e" + grp.title), false);
                }
            }
        }
        return true;
    }

    public synchronized boolean leaveGroup(ServerPlayer player, String convId) {
        if (player == null || convId == null) return false;
        ensureLoaded(player.serverLevel());

        ChatConversation grp = conversations.get(convId);
        if (grp == null || !grp.isGroup()) return false;

        String name = player.getGameProfile().getName();
        boolean removed = grp.participants.removeIf(p -> p.equalsIgnoreCase(name));
        if (!removed) return false;

        grp.messages.add(ChatMessage.system(convId, "@" + name + " salio del grupo."));
        grp.lastActivity = System.currentTimeMillis();

        if (grp.participants.isEmpty()) {
            conversations.remove(convId);
        } else if (name.equalsIgnoreCase(grp.owner)) {
            grp.owner = grp.participants.get(0);
        }

        saveData(player.serverLevel());
        syncToPlayer(player);
        player.displayClientMessage(Component.literal("§e[PeraChat] §fSaliste del grupo §b" + grp.title), false);

        MinecraftServer server = player.serverLevel().getServer();
        for (String member : grp.participants) {
            ServerPlayer sp = server.getPlayerList().getPlayerByName(member);
            if (sp != null) syncToPlayer(sp);
        }
        return true;
    }

    public synchronized List<ChatConversation> getConversationsForUser(String username) {
        String u = username.toLowerCase(Locale.ROOT);
        ChatConversation avisos = getOrCreateAnnouncementsChannel();

        List<ChatConversation> others = new ArrayList<>();
        boolean hasDirectOrGroup = false;
        for (ChatConversation c : conversations.values()) {
            if (c.isAnnouncements()) continue;
            if (c.hasParticipant(u)) {
                others.add(c);
                hasDirectOrGroup = true;
            }
        }

        // Seed default welcome bot conversation if user has no DMs/groups yet
        if (!hasDirectOrGroup) {
            ChatConversation botConv = getOrCreateDirectConversation("PeraBot", u);
            if (botConv.messages.isEmpty()) {
                ChatMessage welcome = new ChatMessage(null, "PeraBot", u,
                        "Bienvenido a PeraChat. Puedes enviar mensajes privados, crear grupos o publicar en el canal de Avisos.",
                        ChatMessage.Type.TEXT, 0, System.currentTimeMillis() - 1000, true);
                botConv.messages.add(welcome);
                botConv.lastActivity = System.currentTimeMillis();
            }
            others.add(botConv);
        }

        others.sort((a, b) -> Long.compare(b.lastActivity, a.lastActivity));

        // Always pin Avisos at index 0
        List<ChatConversation> result = new ArrayList<>(others.size() + 1);
        result.add(avisos);
        result.addAll(others);
        return result;
    }

    public synchronized boolean sendMessage(ServerPlayer sender, String targetOrConvId, String text, ChatMessage.Type type, int peraCashAmount) {
        if (sender == null || targetOrConvId == null || targetOrConvId.isBlank()) return false;
        ensureLoaded(sender.serverLevel());

        String senderName = sender.getGameProfile().getName();
        MinecraftServer server = sender.serverLevel().getServer();

        // 1. GLOBAL ANNOUNCEMENTS CHANNEL ("channel_avisos")
        if (ChatConversation.ANNOUNCEMENTS_ID.equalsIgnoreCase(targetOrConvId) || type == ChatMessage.Type.ANNOUNCEMENT) {
            String cleanText = text != null ? text.trim() : "";
            if (cleanText.isEmpty()) return false;
            if (cleanText.length() > 180) cleanText = cleanText.substring(0, 180);

            long now = System.currentTimeMillis();
            long last = lastAnnouncementMs.getOrDefault(sender.getUUID(), 0L);
            if (now - last < ANNOUNCEMENT_COOLDOWN_MS) {
                long left = Math.max(1L, (ANNOUNCEMENT_COOLDOWN_MS - (now - last) + 999L) / 1000L);
                sender.displayClientMessage(Component.literal("§e[Avisos] Espera " + left + "s antes de publicar otro aviso."), true);
                return false;
            }
            lastAnnouncementMs.put(sender.getUUID(), now);

            ChatConversation avisos = getOrCreateAnnouncementsChannel();
            ChatMessage msg = ChatMessage.announcement(senderName, cleanText);
            avisos.messages.add(msg);
            while (avisos.messages.size() > MAX_CHANNEL_MESSAGES) {
                avisos.messages.remove(0);
            }
            avisos.lastActivity = msg.timestamp;
            saveData(sender.serverLevel());

            // Broadcast to ALL online players: Minecraft chat + sound + sync (triggers iOS top banner)
            String chatLine = "§e[AVISO] §b@" + senderName + ": §f" + cleanText;
            for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
                sp.displayClientMessage(Component.literal(chatLine), false);
                sp.level().playSound(null, sp.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.get(), SoundSource.PLAYERS, 0.85f, 1.35f);
                syncToPlayer(sp);
            }
            return true;
        }

        // 2. GROUP CONVERSATION ("grp_*")
        ChatConversation existingGrp = conversations.get(targetOrConvId);
        if (existingGrp != null && existingGrp.isGroup()) {
            if (!existingGrp.hasParticipant(senderName)) {
                sender.displayClientMessage(Component.literal("§c[PeraChat] No perteneces a este grupo."), false);
                return false;
            }
            if (type == ChatMessage.Type.PERACASH) {
                sender.displayClientMessage(Component.literal("§e[PeraChat] PeraCash solo esta disponible en chats privados."), false);
                return false;
            }
            ChatMessage msg = new ChatMessage(null, senderName, existingGrp.id, text, type, 0, System.currentTimeMillis(), false);
            existingGrp.messages.add(msg);
            while (existingGrp.messages.size() > MAX_CHANNEL_MESSAGES) {
                existingGrp.messages.remove(0);
            }
            existingGrp.lastActivity = msg.timestamp;
            saveData(sender.serverLevel());

            String snippet = type == ChatMessage.Type.PHOTO ? "[Foto]" : (text.length() > 45 ? text.substring(0, 42) + "..." : text);
            for (String member : existingGrp.participants) {
                ServerPlayer sp = server.getPlayerList().getPlayerByName(member);
                if (sp != null) {
                    syncToPlayer(sp);
                    if (!sp.getUUID().equals(sender.getUUID())) {
                        sp.level().playSound(null, sp.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.get(), SoundSource.PLAYERS, 0.75f, 1.7f);
                        sp.displayClientMessage(Component.literal("§b[" + existingGrp.title + "] §e@" + senderName + ": §f" + snippet), false);
                    }
                }
            }
            return true;
        }

        // 3. DIRECT MESSAGE (1-to-1)
        String recipientUsername = targetOrConvId;
        boolean isSelf = senderName.equalsIgnoreCase(recipientUsername);
        boolean isBot = recipientUsername.equalsIgnoreCase("PeraBot") || recipientUsername.equalsIgnoreCase("Bot") || recipientUsername.equalsIgnoreCase("Asistente");

        ServerPlayer recipientPlayer = isSelf ? sender : server.getPlayerList().getPlayerByName(recipientUsername);

        if (type == ChatMessage.Type.PERACASH && peraCashAmount > 0) {
            if (isBot) {
                sender.displayClientMessage(Component.literal("§a[PeraChat] Donaste $" + peraCashAmount + " a PeraBot."), false);
            } else if (isSelf) {
                sender.displayClientMessage(Component.literal("§e[PeraChat] Nota de ahorro registrada ($" + peraCashAmount + ")."), false);
            } else {
                if (recipientPlayer == null) {
                    sender.displayClientMessage(Component.literal("§c[PeraChat] @" + recipientUsername + " debe estar conectado para recibir PeraCash."), false);
                    return false;
                }
                boolean success = PeraPayTournamentBridge.transferCash(sender, recipientPlayer, peraCashAmount, text != null && !text.isBlank() ? text : "PeraCash Chat");
                if (!success) {
                    sender.displayClientMessage(Component.literal("§c[PeraChat] Saldo insuficiente en tu PeraWallet para enviar $" + peraCashAmount + "."), false);
                    return false;
                }
            }
        }

        ChatConversation conv = getOrCreateDirectConversation(senderName, recipientUsername);
        ChatMessage msg = new ChatMessage(null, senderName, recipientUsername, text, type, peraCashAmount, System.currentTimeMillis(), isSelf);
        conv.messages.add(msg);
        conv.lastActivity = System.currentTimeMillis();

        if (isBot) {
            String botReply;
            if (type == ChatMessage.Type.PHOTO) {
                botReply = "Foto recibida correctamente en la vista previa del chat.";
            } else if (type == ChatMessage.Type.PERACASH) {
                botReply = "Gracias por la propina de $" + peraCashAmount + ". PeraPay registro el movimiento.";
            } else {
                String lower = text.toLowerCase(Locale.ROOT);
                if (lower.contains("hola") || lower.contains("hey") || lower.contains("buenas")) {
                    botReply = "Hola @" + senderName + ". PeraChat esta operativo con chats privados, grupos y canal de Avisos.";
                } else if (lower.contains("ayuda") || lower.contains("grupo") || lower.contains("aviso")) {
                    botReply = "Usa el boton + para crear grupos con varios jugadores, o entra al canal Avisos para notificar a todo el servidor.";
                } else {
                    botReply = "Mensaje recibido: \"" + text + "\". PeraChat en linea.";
                }
            }
            ChatMessage botMsg = new ChatMessage(null, "PeraBot", senderName, botReply, ChatMessage.Type.TEXT, 0, System.currentTimeMillis() + 100, false);
            conv.messages.add(botMsg);
            conv.lastActivity = System.currentTimeMillis() + 100;
        }

        saveData(sender.serverLevel());
        syncToPlayer(sender);

        if (recipientPlayer != null && !isSelf) {
            syncToPlayer(recipientPlayer);
            if (type == ChatMessage.Type.PERACASH) {
                recipientPlayer.level().playSound(null, recipientPlayer.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 1.0f, 1.0f);
                recipientPlayer.displayClientMessage(Component.literal("§6[PeraChat] §b@" + senderName + " §fte envio §a+$" + peraCashAmount + " §7(" + text + ")"), false);
            } else if (type == ChatMessage.Type.PHOTO) {
                recipientPlayer.level().playSound(null, recipientPlayer.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.get(), SoundSource.PLAYERS, 0.8f, 1.8f);
                recipientPlayer.displayClientMessage(Component.literal("§2[PeraChat] §b@" + senderName + " §fte envio una §eFoto"), false);
            } else {
                recipientPlayer.level().playSound(null, recipientPlayer.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.get(), SoundSource.PLAYERS, 0.8f, 1.8f);
                recipientPlayer.displayClientMessage(Component.literal("§2[PeraChat] §b@" + senderName + ": §f" + (text.length() > 40 ? text.substring(0, 37) + "..." : text)), false);
            }
        }

        return true;
    }

    public synchronized void markRead(ServerPlayer reader, String convId) {
        if (reader == null || convId == null) return;
        ensureLoaded(reader.serverLevel());
        ChatConversation conv = conversations.get(convId);
        if (conv == null || conv.isGroup() || conv.isAnnouncements()) return;

        String readerName = reader.getGameProfile().getName();
        boolean changed = false;
        for (ChatMessage m : conv.messages) {
            if (!m.read && !m.sender.equalsIgnoreCase(readerName)) {
                m.read = true;
                changed = true;
            }
        }

        if (changed) {
            saveData(reader.serverLevel());
            syncToPlayer(reader);
            String counter = conv.getCounterparty(readerName);
            ServerPlayer senderPlayer = reader.serverLevel().getServer().getPlayerList().getPlayerByName(counter);
            if (senderPlayer != null) {
                syncToPlayer(senderPlayer);
            }
        }
    }

    public void syncToPlayer(ServerPlayer player) {
        if (player == null) return;
        ensureLoaded(player.serverLevel());
        List<ChatConversation> convs = getConversationsForUser(player.getGameProfile().getName());
        BridgeNetworking.sendToPlayer(new SyncChatListPacket(convs), player);
    }

    // --- SavedData Storage ---
    public static class ChatDataStorage extends SavedData {
        public static final String DATA_NAME = "retrocraft_perachat";

        public static ChatDataStorage load(CompoundTag tag) {
            ChatDataStorage storage = new ChatDataStorage();
            ChatManager.get().conversations.clear();
            if (tag.contains("Conversations", Tag.TAG_LIST)) {
                ListTag cList = tag.getList("Conversations", Tag.TAG_COMPOUND);
                for (int i = 0; i < cList.size(); i++) {
                    ChatConversation c = ChatConversation.fromNbt(cList.getCompound(i));
                    ChatManager.get().conversations.put(c.id, c);
                }
            }
            return storage;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            ListTag cList = new ListTag();
            for (ChatConversation c : ChatManager.get().conversations.values()) {
                cList.add(c.toNbt());
            }
            tag.put("Conversations", cList);
            return tag;
        }
    }

    public void saveData(ServerLevel level) {
        if (level == null) return;
        ServerLevel overworld = level.getServer() != null ? level.getServer().overworld() : level;
        if (overworld == null) return;
        ensureLoaded(overworld);
        ChatDataStorage storage = overworld.getDataStorage().computeIfAbsent(
                ChatDataStorage::load,
                ChatDataStorage::new,
                ChatDataStorage.DATA_NAME
        );
        storage.setDirty();
    }
}
