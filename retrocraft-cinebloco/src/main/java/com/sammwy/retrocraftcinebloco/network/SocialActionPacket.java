package com.sammwy.retrocraftcinebloco.network;

import com.sammwy.retrocraftcinebloco.link.CineBlocoLinkManager;
import com.sammwy.retrocraftcinebloco.social.SocialModel;
import com.sammwy.retrocraftcinebloco.social.SocialNetworkManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Bidirectional packet for all PeraGram, PeraChirp, PeraTok, and PeraClub actions.
 */
public class SocialActionPacket {

    public enum Type {
        POST_GRAM,
        POST_CHIRP,
        LIKE_GRAM,
        LIKE_CHIRP,
        LIKE_CLIP,
        SPACE_RAISE_HAND,
        SPACE_REACTION,
        CAST_SOCIAL_SCREEN
    }

    private final Type type;
    private final String id;
    private final String author;
    private final UUID authorUUID;
    private final String text;
    private final String extra;
    private final BlockPos screenPos;
    private final int modeOrdinal;

    public SocialActionPacket(Type type, String id, String author, UUID authorUUID, String text, String extra, BlockPos screenPos, int modeOrdinal) {
        this.type = type;
        this.id = id != null ? id : "";
        this.author = author != null ? author : "";
        this.authorUUID = authorUUID != null ? authorUUID : UUID.randomUUID();
        this.text = text != null ? text : "";
        this.extra = extra != null ? extra : "";
        this.screenPos = screenPos;
        this.modeOrdinal = modeOrdinal;
    }

    public static SocialActionPacket postGram(String author, UUID authorUUID, String photoId, String caption, String location) {
        return new SocialActionPacket(Type.POST_GRAM, photoId, author, authorUUID, caption, location, null, 0);
    }

    public static SocialActionPacket postChirp(String author, UUID authorUUID, String tag, String content) {
        return new SocialActionPacket(Type.POST_CHIRP, tag, author, authorUUID, content, "", null, 0);
    }

    public static SocialActionPacket likeGram(String postId, String playerName) {
        return new SocialActionPacket(Type.LIKE_GRAM, postId, playerName, null, "", "", null, 0);
    }

    public static SocialActionPacket likeChirp(String chirpId, String playerName) {
        return new SocialActionPacket(Type.LIKE_CHIRP, chirpId, playerName, null, "", "", null, 0);
    }

    public static SocialActionPacket likeClip(String clipId, String playerName) {
        return new SocialActionPacket(Type.LIKE_CLIP, clipId, playerName, null, "", "", null, 0);
    }

    public static SocialActionPacket raiseHand(String spaceId, String playerName) {
        return new SocialActionPacket(Type.SPACE_RAISE_HAND, spaceId, playerName, null, "", "", null, 0);
    }

    public static SocialActionPacket reaction(String spaceId, String playerName, String emoji) {
        return new SocialActionPacket(Type.SPACE_REACTION, spaceId, playerName, null, emoji, "", null, 0);
    }

    public static SocialActionPacket reactToScreen(BlockPos screenPos, String emoji) {
        return new SocialActionPacket(Type.SPACE_REACTION, emoji, "", null, emoji, "", screenPos, 0);
    }

    public static SocialActionPacket castScreen(BlockPos screenPos, CineBlocoLinkManager.SocialMode mode,
                                                 String title, String author, String text, String mediaId) {
        return new SocialActionPacket(Type.CAST_SOCIAL_SCREEN, mediaId, author, null, text, title, screenPos, mode.ordinal());
    }

    public static SocialActionPacket stopCast(BlockPos screenPos) {
        return new SocialActionPacket(Type.CAST_SOCIAL_SCREEN, "", "", null, "", "", screenPos, CineBlocoLinkManager.SocialMode.NONE.ordinal());
    }

    public static void encode(SocialActionPacket msg, FriendlyByteBuf buf) {
        buf.writeEnum(msg.type);
        buf.writeUtf(msg.id, 128);
        buf.writeUtf(msg.author, 64);
        buf.writeUUID(msg.authorUUID);
        buf.writeUtf(msg.text, 512);
        buf.writeUtf(msg.extra, 128);
        buf.writeBoolean(msg.screenPos != null);
        if (msg.screenPos != null) {
            buf.writeBlockPos(msg.screenPos);
        }
        buf.writeVarInt(msg.modeOrdinal);
    }

    public static SocialActionPacket decode(FriendlyByteBuf buf) {
        Type type = buf.readEnum(Type.class);
        String id = buf.readUtf(128);
        String author = buf.readUtf(64);
        UUID uuid = buf.readUUID();
        String text = buf.readUtf(512);
        String extra = buf.readUtf(128);
        BlockPos pos = buf.readBoolean() ? buf.readBlockPos() : null;
        int mode = buf.readVarInt();
        return new SocialActionPacket(type, id, author, uuid, text, extra, pos, mode);
    }

