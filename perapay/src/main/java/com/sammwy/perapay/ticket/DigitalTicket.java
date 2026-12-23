package com.sammwy.perapay.ticket;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;

import java.util.UUID;

public class DigitalTicket {

    public String ticketId;
    public String title;
    public String venue;
    public String seat;
    public int price;
    public UUID ownerUUID;
    public String ownerName;
    public long purchaseTime;
    public boolean valid;
    public int accentColor;

    public DigitalTicket(String ticketId, String title, String venue, String seat, int price, UUID ownerUUID, String ownerName, int accentColor) {
        this.ticketId = ticketId != null ? ticketId : "TCK-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        this.title = title != null ? title : "Pase de Evento";
        this.venue = venue != null ? venue : "Estadio Central";
        this.seat = seat != null ? seat : "Admisión General";
        this.price = price;
        this.ownerUUID = ownerUUID;
        this.ownerName = ownerName != null ? ownerName : "Asistente";
        this.purchaseTime = System.currentTimeMillis();
        this.valid = true;
        this.accentColor = accentColor != 0 ? accentColor : 0xFF10AC84;
    }

    public DigitalTicket() {}

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.putString("TicketId", ticketId != null ? ticketId : "");
        tag.putString("Title", title != null ? title : "");
        tag.putString("Venue", venue != null ? venue : "");
        tag.putString("Seat", seat != null ? seat : "");
        tag.putInt("Price", price);
        if (ownerUUID != null) tag.putUUID("OwnerUUID", ownerUUID);
        tag.putString("OwnerName", ownerName != null ? ownerName : "");
        tag.putLong("Time", purchaseTime);
        tag.putBoolean("Valid", valid);
        tag.putInt("Color", accentColor);
        return tag;
    }

    public static DigitalTicket fromTag(CompoundTag tag) {
        DigitalTicket t = new DigitalTicket();
        t.ticketId = tag.getString("TicketId");
        t.title = tag.getString("Title");
        t.venue = tag.getString("Venue");
        t.seat = tag.getString("Seat");
        t.price = tag.getInt("Price");
        t.ownerUUID = tag.contains("OwnerUUID") ? tag.getUUID("OwnerUUID") : null;
        t.ownerName = tag.getString("OwnerName");
        t.purchaseTime = tag.getLong("Time");
        t.valid = tag.getBoolean("Valid");
        t.accentColor = tag.getInt("Color");
        return t;
    }

    public void writeToBuf(FriendlyByteBuf buf) {
        buf.writeUtf(ticketId != null ? ticketId : "", 32);
        buf.writeUtf(title != null ? title : "", 64);
        buf.writeUtf(venue != null ? venue : "", 64);
        buf.writeUtf(seat != null ? seat : "", 32);
        buf.writeVarInt(price);
        buf.writeUtf(ownerName != null ? ownerName : "", 64);
        buf.writeLong(purchaseTime);
        buf.writeBoolean(valid);
        buf.writeInt(accentColor);
    }

    public static DigitalTicket readFromBuf(FriendlyByteBuf buf) {
        DigitalTicket t = new DigitalTicket();
        t.ticketId = buf.readUtf(32);
        t.title = buf.readUtf(64);
        t.venue = buf.readUtf(64);
        t.seat = buf.readUtf(32);
        t.price = buf.readVarInt();
        t.ownerName = buf.readUtf(64);
        t.purchaseTime = buf.readLong();
        t.valid = buf.readBoolean();
        t.accentColor = buf.readInt();
        return t;
    }
}

