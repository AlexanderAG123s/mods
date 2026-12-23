package com.sammwy.peralove.family;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;

import java.util.UUID;

public class ChildProfile {

    public enum Chore {
        IDLE("Descansando", "💤"),
        FARMING("Granja & Cultivos", "🌾"),
        FISHING("Pesca", "🎣"),
        MINING("Minería & Cantera", "⛏️"),
        GUARD("Vigilancia del Hogar", "🛡️");

        public final String label;
        public final String icon;

        Chore(String label, String icon) {
            this.label = label;
            this.icon = icon;
        }
    }

    public final String id;
    public String name;
    public String gender;
    public int age;
    public String parentPlayerUuid;
    public String parentNpcId;
    public Chore chore = Chore.IDLE;
    public long lastChoreYield = 0;

    public ChildProfile(String id, String name, String gender, int age, String parentPlayerUuid, String parentNpcId) {
        this.id = id != null ? id : "child_" + UUID.randomUUID().toString().substring(0, 8);
        this.name = name;
        this.gender = gender;
        this.age = Math.max(4, age);
        this.parentPlayerUuid = parentPlayerUuid;
        this.parentNpcId = parentNpcId;
    }

    public CompoundTag toNbt() {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", id);
        tag.putString("name", name);
        tag.putString("gender", gender);
        tag.putInt("age", age);
        tag.putString("parentPlayerUuid", parentPlayerUuid);
        tag.putString("parentNpcId", parentNpcId);
        tag.putString("chore", chore.name());
        tag.putLong("lastChoreYield", lastChoreYield);
        return tag;
    }

    public static ChildProfile fromNbt(CompoundTag tag) {
        String id = tag.getString("id");
        String name = tag.getString("name");
        String gender = tag.getString("gender");
        int age = tag.getInt("age");
        String pUuid = tag.getString("parentPlayerUuid");
        String pNpc = tag.getString("parentNpcId");

        ChildProfile child = new ChildProfile(id, name, gender, age, pUuid, pNpc);
        try {
            child.chore = Chore.valueOf(tag.getString("chore"));
        } catch (Exception ignored) {}
        child.lastChoreYield = tag.getLong("lastChoreYield");
        return child;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(id);
        buf.writeUtf(name);
        buf.writeUtf(gender);
        buf.writeVarInt(age);
        buf.writeUtf(parentPlayerUuid);
        buf.writeUtf(parentNpcId);
        buf.writeEnum(chore);
        buf.writeLong(lastChoreYield);
    }

    public static ChildProfile decode(FriendlyByteBuf buf) {
        String id = buf.readUtf();
        String name = buf.readUtf();
        String gender = buf.readUtf();
        int age = buf.readVarInt();
        String pUuid = buf.readUtf();
        String pNpc = buf.readUtf();
        Chore chore = buf.readEnum(Chore.class);
        long lastYield = buf.readLong();

        ChildProfile child = new ChildProfile(id, name, gender, age, pUuid, pNpc);
        child.chore = chore;
        child.lastChoreYield = lastYield;
        return child;
    }
}

