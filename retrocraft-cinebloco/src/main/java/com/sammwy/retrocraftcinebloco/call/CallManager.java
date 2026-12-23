package com.sammwy.retrocraftcinebloco.call;

import com.sammwy.retrocraftcinebloco.chat.ChatManager;
import com.sammwy.retrocraftcinebloco.chat.ChatMessage;
import com.sammwy.retrocraftcinebloco.network.BridgeNetworking;
import com.sammwy.retrocraftcinebloco.network.SyncCallStatePacket;
import com.sammwy.retrocraftcinebloco.network.VideoCallFramePacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Authoritative server-side manager for PeraPhone Voice & Video Calls powered by Simple Voice Chat.
 * Supports 1-on-1 calls, multi-participant conferences (Add Call), Mute, 3D Speakerphone,
 * live Video Frame Relay, DTMF tones, and Quick-Reply Chat integration.
 */
public final class CallManager {

    private static final CallManager INSTANCE = new CallManager();
    private static final long RING_TIMEOUT_MS = 35_000L;
    private static final long MIN_FRAME_INTERVAL_MS = 85L; // ~11.7 fps max cap per sender
    private static final int MAX_FRAME_BYTES = 32_768;     // 32 KB safety cap per JPEG frame
    private static final int MAX_PARTICIPANTS = 6;

    public static CallManager get() {
        return INSTANCE;
    }

    public static final class ParticipantState {
        public final UUID id;
        public String name;
        public String phoneNumber;
        public boolean accepted;
        public boolean muted;
        public boolean speaker;
        public boolean videoEnabled;
        public boolean frontCamera;
        public long invitedAtMs;

        public ParticipantState(UUID id, String name, String phoneNumber, boolean accepted, boolean videoEnabled) {
            this.id = id;
            this.name = name;
            this.phoneNumber = phoneNumber;
            this.accepted = accepted;
            this.videoEnabled = videoEnabled;
            this.frontCamera = true; // Default to front/selfie camera when video turns on
            this.invitedAtMs = System.currentTimeMillis();
        }

        public CallModels.ParticipantInfo toInfo() {
            return new CallModels.ParticipantInfo(id, name, phoneNumber, accepted, muted, speaker, videoEnabled, frontCamera);
        }
    }

    public static final class CallSession {
        public final UUID callId = UUID.randomUUID();
        public final UUID initiatorId;
        public final String initiatorName;
        public final String initiatorNumber;
        public final boolean videoInvite;
        public final long createdAtMs = System.currentTimeMillis();
        public long connectedAtMs = 0L;
        public final Map<UUID, ParticipantState> participants = new LinkedHashMap<>();

        public CallSession(ServerPlayer initiator, boolean videoInvite) {
            this.initiatorId = initiator.getUUID();
            this.initiatorName = initiator.getGameProfile().getName();
            this.initiatorNumber = CallModels.formatPhoneNumber(initiator.getUUID());
            this.videoInvite = videoInvite;
            ParticipantState host = new ParticipantState(initiatorId, initiatorName, initiatorNumber, true, videoInvite);
            participants.put(initiatorId, host);
        }

        public boolean isConnected() {
            return connectedAtMs > 0L;
        }

        public int acceptedCount() {
            int c = 0;
            for (ParticipantState ps : participants.values()) {
                if (ps.accepted) c++;
            }
            return c;
        }
    }

    /**
     * Thread-safe snapshot used by Simple Voice Chat's audio thread to route packets with zero lock contention.
     */
    public record VoiceRouteSnapshot(
            UUID callId,
            Set<UUID> recipients,
            boolean senderMuted,
            List<SpeakerLocation> speakerLocations
    ) {}

    public record SpeakerLocation(
            UUID listenerId,
            String dimensionId,
            double x,
            double y,
            double z
    ) {}

    private final Map<UUID, CallSession> sessionsById = new ConcurrentHashMap<>();
    private final Map<UUID, UUID> playerToCall = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastFrameTimestamp = new ConcurrentHashMap<>();

