package com.sammwy.retrocraftcinebloco.call;

import com.sammwy.retrocraftcinebloco.RetrocraftCineBlocoMod;
import de.maxhenkel.voicechat.api.ForgeVoicechatPlugin;
import de.maxhenkel.voicechat.api.Position;
import de.maxhenkel.voicechat.api.ServerPlayer;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.events.ClientReceiveSoundEvent;
import de.maxhenkel.voicechat.api.events.ClientSoundEvent;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;
import de.maxhenkel.voicechat.api.events.VoicechatServerStoppedEvent;
import de.maxhenkel.voicechat.api.packets.LocationalSoundPacket;
import de.maxhenkel.voicechat.api.packets.MicrophonePacket;
import de.maxhenkel.voicechat.api.packets.StaticSoundPacket;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

import java.util.Collection;
import java.util.UUID;

/**
 * Native Simple Voice Chat plugin for PeraPhone Voice & Video Calls.
 * Routes full-duplex encrypted static audio between all participants in an active call,
 * projects 3D locational audio around participants who enable Speakerphone,
 * enforces in-call Mute, and feeds PCM audio to the client-side WAV CallAudioRecorder.
 */
@ForgeVoicechatPlugin
public final class PeraCallVoicePlugin implements VoicechatPlugin {

    public static final String PLUGIN_ID = RetrocraftCineBlocoMod.MOD_ID + "_calls";
    private static final float SPEAKERPHONE_RANGE = 12.0f;

    /**
     * Thread-local marker indicating our plugin is currently dispatching an authorized
     * call audio packet (used by PhoneVoicePluginMixin to coexist safely with MobileNetworks).
     */
    private static final ThreadLocal<Boolean> FORWARDING = ThreadLocal.withInitial(() -> Boolean.FALSE);

    public static boolean isForwarding() {
        return Boolean.TRUE.equals(FORWARDING.get());
    }

    @Override
    public String getPluginId() {
        return PLUGIN_ID;
    }

    @Override
    public void registerEvents(EventRegistration registration) {
        // Server-side call routing (priority higher than default so calls route cleanly)
        registration.registerEvent(MicrophonePacketEvent.class, this::onServerMicrophone, 1500);
        registration.registerEvent(VoicechatServerStoppedEvent.class, this::onServerStopped);

        // Client-side audio recording & mute enforcement
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
            registration.registerEvent(ClientSoundEvent.class, PeraCallVoicePlugin::onClientMicSound, 1500);
            registration.registerEvent(ClientReceiveSoundEvent.StaticSound.class, PeraCallVoicePlugin::onClientReceiveStatic, 1500);
        });
    }

    private void onServerStopped(VoicechatServerStoppedEvent event) {
        CallManager.get().clearAll();
    }

    private void onServerMicrophone(MicrophonePacketEvent event) {
        VoicechatConnection senderConn = event.getSenderConnection();
        if (senderConn == null || senderConn.getPlayer() == null) return;

        UUID senderId = senderConn.getPlayer().getUuid();
        CallManager.VoiceRouteSnapshot route = CallManager.get().getVoiceRoute(senderId);
        if (route == null) return;

        // If player is muted inside the PeraPhone call, drop audio transmission
        if (route.senderMuted()) {
            event.cancel();
            return;
        }

        VoicechatServerApi api = event.getVoicechat();
        MicrophonePacket micPacket = event.getPacket();
        byte[] opusData = micPacket.getOpusEncodedData();
        if (opusData == null || opusData.length == 0) return;

        FORWARDING.set(Boolean.TRUE);
        try {
            // 1. Send crystal-clear static audio directly to every other participant in the call
            for (UUID recipientId : route.recipients()) {
                VoicechatConnection recvConn = api.getConnectionOf(recipientId);
                if (recvConn == null || !recvConn.isConnected()) continue;

                StaticSoundPacket staticPacket = micPacket.staticSoundPacketBuilder()
                        .channelId(route.callId())
                        .sender(senderId)
                        .opusEncodedData(opusData)
                        .build();

                api.sendStaticSoundPacketTo(recvConn, staticPacket);
            }

            // 2. If any recipient has Speakerphone ON, broadcast 3D locational audio around them
            if (!route.speakerLocations().isEmpty()) {
                for (CallManager.SpeakerLocation speakerLoc : route.speakerLocations()) {
                    VoicechatConnection listenerConn = api.getConnectionOf(speakerLoc.listenerId());
                    if (listenerConn == null || listenerConn.getPlayer() == null) continue;

                    ServerPlayer listenerVcPlayer = listenerConn.getPlayer();
                    Position pos = api.createPosition(speakerLoc.x(), speakerLoc.y(), speakerLoc.z());

                    Collection<ServerPlayer> nearby = api.getPlayersInRange(
                            listenerVcPlayer.getServerLevel(),
                            pos,
                            SPEAKERPHONE_RANGE
                    );

                    for (ServerPlayer nearPlayer : nearby) {
                        UUID nearId = nearPlayer.getUuid();
                        // Skip the sender and players who already receive the direct static call audio
                        if (nearId.equals(senderId) || route.recipients().contains(nearId)) continue;

                        VoicechatConnection nearConn = api.getConnectionOf(nearId);
                        if (nearConn == null || !nearConn.isConnected()) continue;

                        LocationalSoundPacket locPacket = micPacket.locationalSoundPacketBuilder()
                                .channelId(route.callId())
                                .sender(senderId)
                                .opusEncodedData(opusData)
                                .position(pos)
                                .distance(SPEAKERPHONE_RANGE)
                                .build();

                        api.sendLocationalSoundPacketTo(nearConn, locPacket);
                    }
                }
            }
        } catch (Throwable ignored) {
        } finally {
            FORWARDING.set(Boolean.FALSE);
        }
    }

    private static void onClientMicSound(ClientSoundEvent event) {
        try {
            com.sammwy.retrocraftcinebloco.client.call.CallClientManager mgr =
                    com.sammwy.retrocraftcinebloco.client.call.CallClientManager.get();
            if (!mgr.isInActiveCall()) return;

            if (mgr.isLocalMuted()) {
                event.cancel();
                return;
            }

            short[] pcm = event.getRawAudio();
            if (pcm != null && pcm.length > 0) {
                mgr.onLocalMicAudio(pcm);
            }
        } catch (Throwable ignored) {
        }
    }

    private static void onClientReceiveStatic(ClientReceiveSoundEvent.StaticSound event) {
        try {
            com.sammwy.retrocraftcinebloco.client.call.CallClientManager mgr =
                    com.sammwy.retrocraftcinebloco.client.call.CallClientManager.get();
            if (!mgr.isInActiveCall()) return;

            short[] pcm = event.getRawAudio();
            if (pcm != null && pcm.length > 0) {
                mgr.onRemoteCallAudio(event.getId(), pcm);
            }
        } catch (Throwable ignored) {
        }
    }
}
