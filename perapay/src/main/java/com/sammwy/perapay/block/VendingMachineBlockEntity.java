package com.sammwy.perapay.block;

import com.sammwy.perapay.PeraPayMod;
import com.sammwy.perapay.bank.BankAccount;
import com.sammwy.perapay.bank.BankManager;
import com.sammwy.perapay.bank.Transaction;
import com.sammwy.perapay.bank.business.BusinessAccount;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.UUID;

public class VendingMachineBlockEntity extends BlockEntity {

    public static final int SLOTS = 8;
    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    private final int[] prices = new int[SLOTS];

    public UUID ownerUUID;
    public String ownerName = "Comerciante";
    public String businessId = "";
    public long totalEarnings = 0;

    public VendingMachineBlockEntity(BlockPos pos, BlockState state) {
        super(PeraPayMod.VENDING_MACHINE_BE.get(), pos, state);
        for (int i = 0; i < SLOTS; i++) {
            prices[i] = 5; // Default 5 emeralds
        }
    }

    public NonNullList<ItemStack> getItems() {
        return items;
    }

    public int getPrice(int slot) {
        return (slot >= 0 && slot < SLOTS) ? prices[slot] : 5;
    }

    public void setPrice(int slot, int price) {
        if (slot >= 0 && slot < SLOTS) {
            prices[slot] = Math.max(1, price);
            setChanged();
        }
    }

    public boolean purchase(ServerPlayer customer, int slot) {
        if (slot < 0 || slot >= SLOTS || level == null || level.isClientSide()) return false;
        ItemStack stock = items.get(slot);
        if (stock.isEmpty()) {
            customer.displayClientMessage(Component.literal("§c❌ Este artículo está agotado."), true);
            return false;
        }

        int price = getPrice(slot);
        BankManager bm = BankManager.get();
        BankAccount customerAcc = bm.getOrCreateAccount(customer);
        if (customerAcc == null || !customerAcc.canWithdraw(price)) {
            customer.displayClientMessage(Component.literal("§c❌ Saldo insuficiente en tu PeraWallet para pagar " + price + " 🟩."), true);
            return false;
        }

        // Deduct payment
        customerAcc.withdraw(price, "Máquina Expendedora", "Compra de " + stock.getHoverName().getString(), Transaction.Category.MERCHANT_PURCHASE);
        bm.syncToPlayer(customer, customerAcc);
        bm.markDirty(customer);

        // Credit to Business or Personal Owner account
        if (businessId != null && !businessId.isEmpty()) {
            BusinessAccount biz = bm.getBusinessAccount(businessId);
            if (biz != null) {
                biz.deposit(price, "@" + customer.getGameProfile().getName(), "Venta Expendedora: " + stock.getHoverName().getString());
            } else {
                creditToPersonal(price, stock, customer);
            }
        } else {
            creditToPersonal(price, stock, customer);
        }

        // Dispense item to customer
        ItemStack dispensed = stock.split(1);
        if (!customer.getInventory().add(dispensed)) {
            customer.drop(dispensed, false);
        }

        totalEarnings += price;
        setChanged();

        // Audio & Visual feedback
        level.playSound(null, getBlockPos(), SoundEvents.NOTE_BLOCK_CHIME.get(), SoundSource.BLOCKS, 1.0f, 1.8f);
        level.playSound(null, getBlockPos(), SoundEvents.DISPENSER_DISPENSE, SoundSource.BLOCKS, 1.0f, 1.2f);
        customer.displayClientMessage(Component.literal("§a✔ Compraste §f" + dispensed.getHoverName().getString() + " §7por §e" + price + " 🟩 (NFC Tap-to-Pay)"), false);

        // Notify owner if online
        if (ownerUUID != null && !ownerUUID.equals(customer.getUUID())) {
            ServerPlayer ownerPlayer = level.getServer().getPlayerList().getPlayer(ownerUUID);
            if (ownerPlayer != null) {
                ownerPlayer.displayClientMessage(Component.literal("§6🏪 [Vending Machine] §aVenta: §f" + dispensed.getHoverName().getString() + " §7a @" + customer.getGameProfile().getName() + " (§e+" + price + " 🟩§7)"), false);
            }
        }

        // Send block update
        level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
        return true;
    }

    private void creditToPersonal(int price, ItemStack stock, ServerPlayer customer) {
        if (ownerUUID == null) return;
        BankManager bm = BankManager.get();
        for (BankAccount acc : bm.getAllAccounts()) {
            if (ownerUUID.equals(acc.ownerUUID)) {
                acc.deposit(price, "@" + customer.getGameProfile().getName(), "Venta Expendedora: " + stock.getHoverName().getString(), Transaction.Category.MERCHANT_PURCHASE);
                ServerPlayer ownerPlayer = level.getServer().getPlayerList().getPlayer(ownerUUID);
                if (ownerPlayer != null) {
                    bm.syncToPlayer(ownerPlayer, acc);
                }
                break;
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, items);
        tag.putIntArray("Prices", prices);
        if (ownerUUID != null) tag.putUUID("OwnerUUID", ownerUUID);
        tag.putString("OwnerName", ownerName != null ? ownerName : "Comerciante");
        tag.putString("BusinessId", businessId != null ? businessId : "");
        tag.putLong("TotalEarnings", totalEarnings);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        items.clear();
        ContainerHelper.loadAllItems(tag, items);
        if (tag.contains("Prices")) {
            int[] p = tag.getIntArray("Prices");
            System.arraycopy(p, 0, prices, 0, Math.min(p.length, SLOTS));
        }
        ownerUUID = tag.contains("OwnerUUID") ? tag.getUUID("OwnerUUID") : null;
        ownerName = tag.getString("OwnerName");
        businessId = tag.getString("BusinessId");
        totalEarnings = tag.getLong("TotalEarnings");
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
