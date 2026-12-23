package com.sammwy.retrocraftcinebloco.client.shop;

import com.sammwy.retrocraftcinebloco.shop.ShopManager;
import com.sammwy.retrocraftcinebloco.shop.ShopModels;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

public class ShopClientCache {

    private static final ShopClientCache INSTANCE = new ShopClientCache();
    public static ShopClientCache get() { return INSTANCE; }

    private double bankBalance = 0.0;
    private int rotationCycle = 1;
    private long nextRotationClientEpochMs = System.currentTimeMillis() + ShopManager.ROTATION_INTERVAL_MS;

    private final List<ShopModels.OfficialStoreItem> rotatingOffers = new CopyOnWriteArrayList<>();
    private final List<ShopModels.PlayerListing> listings = new CopyOnWriteArrayList<>();
    private final Map<String, Double> demandMultipliers = new HashMap<>();

    private ShopClientCache() {}

    public synchronized void update(
            double bankBalance,
            int cycle,
            long remainingMs,
            List<ShopModels.OfficialStoreItem> newRotation,
            List<ShopModels.PlayerListing> newListings,
            Map<String, Double> newMultipliers
    ) {
        this.bankBalance = bankBalance;
        this.rotationCycle = Math.max(1, cycle);
        this.nextRotationClientEpochMs = System.currentTimeMillis() + Math.max(0L, remainingMs);

        this.rotatingOffers.clear();
        if (newRotation != null) {
            this.rotatingOffers.addAll(newRotation);
        }

        this.listings.clear();
        if (newListings != null) {
            this.listings.addAll(newListings);
        }

        this.demandMultipliers.clear();
        if (newMultipliers != null) {
            this.demandMultipliers.putAll(newMultipliers);
        }
    }

    public synchronized double getBankBalance() { return bankBalance; }
    public synchronized int getRotationCycle() { return rotationCycle; }
    public synchronized long getRemainingRotationSeconds() {
        return Math.max(0L, (nextRotationClientEpochMs - System.currentTimeMillis()) / 1000L);
    }

    public List<ShopModels.OfficialStoreItem> getOfficialCatalog() {
        if (!rotatingOffers.isEmpty()) {
            return new ArrayList<>(rotatingOffers);
        }
        return new ArrayList<>(ShopManager.get().getOfficialStoreCatalog());
    }

    public List<ShopModels.PlayerListing> getListings() {
        return new ArrayList<>(listings);
    }

    public double getMultiplier(String wholesaleId) {
        return demandMultipliers.getOrDefault(wholesaleId, 1.0);
    }

    public List<ShopModels.WholesaleItem> getWholesaleCatalog() {
        List<ShopModels.WholesaleItem> list = new ArrayList<>(ShopManager.get().getWholesaleCatalog());
        for (ShopModels.WholesaleItem w : list) {
            w.currentMultiplier = getMultiplier(w.id);
        }
        // Sort high demand first so players immediately see best deals
        list.sort((a, b) -> Double.compare(b.currentMultiplier, a.currentMultiplier));
        return list;
    }
}
