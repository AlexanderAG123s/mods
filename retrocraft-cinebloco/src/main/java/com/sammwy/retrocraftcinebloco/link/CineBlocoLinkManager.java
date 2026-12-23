package com.sammwy.retrocraftcinebloco.link;

import com.sammwy.retrocraft.content.block.entity.ConsoleBlockEntity;
import com.sammwy.retrocraft.content.block.entity.TVBlockEntity;
import com.sammwy.retrocraft.content.item.CartridgeItem;
import dev.cinebloco.block.ScreenBlock;
import dev.cinebloco.block.ScreenBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public final class CineBlocoLinkManager {

    public static final int MAX_BROADCAST_RADIUS = 24;
    public static final double MAX_BROADCAST_DIST_SQR = MAX_BROADCAST_RADIUS * MAX_BROADCAST_RADIUS;
    private static final String NBT_KEY = "RetrocraftBridge";

    public enum Mode {
        AUTO,
        MANUAL,
        OFF;

        public static Mode byIndex(int idx) {
            Mode[] v = values();
            return (idx >= 0 && idx < v.length) ? v[idx] : AUTO;
        }
    }

    public enum SocialMode {
        NONE,
        PHOTO_CAST,
        LIVE_TICKER,
        STAGE_PODIUM,
        CLIP_REEL,
        BRACKET_TREE,
        TOURNAMENT_STAGE;

        public static SocialMode byIndex(int idx) {
            SocialMode[] v = values();
            return (idx >= 0 && idx < v.length) ? v[idx] : NONE;
        }
    }

    public static final class ScreenLinkConfig {
        public Mode mode = Mode.AUTO;
        public BlockPos targetArcadePos = null;
        public boolean showScoreboard = true;

        // Social Network Screen Broadcast
        public SocialMode socialMode = SocialMode.NONE;
        public String socialTitle = "";
        public String socialAuthor = "";
        public String socialText = "";
        public String socialMediaId = "";
        public int socialLikes = 0;
        public final List<String> socialSpeakers = new ArrayList<>();

        // Built-in EVO Tournament state
        public String tournamentRound = "INSCRIPCIONES ABIERTAS";
        public final List<String> participants = new ArrayList<>();
        public final List<String> bracketMatches = new ArrayList<>();
        public final List<String> losersBracketMatches = new ArrayList<>();
        public boolean doubleElimination = true;
        public boolean isLosersFinals = false;
        public boolean grandFinalsReset = false;
        public boolean stadiumAudio = true;

        public String matchP1 = "";
        public String matchP2 = "";
        public int winsP1 = 0;
        public int winsP2 = 0;
        public boolean stageLocked = false;
        public int prizePool = 0;
        public String lastChampion = "";

        // Spectator Betting / Predictions
        public int totalBetsP1 = 0;
        public int totalBetsP2 = 0;
        public double p1Odds = 2.0;
        public double p2Odds = 2.0;
        public final Map<String, Integer> betsP1 = new HashMap<>();
        public final Map<String, Integer> betsP2 = new HashMap<>();

        public void updateDynamicOdds() {
            if (!matchP1.isEmpty() && !matchP2.isEmpty()) {
                int elo1 = com.sammwy.retrocraftcinebloco.tournament.TournamentStatsManager.get().getOrCreateStats(matchP1).eloRating;
                int elo2 = com.sammwy.retrocraftcinebloco.tournament.TournamentStatsManager.get().getOrCreateStats(matchP2).eloRating;
                p1Odds = com.sammwy.retrocraftcinebloco.tournament.TournamentStatsManager.calculateOdds(elo1, elo2);
                p2Odds = com.sammwy.retrocraftcinebloco.tournament.TournamentStatsManager.calculateOdds(elo2, elo1);
            } else {
                p1Odds = 2.0;
                p2Odds = 2.0;
            }
        }

        public CompoundTag toTag() {
            CompoundTag tag = new CompoundTag();
            tag.putInt("Mode", mode.ordinal());
            if (targetArcadePos != null) {
                tag.putLong("TargetArcade", targetArcadePos.asLong());
            }
            tag.putBoolean("ShowScoreboard", showScoreboard);

            // Social Network
            tag.putInt("SocialMode", socialMode.ordinal());
            tag.putString("SocialTitle", socialTitle != null ? socialTitle : "");
            tag.putString("SocialAuthor", socialAuthor != null ? socialAuthor : "");
            tag.putString("SocialText", socialText != null ? socialText : "");
            tag.putString("SocialMediaId", socialMediaId != null ? socialMediaId : "");
            tag.putInt("SocialLikes", socialLikes);
            ListTag spList = new ListTag();
            for (String sp : socialSpeakers) spList.add(StringTag.valueOf(sp));
            tag.put("SocialSpeakers", spList);

            tag.putString("TourneyRound", tournamentRound);
            tag.putString("MatchP1", matchP1);
            tag.putString("MatchP2", matchP2);
            tag.putInt("WinsP1", winsP1);
            tag.putInt("WinsP2", winsP2);
            tag.putBoolean("StageLocked", stageLocked);
            tag.putInt("PrizePool", prizePool);
            tag.putString("LastChampion", lastChampion);

            tag.putBoolean("DoubleElim", doubleElimination);
            tag.putBoolean("IsLosersFinals", isLosersFinals);
            tag.putBoolean("GrandFinalsReset", grandFinalsReset);
            tag.putBoolean("StadiumAudio", stadiumAudio);

            tag.putInt("TotalBetsP1", totalBetsP1);
            tag.putInt("TotalBetsP2", totalBetsP2);
            tag.putDouble("P1Odds", p1Odds);
            tag.putDouble("P2Odds", p2Odds);

            ListTag pList = new ListTag();
            for (String p : participants) pList.add(StringTag.valueOf(p));
            tag.put("Participants", pList);

            ListTag bList = new ListTag();
            for (String b : bracketMatches) bList.add(StringTag.valueOf(b));
            tag.put("Bracket", bList);

            ListTag lbList = new ListTag();
            for (String lb : losersBracketMatches) lbList.add(StringTag.valueOf(lb));
            tag.put("LosersBracket", lbList);

            CompoundTag b1Tag = new CompoundTag();
            for (Map.Entry<String, Integer> e : betsP1.entrySet()) b1Tag.putInt(e.getKey(), e.getValue());
            tag.put("BetsP1", b1Tag);

            CompoundTag b2Tag = new CompoundTag();
            for (Map.Entry<String, Integer> e : betsP2.entrySet()) b2Tag.putInt(e.getKey(), e.getValue());
            tag.put("BetsP2", b2Tag);

            return tag;
        }

        public static ScreenLinkConfig fromTag(CompoundTag tag) {
            ScreenLinkConfig cfg = new ScreenLinkConfig();
            if (tag == null || tag.isEmpty()) return cfg;
            cfg.mode = Mode.byIndex(tag.getInt("Mode"));
            if (tag.contains("TargetArcade", Tag.TAG_LONG)) {
                cfg.targetArcadePos = BlockPos.of(tag.getLong("TargetArcade"));
            }
            if (tag.contains("ShowScoreboard")) {
                cfg.showScoreboard = tag.getBoolean("ShowScoreboard");
            }
            if (tag.contains("SocialMode")) {
                cfg.socialMode = SocialMode.byIndex(tag.getInt("SocialMode"));
            }
            cfg.socialTitle = tag.getString("SocialTitle");
            cfg.socialAuthor = tag.getString("SocialAuthor");
            cfg.socialText = tag.getString("SocialText");
            cfg.socialMediaId = tag.getString("SocialMediaId");
            cfg.socialLikes = tag.getInt("SocialLikes");
            if (tag.contains("SocialSpeakers", Tag.TAG_LIST)) {
                ListTag spList = tag.getList("SocialSpeakers", Tag.TAG_STRING);
                for (int i = 0; i < spList.size(); i++) {
                    cfg.socialSpeakers.add(spList.getString(i));
                }
            }

            if (tag.contains("TourneyRound")) {
                cfg.tournamentRound = tag.getString("TourneyRound");
            }
            cfg.matchP1 = tag.getString("MatchP1");
            cfg.matchP2 = tag.getString("MatchP2");
            cfg.winsP1 = tag.getInt("WinsP1");
            cfg.winsP2 = tag.getInt("WinsP2");
            cfg.stageLocked = tag.getBoolean("StageLocked");
            cfg.prizePool = tag.getInt("PrizePool");
            cfg.lastChampion = tag.getString("LastChampion");

            if (tag.contains("DoubleElim")) cfg.doubleElimination = tag.getBoolean("DoubleElim");
            if (tag.contains("IsLosersFinals")) cfg.isLosersFinals = tag.getBoolean("IsLosersFinals");
            if (tag.contains("GrandFinalsReset")) cfg.grandFinalsReset = tag.getBoolean("GrandFinalsReset");
            if (tag.contains("StadiumAudio")) cfg.stadiumAudio = tag.getBoolean("StadiumAudio");

            cfg.totalBetsP1 = tag.getInt("TotalBetsP1");
            cfg.totalBetsP2 = tag.getInt("TotalBetsP2");
            cfg.p1Odds = tag.contains("P1Odds") ? tag.getDouble("P1Odds") : 2.0;
            cfg.p2Odds = tag.contains("P2Odds") ? tag.getDouble("P2Odds") : 2.0;

            if (tag.contains("Participants", Tag.TAG_LIST)) {
                ListTag pList = tag.getList("Participants", Tag.TAG_STRING);
                for (int i = 0; i < pList.size(); i++) {
                    cfg.participants.add(pList.getString(i));
                }
            }
            if (tag.contains("Bracket", Tag.TAG_LIST)) {
                ListTag bList = tag.getList("Bracket", Tag.TAG_STRING);
                for (int i = 0; i < bList.size(); i++) {
                    cfg.bracketMatches.add(bList.getString(i));
                }
            }
            if (tag.contains("LosersBracket", Tag.TAG_LIST)) {
                ListTag lbList = tag.getList("LosersBracket", Tag.TAG_STRING);
                for (int i = 0; i < lbList.size(); i++) {
                    cfg.losersBracketMatches.add(lbList.getString(i));
                }
            }

            if (tag.contains("BetsP1", Tag.TAG_COMPOUND)) {
                CompoundTag b1 = tag.getCompound("BetsP1");
                for (String k : b1.getAllKeys()) cfg.betsP1.put(k, b1.getInt(k));
            }
            if (tag.contains("BetsP2", Tag.TAG_COMPOUND)) {
                CompoundTag b2 = tag.getCompound("BetsP2");
                for (String k : b2.getAllKeys()) cfg.betsP2.put(k, b2.getInt(k));
            }
            return cfg;
        }

        public void writeToBuf(FriendlyByteBuf buf) {
            buf.writeVarInt(mode.ordinal());
            buf.writeBoolean(targetArcadePos != null);
            if (targetArcadePos != null) {
                buf.writeBlockPos(targetArcadePos);
            }
            buf.writeBoolean(showScoreboard);

            // Social Network
            buf.writeVarInt(socialMode.ordinal());
            buf.writeUtf(socialTitle != null ? socialTitle : "", 64);
            buf.writeUtf(socialAuthor != null ? socialAuthor : "", 64);
            buf.writeUtf(socialText != null ? socialText : "", 256);
            buf.writeUtf(socialMediaId != null ? socialMediaId : "", 128);
            buf.writeVarInt(socialLikes);
            buf.writeVarInt(socialSpeakers.size());
            for (String sp : socialSpeakers) buf.writeUtf(sp, 64);

            buf.writeUtf(tournamentRound, 64);
            buf.writeUtf(matchP1, 64);
            buf.writeUtf(matchP2, 64);
            buf.writeVarInt(winsP1);
            buf.writeVarInt(winsP2);
            buf.writeBoolean(stageLocked);
            buf.writeVarInt(prizePool);
            buf.writeUtf(lastChampion, 64);

            buf.writeBoolean(doubleElimination);
            buf.writeBoolean(isLosersFinals);
            buf.writeBoolean(grandFinalsReset);
            buf.writeBoolean(stadiumAudio);

            buf.writeVarInt(totalBetsP1);
            buf.writeVarInt(totalBetsP2);
            buf.writeDouble(p1Odds);
            buf.writeDouble(p2Odds);

            buf.writeVarInt(participants.size());
            for (String p : participants) buf.writeUtf(p, 64);

            buf.writeVarInt(bracketMatches.size());
            for (String b : bracketMatches) buf.writeUtf(b, 128);

            buf.writeVarInt(losersBracketMatches.size());
            for (String lb : losersBracketMatches) buf.writeUtf(lb, 128);

            buf.writeVarInt(betsP1.size());
            for (Map.Entry<String, Integer> e : betsP1.entrySet()) {
                buf.writeUtf(e.getKey(), 64);
                buf.writeVarInt(e.getValue());
            }

            buf.writeVarInt(betsP2.size());
            for (Map.Entry<String, Integer> e : betsP2.entrySet()) {
                buf.writeUtf(e.getKey(), 64);
                buf.writeVarInt(e.getValue());
            }
        }

        public static ScreenLinkConfig readFromBuf(FriendlyByteBuf buf) {
            ScreenLinkConfig cfg = new ScreenLinkConfig();
            cfg.mode = Mode.byIndex(buf.readVarInt());
            if (buf.readBoolean()) {
                cfg.targetArcadePos = buf.readBlockPos();
            }
            cfg.showScoreboard = buf.readBoolean();

            // Social Network
            cfg.socialMode = SocialMode.byIndex(buf.readVarInt());
            cfg.socialTitle = buf.readUtf(64);
            cfg.socialAuthor = buf.readUtf(64);
            cfg.socialText = buf.readUtf(256);
            cfg.socialMediaId = buf.readUtf(128);
            cfg.socialLikes = buf.readVarInt();
            int spCount = buf.readVarInt();
            for (int i = 0; i < spCount; i++) {
                cfg.socialSpeakers.add(buf.readUtf(64));
            }

            cfg.tournamentRound = buf.readUtf(64);
            cfg.matchP1 = buf.readUtf(64);
            cfg.matchP2 = buf.readUtf(64);
            cfg.winsP1 = buf.readVarInt();
            cfg.winsP2 = buf.readVarInt();
            cfg.stageLocked = buf.readBoolean();
            cfg.prizePool = buf.readVarInt();
            cfg.lastChampion = buf.readUtf(64);

            cfg.doubleElimination = buf.readBoolean();
            cfg.isLosersFinals = buf.readBoolean();
            cfg.grandFinalsReset = buf.readBoolean();
            cfg.stadiumAudio = buf.readBoolean();

            cfg.totalBetsP1 = buf.readVarInt();
            cfg.totalBetsP2 = buf.readVarInt();
            cfg.p1Odds = buf.readDouble();
            cfg.p2Odds = buf.readDouble();

            int pCount = buf.readVarInt();
            for (int i = 0; i < pCount; i++) cfg.participants.add(buf.readUtf(64));

            int bCount = buf.readVarInt();
            for (int i = 0; i < bCount; i++) cfg.bracketMatches.add(buf.readUtf(128));

            int lbCount = buf.readVarInt();
            for (int i = 0; i < lbCount; i++) cfg.losersBracketMatches.add(buf.readUtf(128));

            int b1Count = buf.readVarInt();
            for (int i = 0; i < b1Count; i++) {
                String k = buf.readUtf(64);
                int v = buf.readVarInt();
                cfg.betsP1.put(k, v);
            }

            int b2Count = buf.readVarInt();
            for (int i = 0; i < b2Count; i++) {
                String k = buf.readUtf(64);
                int v = buf.readVarInt();
                cfg.betsP2.put(k, v);
            }

            return cfg;
        }
    }

    private static final Map<BlockPos, ScreenLinkConfig> CLIENT_CACHE = new ConcurrentHashMap<>();

    private CineBlocoLinkManager() {}

    public static String getArcadeGameName(ConsoleBlockEntity console) {
        if (console == null || !console.hasCartridge()) return "";
        String gn = CartridgeItem.getGameName(console.getCartridge());
        if (gn == null || gn.isBlank()) {
            gn = console.getCartridge().getHoverName().getString();
        }
        return gn == null ? "" : gn;
    }

    public static ScreenBlockEntity resolveMasterScreen(Level level, BlockPos clickedPos) {
        if (level == null || clickedPos == null) return null;
        BlockState state = level.getBlockState(clickedPos);
        BlockPos mainPos = ScreenBlock.meio(clickedPos, state);
        if (mainPos == null) return null;
        BlockEntity be = level.getBlockEntity(mainPos);
        if (be instanceof ScreenBlockEntity sbe) {
            return sbe.controller() != null ? sbe.controller() : sbe;
        }
        return null;
    }

    public static ScreenBlockEntity findNearestCineBlocoScreen(Level level, BlockPos origin, int radius) {
        if (level == null || origin == null) return null;
        int minChunkX = (origin.getX() - radius) >> 4;
        int maxChunkX = (origin.getX() + radius) >> 4;
        int minChunkZ = (origin.getZ() - radius) >> 4;
        int maxChunkZ = (origin.getZ() + radius) >> 4;
        double bestDistSq = (double) radius * radius;
        ScreenBlockEntity best = null;

        for (int cx = minChunkX; cx <= maxChunkX; cx++) {
            for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                if (!level.hasChunk(cx, cz)) continue;
                LevelChunk chunk = level.getChunk(cx, cz);
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (be instanceof ScreenBlockEntity sbe && sbe.type().hasScreen()) {
                        ScreenBlockEntity master = sbe.controller() != null ? sbe.controller() : sbe;
                        double d = master.getBlockPos().distSqr(origin);
                        if (d <= bestDistSq) {
                            bestDistSq = d;
                            best = master;
                        }
                    }
                }
            }
        }
        return best;
    }

    public static ScreenLinkConfig getServerConfig(ScreenBlockEntity master) {
        if (master == null) return new ScreenLinkConfig();
        CompoundTag persistent = master.getPersistentData();
        if (persistent.contains(NBT_KEY, Tag.TAG_COMPOUND)) {
            return ScreenLinkConfig.fromTag(persistent.getCompound(NBT_KEY));
        }
        return new ScreenLinkConfig();
    }

    public static void saveServerConfig(ScreenBlockEntity master, ScreenLinkConfig config) {
        if (master == null || config == null) return;
        master.getPersistentData().put(NBT_KEY, config.toTag());
        master.setChanged();
    }

    public static void updateSocialCast(Level level, BlockPos pos, SocialMode mode,
                                        String title, String author, String text, String mediaId,
                                        int likes, List<String> speakers) {
        if (level == null || pos == null) return;
        ScreenBlockEntity master = resolveMasterScreen(level, pos);
        if (master == null && level.getBlockEntity(pos) instanceof ScreenBlockEntity sbe) {
            master = (sbe.controller() != null) ? sbe.controller() : sbe;
        }
        if (master == null) return;
        BlockPos masterPos = master.getBlockPos();

        ScreenLinkConfig cfg = (level instanceof ServerLevel) ? getServerConfig(master) : getClientConfig(masterPos);
        cfg.socialMode = mode;
        cfg.socialTitle = title != null ? title : "";
        cfg.socialAuthor = author != null ? author : "";
        cfg.socialText = text != null ? text : "";
        cfg.socialMediaId = mediaId != null ? mediaId : "";
        cfg.socialLikes = likes;
        cfg.socialSpeakers.clear();
        if (speakers != null) {
            cfg.socialSpeakers.addAll(speakers);
        }

        if (level instanceof ServerLevel sl) {
            saveServerConfig(master, cfg);
            com.sammwy.retrocraftcinebloco.network.BridgeNetworking.sendToTracking(
                    new com.sammwy.retrocraftcinebloco.network.SyncScreenLinkPacket(masterPos, cfg, false), sl, masterPos);
        } else {
            setClientConfig(masterPos, cfg);
        }
    }

    public static ScreenLinkConfig getClientConfig(BlockPos masterPos) {
        if (masterPos == null) return new ScreenLinkConfig();
        return CLIENT_CACHE.computeIfAbsent(masterPos.immutable(), k -> new ScreenLinkConfig());
    }

    public static void setClientConfig(BlockPos masterPos, ScreenLinkConfig config) {
        if (masterPos != null && config != null) {
            CLIENT_CACHE.put(masterPos.immutable(), config);
        }
    }

    public static Map<BlockPos, ScreenLinkConfig> getClientCache() {
        return Collections.unmodifiableMap(CLIENT_CACHE);
    }

    public static ScreenLinkConfig getConfig(Level level, ScreenBlockEntity screenBe) {
        if (screenBe == null) return new ScreenLinkConfig();
        ScreenBlockEntity master = screenBe.controller() != null ? screenBe.controller() : screenBe;
        if (level != null && !level.isClientSide()) {
            return getServerConfig(master);
        }
        return getClientConfig(master.getBlockPos());
    }

    public static List<ConsoleBlockEntity> findNearbyArcades(Level level, BlockPos screenPos, int radius) {
        if (level == null || screenPos == null) return Collections.emptyList();
        List<ConsoleBlockEntity> result = new ArrayList<>();
        int minChunkX = (screenPos.getX() - radius) >> 4;
        int maxChunkX = (screenPos.getX() + radius) >> 4;
        int minChunkZ = (screenPos.getZ() - radius) >> 4;
        int maxChunkZ = (screenPos.getZ() + radius) >> 4;
        double maxDistSq = (double) radius * radius;

        for (int cx = minChunkX; cx <= maxChunkX; cx++) {
            for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                if (!level.hasChunk(cx, cz)) continue;
                LevelChunk chunk = level.getChunk(cx, cz);
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (be instanceof ConsoleBlockEntity console) {
                        if (console.getBlockPos().distSqr(screenPos) <= maxDistSq) {
                            result.add(console);
                        }
                    }
                }
            }
        }

        result.sort(Comparator
                .<ConsoleBlockEntity, Boolean>comparing(c -> !(c.getInstanceId() != null && c.isLanActive()))
                .thenComparing(c -> c.getInstanceId() == null)
                .thenComparingDouble(c -> c.getBlockPos().distSqr(screenPos)));
        return result;
    }

    public static ConsoleBlockEntity resolveBroadcastConsole(Level level, ScreenBlockEntity screenBe) {
        if (level == null || screenBe == null) return null;
        ScreenBlockEntity master = screenBe.controller() != null ? screenBe.controller() : screenBe;
        BlockPos masterPos = master.getBlockPos();
        ScreenLinkConfig cfg = getConfig(level, master);

        if (cfg.mode == Mode.OFF) {
            return null;
        }

        if (cfg.mode == Mode.MANUAL && cfg.targetArcadePos != null) {
            if (cfg.targetArcadePos.distSqr(masterPos) <= MAX_BROADCAST_DIST_SQR) {
                BlockEntity be = level.getBlockEntity(cfg.targetArcadePos);
                if (be instanceof ConsoleBlockEntity console) {
                    if (console.getInstanceId() != null) {
                        return console;
                    }
                    ConsoleBlockEntity partner = console.findNearbyLanPeer(12);
                    if (partner != null && partner.getInstanceId() != null) {
                        return partner;
                    }
                    return console;
                }
            }
            return null;
        }

        List<ConsoleBlockEntity> nearby = findNearbyArcades(level, masterPos, MAX_BROADCAST_RADIUS);
        for (ConsoleBlockEntity c : nearby) {
            if (c.getInstanceId() != null) {
                return c;
            }
        }
        return null;
    }

    // =========================================================================
    // EVO TOURNAMENT ACTIONS ON CINEBLOCO SCREENS
    // =========================================================================

    public static boolean registerParticipant(ScreenLinkConfig cfg, String playerName) {
        if (playerName == null || playerName.isBlank()) return false;
        if (!cfg.participants.contains(playerName) && cfg.participants.size() < 16) {
            cfg.participants.add(playerName);
            return true;
        }
        return false;
    }

    public static boolean unregisterParticipant(ScreenLinkConfig cfg, String playerName) {
        return cfg.participants.remove(playerName);
    }

    public static void generateBracket(ScreenLinkConfig cfg) {
        List<String> pool = new ArrayList<>(cfg.participants);
        if (pool.size() < 2) return;
        Collections.shuffle(pool);

        cfg.bracketMatches.clear();
        cfg.losersBracketMatches.clear();
        cfg.isLosersFinals = false;
        cfg.grandFinalsReset = false;
        cfg.winsP1 = 0;
        cfg.winsP2 = 0;

        if (pool.size() >= 8) {
            cfg.tournamentRound = "CUARTOS DE FINAL (WINNERS)";
        } else if (pool.size() >= 4) {
            cfg.tournamentRound = "SEMIFINALES (WINNERS)";
        } else {
            cfg.tournamentRound = "GRAN FINAL";
        }

        for (int i = 0; i < pool.size(); i += 2) {
            String p1 = pool.get(i);
            String p2 = (i + 1 < pool.size()) ? pool.get(i + 1) : "BYE (Avanza)";
            cfg.bracketMatches.add(p1 + " vs " + p2);
        }
        cfg.matchP1 = pool.get(0);
        cfg.matchP2 = pool.size() > 1 ? pool.get(1) : "CPU";
        cfg.updateDynamicOdds();
    }

    public static void advanceWinner(ServerLevel level, BlockPos screenPos, ScreenLinkConfig cfg, ConsoleBlockEntity activeConsole, boolean p1Won) {
        if (p1Won) {
            cfg.winsP1++;
        } else {
            cfg.winsP2++;
        }

        // Stadium Sound: Immediate impact sound on each point scored
        if (cfg.stadiumAudio) {
            level.playSound(null, screenPos.getX() + 0.5, screenPos.getY() + 1.0, screenPos.getZ() + 0.5,
                    SoundEvents.ANVIL_LAND, SoundSource.RECORDS, 1.4f, 1.8f);
            level.playSound(null, screenPos.getX() + 0.5, screenPos.getY() + 1.0, screenPos.getZ() + 0.5,
                    SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.RECORDS, 1.8f, 1.2f);
        }

        // FT2 in Pools/Semis, FT3 in Grand Finals
        int targetWins = cfg.tournamentRound.contains("FINAL") && !cfg.tournamentRound.contains("CUARTOS") && !cfg.tournamentRound.contains("SEMI") ? 3 : 2;
        int currentWins = p1Won ? cfg.winsP1 : cfg.winsP2;
        if (!cfg.bracketMatches.isEmpty() && currentWins < targetWins) {
            return;
        }

        cfg.winsP1 = 0;
        cfg.winsP2 = 0;

        String winner = p1Won ? (cfg.matchP1.isEmpty() ? "1P" : cfg.matchP1) : (cfg.matchP2.isEmpty() ? "2P" : cfg.matchP2);
        String loser = p1Won ? (cfg.matchP2.isEmpty() ? "2P" : cfg.matchP2) : (cfg.matchP1.isEmpty() ? "1P" : cfg.matchP1);

        // Record competitive stats in TournamentStatsManager
        String arcadeGame = getArcadeGameName(activeConsole);
        com.sammwy.retrocraftcinebloco.tournament.TournamentStatsManager.get().recordMatch(
                level, winner, loser, !arcadeGame.isBlank() ? arcadeGame : "Street Fighter II",
                p1Won ? cfg.winsP1 : cfg.winsP2, p1Won ? cfg.winsP2 : cfg.winsP1);

        // 1. Payout Spectator Bets for this match using Dynamic ELO Odds!
        if (p1Won) {
            payoutBets(level, screenPos, cfg.betsP1, cfg.totalBetsP1, cfg.totalBetsP2, winner, cfg.p1Odds);
        } else {
            payoutBets(level, screenPos, cfg.betsP2, cfg.totalBetsP2, cfg.totalBetsP1, winner, cfg.p2Odds);
        }
        cfg.betsP1.clear();
        cfg.betsP2.clear();
        cfg.totalBetsP1 = 0;
        cfg.totalBetsP2 = 0;

        // 2. Play Stadium Announcer & Crowd Cheer on K.O.
        if (cfg.stadiumAudio) {
            level.playSound(null, screenPos.getX() + 0.5, screenPos.getY() + 2.0, screenPos.getZ() + 0.5,
                    SoundEvents.VILLAGER_CELEBRATE, SoundSource.RECORDS, 3.5f, 1.0f);
            level.playSound(null, screenPos.getX() + 0.5, screenPos.getY() + 2.0, screenPos.getZ() + 0.5,
                    SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.RECORDS, 2.0f, 1.2f);
        }

        if (cfg.bracketMatches.isEmpty()) {
            return;
        }

        // Check if this was a Grand Finals Bracket Reset match in Double Elimination
        if (cfg.doubleElimination && cfg.tournamentRound.contains("GRAN FINAL") && !cfg.grandFinalsReset && !p1Won) {
            cfg.grandFinalsReset = true;
            cfg.tournamentRound = "⚡ BRACKET RESET (GRAN FINAL 2)";
            broadcastArena(level, screenPos, "§6⚡ [EVO BRACKET RESET] §e¡" + winner + " gana desde Losers! ¡Se reinicia el Bracket para el combate definitivo!");
            level.playSound(null, screenPos, SoundEvents.RAID_HORN.value(), SoundSource.BLOCKS, 2.5f, 1.1f);
            return;
        }

        // Record winner checkmark in current match
        int resolvedIdx = -1;
        for (int i = 0; i < cfg.bracketMatches.size(); i++) {
            String m = cfg.bracketMatches.get(i);
            if (!m.contains("✔")) {
                cfg.bracketMatches.set(i, m + " ➔ ✔ " + winner);
                resolvedIdx = i;
                break;
            }
        }

        // If Double Elimination is active and loser is not a BYE/CPU, add to Losers Bracket
        if (cfg.doubleElimination && !loser.equals("CPU") && !loser.startsWith("BYE") && !cfg.tournamentRound.contains("LOSERS") && !cfg.tournamentRound.contains("FINAL")) {
            cfg.losersBracketMatches.add("Perdedor: " + loser);
        }

        // Advance to next match in the current round
        for (int i = resolvedIdx + 1; i < cfg.bracketMatches.size(); i++) {
            String m = cfg.bracketMatches.get(i);
            if (!m.contains("✔")) {
                String[] parts = m.split(" vs ");
                if (parts.length == 2) {
                    if (parts[1].startsWith("BYE")) {
                        cfg.bracketMatches.set(i, m + " ➔ ✔ " + parts[0]);
                        continue;
                    }
                    cfg.matchP1 = parts[0].trim();
                    cfg.matchP2 = parts[1].trim();
                    cfg.updateDynamicOdds();
                    return;
                }
            }
        }

        // Round completed: Collect survivors
        List<String> winners = new ArrayList<>();
        for (String m : cfg.bracketMatches) {
            int arrow = m.indexOf("➔ ✔ ");
            if (arrow >= 0) {
                winners.add(m.substring(arrow + 4).trim());
            }
        }

        if (winners.size() >= 2) {
            cfg.bracketMatches.clear();
            cfg.tournamentRound = winners.size() == 2 ? "GRAN FINAL" : "SEMIFINALES";
            for (int i = 0; i < winners.size(); i += 2) {
                String w1 = winners.get(i);
                String w2 = (i + 1 < winners.size()) ? winners.get(i + 1) : "BYE (Avanza)";
                cfg.bracketMatches.add(w1 + " vs " + w2);
            }
            cfg.matchP1 = winners.get(0);
            cfg.matchP2 = winners.get(1);
            cfg.updateDynamicOdds();
        } else {
            // TOURNAMENT COMPLETED! A NEW CHAMPION IS CROWNED!
            cfg.lastChampion = winner;
            cfg.tournamentRound = "🏆 CAMPEÓN EVO: " + winner;
            com.sammwy.retrocraftcinebloco.tournament.TournamentStatsManager.get().recordTournamentWin(level, winner, cfg.prizePool);
            payoutPrizePool(level, screenPos, cfg, winner, loser);

            // Grand Ceremony: Fireworks, Custom Trophy, and Fanfare!
            spawnCelebrationFireworks(level, screenPos);
            giveChampionTrophy(level, screenPos, winner, getArcadeGameName(activeConsole), cfg.prizePool);
            broadcastArena(level, screenPos, "§6§l🏆 ¡TENEMOS NUEVO CAMPEÓN EVO! §e§l" + winner + " §6se corona campeón supremo de la arena!");
            level.playSound(null, screenPos, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.BLOCKS, 3.0f, 1.0f);
        }
    }

    private static void payoutBets(ServerLevel level, BlockPos pos, Map<String, Integer> winningBets,
                                   int winPool, int losePool, String fighterName, double fighterOdds) {
        if (winPool <= 0) return;
        for (Map.Entry<String, Integer> entry : winningBets.entrySet()) {
            String bettor = entry.getKey();
            int bet = entry.getValue();

            // Dynamic odds calculation: profit is adjusted by fighterOdds multiplier
            double baseProfit = (losePool > 0) ? (((double) bet / (double) winPool) * losePool) : (bet * (fighterOdds - 1.0));
            int profit = (int) Math.max(1, Math.round(baseProfit * (Math.max(1.0, fighterOdds) / 1.5)));
            int totalReward = bet + profit;

            giveEmeralds(level, pos, bettor, totalReward);
            ServerPlayer sp = level.getServer().getPlayerList().getPlayerByName(bettor);
            if (sp != null) {
                String oddsStr = String.format(java.util.Locale.ROOT, "%.2fx", fighterOdds);
                sp.displayClientMessage(Component.literal("§a🎉 [APUESTAS EVO] ¡Ganaste tu predicción por " + fighterName + " (" + oddsStr + ")! +" + totalReward + " Esmeraldas (" + profit + " ganancia)."), true);
                level.playSound(null, sp.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 1.4f);
            }
        }
    }

    private static void spawnCelebrationFireworks(ServerLevel level, BlockPos pos) {
        for (int i = 0; i < 7; i++) {
            double ox = (Math.random() - 0.5) * 6.0;
            double oz = (Math.random() - 0.5) * 6.0;
            ItemStack fw = new ItemStack(Items.FIREWORK_ROCKET);
            CompoundTag tag = new CompoundTag();
            ListTag explosions = new ListTag();
            CompoundTag exp = new CompoundTag();
            exp.putByte("Type", (byte) (i % 2 == 0 ? 1 : 2));
            exp.putIntArray("Colors", new int[]{ 0xFFD700, 0xFF2200, 0x00D0FF, 0xA020F0 });
            exp.putIntArray("FadeColors", new int[]{ 0xFFFFFF, 0xFFE082 });
            exp.putBoolean("Flicker", true);
            exp.putBoolean("Trail", true);
            explosions.add(exp);
            tag.put("Explosions", explosions);
            tag.putByte("Flight", (byte) 1);
            fw.getOrCreateTag().put("Fireworks", tag);

            FireworkRocketEntity rocket = new FireworkRocketEntity(level,
                    pos.getX() + 0.5 + ox, pos.getY() + 3.0, pos.getZ() + 0.5 + oz, fw);
            level.addFreshEntity(rocket);
        }
    }

    private static void giveChampionTrophy(ServerLevel level, BlockPos pos, String championName, String gameName, int prize) {
        ItemStack trophy = new ItemStack(Items.GOLD_BLOCK);
        CompoundTag display = trophy.getOrCreateTagElement("display");
        display.putString("Name", Component.Serializer.toJson(Component.literal("§6§l🏆 TROFEO OFICIAL TORNEO EVO").withStyle(Style.EMPTY.withItalic(false))));

        ListTag lore = new ListTag();
        lore.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal("§e👑 Gran Campeón: §f" + championName).withStyle(Style.EMPTY.withItalic(false)))));
        String g = (gameName != null && !gameName.isBlank()) ? gameName : "Arcade Master";
        lore.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal("§b🕹️ Disciplina: §f" + g).withStyle(Style.EMPTY.withItalic(false)))));
        lore.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal("§a💎 Pozo Otorgado: §f" + prize + " Esmeraldas").withStyle(Style.EMPTY.withItalic(false)))));
        lore.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal("§7📅 Fecha: §f" + LocalDate.now()).withStyle(Style.EMPTY.withItalic(false)))));
        lore.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal("§d★ Leyenda de la Arena Arcade ★").withStyle(Style.EMPTY.withItalic(false)))));
        display.put("Lore", lore);

        ServerPlayer target = level.getServer().getPlayerList().getPlayerByName(championName);
        if (target != null) {
            if (!target.getInventory().add(trophy)) {
                target.drop(trophy, false);
            }
        } else {
            ItemEntity drop = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, trophy);
            level.addFreshEntity(drop);
        }
    }

    private static void payoutPrizePool(ServerLevel level, BlockPos screenPos, ScreenLinkConfig cfg, String championName, String runnerUpName) {
        if (cfg.prizePool <= 0) return;
        int firstPrize = Math.max(1, (int) Math.round(cfg.prizePool * 0.70));
        int secondPrize = Math.max(0, cfg.prizePool - firstPrize);
        cfg.prizePool = 0;

        giveEmeralds(level, screenPos, championName, firstPrize);
        if (secondPrize > 0) {
            giveEmeralds(level, screenPos, runnerUpName, secondPrize);
        }
    }

    private static void giveEmeralds(ServerLevel level, BlockPos screenPos, String playerName, int count) {
        if (count <= 0) return;
        ServerPlayer target = playerName != null ? level.getServer().getPlayerList().getPlayerByName(playerName) : null;
        int remaining = count;
        while (remaining > 0) {
            int stackSize = Math.min(64, remaining);
            remaining -= stackSize;
            ItemStack stack = new ItemStack(Items.EMERALD, stackSize);
            if (target != null) {
                if (!target.getInventory().add(stack)) {
                    target.drop(stack, false);
                }
            } else {
                ItemEntity drop = new ItemEntity(level,
                        screenPos.getX() + 0.5, screenPos.getY() + 1.0, screenPos.getZ() + 0.5, stack);
                level.addFreshEntity(drop);
            }
        }
    }

    private static void broadcastArena(ServerLevel level, BlockPos pos, String msg) {
        Component comp = Component.literal(msg);
        for (ServerPlayer sp : level.players()) {
            if (sp.blockPosition().distSqr(pos) <= 48.0 * 48.0) {
                sp.sendSystemMessage(comp);
            }
        }
    }

    public static TVBlockEntity findLinkedRetrocraftTv(Level level, BlockPos pos) {
        return TVBlockEntity.findNearestTournamentScreen(level, pos, 48);
    }
}
