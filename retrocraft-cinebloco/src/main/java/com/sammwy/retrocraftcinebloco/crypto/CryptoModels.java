package com.sammwy.retrocraftcinebloco.crypto;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Data models for PeraTrade Exchange, HashNet Physical Data Center,
 * Blockchain PoW / Halving, R&D Research Tree, Validator Staking, and VIP Vault.
 */
public final class CryptoModels {

    private CryptoModels() {}

    public enum AssetType {
        CRYPTO,
        STOCK
    }

    public enum MarketRegime {
        BULL_RUN("Alcista", 0.011, 1.10, 0xFF22C55E),
        ACCUMULATION("Lateral", 0.001, 0.55, 0xFF38BDF8),
        CORRECTION("Correccion", -0.009, 1.15, 0xFFF59E0B),
        BEAR_MARKET("Bajista", -0.015, 1.30, 0xFFEF4444),
        HIGH_VOLATILITY("Volatil", 0.002, 2.35, 0xFFA855F7);

        public final String label;
        public final double driftBias;
        public final double volMultiplier;
        public final int badgeColor;

        MarketRegime(String label, double driftBias, double volMultiplier, int badgeColor) {
            this.label = label;
            this.driftBias = driftBias;
            this.volMultiplier = volMultiplier;
            this.badgeColor = badgeColor;
        }

        public static MarketRegime byOrdinal(int ord) {
            MarketRegime[] vals = values();
            return (ord >= 0 && ord < vals.length) ? vals[ord] : ACCUMULATION;
        }
    }

    public static class Candle {
        public double open;
        public double high;
        public double low;
        public double close;
        public double volume;

        public Candle(double open, double high, double low, double close, double volume) {
            this.open = open;
            this.high = Math.max(high, Math.max(open, close));
            this.low = Math.min(low, Math.min(open, close));
            this.close = close;
            this.volume = Math.max(0.0, volume);
        }

        public void updateLive(double newPrice, double addedVol) {
            this.close = newPrice;
            if (newPrice > this.high) this.high = newPrice;
            if (newPrice < this.low) this.low = newPrice;
            this.volume += Math.max(0.0, addedVol);
        }

        public CompoundTag toTag() {
            CompoundTag t = new CompoundTag();
            t.putDouble("O", open);
            t.putDouble("H", high);
            t.putDouble("L", low);
            t.putDouble("C", close);
            t.putDouble("V", volume);
            return t;
        }

        public static Candle fromTag(CompoundTag t) {
            return new Candle(
                    t.getDouble("O"),
                    t.getDouble("H"),
                    t.getDouble("L"),
                    t.getDouble("C"),
                    t.getDouble("V")
            );
        }

        public void writeToBuf(FriendlyByteBuf buf) {
            buf.writeFloat((float) open);
            buf.writeFloat((float) high);
            buf.writeFloat((float) low);
            buf.writeFloat((float) close);
            buf.writeFloat((float) volume);
        }

        public static Candle readFromBuf(FriendlyByteBuf buf) {
            return new Candle(
                    buf.readFloat(),
                    buf.readFloat(),
                    buf.readFloat(),
                    buf.readFloat(),
                    buf.readFloat()
            );
        }
    }

    public static class MarketAsset {
        public static final int MAX_HISTORY = 48;
        public static final int MAX_CANDLES = 36;

        public String symbol;
        public String name;
        public AssetType type;
        public double currentPrice;
        public double open24hPrice;
        public double high24h;
        public double low24h;
        public double basePrice;
        public double volatility;
        public MarketRegime regime;
        public int regimeStepsLeft;
        public final List<Double> priceHistory = new ArrayList<>();
        public final List<Candle> candles = new ArrayList<>();

        public MarketAsset(String symbol, String name, AssetType type, double basePrice, double volatility) {
            this.symbol = symbol;
            this.name = name;
            this.type = type;
            this.basePrice = basePrice;
            this.currentPrice = basePrice;
            this.open24hPrice = basePrice;
            this.high24h = basePrice * 1.02;
            this.low24h = basePrice * 0.98;
            this.volatility = volatility;
            this.regime = MarketRegime.ACCUMULATION;
            this.regimeStepsLeft = 18;
        }

