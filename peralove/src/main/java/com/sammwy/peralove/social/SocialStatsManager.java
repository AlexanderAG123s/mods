package com.sammwy.peralove.social;

import com.sammwy.peralove.network.PeraLoveNetworking;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class SocialStatsManager extends SavedData {

    private static final String DATA_NAME = "peralove_social_stats";
    private static SocialStatsManager INSTANCE;

    public static SocialStatsManager get(ServerLevel level) {
        if (INSTANCE == null) {
            INSTANCE = level.getServer().overworld().getDataStorage().computeIfAbsent(
                    SocialStatsManager::load,
                    SocialStatsManager::new,
                    DATA_NAME);
        }
        return INSTANCE;
    }

    public static SocialStatsManager get() {
        if (INSTANCE == null) {
            INSTANCE = new SocialStatsManager();
        }
        return INSTANCE;
    }

    private final Map<UUID, PlayerSocialStats> playerStats = new ConcurrentHashMap<>();

    public SocialStatsManager() {
    }

    public static SocialStatsManager load(CompoundTag tag) {
        SocialStatsManager manager = new SocialStatsManager();
        ListTag list = tag.getList("playerStats", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            try {
                UUID uuid = UUID.fromString(entry.getString("uuid"));
                PlayerSocialStats stats = PlayerSocialStats.fromNbt(entry.getCompound("stats"));
                manager.playerStats.put(uuid, stats);
            } catch (Exception ignored) {
            }
        }
        return manager;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Map.Entry<UUID, PlayerSocialStats> e : playerStats.entrySet()) {
            CompoundTag entry = new CompoundTag();
            entry.putString("uuid", e.getKey().toString());
            entry.put("stats", e.getValue().toNbt());
            list.add(entry);
        }
        tag.put("playerStats", list);
        return tag;
    }

    public PlayerSocialStats getOrCreateStats(UUID uuid) {
        return playerStats.computeIfAbsent(uuid, k -> new PlayerSocialStats());
    }

    public PlayerSocialStats getOrCreate(UUID uuid) {
        return getOrCreateStats(uuid);
    }

    public void addExp(ServerPlayer player, StatType type, int amount) {
        addExp(player, type, amount, null);
    }

    public void addExp(ServerPlayer player, StatType type, int amount, String reason) {
        if (player == null)
            return;
        PlayerSocialStats stats = getOrCreateStats(player.getUUID());
        stats.addExp(type, amount, player);
        setDirty();
        syncToPlayer(player);
    }

    public void syncToPlayer(ServerPlayer player) {
        if (player == null)
            return;
        PlayerSocialStats stats = getOrCreateStats(player.getUUID());
        PeraLoveNetworking.sendToPlayer(new SyncSocialStatsPacket(stats), player);
    }
}
