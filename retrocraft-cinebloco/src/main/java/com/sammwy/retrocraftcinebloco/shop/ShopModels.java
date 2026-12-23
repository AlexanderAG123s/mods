package com.sammwy.retrocraftcinebloco.shop;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;

public final class ShopModels {

    private ShopModels() {}

    public enum Rarity {
        COMMON("COMUN", 0xFF94A3B8),
        RARE("RARO", 0xFF38BDF8),
        EPIC("EPICO", 0xFF818CF8),
        LEGENDARY("LEGENDARIO", 0xFFF59E0B);

        public final String label;
        public final int color;

        Rarity(String label, int color) {
            this.label = label;
            this.color = color;
        }

        public static Rarity byOrdinal(int ord) {
            Rarity[] vals = values();
            return (ord >= 0 && ord < vals.length) ? vals[ord] : COMMON;
        }
    }

    /**
     * Item that players can sell to NPC Wholesalers to generate wealth.
     */
    public static class WholesaleItem {
        public final String id;
        public final String name;
        public final String category;
        public final ItemStack sampleStack;
        public final int requiredCount;
        public final double basePrice;
        public double currentMultiplier;

        public WholesaleItem(String id, String name, String category, ItemStack sampleStack, int requiredCount, double basePrice) {
            this.id = id;
            this.name = name;
            this.category = category;
            this.sampleStack = sampleStack;
            this.requiredCount = requiredCount;
            this.basePrice = basePrice;
            this.currentMultiplier = 1.0;
        }

        public double getFinalPayout() {
            return Math.round(basePrice * currentMultiplier);
        }

        public boolean isHighDemand() {
            return currentMultiplier > 1.05;
        }

        public boolean isLowDemand() {
            return currentMultiplier < 0.95;
        }
    }

    /**
     * Player Marketplace listing (P2P).
     */
    public static class PlayerListing {
        public final String listingId;
        public final UUID sellerUuid;
        public final String sellerName;
        public final ItemStack itemStack;
        public final double price;
        public final long timestamp;
        public boolean sold;

        public PlayerListing(String listingId, UUID sellerUuid, String sellerName, ItemStack itemStack, double price) {
            this.listingId = listingId;
            this.sellerUuid = sellerUuid;
            this.sellerName = sellerName;
            this.itemStack = itemStack;
            this.price = price;
            this.timestamp = System.currentTimeMillis();
            this.sold = false;
        }

        public CompoundTag toTag() {
            CompoundTag tag = new CompoundTag();
            tag.putString("Id", listingId);
            tag.putUUID("SellerUuid", sellerUuid);
            tag.putString("SellerName", sellerName);
            tag.put("Item", itemStack.save(new CompoundTag()));
            tag.putDouble("Price", price);
            tag.putLong("Time", timestamp);
            tag.putBoolean("Sold", sold);
            return tag;
        }

        public static PlayerListing fromTag(CompoundTag tag) {
            String id = tag.getString("Id");
            UUID uuid = tag.getUUID("SellerUuid");
            String seller = tag.getString("SellerName");
            ItemStack stack = ItemStack.of(tag.getCompound("Item"));
            double price = tag.getDouble("Price");
            PlayerListing listing = new PlayerListing(id, uuid, seller, stack, price);
            listing.sold = tag.getBoolean("Sold");
            return listing;
        }
    }

    /**
     * Rotating Official Store Offer with rarity, stock limit, and optional flash discount.
     */
    public static class OfficialStoreItem {
        public final String id;
        public final String name;
        public final String category;
        public final ItemStack itemStack;
        public final double originalPrice;
        public final double price;
        public final int discountPct;
        public final Rarity rarity;
        public final boolean featured;
        public final int maxStock;
        public int stock;

        public OfficialStoreItem(
                String id, String name, String category, ItemStack itemStack,
                double originalPrice, double price, int discountPct,
                Rarity rarity, boolean featured, int maxStock, int stock
        ) {
            this.id = id;
            this.name = name;
            this.category = category;
            this.itemStack = itemStack;
            this.originalPrice = originalPrice;
            this.price = price;
            this.discountPct = discountPct;
            this.rarity = rarity != null ? rarity : Rarity.COMMON;
            this.featured = featured;
            this.maxStock = Math.max(1, maxStock);
            this.stock = Math.max(0, stock);
        }

        public CompoundTag toTag() {
            CompoundTag tag = new CompoundTag();
            tag.putString("Id", id);
            tag.putString("Name", name);
            tag.putString("Cat", category);
            tag.put("Item", itemStack.save(new CompoundTag()));
            tag.putDouble("OrigPrice", originalPrice);
            tag.putDouble("Price", price);
            tag.putInt("Disc", discountPct);
            tag.putInt("Rarity", rarity.ordinal());
            tag.putBoolean("Featured", featured);
            tag.putInt("MaxStock", maxStock);
            tag.putInt("Stock", stock);
            return tag;
        }

        public static OfficialStoreItem fromTag(CompoundTag tag) {
            return new OfficialStoreItem(
                    tag.getString("Id"),
                    tag.getString("Name"),
                    tag.getString("Cat"),
                    ItemStack.of(tag.getCompound("Item")),
                    tag.getDouble("OrigPrice"),
                    tag.getDouble("Price"),
                    tag.getInt("Disc"),
                    Rarity.byOrdinal(tag.getInt("Rarity")),
                    tag.getBoolean("Featured"),
                    tag.getInt("MaxStock"),
                    tag.getInt("Stock")
            );
        }
    }
}
