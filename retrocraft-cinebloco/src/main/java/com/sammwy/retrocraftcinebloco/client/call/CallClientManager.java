package com.sammwy.retrocraftcinebloco.client.call;

import com.mojang.blaze3d.platform.NativeImage;
import com.sammwy.retrocraftcinebloco.RetrocraftCineBlocoMod;
import com.sammwy.retrocraftcinebloco.call.CallModels;
import com.sammwy.retrocraftcinebloco.client.hud.DynamicIslandHud;
import com.sammwy.retrocraftcinebloco.network.BridgeNetworking;
import com.sammwy.retrocraftcinebloco.network.CallActionPacket;
import com.sammwy.retrocraftcinebloco.network.VideoCallFramePacket;
import dev.cinebloco.client.peraos.Galeria;
import dev.cinebloco.client.peraos.Selfie;
import dev.cinebloco.client.peraos.Visor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Client-side controller for PeraPhone Simple Voice Chat & Live Video Calls.
 * Handles:
 * - Call state synchronization, timer, ringtone, ringback, and DTMF sounds
 * - Live video frame capture via CineBloco Visor & Selfie (front/rear camera)
 * - Off-thread JPEG compression/decompression & DynamicTexture management
 * - Real WAV audio recording via CallAudioRecorder
 * - Scheduled call reminders with Dynamic Island alerts
 */
public final class CallClientManager {

    private static final CallClientManager INSTANCE = new CallClientManager();

    public static CallClientManager get() {
        return INSTANCE;
    }

    public static final class CallRecord {
        public final String name;
        public final String number;
        public final UUID peerId;
        public final boolean incoming;
        public final boolean missed;
        public final boolean wasVideo;
        public final long durationMs;
        public final long timestamp;

        public CallRecord(String name, String number, UUID peerId, boolean incoming, boolean missed, boolean wasVideo, long durationMs) {
            this.name = name;
            this.number = number;
            this.peerId = peerId;
            this.incoming = incoming;
            this.missed = missed;
            this.wasVideo = wasVideo;
            this.durationMs = durationMs;
            this.timestamp = System.currentTimeMillis();
        }
    }

    public static final class ScheduledReminder {
        public final String id = UUID.randomUUID().toString();
        public final UUID targetId;
        public final String targetName;
        public final long triggerAtMs;
        public final String note;

        public ScheduledReminder(UUID targetId, String targetName, long triggerAtMs, String note) {
            this.targetId = targetId;
            this.targetName = targetName;
            this.triggerAtMs = triggerAtMs;
            this.note = note;
        }
    }

    public static final class RemoteVideoStream {
        public ResourceLocation textureId;
        public DynamicTexture texture;
        public int width;
        public int height;
        public boolean frontCamera;
        public long lastFrameMs;
    }

    private static final long FRAME_CAPTURE_INTERVAL_MS = 125L; // ~8 FPS smooth video stream
    private static final int STREAM_W = 96;
    private static final int STREAM_H = 128;

