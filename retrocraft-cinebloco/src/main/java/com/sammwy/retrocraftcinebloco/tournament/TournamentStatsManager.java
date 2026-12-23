package com.sammwy.retrocraftcinebloco.tournament;

import com.sammwy.retrocraftcinebloco.network.BridgeNetworking;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-side and client-synchronized tournament player statistics registry.
 * Automatically tracks matches, win streaks, ELO rankings, arcade records, and tournament trophies.
 */
public final class TournamentStatsManager {

    private static final TournamentStatsManager INSTANCE = new TournamentStatsManager();

    public static TournamentStatsManager get() {
        return INSTANCE;
    }

    /**
     * Calculates winning probability of Fighter A against Fighter B using standard FIDE/EVO ELO formula.
     */
    public static double calculateWinProbability(int eloA, int eloB) {
        return 1.0 / (1.0 + Math.pow(10.0, (eloB - eloA) / 400.0));
    }

    /**
     * Calculates dynamic decimal betting odds for Fighter A against Fighter B.
     * Incorporates bookmaker margin, bounded between 1.10x (heavy favorite) and 5.00x (massive underdog).
     */
    public static double calculateOdds(int myElo, int oppElo) {
        double prob = calculateWinProbability(myElo, oppElo);
        double rawOdds = (1.0 / Math.max(0.04, prob)) * 0.95;
        double rounded = Math.round(rawOdds * 100.0) / 100.0;
        return Math.max(1.10, Math.min(5.00, rounded));
    }

    private final Map<String, TournamentPlayerStats> playerStats = new ConcurrentHashMap<>();

    private TournamentStatsManager() {
        seedInitialPlayers();
    }

    private void seedInitialPlayers() {
        // No dummy seed players - real players register dynamically
    }

    public synchronized TournamentPlayerStats getOrCreateStats(String playerName) {
        if (playerName == null || playerName.isBlank()) playerName = "Player";
        return playerStats.computeIfAbsent(playerName, TournamentPlayerStats::new);
    }

    public synchronized List<TournamentPlayerStats> getLeaderboard() {
        List<TournamentPlayerStats> list = new ArrayList<>(playerStats.values());
        list.sort((a, b) -> {
            if (b.eloRating != a.eloRating) return Integer.compare(b.eloRating, a.eloRating);
            return Integer.compare(b.matchesWon, a.matchesWon);
        });
        return list;
    }

    public synchronized void recordMatch(Level level, String winner, String loser, String game, int winnerScore, int loserScore) {
        if (winner == null || loser == null || winner.isBlank() || loser.isBlank()) return;

        TournamentPlayerStats wStats = getOrCreateStats(winner);
        TournamentPlayerStats lStats = getOrCreateStats(loser);

        long now = System.currentTimeMillis();

        // Update Winner
        wStats.matchesPlayed++;
        wStats.matchesWon++;
        wStats.currentStreak++;
        wStats.bestStreak = Math.max(wStats.bestStreak, wStats.currentStreak);
        wStats.eloRating += 20;
        wStats.favoriteGame = (game != null && !game.isBlank()) ? game : wStats.favoriteGame;
        wStats.matchHistory.add(0, new TournamentPlayerStats.MatchRecord(loser, winnerScore, loserScore, true, game, now));

        // Update Loser
        lStats.matchesPlayed++;
        lStats.matchesLost++;
        lStats.currentStreak = 0;
        lStats.eloRating = Math.max(100, lStats.eloRating - 15);
        lStats.matchHistory.add(0, new TournamentPlayerStats.MatchRecord(winner, loserScore, winnerScore, false, game, now));

        if (level instanceof ServerLevel sl) {
            saveData(sl);
            broadcastStats(sl, winner);
            broadcastStats(sl, loser);
        }
    }

    public synchronized void recordTournamentWin(Level level, String champion, int prizePool) {
        if (champion == null || champion.isBlank()) return;
        TournamentPlayerStats champStats = getOrCreateStats(champion);
        champStats.tournamentsWon++;
        champStats.totalEmeraldsWon += prizePool;
        champStats.eloRating += 75;

        if (level instanceof ServerLevel sl) {
            saveData(sl);
            broadcastStats(sl, champion);
        }
    }

    public synchronized void recordArcadeScore(Level level, String playerName, String game, int score) {
        if (playerName == null || game == null || score <= 0) return;
        TournamentPlayerStats s = getOrCreateStats(playerName);
        int prev = s.arcadeScores.getOrDefault(game, 0);
        if (score > prev) {
            s.arcadeScores.put(game, score);
            if (level instanceof ServerLevel sl) {
                saveData(sl);
                broadcastStats(sl, playerName);
            }
        }
    }

    public void broadcastStats(ServerLevel level, String playerName) {
        TournamentPlayerStats stats = getOrCreateStats(playerName);
        SyncPlayerStatsPacket packet = new SyncPlayerStatsPacket(stats, getLeaderboard());
        for (ServerPlayer player : level.players()) {
            BridgeNetworking.sendToPlayer(packet, player);
        }
    }

    // --- Server SavedData Persistence ---

    public static class TournamentDataStorage extends SavedData {
        private static final String DATA_NAME = "retrocraft_tournament_stats";

        public static TournamentDataStorage load(CompoundTag tag) {
            TournamentDataStorage storage = new TournamentDataStorage();
            if (tag.contains("Players", Tag.TAG_LIST)) {
                ListTag pList = tag.getList("Players", Tag.TAG_COMPOUND);
                for (int i = 0; i < pList.size(); i++) {
                    TournamentPlayerStats stats = TournamentPlayerStats.fromTag(pList.getCompound(i));
                    TournamentStatsManager.get().playerStats.put(stats.playerName, stats);
                }
            }
            return storage;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            ListTag pList = new ListTag();
            for (TournamentPlayerStats s : TournamentStatsManager.get().playerStats.values()) {
                pList.add(s.toTag());
            }
            tag.put("Players", pList);
            return tag;
        }
    }

    public void saveData(ServerLevel level) {
        TournamentDataStorage storage = level.getDataStorage().computeIfAbsent(
                TournamentDataStorage::load,
                TournamentDataStorage::new,
                TournamentDataStorage.DATA_NAME
        );
        storage.setDirty();
    }
}

