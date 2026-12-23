package com.sammwy.retrocraftcinebloco.call;

import net.minecraft.network.FriendlyByteBuf;

import java.util.*;

/**
 * Shared immutable data models for the PeraPhone Simple Voice Chat & Video Call system.
 */
public final class CallModels {

    private CallModels() {}

    public enum CallState {
        IDLE,
        OUTGOING,
        INCOMING,
        ACTIVE,
        ENDED
    }

    public record ContactEntry(UUID id, String name, String phoneNumber, boolean online, boolean busy) {
        public void encode(FriendlyByteBuf buf) {
            buf.writeUUID(id);
            buf.writeUtf(name, 32);
            buf.writeUtf(phoneNumber, 24);
            buf.writeBoolean(online);
            buf.writeBoolean(busy);
        }

        public static ContactEntry decode(FriendlyByteBuf buf) {
            return new ContactEntry(
                    buf.readUUID(),
                    buf.readUtf(32),
                    buf.readUtf(24),
                    buf.readBoolean(),
                    buf.readBoolean()
            );
        }
    }

    public record ParticipantInfo(
            UUID id,
            String name,
            String phoneNumber,
            boolean accepted,
            boolean muted,
            boolean speaker,
            boolean videoEnabled,
            boolean frontCamera
    ) {
        public void encode(FriendlyByteBuf buf) {
            buf.writeUUID(id);
            buf.writeUtf(name, 32);
            buf.writeUtf(phoneNumber, 24);
            buf.writeBoolean(accepted);
            buf.writeBoolean(muted);
            buf.writeBoolean(speaker);
            buf.writeBoolean(videoEnabled);
            buf.writeBoolean(frontCamera);
        }

        public static ParticipantInfo decode(FriendlyByteBuf buf) {
            return new ParticipantInfo(
                    buf.readUUID(),
                    buf.readUtf(32),
                    buf.readUtf(24),
                    buf.readBoolean(),
                    buf.readBoolean(),
                    buf.readBoolean(),
                    buf.readBoolean(),
                    buf.readBoolean()
            );
        }
    }

    public record CallSessionView(
            UUID callId,
            CallState state,
            UUID initiatorId,
            String initiatorName,
            String initiatorNumber,
            boolean videoCall,
            long elapsedMillis,
            String endReason,
            List<ParticipantInfo> participants
    ) {
        public static final CallSessionView EMPTY = new CallSessionView(
                new UUID(0L, 0L),
                CallState.IDLE,
                new UUID(0L, 0L),
                "",
                "",
                false,
                0L,
                "",
                Collections.emptyList()
        );

        public boolean isEmpty() {
            return state == CallState.IDLE || callId == null || (callId.getMostSignificantBits() == 0L && callId.getLeastSignificantBits() == 0L);
        }

        public ParticipantInfo findSelf(UUID selfId) {
            if (selfId == null || participants == null) return null;
            for (ParticipantInfo p : participants) {
                if (selfId.equals(p.id())) return p;
            }
            return null;
        }

        public List<ParticipantInfo> getPeers(UUID selfId) {
            List<ParticipantInfo> result = new ArrayList<>();
            if (participants != null) {
                for (ParticipantInfo p : participants) {
                    if (!p.id().equals(selfId)) {
                        result.add(p);
                    }
                }
            }
            return result;
        }

        public ParticipantInfo getPrimaryPeer(UUID selfId) {
            List<ParticipantInfo> peers = getPeers(selfId);
            if (!peers.isEmpty()) {
                for (ParticipantInfo p : peers) {
                    if (p.accepted()) return p;
                }
                return peers.get(0);
            }
            return null;
        }

        public String getDisplayName(UUID selfId) {
            List<ParticipantInfo> peers = getPeers(selfId);
            if (peers.isEmpty()) {
                return initiatorName != null && !initiatorName.isEmpty() ? initiatorName : "Desconocido";
            }
            if (peers.size() == 1) {
                return peers.get(0).name();
            }
            return peers.get(0).name() + " +" + (peers.size() - 1);
        }

        public String getDisplayNumber(UUID selfId) {
            List<ParticipantInfo> peers = getPeers(selfId);
            if (peers.size() == 1) {
                return peers.get(0).phoneNumber();
            }
            if (peers.size() > 1) {
                return (peers.size() + 1) + " en llamada · Simple VC";
            }
            return initiatorNumber != null ? initiatorNumber : "";
        }

        public boolean anyVideoActive() {
            if (participants == null) return false;
            for (ParticipantInfo p : participants) {
                if (p.videoEnabled()) return true;
            }
            return false;
        }

        public void encode(FriendlyByteBuf buf) {
            buf.writeUUID(callId != null ? callId : new UUID(0L, 0L));
            buf.writeEnum(state != null ? state : CallState.IDLE);
            buf.writeUUID(initiatorId != null ? initiatorId : new UUID(0L, 0L));
            buf.writeUtf(initiatorName != null ? initiatorName : "", 32);
            buf.writeUtf(initiatorNumber != null ? initiatorNumber : "", 24);
            buf.writeBoolean(videoCall);
            buf.writeVarLong(Math.max(0L, elapsedMillis));
            buf.writeUtf(endReason != null ? endReason : "", 64);
            int count = participants != null ? participants.size() : 0;
            buf.writeVarInt(count);
            if (participants != null) {
                for (ParticipantInfo p : participants) {
                    p.encode(buf);
                }
            }
        }

        public static CallSessionView decode(FriendlyByteBuf buf) {
            UUID callId = buf.readUUID();
            CallState state = buf.readEnum(CallState.class);
            UUID initiatorId = buf.readUUID();
            String initiatorName = buf.readUtf(32);
            String initiatorNumber = buf.readUtf(24);
            boolean videoCall = buf.readBoolean();
            long elapsedMillis = buf.readVarLong();
            String endReason = buf.readUtf(64);
            int count = Math.min(buf.readVarInt(), 16);
            List<ParticipantInfo> list = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                list.add(ParticipantInfo.decode(buf));
            }
            return new CallSessionView(callId, state, initiatorId, initiatorName, initiatorNumber, videoCall, elapsedMillis, endReason, list);
        }
    }

    /**
     * Generates a clean, deterministic 8-digit phone number (format "12 34 5678") from a player UUID.
     */
    public static String formatPhoneNumber(UUID uuid) {
        if (uuid == null) return "00 00 0000";
        long hash = Math.abs(uuid.getMostSignificantBits() ^ uuid.getLeastSignificantBits());
        int a = (int) (10 + (hash % 89));
        int b = (int) (10 + ((hash / 100) % 89));
        int c = (int) (1000 + ((hash / 10000) % 8999));
        return String.format(Locale.ROOT, "%02d %02d %04d", a, b, c);
    }

    /**
     * Formats duration in milliseconds as "HH : MM : SS" (matching the reference call UI).
     */
    public static String formatCallDuration(long elapsedMs) {
        long totalSec = Math.max(0L, elapsedMs / 1000L);
        long hours = totalSec / 3600L;
        long minutes = (totalSec % 3600L) / 60L;
        long seconds = totalSec % 60L;
        return String.format(Locale.ROOT, "%02d : %02d : %02d", hours, minutes, seconds);
    }
}
