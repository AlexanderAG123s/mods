package com.sammwy.retrocraftcinebloco.crypto;

import com.sammwy.retrocraftcinebloco.crypto.CryptoModels.*;
import com.sammwy.retrocraftcinebloco.economy.EconomyEngine;
import com.sammwy.retrocraftcinebloco.network.BridgeNetworking;
import com.sammwy.retrocraftcinebloco.network.SyncCryptoPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * CryptoEngine: Persistent server-side Financial Market, HashNet PoW Blockchain,
 * R&D Research Progression, Validator Staking Pool, and Crypto-Exclusive VIP Vault.
 */
public class CryptoEngine extends SavedData {

    private static final String DATA_NAME = "retrocraft_crypto_market";
    private static CryptoEngine fallbackInstance;

    private final Map<String, MarketAsset> assets = new LinkedHashMap<>();
    private final Map<UUID, Map<String, HoldingEntry>> portfolios = new ConcurrentHashMap<>();

    // Unclaimed mined balances per player per coin ("PERA", "NETH", "QBIT")
    private final Map<UUID, Map<String, Double>> unclaimedMined = new ConcurrentHashMap<>();

    // Multi-dimension racks & persistent physical state (temp, wear, overclock, ASICs)
    private final Map<UUID, Set<RigKey>> playerRacks = new ConcurrentHashMap<>();
    private final Map<RigKey, RigState> rigStates = new ConcurrentHashMap<>();
    private final Map<UUID, List<RigInfo>> activeRigCache = new ConcurrentHashMap<>();

    // R&D research tree per player
    private final Map<UUID, PlayerResearch> playerResearch = new ConcurrentHashMap<>();

    // Blockchain PoW + Halving state
    private long blockHeight = 1L;
    private double blockHashesAccumulated = 0.0;
    private String lastMinerName = "Red Genesis";
    private final Map<UUID, Double> blockContributions = new ConcurrentHashMap<>();

    // Validator Staking state
    private final Map<UUID, Double> stakedPera = new ConcurrentHashMap<>();
    private final Map<UUID, Double> unclaimedStakePera = new ConcurrentHashMap<>();
    private final Map<UUID, Double> unclaimedStakeUsd = new ConcurrentHashMap<>();
    private double serverFeePoolUsd = 0.0;

    // Trading Pro: Trader Ranks/XP, Leveraged Futures & Macro News
    private final Map<UUID, TraderProfile> traderProfiles = new ConcurrentHashMap<>();
    private final Map<UUID, List<FuturesPosition>> openFutures = new ConcurrentHashMap<>();
    private String activeMarketNews = "Mercados en equilibrio. Analiza tendencias antes de operar.";
    private int newsTicksLeft = 0;

    private double globalHashRateMhs = 125.0;
    private double networkDifficulty = 1.0;

    private final Random random = new Random();
    private int tickCounter = 0;

    public CryptoEngine() {
        initDefaultAssets();
    }