    public static void handle(SocialActionPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            if (ctx.getDirection() == NetworkDirection.PLAY_TO_SERVER) {
                ServerPlayer player = ctx.getSender();
                if (player == null) return;
                ServerLevel level = player.serverLevel();

                // Apply on server manager
                SocialNetworkManager manager = SocialNetworkManager.get();
                switch (msg.type) {
                    case POST_GRAM -> {
                        manager.addGramPost(msg.author, msg.authorUUID, msg.id, msg.text, msg.extra);
                        player.displayClientMessage(Component.literal("§d📸 [PeraGram] Publicación compartida en el feed del servidor."), true);
                    }
                    case POST_CHIRP -> {
                        manager.addChirp(msg.author, msg.authorUUID, msg.id, msg.text);
                        player.displayClientMessage(Component.literal("§b💬 [PeraChirp] Chirp publicado con éxito."), true);
                    }
                    case LIKE_GRAM -> manager.toggleLikeGram(msg.id, msg.author);
                    case LIKE_CHIRP -> manager.toggleLikeChirp(msg.id, msg.author);
                    case LIKE_CLIP -> manager.toggleLikeClip(msg.id, msg.author);
                    case SPACE_RAISE_HAND -> manager.toggleHandRaised(msg.id, msg.author);
                    case SPACE_REACTION -> {
                        // Broadcast reaction burst
                    }
                    case CAST_SOCIAL_SCREEN -> {
                        if (msg.screenPos != null) {
                            CineBlocoLinkManager.SocialMode mode = CineBlocoLinkManager.SocialMode.byIndex(msg.modeOrdinal);
                            List<String> speakers = new ArrayList<>();
                            if (mode == CineBlocoLinkManager.SocialMode.STAGE_PODIUM) {
                                for (SocialModel.VoiceSpace s : manager.getSpaces()) {
                                    if (s.id.equals(msg.id)) {
                                        speakers.addAll(s.speakers);
                                        break;
                                    }
                                }
                            }
                            manager.castToScreen(level, msg.screenPos, mode, msg.extra, msg.author, msg.text, msg.id, (mode == CineBlocoLinkManager.SocialMode.NONE ? 0 : 10), speakers);
                            if (mode == CineBlocoLinkManager.SocialMode.NONE) {
                                player.displayClientMessage(Component.literal("§7📺 [CineBloco] Proyección social detenida. Pantalla desvinculada."), true);
                            } else {
                                player.displayClientMessage(Component.literal("§a📺 [CineBloco] Proyección social activada en pantalla gigante."), true);
                            }
                        }
                    }
                }

                // Broadcast to all clients
                BridgeNetworking.CHANNEL.send(PacketDistributor.ALL.noArg(), msg);
            } else {
                // Client side update
                SocialNetworkManager manager = SocialNetworkManager.get();
                switch (msg.type) {
                    case POST_GRAM -> manager.addGramPost(msg.author, msg.authorUUID, msg.id, msg.text, msg.extra);
                    case POST_CHIRP -> manager.addChirp(msg.author, msg.authorUUID, msg.id, msg.text);
                    case LIKE_GRAM -> manager.toggleLikeGram(msg.id, msg.author);
                    case LIKE_CHIRP -> manager.toggleLikeChirp(msg.id, msg.author);
                    case LIKE_CLIP -> manager.toggleLikeClip(msg.id, msg.author);
                    case SPACE_RAISE_HAND -> manager.toggleHandRaised(msg.id, msg.author);
                    case SPACE_REACTION -> {
                        if (msg.screenPos != null) {
                            com.sammwy.retrocraftcinebloco.client.render.ScreenEmoteManager.addEmote(msg.screenPos, msg.text);
                        }
                    }
                    case CAST_SOCIAL_SCREEN -> {
                        if (msg.screenPos != null) {
                            CineBlocoLinkManager.SocialMode mode = CineBlocoLinkManager.SocialMode.byIndex(msg.modeOrdinal);
                            CineBlocoLinkManager.ScreenLinkConfig cfg = CineBlocoLinkManager.getClientConfig(msg.screenPos);
                            cfg.socialMode = mode;
                            cfg.socialTitle = (mode == CineBlocoLinkManager.SocialMode.NONE) ? "" : msg.extra;
                            cfg.socialAuthor = (mode == CineBlocoLinkManager.SocialMode.NONE) ? "" : msg.author;
                            cfg.socialText = (mode == CineBlocoLinkManager.SocialMode.NONE) ? "" : msg.text;
                            cfg.socialMediaId = (mode == CineBlocoLinkManager.SocialMode.NONE) ? "" : msg.id;
                            cfg.socialLikes = (mode == CineBlocoLinkManager.SocialMode.NONE) ? 0 : cfg.socialLikes;
                            CineBlocoLinkManager.setClientConfig(msg.screenPos, cfg);
                        }
                    }
                }
            }
        });
        ctx.setPacketHandled(true);
    }
}

