package com.sammwy.peralove.event;

import com.sammwy.peralove.social.SocialStatsManager;
import com.sammwy.peralove.social.StatType;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.BabyEntitySpawnEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class SocialStatsEvents {

    private final Map<UUID, Long> lastStyleTick = new HashMap<>();

    @SubscribeEvent
    public void onLivingDeath(LivingDeathEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer player) {
            if (event.getEntity() instanceof EnderDragon || event.getEntity() instanceof WitherBoss) {
                SocialStatsManager.get().addExp(player, StatType.BRAVERY, 200);
            } else if (event.getEntity() instanceof Enemy) {
                SocialStatsManager.get().addExp(player, StatType.BRAVERY, 15);
            }
        }
    }

    @SubscribeEvent
    public void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide()) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        ItemStack held = event.getItemStack();

        // 1. Feeding / Caring for Animals -> Empathy
        if (event.getTarget() instanceof Animal) {
            if (held.is(Items.WHEAT) || held.is(Items.CARROT) || held.is(Items.POTATO) || held.is(Items.WHEAT_SEEDS) || held.is(Items.SWEET_BERRIES)) {
                SocialStatsManager.get().addExp(player, StatType.EMPATHY, 12);
            }
        }

        // 2. Trading with Villagers -> Eloquence & Charisma
        if (event.getTarget() instanceof Villager) {
            SocialStatsManager.get().addExp(player, StatType.ELOQUENCE, 8);
        }
    }

    @SubscribeEvent
    public void onAnimalBreeding(BabyEntitySpawnEvent event) {
        if (event.getCausedByPlayer() instanceof ServerPlayer player) {
            SocialStatsManager.get().addExp(player, StatType.EMPATHY, 25);
        }
    }

    @SubscribeEvent
    public void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (event.getLevel().isClientSide()) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        ItemStack stack = event.getItemStack();
        if (stack.is(Items.WRITTEN_BOOK) || stack.is(Items.WRITABLE_BOOK)) {
            SocialStatsManager.get().addExp(player, StatType.ELOQUENCE, 15);
        } else if (stack.is(Items.COOKIE) || stack.is(Items.PUMPKIN_PIE) || stack.is(Items.HONEY_BOTTLE)) {
            SocialStatsManager.get().addExp(player, StatType.EMPATHY, 5);
        }
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.player instanceof ServerPlayer player)) return;

        long now = System.currentTimeMillis();
        long last = lastStyleTick.getOrDefault(player.getUUID(), 0L);
        // Check every 30 seconds for passive Style & Charisma from gear
        if (now - last < 30000L) return;
        lastStyleTick.put(player.getUUID(), now);

        int stylePoints = 0;
        int charismaPoints = 0;

        for (ItemStack armor : player.getArmorSlots()) {
            if (!armor.isEmpty() && armor.getItem() instanceof ArmorItem aItem) {
                if (aItem.getMaterial().getName().contains("netherite") || aItem.getMaterial().getName().contains("diamond")) {
                    stylePoints += 5;
                }
                if (armor.hasTag() && armor.getTag().contains("Trim")) {
                    stylePoints += 10;
                    charismaPoints += 5;
                }
            }
        }

        ItemStack main = player.getMainHandItem();
        if (main.is(Items.CLOCK) || main.is(Items.COMPASS) || main.is(Items.EMERALD) || main.is(Items.GOLD_INGOT)) {
            stylePoints += 5;
        }

        if (stylePoints > 0) {
            SocialStatsManager.get().addExp(player, StatType.STYLE, stylePoints);
        }
        if (charismaPoints > 0) {
            SocialStatsManager.get().addExp(player, StatType.CHARISMA, charismaPoints);
        }
    }
}

