package com.sammwy.peralove.relationship;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class NpcProfile {

    public final String id;
    public String name;
    public String surname;
    public int age;
    public String gender;
    public Archetype archetype;
    public PersonalityTrait trait;
    public DereType dereType = DereType.NONE;
    public String locationName;
    public String bio;
    public final List<String> tags = new ArrayList<>();

    public int affection = 10; // 0 to 100
    public boolean matched = false;
    public boolean likedByPlayer = false;
    public boolean passedByPlayer = false;
    public int skinSeed = 0;
    public String skinTexture = "";

    public final List<String> recentMemories = new ArrayList<>();

    public NpcProfile(String id, String name, String surname, int age, String gender, Archetype archetype,
            PersonalityTrait trait, String locationName, String bio) {
        this(id, name, surname, age, gender, archetype, trait, DereType.NONE, locationName, bio);
    }

    public NpcProfile(String id, String name, String surname, int age, String gender, Archetype archetype,
            PersonalityTrait trait, DereType dereType, String locationName, String bio) {
        this.id = id != null ? id : "npc_" + UUID.randomUUID().toString().substring(0, 8);
        this.name = name;
        this.surname = surname;
        this.age = age;
        this.gender = gender;
        this.archetype = archetype != null ? archetype : Archetype.FARMER;
        this.trait = trait != null ? trait : PersonalityTrait.ROMANTIC;
        this.dereType = dereType != null ? dereType : DereType.NONE;
        this.locationName = locationName != null ? locationName : "Aldea Central";
        this.bio = bio != null ? bio : "¡Hola! Me alegra conocer a gente nueva por aquí.";
        this.skinSeed = Math.abs((name + surname).hashCode());
    }

    public String getFullName() {
        return name + (surname != null && !surname.isBlank() ? " " + surname : "");
    }

    public RelationshipTier getTier() {
        return RelationshipTier.fromAffection(affection);
    }

    public void addAffection(int delta) {
        this.affection = Math.max(0, Math.min(100, this.affection + delta));
    }

    public void addMemory(String memory) {
        if (memory == null || memory.isBlank())
            return;
        recentMemories.add(memory);
        if (recentMemories.size() > 10) {
            recentMemories.remove(0);
        }
    }

    public ResourceLocation getSkinLocation() {
        String tex = skinTexture;
        if (tex == null || tex.isBlank()) {
            if (dereType != null && dereType != DereType.NONE) {
                tex = switch (dereType) {
                    case TSUNDERE -> "chiyo_tsundere";
                    case YANDERE -> "kira_yandere";
                    case KUUDERE -> "yuki_kuudere";
                    case DANDERE -> "hana_dandere";
                    case DEREDERE -> "aoi_deredere";
                    case HIMEDERE -> "scarlett_himedere";
                    case BAKADERE -> "mio_bakadere";
                    case MAYADERE -> "raven_mayadere";
                    default -> "chiyo_tsundere";
                };
            } else {
                tex = switch (archetype) {
                    case ALCHEMIST -> "chiyo_tsundere";
                    case WARRIOR -> "kira_yandere";
                    case SCHOLAR -> "yuki_kuudere";
                    case FARMER -> "hana_dandere";
                    case BARD -> "aoi_deredere";
                    case MERCHANT -> "scarlett_himedere";
                    case MINER -> "mio_bakadere";
                    case BLACKSMITH -> "raven_mayadere";
                    default -> "aoi_deredere";
                };
            }
        }
        if (tex.contains(":")) {
            return new ResourceLocation(tex);
        }
        if (!tex.endsWith(".png")) {
            tex = tex + ".png";
        }
        return new ResourceLocation("peralove", "textures/skins/" + tex);
    }

    public CompoundTag toNbt() {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", id);
        tag.putString("name", name);
        tag.putString("surname", surname);
        tag.putInt("age", age);
        tag.putString("gender", gender);
        tag.putString("archetype", archetype.name());
        tag.putString("trait", trait.name());
        tag.putString("dereType", dereType.name());
        tag.putString("locationName", locationName);
        tag.putString("bio", bio);
        tag.putInt("affection", affection);
        tag.putBoolean("matched", matched);
        tag.putBoolean("likedByPlayer", likedByPlayer);
        tag.putBoolean("passedByPlayer", passedByPlayer);
        tag.putInt("skinSeed", skinSeed);
        tag.putString("skinTexture", skinTexture != null ? skinTexture : "");

        ListTag tagList = new ListTag();
        for (String t : tags) {
            tagList.add(StringTag.valueOf(t));
        }
        tag.put("tags", tagList);

        ListTag memList = new ListTag();
        for (String m : recentMemories) {
            memList.add(StringTag.valueOf(m));
        }
        tag.put("memories", memList);

        return tag;
    }

    public static NpcProfile fromNbt(CompoundTag tag) {
        String id = tag.getString("id");
        String name = tag.getString("name");
        String surname = tag.getString("surname");
        int age = tag.getInt("age");
        String gender = tag.getString("gender");

        Archetype archetype = Archetype.FARMER;
        try {
            archetype = Archetype.valueOf(tag.getString("archetype"));
        } catch (Exception ignored) {
        }

        PersonalityTrait trait = PersonalityTrait.ROMANTIC;
        try {
            trait = PersonalityTrait.valueOf(tag.getString("trait"));
        } catch (Exception ignored) {
        }

        DereType dereType = DereType.NONE;
        try {
            dereType = DereType.valueOf(tag.getString("dereType"));
        } catch (Exception ignored) {
        }

        String locationName = tag.getString("locationName");
        String bio = tag.getString("bio");

        NpcProfile profile = new NpcProfile(id, name, surname, age, gender, archetype, trait, dereType, locationName,
                bio);
        profile.affection = tag.getInt("affection");
        profile.matched = tag.getBoolean("matched");
        profile.likedByPlayer = tag.getBoolean("likedByPlayer");
        profile.passedByPlayer = tag.getBoolean("passedByPlayer");
        profile.skinSeed = tag.getInt("skinSeed");
        profile.skinTexture = tag.getString("skinTexture");

        ListTag tagList = tag.getList("tags", Tag.TAG_STRING);
        for (int i = 0; i < tagList.size(); i++) {
            profile.tags.add(tagList.getString(i));
        }

        ListTag memList = tag.getList("memories", Tag.TAG_STRING);
        for (int i = 0; i < memList.size(); i++) {
            profile.recentMemories.add(memList.getString(i));
        }

        return profile;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(id);
        buf.writeUtf(name);
        buf.writeUtf(surname);
        buf.writeVarInt(age);
        buf.writeUtf(gender);
        buf.writeEnum(archetype);
        buf.writeEnum(trait);
        buf.writeEnum(dereType);
        buf.writeUtf(locationName);
        buf.writeUtf(bio);
        buf.writeVarInt(affection);
        buf.writeBoolean(matched);
        buf.writeBoolean(likedByPlayer);
        buf.writeBoolean(passedByPlayer);
        buf.writeVarInt(skinSeed);
        buf.writeUtf(skinTexture != null ? skinTexture : "");

        buf.writeVarInt(tags.size());
        for (String t : tags) {
            buf.writeUtf(t);
        }

        buf.writeVarInt(recentMemories.size());
        for (String m : recentMemories) {
            buf.writeUtf(m);
        }
    }

    public static NpcProfile decode(FriendlyByteBuf buf) {
        String id = buf.readUtf();
        String name = buf.readUtf();
        String surname = buf.readUtf();
        int age = buf.readVarInt();
        String gender = buf.readUtf();
        Archetype archetype = buf.readEnum(Archetype.class);
        PersonalityTrait trait = buf.readEnum(PersonalityTrait.class);
        DereType dereType = buf.readEnum(DereType.class);
        String locationName = buf.readUtf();
        String bio = buf.readUtf();

        NpcProfile profile = new NpcProfile(id, name, surname, age, gender, archetype, trait, dereType, locationName,
                bio);
        profile.affection = buf.readVarInt();
        profile.matched = buf.readBoolean();
        profile.likedByPlayer = buf.readBoolean();
        profile.passedByPlayer = buf.readBoolean();
        profile.skinSeed = buf.readVarInt();
        profile.skinTexture = buf.readUtf();

        int tagCount = buf.readVarInt();
        for (int i = 0; i < tagCount; i++) {
            profile.tags.add(buf.readUtf());
        }

        int memCount = buf.readVarInt();
        for (int i = 0; i < memCount; i++) {
            profile.recentMemories.add(buf.readUtf());
        }

        return profile;
    }
}