    // Lock-free snapshots read by PeraCallVoicePlugin on Simple Voice Chat's network thread
    private volatile Map<UUID, VoiceRouteSnapshot> voiceRoutes = Collections.emptyMap();
    private volatile Set<UUID> activeCallPlayers = Collections.emptySet();
    private volatile Set<UUID> mutedCallPlayers = Collections.emptySet();
    private int tickCounter = 0;

    private CallManager() {}

    // =========================================================================
    // VOICE PLUGIN ACCESSORS (Thread-safe, lock-free reads)
    // =========================================================================

    public VoiceRouteSnapshot getVoiceRoute(UUID senderId) {
        return voiceRoutes.get(senderId);
    }

    public boolean isInActiveCall(UUID playerId) {
        return activeCallPlayers.contains(playerId);
    }

    public boolean isMutedInCall(UUID playerId) {
        return mutedCallPlayers.contains(playerId);
    }

    // =========================================================================
    // CALL LIFECYCLE OPERATIONS (Server thread)
    // =========================================================================

    public synchronized void dial(ServerPlayer caller, UUID targetId, boolean withVideo) {
        MinecraftServer server = caller.getServer();
        if (server == null || targetId == null) return;

        if (caller.getUUID().equals(targetId)) {
            syncToPlayer(caller, "No puedes llamarte a ti mismo.", null);
            return;
        }

        if (playerToCall.containsKey(caller.getUUID())) {
            syncToPlayer(caller, "Ya estás en una llamada.", null);
            return;
        }

        ServerPlayer target = server.getPlayerList().getPlayer(targetId);
        if (target == null) {
            syncToPlayer(caller, "El jugador no está conectado.", null);
            return;
        }

        if (playerToCall.containsKey(target.getUUID())) {
            syncToPlayer(caller, target.getGameProfile().getName() + " está en otra llamada.", null);
            return;
        }

        CallSession session = new CallSession(caller, withVideo);
        String targetName = target.getGameProfile().getName();
        String targetNum = CallModels.formatPhoneNumber(target.getUUID());
        session.participants.put(target.getUUID(), new ParticipantState(target.getUUID(), targetName, targetNum, false, false));

        sessionsById.put(session.callId, session);
        playerToCall.put(caller.getUUID(), session.callId);
        playerToCall.put(target.getUUID(), session.callId);

        rebuildVoiceRoutes(server);
        broadcastSession(server, session, "", null);
        broadcastContacts(server);
    }

    public synchronized void answer(ServerPlayer player, UUID callId, boolean withVideo) {
        MinecraftServer server = player.getServer();
        if (server == null) return;

        UUID activeId = playerToCall.get(player.getUUID());
        if (activeId == null) return;
        if (callId != null && !callId.equals(activeId)) return;

        CallSession session = sessionsById.get(activeId);
        if (session == null) return;

        ParticipantState ps = session.participants.get(player.getUUID());
        if (ps == null) return;

        ps.accepted = true;
        if (withVideo) {
            ps.videoEnabled = true;
            ps.frontCamera = true;
        }
        if (session.connectedAtMs == 0L && session.acceptedCount() >= 2) {
            session.connectedAtMs = System.currentTimeMillis();
        }

        rebuildVoiceRoutes(server);
        broadcastSession(server, session, "", null);
    }

    public synchronized void decline(ServerPlayer player, UUID callId, String reason) {
        MinecraftServer server = player.getServer();
        if (server == null) return;

        UUID activeId = playerToCall.get(player.getUUID());
        if (activeId == null) return;
        if (callId != null && !callId.equals(activeId)) return;

        CallSession session = sessionsById.get(activeId);
        if (session == null) return;

        String msg = (reason != null && !reason.isEmpty())
                ? reason
                : (player.getGameProfile().getName() + " rechazó la llamada");

        removeParticipantFromSession(server, session, player.getUUID(), msg);
    }

    public synchronized void hangup(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) return;

        UUID activeId = playerToCall.get(player.getUUID());
        if (activeId == null) {
            syncIdleToPlayer(player, "", server);
            return;
        }

        CallSession session = sessionsById.get(activeId);
        if (session == null) {
            playerToCall.remove(player.getUUID());
            syncIdleToPlayer(player, "", server);
            return;
        }