        public void ensureCandlesSynthesized() {
            if (!candles.isEmpty()) return;
            if (priceHistory.isEmpty()) {
                candles.add(new Candle(currentPrice, currentPrice * 1.005, currentPrice * 0.995, currentPrice, 10.0));
                return;
            }
            int start = Math.max(0, priceHistory.size() - MAX_CANDLES);
            double prev = priceHistory.get(start);
            for (int i = start; i < priceHistory.size(); i++) {
                double c = priceHistory.get(i);
                double o = (i == start) ? prev : priceHistory.get(i - 1);
                double spread = Math.max(Math.abs(c - o) * 0.55, c * Math.max(0.004, volatility * 0.45));
                double hi = Math.max(o, c) + spread * 0.6;
                double lo = Math.max(0.0001, Math.min(o, c) - spread * 0.6);
                double vol = 12.0 + (Math.abs(c - o) / Math.max(0.0001, o)) * 1800.0;
                candles.add(new Candle(o, hi, lo, c, vol));
                prev = c;
            }
        }

        public double getChange24hPercent() {
            if (open24hPrice <= 0.00001) return 0.0;
            return ((currentPrice - open24hPrice) / open24hPrice) * 100.0;
        }

        public String formatPrice() {
            if (currentPrice < 1.0) {
                return String.format(Locale.ROOT, "$%.3f", currentPrice);
            } else if (currentPrice < 10.0) {
                return String.format(Locale.ROOT, "$%.2f", currentPrice);
            } else {
                return String.format(Locale.ROOT, "$%.1f", currentPrice);
            }
        }

        public String formatChange() {
            double pct = getChange24hPercent();
            return String.format(Locale.ROOT, "%s%.1f%%", pct >= 0 ? "+" : "", pct);
        }

        public CompoundTag toTag() {
            CompoundTag tag = new CompoundTag();
            tag.putString("Symbol", symbol);
            tag.putString("Name", name);
            tag.putInt("Type", type.ordinal());
            tag.putDouble("CurrentPrice", currentPrice);
            tag.putDouble("Open24h", open24hPrice);
            tag.putDouble("High24h", high24h);
            tag.putDouble("Low24h", low24h);
            tag.putDouble("BasePrice", basePrice);
            tag.putDouble("Volatility", volatility);
            tag.putInt("Regime", regime.ordinal());
            tag.putInt("RegimeSteps", regimeStepsLeft);

            ListTag histList = new ListTag();
            for (double p : priceHistory) {
                histList.add(DoubleTag.valueOf(p));
            }
            tag.put("History", histList);

            ListTag candleList = new ListTag();
            for (Candle c : candles) {
                candleList.add(c.toTag());
            }
            tag.put("Candles", candleList);
            return tag;
        }

        public static MarketAsset fromTag(CompoundTag tag) {
            String sym = tag.getString("Symbol");
            String name = tag.getString("Name");
            AssetType t = tag.getInt("Type") == 1 ? AssetType.STOCK : AssetType.CRYPTO;
            double base = tag.getDouble("BasePrice");
            double vol = tag.getDouble("Volatility");

            MarketAsset a = new MarketAsset(sym, name, t, base, vol);
            a.currentPrice = tag.getDouble("CurrentPrice");
            a.open24hPrice = tag.getDouble("Open24h");
            a.high24h = tag.getDouble("High24h");
            a.low24h = tag.getDouble("Low24h");
            a.regime = MarketRegime.byOrdinal(tag.getInt("Regime"));
            a.regimeStepsLeft = tag.getInt("RegimeSteps");

            a.priceHistory.clear();
            ListTag histList = tag.getList("History", Tag.TAG_DOUBLE);
            for (int i = 0; i < histList.size(); i++) {
                a.priceHistory.add(histList.getDouble(i));
            }

            a.candles.clear();
            if (tag.contains("Candles", Tag.TAG_LIST)) {
                ListTag candleList = tag.getList("Candles", Tag.TAG_COMPOUND);
                for (int i = 0; i < candleList.size(); i++) {
                    a.candles.add(Candle.fromTag(candleList.getCompound(i)));
                }
            }
            a.ensureCandlesSynthesized();
            return a;
        }

