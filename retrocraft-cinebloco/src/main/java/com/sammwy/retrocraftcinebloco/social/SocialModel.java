package com.sammwy.retrocraftcinebloco.social;

import net.minecraft.core.BlockPos;

import java.util.*;

/**
 * Domain data models for PeraGram, PeraChirp, PeraTok, and PeraClub.
 */
public final class SocialModel {

    public static class Comment {
        public final String id;
        public final String author;
        public final String text;
        public final long timestamp;

        public Comment(String id, String author, String text, long timestamp) {
            this.id = id;
            this.author = author;
            this.text = text;
            this.timestamp = timestamp;
        }
    }

    public static class GramPost {
        public final String id;
        public final String author;
        public final UUID authorUUID;
        public final String photoId;
        public String caption;
        public String location;
        public long timestamp;
        public int likes;
        public final Set<String> likedBy = new HashSet<>();
        public final List<Comment> comments = new ArrayList<>();

        public GramPost(String id, String author, UUID authorUUID, String photoId, String caption, String location, long timestamp, int likes) {
            this.id = id;
            this.author = author;
            this.authorUUID = authorUUID;
            this.photoId = photoId;
            this.caption = caption;
            this.location = location;
            this.timestamp = timestamp;
            this.likes = likes;
        }

        public boolean isLikedBy(String playerName) {
            return likedBy.contains(playerName);
        }
    }

    public static class ChirpPost {
        public final String id;
        public final String author;
        public final UUID authorUUID;
        public String tag;
        public String content;
        public long timestamp;
        public int likes;
        public int reposts;
        public final Set<String> likedBy = new HashSet<>();

        public ChirpPost(String id, String author, UUID authorUUID, String tag, String content, long timestamp, int likes, int reposts) {
            this.id = id;
            this.author = author;
            this.authorUUID = authorUUID;
            this.tag = tag;
            this.content = content;
            this.timestamp = timestamp;
            this.likes = likes;
            this.reposts = reposts;
        }

        public boolean isLikedBy(String playerName) {
            return likedBy.contains(playerName);
        }
    }

    public static class TokClip {
        public final String id;
        public final String title;
        public final String creator;
        public final UUID creatorUUID;
        public final String musicTrack;
        public final String gameOrVideo;
        public int views;
        public int likes;
        public int comments;
        public final int gradientStart;
        public final int gradientEnd;
        public final Set<String> likedBy = new HashSet<>();

        public TokClip(String id, String title, String creator, UUID creatorUUID, String musicTrack, String gameOrVideo, int views, int likes, int comments, int gradientStart, int gradientEnd) {
            this.id = id;
            this.title = title;
            this.creator = creator;
            this.creatorUUID = creatorUUID;
            this.musicTrack = musicTrack;
            this.gameOrVideo = gameOrVideo;
            this.views = views;
            this.likes = likes;
            this.comments = comments;
            this.gradientStart = gradientStart;
            this.gradientEnd = gradientEnd;
        }

        public boolean isLikedBy(String playerName) {
            return likedBy.contains(playerName);
        }
    }

    public static class VoiceSpace {
        public final String id;
        public String title;
        public String host;
        public UUID hostUUID;
        public final List<String> speakers = new ArrayList<>();
        public final Set<String> handsRaised = new LinkedHashSet<>();
        public int listenersCount;
        public BlockPos activeScreenPos = null;
        public boolean isLive = true;

        public VoiceSpace(String id, String title, String host, UUID hostUUID, int listenersCount) {
            this.id = id;
            this.title = title;
            this.host = host;
            this.hostUUID = hostUUID;
            this.listenersCount = listenersCount;
            this.speakers.add(host);
        }
    }

    private SocialModel() {}
}

