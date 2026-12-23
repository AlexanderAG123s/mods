package com.sammwy.retrocraftcinebloco.client.peraos;

import de.maxhenkel.voicechat.voice.client.ClientManager;
import de.maxhenkel.voicechat.voice.client.ClientVoicechat;

import java.util.UUID;

/**
 * Safe client bridge to Simple Voice Chat's audio and talking status.
 */
public final class VoiceChatBridge {

    private VoiceChatBridge() {}

    public static boolean isTalking(UUID uuid) {
        try {
            if (uuid == null) return false;
            ClientVoicechat client = ClientManager.getClient();
            if (client != null && client.getTalkCache() != null) {
                return client.getTalkCache().isTalking(uuid);
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    public static boolean isMuted() {
        try {
            if (ClientManager.getPlayerStateManager() != null) {
                return ClientManager.getPlayerStateManager().isMuted();
            }
        } catch (Throwable ignored) {
        }
        return false;
    }
}

