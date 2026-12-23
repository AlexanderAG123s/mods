package com.sammwy.retrocraftcinebloco.social;

import com.sammwy.retrocraftcinebloco.link.CineBlocoLinkManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * In-memory and synchronized state manager for PeraOS Social Ecosystem.
 * Bridges PeraGram, PeraChirp, PeraTok, PeraClub with CineBloco screens and Retrocraft.
 */
public final class SocialNetworkManager {

    private static final SocialNetworkManager INSTANCE = new SocialNetworkManager();

    public static SocialNetworkManager get() {
        return INSTANCE;
    }

    private final List<SocialModel.GramPost> gramPosts = new CopyOnWriteArrayList<>();
    private final List<SocialModel.ChirpPost> chirps = new CopyOnWriteArrayList<>();
    private final List<SocialModel.TokClip> clips = new CopyOnWriteArrayList<>();
    private final List<SocialModel.VoiceSpace> spaces = new CopyOnWriteArrayList<>();

    private SocialNetworkManager() {
        seedInitialContent();
    }

    private void seedInitialContent() {
        // Zero filler accounts - all posts, chirps, clips and spaces are created by players!
    }

    // --- Feed Accessors ---

    public List<SocialModel.GramPost> getGramPosts() {
        return gramPosts;
    }

    public List<SocialModel.ChirpPost> getChirps() {
        return chirps;
    }

    public List<SocialModel.TokClip> getClips() {
        return clips;
    }

    public List<SocialModel.VoiceSpace> getSpaces() {
        return spaces;
    }

    // --- Actions ---

    public synchronized SocialModel.GramPost addGramPost(String author, UUID authorUUID, String photoId, String caption, String location) {
        String id = "gram_" + System.currentTimeMillis();
        SocialModel.GramPost post = new SocialModel.GramPost(id, author, authorUUID, photoId, caption, location, System.currentTimeMillis(), 1);
        post.likedBy.add(author);
        gramPosts.add(0, post); // Add to top of feed
        return post;
    }

    public synchronized SocialModel.ChirpPost addChirp(String author, UUID authorUUID, String tag, String content) {
        String id = "chirp_" + System.currentTimeMillis();
        if (tag == null || tag.trim().isEmpty()) {
            tag = "#General";
        }
        if (!tag.startsWith("#")) {
            tag = "#" + tag;
        }
        SocialModel.ChirpPost chirp = new SocialModel.ChirpPost(id, author, authorUUID, tag, content, System.currentTimeMillis(), 1, 0);
        chirp.likedBy.add(author);
        chirps.add(0, chirp); // Add to top of timeline
        return chirp;
    }

    public synchronized boolean toggleLikeGram(String postId, String playerName) {
        for (SocialModel.GramPost post : gramPosts) {
            if (post.id.equals(postId)) {
                if (post.likedBy.contains(playerName)) {
                    post.likedBy.remove(playerName);
                    post.likes = Math.max(0, post.likes - 1);
                    return false;
                } else {
                    post.likedBy.add(playerName);
                    post.likes++;
                    return true;
                }
            }
        }
        return false;
    }

    public synchronized boolean toggleLikeChirp(String chirpId, String playerName) {
        for (SocialModel.ChirpPost chirp : chirps) {
            if (chirp.id.equals(chirpId)) {
                if (chirp.likedBy.contains(playerName)) {
                    chirp.likedBy.remove(playerName);
                    chirp.likes = Math.max(0, chirp.likes - 1);
                    return false;
                } else {
                    chirp.likedBy.add(playerName);
                    chirp.likes++;
                    return true;
                }
            }
        }
        return false;
    }

    public synchronized SocialModel.TokClip addClip(String title, String creator, UUID creatorUUID, String musicTrack, String gameOrVideo) {
        String id = "clip_" + System.currentTimeMillis();
        int[] gradients = {0xFF1E3C72, 0xFF2A5298, 0xFF8E2DE2, 0xFF4A00E0, 0xFFF12711, 0xFFF5AF19, 0xFF11998E, 0xFF38EF7D};
        int gStart = gradients[Math.abs(id.hashCode()) % gradients.length];
        int gEnd = 0xFF0D0D11;
        SocialModel.TokClip clip = new SocialModel.TokClip(id, title, creator, creatorUUID, musicTrack != null ? musicTrack : "Audio Original", gameOrVideo != null ? gameOrVideo : "Minecraft Highlight", 1, 0, 0, gStart, gEnd);
        clips.add(0, clip);
        return clip;
    }

    public synchronized boolean toggleLikeClip(String clipId, String playerName) {
        for (SocialModel.TokClip clip : clips) {
            if (clip.id.equals(clipId)) {
                if (clip.likedBy.contains(playerName)) {
                    clip.likedBy.remove(playerName);
                    clip.likes = Math.max(0, clip.likes - 1);
                    return false;
                } else {
                    clip.likedBy.add(playerName);
                    clip.likes++;
                    return true;
                }
            }
        }
        return false;
    }

    public synchronized boolean toggleHandRaised(String spaceId, String playerName) {
        for (SocialModel.VoiceSpace space : spaces) {
            if (space.id.equals(spaceId)) {
                if (space.handsRaised.contains(playerName)) {
                    space.handsRaised.remove(playerName);
                    return false;
                } else {
                    space.handsRaised.add(playerName);
                    return true;
                }
            }
        }
        return false;
    }

    public synchronized void addComment(String postId, String author, String text) {
        for (SocialModel.GramPost post : gramPosts) {
            if (post.id.equals(postId)) {
                post.comments.add(new SocialModel.Comment("c_" + System.currentTimeMillis(), author, text, System.currentTimeMillis()));
                return;
            }
        }
    }

    public synchronized SocialModel.VoiceSpace createSpace(String title, String host, UUID hostUUID) {
        String id = "space_" + System.currentTimeMillis();
        SocialModel.VoiceSpace space = new SocialModel.VoiceSpace(id, title, host, hostUUID, 1);
        spaces.add(0, space);
        return space;
    }

    // --- CineBloco Screen Broadcast Integration ---

    /**
     * Broadcasts social network content to a CineBloco Screen in the world.
     */
    public void castToScreen(Level level, BlockPos screenPos, CineBlocoLinkManager.SocialMode mode,
                             String title, String author, String text, String mediaId, int likes, List<String> speakers) {
        if (level == null || screenPos == null) return;
        CineBlocoLinkManager.updateSocialCast(level, screenPos, mode, title, author, text, mediaId, likes, speakers);
    }
}