    public static CryptoEngine get() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            ServerLevel overworld = server.overworld();
            if (overworld != null) {
                return overworld.getDataStorage().computeIfAbsent(
                        CryptoEngine::load,
                        CryptoEngine::new,
                        DATA_NAME
                );
            }
        }
        if (fallbackInstance == null) {
            fallbackInstance = new CryptoEngine();
        }
        return fallbackInstance;
    }

    private void initDefaultAssets() {
        registerDefault(new MarketAsset("PERA", "PeraCoin", AssetType.CRYPTO, 140.0, 0.026));
        registerDefault(new MarketAsset("NETH", "NetherGas", AssetType.CRYPTO, 52.0, 0.034));
        registerDefault(new MarketAsset("QBIT", "QuantumBit", AssetType.CRYPTO, 380.0, 0.030));
        registerDefault(new MarketAsset("DOGE", "DogeCraft", AssetType.CRYPTO, 0.240, 0.065));
        registerDefault(new MarketAsset("NMFC", "Nether Mining Corp", AssetType.STOCK, 88.0, 0.020));
        registerDefault(new MarketAsset("AGRO", "AgroUnidos Overworld", AssetType.STOCK, 54.0, 0.015));
        registerDefault(new MarketAsset("EVOX", "EVO Esports Corp", AssetType.STOCK, 115.0, 0.024));
        registerDefault(new MarketAsset("PTEC", "PeraTech Systems", AssetType.STOCK, 210.0, 0.025));
        registerDefault(new MarketAsset("VLTZ", "VoltGrid Energy", AssetType.STOCK, 74.0, 0.019));
    }

    private void ensureAllDefaultAssetsPresent() {
        if (!assets.containsKey("QBIT")) {
            registerDefault(new MarketAsset("QBIT", "QuantumBit", AssetType.CRYPTO, 380.0, 0.030));
        }
        if (!assets.containsKey("PTEC")) {
            registerDefault(new MarketAsset("PTEC", "PeraTech Systems", AssetType.STOCK, 210.0, 0.025));
        }
        if (!assets.containsKey("VLTZ")) {
            registerDefault(new MarketAsset("VLTZ", "VoltGrid Energy", AssetType.STOCK, 74.0, 0.019));
        }
        for (MarketAsset a : assets.values()) {
            a.ensureCandlesSynthesized();
        }
    }

    private void registerDefault(MarketAsset asset) {
        if (asset.priceHistory.isEmpty()) {
            asset.regime = pickNextRegime(asset);
            asset.regimeStepsLeft = 10 + random.nextInt(18);
            for (int i = 0; i < MarketAsset.MAX_HISTORY; i++) {
                stepSingleAsset(asset);
            }
        }
        assets.put(asset.symbol, asset);
    }

    public Collection<MarketAsset> getAssets() {
        return assets.values();
    }

    public MarketAsset getAsset(String symbol) {
        return assets.get(symbol);
    }

    public double getGlobalHashRateMhs() {
        return globalHashRateMhs;
    }

    public double getNetworkDifficulty() {
        return networkDifficulty;
    }

    public void setGlobalMiningMetrics(double totalMhs, double difficulty) {
        this.globalHashRateMhs = Math.max(25.0, totalMhs);
        this.networkDifficulty = Math.max(0.5, difficulty);
    }

    public Map<UUID, Set<RigKey>> getPlayerRacksMap() {
        return playerRacks;
    }

    public RigState getOrCreateRigState(RigKey key) {
        return rigStates.computeIfAbsent(key, k -> new RigState());
    }

    public PlayerResearch getResearch(UUID playerId) {
        return playerResearch.computeIfAbsent(playerId, k -> new PlayerResearch());
    }

    public TraderProfile getTraderProfile(UUID playerId) {
        return traderProfiles.computeIfAbsent(playerId, k -> new TraderProfile());
    }

    public List<FuturesPosition> getPlayerFutures(UUID playerId) {
        List<FuturesPosition> list = openFutures.get(playerId);
        return list != null ? new ArrayList<>(list) : Collections.emptyList();
    }

    public String getActiveMarketNews() {
        return activeMarketNews;
    }

    public void registerRack(UUID playerId, BlockPos pos) {
        registerRack(playerId, "minecraft:overworld", pos);
    }

    public void registerRack(UUID playerId, String dimensionId, BlockPos pos) {
        if (playerId == null || pos == null) return;
        RigKey key = new RigKey(dimensionId, pos);
        for (Set<RigKey> set : playerRacks.values()) {
            set.remove(key);
        }
        playerRacks.computeIfAbsent(playerId, k -> ConcurrentHashMap.newKeySet()).add(key);
        rigStates.computeIfAbsent(key, k -> new RigState());
        setDirty();
    }

    public void unregisterRack(RigKey key) {
        if (key == null) return;
        for (Set<RigKey> set : playerRacks.values()) {
            if (set.remove(key)) {
                setDirty();
            }
        }
        rigStates.remove(key);
    }

    public void updatePlayerRigCache(UUID playerId, List<RigInfo> rigs, double minedPera, double minedNeth, double minedQbit) {
        if (playerId == null) return;
        activeRigCache.put(playerId, rigs);
        if (minedPera > 0.000001) addUnclaimed(playerId, "PERA", minedPera);
        if (minedNeth > 0.000001) addUnclaimed(playerId, "NETH", minedNeth);
        if (minedQbit > 0.000001) addUnclaimed(playerId, "QBIT", minedQbit);
    }

    private void addUnclaimed(UUID playerId, String coin, double delta) {
        unclaimedMined.computeIfAbsent(playerId, k -> new ConcurrentHashMap<>()).merge(coin, delta, Double::sum);
        setDirty();
    }

    public List<RigInfo> getPlayerRigs(UUID playerId) {
        return activeRigCache.getOrDefault(playerId, Collections.emptyList());
    }

    public double getUnclaimed(UUID playerId, String coin) {
        Map<String, Double> map = unclaimedMined.get(playerId);
        return map != null ? map.getOrDefault(coin, 0.0) : 0.0;
    }

    public double getUnclaimedPera(UUID playerId) {
        return getUnclaimed(playerId, "PERA");
    }

    public List<HoldingEntry> getPlayerHoldings(UUID playerId) {
        Map<String, HoldingEntry> map = portfolios.get(playerId);
        if (map == null) return Collections.emptyList();
        return new ArrayList<>(map.values());
    }

    // =========================================================================
    // BLOCKCHAIN PROOF-OF-WORK & HALVING ENGINE
    // =========================================================================

    public double getRequiredHashesForBlock() {
        return Math.max(12000.0, 18000.0 * Math.max(1.0, networkDifficulty));
    }

    public double getCurrentBlockReward() {
        long halvings = (blockHeight - 1L) / 100L;
        double reward = 0.35 / Math.pow(2.0, Math.min(6, halvings));
        return Math.max(0.025, reward);
    }

    public synchronized void recordBlockWork(MinecraftServer server, Map<UUID, Double> windowHashes) {
        double windowTotal = 0.0;
        for (Map.Entry<UUID, Double> e : windowHashes.entrySet()) {
            double h = e.getValue();
            if (h > 0.01) {
                blockContributions.merge(e.getKey(), h, Double::sum);
                windowTotal += h;
            }
        }
        // Baseline network background progress so chain moves gently even with 1 player
        blockHashesAccumulated += windowTotal + 15.0;

        double target = getRequiredHashesForBlock();
        if (blockHashesAccumulated >= target) {
            finalizeBlock(server);
        }
        setDirty();
    }

    private void finalizeBlock(MinecraftServer server) {
        double reward = getCurrentBlockReward();
        double totalContributed = 0.0;
        UUID leader = null;
        double bestShare = -1.0;

        for (Map.Entry<UUID, Double> e : blockContributions.entrySet()) {
            totalContributed += e.getValue();
            if (e.getValue() > bestShare) {
                bestShare = e.getValue();
                leader = e.getKey();
            }
        }

        String winnerName = "Red Global";
        if (totalContributed > 0.01 && leader != null) {
            ServerPlayer leadPlayer = server != null ? server.getPlayerList().getPlayer(leader) : null;
            if (leadPlayer != null) {
                winnerName = leadPlayer.getGameProfile().getName();
            } else {
                winnerName = "Minero #" + leader.toString().substring(0, 6);
            }

            for (Map.Entry<UUID, Double> e : blockContributions.entrySet()) {
                double frac = e.getValue() / totalContributed;
                double bonus = e.getKey().equals(leader) ? 1.20 : 1.0;
                double shareReward = reward * frac * bonus;
                addUnclaimed(e.getKey(), "PERA", shareReward);
            }
        }

        long minedHeight = blockHeight;
        lastMinerName = winnerName;
        blockHeight++;
        blockHashesAccumulated = 0.0;
        blockContributions.clear();

        boolean isHalving = (blockHeight % 100L == 0L);
        if (isHalving) {
            MarketAsset pera = assets.get("PERA");
            if (pera != null) {
                pera.basePrice *= 1.08;
                pera.regime = MarketRegime.BULL_RUN;
                pera.regimeStepsLeft = 20;
            }
        }

        if (server != null && totalContributed > 0.01) {
            String msg = String.format(Locale.ROOT,
                    "§a[HashNet] §fBloque §e#%d §fresuelto por §b%s §7(Recompensa: %.3f $PERA)",
                    minedHeight, winnerName, reward);
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                p.displayClientMessage(Component.literal(msg), false);
                if (isHalving) {
                    p.displayClientMessage(Component.literal("§e[HashNet] HALVING EJECUTADO: La recompensa por bloque se ha reducido a la mitad."), false);
                }
            }
        }
    }

    // =========================================================================
    // SERVER TICK & COHERENT STOCHASTIC MARKET SIMULATION
    // =========================================================================

    public void tickServer(MinecraftServer server) {
        tickCounter++;

        // Every 40 ticks (2.0 seconds): Real-time live candle micro-ticks, liquidations, R&D & live sync
        if (tickCounter % 40 == 0) {
            checkCompletedResearch(server);
            boolean rollNewCandle = (tickCounter % 240 == 0);
            if (rollNewCandle) {
                stepMarket();
                stepMacroNews(server);
                accrueValidatorStaking();
            } else {
                tickLiveCandles();
            }
            checkFuturesLiquidations(server);
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                syncToPlayer(player);
            }
        }

        // Every 100 ticks (5 seconds): Tick physical mining rigs across all dimensions
        if (tickCounter % 100 == 0) {
            MiningHardwareBridge.tickMiningRacks(server, this);
        }
    }

    private void stepMacroNews(MinecraftServer server) {
        newsTicksLeft--;
        if (newsTicksLeft > 0) return;
        newsTicksLeft = 25 + random.nextInt(20); // Every ~5-9 minutes

        int event = random.nextInt(8);
        switch (event) {
            case 0 -> {
                applyRegime("PERA", MarketRegime.BULL_RUN, 14);
                applyRegime("QBIT", MarketRegime.BULL_RUN, 12);
                activeMarketNews = "Entrada institucional impulsa PERA y QBIT al alza.";
            }
            case 1 -> {
                applyRegime("PERA", MarketRegime.CORRECTION, 14);
                applyRegime("DOGE", MarketRegime.BEAR_MARKET, 16);
                activeMarketNews = "Toma de ganancias global presiona PERA y DOGE a la baja.";
            }
            case 2 -> {
                applyRegime("NETH", MarketRegime.BULL_RUN, 16);
                activeMarketNews = "Alta demanda energetica en el Nether dispara NETH.";
            }
            case 3 -> {
                applyRegime("NMFC", MarketRegime.BULL_RUN, 15);
                applyRegime("AGRO", MarketRegime.ACCUMULATION, 12);
                activeMarketNews = "Escasez industrial de minerales favorece acciones de NMFC.";
            }
            case 4 -> {
                applyRegime("EVOX", MarketRegime.BULL_RUN, 15);
                activeMarketNews = "Nuevos patrocinios de torneos impulsan acciones de EVOX.";
            }
            case 5 -> {
                applyRegime("PTEC", MarketRegime.BULL_RUN, 16);
                applyRegime("VLTZ", MarketRegime.BULL_RUN, 14);
                activeMarketNews = "Contratos de chips IA impulsan PTEC y red electrica VLTZ.";
            }
            case 6 -> {
                applyRegime("PTEC", MarketRegime.CORRECTION, 12);
                applyRegime("NMFC", MarketRegime.CORRECTION, 12);
                activeMarketNews = "Ajuste de tasas enfria acciones tecnologicas e industriales.";
            }
            default -> {
                applyRegime("DOGE", MarketRegime.HIGH_VOLATILITY, 18);
                applyRegime("NETH", MarketRegime.CORRECTION, 12);
                activeMarketNews = "Volatilidad extrema en mercados alternativos. Cuidado con apalancamiento.";
            }
        }
        setDirty();
    }

    private void applyRegime(String symbol, MarketRegime reg, int steps) {
        MarketAsset a = assets.get(symbol);
        if (a != null) {
            a.regime = reg;
            a.regimeStepsLeft = steps;
        }
    }

    private synchronized void checkFuturesLiquidations(MinecraftServer server) {
        for (Map.Entry<UUID, List<FuturesPosition>> entry : openFutures.entrySet()) {
            UUID uid = entry.getKey();
            List<FuturesPosition> list = entry.getValue();
            if (list == null || list.isEmpty()) continue;

            Iterator<FuturesPosition> it = list.iterator();
            while (it.hasNext()) {
                FuturesPosition pos = it.next();
                MarketAsset a = assets.get(pos.symbol);
                if (a == null) continue;
                if (pos.isLiquidated(a.currentPrice)) {
                    it.remove();
                    TraderProfile prof = getTraderProfile(uid);
                    prof.liquidations++;
                    prof.tradesLost++;
                    prof.realizedPnlUsd -= pos.marginUsd;
                    // Penalty: lose 25% of current progress toward next rank (never demotes rank)
                    TraderRank curRank = prof.rank();
                    double floorXp = curRank.requiredXp;
                    prof.xp = Math.max(floorXp, prof.xp - Math.max(80.0, (prof.xp - floorXp) * 0.25));
                    setDirty();

                    ServerPlayer sp = server != null ? server.getPlayerList().getPlayer(uid) : null;
                    if (sp != null) {
                        sp.level().playSound(null, sp.blockPosition(), SoundEvents.ANVIL_DESTROY, SoundSource.PLAYERS, 0.55f, 0.7f);
                        sp.displayClientMessage(Component.literal(String.format(Locale.ROOT,
                                "§c[PeraTrade] POSICION LIQUIDADA: %s %dx %s (Perdida: -$%.0f)",
                                pos.isLong ? "LONG" : "SHORT", pos.leverage, pos.symbol, pos.marginUsd)), false);
                    }
                }
            }
        }
    }

    private void checkCompletedResearch(MinecraftServer server) {
        long now = System.currentTimeMillis();
        for (Map.Entry<UUID, PlayerResearch> e : playerResearch.entrySet()) {
            PlayerResearch r = e.getValue();
            if (r.isResearching() && now >= r.researchEndMs) {
                ResearchBranch branch = ResearchBranch.byName(r.activeBranch);
                r.activeBranch = "";
                r.researchEndMs = 0L;
                r.researchDurationMs = 0L;
                if (branch != null) {
                    int next = Math.min(branch.maxLevel, r.level(branch) + 1);
                    r.setLevel(branch, next);
                    setDirty();
                    ServerPlayer sp = server != null ? server.getPlayerList().getPlayer(e.getKey()) : null;
                    if (sp != null) {
                        sp.level().playSound(null, sp.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7f, 1.3f);
                        sp.displayClientMessage(Component.literal(
                                "§b[HashNet I+D] §fInvestigacion completada: §a" + branch.title + " Nivel " + next), false);
                        syncToPlayer(sp);
                    }
                }
            }
        }
    }

    private void accrueValidatorStaking() {
        double totalActiveStake = getTotalActiveValidatorStake();
        if (totalActiveStake <= 0.001) return;

        // Distribute passive staking yield + any pending server trade fee pool
        double feeToDistribute = serverFeePoolUsd;
        serverFeePoolUsd = 0.0;

        for (Map.Entry<UUID, Double> e : stakedPera.entrySet()) {
            double stake = e.getValue();
            if (stake >= StakingInfo.MIN_VALIDATOR_STAKE) {
                UUID uid = e.getKey();
                // ~1.3% daily passive staking yield (~0.00018% per 12s tick)
                double peraYield = stake * 0.0000018;
                unclaimedStakePera.merge(uid, peraYield, Double::sum);

                if (feeToDistribute > 0.01) {
                    double share = stake / totalActiveStake;
                    unclaimedStakeUsd.merge(uid, feeToDistribute * share, Double::sum);
                }
            }
        }
        setDirty();
    }

    public double getTotalActiveValidatorStake() {
        double sum = 0.0;
        for (double s : stakedPera.values()) {
            if (s >= StakingInfo.MIN_VALIDATOR_STAKE) {
                sum += s;
            }
        }
        return sum;
    }

    public synchronized void tickLiveCandles() {
        for (MarketAsset asset : assets.values()) {
            asset.ensureCandlesSynthesized();
            double ratio = asset.currentPrice / Math.max(0.0001, asset.basePrice);
            double meanReversion = -Math.log(ratio) * 0.010;
            double microDrift = asset.regime.driftBias * 0.22;
            double microShock = random.nextGaussian() * asset.volatility * asset.regime.volMultiplier * 0.36;

            double pct = Math.max(-0.045, Math.min(0.048, microDrift + meanReversion + microShock));
            double nextPrice = asset.currentPrice * (1.0 + pct);
            double minFloor = asset.basePrice * 0.15;
            double maxCeil = asset.basePrice * 4.50;
            nextPrice = Math.max(minFloor, Math.min(maxCeil, nextPrice));

            double tickVol = 4.0 + Math.abs(pct) * 1400.0 + random.nextDouble() * 8.0;
            asset.currentPrice = nextPrice;
            if (!asset.candles.isEmpty()) {
                asset.candles.get(asset.candles.size() - 1).updateLive(nextPrice, tickVol);
            }
            if (!asset.priceHistory.isEmpty()) {
                asset.priceHistory.set(asset.priceHistory.size() - 1, nextPrice);
            }
            if (nextPrice > asset.high24h) asset.high24h = nextPrice;
            if (nextPrice < asset.low24h) asset.low24h = nextPrice;
        }
    }

    public synchronized void stepMarket() {
        for (MarketAsset asset : assets.values()) {
            stepSingleAsset(asset);
        }
        setDirty();
    }

    private void stepSingleAsset(MarketAsset asset) {
        asset.regimeStepsLeft--;
        if (asset.regimeStepsLeft <= 0) {
            asset.regime = pickNextRegime(asset);
            asset.regimeStepsLeft = 10 + random.nextInt(22);
        }

        double prevClose = asset.currentPrice;
        double ratio = prevClose / Math.max(0.0001, asset.basePrice);
        double logRatio = Math.log(ratio);
        double meanReversion = -logRatio * 0.038;

        double drift = asset.regime.driftBias * 0.72;
        double shock = random.nextGaussian() * asset.volatility * asset.regime.volMultiplier * 0.78;

        if (random.nextDouble() < 0.04) {
            shock += (random.nextBoolean() ? 1 : -1) * asset.volatility * 1.45;
        }

        double pctChange = drift + meanReversion + shock;
        pctChange = Math.max(-0.14, Math.min(0.16, pctChange));

        double nextPrice = prevClose * (1.0 + pctChange);
        double minFloor = asset.basePrice * 0.15;
        double maxCeil = asset.basePrice * 4.50;
        nextPrice = Math.max(minFloor, Math.min(maxCeil, nextPrice));

        // Open a fresh candle from previous close and seed realistic initial wick
        double wickSpan = Math.abs(nextPrice - prevClose) * (0.25 + random.nextDouble() * 0.55)
                + nextPrice * asset.volatility * 0.18;
        double hi = Math.min(maxCeil, Math.max(prevClose, nextPrice) + wickSpan * random.nextDouble());
        double lo = Math.max(minFloor, Math.min(prevClose, nextPrice) - wickSpan * random.nextDouble());
        double vol = 10.0 + Math.abs(pctChange) * 2200.0 + random.nextDouble() * 14.0;

        asset.currentPrice = nextPrice;
        asset.candles.add(new Candle(prevClose, hi, lo, nextPrice, vol));
        while (asset.candles.size() > MarketAsset.MAX_CANDLES) {
            asset.candles.remove(0);
        }

        asset.priceHistory.add(nextPrice);
        while (asset.priceHistory.size() > MarketAsset.MAX_HISTORY) {
            asset.priceHistory.remove(0);
        }

        int lookbackIdx = Math.max(0, asset.priceHistory.size() - 24);
        asset.open24hPrice = asset.priceHistory.get(lookbackIdx);

        double hi24 = nextPrice;
        double lo24 = nextPrice;
        for (int i = lookbackIdx; i < asset.priceHistory.size(); i++) {
            double v = asset.priceHistory.get(i);
            if (v > hi24) hi24 = v;
            if (v < lo24) lo24 = v;
        }
        asset.high24h = hi24;
        asset.low24h = lo24;
    }

    private MarketRegime pickNextRegime(MarketAsset asset) {
        double ratio = asset.currentPrice / Math.max(0.0001, asset.basePrice);
        double r = random.nextDouble();

        if ("DOGE".equals(asset.symbol) && r < 0.30) {
            return MarketRegime.HIGH_VOLATILITY;
        }

        if (ratio > 1.45) {
            if (r < 0.40) return MarketRegime.CORRECTION;
            if (r < 0.70) return MarketRegime.BEAR_MARKET;
            if (r < 0.88) return MarketRegime.ACCUMULATION;
            return MarketRegime.BULL_RUN;
        } else if (ratio < 0.65) {
            if (r < 0.48) return MarketRegime.BULL_RUN;
            if (r < 0.80) return MarketRegime.ACCUMULATION;
            if (r < 0.92) return MarketRegime.HIGH_VOLATILITY;
            return MarketRegime.CORRECTION;
        } else {
            if (r < 0.28) return MarketRegime.BULL_RUN;
            if (r < 0.54) return MarketRegime.ACCUMULATION;
            if (r < 0.76) return MarketRegime.CORRECTION;
            if (r < 0.90) return MarketRegime.BEAR_MARKET;
            return MarketRegime.HIGH_VOLATILITY;
        }
    }

    // =========================================================================
    // TRADING OPERATIONS (1.5% FEE -> 60% TO VALIDATOR STAKING POOL)
    // =========================================================================

    public synchronized void buyAsset(ServerPlayer player, String symbol, double usdAmount) {
        if (player == null || usdAmount < 1.0) return;
        MarketAsset asset = assets.get(symbol);
        if (asset == null) return;

        long balance = (long) Math.floor(EconomyEngine.getBalance(player));
        long requiredCost = Math.max(1L, Math.round(usdAmount));

        if (balance < requiredCost) {
            player.displayClientMessage(Component.literal(String.format(Locale.ROOT,
                    "§c[PeraTrade] Saldo insuficiente. Tienes §e$%d §cy la orden requiere §e$%d§c.",
                    balance, requiredCost)), false);
            syncToPlayer(player);
            return;
        }

        boolean paid = EconomyEngine.withdraw(player, requiredCost, "Inversion " + asset.symbol);
        if (!paid) {
            player.displayClientMessage(Component.literal("§c[PeraTrade] No se pudo debitar de tu PeraWallet. Verifica tu saldo o si tu tarjeta esta congelada."), false);
            syncToPlayer(player);
            return;
        }

        double spentUsd = (double) requiredCost;
        TraderProfile prof = getTraderProfile(player.getUUID());
        double feeRate = prof.rank().feeRate;
        double feeUsd = spentUsd * feeRate;
        serverFeePoolUsd += feeUsd * 0.60;
        double netUsd = spentUsd - feeUsd;
        double qtyBought = netUsd / asset.currentPrice;

        addHolding(player.getUUID(), symbol, qtyBought, asset.currentPrice);

        double impact = Math.min(0.015, (spentUsd / 5000.0) * 0.01);
        asset.currentPrice *= (1.0 + impact);
        if (!asset.priceHistory.isEmpty()) {
            asset.priceHistory.set(asset.priceHistory.size() - 1, asset.currentPrice);
        }
        if (!asset.candles.isEmpty()) {
            asset.candles.get(asset.candles.size() - 1).updateLive(asset.currentPrice, Math.min(60.0, spentUsd / 80.0));
        }

        setDirty();
        player.level().playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.7f, 1.35f);
        player.displayClientMessage(Component.literal(String.format(Locale.ROOT,
                "§a[PeraTrade] §fCompraste §e%.3f %s §fa §a%s §7(Pagado: $%d)",
                qtyBought, symbol, asset.formatPrice(), requiredCost)), false);

        syncToPlayer(player);
    }

    public synchronized void sellAsset(ServerPlayer player, String symbol, double fraction) {
        if (player == null || fraction <= 0) return;
        MarketAsset asset = assets.get(symbol);
        if (asset == null) return;

        Map<String, HoldingEntry> userMap = portfolios.get(player.getUUID());
        if (userMap == null) return;
        HoldingEntry entry = userMap.get(symbol);
        if (entry == null || entry.quantity <= 0.00001) {
            player.displayClientMessage(Component.literal("§c[PeraTrade] No posees unidades de " + symbol + " para vender."), false);
            return;
        }

        TraderProfile prof = getTraderProfile(player.getUUID());
        double feeRate = prof.rank().feeRate;
        fraction = Math.min(1.0, Math.max(0.05, fraction));
        double qtyToSell = (fraction >= 0.99) ? entry.quantity : (entry.quantity * fraction);
        double grossUsd = qtyToSell * asset.currentPrice;
        double feeUsd = grossUsd * feeRate;
        double netUsd = grossUsd - feeUsd;

        if (netUsd < 0.5) {
            qtyToSell = entry.quantity;
            grossUsd = qtyToSell * asset.currentPrice;
            feeUsd = grossUsd * feeRate;
            netUsd = grossUsd - feeUsd;
        }

        serverFeePoolUsd += feeUsd * 0.60;
        double costBasis = qtyToSell * entry.avgBuyPrice;
        double pnl = netUsd - costBasis;

        // Award Trader XP ONLY on real net profits (wash trading loses 4% fees so XP cannot be cheesed)
        prof.realizedPnlUsd += pnl;
        if (pnl > 5.0) {
            TraderRank before = prof.rank();
            prof.tradesWon++;
            double gainedXp = Math.min(2500.0, pnl * 0.50);
            prof.xp += gainedXp;
            TraderRank after = prof.rank();
            if (after.tier > before.tier) {
                player.displayClientMessage(Component.literal("§e[PeraTrade] ASCENSO DE LICENCIA: Ahora eres Trader " + after.title
                        + " (Max " + after.maxLeverage + "x | Comision " + String.format(Locale.ROOT, "%.1f%%", after.feeRate * 100.0) + ")."), false);
            }
        } else {
            prof.tradesLost++;
        }

        entry.quantity -= qtyToSell;
        if (entry.quantity <= 0.00001) {
            userMap.remove(symbol);
        }

        EconomyEngine.deposit(player, netUsd, "Venta " + symbol);

        double impact = Math.min(0.015, (grossUsd / 5000.0) * 0.01);
        asset.currentPrice *= (1.0 - impact);
        if (!asset.priceHistory.isEmpty()) {
            asset.priceHistory.set(asset.priceHistory.size() - 1, asset.currentPrice);
        }
        if (!asset.candles.isEmpty()) {
            asset.candles.get(asset.candles.size() - 1).updateLive(asset.currentPrice, Math.min(60.0, grossUsd / 80.0));
        }

        setDirty();
        player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 1.2f);
        String pnlStr = String.format(Locale.ROOT, "%s$%.1f", pnl >= 0 ? "§a+" : "§c-", Math.abs(pnl));
        player.displayClientMessage(Component.literal(String.format(Locale.ROOT,
                "§6[PeraTrade] §fVendiste §e%.3f %s §fpor §a$%.1f §7(PnL: %s§7)",
                qtyToSell, symbol, netUsd, pnlStr)), false);

        syncToPlayer(player);
    }

    private void addHolding(UUID uid, String symbol, double qty, double refPrice) {
        Map<String, HoldingEntry> userMap = portfolios.computeIfAbsent(uid, k -> new ConcurrentHashMap<>());
        HoldingEntry entry = userMap.get(symbol);
        if (entry == null || entry.quantity <= 0.000001) {
            userMap.put(symbol, new HoldingEntry(symbol, qty, refPrice));
        } else {
            double totalCost = (entry.quantity * entry.avgBuyPrice) + (qty * refPrice);
            double newQty = entry.quantity + qty;
            entry.avgBuyPrice = totalCost / newQty;
            entry.quantity = newQty;
        }
    }

    private boolean consumeHolding(UUID uid, String symbol, double qty) {
        Map<String, HoldingEntry> userMap = portfolios.get(uid);
        if (userMap == null) return false;
        HoldingEntry entry = userMap.get(symbol);
        if (entry == null || entry.quantity + 0.00001 < qty) return false;
        entry.quantity = Math.max(0.0, entry.quantity - qty);
        if (entry.quantity <= 0.00001) {
            userMap.remove(symbol);
        }
        return true;
    }

    public double getHoldingQuantity(UUID uid, String symbol) {
        Map<String, HoldingEntry> userMap = portfolios.get(uid);
        if (userMap == null) return 0.0;
        HoldingEntry entry = userMap.get(symbol);
        return entry != null ? entry.quantity : 0.0;
    }

    // =========================================================================
    // CLAIM MINED CRYPTO (PERA + NETH + QBIT)
    // =========================================================================

    public synchronized void claimMinedPera(ServerPlayer player, boolean liquidateToBank) {
        if (player == null) return;
        UUID uid = player.getUUID();
        double pPera = getUnclaimed(uid, "PERA");
        double pNeth = getUnclaimed(uid, "NETH");
        double pQbit = getUnclaimed(uid, "QBIT");

        if (pPera < 0.0001 && pNeth < 0.0001 && pQbit < 0.0001) {
            player.displayClientMessage(Component.literal("§e[HashNet] Aun no tienes criptomonedas minadas para retirar."), false);
            return;
        }

        unclaimedMined.remove(uid);

        double peraPrice = assets.containsKey("PERA") ? assets.get("PERA").currentPrice : 140.0;
        double nethPrice = assets.containsKey("NETH") ? assets.get("NETH").currentPrice : 52.0;
        double qbitPrice = assets.containsKey("QBIT") ? assets.get("QBIT").currentPrice : 380.0;

        if (liquidateToBank) {
            double grossUsd = (pPera * peraPrice) + (pNeth * nethPrice) + (pQbit * qbitPrice);
            double netUsd = grossUsd * 0.985;
            serverFeePoolUsd += (grossUsd * 0.015) * 0.60;
            EconomyEngine.deposit(player, netUsd, "Liquidacion HashNet");
            player.displayClientMessage(Component.literal(String.format(Locale.ROOT,
                    "§a[HashNet] §fLiquidaste tus ganancias minadas a tu cuenta bancaria por §a$%.1f", netUsd)), false);
        } else {
            if (pPera >= 0.0001) addHolding(uid, "PERA", pPera, peraPrice);
            if (pNeth >= 0.0001) addHolding(uid, "NETH", pNeth, nethPrice);
            if (pQbit >= 0.0001) addHolding(uid, "QBIT", pQbit, qbitPrice);
            player.displayClientMessage(Component.literal(String.format(Locale.ROOT,
                    "§a[HashNet] §fTransferido a cartera: §e%.4f PERA §7| §e%.4f NETH §7| §e%.4f QBIT",
                    pPera, pNeth, pQbit)), false);
        }

        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.55f, 1.5f);
        setDirty();
        syncToPlayer(player);
    }

    // =========================================================================
    // TRADING PRO: LEVERAGED FUTURES (LONG / SHORT WITH REAL LIQUIDATION)
    // =========================================================================

    public synchronized void openFutures(ServerPlayer player, String symbol, boolean isLong, int leverage, double marginUsd) {
        if (player == null || marginUsd < 100.0) return;
        MarketAsset asset = assets.get(symbol);
        if (asset == null) return;

        UUID uid = player.getUUID();
        TraderProfile prof = getTraderProfile(uid);
        TraderRank rank = prof.rank();

        if (leverage < 2 || leverage > rank.maxLeverage) {
            player.displayClientMessage(Component.literal("§c[PeraTrade] Tu licencia " + rank.title
                    + " permite maximo " + rank.maxLeverage + "x. Gana XP operando Spot para subir de rango."), false);
            return;
        }

        List<FuturesPosition> list = openFutures.computeIfAbsent(uid, k -> new ArrayList<>());
        if (list.size() >= 4) {
            player.displayClientMessage(Component.literal("§e[PeraTrade] Maximo 4 posiciones de Futuros simultaneas."), false);
            return;
        }

        double maxMargin = switch (rank) {
            case OPERATOR -> 2000.0;
            case ANALYST -> 5000.0;
            case FUND_MANAGER -> 12000.0;
            case INSTITUTIONAL -> 40000.0;
            default -> 0.0;
        };
        marginUsd = Math.min(marginUsd, maxMargin);
        double openFee = marginUsd * rank.feeRate;
        long totalDebit = Math.max(1L, Math.round(marginUsd + openFee));
        long balance = (long) Math.floor(EconomyEngine.getBalance(player));

        if (balance < totalDebit) {
            player.displayClientMessage(Component.literal(String.format(Locale.ROOT,
                    "§c[PeraTrade] Saldo insuficiente. Tienes §e$%d §cy requiere §e$%d §c(margen + comision).",
                    balance, totalDebit)), false);
            syncToPlayer(player);
            return;
        }
        if (!EconomyEngine.withdraw(player, totalDebit, "Margen Futuros " + (isLong ? "LONG " : "SHORT ") + leverage + "x " + symbol)) {
            syncToPlayer(player);
            return;
        }
        serverFeePoolUsd += openFee * 0.60;

        double entry = asset.currentPrice;
        double liqMove = 0.90 / (double) leverage;
        double liqPrice = isLong ? entry * (1.0 - liqMove) : entry * (1.0 + liqMove);

        String posId = UUID.randomUUID().toString().substring(0, 8);
        list.add(new FuturesPosition(posId, symbol, isLong, leverage, marginUsd, entry, liqPrice, System.currentTimeMillis()));
        setDirty();

        player.level().playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.7f, 1.25f);
        player.displayClientMessage(Component.literal(String.format(Locale.ROOT,
                "§b[PeraTrade] §fAbierta %s %dx %s | Margen $%.0f | Liq: $%.2f",
                isLong ? "LONG" : "SHORT", leverage, symbol, marginUsd, liqPrice)), false);
        syncToPlayer(player);
    }

    public synchronized void closeFutures(ServerPlayer player, String positionId) {
        if (player == null || positionId == null || positionId.isEmpty()) return;
        UUID uid = player.getUUID();
        List<FuturesPosition> list = openFutures.get(uid);
        if (list == null) return;

        FuturesPosition target = null;
        for (FuturesPosition fp : list) {
            if (fp.positionId.equals(positionId)) {
                target = fp;
                break;
            }
        }
        if (target == null) return;

        list.remove(target);
        MarketAsset asset = assets.get(target.symbol);
        double curPrice = asset != null ? asset.currentPrice : target.entryPrice;
        TraderProfile prof = getTraderProfile(uid);

        double rawPnl = target.computeUnrealizedPnl(curPrice);
        // Small funding cost for holding leveraged contracts over time (0.15% per 10 min)
        long heldMin = Math.max(0L, (System.currentTimeMillis() - target.openedEpochMs) / 60000L);
        double fundingFee = target.marginUsd * 0.0015 * (heldMin / 10.0);
        double closeFee = target.marginUsd * prof.rank().feeRate;
        serverFeePoolUsd += closeFee * 0.60;

        double netPnl = rawPnl - fundingFee - closeFee;
        double payout = Math.max(0.0, target.marginUsd + netPnl);

        if (payout > 0.5) {
            EconomyEngine.deposit(player, payout, "Cierre Futuros " + target.symbol);
        }

        prof.realizedPnlUsd += netPnl;
        if (netPnl > 10.0) {
            TraderRank before = prof.rank();
            prof.tradesWon++;
            double xpGain = Math.min(3500.0, netPnl * 0.65);
            prof.xp += xpGain;
            TraderRank after = prof.rank();
            if (after.tier > before.tier) {
                player.displayClientMessage(Component.literal("§e[PeraTrade] ASCENSO DE LICENCIA: Ahora eres Trader " + after.title
                        + " (Max " + after.maxLeverage + "x)."), false);
            }
        } else {
            prof.tradesLost++;
        }

        setDirty();
        player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.75f, netPnl >= 0 ? 1.3f : 0.8f);
        String pnlStr = String.format(Locale.ROOT, "%s$%.1f", netPnl >= 0 ? "§a+" : "§c-", Math.abs(netPnl));
        player.displayClientMessage(Component.literal(String.format(Locale.ROOT,
                "§6[PeraTrade] §fCerrada %s %dx %s | PnL: %s §7(Acreditado: $%.1f)",
                target.isLong ? "LONG" : "SHORT", target.leverage, target.symbol, pnlStr, payout)), false);
        syncToPlayer(player);
    }

    // =========================================================================
    // RACK REMOTE CONTROLS (OVERCLOCK & REPAIR)
    // =========================================================================

    public synchronized void toggleRackOverclock(ServerPlayer player, String serializedKey) {
        if (player == null || serializedKey == null || serializedKey.isEmpty()) return;
        try {
            RigKey key = RigKey.deserialize(serializedKey);
            Set<RigKey> mine = playerRacks.get(player.getUUID());
            if (mine == null || !mine.contains(key)) return;
            RigState state = getOrCreateRigState(key);
            state.overclock = !state.overclock;
            setDirty();
            player.displayClientMessage(Component.literal(state.overclock
                    ? "§e[HashNet] Overclock ACTIVADO (+65% MH/s, +90% FE/t, requiere refrigeracion)."
                    : "§7[HashNet] Overclock desactivado en el rack."), false);
            syncToPlayer(player);
        } catch (Exception ignored) {}
    }

    public synchronized void repairRack(ServerPlayer player, String serializedKey) {
        if (player == null || serializedKey == null || serializedKey.isEmpty()) return;
        try {
            RigKey key = RigKey.deserialize(serializedKey);
            Set<RigKey> mine = playerRacks.get(player.getUUID());
            if (mine == null || !mine.contains(key)) return;
            RigState state = getOrCreateRigState(key);
            double missing = Math.max(0.0, 100.0 - state.healthPct);
            if (missing < 1.0) {
                player.displayClientMessage(Component.literal("§7[HashNet] Este rack ya esta al 100% de integridad."), false);
                return;
            }
            double cost = Math.max(250.0, Math.round(missing * 28.0));
            if (!EconomyEngine.withdraw(player, cost, "Mantenimiento Rack HashNet")) {
                player.displayClientMessage(Component.literal(String.format(Locale.ROOT,
                        "§c[HashNet] Necesitas $%.0f en tu cuenta bancaria para reparar este rack.", cost)), false);
                return;
            }
            state.healthPct = 100.0;
            state.temperatureC = Math.min(state.temperatureC, 35.0);
            setDirty();
            player.level().playSound(null, player.blockPosition(), SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.5f, 1.4f);
            player.displayClientMessage(Component.literal(String.format(Locale.ROOT,
                    "§a[HashNet] §fRack reparado al 100%% (Costo: $%.0f).", cost)), false);
            syncToPlayer(player);
        } catch (Exception ignored) {}
    }

    // =========================================================================
    // R&D RESEARCH TREE ACTIONS
    // =========================================================================

    public synchronized void startResearch(ServerPlayer player, String branchName) {
        if (player == null) return;
        ResearchBranch branch = ResearchBranch.byName(branchName);
        if (branch == null) return;

        UUID uid = player.getUUID();
        PlayerResearch research = getResearch(uid);
        if (research.isResearching()) {
            player.displayClientMessage(Component.literal("§e[HashNet I+D] Ya tienes una investigacion en curso."), false);
            return;
        }
        int curLvl = research.level(branch);
        if (curLvl >= branch.maxLevel) {
            player.displayClientMessage(Component.literal("§a[HashNet I+D] Tecnologia ya al nivel maximo."), false);
            return;
        }

        int nextLvl = curLvl + 1;
        double usdCost = branch.usdCost(nextLvl);
        double peraCost = branch.peraCost(nextLvl);

        if (EconomyEngine.getBalance(player) < usdCost) {
            player.displayClientMessage(Component.literal(String.format(Locale.ROOT,
                    "§c[HashNet I+D] Fondos insuficientes. Requiere $%.0f en banco.", usdCost)), false);
            return;
        }
        if (getHoldingQuantity(uid, "PERA") + 0.0001 < peraCost) {
            player.displayClientMessage(Component.literal(String.format(Locale.ROOT,
                    "§c[HashNet I+D] Requiere %.1f $PERA en tu Cartera.", peraCost)), false);
            return;
        }

        if (!EconomyEngine.withdraw(player, usdCost, "I+D " + branch.title + " Nv." + nextLvl)) {
            return;
        }
        consumeHolding(uid, "PERA", peraCost);

        long durMs = branch.durationSeconds(nextLvl) * 1000L;
        research.activeBranch = branch.name();
        research.researchDurationMs = durMs;
        research.researchEndMs = System.currentTimeMillis() + durMs;
        setDirty();

        player.level().playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.5f, 1.4f);
        player.displayClientMessage(Component.literal(String.format(Locale.ROOT,
                "§b[HashNet I+D] §fInvestigando §a%s Nv.%d §7(%d min).", branch.title, nextLvl, branch.durationSeconds(nextLvl) / 60L)), false);
        syncToPlayer(player);
    }

    // =========================================================================
    // VALIDATOR STAKING ACTIONS
    // =========================================================================

    public synchronized void stakePera(ServerPlayer player, double amount) {
        if (player == null || amount <= 0.01) return;
        UUID uid = player.getUUID();
        double avail = getHoldingQuantity(uid, "PERA");
        double toStake = Math.min(avail, amount);
        if (toStake < 0.05) {
            player.displayClientMessage(Component.literal("§c[Boveda] No tienes suficiente $PERA en cartera para hacer Staking."), false);
            return;
        }
        if (!consumeHolding(uid, "PERA", toStake)) return;
        double newTotal = stakedPera.merge(uid, toStake, Double::sum);
        setDirty();
        player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.7f, 1.3f);
        String role = newTotal >= StakingInfo.MIN_VALIDATOR_STAKE ? "VALIDADOR ACTIVO" : String.format(Locale.ROOT, "Faltan %.1f PERA para Validador", StakingInfo.MIN_VALIDATOR_STAKE - newTotal);
        player.displayClientMessage(Component.literal(String.format(Locale.ROOT,
                "§a[Boveda] §fBloqueaste §e%.2f $PERA §7(%s).", toStake, role)), false);
        syncToPlayer(player);
    }

    public synchronized void unstakePera(ServerPlayer player, double amount) {
        if (player == null || amount <= 0.01) return;
        UUID uid = player.getUUID();
        double current = stakedPera.getOrDefault(uid, 0.0);
        if (current < 0.01) {
            player.displayClientMessage(Component.literal("§c[Boveda] No tienes $PERA en staking."), false);
            return;
        }
        double toWithdraw = (amount >= current - 0.01) ? current : amount;
        stakedPera.put(uid, Math.max(0.0, current - toWithdraw));
        double peraPrice = assets.containsKey("PERA") ? assets.get("PERA").currentPrice : 140.0;
        addHolding(uid, "PERA", toWithdraw, peraPrice);
        setDirty();
        player.displayClientMessage(Component.literal(String.format(Locale.ROOT,
                "§6[Boveda] §fRetiraste §e%.2f $PERA §fa tu cartera.", toWithdraw)), false);
        syncToPlayer(player);
    }

    public synchronized void claimStakeRewards(ServerPlayer player) {
        if (player == null) return;
        UUID uid = player.getUUID();
        double rewPera = unclaimedStakePera.getOrDefault(uid, 0.0);
        double rewUsd = unclaimedStakeUsd.getOrDefault(uid, 0.0);
        if (rewPera < 0.0001 && rewUsd < 0.1) {
            player.displayClientMessage(Component.literal("§7[Boveda] Aun no hay dividendos acumulados para reclamar."), false);
            return;
        }
        unclaimedStakePera.put(uid, 0.0);
        unclaimedStakeUsd.put(uid, 0.0);

        if (rewPera >= 0.0001) {
            double peraPrice = assets.containsKey("PERA") ? assets.get("PERA").currentPrice : 140.0;
            addHolding(uid, "PERA", rewPera, peraPrice);
        }
        if (rewUsd >= 0.1) {
            EconomyEngine.deposit(player, rewUsd, "Dividendos Validador HashNet");
        }
        setDirty();
        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6f, 1.4f);
        player.displayClientMessage(Component.literal(String.format(Locale.ROOT,
                "§a[Boveda] §fDividendos reclamados: §a$%.1f §7+ §e%.4f $PERA", rewUsd, rewPera)), false);
        syncToPlayer(player);
    }

    // =========================================================================
    // VIP ENDGAME VAULT (CRYPTO-EXCLUSIVE REWARDS)
    // =========================================================================

    public synchronized void purchaseVipOffer(ServerPlayer player, String offerId) {
        if (player == null) return;
        VipOffer offer = VipOffer.byId(offerId);
        if (offer == null) return;

        UUID uid = player.getUUID();
        if (getHoldingQuantity(uid, offer.currency) + 0.0001 < offer.price) {
            player.displayClientMessage(Component.literal(String.format(Locale.ROOT,
                    "§c[Boveda VIP] Saldo insuficiente. Requiere %.1f $%s en cartera.", offer.price, offer.currency)), false);
            return;
        }

        if (!consumeHolding(uid, offer.currency, offer.price)) return;

        switch (offer) {
            case CHIP_ASIC -> giveStack(player, createAsicChipStack(1));
            case CRYO_KIT -> {
                Set<RigKey> mine = playerRacks.get(uid);
                if (mine != null) {
                    for (RigKey k : mine) {
                        RigState st = getOrCreateRigState(k);
                        st.healthPct = 100.0;
                        st.temperatureC = 18.0;
                    }
                }
                player.displayClientMessage(Component.literal("§b[Boveda VIP] §fTodos tus Racks fueron restaurados al 100% y enfriados a 18 C."), false);
            }
            case ARCANE_TOME -> {
                giveStack(player, resolveModItem("irons_spellbooks:legendary_ink", 2, Items.ENCHANTED_GOLDEN_APPLE));
                giveStack(player, resolveModItem("irons_spellbooks:upgrade_orb", 1, Items.NETHERITE_INGOT));
            }
            case QUANTUM_BUNDLE -> {
                giveStack(player, new ItemStack(Items.NETHERITE_INGOT, 4));
                giveStack(player, resolveModItem("irons_spellbooks:upgrade_orb", 1, Items.NETHER_STAR));
                giveStack(player, createAsicChipStack(1));
            }
            default -> giveStack(player, resolveModItem(offer.primaryItemId, offer.count, Items.NETHERITE_INGOT));
        }

        setDirty();
        player.level().playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.7f, 1.15f);
        player.displayClientMessage(Component.literal(String.format(Locale.ROOT,
                "§a[Boveda VIP] §fAdquiriste §e%s §fpor %.1f $%s.", offer.title, offer.price, offer.currency)), false);
        syncToPlayer(player);
    }

    public static ItemStack createAsicChipStack(int count) {
        Item base = ForgeRegistries.ITEMS.getValue(new ResourceLocation(MiningHardwareBridge.ADV_ELEC_NS, "circuit_board_processor"));
        if (base == null || base == Items.AIR) {
            base = Items.NETHER_STAR;
        }
        ItemStack stack = new ItemStack(base, count);
        CompoundTag tag = stack.getOrCreateTag();
        tag.putBoolean("HashNetAsicChip", true);
        stack.setHoverName(Component.literal("§bChip ASIC Cuantico §7(+85 MH/s en Rack)"));
        return stack;
    }

    private static ItemStack resolveModItem(String id, int count, Item fallback) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
        if (item == null || item == Items.AIR) {
            item = fallback;
        }
        return new ItemStack(item, count);
    }

    private static void giveStack(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    // =========================================================================
    // NETWORK SYNC
    // =========================================================================

    public void syncToPlayer(ServerPlayer player) {
        if (player == null) return;
        UUID uid = player.getUUID();
        double bankBalance = EconomyEngine.getBalance(player);
        List<MarketAsset> assetList = new ArrayList<>(assets.values());
        List<HoldingEntry> holdings = getPlayerHoldings(uid);
        List<RigInfo> rigs = getPlayerRigs(uid);

        double uPera = getUnclaimed(uid, "PERA");
        double uNeth = getUnclaimed(uid, "NETH");
        double uQbit = getUnclaimed(uid, "QBIT");

        PlayerResearch res = getResearch(uid);

        NetworkChainInfo chain = new NetworkChainInfo();
        chain.blockHeight = blockHeight;
        chain.blockProgress = Math.min(1.0, blockHashesAccumulated / getRequiredHashesForBlock());
        chain.blockReward = getCurrentBlockReward();
        chain.blocksToHalving = (int) (100L - (blockHeight % 100L));
        chain.lastMiner = lastMinerName;
        double totalBlockH = blockContributions.values().stream().mapToDouble(Double::doubleValue).sum();
        double myBlockH = blockContributions.getOrDefault(uid, 0.0);
        chain.myBlockSharePct = totalBlockH > 0.01 ? (myBlockH / totalBlockH) * 100.0 : 0.0;

        StakingInfo stake = new StakingInfo();
        stake.myStakedPera = stakedPera.getOrDefault(uid, 0.0);
        stake.totalServerStakedPera = getTotalActiveValidatorStake();
        stake.unclaimedStakePera = unclaimedStakePera.getOrDefault(uid, 0.0);
        stake.unclaimedStakeUsd = unclaimedStakeUsd.getOrDefault(uid, 0.0);
        stake.serverFeePoolUsd = serverFeePoolUsd;
        stake.validatorActive = stake.myStakedPera >= StakingInfo.MIN_VALIDATOR_STAKE;

        TraderProfile trader = getTraderProfile(uid);
        List<FuturesPosition> futures = getPlayerFutures(uid);

        BridgeNetworking.sendToPlayer(
                new SyncCryptoPacket(
                        bankBalance, globalHashRateMhs, networkDifficulty,
                        uPera, uNeth, uQbit,
                        assetList, holdings, rigs,
                        res, chain, stake,
                        trader, futures, activeMarketNews
                ),
                player
        );
    }

    // =========================================================================
    // NBT PERSISTENCE (100% BACKWARD COMPATIBLE)
    // =========================================================================

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag assetList = new ListTag();
        for (MarketAsset a : assets.values()) {
            assetList.add(a.toTag());
        }
        tag.put("Assets", assetList);

        ListTag portList = new ListTag();
        for (Map.Entry<UUID, Map<String, HoldingEntry>> e : portfolios.entrySet()) {
            CompoundTag pTag = new CompoundTag();
            pTag.putUUID("Player", e.getKey());
            ListTag hList = new ListTag();
            for (HoldingEntry h : e.getValue().values()) {
                if (h.quantity > 0.00001) {
                    CompoundTag hTag = new CompoundTag();
                    hTag.putString("Sym", h.symbol);
                    hTag.putDouble("Qty", h.quantity);
                    hTag.putDouble("Avg", h.avgBuyPrice);
                    hList.add(hTag);
                }
            }
            pTag.put("Holdings", hList);
            portList.add(pTag);
        }
        tag.put("Portfolios", portList);

        ListTag minedList = new ListTag();
        for (Map.Entry<UUID, Map<String, Double>> e : unclaimedMined.entrySet()) {
            CompoundTag mTag = new CompoundTag();
            mTag.putUUID("Player", e.getKey());
            mTag.putDouble("PERA", e.getValue().getOrDefault("PERA", 0.0));
            mTag.putDouble("NETH", e.getValue().getOrDefault("NETH", 0.0));
            mTag.putDouble("QBIT", e.getValue().getOrDefault("QBIT", 0.0));
            minedList.add(mTag);
        }
        tag.put("UnclaimedMulti", minedList);

        ListTag rackList = new ListTag();
        for (Map.Entry<UUID, Set<RigKey>> e : playerRacks.entrySet()) {
            if (!e.getValue().isEmpty()) {
                CompoundTag rTag = new CompoundTag();
                rTag.putUUID("Player", e.getKey());
                ListTag keyList = new ListTag();
                for (RigKey k : e.getValue()) {
                    keyList.add(StringTag.valueOf(k.serialize()));
                }
                rTag.put("RigKeys", keyList);
                rackList.add(rTag);
            }
        }
        tag.put("PlayerRacksV2", rackList);

        ListTag stateList = new ListTag();
        for (Map.Entry<RigKey, RigState> e : rigStates.entrySet()) {
            CompoundTag stTag = e.getValue().toTag();
            stTag.putString("Key", e.getKey().serialize());
            stateList.add(stTag);
        }
        tag.put("RigStates", stateList);

        ListTag resList = new ListTag();
        for (Map.Entry<UUID, PlayerResearch> e : playerResearch.entrySet()) {
            CompoundTag resTag = e.getValue().toTag();
            resTag.putUUID("Player", e.getKey());
            resList.add(resTag);
        }
        tag.put("PlayerResearch", resList);

        tag.putLong("BlockHeight", blockHeight);
        tag.putDouble("BlockHashes", blockHashesAccumulated);
        tag.putString("LastMiner", lastMinerName);
        tag.putDouble("ServerFeePoolUsd", serverFeePoolUsd);

        ListTag stakeList = new ListTag();
        Set<UUID> stakePlayers = new HashSet<>();
        stakePlayers.addAll(stakedPera.keySet());
        stakePlayers.addAll(unclaimedStakePera.keySet());
        stakePlayers.addAll(unclaimedStakeUsd.keySet());
        for (UUID uid : stakePlayers) {
            CompoundTag sTag = new CompoundTag();
            sTag.putUUID("Player", uid);
            sTag.putDouble("Staked", stakedPera.getOrDefault(uid, 0.0));
            sTag.putDouble("RewPera", unclaimedStakePera.getOrDefault(uid, 0.0));
            sTag.putDouble("RewUsd", unclaimedStakeUsd.getOrDefault(uid, 0.0));
            stakeList.add(sTag);
        }
        tag.put("Staking", stakeList);

        ListTag profList = new ListTag();
        for (Map.Entry<UUID, TraderProfile> e : traderProfiles.entrySet()) {
            CompoundTag pt = e.getValue().toTag();
            pt.putUUID("Player", e.getKey());
            profList.add(pt);
        }
        tag.put("TraderProfiles", profList);

        ListTag futList = new ListTag();
        for (Map.Entry<UUID, List<FuturesPosition>> e : openFutures.entrySet()) {
            if (e.getValue() == null || e.getValue().isEmpty()) continue;
            CompoundTag ft = new CompoundTag();
            ft.putUUID("Player", e.getKey());
            ListTag posArr = new ListTag();
            for (FuturesPosition fp : e.getValue()) posArr.add(fp.toTag());
            ft.put("Positions", posArr);
            futList.add(ft);
        }
        tag.put("OpenFutures", futList);
        tag.putString("MarketNews", activeMarketNews != null ? activeMarketNews : "");

        return tag;
    }

    public static CryptoEngine load(CompoundTag tag) {
        CryptoEngine engine = new CryptoEngine();

        if (tag.contains("Assets", Tag.TAG_LIST)) {
            ListTag assetList = tag.getList("Assets", Tag.TAG_COMPOUND);
            for (int i = 0; i < assetList.size(); i++) {
                MarketAsset loaded = MarketAsset.fromTag(assetList.getCompound(i));
                if (loaded.priceHistory.isEmpty()) {
                    engine.registerDefault(loaded);
                } else {
                    engine.assets.put(loaded.symbol, loaded);
                }
            }
        }
        engine.ensureAllDefaultAssetsPresent();

        if (tag.contains("Portfolios", Tag.TAG_LIST)) {
            ListTag portList = tag.getList("Portfolios", Tag.TAG_COMPOUND);
            for (int i = 0; i < portList.size(); i++) {
                CompoundTag pTag = portList.getCompound(i);
                UUID uid = pTag.getUUID("Player");
                Map<String, HoldingEntry> map = new ConcurrentHashMap<>();
                ListTag hList = pTag.getList("Holdings", Tag.TAG_COMPOUND);
                for (int j = 0; j < hList.size(); j++) {
                    CompoundTag hTag = hList.getCompound(j);
                    map.put(hTag.getString("Sym"), new HoldingEntry(hTag.getString("Sym"), hTag.getDouble("Qty"), hTag.getDouble("Avg")));
                }
                engine.portfolios.put(uid, map);
            }
        }

        // Legacy unclaimed PERA migration
        if (tag.contains("UnclaimedMined", Tag.TAG_LIST)) {
            ListTag minedList = tag.getList("UnclaimedMined", Tag.TAG_COMPOUND);
            for (int i = 0; i < minedList.size(); i++) {
                CompoundTag mTag = minedList.getCompound(i);
                engine.addUnclaimed(mTag.getUUID("Player"), "PERA", mTag.getDouble("Pending"));
            }
        }
        if (tag.contains("UnclaimedMulti", Tag.TAG_LIST)) {
            ListTag minedList = tag.getList("UnclaimedMulti", Tag.TAG_COMPOUND);
            for (int i = 0; i < minedList.size(); i++) {
                CompoundTag mTag = minedList.getCompound(i);
                UUID uid = mTag.getUUID("Player");
                Map<String, Double> m = engine.unclaimedMined.computeIfAbsent(uid, k -> new ConcurrentHashMap<>());
                m.put("PERA", mTag.getDouble("PERA"));
                m.put("NETH", mTag.getDouble("NETH"));
                m.put("QBIT", mTag.getDouble("QBIT"));
            }
        }

        // Legacy Overworld racks migration
        if (tag.contains("PlayerRacks", Tag.TAG_LIST)) {
            ListTag rackList = tag.getList("PlayerRacks", Tag.TAG_COMPOUND);
            for (int i = 0; i < rackList.size(); i++) {
                CompoundTag rTag = rackList.getCompound(i);
                UUID uid = rTag.getUUID("Player");
                Set<RigKey> set = engine.playerRacks.computeIfAbsent(uid, k -> ConcurrentHashMap.newKeySet());
                ListTag posList = rTag.getList("Positions", Tag.TAG_LONG);
                for (int j = 0; j < posList.size(); j++) {
                    if (posList.get(j) instanceof LongTag lt) {
                        set.add(new RigKey("minecraft:overworld", BlockPos.of(lt.getAsLong())));
                    }
                }
            }
        }
        if (tag.contains("PlayerRacksV2", Tag.TAG_LIST)) {
            ListTag rackList = tag.getList("PlayerRacksV2", Tag.TAG_COMPOUND);
            for (int i = 0; i < rackList.size(); i++) {
                CompoundTag rTag = rackList.getCompound(i);
                UUID uid = rTag.getUUID("Player");
                Set<RigKey> set = engine.playerRacks.computeIfAbsent(uid, k -> ConcurrentHashMap.newKeySet());
                ListTag keyList = rTag.getList("RigKeys", Tag.TAG_STRING);
                for (int j = 0; j < keyList.size(); j++) {
                    try {
                        set.add(RigKey.deserialize(keyList.getString(j)));
                    } catch (Exception ignored) {}
                }
            }
        }

        if (tag.contains("RigStates", Tag.TAG_LIST)) {
            ListTag stateList = tag.getList("RigStates", Tag.TAG_COMPOUND);
            for (int i = 0; i < stateList.size(); i++) {
                CompoundTag stTag = stateList.getCompound(i);
                try {
                    engine.rigStates.put(RigKey.deserialize(stTag.getString("Key")), RigState.fromTag(stTag));
                } catch (Exception ignored) {}
            }
        }

        if (tag.contains("PlayerResearch", Tag.TAG_LIST)) {
            ListTag resList = tag.getList("PlayerResearch", Tag.TAG_COMPOUND);
            for (int i = 0; i < resList.size(); i++) {
                CompoundTag resTag = resList.getCompound(i);
                engine.playerResearch.put(resTag.getUUID("Player"), PlayerResearch.fromTag(resTag));
            }
        }

        if (tag.contains("BlockHeight")) {
            engine.blockHeight = Math.max(1L, tag.getLong("BlockHeight"));
        }
        engine.blockHashesAccumulated = tag.getDouble("BlockHashes");
        if (tag.contains("LastMiner")) {
            engine.lastMinerName = tag.getString("LastMiner");
        }
        engine.serverFeePoolUsd = tag.getDouble("ServerFeePoolUsd");

        if (tag.contains("Staking", Tag.TAG_LIST)) {
            ListTag stakeList = tag.getList("Staking", Tag.TAG_COMPOUND);
            for (int i = 0; i < stakeList.size(); i++) {
                CompoundTag sTag = stakeList.getCompound(i);
                UUID uid = sTag.getUUID("Player");
                engine.stakedPera.put(uid, sTag.getDouble("Staked"));
                engine.unclaimedStakePera.put(uid, sTag.getDouble("RewPera"));
                engine.unclaimedStakeUsd.put(uid, sTag.getDouble("RewUsd"));
            }
        }

        if (tag.contains("TraderProfiles", Tag.TAG_LIST)) {
            ListTag profList = tag.getList("TraderProfiles", Tag.TAG_COMPOUND);
            for (int i = 0; i < profList.size(); i++) {
                CompoundTag pt = profList.getCompound(i);
                engine.traderProfiles.put(pt.getUUID("Player"), TraderProfile.fromTag(pt));
            }
        }

        if (tag.contains("OpenFutures", Tag.TAG_LIST)) {
            ListTag futList = tag.getList("OpenFutures", Tag.TAG_COMPOUND);
            for (int i = 0; i < futList.size(); i++) {
                CompoundTag ft = futList.getCompound(i);
                UUID uid = ft.getUUID("Player");
                List<FuturesPosition> list = new ArrayList<>();
                ListTag posArr = ft.getList("Positions", Tag.TAG_COMPOUND);
                for (int j = 0; j < posArr.size(); j++) {
                    list.add(FuturesPosition.fromTag(posArr.getCompound(j)));
                }
                engine.openFutures.put(uid, list);
            }
        }

        if (tag.contains("MarketNews") && !tag.getString("MarketNews").isEmpty()) {
            engine.activeMarketNews = tag.getString("MarketNews");
        }

        return engine;
    }
}