        removeParticipantFromSession(server, session, player.getUUID(), "Llamada finalizada");
    }

    public synchronized void setMuted(ServerPlayer player, boolean muted) {
        MinecraftServer server = player.getServer();
        if (server == null) return;

        CallSession session = getSessionFor(player.getUUID());
        if (session == null) return;

        ParticipantState ps = session.participants.get(player.getUUID());
        if (ps == null) return;

        ps.muted = muted;
        rebuildVoiceRoutes(server);
        broadcastSession(server, session, "", null);
    }

    public synchronized void setSpeaker(ServerPlayer player, boolean speaker) {
        MinecraftServer server = player.getServer();
        if (server == null) return;

        CallSession session = getSessionFor(player.getUUID());
        if (session == null) return;

        ParticipantState ps = session.participants.get(player.getUUID());
        if (ps == null) return;

        ps.speaker = speaker;
        rebuildVoiceRoutes(server);
        broadcastSession(server, session, "", null);
    }

    public synchronized void setVideo(ServerPlayer player, boolean enabled, boolean frontCamera) {
        MinecraftServer server = player.getServer();
        if (server == null) return;

        CallSession session = getSessionFor(player.getUUID());
        if (session == null) return;

        ParticipantState ps = session.participants.get(player.getUUID());
        if (ps == null) return;

        ps.videoEnabled = enabled;
        ps.frontCamera = frontCamera;
        broadcastSession(server, session, "", null);
    }

    public synchronized void addParticipant(ServerPlayer inviter, UUID targetId) {
        MinecraftServer server = inviter.getServer();
        if (server == null || targetId == null) return;

        CallSession session = getSessionFor(inviter.getUUID());
        if (session == null) return;

        if (session.participants.size() >= MAX_PARTICIPANTS) {
            syncToPlayer(inviter, "Límite de participantes alcanzado (" + MAX_PARTICIPANTS + ").", null);
            return;
        }

        if (session.participants.containsKey(targetId)) {
            syncToPlayer(inviter, "Ese jugador ya está en la llamada.", null);
            return;
        }

        ServerPlayer target = server.getPlayerList().getPlayer(targetId);
        if (target == null) {
            syncToPlayer(inviter, "El jugador no está conectado.", null);
            return;
        }

        if (playerToCall.containsKey(targetId)) {
            syncToPlayer(inviter, target.getGameProfile().getName() + " está ocupado en otra llamada.", null);
            return;
        }

        String targetName = target.getGameProfile().getName();
        String targetNum = CallModels.formatPhoneNumber(targetId);
        session.participants.put(targetId, new ParticipantState(targetId, targetName, targetNum, false, false));
        playerToCall.put(targetId, session.callId);

        rebuildVoiceRoutes(server);
        broadcastSession(server, session, "Invitando a " + targetName + "...", null);
        broadcastContacts(server);
    }

    public synchronized void sendDtmfTone(ServerPlayer sender, String digit) {
        MinecraftServer server = sender.getServer();
        if (server == null || digit == null || digit.isEmpty()) return;

        CallSession session = getSessionFor(sender.getUUID());
        if (session == null || !session.isConnected()) return;

        String cleanDigit = digit.substring(0, 1);
        for (ParticipantState ps : session.participants.values()) {
            if (!ps.accepted || ps.id.equals(sender.getUUID())) continue;
            ServerPlayer peer = server.getPlayerList().getPlayer(ps.id);
            if (peer != null) {
                syncToPlayer(peer, "", cleanDigit);
            }
        }
    }

    public synchronized void sendQuickMessage(ServerPlayer sender, UUID targetId, String text, boolean declineCall) {
        MinecraftServer server = sender.getServer();
        if (server == null || text == null || text.trim().isEmpty()) return;

        ServerPlayer target = targetId != null ? server.getPlayerList().getPlayer(targetId) : null;
        if (target != null) {
            ChatManager.get().sendMessage(sender, target.getGameProfile().getName(), text.trim(), ChatMessage.Type.TEXT, 0);
        }

        if (declineCall) {
            UUID callId = playerToCall.get(sender.getUUID());
            if (callId != null) {
                decline(sender, callId, "Respondió con mensaje");
            }
        }
    }

    public void relayVideoFrame(ServerPlayer sender, int width, int height, boolean frontCamera, byte[] jpegData) {
        if (sender == null || jpegData == null || jpegData.length == 0 || jpegData.length > MAX_FRAME_BYTES) return;
        MinecraftServer server = sender.getServer();
        if (server == null) return;

        long now = System.currentTimeMillis();
        Long last = lastFrameTimestamp.get(sender.getUUID());
        if (last != null && now - last < MIN_FRAME_INTERVAL_MS) {
            return; // Rate limit to protect network bandwidth
        }
        lastFrameTimestamp.put(sender.getUUID(), now);

        CallSession session = getSessionFor(sender.getUUID());
        if (session == null || !session.isConnected()) return;

        ParticipantState senderState = session.participants.get(sender.getUUID());
        if (senderState == null || !senderState.accepted || !senderState.videoEnabled) return;

        VideoCallFramePacket outbound = new VideoCallFramePacket(sender.getUUID(), width, height, frontCamera, jpegData);
        for (ParticipantState ps : session.participants.values()) {
            if (!ps.accepted || ps.id.equals(sender.getUUID())) continue;
            ServerPlayer peer = server.getPlayerList().getPlayer(ps.id);
            if (peer != null) {
                BridgeNetworking.sendToPlayer(outbound, peer);
            }
        }
    }

    // =========================================================================
    // SERVER TICK, LOGIN, LOGOUT & CLEANUP
    // =========================================================================

    public synchronized void tickServer(MinecraftServer server) {
        if (server == null) return;
        tickCounter++;

        long now = System.currentTimeMillis();
        List<CallSession> sessionsCopy = new ArrayList<>(sessionsById.values());
        boolean changed = false;

        for (CallSession session : sessionsCopy) {
            List<UUID> timedOut = new ArrayList<>();
            for (ParticipantState ps : session.participants.values()) {
                if (!ps.accepted && now - ps.invitedAtMs >= RING_TIMEOUT_MS) {
                    timedOut.add(ps.id);
                }
            }
            for (UUID pid : timedOut) {
                removeParticipantFromSession(server, session, pid, "Sin respuesta");
                changed = true;
            }
        }

        // Refresh 3D speakerphone coordinates every 5 ticks (4 times/sec) while calls are active
        if (!sessionsById.isEmpty() && (changed || tickCounter % 5 == 0)) {
            rebuildVoiceRoutes(server);
        }
    }

    public synchronized void onPlayerJoin(ServerPlayer player) {
        if (player == null || player.getServer() == null) return;
        syncToPlayer(player, "", null);
        broadcastContacts(player.getServer());
    }

    public synchronized void onPlayerDisconnect(ServerPlayer player) {
        if (player == null || player.getServer() == null) return;
        lastFrameTimestamp.remove(player.getUUID());
        UUID callId = playerToCall.get(player.getUUID());
        if (callId != null) {
            CallSession session = sessionsById.get(callId);
            if (session != null) {
                removeParticipantFromSession(player.getServer(), session, player.getUUID(),
                        player.getGameProfile().getName() + " se desconectó");
            } else {
                playerToCall.remove(player.getUUID());
            }
        }
        broadcastContacts(player.getServer());
    }

    public synchronized void clearAll() {
        sessionsById.clear();
        playerToCall.clear();
        lastFrameTimestamp.clear();
        voiceRoutes = Collections.emptyMap();
        activeCallPlayers = Collections.emptySet();
        mutedCallPlayers = Collections.emptySet();
    }

    // =========================================================================
    // INTERNAL HELPERS
    // =========================================================================

    private CallSession getSessionFor(UUID playerId) {
        UUID callId = playerToCall.get(playerId);
        return callId != null ? sessionsById.get(callId) : null;
    }

    private void removeParticipantFromSession(MinecraftServer server, CallSession session, UUID playerId, String reason) {
        session.participants.remove(playerId);
        playerToCall.remove(playerId);

        ServerPlayer removedPlayer = server.getPlayerList().getPlayer(playerId);
        if (removedPlayer != null) {
            syncEndedToPlayer(removedPlayer, session, reason, server);
        }

        // If fewer than 2 total participants remain (or 0 accepted), terminate the entire call
        if (session.participants.size() < 2 || session.acceptedCount() == 0) {
            sessionsById.remove(session.callId);
            for (UUID remainingId : new ArrayList<>(session.participants.keySet())) {
                playerToCall.remove(remainingId);
                ServerPlayer sp = server.getPlayerList().getPlayer(remainingId);
                if (sp != null) {
                    syncEndedToPlayer(sp, session, reason, server);
                }
            }
            session.participants.clear();
        } else {
            broadcastSession(server, session, reason, null);
        }

        rebuildVoiceRoutes(server);
        broadcastContacts(server);
    }

    private void rebuildVoiceRoutes(MinecraftServer server) {
        if (sessionsById.isEmpty()) {
            voiceRoutes = Collections.emptyMap();
            activeCallPlayers = Collections.emptySet();
            mutedCallPlayers = Collections.emptySet();
            return;
        }

        Map<UUID, VoiceRouteSnapshot> nextRoutes = new HashMap<>();
        Set<UUID> nextActive = new HashSet<>();
        Set<UUID> nextMuted = new HashSet<>();

        for (CallSession session : sessionsById.values()) {
            if (!session.isConnected() || session.acceptedCount() < 2) continue;

            List<ParticipantState> acceptedList = new ArrayList<>();
            for (ParticipantState ps : session.participants.values()) {
                if (ps.accepted) {
                    acceptedList.add(ps);
                    nextActive.add(ps.id);
                    if (ps.muted) {
                        nextMuted.add(ps.id);
                    }
                }
            }

            // Build speakerphone locations for all participants with speaker ON
            List<SpeakerLocation> allSpeakers = new ArrayList<>();
            for (ParticipantState ps : acceptedList) {
                if (ps.speaker) {
                    ServerPlayer sp = server.getPlayerList().getPlayer(ps.id);
                    if (sp != null) {
                        String dim = sp.level().dimension().location().toString();
                        allSpeakers.add(new SpeakerLocation(ps.id, dim, sp.getX(), sp.getEyeY(), sp.getZ()));
                    }
                }
            }

            for (ParticipantState sender : acceptedList) {
                Set<UUID> recipients = new HashSet<>();
                List<SpeakerLocation> speakerTargetsForSender = new ArrayList<>();

                for (ParticipantState peer : acceptedList) {
                    if (!peer.id.equals(sender.id)) {
                        recipients.add(peer.id);
                    }
                }

                for (SpeakerLocation loc : allSpeakers) {
                    if (!loc.listenerId().equals(sender.id)) {
                        speakerTargetsForSender.add(loc);
                    }
                }

                nextRoutes.put(sender.id, new VoiceRouteSnapshot(
                        session.callId,
                        Collections.unmodifiableSet(recipients),
                        sender.muted,
                        Collections.unmodifiableList(speakerTargetsForSender)
                ));
            }
        }

        this.voiceRoutes = Collections.unmodifiableMap(nextRoutes);
        this.activeCallPlayers = Collections.unmodifiableSet(nextActive);
        this.mutedCallPlayers = Collections.unmodifiableSet(nextMuted);
    }

    public List<CallModels.ContactEntry> buildContactsList(MinecraftServer server) {
        if (server == null) return Collections.emptyList();
        List<CallModels.ContactEntry> list = new ArrayList<>();
        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            UUID id = sp.getUUID();
            list.add(new CallModels.ContactEntry(
                    id,
                    sp.getGameProfile().getName(),
                    CallModels.formatPhoneNumber(id),
                    true,
                    playerToCall.containsKey(id)
            ));
        }
        list.sort(Comparator.comparing(CallModels.ContactEntry::name, String.CASE_INSENSITIVE_ORDER));
        return list;
    }

    private CallModels.CallSessionView buildViewFor(CallSession session, UUID viewerId, String endReason) {
        if (session == null) return CallModels.CallSessionView.EMPTY;
        ParticipantState self = session.participants.get(viewerId);
        CallModels.CallState state;
        if (self == null) {
            state = CallModels.CallState.ENDED;
        } else if (session.isConnected() && self.accepted) {
            state = CallModels.CallState.ACTIVE;
        } else if (!self.accepted) {
            state = CallModels.CallState.INCOMING;
        } else {
            state = CallModels.CallState.OUTGOING;
        }

        long elapsed = session.isConnected() ? Math.max(0L, System.currentTimeMillis() - session.connectedAtMs) : 0L;
        List<CallModels.ParticipantInfo> infos = new ArrayList<>(session.participants.size());
        for (ParticipantState ps : session.participants.values()) {
            infos.add(ps.toInfo());
        }
        return new CallModels.CallSessionView(
                session.callId,
                state,
                session.initiatorId,
                session.initiatorName,
                session.initiatorNumber,
                session.videoInvite,
                elapsed,
                endReason != null ? endReason : "",
                infos
        );
    }

    public synchronized void syncToPlayer(ServerPlayer player, String notice, String dtmfDigit) {
        if (player == null || player.getServer() == null) return;
        CallSession session = getSessionFor(player.getUUID());
        CallModels.CallSessionView view = buildViewFor(session, player.getUUID(), "");
        List<CallModels.ContactEntry> contacts = buildContactsList(player.getServer());
        BridgeNetworking.sendToPlayer(new SyncCallStatePacket(
                view,
                CallModels.formatPhoneNumber(player.getUUID()),
                contacts,
                notice != null ? notice : "",
                dtmfDigit != null ? dtmfDigit : ""
        ), player);
    }

    private void syncIdleToPlayer(ServerPlayer player, String notice, MinecraftServer server) {
        BridgeNetworking.sendToPlayer(new SyncCallStatePacket(
                CallModels.CallSessionView.EMPTY,
                CallModels.formatPhoneNumber(player.getUUID()),
                buildContactsList(server),
                notice != null ? notice : "",
                ""
        ), player);
    }

    private void syncEndedToPlayer(ServerPlayer player, CallSession session, String reason, MinecraftServer server) {
        long elapsed = session.isConnected() ? Math.max(0L, System.currentTimeMillis() - session.connectedAtMs) : 0L;
        List<CallModels.ParticipantInfo> infos = new ArrayList<>();
        for (ParticipantState ps : session.participants.values()) {
            infos.add(ps.toInfo());
        }
        CallModels.CallSessionView endedView = new CallModels.CallSessionView(
                session.callId,
                CallModels.CallState.ENDED,
                session.initiatorId,
                session.initiatorName,
                session.initiatorNumber,
                session.videoInvite,
                elapsed,
                reason != null ? reason : "Llamada finalizada",
                infos
        );
        BridgeNetworking.sendToPlayer(new SyncCallStatePacket(
                endedView,
                CallModels.formatPhoneNumber(player.getUUID()),
                buildContactsList(server),
                reason != null ? reason : "",
                ""
        ), player);
    }

    private void broadcastSession(MinecraftServer server, CallSession session, String notice, String dtmfDigit) {
        List<CallModels.ContactEntry> contacts = buildContactsList(server);
        for (UUID pid : session.participants.keySet()) {
            ServerPlayer sp = server.getPlayerList().getPlayer(pid);
            if (sp != null) {
                CallModels.CallSessionView view = buildViewFor(session, pid, "");
                BridgeNetworking.sendToPlayer(new SyncCallStatePacket(
                        view,
                        CallModels.formatPhoneNumber(pid),
                        contacts,
                        notice != null ? notice : "",
                        dtmfDigit != null ? dtmfDigit : ""
                ), sp);
            }
        }
    }

    private void broadcastContacts(MinecraftServer server) {
        if (server == null) return;
        List<CallModels.ContactEntry> contacts = buildContactsList(server);
        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            CallSession session = getSessionFor(sp.getUUID());
            CallModels.CallSessionView view = buildViewFor(session, sp.getUUID(), "");
            BridgeNetworking.sendToPlayer(new SyncCallStatePacket(
                    view,
                    CallModels.formatPhoneNumber(sp.getUUID()),
                    contacts,
                    "",
                    ""
            ), sp);
        }
    }
}
