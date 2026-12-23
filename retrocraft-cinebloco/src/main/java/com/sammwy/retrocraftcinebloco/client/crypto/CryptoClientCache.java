package com.sammwy.retrocraftcinebloco.client.crypto;

import com.sammwy.retrocraftcinebloco.crypto.CryptoModels.*;

import java.util.*;

/**
 * Client-side state cache for PeraTrade Market Assets, Portfolio Holdings,
 * Physical HashNet Rigs, R&D Research Tree, Blockchain Chain Info, and Validator Staking.
 */
public final class CryptoClientCache {

    private static double bankBalance = 0.0;
    private static double globalHashRateMhs = 125.0;
    private static double networkDifficulty = 1.0;
    private static double unclaimedPera = 0.0;
    private static double unclaimedNeth = 0.0;
    private static double unclaimedQbit = 0.0;

    private static final List<MarketAsset> ASSETS = new ArrayList<>();
    private static final Map<String, HoldingEntry> HOLDINGS = new LinkedHashMap<>();
    private static final List<RigInfo> RIGS = new ArrayList<>();
    private static PlayerResearch RESEARCH = new PlayerResearch();
    private static NetworkChainInfo CHAIN = new NetworkChainInfo();
    private static StakingInfo STAKING = new StakingInfo();
    private static TraderProfile TRADER = new TraderProfile();
    private static final List<FuturesPosition> FUTURES = new ArrayList<>();
    private static String MARKET_NEWS = "Mercados en equilibrio. Analiza tendencias antes de operar.";

    static {
        initFallback();
    }

    private CryptoClientCache() {}

    private static void initFallback() {
        ASSETS.clear();
        ASSETS.add(makeFallback("PERA", "PeraCoin", AssetType.CRYPTO, 142.5, 0.025));
        ASSETS.add(makeFallback("NETH", "NetherGas", AssetType.CRYPTO, 52.0, 0.032));
        ASSETS.add(makeFallback("QBIT", "QuantumBit", AssetType.CRYPTO, 380.0, 0.030));
        ASSETS.add(makeFallback("DOGE", "DogeCraft", AssetType.CRYPTO, 0.245, 0.060));
        ASSETS.add(makeFallback("NMFC", "Nether Mining Corp", AssetType.STOCK, 89.2, 0.018));
        ASSETS.add(makeFallback("AGRO", "AgroUnidos Overworld", AssetType.STOCK, 54.6, 0.014));
        ASSETS.add(makeFallback("EVOX", "EVO Esports Corp", AssetType.STOCK, 118.0, 0.022));
        ASSETS.add(makeFallback("PTEC", "PeraTech Systems", AssetType.STOCK, 210.0, 0.024));
        ASSETS.add(makeFallback("VLTZ", "VoltGrid Energy", AssetType.STOCK, 74.5, 0.019));
    }

    private static MarketAsset makeFallback(String sym, String name, AssetType type, double base, double vol) {
        MarketAsset a = new MarketAsset(sym, name, type, base, vol);
        Random r = new Random(sym.hashCode());
        double p = base * 0.96;
        for (int i = 0; i < MarketAsset.MAX_HISTORY; i++) {
            double open = p;
            double hi = open;
            double lo = open;
            for (int k = 0; k < 4; k++) {
                p *= (1.0 + (r.nextDouble() - 0.485) * vol * 0.55);
                if (p > hi) hi = p;
                if (p < lo) lo = p;
            }
            a.priceHistory.add(p);
            a.candles.add(new Candle(open, hi, lo, p, 15.0 + r.nextDouble() * 45.0));
            while (a.candles.size() > MarketAsset.MAX_CANDLES) a.candles.remove(0);
        }
        a.currentPrice = p;
        a.open24hPrice = a.priceHistory.get(Math.max(0, a.priceHistory.size() - 24));
        return a;
    }