        public void writeToBuf(FriendlyByteBuf buf) {
            buf.writeUtf(symbol, 16);
            buf.writeUtf(name, 48);
            buf.writeByte(type.ordinal());
            buf.writeDouble(currentPrice);
            buf.writeDouble(open24hPrice);
            buf.writeDouble(high24h);
            buf.writeDouble(low24h);
            buf.writeDouble(basePrice);
            buf.writeDouble(volatility);
            buf.writeByte(regime.ordinal());
            buf.writeInt(regimeStepsLeft);

            int size = Math.min(MAX_HISTORY, priceHistory.size());
            buf.writeVarInt(size);
            int start = Math.max(0, priceHistory.size() - size);
            for (int i = start; i < start + size; i++) {
                buf.writeDouble(priceHistory.get(i));
            }

            ensureCandlesSynthesized();
            int cSize = Math.min(MAX_CANDLES, candles.size());
            buf.writeVarInt(cSize);
            int cStart = Math.max(0, candles.size() - cSize);
            for (int i = cStart; i < cStart + cSize; i++) {
                candles.get(i).writeToBuf(buf);
            }
        }

        public static MarketAsset readFromBuf(FriendlyByteBuf buf) {
            String sym = buf.readUtf(16);
            String name = buf.readUtf(48);
            AssetType t = buf.readByte() == 1 ? AssetType.STOCK : AssetType.CRYPTO;
            double cur = buf.readDouble();
            double open = buf.readDouble();
            double high = buf.readDouble();
            double low = buf.readDouble();
            double base = buf.readDouble();
            double vol = buf.readDouble();
            MarketRegime reg = MarketRegime.byOrdinal(buf.readByte());
            int steps = buf.readInt();

            MarketAsset a = new MarketAsset(sym, name, t, base, vol);
            a.currentPrice = cur;
            a.open24hPrice = open;
            a.high24h = high;
            a.low24h = low;
            a.regime = reg;
            a.regimeStepsLeft = steps;

            int histSize = buf.readVarInt();
            for (int i = 0; i < histSize; i++) {
                a.priceHistory.add(buf.readDouble());
            }

            int cSize = buf.readVarInt();
            for (int i = 0; i < cSize; i++) {
                a.candles.add(Candle.readFromBuf(buf));
            }
            a.ensureCandlesSynthesized();
            return a;
        }
    }

    public static class HoldingEntry {
        public final String symbol;
        public double quantity;
        public double avgBuyPrice;

        public HoldingEntry(String symbol, double quantity, double avgBuyPrice) {
            this.symbol = symbol;
            this.quantity = quantity;
            this.avgBuyPrice = avgBuyPrice;
        }

        public void writeToBuf(FriendlyByteBuf buf) {
            buf.writeUtf(symbol, 16);
            buf.writeDouble(quantity);
            buf.writeDouble(avgBuyPrice);
        }

        public static HoldingEntry readFromBuf(FriendlyByteBuf buf) {
            return new HoldingEntry(buf.readUtf(16), buf.readDouble(), buf.readDouble());
        }
    }

    // =========================================================================
    // PHYSICAL RIG KEYS, PERSISTENT STATE & LIVE TELEMETRY
    // =========================================================================

    public static final class RigKey {
        public final String dimension;
        public final BlockPos pos;

        public RigKey(String dimension, BlockPos pos) {
            this.dimension = (dimension == null || dimension.isEmpty()) ? "minecraft:overworld" : dimension;
            this.pos = pos.immutable();
        }

        public String serialize() {
            return dimension + "|" + pos.asLong();
        }

