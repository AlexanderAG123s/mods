package com.sammwy.retrocraftcinebloco.network;

import com.sammwy.retrocraftcinebloco.client.shop.ShopClientCache;
import com.sammwy.retrocraftcinebloco.economy.EconomyEngine;
import com.sammwy.retrocraftcinebloco.shop.ShopManager;
import com.sammwy.retrocraftcinebloco.shop.ShopModels;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public class SyncShopPacket {

    private final CompoundTag data;

    public SyncShopPacket(CompoundTag data) {
        this.data = data;
    }

    public static SyncShopPacket create() {
        return createFor(null);
    }

    public static SyncShopPacket createFor(ServerPlayer player) {
        ShopManager sm = ShopManager.get();
        CompoundTag tag = new CompoundTag();

        tag.putDouble("BankBalance", player != null ? EconomyEngine.getBalance(player) : 0.0);
        tag.putInt("Cycle", sm.getRotationCycle());
        tag.putLong("RemainingMs", sm.getRemainingRotationMs());

        // 1. Rotating Storefront Offers
        ListTag rotTag = new ListTag();
        for (ShopModels.OfficialStoreItem item : sm.getOfficialStoreCatalog()) {
            rotTag.add(item.toTag());
        }
        tag.put("Rotation", rotTag);

        // 2. P2P Listings
        ListTag listTag = new ListTag();
        for (ShopModels.PlayerListing l : sm.getActiveListings()) {
            listTag.add(l.toTag());
        }
        tag.put("Listings", listTag);

        // 3. Wholesale Demand Multipliers
        CompoundTag multTag = new CompoundTag();
        for (ShopModels.WholesaleItem w : sm.getWholesaleCatalog()) {
            multTag.putDouble(w.id, w.currentMultiplier);
        }
        tag.put("Multipliers", multTag);

        return new SyncShopPacket(tag);
    }

    public static void encode(SyncShopPacket msg, FriendlyByteBuf buf) {
        buf.writeNbt(msg.data);
    }

    public static SyncShopPacket decode(FriendlyByteBuf buf) {
        CompoundTag tag = buf.readNbt();
        return new SyncShopPacket(tag != null ? tag : new CompoundTag());
    }

    public static void handle(SyncShopPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
                double bankBalance = msg.data.getDouble("BankBalance");
                int cycle = msg.data.getInt("Cycle");
                long remainingMs = msg.data.getLong("RemainingMs");

                List<ShopModels.OfficialStoreItem> rotation = new ArrayList<>();
                ListTag rotTag = msg.data.getList("Rotation", Tag.TAG_COMPOUND);
                for (int i = 0; i < rotTag.size(); i++) {
                    rotation.add(ShopModels.OfficialStoreItem.fromTag(rotTag.getCompound(i)));
                }

                List<ShopModels.PlayerListing> listings = new ArrayList<>();
                ListTag listTag = msg.data.getList("Listings", Tag.TAG_COMPOUND);
                for (int i = 0; i < listTag.size(); i++) {
                    listings.add(ShopModels.PlayerListing.fromTag(listTag.getCompound(i)));
                }

                Map<String, Double> multipliers = new HashMap<>();
                CompoundTag multTag = msg.data.getCompound("Multipliers");
                for (String key : multTag.getAllKeys()) {
                    multipliers.put(key, multTag.getDouble(key));
                }

                ShopClientCache.get().update(bankBalance, cycle, remainingMs, rotation, listings, multipliers);
            });
        });
        ctx.get().setPacketHandled(true);
    }
}
