package com.sammwy.retrocraftcinebloco.tournament;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;

import java.util.*;

/**
 * Competitive tournament and arcade gaming record for a player.
 */
public class TournamentPlayerStats {

    public final String playerName;
    public int eloRating = 1200;
    public int matchesPlayed = 0;
    public int matchesWon = 0;
    public int matchesLost = 0;
    public int currentStreak = 0;
    public int bestStreak = 0;
    public int tournamentsWon = 0;
    public int tournamentsEntered = 0;
    public int totalEmeraldsWon = 0;
    public String favoriteGame = "Street Fighter II";

    public static class MatchRecord {
        public final String opponent;
        public final int myScore;
        public final int oppScore;
        public final boolean won;
        public final String game;
        public final long timestamp;

        public MatchRecord(String opponent, int myScore, int oppScore, boolean won, String game, long timestamp) {
            this.opponent = opponent;
            this.myScore = myScore;
            this.oppScore = oppScore;
            this.won = won;
            this.game = game;
            this.timestamp = timestamp;
        }

        public CompoundTag toTag() {
            CompoundTag tag = new CompoundTag();
            tag.putString("Opponent", opponent);
            tag.putInt("MyScore", myScore);
            tag.putInt("OppScore", oppScore);
            tag.putBoolean("Won", won);
            tag.putString("Game", game);
            tag.putLong("Time", timestamp);
            return tag;
        }

        public static MatchRecord fromTag(CompoundTag tag) {
            return new MatchRecord(
                    tag.getString("Opponent"),
                    tag.getInt("MyScore"),
                    tag.getInt("OppScore"),
                    tag.getBoolean("Won"),
                    tag.getString("Game"),
                    tag.getLong("Time")
            );
        }

        public void write(FriendlyByteBuf buf) {
            buf.writeUtf(opponent != null ? opponent : "1P", 64);
            buf.writeVarInt(myScore);
            buf.writeVarInt(oppScore);
            buf.writeBoolean(won);
            buf.writeUtf(game != null ? game : "Arcade", 64);
            buf.writeLong(timestamp);
        }

        public static MatchRecord read(FriendlyByteBuf buf) {
            return new MatchRecord(
                    buf.readUtf(64),
                    buf.readVarInt(),
                    buf.readVarInt(),
                    buf.readBoolean(),
                    buf.readUtf(64),
                    buf.readLong()
            );
        }
    }

    public final List<MatchRecord> matchHistory = new ArrayList<>();
    public final Map<String, Integer> arcadeScores = new LinkedHashMap<>();

    public TournamentPlayerStats(String playerName) {
        this.playerName = playerName;
    }

    public int getWinrate() {
        if (matchesPlayed <= 0) return 0;
        return (int) Math.round(((double) matchesWon / matchesPlayed) * 100.0);
    }

    public String getTierName() {
        if (eloRating >= 1900) return "👑 Leyenda EVO";
        if (eloRating >= 1700) return "💎 Platino";
        if (eloRating >= 1500) return "🥇 Oro";
        if (eloRating >= 1300) return "🥈 Plata";
        return "🥉 Bronce";
    }

    public int getTierColor() {
        if (eloRating >= 1900) return 0xFFFFD60A; // Gold
        if (eloRating >= 1700) return 0xFF5AC8FA; // Cyan / Diamond
        if (eloRating >= 1500) return 0xFFFFCC00; // Gold
        if (eloRating >= 1300) return 0xFFC0C0C0; // Silver
        return 0xFFCD7F32; // Bronze
    }

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Player", playerName);
        tag.putInt("Elo", eloRating);
        tag.putInt("Played", matchesPlayed);
        tag.putInt("Won", matchesWon);
        tag.putInt("Lost", matchesLost);
        tag.putInt("Streak", currentStreak);
        tag.putInt("BestStreak", bestStreak);
        tag.putInt("TourneysWon", tournamentsWon);
        tag.putInt("TourneysEntered", tournamentsEntered);
        tag.putInt("Emeralds", totalEmeraldsWon);
        tag.putString("FavoriteGame", favoriteGame != null ? favoriteGame : "Street Fighter II");

