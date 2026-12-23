package com.sammwy.retrocraftcinebloco.tournament;

import com.sammwy.retrocraftcinebloco.link.CineBlocoLinkManager;
import com.sammwy.retrocraftcinebloco.network.BridgeNetworking;
import dev.cinebloco.block.ScreenBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.network.PacketDistributor;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Universal Server and Client Tournament Registry for Retrocraft & CineBloco.
 * Ensures all EVO competitions are visible anywhere in the world and automatically
 * coordinates Dynamic Island match alerts, CineBloco stadium displays, and betting odds.
 */
public final class TournamentRegistry extends SavedData {

    private static final String DATA_NAME = "retrocraft_evo_tournaments";
    private static final TournamentRegistry INSTANCE = new TournamentRegistry();

    // Client-side cache
    private static final List<EvoTournament> CLIENT_TOURNAMENTS = new CopyOnWriteArrayList<>();

    public static TournamentRegistry get() {
        return INSTANCE;
    }

    public static List<EvoTournament> getClientTournaments() {
        return CLIENT_TOURNAMENTS;
    }

    public static void setClientTournaments(List<EvoTournament> list) {
        CLIENT_TOURNAMENTS.clear();
        if (list != null) {
            CLIENT_TOURNAMENTS.addAll(list);
        }
    }

    // Server-side tournament store
    private final Map<String, EvoTournament> tournaments = new ConcurrentHashMap<>();

    public TournamentRegistry() {}

    public synchronized List<EvoTournament> getAllTournaments() {
        return new ArrayList<>(tournaments.values());
    }

    public synchronized EvoTournament getTournament(String id) {
        if (id == null) return null;
        return tournaments.get(id);
    }

    public synchronized EvoTournament createTournament(String title, String game, String creator,
                                                       boolean doubleElim, int entryFee, int maxParticipants,
                                                       BlockPos linkedScreenPos) {
        String id = "evo_" + System.currentTimeMillis();
        EvoTournament t = new EvoTournament(id, title, game, creator, doubleElim, entryFee, maxParticipants);
        t.linkedScreenPos = linkedScreenPos;
        tournaments.put(id, t);
        setDirty();
        syncToAll();
        return t;
    }

    public synchronized boolean joinTournament(String tournamentId, ServerPlayer player) {
        if (player == null) return false;
        EvoTournament t = tournaments.get(tournamentId);
        if (t == null || t.status != EvoTournament.Status.REGISTRATION_OPEN) return false;

        String name = player.getGameProfile().getName();
        if (t.isParticipant(name)) return false;
        if (t.participants.size() >= t.maxParticipants) return false;

        // Deduct entry fee in emeralds if required
        if (t.entryFee > 0 && !player.isCreative()) {
            int feeRemaining = t.entryFee;
            int countInInv = 0;
            for (ItemStack is : player.getInventory().items) {
                if (is.is(Items.EMERALD)) countInInv += is.getCount();
            }
            if (countInInv < feeRemaining) {
                player.displayClientMessage(Component.literal("§c⚠️ Necesitas " + t.entryFee + " esmeraldas para la cuota de inscripción."), true);
                return false;
            }

            for (ItemStack is : player.getInventory().items) {
                if (is.is(Items.EMERALD)) {
                    int take = Math.min(feeRemaining, is.getCount());
                    is.shrink(take);
                    feeRemaining -= take;
                    if (feeRemaining <= 0) break;
                }
            }
            t.prizePool += t.entryFee;
        }

        t.participants.add(name);
        setDirty();
        syncToAll();

        // Update stats
        TournamentStatsManager.get().getOrCreateStats(name).tournamentsEntered++;

        // Sound & stadium broadcast
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 1.0f, 1.4f);
        broadcastServerMessage(player.serverLevel(), "§a✍️ [TORNEO EVO] §f" + name + " §7se ha inscrito en §e\"" + t.title + "\" §7(§f" + t.participants.size() + "/" + t.maxParticipants + "§7)!");

