package com.sammwy.perapay.bank;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;

import java.util.UUID;

public class Transaction {

    public enum Category {
        TRANSFER("🔁 Transferencia", 0xFF0A84FF),
        ATM_DEPOSIT("🏧 Depósito ATM", 0xFF30D158),
        ATM_WITHDRAW("🏧 Retiro ATM", 0xFFFF9500),
        MERCHANT_PURCHASE("🛒 Compra POS", 0xFFFF2D55),
        TOURNAMENT_PRIZE("🏆 Premio EVO", 0xFFFFD60A),
        TOURNAMENT_BET("🎲 Apuesta EVO", 0xFFBF5AF2),
        BUSINESS_EXPENSE("🏢 Negocio", 0xFF5856D6),
        STOCK_INVESTMENT("📈 Inversión", 0xFF30D158),
        STOCK_DIVIDEND("💵 Dividendo", 0xFF64D2FF),
        LOAN_DISBURSEMENT("🏦 Préstamo", 0xFF34C759),
        LOAN_REPAYMENT("💳 Cuota Préstamo", 0xFFFF9500),
        EVENT_TICKET("🎟 Boleto Evento", 0xFFFF2D55);

        public final String label;
        public final int color;

        Category(String label, int color) {
            this.label = label;
            this.color = color;
        }

        public static Category byIndex(int idx) {
            Category[] v = values();
            return (idx >= 0 && idx < v.length) ? v[idx] : TRANSFER;
        }
    }

    public final String id;
    public final long timestamp;
    public final int amount; // positive = ingress, negative = egress
    public final String counterparty;
    public final String concept;
    public final Category category;

    public Transaction(String id, long timestamp, int amount, String counterparty, String concept, Category category) {
        this.id = id != null ? id : UUID.randomUUID().toString().substring(0, 8);
        this.timestamp = timestamp;
        this.amount = amount;
        this.counterparty = counterparty != null ? counterparty : "Desconocido";
        this.concept = concept != null ? concept : "Pago";
        this.category = category != null ? category : Category.TRANSFER;
    }

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Id", id);
        tag.putLong("Time", timestamp);
        tag.putInt("Amount", amount);
        tag.putString("Party", counterparty);
        tag.putString("Concept", concept);
        tag.putInt("Cat", category.ordinal());
        return tag;
    }

    public static Transaction fromTag(CompoundTag tag) {
        return new Transaction(
                tag.getString("Id"),
                tag.getLong("Time"),
                tag.getInt("Amount"),
                tag.getString("Party"),
                tag.getString("Concept"),
                Category.byIndex(tag.getInt("Cat"))
        );
    }

    public void writeToBuf(FriendlyByteBuf buf) {
        buf.writeUtf(id, 32);
        buf.writeLong(timestamp);
        buf.writeVarInt(amount);
        buf.writeUtf(counterparty, 64);
        buf.writeUtf(concept, 128);
        buf.writeVarInt(category.ordinal());
    }

    public static Transaction readFromBuf(FriendlyByteBuf buf) {
        return new Transaction(
                buf.readUtf(32),
                buf.readLong(),
                buf.readVarInt(),
                buf.readUtf(64),
                buf.readUtf(128),
                Category.byIndex(buf.readVarInt())
        );
    }
}