        public static RigKey deserialize(String raw) {
            int sep = raw.indexOf('|');
            if (sep > 0) {
                return new RigKey(raw.substring(0, sep), BlockPos.of(Long.parseLong(raw.substring(sep + 1))));
            }
            return new RigKey("minecraft:overworld", BlockPos.of(Long.parseLong(raw)));
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof RigKey other)) return false;
            return dimension.equals(other.dimension) && pos.equals(other.pos);
        }

        @Override
        public int hashCode() {
            return Objects.hash(dimension, pos);
        }
    }

    public static class RigState {
        public double temperatureC = 28.0;
        public double healthPct = 100.0;
        public boolean overclock = false;
        public int asicChips = 0;

        public CompoundTag toTag() {
            CompoundTag tag = new CompoundTag();
            tag.putDouble("Temp", temperatureC);
            tag.putDouble("Health", healthPct);
            tag.putBoolean("OC", overclock);
            tag.putInt("Asics", asicChips);
            return tag;
        }

        public static RigState fromTag(CompoundTag tag) {
            RigState s = new RigState();
            s.temperatureC = tag.contains("Temp") ? tag.getDouble("Temp") : 28.0;
            s.healthPct = tag.contains("Health") ? tag.getDouble("Health") : 100.0;
            s.overclock = tag.getBoolean("OC");
            s.asicChips = tag.getInt("Asics");
            return s;
        }
    }

    public static class RigInfo {
        public final BlockPos pos;
        public final String dimension;
        public final boolean online;
        public final int serverBlades;
        public final int gpuCount;
        public final int cpuCount;
        public final int asicCount;
        public final double hashRateMhs;
        public final int powerDrawFe;
        public final double temperatureC;
        public final double healthPct;
        public final boolean overclock;
        public final String coolingLabel;
        public final String statusLabel;

        public RigInfo(
                BlockPos pos, String dimension, boolean online,
                int serverBlades, int gpuCount, int cpuCount, int asicCount,
                double hashRateMhs, int powerDrawFe,
                double temperatureC, double healthPct, boolean overclock,
                String coolingLabel, String statusLabel
        ) {
            this.pos = pos;
            this.dimension = dimension != null ? dimension : "minecraft:overworld";
            this.online = online;
            this.serverBlades = serverBlades;
            this.gpuCount = gpuCount;
            this.cpuCount = cpuCount;
            this.asicCount = asicCount;
            this.hashRateMhs = hashRateMhs;
            this.powerDrawFe = powerDrawFe;
            this.temperatureC = temperatureC;
            this.healthPct = healthPct;
            this.overclock = overclock;
            this.coolingLabel = coolingLabel != null ? coolingLabel : "Ambiente";
            this.statusLabel = statusLabel != null ? statusLabel : (online ? "ACTIVO" : "SIN FE");
        }

        public String shortDimension() {
            if (dimension.contains("nether")) return "Nether";
            if (dimension.contains("end")) return "The End";
            return "Overworld";
        }

        public void writeToBuf(FriendlyByteBuf buf) {
            buf.writeBlockPos(pos);
            buf.writeUtf(dimension, 48);
            buf.writeBoolean(online);
            buf.writeVarInt(serverBlades);
            buf.writeVarInt(gpuCount);
            buf.writeVarInt(cpuCount);
            buf.writeVarInt(asicCount);
            buf.writeDouble(hashRateMhs);
            buf.writeVarInt(powerDrawFe);
            buf.writeDouble(temperatureC);
            buf.writeDouble(healthPct);
            buf.writeBoolean(overclock);
            buf.writeUtf(coolingLabel, 24);
            buf.writeUtf(statusLabel, 24);
        }

        public static RigInfo readFromBuf(FriendlyByteBuf buf) {
            return new RigInfo(
                    buf.readBlockPos(),
                    buf.readUtf(48),
                    buf.readBoolean(),
                    buf.readVarInt(),
                    buf.readVarInt(),
                    buf.readVarInt(),
                    buf.readVarInt(),
                    buf.readDouble(),
                    buf.readVarInt(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readBoolean(),
                    buf.readUtf(24),
                    buf.readUtf(24)
            );
        }
    }

    // =========================================================================
    // R&D RESEARCH TREE (LONG-TERM PROGRESSION)
    // =========================================================================

    public enum ResearchBranch {
        HASH_ALGORITHM("Algoritmo Hash", "+18% MH/s por nivel", 5),
        POWER_EFFICIENCY("Subvoltaje FE", "-12% consumo FE por nivel", 5),
        THERMAL_CONTROL("Criogenia", "+6 C limite y -15% desgaste", 5),
        MULTIDIM_MINING("Red Dimensional", "Desbloquea Nether y The End", 5);

        public final String title;
        public final String description;
        public final int maxLevel;

        ResearchBranch(String title, String description, int maxLevel) {
            this.title = title;
            this.description = description;
            this.maxLevel = maxLevel;
        }

        public double usdCost(int nextLevel) {
            double base = switch (this) {
                case HASH_ALGORITHM -> 6000.0;
                case POWER_EFFICIENCY -> 4800.0;
                case THERMAL_CONTROL -> 5400.0;
                case MULTIDIM_MINING -> 15000.0;
            };
            return Math.round(base * Math.pow(2.45, nextLevel - 1));
        }

        public double peraCost(int nextLevel) {
            double base = switch (this) {
                case HASH_ALGORITHM -> 1.0;
                case POWER_EFFICIENCY -> 0.8;
                case THERMAL_CONTROL -> 1.0;
                case MULTIDIM_MINING -> 3.0;
            };
            double raw = base * Math.pow(2.5, nextLevel - 1);
            return Math.round(raw * 10.0) / 10.0;
        }

        /** Real-time research duration in seconds (scales to multi-hour endgame commitment). */
        public long durationSeconds(int nextLevel) {
            long base = switch (this) {
                case HASH_ALGORITHM -> 180L;      // 3m -> 6m -> 12m -> 24m -> 48m
                case POWER_EFFICIENCY -> 150L;
                case THERMAL_CONTROL -> 180L;
                case MULTIDIM_MINING -> 300L;     // 5m -> 10m -> 20m -> 40m -> 80m
            };
            return base * (1L << (nextLevel - 1));
        }

        public String levelDetail(int nextLevel) {
            if (this == MULTIDIM_MINING) {
                return switch (nextLevel) {
                    case 1 -> "Habilita mineria de $NETH en el Nether";
                    case 2 -> "+30% rendimiento en Data Centers del Nether";
                    case 3 -> "Habilita mineria de $QBIT en The End";
                    case 4 -> "+35% rendimiento en Data Centers del End";
                    default -> "+20% hashrate global en todas las dimensiones";
                };
            }
            return this.description;
        }

        public static ResearchBranch byName(String name) {
            for (ResearchBranch b : values()) {
                if (b.name().equalsIgnoreCase(name)) return b;
            }
            return null;
        }
    }

    public static class PlayerResearch {
        public final int[] levels = new int[ResearchBranch.values().length];
        public String activeBranch = "";
        public long researchEndMs = 0L;
        public long researchDurationMs = 0L;

        public int level(ResearchBranch b) {
            return levels[b.ordinal()];
        }

        public void setLevel(ResearchBranch b, int lvl) {
            levels[b.ordinal()] = Math.max(0, Math.min(b.maxLevel, lvl));
        }

        public boolean isResearching() {
            return activeBranch != null && !activeBranch.isEmpty() && researchEndMs > 0L;
        }

        public CompoundTag toTag() {
            CompoundTag tag = new CompoundTag();
            tag.putIntArray("Levels", levels);
            tag.putString("Active", activeBranch != null ? activeBranch : "");
            tag.putLong("EndMs", researchEndMs);
            tag.putLong("DurMs", researchDurationMs);
            return tag;
        }

        public static PlayerResearch fromTag(CompoundTag tag) {
            PlayerResearch r = new PlayerResearch();
            int[] saved = tag.getIntArray("Levels");
            for (int i = 0; i < Math.min(saved.length, r.levels.length); i++) {
                r.levels[i] = saved[i];
            }
            r.activeBranch = tag.getString("Active");
            r.researchEndMs = tag.getLong("EndMs");
            r.researchDurationMs = tag.getLong("DurMs");
            return r;
        }

        public void writeToBuf(FriendlyByteBuf buf) {
            for (int lvl : levels) {
                buf.writeVarInt(lvl);
            }
            buf.writeUtf(activeBranch != null ? activeBranch : "", 32);
            long remainingMs = Math.max(0L, researchEndMs - System.currentTimeMillis());
            buf.writeLong(remainingMs);
            buf.writeLong(researchDurationMs);
        }

        public static PlayerResearch readFromBuf(FriendlyByteBuf buf) {
            PlayerResearch r = new PlayerResearch();
            for (int i = 0; i < r.levels.length; i++) {
                r.levels[i] = buf.readVarInt();
            }
            r.activeBranch = buf.readUtf(32);
            long remainingMs = buf.readLong();
            r.researchDurationMs = buf.readLong();
            r.researchEndMs = remainingMs > 0L ? (System.currentTimeMillis() + remainingMs) : 0L;
            return r;
        }
    }

    // =========================================================================
    // BLOCKCHAIN & VALIDATOR STAKING INFO
    // =========================================================================

    public static class NetworkChainInfo {
        public long blockHeight = 1L;
        public double blockProgress = 0.0;
        public double blockReward = 0.35;
        public int blocksToHalving = 100;
        public String lastMiner = "Red Genesis";
        public double myBlockSharePct = 0.0;

        public void writeToBuf(FriendlyByteBuf buf) {
            buf.writeVarLong(blockHeight);
            buf.writeDouble(blockProgress);
            buf.writeDouble(blockReward);
            buf.writeVarInt(blocksToHalving);
            buf.writeUtf(lastMiner != null ? lastMiner : "Red Genesis", 32);
            buf.writeDouble(myBlockSharePct);
        }

        public static NetworkChainInfo readFromBuf(FriendlyByteBuf buf) {
            NetworkChainInfo info = new NetworkChainInfo();
            info.blockHeight = buf.readVarLong();
            info.blockProgress = buf.readDouble();
            info.blockReward = buf.readDouble();
            info.blocksToHalving = buf.readVarInt();
            info.lastMiner = buf.readUtf(32);
            info.myBlockSharePct = buf.readDouble();
            return info;
        }
    }

    public static class StakingInfo {
        public static final double MIN_VALIDATOR_STAKE = 5.0;

        public double myStakedPera = 0.0;
        public double totalServerStakedPera = 0.0;
        public double unclaimedStakePera = 0.0;
        public double unclaimedStakeUsd = 0.0;
        public double serverFeePoolUsd = 0.0;
        public boolean validatorActive = false;

        public void writeToBuf(FriendlyByteBuf buf) {
            buf.writeDouble(myStakedPera);
            buf.writeDouble(totalServerStakedPera);
            buf.writeDouble(unclaimedStakePera);
            buf.writeDouble(unclaimedStakeUsd);
            buf.writeDouble(serverFeePoolUsd);
            buf.writeBoolean(validatorActive);
        }

        public static StakingInfo readFromBuf(FriendlyByteBuf buf) {
            StakingInfo s = new StakingInfo();
            s.myStakedPera = buf.readDouble();
            s.totalServerStakedPera = buf.readDouble();
            s.unclaimedStakePera = buf.readDouble();
            s.unclaimedStakeUsd = buf.readDouble();
            s.serverFeePoolUsd = buf.readDouble();
            s.validatorActive = buf.readBoolean();
            return s;
        }
    }

    // =========================================================================
    // TRADING PRO: TRADER LICENSES, LEVERAGED FUTURES & MACRO NEWS
    // =========================================================================

    public enum TraderRank {
        NOVICE(1, "Novato", 0.0, 0.020, 1, 0xFF94A3B8),
        OPERATOR(2, "Operador", 1800.0, 0.017, 2, 0xFF38BDF8),
        ANALYST(3, "Analista", 7500.0, 0.014, 5, 0xFF22C55E),
        FUND_MANAGER(4, "Gestor", 25000.0, 0.011, 10, 0xFF818CF8),
        INSTITUTIONAL(5, "Institucional", 85000.0, 0.008, 20, 0xFFF59E0B);

        public final int tier;
        public final String title;
        public final double requiredXp;
        public final double feeRate;
        public final int maxLeverage;
        public final int color;

        TraderRank(int tier, String title, double requiredXp, double feeRate, int maxLeverage, int color) {
            this.tier = tier;
            this.title = title;
            this.requiredXp = requiredXp;
            this.feeRate = feeRate;
            this.maxLeverage = maxLeverage;
            this.color = color;
        }

        public static TraderRank forXp(double xp) {
            TraderRank best = NOVICE;
            for (TraderRank r : values()) {
                if (xp >= r.requiredXp) best = r;
            }
            return best;
        }

        public TraderRank next() {
            TraderRank[] vals = values();
            return (ordinal() + 1 < vals.length) ? vals[ordinal() + 1] : null;
        }
    }

    public static class TraderProfile {
        public double xp = 0.0;
        public double realizedPnlUsd = 0.0;
        public int tradesWon = 0;
        public int tradesLost = 0;
        public int liquidations = 0;

        public TraderRank rank() {
            return TraderRank.forXp(xp);
        }

        public float progressToNext() {
            TraderRank cur = rank();
            TraderRank nxt = cur.next();
            if (nxt == null) return 1.0f;
            double span = Math.max(1.0, nxt.requiredXp - cur.requiredXp);
            return (float) Math.max(0.0, Math.min(1.0, (xp - cur.requiredXp) / span));
        }

        public CompoundTag toTag() {
            CompoundTag tag = new CompoundTag();
            tag.putDouble("Xp", xp);
            tag.putDouble("Pnl", realizedPnlUsd);
            tag.putInt("Won", tradesWon);
            tag.putInt("Lost", tradesLost);
            tag.putInt("Liq", liquidations);
            return tag;
        }

        public static TraderProfile fromTag(CompoundTag tag) {
            TraderProfile p = new TraderProfile();
            p.xp = tag.getDouble("Xp");
            p.realizedPnlUsd = tag.getDouble("Pnl");
            p.tradesWon = tag.getInt("Won");
            p.tradesLost = tag.getInt("Lost");
            p.liquidations = tag.getInt("Liq");
            return p;
        }

        public void writeToBuf(FriendlyByteBuf buf) {
            buf.writeDouble(xp);
            buf.writeDouble(realizedPnlUsd);
            buf.writeVarInt(tradesWon);
            buf.writeVarInt(tradesLost);
            buf.writeVarInt(liquidations);
        }

        public static TraderProfile readFromBuf(FriendlyByteBuf buf) {
            TraderProfile p = new TraderProfile();
            p.xp = buf.readDouble();
            p.realizedPnlUsd = buf.readDouble();
            p.tradesWon = buf.readVarInt();
            p.tradesLost = buf.readVarInt();
            p.liquidations = buf.readVarInt();
            return p;
        }
    }

    public static class FuturesPosition {
        public final String positionId;
        public final String symbol;
        public final boolean isLong;
        public final int leverage;
        public final double marginUsd;
        public final double entryPrice;
        public final double liquidationPrice;
        public final long openedEpochMs;

        public FuturesPosition(String positionId, String symbol, boolean isLong, int leverage,
                               double marginUsd, double entryPrice, double liquidationPrice, long openedEpochMs) {
            this.positionId = positionId;
            this.symbol = symbol;
            this.isLong = isLong;
            this.leverage = Math.max(2, leverage);
            this.marginUsd = marginUsd;
            this.entryPrice = entryPrice;
            this.liquidationPrice = liquidationPrice;
            this.openedEpochMs = openedEpochMs;
        }

        public double computeUnrealizedPnl(double currentPrice) {
            if (entryPrice <= 0.00001) return 0.0;
            double priceMovePct = (currentPrice - entryPrice) / entryPrice;
            if (!isLong) priceMovePct = -priceMovePct;
            return marginUsd * leverage * priceMovePct;
        }

        public double computeRoePercent(double currentPrice) {
            if (marginUsd <= 0.01) return 0.0;
            return (computeUnrealizedPnl(currentPrice) / marginUsd) * 100.0;
        }

        public boolean isLiquidated(double currentPrice) {
            return isLong ? (currentPrice <= liquidationPrice) : (currentPrice >= liquidationPrice);
        }

        public CompoundTag toTag() {
            CompoundTag tag = new CompoundTag();
            tag.putString("Id", positionId);
            tag.putString("Sym", symbol);
            tag.putBoolean("Long", isLong);
            tag.putInt("Lev", leverage);
            tag.putDouble("Margin", marginUsd);
            tag.putDouble("Entry", entryPrice);
            tag.putDouble("Liq", liquidationPrice);
            tag.putLong("Time", openedEpochMs);
            return tag;
        }

        public static FuturesPosition fromTag(CompoundTag tag) {
            return new FuturesPosition(
                    tag.getString("Id"),
                    tag.getString("Sym"),
                    tag.getBoolean("Long"),
                    tag.getInt("Lev"),
                    tag.getDouble("Margin"),
                    tag.getDouble("Entry"),
                    tag.getDouble("Liq"),
                    tag.getLong("Time")
            );
        }

        public void writeToBuf(FriendlyByteBuf buf) {
            buf.writeUtf(positionId, 16);
            buf.writeUtf(symbol, 16);
            buf.writeBoolean(isLong);
            buf.writeVarInt(leverage);
            buf.writeDouble(marginUsd);
            buf.writeDouble(entryPrice);
            buf.writeDouble(liquidationPrice);
            buf.writeLong(openedEpochMs);
        }

        public static FuturesPosition readFromBuf(FriendlyByteBuf buf) {
            return new FuturesPosition(
                    buf.readUtf(16),
                    buf.readUtf(16),
                    buf.readBoolean(),
                    buf.readVarInt(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readLong()
            );
        }
    }

    // =========================================================================
    // CRYPTO-EXCLUSIVE ENDGAME VIP VAULT CATALOG
    // =========================================================================

    public enum VipOffer {
        CHIP_ASIC("CHIP_ASIC", "Chip ASIC Cuantico", "+85 MH/s permanente en 1 Rack", "PERA", 8.0, "minecraft:nether_star", 1),
        CRYO_KIT("CRYO_KIT", "Kit Pasta Criogenica", "Restaura 100% salud de todos tus Racks", "PERA", 2.0, "minecraft:blue_ice", 1),
        IGNITIUM_PACK("IGNITIUM_PACK", "Lingotes de Ignitium x2", "Metal endgame de Cataclysm", "PERA", 14.0, "cataclysm:ignitium_ingot", 2),
        CURSIUM_PACK("CURSIUM_PACK", "Lingotes de Cursium x2", "Aleacion maldita de Cataclysm", "PERA", 13.0, "cataclysm:cursium_ingot", 2),
        ARCANE_TOME("ARCANE_TOME", "Tinta Legendaria + Orbe", "Hechiceria maxima (Iron's Spellbooks)", "NETH", 9.0, "irons_spellbooks:legendary_ink", 1),
        NETHER_STAR_PACK("NETHER_STAR_PACK", "Estrellas del Nether x2", "Nucleo energetico de alto rango", "NETH", 6.5, "minecraft:nether_star", 2),
        QUANTUM_BUNDLE("QUANTUM_BUNDLE", "Boveda Cuantica Total", "Netherite x4 + Orbe + 1 Chip ASIC", "QBIT", 5.5, "minecraft:netherite_ingot", 4);

        public final String id;
        public final String title;
        public final String subtitle;
        public final String currency;
        public final double price;
        public final String primaryItemId;
        public final int count;

        VipOffer(String id, String title, String subtitle, String currency, double price, String primaryItemId, int count) {
            this.id = id;
            this.title = title;
            this.subtitle = subtitle;
            this.currency = currency;
            this.price = price;
            this.primaryItemId = primaryItemId;
            this.count = count;
        }

        public static VipOffer byId(String id) {
            for (VipOffer o : values()) {
                if (o.id.equalsIgnoreCase(id)) return o;
            }
            return null;
        }
    }
}
