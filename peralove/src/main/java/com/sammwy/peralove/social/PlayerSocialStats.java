package com.sammwy.peralove.social;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

public class PlayerSocialStats {

    public int charisma = 1;
    public int charismaExp = 0;

    public int eloquence = 1;
    public int eloquenceExp = 0;

    public int bravery = 1;
    public int braveryExp = 0;

    public int empathy = 1;
    public int empathyExp = 0;

    public int style = 1;
    public int styleExp = 0;

    public static final int MAX_LEVEL = 10;

    public PlayerSocialStats() {}

    public int getExpNeeded(int level) {
        return Math.min(1000, level * 100);
    }

    public int getLevel(StatType type) {
        return switch (type) {
            case CHARISMA -> charisma;
            case ELOQUENCE -> eloquence;
            case BRAVERY -> bravery;
            case EMPATHY -> empathy;
            case STYLE -> style;
        };
    }

    public int getExp(StatType type) {
        return switch (type) {
            case CHARISMA -> charismaExp;
            case ELOQUENCE -> eloquenceExp;
            case BRAVERY -> braveryExp;
            case EMPATHY -> empathyExp;
            case STYLE -> styleExp;
        };
    }

    public void addExp(StatType type, int amount, ServerPlayer player) {
        if (amount <= 0) return;

        switch (type) {
            case CHARISMA -> {
                if (charisma >= MAX_LEVEL) return;
                charismaExp += amount;
                while (charismaExp >= getExpNeeded(charisma) && charisma < MAX_LEVEL) {
                    charismaExp -= getExpNeeded(charisma);
                    charisma++;
                    onLevelUp(type, charisma, player);
                }
            }
            case ELOQUENCE -> {
                if (eloquence >= MAX_LEVEL) return;
                eloquenceExp += amount;
                while (eloquenceExp >= getExpNeeded(eloquence) && eloquence < MAX_LEVEL) {
                    eloquenceExp -= getExpNeeded(eloquence);
                    eloquence++;
                    onLevelUp(type, eloquence, player);
                }
            }
            case BRAVERY -> {
                if (bravery >= MAX_LEVEL) return;
                braveryExp += amount;
                while (braveryExp >= getExpNeeded(bravery) && bravery < MAX_LEVEL) {
                    braveryExp -= getExpNeeded(bravery);
                    bravery++;
                    onLevelUp(type, bravery, player);
                }
            }
            case EMPATHY -> {
                if (empathy >= MAX_LEVEL) return;
                empathyExp += amount;
                while (empathyExp >= getExpNeeded(empathy) && empathy < MAX_LEVEL) {
                    empathyExp -= getExpNeeded(empathy);
                    empathy++;
                    onLevelUp(type, empathy, player);
                }
            }
            case STYLE -> {
                if (style >= MAX_LEVEL) return;
                styleExp += amount;
                while (styleExp >= getExpNeeded(style) && style < MAX_LEVEL) {
                    styleExp -= getExpNeeded(style);
                    style++;
                    onLevelUp(type, style, player);
                }
            }
        }
    }

    private void onLevelUp(StatType type, int newLevel, ServerPlayer player) {
        if (player == null) return;
        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0f, 1.2f);
        player.displayClientMessage(
                Component.literal("§6" + type.icon + " ¡Subiste de nivel en §e" + type.label + " §6al Nivel §a" + newLevel + "§6! (" + type.perkDescription + ")"),
                true
        );
    }

    public int getTotalLevel() {
        return charisma + eloquence + bravery + empathy + style;
    }

    public String getPrestigeTitle() {
        int total = getTotalLevel();
        if (total >= 45) return "🌟 Leyenda Suprema del Romance";
        if (total >= 35) return "👑 Caballero de Honor & Galán";
        if (total >= 25) return "✨ Pretendiente Carismático";
        if (total >= 15) return "🌹 Aventurero Encantador";
        return "🌱 Principiante en Citas";
    }

    public CompoundTag toNbt() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("charisma", charisma);
        tag.putInt("charismaExp", charismaExp);
        tag.putInt("eloquence", eloquence);
        tag.putInt("eloquenceExp", eloquenceExp);
        tag.putInt("bravery", bravery);
        tag.putInt("braveryExp", braveryExp);
        tag.putInt("empathy", empathy);
        tag.putInt("empathyExp", empathyExp);
        tag.putInt("style", style);
        tag.putInt("styleExp", styleExp);
        return tag;
    }

    public static PlayerSocialStats fromNbt(CompoundTag tag) {
        PlayerSocialStats stats = new PlayerSocialStats();
        stats.charisma = Math.max(1, tag.getInt("charisma"));
        stats.charismaExp = tag.getInt("charismaExp");
        stats.eloquence = Math.max(1, tag.getInt("eloquence"));
        stats.eloquenceExp = tag.getInt("eloquenceExp");
        stats.bravery = Math.max(1, tag.getInt("bravery"));
        stats.braveryExp = tag.getInt("braveryExp");
        stats.empathy = Math.max(1, tag.getInt("empathy"));
        stats.empathyExp = tag.getInt("empathyExp");
        stats.style = Math.max(1, tag.getInt("style"));
        stats.styleExp = tag.getInt("styleExp");
        return stats;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(charisma);
        buf.writeVarInt(charismaExp);
        buf.writeVarInt(eloquence);
        buf.writeVarInt(eloquenceExp);
        buf.writeVarInt(bravery);
        buf.writeVarInt(braveryExp);
        buf.writeVarInt(empathy);
        buf.writeVarInt(empathyExp);
        buf.writeVarInt(style);
        buf.writeVarInt(styleExp);
    }

    public static PlayerSocialStats decode(FriendlyByteBuf buf) {
        PlayerSocialStats stats = new PlayerSocialStats();
        stats.charisma = buf.readVarInt();
        stats.charismaExp = buf.readVarInt();
        stats.eloquence = buf.readVarInt();
        stats.eloquenceExp = buf.readVarInt();
        stats.bravery = buf.readVarInt();
        stats.braveryExp = buf.readVarInt();
        stats.empathy = buf.readVarInt();
        stats.empathyExp = buf.readVarInt();
        stats.style = buf.readVarInt();
        stats.styleExp = buf.readVarInt();
        return stats;
    }
}