        // If linked to CineBloco screen, sync screen config
        syncWithScreen(player.serverLevel(), t);
        return true;
    }

    public synchronized boolean leaveTournament(String tournamentId, ServerPlayer player) {
        if (player == null) return false;
        EvoTournament t = tournaments.get(tournamentId);
        if (t == null || t.status != EvoTournament.Status.REGISTRATION_OPEN) return false;

        String name = player.getGameProfile().getName();
        if (!t.isParticipant(name)) return false;

        t.participants.remove(name);
        // Refund entry fee if any
        if (t.entryFee > 0 && !player.isCreative()) {
            player.getInventory().add(new ItemStack(Items.EMERALD, t.entryFee));
            t.prizePool = Math.max(0, t.prizePool - t.entryFee);
        }

        setDirty();
        syncToAll();
        player.displayClientMessage(Component.literal("§cHas salido de la inscripción del torneo."), true);
        syncWithScreen(player.serverLevel(), t);
        return true;
    }

    public synchronized boolean addTestRival(String tournamentId, ServerLevel level) {
        EvoTournament t = tournaments.get(tournamentId);
        if (t == null || t.status != EvoTournament.Status.REGISTRATION_OPEN) return false;

        int botNum = 1;
        String botName = "Rival " + botNum;
        while (t.isParticipant(botName)) {
            botNum++;
            botName = "Rival " + botNum;
        }
        t.participants.add(botName);
        setDirty();
        syncToAll();
        if (level != null) {
            syncWithScreen(level, t);
        }
        return true;
    }

    public synchronized boolean generateBracket(String tournamentId, ServerLevel level) {
        EvoTournament t = tournaments.get(tournamentId);
        if (t == null) return false;

        if (t.participants.size() < 2) {
            t.participants.add("Rival 2P");
        }

        List<String> pool = new ArrayList<>(t.participants);
        Collections.shuffle(pool);

        t.bracketMatches.clear();
        t.losersBracketMatches.clear();

        for (int i = 0; i < pool.size(); i += 2) {
            String p1 = pool.get(i);
            String p2 = (i + 1 < pool.size()) ? pool.get(i + 1) : "BYE";
            t.bracketMatches.add(p1 + " vs " + p2);
        }

        t.status = EvoTournament.Status.IN_PROGRESS;
        int n = pool.size();
        if (n <= 2) t.roundName = "GRAN FINAL";
        else if (n <= 4) t.roundName = "SEMIFINALES";
        else if (n <= 8) t.roundName = "CUARTOS DE FINAL";
        else t.roundName = "OCTAVOS DE FINAL";

        String firstMatch = t.bracketMatches.remove(0);
        String[] parts = firstMatch.split(" vs ");
        t.matchP1 = parts[0].trim();
        t.matchP2 = (parts.length > 1) ? parts[1].trim() : "BYE";
        t.winsP1 = 0;
        t.winsP2 = 0;

        // Dynamic ELO Odds calculation
        int elo1 = TournamentStatsManager.get().getOrCreateStats(t.matchP1).eloRating;
        int elo2 = TournamentStatsManager.get().getOrCreateStats(t.matchP2).eloRating;
        t.p1Odds = TournamentStatsManager.calculateOdds(elo1, elo2);
        t.p2Odds = TournamentStatsManager.calculateOdds(elo2, elo1);

        setDirty();
        syncToAll();

        if (level != null) {
            broadcastServerMessage(level, "§6🏆 [TORNEO EVO] §e¡" + t.title + " HA COMENZADO! §f" + t.roundName + ": §a" + t.matchP1 + " §7vs §c" + t.matchP2);
            syncWithScreen(level, t);
        }
        return true;
    }

    public synchronized boolean recordWin(String tournamentId, boolean isP1, ServerLevel level) {
        EvoTournament t = tournaments.get(tournamentId);
        if (t == null || t.status != EvoTournament.Status.IN_PROGRESS) return false;

        if (isP1) t.winsP1++;
        else t.winsP2++;

        int needed = 2; // Best of 3 / First to 2
        if (t.winsP1 >= needed || t.winsP2 >= needed) {
            String winner = (t.winsP1 >= needed) ? t.matchP1 : t.matchP2;
            String loser = (t.winsP1 >= needed) ? t.matchP2 : t.matchP1;

            // Update stats
            TournamentStatsManager.get().recordMatch(level, winner, loser, t.game, Math.max(t.winsP1, t.winsP2), Math.min(t.winsP1, t.winsP2));

            // Settle all bets placed on this match
            settleBetsForMatch(level, t, winner, loser);

            // Double Elimination routing
            if (t.doubleElimination && !"BYE".equalsIgnoreCase(loser) && !loser.startsWith("Rival")) {
                t.losersBracketMatches.add(loser + " (Losers)");
            }

            if (!t.bracketMatches.isEmpty()) {
                String next = t.bracketMatches.remove(0);
                String[] parts = next.split(" vs ");
                t.matchP1 = parts[0].trim();
                t.matchP2 = (parts.length > 1) ? parts[1].trim() : "BYE";
                t.winsP1 = 0;
                t.winsP2 = 0;

                int elo1 = TournamentStatsManager.get().getOrCreateStats(t.matchP1).eloRating;
                int elo2 = TournamentStatsManager.get().getOrCreateStats(t.matchP2).eloRating;
                t.p1Odds = TournamentStatsManager.calculateOdds(elo1, elo2);
                t.p2Odds = TournamentStatsManager.calculateOdds(elo2, elo1);

                if (level != null) {
                    broadcastServerMessage(level, "§6⚡ [TORNEO EVO] §eSiguiente pelea: §a" + t.matchP1 + " §7vs §c" + t.matchP2);
                }
            } else {
                // Champion crowned!
                t.status = EvoTournament.Status.FINALIZED;
                t.champion = winner;
                t.roundName = "FINALIZADO";

                TournamentStatsManager.get().recordTournamentWin(level, winner, t.prizePool);

                if (level != null) {
                    broadcastServerMessage(level, "§6👑 [TORNEO EVO] ¡" + winner + " ES EL NUEVO CAMPEÓN DE " + t.title.toUpperCase() + "! 🏆 Premio: " + t.prizePool + " Esmeraldas.");

                    // Award emeralds to champion if online
                    ServerPlayer champPlayer = level.getServer().getPlayerList().getPlayerByName(winner);
                    if (champPlayer != null && t.prizePool > 0) {
                        champPlayer.getInventory().add(new ItemStack(Items.EMERALD, t.prizePool));
                        champPlayer.displayClientMessage(Component.literal("§6💰 ¡Has recibido el premio de " + t.prizePool + " Esmeraldas en tu inventario!"), false);
                    }
                }
            }
        }

        setDirty();
        syncToAll();
        if (level != null) {
            syncWithScreen(level, t);
        }
        return true;
    }

    public synchronized boolean deleteTournament(String tournamentId, ServerLevel level) {
        EvoTournament t = tournaments.remove(tournamentId);
        if (t != null) {
            setDirty();
            syncToAll();
            return true;
        }
        return false;
    }

    public synchronized void deleteAllTournaments() {
        for (EvoTournament t : tournaments.values()) {
            t.status = EvoTournament.Status.FINALIZED;
            t.matchP1 = "";
            t.matchP2 = "";
        }
        tournaments.clear();
        setDirty();
        syncToAll();
    }

    public synchronized boolean placeBet(String tournamentId, ServerPlayer player, String betOn, int amount) {
        if (player == null || amount <= 0) return false;
        EvoTournament t = tournaments.get(tournamentId);
        if (t == null || t.status != EvoTournament.Status.IN_PROGRESS) {
            player.displayClientMessage(Component.literal("§cEl torneo no tiene un combate activo para apostar."), true);
            return false;
        }

        if (!betOn.equalsIgnoreCase(t.matchP1) && !betOn.equalsIgnoreCase(t.matchP2)) {
            player.displayClientMessage(Component.literal("§cEl luchador seleccionado no está en el combate actual."), true);
            return false;
        }

        // Count emeralds in inventory
        int emeralds = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(Items.EMERALD)) {
                emeralds += stack.getCount();
            }
        }

        if (emeralds < amount && !player.isCreative()) {
            player.displayClientMessage(Component.literal("§cNo tienes suficientes esmeraldas en tu inventario. Requiere " + amount + "x 🟩."), true);
            return false;
        }

        // Deduct bet: Prefer PeraPay digital wallet, fallback to physical emeralds
        boolean paidWithPeraPay = PeraPayTournamentBridge.deductBet(player, amount, t.title, betOn);
        if (!paidWithPeraPay && !player.isCreative()) {
            int countInInv = 0;
            for (ItemStack stack : player.getInventory().items) {
                if (stack.is(Items.EMERALD)) countInInv += stack.getCount();
            }
            if (countInInv < amount) {
                player.displayClientMessage(Component.literal("§cNo tienes suficientes esmeraldas en tu inventario ni en tu cuenta PeraPay."), true);
                return false;
            }

            int toDeduct = amount;
            for (int i = 0; i < player.getInventory().items.size(); i++) {
                ItemStack stack = player.getInventory().items.get(i);
                if (stack.is(Items.EMERALD)) {
                    int take = Math.min(stack.getCount(), toDeduct);
                    stack.shrink(take);
                    toDeduct -= take;
                    if (toDeduct <= 0) break;
                }
            }
        }

        t.addBet(player.getGameProfile().getName(), betOn, amount);
        double odds = betOn.equalsIgnoreCase(t.matchP1) ? t.p1Odds : t.p2Odds;
        player.displayClientMessage(Component.literal("§a[EVO Apuestas] §fApostaste §e" + amount + " Esmeraldas §fa favor de §b" + betOn + " §7(Cuota x" + String.format(Locale.ROOT, "%.2f", odds) + ")"), false);

        setDirty();
        syncToAll();
        if (player.serverLevel() != null) {
            syncWithScreen(player.serverLevel(), t);
        }
        return true;
    }

    private void settleBetsForMatch(ServerLevel level, EvoTournament t, String winner, String loser) {
        if (t.bets.isEmpty() || level == null) return;

        for (EvoTournament.Bet b : t.bets) {
            if (winner.equalsIgnoreCase(b.betOn)) {
                double multiplier = winner.equalsIgnoreCase(t.matchP1) ? t.p1Odds : t.p2Odds;
                int payout = (int) Math.round(b.amount * multiplier);
                if (payout < b.amount) payout = b.amount + 1;

                ServerPlayer winnerPlayer = level.getServer().getPlayerList().getPlayerByName(b.player);
                if (winnerPlayer != null) {
                    boolean depositedPeraPay = PeraPayTournamentBridge.depositPrize(winnerPlayer, payout, t.title, multiplier);
                    if (!depositedPeraPay) {
                        winnerPlayer.getInventory().add(new ItemStack(Items.EMERALD, payout));
                    }
                    winnerPlayer.displayClientMessage(Component.literal("§6💰 [EVO Apuestas] §a¡Acertaste! §fGanaste §e+" + payout + " Esmeraldas §7(Apostado: " + b.amount + " x" + String.format(Locale.ROOT, "%.2f", multiplier) + ")"), false);
                }
            } else if (loser.equalsIgnoreCase(b.betOn)) {
                ServerPlayer loserPlayer = level.getServer().getPlayerList().getPlayerByName(b.player);
                if (loserPlayer != null) {
                    loserPlayer.displayClientMessage(Component.literal("§c❌ [EVO Apuestas] Tu apuesta de " + b.amount + " Esmeraldas por " + loser + " no resultó ganadora."), true);
                }
            }
        }

        t.bets.clear();
    }

    private void syncWithScreen(ServerLevel level, EvoTournament t) {
        if (level == null || t == null) return;

        BlockPos screenPos = t.linkedScreenPos;
        if (screenPos == null) {
            // Find nearest screen in level
            ScreenBlockEntity nearest = CineBlocoLinkManager.findNearestCineBlocoScreen(level, BlockPos.ZERO, 512);
            if (nearest != null) screenPos = nearest.getBlockPos();
        }

        if (screenPos != null) {
            ScreenBlockEntity master = CineBlocoLinkManager.resolveMasterScreen(level, screenPos);
            if (master != null) {
                CineBlocoLinkManager.ScreenLinkConfig cfg = CineBlocoLinkManager.getServerConfig(master);
                cfg.tournamentRound = t.roundName;
                cfg.matchP1 = t.matchP1;
                cfg.matchP2 = t.matchP2;
                cfg.winsP1 = t.winsP1;
                cfg.winsP2 = t.winsP2;
                cfg.p1Odds = t.p1Odds;
                cfg.p2Odds = t.p2Odds;
                cfg.prizePool = t.prizePool;
                cfg.lastChampion = t.champion;
                cfg.participants.clear();
                cfg.participants.addAll(t.participants);
                cfg.bracketMatches.clear();
                cfg.bracketMatches.addAll(t.bracketMatches);
                cfg.losersBracketMatches.clear();
                cfg.losersBracketMatches.addAll(t.losersBracketMatches);
                cfg.doubleElimination = t.doubleElimination;
                CineBlocoLinkManager.saveServerConfig(master, cfg);

                // Broadcast to screen viewers
                BridgeNetworking.sendToTracking(
                        new com.sammwy.retrocraftcinebloco.network.SyncScreenLinkPacket(master.getBlockPos(), cfg, false),
                        level, master.getBlockPos()
                );
            }
        }
    }

    private void broadcastServerMessage(ServerLevel level, String msg) {
        if (level == null || level.getServer() == null) return;
        level.getServer().getPlayerList().broadcastSystemMessage(Component.literal(msg), false);
    }

    public void syncToAll() {
        BridgeNetworking.CHANNEL.send(PacketDistributor.ALL.noArg(),
                new com.sammwy.retrocraftcinebloco.tournament.SyncTournamentListPacket(getAllTournaments()));
    }

    public void syncToPlayer(ServerPlayer player) {
        if (player == null) return;
        BridgeNetworking.sendToPlayer(
                new com.sammwy.retrocraftcinebloco.tournament.SyncTournamentListPacket(getAllTournaments()),
                player
        );
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (EvoTournament t : tournaments.values()) {
            list.add(t.toTag());
        }
        tag.put("Tournaments", list);
        return tag;
    }

    public void load(CompoundTag tag) {
        tournaments.clear();
        ListTag list = tag.getList("Tournaments", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            EvoTournament t = EvoTournament.fromTag(list.getCompound(i));
            if (t.id != null) {
                tournaments.put(t.id, t);
            }
        }
    }
}
