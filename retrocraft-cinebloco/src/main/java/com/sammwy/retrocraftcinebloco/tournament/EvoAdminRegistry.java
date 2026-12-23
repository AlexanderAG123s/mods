package com.sammwy.retrocraftcinebloco.tournament;

import com.sammwy.retrocraftcinebloco.network.BridgeNetworking;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-side registry managing which players have been granted the EVO Admin application.
 * Permissions persist across server restarts via World SavedData.
 */
public final class EvoAdminRegistry extends SavedData {

    private static final String DATA_NAME = "retrocraft_evo_admins";
    private static final EvoAdminRegistry INSTANCE = new EvoAdminRegistry();

    public static EvoAdminRegistry get() {
        return INSTANCE;
    }

    private final Set<String> authorizedPlayers = Collections.newSetFromMap(new ConcurrentHashMap<>());

    public EvoAdminRegistry() {}

    public static boolean hasPermission(ServerPlayer player) {
        if (player == null) return false;
        if (player.hasPermissions(2) || player.isCreative()) return true;
        if (player.getServer() != null && player.getServer().isSingleplayerOwner(player.getGameProfile())) return true;
        return INSTANCE.authorizedPlayers.contains(player.getGameProfile().getName().toLowerCase());
    }

    public synchronized boolean grantPermission(String playerName, MinecraftServer server) {
        if (playerName == null || playerName.isBlank()) return false;
        String lower = playerName.trim().toLowerCase();
        boolean added = authorizedPlayers.add(lower);
        if (added) {
            setDirty();
            if (server != null) {
                ServerPlayer sp = server.getPlayerList().getPlayerByName(playerName);
                if (sp != null) {
                    syncToPlayer(sp);
                }
            }
        }
        return added;
    }

    public synchronized boolean revokePermission(String playerName, MinecraftServer server) {
        if (playerName == null || playerName.isBlank()) return false;
        String lower = playerName.trim().toLowerCase();
        boolean removed = authorizedPlayers.remove(lower);
        if (removed) {
            setDirty();
            if (server != null) {
                ServerPlayer sp = server.getPlayerList().getPlayerByName(playerName);
                if (sp != null) {
                    syncToPlayer(sp);
                }
            }
        }
        return removed;
    }

    public Set<String> getAuthorizedPlayers() {
        return Collections.unmodifiableSet(authorizedPlayers);
    }

    public void syncToPlayer(ServerPlayer player) {
        if (player == null) return;
        boolean hasPerm = hasPermission(player);
        BridgeNetworking.sendToPlayer(new SyncEvoPermissionsPacket(hasPerm), player);
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (String p : authorizedPlayers) {
            list.add(StringTag.valueOf(p));
        }
        tag.put("AuthorizedAdmins", list);
        return tag;
    }

    public void load(CompoundTag tag) {
        authorizedPlayers.clear();
        ListTag list = tag.getList("AuthorizedAdmins", Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) {
            authorizedPlayers.add(list.getString(i).toLowerCase());
        }
    }
}