        ListTag histList = new ListTag();
        for (MatchRecord m : matchHistory) histList.add(m.toTag());
        tag.put("History", histList);

        CompoundTag arcTag = new CompoundTag();
        for (Map.Entry<String, Integer> e : arcadeScores.entrySet()) {
            arcTag.putInt(e.getKey(), e.getValue());
        }
        tag.put("Arcades", arcTag);
        return tag;
    }

    public static TournamentPlayerStats fromTag(CompoundTag tag) {
        TournamentPlayerStats s = new TournamentPlayerStats(tag.getString("Player"));
        s.eloRating = tag.contains("Elo") ? tag.getInt("Elo") : 1200;
        s.matchesPlayed = tag.getInt("Played");
        s.matchesWon = tag.getInt("Won");
        s.matchesLost = tag.getInt("Lost");
        s.currentStreak = tag.getInt("Streak");
        s.bestStreak = tag.getInt("BestStreak");
        s.tournamentsWon = tag.getInt("TourneysWon");
        s.tournamentsEntered = tag.getInt("TourneysEntered");
        s.totalEmeraldsWon = tag.getInt("Emeralds");
        if (tag.contains("FavoriteGame")) s.favoriteGame = tag.getString("FavoriteGame");

        if (tag.contains("History", Tag.TAG_LIST)) {
            ListTag hist = tag.getList("History", Tag.TAG_COMPOUND);
            for (int i = 0; i < hist.size(); i++) {
                s.matchHistory.add(MatchRecord.fromTag(hist.getCompound(i)));
            }
        }

        if (tag.contains("Arcades", Tag.TAG_COMPOUND)) {
            CompoundTag arc = tag.getCompound("Arcades");
            for (String k : arc.getAllKeys()) {
                s.arcadeScores.put(k, arc.getInt(k));
            }
        }
        return s;
    }

    public void writeToBuf(FriendlyByteBuf buf) {
        buf.writeUtf(playerName != null ? playerName : "Player", 64);
        buf.writeVarInt(eloRating);
        buf.writeVarInt(matchesPlayed);
        buf.writeVarInt(matchesWon);
        buf.writeVarInt(matchesLost);
        buf.writeVarInt(currentStreak);
        buf.writeVarInt(bestStreak);
        buf.writeVarInt(tournamentsWon);
        buf.writeVarInt(tournamentsEntered);
        buf.writeVarInt(totalEmeraldsWon);
        buf.writeUtf(favoriteGame != null ? favoriteGame : "Street Fighter II", 64);

        buf.writeVarInt(matchHistory.size());
        for (MatchRecord m : matchHistory) m.write(buf);

        buf.writeVarInt(arcadeScores.size());
        for (Map.Entry<String, Integer> e : arcadeScores.entrySet()) {
            buf.writeUtf(e.getKey(), 64);
            buf.writeVarInt(e.getValue());
        }
    }

    public static TournamentPlayerStats readFromBuf(FriendlyByteBuf buf) {
        TournamentPlayerStats s = new TournamentPlayerStats(buf.readUtf(64));
        s.eloRating = buf.readVarInt();
        s.matchesPlayed = buf.readVarInt();
        s.matchesWon = buf.readVarInt();
        s.matchesLost = buf.readVarInt();
        s.currentStreak = buf.readVarInt();
        s.bestStreak = buf.readVarInt();
        s.tournamentsWon = buf.readVarInt();
        s.tournamentsEntered = buf.readVarInt();
        s.totalEmeraldsWon = buf.readVarInt();
        s.favoriteGame = buf.readUtf(64);

        int hCount = buf.readVarInt();
        for (int i = 0; i < hCount; i++) {
            s.matchHistory.add(MatchRecord.read(buf));
        }

        int aCount = buf.readVarInt();
        for (int i = 0; i < aCount; i++) {
            s.arcadeScores.put(buf.readUtf(64), buf.readVarInt());
        }
        return s;
    }
}

