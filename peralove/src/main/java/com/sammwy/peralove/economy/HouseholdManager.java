package com.sammwy.peralove.economy;

import com.sammwy.peralove.relationship.DereType;
import com.sammwy.peralove.relationship.NpcProfile;
import com.sammwy.peralove.relationship.RelationshipManager;
import com.sammwy.peralove.relationship.RelationshipTier;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class HouseholdManager {

    private static final HouseholdManager INSTANCE = new HouseholdManager();

    public static HouseholdManager get() {
        return INSTANCE;
    }

    private final Set<UUID> processedToday = new HashSet<>();
    private long lastDayNumber = -1;

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        net.minecraft.server.MinecraftServer server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server == null) return;

        net.minecraft.server.level.ServerLevel overworld = server.overworld();
        if (overworld == null) return;

        long dayNumber = overworld.getDayTime() / 24000L;
        if (dayNumber != lastDayNumber) {
            lastDayNumber = dayNumber;
            processedToday.clear();
        }

        // Trigger allowance payout near dawn (daytime 500-700)
        long timeInDay = overworld.getDayTime() % 24000L;
        if (timeInDay >= 500 && timeInDay <= 600) {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (processedToday.contains(player.getUUID())) continue;

                for (NpcProfile npc : RelationshipManager.get().getMatchedProfiles()) {
                    if (npc.getTier() == RelationshipTier.SPOUSE) {
                        processedToday.add(player.getUUID());
                        distributeAllowance(player, npc);
                        break;
                    }
                }
            }
        }
    }

    private void distributeAllowance(ServerPlayer player, NpcProfile spouse) {
        int amount = 10;
        String reason = "Aportación al hogar";

        switch (spouse.archetype) {
            case MERCHANT -> {
                amount += 15;
                reason = "Ganancias de la tienda local";
            }
            case ALCHEMIST -> {
                amount += 10;
                reason = "Venta de pociones medicinales";
            }
            case BLACKSMITH -> {
                amount += 8;
                reason = "Forja y mantenimiento de herramientas";
            }
            case MINER -> {
                amount += 7;
                reason = "Extracción de minerales en cuevas";
            }
            case FARMER -> {
                amount += 6;
                reason = "Cosecha de cultivos y productos de granja";
            }
            case BARD -> {
                amount += 6;
                reason = "Propinas y recitales en la taberna";
            }
            case WARRIOR -> {
                amount += 8;
                reason = "Recompensa por patrullar el perímetro";
            }
            case SCHOLAR -> {
                amount += 5;
                reason = "Traducción de manuscritos antiguos";
            }
        }

        if (spouse.dereType == DereType.HIMEDERE) {
            amount += 12;
            reason = "Rendimientos de la herencia aristocrática";
        } else if (spouse.dereType == DereType.YANDERE) {
            amount += 15;
            reason = "¡Todos mis ahorros dedicados a ti, mi amor!";
        }

        boolean deposited = HouseholdFinanceBridge.depositSpouseAllowance(player, spouse.name, amount, reason);
        if (!deposited) {
            // Fallback: Drop physical emeralds
            player.getInventory().add(new ItemStack(Items.EMERALD, amount));
            player.displayClientMessage(
                    Component.literal("§d❤ Presupuesto familiar: Tu cónyuge §f" + spouse.name + " §daportó §a+" + amount + " Esmeraldas §d(" + reason + ")."),
                    false
            );
        }
    }
}

