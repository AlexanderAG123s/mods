package com.sammwy.peralove.network;

import com.sammwy.peralove.ai.LlmService;
import com.sammwy.peralove.relationship.NpcProfile;
import com.sammwy.peralove.relationship.RelationshipManager;
import com.sammwy.peralove.social.PlayerSocialStats;
import com.sammwy.peralove.social.SocialStatsManager;
import com.sammwy.peralove.social.StatType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class LlmChatPacket {

    private final String npcId;
    private final String message;
    private final boolean isReply;
    private final int affectionDelta;

    // Client-side listeners for UI
    public static final List<Consumer<LlmChatPacket>> CLIENT_LISTENERS = new ArrayList<>();

    public LlmChatPacket(String npcId, String message, boolean isReply, int affectionDelta) {
        this.npcId = npcId != null ? npcId : "";
        this.message = message != null ? message : "";
        this.isReply = isReply;
        this.affectionDelta = affectionDelta;
    }

    public static LlmChatPacket send(String npcId, String message) {
        return new LlmChatPacket(npcId, message, false, 0);
    }

    public static LlmChatPacket reply(String npcId, String replyText, int affectionDelta) {
        return new LlmChatPacket(npcId, replyText, true, affectionDelta);
    }

    public String getNpcId() {
        return npcId;
    }

    public String getMessage() {
        return message;
    }

    public boolean isReply() {
        return isReply;
    }

    public int getAffectionDelta() {
        return affectionDelta;
    }

    public static void encode(LlmChatPacket msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.npcId);
        buf.writeUtf(msg.message);
        buf.writeBoolean(msg.isReply);
        buf.writeVarInt(msg.affectionDelta);
    }

    public static LlmChatPacket decode(FriendlyByteBuf buf) {
        String npcId = buf.readUtf();
        String message = buf.readUtf();
        boolean isReply = buf.readBoolean();
        int delta = buf.readVarInt();
        return new LlmChatPacket(npcId, message, isReply, delta);
    }

    public static void handle(LlmChatPacket msg, Supplier<NetworkEvent.Context> ctx) {
        if (!msg.isReply) {
            // Client -> Server
            ctx.get().enqueueWork(() -> {
                ServerPlayer player = ctx.get().getSender();
                if (player == null)
                    return;

                RelationshipManager rm = RelationshipManager.get();
                NpcProfile npc = rm.getProfile(msg.npcId);
                if (npc == null)
                    return;

                String pName = player.getGameProfile().getName();
                PlayerSocialStats stats = SocialStatsManager.get().getOrCreate(player.getUUID());

                // Non-blocking LLM execution
                LlmService.get().chat(npc, msg.message, pName, stats).thenAccept(res -> {
                    player.serverLevel().getServer().execute(() -> {
                        if (res.affectionDelta != 0) {
                            npc.addAffection(res.affectionDelta);
                            if (res.affectionDelta > 0) {
                                SocialStatsManager.get().addExp(player, StatType.CHARISMA, res.affectionDelta * 10,
                                        "Afecto con " + npc.name);
                            }
                        }
                        // Chat dialogue grants Eloquence XP
                        SocialStatsManager.get().addExp(player, StatType.ELOQUENCE, 12, "Conversación");

                        npc.addMemory("Tú: \""
                                + (msg.message.length() > 30 ? msg.message.substring(0, 27) + "..." : msg.message)
                                + "\" | " + npc.name + ": \"" + res.text + "\"");

                        rm.saveData(player.serverLevel());
                        rm.syncToPlayer(player);

                        // Audio chime
                        player.level().playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.get(),
                                SoundSource.PLAYERS, 0.8f, 1.6f);

                        // Send reply to client
                        PeraLoveNetworking.sendToPlayer(LlmChatPacket.reply(msg.npcId, res.text, res.affectionDelta),
                                player);
                    });
                });
            });
        } else {
            // Server -> Client
            ctx.get().enqueueWork(() -> {
                for (Consumer<LlmChatPacket> listener : CLIENT_LISTENERS) {
                    listener.accept(msg);
                }
            });
        }
        ctx.get().setPacketHandled(true);
    }
}
