package com.sammwy.peralove.event;

import com.sammwy.peralove.PeraLoveMod;
import com.sammwy.peralove.relationship.DereType;
import com.sammwy.peralove.relationship.NpcProfile;
import com.sammwy.peralove.relationship.RelationshipManager;
import com.sammwy.peralove.relationship.RelationshipTier;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class PeraLoveWorldEvents {

    @SubscribeEvent
    public void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        if (event.getLevel().isClientSide()) return;

        Entity target = event.getTarget();
        if (!(target instanceof Villager villager)) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        ServerLevel level = (ServerLevel) event.getLevel();
        ItemStack held = event.getItemStack();
        String itemReg = held.getItem().getDescriptionId().toLowerCase();

        NpcProfile profile = RelationshipManager.get().getOrCreateVillagerProfile(villager);

        // 1. Give Bouquet
        if (held.is(PeraLoveMod.BOUQUET.get())) {
            event.setCanceled(true);
            consumeItem(player, held);
            profile.addAffection(10);
            playAffectionFeedback(level, villager, player, profile, "un hermoso ramo de flores", 10);
            RelationshipManager.get().syncToPlayer(player);
            return;
        }

        // 2. Give Chocolate Box
        if (held.is(PeraLoveMod.CHOCOLATE_BOX.get())) {
            event.setCanceled(true);
            consumeItem(player, held);
            profile.addAffection(12);
            playAffectionFeedback(level, villager, player, profile, "una caja de bombones artesanales", 12);
            RelationshipManager.get().syncToPlayer(player);
            return;
        }

        // 3. Give Love Letter
        if (held.is(PeraLoveMod.LOVE_LETTER.get())) {
            event.setCanceled(true);
            consumeItem(player, held);
            profile.addAffection(15);
            playAffectionFeedback(level, villager, player, profile, "una carta de amor perfumada", 15);
            RelationshipManager.get().syncToPlayer(player);
            return;
        }

        // 4. Propose with Engagement Ring
        if (held.is(PeraLoveMod.ENGAGEMENT_RING.get())) {
            event.setCanceled(true);
            if (profile.affection >= 60) {
                consumeItem(player, held);
                profile.addAffection(25);
                level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, villager.getX(), villager.getY() + 1.2, villager.getZ(), 25, 0.4, 0.6, 0.4, 0.1);
                level.playSound(null, villager.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.NEUTRAL, 1.2f, 1.0f);
                level.playSound(null, villager.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.NEUTRAL, 1.0f, 1.2f);

                String msg = "💍 ¡" + profile.getFullName() + " ha aceptado tu propuesta de matrimonio! Ahora están comprometidos.";
                player.displayClientMessage(Component.literal("§6" + msg), true);
                level.getServer().getPlayerList().broadcastSystemMessage(
                        Component.literal("§d💍 ¡" + player.getName().getString() + " y " + profile.getFullName() + " se han comprometido!"),
                        false
                );
            } else {
                level.playSound(null, villager.blockPosition(), SoundEvents.VILLAGER_NO, SoundSource.NEUTRAL, 1.0f, 1.0f);
                player.displayClientMessage(Component.literal("§c" + profile.name + " dice: '¡Apenas nos conocemos! Debemos pasar más tiempo juntos...' (Requiere 60❤️ en PeraMatch)"), true);
            }
            RelationshipManager.get().syncToPlayer(player);
            return;
        }

        // 5. Marriage with Wedding Ring
        if (held.is(PeraLoveMod.WEDDING_RING.get())) {
            event.setCanceled(true);
            if (profile.getTier() == RelationshipTier.BETROTHED || profile.affection >= 80) {
                consumeItem(player, held);
                profile.affection = 100;
                level.sendParticles(ParticleTypes.HEART, villager.getX(), villager.getY() + 1.4, villager.getZ(), 40, 0.6, 0.8, 0.6, 0.05);
                level.playSound(null, villager.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.NEUTRAL, 1.5f, 0.9f);
                level.playSound(null, villager.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.NEUTRAL, 1.2f, 1.0f);

                player.displayClientMessage(Component.literal("§a💒 ¡Ahora estás oficialmente casado/a con " + profile.getFullName() + "!"), true);
                level.getServer().getPlayerList().broadcastSystemMessage(
                        Component.literal("§6💒 ¡CAMPANAS DE BODA! §d¡" + player.getName().getString() + " y " + profile.getFullName() + " han contraído matrimonio en sagrado enlace!"),
                        false
                );
            } else {
                level.playSound(null, villager.blockPosition(), SoundEvents.VILLAGER_NO, SoundSource.NEUTRAL, 1.0f, 1.0f);
                player.displayClientMessage(Component.literal("§cPrimero debes formalizar el compromiso entregando un Anillo de Compromiso."), true);
            }
            RelationshipManager.get().syncToPlayer(player);
            return;
        }

        // 6. Scan Villager with PeraPhone
        if (itemReg.contains("phone") || itemReg.contains("telefone") || itemReg.contains("celular")) {
            event.setCanceled(true);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, villager.getX(), villager.getY() + 1.2, villager.getZ(), 15, 0.3, 0.5, 0.3, 0.02);
            level.sendParticles(ParticleTypes.END_ROD, villager.getX(), villager.getY() + 1.0, villager.getZ(), 10, 0.2, 0.4, 0.2, 0.02);
            level.playSound(null, villager.blockPosition(), SoundEvents.ARROW_HIT_PLAYER, SoundSource.NEUTRAL, 1.0f, 1.4f);

            String badgeText = (profile.dereType != null && profile.dereType != DereType.NONE) ? " [" + profile.dereType.badge + "]" : "";
            player.displayClientMessage(Component.literal("§6[PeraMatch] §a¡Escaneado exitoso! §f" + profile.getFullName() + badgeText + " §7(" + profile.archetype.label + ") añadido a tu lista."), false);
            RelationshipManager.get().syncToPlayer(player);
        }
    }

    private void consumeItem(ServerPlayer player, ItemStack stack) {
        if (!player.isCreative()) {
            stack.shrink(1);
        }
    }

    private void playAffectionFeedback(ServerLevel level, Villager villager, ServerPlayer player, NpcProfile profile, String giftName, int delta) {
        level.sendParticles(ParticleTypes.HEART, villager.getX(), villager.getY() + 1.2, villager.getZ(), 12, 0.4, 0.4, 0.4, 0.05);
        level.playSound(null, villager.blockPosition(), SoundEvents.VILLAGER_YES, SoundSource.NEUTRAL, 1.0f, 1.1f);
        level.playSound(null, villager.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.NEUTRAL, 1.0f, 1.3f);

        String badge = (profile.dereType != null && profile.dereType != DereType.NONE) ? " " + profile.dereType.badge : "";
        player.displayClientMessage(
                Component.literal("§d❤ Le has entregado " + giftName + " a " + profile.name + badge + ". ¡Afecto +" + delta + "! (" + profile.affection + "/100❤️ - " + profile.getTier().label + ")"),
                true
        );
    }
}