    public static synchronized void update(
            double balance,
            double globalHash,
            double difficulty,
            double uPera,
            double uNeth,
            double uQbit,
            List<MarketAsset> assets,
            List<HoldingEntry> holdings,
            List<RigInfo> rigs,
            PlayerResearch research,
            NetworkChainInfo chain,
            StakingInfo staking,
            TraderProfile trader,
            List<FuturesPosition> futures,
            String marketNews
    ) {
        bankBalance = balance;
        globalHashRateMhs = globalHash;
        networkDifficulty = difficulty;
        unclaimedPera = uPera;
        unclaimedNeth = uNeth;
        unclaimedQbit = uQbit;

        if (assets != null && !assets.isEmpty()) {
            ASSETS.clear();
            ASSETS.addAll(assets);
        }

        HOLDINGS.clear();
        if (holdings != null) {
            for (HoldingEntry h : holdings) {
                HOLDINGS.put(h.symbol, h);
            }
        }

        RIGS.clear();
        if (rigs != null) {
            RIGS.addAll(rigs);
        }

        RESEARCH = research != null ? research : new PlayerResearch();
        CHAIN = chain != null ? chain : new NetworkChainInfo();
        STAKING = staking != null ? staking : new StakingInfo();
        TRADER = trader != null ? trader : new TraderProfile();

        FUTURES.clear();
        if (futures != null) {
            FUTURES.addAll(futures);
        }
        if (marketNews != null && !marketNews.isEmpty()) {
            MARKET_NEWS = marketNews;
        }
    }

    public static synchronized TraderProfile getTraderProfile() { return TRADER; }
    public static synchronized List<FuturesPosition> getFutures() { return new ArrayList<>(FUTURES); }
    public static synchronized String getMarketNews() { return MARKET_NEWS; }

    public static synchronized double getBankBalance() { return bankBalance; }
    public static synchronized double getGlobalHashRateMhs() { return globalHashRateMhs; }
    public static synchronized double getNetworkDifficulty() { return networkDifficulty; }
    public static synchronized double getUnclaimedPera() { return unclaimedPera; }
    public static synchronized double getUnclaimedNeth() { return unclaimedNeth; }
    public static synchronized double getUnclaimedQbit() { return unclaimedQbit; }
    public static synchronized PlayerResearch getResearch() { return RESEARCH; }
    public static synchronized NetworkChainInfo getChainInfo() { return CHAIN; }
    public static synchronized StakingInfo getStakingInfo() { return STAKING; }

    public static synchronized List<MarketAsset> getAssets() { return new ArrayList<>(ASSETS); }

    public static synchronized MarketAsset getAsset(String symbol) {
        for (MarketAsset a : ASSETS) {
            if (a.symbol.equalsIgnoreCase(symbol)) return a;
        }
        return ASSETS.isEmpty() ? null : ASSETS.get(0);
    }

    public static synchronized HoldingEntry getHolding(String symbol) { return HOLDINGS.get(symbol); }
    public static synchronized List<HoldingEntry> getHoldings() { return new ArrayList<>(HOLDINGS.values()); }
    public static synchronized List<RigInfo> getRigs() { return new ArrayList<>(RIGS); }

    public static synchronized double getTotalPortfolioMarketValue() {
        double sum = 0.0;
        for (HoldingEntry h : HOLDINGS.values()) {
            MarketAsset a = getAsset(h.symbol);
            double price = a != null ? a.currentPrice : h.avgBuyPrice;
            sum += h.quantity * price;
        }
        return sum;
    }

    public static synchronized double getTotalUnrealizedPnL() {
        double pnl = 0.0;
        for (HoldingEntry h : HOLDINGS.values()) {
            MarketAsset a = getAsset(h.symbol);
            double price = a != null ? a.currentPrice : h.avgBuyPrice;
            pnl += h.quantity * (price - h.avgBuyPrice);
        }
        return pnl;
    }

    public static synchronized double getMyTotalHashRate() {
        double sum = 0.0;
        for (RigInfo r : RIGS) {
            if (r.online) sum += r.hashRateMhs;
        }
        return sum;
    }

    public static synchronized int getMyTotalFeDraw() {
        int sum = 0;
        for (RigInfo r : RIGS) {
            sum += r.powerDrawFe;
        }
        return sum;
    }

    public static synchronized double getMyAverageTemp() {
        if (RIGS.isEmpty()) return 24.0;
        double sum = 0.0;
        for (RigInfo r : RIGS) sum += r.temperatureC;
        return sum / RIGS.size();
    }

    public static synchronized String getWallStreetTicker() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < ASSETS.size(); i++) {
            MarketAsset a = ASSETS.get(i);
            boolean up = a.getChange24hPercent() >= 0;
            String color = up ? "§a" : "§c";
            String arrow = up ? "+" : "";
            sb.append("§f").append(a.symbol).append(" ")
              .append(color).append(a.formatPrice()).append(" ")
              .append(arrow).append(String.format(Locale.ROOT, "%.1f%%", a.getChange24hPercent()));
            if (i < ASSETS.size() - 1) sb.append("  §8|  ");
        }
        sb.append(String.format(Locale.ROOT, "  §8|  §bBLOQUE #%d §7(%.0f MH/s)", CHAIN.blockHeight, globalHashRateMhs));
        return sb.toString();
    }
}
