package com.sammwy.retrocraftcinebloco.chat;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

import java.util.function.Supplier;

public enum NotificationTone {
    WHATSAPP("WhatsApp Clásico", () -> SoundEvents.NOTE_BLOCK_BELL.get(), 1.8f),
    MARIMBA("Apple Marimba", () -> SoundEvents.NOTE_BLOCK_CHIME.get(), 1.2f),
    ARCADE_PLING("Arcade Retro", () -> SoundEvents.NOTE_BLOCK_PLING.get(), 1.5f),
    CRYSTAL("Cristal Amatista", () -> SoundEvents.AMETHYST_BLOCK_CHIME, 1.0f),
    POP("Pop Burbuja", () -> SoundEvents.NOTE_BLOCK_HARP.get(), 1.6f);

    public final String label;
    public final Supplier<SoundEvent> soundSupplier;
    public final float pitch;

    NotificationTone(String label, Supplier<SoundEvent> soundSupplier, float pitch) {
        this.label = label;
        this.soundSupplier = soundSupplier;
        this.pitch = pitch;
    }

    public SoundEvent getSound() {
        return soundSupplier.get();
    }
}