    private final ExecutorService videoCodecExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread th = new Thread(r, "PeraPhone-VideoCodec");
        th.setDaemon(true);
        return th;
    });

    private final AtomicBoolean captureInFlight = new AtomicBoolean(false);
    private final CallAudioRecorder audioRecorder = new CallAudioRecorder();

    // Synced state
    private volatile CallModels.CallSessionView currentView = CallModels.CallSessionView.EMPTY;
    private volatile long viewSyncedAtMs = 0L;
    private volatile String ownPhoneNumber = "";
    private volatile List<CallModels.ContactEntry> contacts = Collections.emptyList();

    // Local transient call controls
    private volatile boolean ringtoneSilenced = false;
    private volatile boolean localVideoActive = false;
    private volatile boolean frontCamera = true;
    private volatile UUID pendingAutoOpenCallId = null;
    private volatile UUID lastPoppedCallId = null;
    private volatile String lastEndedBanner = "";
    private volatile long lastEndedUntilMs = 0L;

    // Video frame streaming & textures
    private long lastCaptureAttemptMs = 0L;
    private final Map<UUID, RemoteVideoStream> remoteStreams = new ConcurrentHashMap<>();
    private final Map<UUID, Long> remoteSpeakingUntilMs = new ConcurrentHashMap<>();

    // Audio chime timers
    private long lastRingToneMs = 0L;
    private int ringStep = 0;

    // History, favorites, reminders
    private final List<CallRecord> recentCalls = new ArrayList<>();
    private final Set<UUID> favoriteIds = new LinkedHashSet<>();
    private final List<ScheduledReminder> reminders = new ArrayList<>();

    private CallClientManager() {}

    // =========================================================================
    // STATE ACCESSORS
    // =========================================================================

    public CallModels.CallSessionView getView() {
        return currentView;
    }

    public String getOwnPhoneNumber() {
        if (ownPhoneNumber != null && !ownPhoneNumber.isEmpty()) return ownPhoneNumber;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            return CallModels.formatPhoneNumber(mc.player.getUUID());
        }
        return "00 00 0000";
    }

    public List<CallModels.ContactEntry> getContacts() {
        return contacts;
    }

    public List<CallRecord> getRecentCalls() {
        return recentCalls;
    }

    public Set<UUID> getFavoriteIds() {
        return favoriteIds;
    }

    public List<ScheduledReminder> getReminders() {
        return reminders;
    }

    public CallAudioRecorder getRecorder() {
        return audioRecorder;
    }

    public boolean isIncoming() {
        return currentView != null && currentView.state() == CallModels.CallState.INCOMING;
    }

    public boolean isOutgoing() {
        return currentView != null && currentView.state() == CallModels.CallState.OUTGOING;
    }

    public boolean isInActiveCall() {
        return currentView != null && currentView.state() == CallModels.CallState.ACTIVE;
    }

    public boolean isInAnyCall() {
        return isIncoming() || isOutgoing() || isInActiveCall();
    }

    public boolean isRingtoneSilenced() {
        return ringtoneSilenced;
    }

    public void toggleSilentRingtone() {
        ringtoneSilenced = !ringtoneSilenced;
    }

    public boolean isLocalMuted() {
        CallModels.ParticipantInfo self = getSelfParticipant();
        return self != null && self.muted();
    }

    public boolean isLocalSpeaker() {
        CallModels.ParticipantInfo self = getSelfParticipant();
        return self != null && self.speaker();
    }

    public boolean isLocalVideoEnabled() {
        CallModels.ParticipantInfo self = getSelfParticipant();
        return self != null ? self.videoEnabled() : localVideoActive;
    }

    public boolean isFrontCamera() {
        return frontCamera;
    }

    public String getLastEndedBanner() {
        return System.currentTimeMillis() < lastEndedUntilMs ? lastEndedBanner : "";
    }

    public UUID getSelfId() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null ? mc.player.getUUID() : null;
    }

    public CallModels.ParticipantInfo getSelfParticipant() {
        return currentView != null ? currentView.findSelf(getSelfId()) : null;
    }

    public long getLiveElapsedMs() {
        if (currentView == null || currentView.state() != CallModels.CallState.ACTIVE) return 0L;
        long delta = Math.max(0L, System.currentTimeMillis() - viewSyncedAtMs);
        return currentView.elapsedMillis() + delta;
    }

    public String getFormattedTimer() {
        if (isOutgoing()) return "Llamando...";
        if (isIncoming()) return "Entrante";
        return CallModels.formatCallDuration(getLiveElapsedMs());
    }

    public boolean isPeerSpeaking(UUID peerId) {
        if (peerId == null) return false;
        Long until = remoteSpeakingUntilMs.get(peerId);
        if (until != null && System.currentTimeMillis() < until) return true;
        return com.sammwy.retrocraftcinebloco.client.peraos.VoiceChatBridge.isTalking(peerId);
    }

    public boolean shouldAutoOpenPhone() {
        return pendingAutoOpenCallId != null && isIncoming();
    }

    public void consumeAutoOpenPhone() {
        pendingAutoOpenCallId = null;
    }

    public RemoteVideoStream getPrimaryRemoteVideo() {
        UUID self = getSelfId();
        if (currentView == null) return null;
        long now = System.currentTimeMillis();
        for (CallModels.ParticipantInfo p : currentView.getPeers(self)) {
            if (!p.videoEnabled()) continue;
            RemoteVideoStream s = remoteStreams.get(p.id());
            if (s != null && s.textureId != null && now - s.lastFrameMs < 5000L) {
                return s;
            }
        }
        return null;
    }

    public RemoteVideoStream getRemoteVideo(UUID peerId) {
        if (peerId == null) return null;
        RemoteVideoStream s = remoteStreams.get(peerId);
        if (s != null && s.textureId != null && System.currentTimeMillis() - s.lastFrameMs < 5000L) {
            return s;
        }
        return null;
    }

    // =========================================================================
    // USER ACTIONS (Dispatched to server)
    // =========================================================================

    public void requestSync() {
        BridgeNetworking.sendToServer(CallActionPacket.requestSync());
    }

    public void dial(UUID targetId, boolean withVideo) {
        if (targetId == null) return;
        localVideoActive = withVideo;
        frontCamera = true;
        ringtoneSilenced = false;
        BridgeNetworking.sendToServer(CallActionPacket.dial(targetId, withVideo));
    }

    public void answer(boolean withVideo) {
        if (currentView == null || currentView.isEmpty()) return;
        localVideoActive = withVideo;
        frontCamera = true;
        ringtoneSilenced = false;
        BridgeNetworking.sendToServer(CallActionPacket.answer(currentView.callId(), withVideo));
    }

    public void decline(String reason) {
        if (currentView == null || currentView.isEmpty()) return;
        stopLocalVideoAndRecording();
        BridgeNetworking.sendToServer(CallActionPacket.decline(currentView.callId(), reason));
    }

    public void hangup() {
        stopLocalVideoAndRecording();
        BridgeNetworking.sendToServer(CallActionPacket.hangup());
    }

    public void toggleMute() {
        boolean next = !isLocalMuted();
        BridgeNetworking.sendToServer(CallActionPacket.setMute(next));
    }

    public void toggleSpeaker() {
        boolean next = !isLocalSpeaker();
        BridgeNetworking.sendToServer(CallActionPacket.setSpeaker(next));
    }

    public void toggleVideo() {
        boolean next = !isLocalVideoEnabled();
        localVideoActive = next;
        if (!next) {
            safeStopSelfie();
        }
        BridgeNetworking.sendToServer(CallActionPacket.setVideo(next, frontCamera));
    }

    public void flipCamera() {
        frontCamera = !frontCamera;
        if (!frontCamera) {
            safeStopSelfie();
        }
        if (isLocalVideoEnabled()) {
            BridgeNetworking.sendToServer(CallActionPacket.setVideo(true, frontCamera));
        }
    }

    public void addParticipant(UUID targetId) {
        if (targetId == null) return;
        BridgeNetworking.sendToServer(CallActionPacket.addParticipant(targetId));
    }

    public void pressDtmf(String digit) {
        if (digit == null || digit.isEmpty()) return;
        playDtmfTone(digit);
        if (isInActiveCall()) {
            BridgeNetworking.sendToServer(CallActionPacket.dtmfTone(digit));
        }
    }

    public void sendQuickMessage(UUID targetId, String text, boolean declineCall) {
        if (targetId == null || text == null || text.trim().isEmpty()) return;
        if (declineCall) {
            stopLocalVideoAndRecording();
        }
        BridgeNetworking.sendToServer(CallActionPacket.quickMessage(targetId, text.trim(), declineCall));
    }

    public String toggleRecording() {
        if (audioRecorder.isRecording()) {
            String saved = audioRecorder.stop();
            if (saved != null) {
                DynamicIslandHud.toast("REC", "Grabacion guardada", saved, 0xFF30D158, 120);
                return saved;
            }
            return null;
        } else {
            String peer = currentView != null ? currentView.getDisplayName(getSelfId()) : "llamada";
            boolean ok = audioRecorder.start(peer);
            if (ok) {
                // If video is active, also save a live snapshot into PeraOS Galeria!
                if (isLocalVideoEnabled() && Visor.pronto()) {
                    Visor.fotografar(img -> {
                        if (img != null) {
                            Galeria.salvar(img, ignored -> {});
                        }
                    });
                }
                DynamicIslandHud.toast("REC", "Grabando llamada", peer + " · WAV 48kHz", 0xFFFF453A, 90);
            }
            return ok ? "STARTED" : null;
        }
    }

    public void scheduleReminder(UUID targetId, String targetName, int delaySeconds) {
        long trigger = System.currentTimeMillis() + (delaySeconds * 1000L);
        String label = (delaySeconds >= 60) ? ((delaySeconds / 60) + " min") : (delaySeconds + "s");
        String note = "Devolver llamada a " + targetName;
        reminders.add(new ScheduledReminder(targetId, targetName, trigger, note));
        DynamicIslandHud.toast("ALARMA", "Recordatorio en " + label, targetName, 0xFFFFD60A, 100);
    }

    public void removeReminder(String id) {
        reminders.removeIf(r -> r.id.equals(id));
    }

    // =========================================================================
    // SERVER PACKET HANDLERS
    // =========================================================================

    public void onSyncPacket(
            CallModels.CallSessionView newView,
            String ownNum,
            List<CallModels.ContactEntry> contactList,
            String notice,
            String dtmfDigit
    ) {
        if (ownNum != null && !ownNum.isEmpty()) {
            this.ownPhoneNumber = ownNum;
        }
        if (contactList != null) {
            this.contacts = contactList;
        }

        if (dtmfDigit != null && !dtmfDigit.isEmpty()) {
            playDtmfTone(dtmfDigit);
        }

        CallModels.CallSessionView prev = this.currentView;
        CallModels.CallState prevState = prev != null ? prev.state() : CallModels.CallState.IDLE;
        CallModels.CallState nextState = newView != null ? newView.state() : CallModels.CallState.IDLE;

        // Track call history when a call ends
        if (nextState == CallModels.CallState.ENDED) {
            recordEndedCall(prev, newView);
            stopLocalVideoAndRecording();
            clearRemoteVideoStreams();
            this.ringtoneSilenced = false;
            this.pendingAutoOpenCallId = null;
            this.currentView = CallModels.CallSessionView.EMPTY;
            this.viewSyncedAtMs = System.currentTimeMillis();

            String endMsg = (newView.endReason() != null && !newView.endReason().isEmpty())
                    ? newView.endReason()
                    : (notice != null && !notice.isEmpty() ? notice : "Llamada finalizada");
            this.lastEndedBanner = endMsg;
            this.lastEndedUntilMs = System.currentTimeMillis() + 3000L;
            DynamicIslandHud.toast("TEL", endMsg, prev != null && !prev.isEmpty() ? prev.getDisplayName(getSelfId()) : "", 0xFFFF453A, 90);
            playEndTone();
            return;
        }

        this.currentView = newView != null ? newView : CallModels.CallSessionView.EMPTY;
        this.viewSyncedAtMs = System.currentTimeMillis();

        CallModels.ParticipantInfo self = getSelfParticipant();
        if (self != null) {
            this.localVideoActive = self.videoEnabled();
            this.frontCamera = self.frontCamera();
            if (!self.videoEnabled()) {
                safeStopSelfie();
            }
        } else {
            stopLocalVideoAndRecording();
            clearRemoteVideoStreams();
        }

        // Clean up video textures for peers who turned off their camera or left
        UUID selfId = getSelfId();
        Set<UUID> peersWithVideo = new HashSet<>();
        if (this.currentView != null) {
            for (CallModels.ParticipantInfo p : this.currentView.getPeers(selfId)) {
                if (p.videoEnabled()) peersWithVideo.add(p.id());
            }
        }
        for (UUID id : new ArrayList<>(remoteStreams.keySet())) {
            if (!peersWithVideo.contains(id)) {
                disposeRemoteStream(id);
            }
        }

        // Trigger incoming call popup & Dynamic Island alert on new incoming call
        if (nextState == CallModels.CallState.INCOMING && prevState != CallModels.CallState.INCOMING) {
            this.ringtoneSilenced = false;
            this.ringStep = 0;
            this.lastRingToneMs = 0L;
            UUID callId = this.currentView.callId();
            if (callId != null && !callId.equals(lastPoppedCallId)) {
                lastPoppedCallId = callId;
                pendingAutoOpenCallId = callId;
            }
            String callerName = this.currentView.initiatorName();
            String sub = this.currentView.videoCall() ? "Videollamada · Simple VC" : "Llamada · Simple VC";
            DynamicIslandHud.toast(this.currentView.videoCall() ? "VIDEO" : "TEL", callerName, sub, 0xFF30D158, 120);
        }

        if (nextState == CallModels.CallState.ACTIVE && prevState != CallModels.CallState.ACTIVE) {
            this.ringtoneSilenced = false;
            this.pendingAutoOpenCallId = null;
            playConnectedTone();
        }

        if (notice != null && !notice.isEmpty() && nextState != CallModels.CallState.ENDED) {
            DynamicIslandHud.toast("TEL", notice, "", 0xFF0A84FF, 80);
        }
    }

    private void recordEndedCall(CallModels.CallSessionView prev, CallModels.CallSessionView ended) {
        CallModels.CallSessionView src = (prev != null && !prev.isEmpty()) ? prev : ended;
        if (src == null || src.isEmpty()) return;

        UUID selfId = getSelfId();
        CallModels.ParticipantInfo peer = src.getPrimaryPeer(selfId);
        String name = peer != null ? peer.name() : src.initiatorName();
        String number = peer != null ? peer.phoneNumber() : src.initiatorNumber();
        UUID peerId = peer != null ? peer.id() : src.initiatorId();
        boolean incoming = selfId != null && !selfId.equals(src.initiatorId());
        boolean missed = incoming && (prev != null && prev.state() == CallModels.CallState.INCOMING);
        boolean wasVideo = src.videoCall() || src.anyVideoActive();
        long duration = ended != null ? ended.elapsedMillis() : 0L;

        if (!recentCalls.isEmpty()) {
            CallRecord last = recentCalls.get(0);
            if (Objects.equals(last.peerId, peerId) && System.currentTimeMillis() - last.timestamp < 2500L) {
                return;
            }
        }
        recentCalls.add(0, new CallRecord(name, number, peerId, incoming, missed, wasVideo, duration));
        if (recentCalls.size() > 40) {
            recentCalls.remove(recentCalls.size() - 1);
        }
    }

    // =========================================================================
    // LIVE VIDEO CAPTURE & STREAMING
    // =========================================================================

    /**
     * Called during PeraPhoneApp render loop when local video is ON.
     * Requests live camera frame from CineBloco Visor (with Selfie toggle) and throttles JPEG uploads.
     */
    public void tickVideoRender(int screenW, int screenH) {
        if (!isInAnyCall() || !isLocalVideoEnabled()) {
            return;
        }

        float aspect = screenH > 0 ? ((float) screenW / (float) screenH) : 0.46875f;
        if (frontCamera) {
            Selfie.pedir(1.0f, aspect);
        } else {
            safeStopSelfie();
        }

        Visor.pedir(screenW, screenH, 1.0f);

        // Only stream frames to peers once the call is ACTIVE
        if (!isInActiveCall() || !Visor.pronto()) return;

        long now = System.currentTimeMillis();
        if (now - lastCaptureAttemptMs < FRAME_CAPTURE_INTERVAL_MS) return;
        if (!captureInFlight.compareAndSet(false, true)) return;

        lastCaptureAttemptMs = now;
        final boolean isFront = this.frontCamera;

        try {
            Visor.fotografar(nativeImage -> {
                if (nativeImage == null) {
                    captureInFlight.set(false);
                    return;
                }
                // Copy pixels quickly on render thread into BufferedImage, then close NativeImage immediately
                final int srcW = nativeImage.getWidth();
                final int srcH = nativeImage.getHeight();
                final int targetW = STREAM_W;
                final int targetH = STREAM_H;
                BufferedImage scaled = new BufferedImage(targetW, targetH, BufferedImage.TYPE_INT_RGB);
                for (int y = 0; y < targetH; y++) {
                    // OpenGL Visor NativeImage is vertically flipped; sample bottom-to-top to orient upright
                    int sy = Math.max(0, Math.min(srcH - 1, (srcH - 1) - (y * srcH) / targetH));
                    for (int x = 0; x < targetW; x++) {
                        int sx = Math.max(0, Math.min(srcW - 1, (x * srcW) / targetW));
                        int abgr = nativeImage.getPixelRGBA(sx, sy);
                        int r = abgr & 0xFF;
                        int g = (abgr >> 8) & 0xFF;
                        int b = (abgr >> 16) & 0xFF;
                        scaled.setRGB(x, y, (r << 16) | (g << 8) | b);
                    }
                }
                nativeImage.close();

                // Compress to JPEG off the render thread and send via Forge SimpleChannel
                videoCodecExecutor.execute(() -> {
                    try {
                        byte[] jpeg = encodeJpeg(scaled, 0.52f);
                        if (jpeg != null && jpeg.length > 0 && jpeg.length <= 32_000 && isInActiveCall() && isLocalVideoEnabled()) {
                            UUID selfId = getSelfId();
                            BridgeNetworking.sendToServer(new VideoCallFramePacket(selfId, targetW, targetH, isFront, jpeg));
                        }
                    } catch (Throwable ignored) {
                    } finally {
                        captureInFlight.set(false);
                    }
                });
            });
        } catch (Throwable t) {
            captureInFlight.set(false);
        }
    }

    public void onReceiveVideoFrame(UUID senderId, int width, int height, boolean peerFrontCam, byte[] jpegData) {
        if (senderId == null || jpegData == null || jpegData.length == 0 || !isInActiveCall()) return;

        videoCodecExecutor.execute(() -> {
            try {
                BufferedImage img = ImageIO.read(new ByteArrayInputStream(jpegData));
                if (img == null) return;
                int w = img.getWidth();
                int h = img.getHeight();
                NativeImage nativeImg = new NativeImage(NativeImage.Format.RGBA, w, h, false);
                for (int y = 0; y < h; y++) {
                    for (int x = 0; x < w; x++) {
                        int rgb = img.getRGB(x, y);
                        int r = (rgb >> 16) & 0xFF;
                        int g = (rgb >> 8) & 0xFF;
                        int b = rgb & 0xFF;
                        // NativeImage expects ABGR packed int
                        int abgr = (0xFF << 24) | (b << 16) | (g << 8) | r;
                        nativeImg.setPixelRGBA(x, y, abgr);
                    }
                }

                Minecraft.getInstance().execute(() -> {
                    if (!isInActiveCall()) {
                        nativeImg.close();
                        return;
                    }
                    uploadRemoteTextureOnRenderThread(senderId, nativeImg, peerFrontCam);
                });
            } catch (Throwable ignored) {
            }
        });
    }

    private void uploadRemoteTextureOnRenderThread(UUID senderId, NativeImage nativeImg, boolean peerFrontCam) {
        try {
            Minecraft mc = Minecraft.getInstance();
            RemoteVideoStream stream = remoteStreams.computeIfAbsent(senderId, k -> new RemoteVideoStream());

            if (stream.texture == null || stream.width != nativeImg.getWidth() || stream.height != nativeImg.getHeight()) {
                if (stream.texture != null) {
                    stream.texture.close();
                }
                DynamicTexture dyn = new DynamicTexture(nativeImg);
                ResourceLocation rl = new ResourceLocation(
                        RetrocraftCineBlocoMod.MOD_ID,
                        "videocall_" + senderId.toString().replace("-", "")
                );
                mc.getTextureManager().register(rl, dyn);
                stream.texture = dyn;
                stream.textureId = rl;
                stream.width = nativeImg.getWidth();
                stream.height = nativeImg.getHeight();
            } else {
                stream.texture.setPixels(nativeImg);
                stream.texture.upload();
            }
            stream.frontCamera = peerFrontCam;
            stream.lastFrameMs = System.currentTimeMillis();
        } catch (Throwable t) {
            nativeImg.close();
        }
    }

    private static byte[] encodeJpeg(BufferedImage image, float quality) {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream(4096);
            Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpg");
            if (!writers.hasNext()) return null;
            ImageWriter writer = writers.next();
            try (MemoryCacheImageOutputStream out = new MemoryCacheImageOutputStream(baos)) {
                writer.setOutput(out);
                ImageWriteParam param = writer.getDefaultWriteParam();
                if (param.canWriteCompressed()) {
                    param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                    param.setCompressionQuality(quality);
                }
                writer.write(null, new IIOImage(image, null, null), param);
            } finally {
                writer.dispose();
            }
            return baos.toByteArray();
        } catch (Throwable t) {
            return null;
        }
    }

    // =========================================================================
    // CLIENT TICK (Ringtones, Ringback, Reminders)
    // =========================================================================

    public void tickClient() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            resetOnLogout();
            return;
        }

        long now = System.currentTimeMillis();

        // 1. Check scheduled reminders
        if (!reminders.isEmpty()) {
            Iterator<ScheduledReminder> it = reminders.iterator();
            while (it.hasNext()) {
                ScheduledReminder rem = it.next();
                if (now >= rem.triggerAtMs) {
                    it.remove();
                    mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BELL.value(), 1.35f, 0.85f));
                    mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.2f, 0.7f));
                    DynamicIslandHud.toast("RECORDATORIO", "Llamar a " + rem.targetName, rem.note, 0xFFFFD60A, 180);
                }
            }
        }

        // 2. Incoming call ringtone (iOS marimba-style triad sequence, muted if Silent pressed)
        if (isIncoming() && !ringtoneSilenced) {
            if (now - lastRingToneMs >= 260L) {
                lastRingToneMs = now;
                float[] pattern = new float[]{1.0f, 1.25f, 1.5f, 1.25f, 0f, 0f, 0f, 0f};
                float pitch = pattern[ringStep % pattern.length];
                ringStep++;
                if (pitch > 0f) {
                    mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_CHIME.value(), pitch, 0.65f));
                }
            }
        }

        // 3. Outgoing ringback tone (classic European/iOS soft double-pulse every 2.4s)
        if (isOutgoing()) {
            if (now - lastRingToneMs >= 2200L) {
                lastRingToneMs = now;
                mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_HARP.value(), 0.92f, 0.35f));
            }
        }
    }

    // =========================================================================
    // SIMPLE VOICE CHAT AUDIO HOOKS (Audio thread -> thread-safe)
    // =========================================================================

    public void onLocalMicAudio(short[] pcm) {
        if (audioRecorder.isRecording()) {
            audioRecorder.pushLocalPcm(pcm);
        }
    }

    public void onRemoteCallAudio(UUID senderId, short[] pcm) {
        if (senderId != null) {
            remoteSpeakingUntilMs.put(senderId, System.currentTimeMillis() + 350L);
        }
        if (audioRecorder.isRecording()) {
            audioRecorder.pushRemotePcm(pcm);
        }
    }

    // =========================================================================
    // CLEANUP & SOUND EFFECTS
    // =========================================================================

    public void stopLocalVideoAndRecording() {
        localVideoActive = false;
        safeStopSelfie();
        if (audioRecorder.isRecording()) {
            String saved = audioRecorder.stop();
            if (saved != null) {
                DynamicIslandHud.toast("REC", "Grabacion guardada", saved, 0xFF30D158, 110);
            }
        }
    }

    public void safeStopSelfie() {
        try {
            if (Selfie.visivel()) {
                Selfie.parar();
            }
        } catch (Throwable ignored) {
        }
    }

    private void disposeRemoteStream(UUID peerId) {
        RemoteVideoStream s = remoteStreams.remove(peerId);
        if (s != null && s.texture != null) {
            DynamicTexture tex = s.texture;
            Minecraft.getInstance().execute(() -> {
                try { tex.close(); } catch (Throwable ignored) {}
            });
        }
    }

    private void clearRemoteVideoStreams() {
        for (UUID id : new ArrayList<>(remoteStreams.keySet())) {
            disposeRemoteStream(id);
        }
    }

    public void resetOnLogout() {
        stopLocalVideoAndRecording();
        clearRemoteVideoStreams();
        currentView = CallModels.CallSessionView.EMPTY;
        contacts = Collections.emptyList();
        pendingAutoOpenCallId = null;
        lastPoppedCallId = null;
        ringtoneSilenced = false;
    }

    public static void playDtmfTone(String digit) {
        if (digit == null || digit.isEmpty()) return;
        float pitch = switch (digit.charAt(0)) {
            case '1' -> 0.72f;
            case '2' -> 0.80f;
            case '3' -> 0.88f;
            case '4' -> 0.96f;
            case '5' -> 1.04f;
            case '6' -> 1.12f;
            case '7' -> 1.22f;
            case '8' -> 1.32f;
            case '9' -> 1.42f;
            case '*' -> 0.65f;
            case '0' -> 1.52f;
            case '#' -> 1.65f;
            default -> 1.0f;
        };
        Minecraft.getInstance().getSoundManager().play(
                SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_PLING.value(), pitch, 0.45f)
        );
    }

    private static void playConnectedTone() {
        Minecraft.getInstance().getSoundManager().play(
                SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BELL.value(), 1.4f, 0.5f)
        );
    }

    private static void playEndTone() {
        Minecraft.getInstance().getSoundManager().play(
                SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BASS.value(), 0.7f, 0.55f)
        );
    }
}
