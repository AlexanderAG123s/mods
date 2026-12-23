package com.sammwy.perapay.stock;

import com.sammwy.perapay.bank.BankAccount;
import com.sammwy.perapay.bank.BankManager;
import com.sammwy.perapay.bank.Transaction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class StockMarketManager {

    private static final StockMarketManager INSTANCE = new StockMarketManager();

    public static StockMarketManager get() {
        return INSTANCE;
    }

    private final Map<String, StockCommodity> commodities = new ConcurrentHashMap<>();
    private final Random random = new Random();
    private long lastTickTime = System.currentTimeMillis();
    private long lastDividendDay = -1;

    // Client-side cache
    private static final List<StockCommodity> CLIENT_COMMODITIES = new ArrayList<>();

    public static List<StockCommodity> getClientCommodities() {
        return CLIENT_COMMODITIES;
    }

    public static void setClientCommodities(List<StockCommodity> list) {
        CLIENT_COMMODITIES.clear();
        if (list != null) CLIENT_COMMODITIES.addAll(list);
    }

    public StockMarketManager() {
        initDefaultCommodities();
    }

    private void initDefaultCommodities() {
        commodities.put("DIA", new StockCommodity("DIA", "Índice Diamante", 40, 0.025f));
        commodities.put("NTH", new StockCommodity("NTH", "Netherite Fund", 120, 0.040f));
        commodities.put("GLD", new StockCommodity("GLD", "Oro Reserva", 16, 0.015f));
        commodities.put("RED", new StockCommodity("RED", "Redstone Tech", 8, 0.030f));
        commodities.put("EMB", new StockCommodity("EMB", "Bonos del Tesoro", 25, 0.050f));
    }

    public List<StockCommodity> getAll() {
        return new ArrayList<>(commodities.values());
    }

    public StockCommodity get(String symbol) {
        return commodities.get(symbol);
    }

    public synchronized void tick(MinecraftServer server) {
        if (server == null) return;
        long now = System.currentTimeMillis();

        // Fluctuate prices every 2.5 minutes (150,000 ms)
        if (now - lastTickTime > 150000L) {
            lastTickTime = now;
            for (StockCommodity c : commodities.values()) {
                // Volatility factor (-6% to +7%)
                double change = (random.nextDouble() * 0.13) - 0.06;
                int newPrice = Math.max(1, (int) Math.round(c.currentPrice * (1.0 + change)));
                c.updatePrice(newPrice);
            }
        }

        // Daily dividends on Minecraft morning
        if (server.overworld() != null) {
            long currentDay = server.overworld().getDayTime() / 24000L;
            if (currentDay > lastDividendDay) {
                lastDividendDay = currentDay;
                distributeDividends(server);
            }
        }
    }

    private void distributeDividends(MinecraftServer server) {
        BankManager bm = BankManager.get();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            BankAccount acc = bm.getOrCreateAccount(player);
            if (acc == null || acc.portfolio.isEmpty()) continue;

            int totalDividend = 0;
            for (Map.Entry<String, Integer> entry : acc.portfolio.entrySet()) {
                String symbol = entry.getKey();
                int shares = entry.getValue();
                if (shares <= 0) continue;

                StockCommodity c = commodities.get(symbol);
                if (c != null && c.dividendYield > 0) {
                    int div = Math.max(1, (int) Math.round(c.currentPrice * shares * c.dividendYield));
                    totalDividend += div;
                }
            }

            if (totalDividend > 0) {
                acc.deposit(totalDividend, "Bolsa PeraPay", "Dividendos Diarios de Minerales", Transaction.Category.STOCK_DIVIDEND);
                bm.syncToPlayer(player, acc);
                bm.markDirty(player);
                player.displayClientMessage(Component.literal("§6[PeraPay Bolsa] §aHas cobrado §e+$" + totalDividend + " §ade dividendos pasivos por tus inversiones."), false);
            }
        }
    }

    public synchronized boolean buyStock(ServerPlayer player, String symbol, int shares) {
        if (player == null || symbol == null || shares <= 0) return false;
        StockCommodity c = commodities.get(symbol);
        if (c == null) return false;

        BankManager bm = BankManager.get();
        BankAccount acc = bm.getOrCreateAccount(player);
        if (acc == null) return false;

        long totalCost = (long) c.currentPrice * shares;
        if (!acc.canWithdraw(totalCost)) {
            player.displayClientMessage(Component.literal("§cSaldo insuficiente para comprar " + shares + " acciones de " + c.name + " (" + totalCost + " 🟩)."), true);
            return false;
        }

        acc.withdraw(totalCost, "Bolsa PeraPay", "Compra " + shares + "x " + symbol + " @" + c.currentPrice, Transaction.Category.STOCK_INVESTMENT);
        int currentShares = acc.portfolio.getOrDefault(symbol, 0);
        acc.portfolio.put(symbol, currentShares + shares);

        bm.syncToPlayer(player, acc);
        bm.markDirty(player);
        player.displayClientMessage(Component.literal("§aCompraste §e" + shares + " acciones §ade §b" + c.name + " §7por §e$" + totalCost), false);
        return true;
    }

    public synchronized boolean sellStock(ServerPlayer player, String symbol, int shares) {
        if (player == null || symbol == null || shares <= 0) return false;
        StockCommodity c = commodities.get(symbol);
        if (c == null) return false;

        BankManager bm = BankManager.get();
        BankAccount acc = bm.getOrCreateAccount(player);
        if (acc == null) return false;

        int currentShares = acc.portfolio.getOrDefault(symbol, 0);
        if (currentShares < shares) {
            player.displayClientMessage(Component.literal("§cNo tienes suficientes acciones de " + symbol + " para vender (Posees: " + currentShares + ")."), true);
            return false;
        }

        long totalPayout = (long) c.currentPrice * shares;
        acc.deposit(totalPayout, "Bolsa PeraPay", "Venta " + shares + "x " + symbol + " @" + c.currentPrice, Transaction.Category.STOCK_INVESTMENT);

        if (currentShares == shares) {
            acc.portfolio.remove(symbol);
        } else {
            acc.portfolio.put(symbol, currentShares - shares);
        }

        bm.syncToPlayer(player, acc);
        bm.markDirty(player);
        player.displayClientMessage(Component.literal("§aVendiste §e" + shares + " acciones §ade §b" + c.name + " §7por §e+$" + totalPayout), false);
        return true;
    }

    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (StockCommodity c : commodities.values()) {
            list.add(c.toTag());
        }
        tag.put("Commodities", list);
        tag.putLong("LastDividendDay", lastDividendDay);
        return tag;
    }

    public void load(CompoundTag tag) {
        if (tag.contains("Commodities", Tag.TAG_LIST)) {
            commodities.clear();
            ListTag list = tag.getList("Commodities", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                StockCommodity c = StockCommodity.fromTag(list.getCompound(i));
                if (c.symbol != null) {
                    commodities.put(c.symbol, c);
                }
            }
        }
        if (commodities.isEmpty()) {
            initDefaultCommodities();
        }
        this.lastDividendDay = tag.getLong("LastDividendDay");
    }
}

