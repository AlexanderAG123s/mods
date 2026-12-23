package com.sammwy.perapay.stock;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.network.FriendlyByteBuf;

import java.util.ArrayList;
import java.util.List;

public class StockCommodity {

    public String symbol;
    public String name;
    public int currentPrice;
    public int previousPrice;
    public float dividendYield; // Daily dividend percentage (e.g. 0.03 = 3%)
    public final List<Integer> history = new ArrayList<>();

    public StockCommodity(String symbol, String name, int basePrice, float dividendYield) {
        this.symbol = symbol;
        this.name = name;
        this.currentPrice = basePrice;
        this.previousPrice = basePrice;
        this.dividendYield = dividendYield;

        // Initialize history with minor variations around base price
        for (int i = 0; i < 12; i++) {
            history.add(basePrice);
        }
    }

    public StockCommodity() {}

    public double getChangePercent() {
        if (previousPrice <= 0) return 0.0;
        return ((double) (currentPrice - previousPrice) / previousPrice) * 100.0;
    }

    public void updatePrice(int newPrice) {
        if (newPrice < 1) newPrice = 1;
        this.previousPrice = this.currentPrice;
        this.currentPrice = newPrice;
        this.history.add(newPrice);
        while (this.history.size() > 16) {
            this.history.remove(0);
        }
    }

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Symbol", symbol);
        tag.putString("Name", name);
        tag.putInt("Price", currentPrice);
        tag.putInt("PrevPrice", previousPrice);
        tag.putFloat("Yield", dividendYield);

        int[] histArray = new int[history.size()];
        for (int i = 0; i < history.size(); i++) {
            histArray[i] = history.get(i);
        }
        tag.put("History", new IntArrayTag(histArray));
        return tag;
    }

    public static StockCommodity fromTag(CompoundTag tag) {
        StockCommodity c = new StockCommodity();
        c.symbol = tag.getString("Symbol");
        c.name = tag.getString("Name");
        c.currentPrice = tag.getInt("Price");
        c.previousPrice = tag.getInt("PrevPrice");
        c.dividendYield = tag.getFloat("Yield");

        c.history.clear();
        if (tag.contains("History")) {
            int[] hist = tag.getIntArray("History");
            for (int p : hist) {
                c.history.add(p);
            }
        }
        return c;
    }

    public void writeToBuf(FriendlyByteBuf buf) {
        buf.writeUtf(symbol, 16);
        buf.writeUtf(name, 64);
        buf.writeVarInt(currentPrice);
        buf.writeVarInt(previousPrice);
        buf.writeFloat(dividendYield);

        buf.writeVarInt(history.size());
        for (int p : history) {
            buf.writeVarInt(p);
        }
    }

    public static StockCommodity readFromBuf(FriendlyByteBuf buf) {
        StockCommodity c = new StockCommodity();
        c.symbol = buf.readUtf(16);
        c.name = buf.readUtf(64);
        c.currentPrice = buf.readVarInt();
        c.previousPrice = buf.readVarInt();
        c.dividendYield = buf.readFloat();

        int count = buf.readVarInt();
        c.history.clear();
        for (int i = 0; i < count; i++) {
            c.history.add(buf.readVarInt());
        }
        return c;
    }
}

