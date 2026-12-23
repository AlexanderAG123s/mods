package com.sammwy.perapay.bank.business;

import com.sammwy.perapay.bank.Transaction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class BusinessAccount {

    public String id;
    public String name;
    public long balance;
    public UUID ownerUUID;
    public String ownerName;
    public final Map<UUID, BusinessRole> members = new ConcurrentHashMap<>();
    public final Map<UUID, String> memberNames = new ConcurrentHashMap<>();
    public final List<Transaction> transactions = new ArrayList<>();

    public BusinessAccount(String id, String name, UUID ownerUUID, String ownerName) {
        this.id = id != null ? id : "BIZ-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT);
        this.name = name != null ? name : "Negocio";
        this.ownerUUID = ownerUUID;
        this.ownerName = ownerName != null ? ownerName : "Dueño";
        this.balance = 0;
        if (ownerUUID != null) {
            this.members.put(ownerUUID, BusinessRole.OWNER);
            this.memberNames.put(ownerUUID, this.ownerName);
        }
    }

    public BusinessAccount() {}

    public boolean isMember(UUID uuid) {
        return members.containsKey(uuid);
    }

    public BusinessRole getRole(UUID uuid) {
        return members.getOrDefault(uuid, null);
    }

    public boolean canWithdraw(UUID uuid, long amount) {
        if (amount <= 0 || balance < amount) return false;
        BusinessRole role = getRole(uuid);
        if (role == null) return false;
        if (role == BusinessRole.OWNER) return true;
        if (role == BusinessRole.ADMIN) return amount <= 500; // Daily admin limit
        return false; // Cashiers cannot withdraw
    }

    public boolean deposit(long amount, String counterparty, String concept) {
        if (amount <= 0) return false;
        balance += amount;
        addTransaction(new Transaction(null, System.currentTimeMillis(), (int) amount, counterparty, concept, Transaction.Category.BUSINESS_EXPENSE));
        return true;
    }

    public boolean withdraw(UUID actorUUID, long amount, String counterparty, String concept) {
        if (!canWithdraw(actorUUID, amount)) return false;
        balance -= amount;
        addTransaction(new Transaction(null, System.currentTimeMillis(), -(int) amount, counterparty, concept, Transaction.Category.BUSINESS_EXPENSE));
        return true;
    }

    public void addTransaction(Transaction tx) {
        transactions.add(0, tx);
        while (transactions.size() > 50) {
            transactions.remove(transactions.size() - 1);
        }
    }

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Id", id != null ? id : "");
        tag.putString("Name", name != null ? name : "");
        tag.putLong("Balance", balance);
        if (ownerUUID != null) tag.putUUID("OwnerUUID", ownerUUID);
        tag.putString("OwnerName", ownerName != null ? ownerName : "");

        ListTag memberList = new ListTag();
        for (Map.Entry<UUID, BusinessRole> entry : members.entrySet()) {
            CompoundTag mTag = new CompoundTag();
            mTag.putUUID("UUID", entry.getKey());
            mTag.putString("Name", memberNames.getOrDefault(entry.getKey(), "Miembro"));
            mTag.putInt("Role", entry.getValue().ordinal());
            memberList.add(mTag);
        }
        tag.put("Members", memberList);

        ListTag txList = new ListTag();
        for (Transaction tx : transactions) {
            txList.add(tx.toTag());
        }
        tag.put("TxList", txList);
        return tag;
    }

    public static BusinessAccount fromTag(CompoundTag tag) {
        BusinessAccount acc = new BusinessAccount();
        acc.id = tag.getString("Id");
        acc.name = tag.getString("Name");
        acc.balance = tag.getLong("Balance");
        acc.ownerUUID = tag.contains("OwnerUUID") ? tag.getUUID("OwnerUUID") : null;
        acc.ownerName = tag.getString("OwnerName");

        acc.members.clear();
        acc.memberNames.clear();
        if (tag.contains("Members", Tag.TAG_LIST)) {
            ListTag memberList = tag.getList("Members", Tag.TAG_COMPOUND);
            for (int i = 0; i < memberList.size(); i++) {
                CompoundTag mTag = memberList.getCompound(i);
                if (mTag.contains("UUID")) {
                    UUID u = mTag.getUUID("UUID");
                    String n = mTag.getString("Name");
                    BusinessRole r = BusinessRole.byIndex(mTag.getInt("Role"));
                    acc.members.put(u, r);
                    acc.memberNames.put(u, n);
                }
            }
        }

        acc.transactions.clear();
        if (tag.contains("TxList", Tag.TAG_LIST)) {
            ListTag txList = tag.getList("TxList", Tag.TAG_COMPOUND);
            for (int i = 0; i < txList.size(); i++) {
                acc.transactions.add(Transaction.fromTag(txList.getCompound(i)));
            }
        }
        return acc;
    }

    public void writeToBuf(FriendlyByteBuf buf) {
        buf.writeUtf(id != null ? id : "", 32);
        buf.writeUtf(name != null ? name : "", 64);
        buf.writeLong(balance);
        buf.writeUtf(ownerName != null ? ownerName : "", 64);

        buf.writeVarInt(members.size());
        for (Map.Entry<UUID, BusinessRole> entry : members.entrySet()) {
            buf.writeUUID(entry.getKey());
            buf.writeUtf(memberNames.getOrDefault(entry.getKey(), "Miembro"), 64);
            buf.writeVarInt(entry.getValue().ordinal());
        }

        buf.writeVarInt(transactions.size());
        for (Transaction tx : transactions) {
            tx.writeToBuf(buf);
        }
    }

    public static BusinessAccount readFromBuf(FriendlyByteBuf buf) {
        BusinessAccount acc = new BusinessAccount();
        acc.id = buf.readUtf(32);
        acc.name = buf.readUtf(64);
        acc.balance = buf.readLong();
        acc.ownerName = buf.readUtf(64);

        int memberCount = buf.readVarInt();
        acc.members.clear();
        acc.memberNames.clear();
        for (int i = 0; i < memberCount; i++) {
            UUID u = buf.readUUID();
            String n = buf.readUtf(64);
            BusinessRole r = BusinessRole.byIndex(buf.readVarInt());
            acc.members.put(u, r);
            acc.memberNames.put(u, n);
        }

        int txCount = buf.readVarInt();
        acc.transactions.clear();
        for (int i = 0; i < txCount; i++) {
            acc.transactions.add(Transaction.readFromBuf(buf));
        }
        return acc;
    }
}

