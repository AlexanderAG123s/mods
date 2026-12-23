package com.sammwy.peralove.family;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class FamilyManager extends SavedData {

    private static final String DATA_NAME = "peralove_family";
    private static FamilyManager INSTANCE;

    public static FamilyManager get(ServerLevel level) {
        if (INSTANCE == null) {
            INSTANCE = level.getServer().overworld().getDataStorage().computeIfAbsent(
                    FamilyManager::load,
                    FamilyManager::new,
                    DATA_NAME
            );
        }
        return INSTANCE;
    }

    public static FamilyManager get() {
        if (INSTANCE == null) {
            INSTANCE = new FamilyManager();
        }
        return INSTANCE;
    }

    private final Map<String, ChildProfile> children = new ConcurrentHashMap<>();
    private long lastChoreCheck = 0;

    public FamilyManager() {}

    public static FamilyManager load(CompoundTag tag) {
        FamilyManager manager = new FamilyManager();
        ListTag list = tag.getList("children", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            ChildProfile child = ChildProfile.fromNbt(list.getCompound(i));
            manager.children.put(child.id, child);
        }
        return manager;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (ChildProfile c : children.values()) {
            list.add(c.toNbt());
        }
        tag.put("children", list);
        return tag;
    }

    public List<ChildProfile> getChildrenForPlayer(UUID playerUuid) {
        String pUuidStr = playerUuid.toString();
        List<ChildProfile> list = new ArrayList<>();
        for (ChildProfile c : children.values()) {
            if (c.parentPlayerUuid.equalsIgnoreCase(pUuidStr)) {
                list.add(c);
            }
        }
        return list;
    }

    public ChildProfile adoptChild(ServerPlayer player, String spouseId, String name, String gender) {
        ChildProfile child = new ChildProfile(null, name, gender, 6, player.getUUID().toString(), spouseId);
        children.put(child.id, child);
        setDirty();

        player.displayClientMessage(
                Component.literal("§a👶 ¡Felicidades! Has adoptado a §b" + name + "§a como nuevo miembro de tu familia."),
                false
        );
        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0f, 1.2f);
        return child;
    }

    public boolean assignChore(ServerPlayer player, String childId, ChildProfile.Chore chore) {
        ChildProfile child = children.get(childId);
        if (child == null || !child.parentPlayerUuid.equalsIgnoreCase(player.getUUID().toString())) {
            return false;
        }

        child.chore = chore;
        setDirty();

        player.displayClientMessage(
                Component.literal("§6👶 Asignaste la tarea de §e" + chore.icon + " " + chore.label + " §6a tu hijo/a §b" + child.name + "§6."),
                true
        );
        return true;
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        net.minecraft.server.MinecraftServer server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server == null) return;

        long now = System.currentTimeMillis();
        // Check every 3 minutes (180,000 ms) for chore yields
        if (now - lastChoreCheck < 180000L) return;
        lastChoreCheck = now;

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            List<ChildProfile> myChildren = getChildrenForPlayer(player.getUUID());
            for (ChildProfile child : myChildren) {
                if (child.chore == ChildProfile.Chore.IDLE) continue;

                distributeChoreYield(player, child);
            }
        }
    }

    private void distributeChoreYield(ServerPlayer player, ChildProfile child) {
        switch (child.chore) {
            case FARMING -> {
                player.getInventory().add(new ItemStack(Items.WHEAT, 4));
                player.getInventory().add(new ItemStack(Items.CARROT, 3));
                player.displayClientMessage(Component.literal("§a🌾 " + child.name + " ha cosechado +4 Trigo y +3 Zanahorias en la granja familiar."), false);
            }
            case FISHING -> {
                player.getInventory().add(new ItemStack(Items.COD, 2));
                player.getInventory().add(new ItemStack(Items.SALMON, 1));
                player.displayClientMessage(Component.literal("§b🎣 " + child.name + " pescó +2 Bacalaos y +1 Salmón en el río cercano."), false);
            }
            case MINING -> {
                player.getInventory().add(new ItemStack(Items.COAL, 8));
                player.getInventory().add(new ItemStack(Items.RAW_IRON, 3));
                player.displayClientMessage(Component.literal("§7⛏️ " + child.name + " recolectó +8 Carbón y +3 Hierro en las canteras."), false);
            }
            case GUARD -> {
                player.displayClientMessage(Component.literal("§6🛡️ " + child.name + " reporta: El perímetro del hogar se encuentra seguro y sin amenazas."), false);
            }
            default -> {}
        }
        child.lastChoreYield = System.currentTimeMillis();
        setDirty();
    }
}

