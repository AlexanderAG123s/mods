package com.sammwy.perapay.loan;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;

import java.util.UUID;

public class Loan {

    public String id;
    public UUID borrowerUUID;
    public String borrowerName;
    public int principal;
    public float interestRate;
    public int totalDue;
    public int remaining;
    public int dailyInstallment;
    public long lastPaymentDay;
    public boolean active;

    public Loan(String id, UUID borrowerUUID, String borrowerName, int principal, float interestRate, int installmentsCount) {
        this.id = id != null ? id : "LN-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        this.borrowerUUID = borrowerUUID;
        this.borrowerName = borrowerName != null ? borrowerName : "Prestatario";
        this.principal = principal;
        this.interestRate = interestRate;
        this.totalDue = (int) Math.round(principal * (1.0f + interestRate));
        this.remaining = this.totalDue;
        int count = Math.max(1, installmentsCount);
        this.dailyInstallment = Math.max(1, (int) Math.ceil((double) this.totalDue / count));
        this.lastPaymentDay = -1;
        this.active = true;
    }

    public Loan() {}

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Id", id != null ? id : "");
        if (borrowerUUID != null) tag.putUUID("Borrower", borrowerUUID);
        tag.putString("Name", borrowerName != null ? borrowerName : "");
        tag.putInt("Principal", principal);
        tag.putFloat("Interest", interestRate);
        tag.putInt("TotalDue", totalDue);
        tag.putInt("Remaining", remaining);
        tag.putInt("Installment", dailyInstallment);
        tag.putLong("LastDay", lastPaymentDay);
        tag.putBoolean("Active", active);
        return tag;
    }

    public static Loan fromTag(CompoundTag tag) {
        Loan l = new Loan();
        l.id = tag.getString("Id");
        l.borrowerUUID = tag.contains("Borrower") ? tag.getUUID("Borrower") : null;
        l.borrowerName = tag.getString("Name");
        l.principal = tag.getInt("Principal");
        l.interestRate = tag.getFloat("Interest");
        l.totalDue = tag.getInt("TotalDue");
        l.remaining = tag.getInt("Remaining");
        l.dailyInstallment = tag.getInt("Installment");
        l.lastPaymentDay = tag.getLong("LastDay");
        l.active = tag.getBoolean("Active");
        return l;
    }

    public void writeToBuf(FriendlyByteBuf buf) {
        buf.writeUtf(id != null ? id : "", 32);
        buf.writeUUID(borrowerUUID != null ? borrowerUUID : new UUID(0, 0));
        buf.writeUtf(borrowerName != null ? borrowerName : "", 64);
        buf.writeVarInt(principal);
        buf.writeFloat(interestRate);
        buf.writeVarInt(totalDue);
        buf.writeVarInt(remaining);
        buf.writeVarInt(dailyInstallment);
        buf.writeLong(lastPaymentDay);
        buf.writeBoolean(active);
    }

    public static Loan readFromBuf(FriendlyByteBuf buf) {
        Loan l = new Loan();
        l.id = buf.readUtf(32);
        l.borrowerUUID = buf.readUUID();
        l.borrowerName = buf.readUtf(64);
        l.principal = buf.readVarInt();
        l.interestRate = buf.readFloat();
        l.totalDue = buf.readVarInt();
        l.remaining = buf.readVarInt();
        l.dailyInstallment = buf.readVarInt();
        l.lastPaymentDay = buf.readLong();
        l.active = buf.readBoolean();
        return l;
    }
}

