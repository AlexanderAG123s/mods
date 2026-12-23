package com.sammwy.perapay.bank;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class BankAccount {

    public UUID ownerUUID;
    public String ownerName;
    public String cardNumber;
    public String pin = "1234";
    public long balance = 50; // Welcome initial balance in credits/emeralds
    public CardTier tier = CardTier.STANDARD;
    public boolean frozen = false;
    public final List<Transaction> transactions = new ArrayList<>();
    public final java.util.Map<String, Integer> portfolio = new java.util.concurrent.ConcurrentHashMap<>();
    public final List<com.sammwy.perapay.ticket.DigitalTicket> tickets = new ArrayList<>();

    public BankAccount(UUID ownerUUID, String ownerName) {
        this.ownerUUID = ownerUUID != null ? ownerUUID : UUID.randomUUID();
        this.ownerName = ownerName != null ? ownerName : "Usuario";
        this.cardNumber = generateCardNumber(this.ownerUUID);
    }

    public BankAccount() {}

    public static String generateCardNumber(UUID uuid) {
        long most = Math.abs(uuid.getMostSignificantBits()) % 100000000L;
        long least = Math.abs(uuid.getLeastSignificantBits()) % 100000000L;
        return String.format("4532 %04d %04d %04d", (most / 10000) % 10000, most % 10000, least % 10000);
    }

    public boolean checkPin(String inputPin) {
        return pin.equals(inputPin);
    }

    public long getBalance() {
        return balance;
    }

    public boolean canWithdraw(long amount) {
        return !frozen && amount > 0 && balance >= amount;
    }

    public boolean withdraw(long amount, String counterparty, String concept, Transaction.Category cat) {
        if (!canWithdraw(amount)) return false;
        balance -= amount;
        addTransaction(new Transaction(null, System.currentTimeMillis(), -(int) amount, counterparty, concept, cat));
        return true;
    }

    public void deposit(long amount, String counterparty, String concept, Transaction.Category cat) {
        if (amount <= 0) return;
        balance += amount;
        addTransaction(new Transaction(null, System.currentTimeMillis(), (int) amount, counterparty, concept, cat));
    }

    public void addTransaction(Transaction tx) {
        transactions.add(0, tx);
        while (transactions.size() > 50) {
            transactions.remove(transactions.size() - 1);
        }
    }

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("OwnerUUID", ownerUUID);
        tag.putString("OwnerName", ownerName != null ? ownerName : "");
        tag.putString("CardNumber", cardNumber != null ? cardNumber : "");
        tag.putString("PIN", pin != null ? pin : "1234");
        tag.putLong("Balance", balance);
        tag.putInt("Tier", tier.ordinal());
        tag.putBoolean("Frozen", frozen);

        ListTag list = new ListTag();
        for (Transaction tx : transactions) {
            list.add(tx.toTag());
        }
        tag.put("TxList", list);

        // Portfolio
        CompoundTag portTag = new CompoundTag();
        for (java.util.Map.Entry<String, Integer> entry : portfolio.entrySet()) {
            portTag.putInt(entry.getKey(), entry.getValue());
        }
        tag.put("Portfolio", portTag);

        // Tickets
        ListTag ticketList = new ListTag();
        for (com.sammwy.perapay.ticket.DigitalTicket t : tickets) {
            ticketList.add(t.toTag());
        }
        tag.put("Tickets", ticketList);

        return tag;
    }

    public static BankAccount fromTag(CompoundTag tag) {
        BankAccount acc = new BankAccount();
        acc.ownerUUID = tag.contains("OwnerUUID") ? tag.getUUID("OwnerUUID") : UUID.randomUUID();
        acc.ownerName = tag.getString("OwnerName");
        acc.cardNumber = tag.getString("CardNumber");
        acc.pin = tag.contains("PIN") ? tag.getString("PIN") : "1234";
        acc.balance = tag.getLong("Balance");
        acc.tier = CardTier.byIndex(tag.getInt("Tier"));
        acc.frozen = tag.getBoolean("Frozen");

        acc.transactions.clear();
        if (tag.contains("TxList", Tag.TAG_LIST)) {
            ListTag list = tag.getList("TxList", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                acc.transactions.add(Transaction.fromTag(list.getCompound(i)));
            }
        }

        acc.portfolio.clear();
        if (tag.contains("Portfolio", Tag.TAG_COMPOUND)) {
            CompoundTag portTag = tag.getCompound("Portfolio");
            for (String key : portTag.getAllKeys()) {
                acc.portfolio.put(key, portTag.getInt(key));
            }
        }

        acc.tickets.clear();
        if (tag.contains("Tickets", Tag.TAG_LIST)) {
            ListTag ticketList = tag.getList("Tickets", Tag.TAG_COMPOUND);
            for (int i = 0; i < ticketList.size(); i++) {
                acc.tickets.add(com.sammwy.perapay.ticket.DigitalTicket.fromTag(ticketList.getCompound(i)));
            }
        }
        return acc;
    }

    public void writeToBuf(FriendlyByteBuf buf) {
        buf.writeUUID(ownerUUID);
        buf.writeUtf(ownerName != null ? ownerName : "", 64);
        buf.writeUtf(cardNumber != null ? cardNumber : "", 32);
        buf.writeUtf(pin != null ? pin : "1234", 16);
        buf.writeLong(balance);
        buf.writeVarInt(tier.ordinal());
        buf.writeBoolean(frozen);

        buf.writeVarInt(transactions.size());
        for (Transaction tx : transactions) {
            tx.writeToBuf(buf);
        }

        buf.writeVarInt(portfolio.size());
        for (java.util.Map.Entry<String, Integer> entry : portfolio.entrySet()) {
            buf.writeUtf(entry.getKey(), 16);
            buf.writeVarInt(entry.getValue());
        }

        buf.writeVarInt(tickets.size());
        for (com.sammwy.perapay.ticket.DigitalTicket t : tickets) {
            t.writeToBuf(buf);
        }
    }

    public static BankAccount readFromBuf(FriendlyByteBuf buf) {
        BankAccount acc = new BankAccount();
        acc.ownerUUID = buf.readUUID();
        acc.ownerName = buf.readUtf(64);
        acc.cardNumber = buf.readUtf(32);
        acc.pin = buf.readUtf(16);
        acc.balance = buf.readLong();
        acc.tier = CardTier.byIndex(buf.readVarInt());
        acc.frozen = buf.readBoolean();

        int count = buf.readVarInt();
        acc.transactions.clear();
        for (int i = 0; i < count; i++) {
            acc.transactions.add(Transaction.readFromBuf(buf));
        }

        int portCount = buf.readVarInt();
        acc.portfolio.clear();
        for (int i = 0; i < portCount; i++) {
            acc.portfolio.put(buf.readUtf(16), buf.readVarInt());
        }

        int ticketCount = buf.readVarInt();
        acc.tickets.clear();
        for (int i = 0; i < ticketCount; i++) {
            acc.tickets.add(com.sammwy.perapay.ticket.DigitalTicket.readFromBuf(buf));
        }
        return acc;
    }
}

