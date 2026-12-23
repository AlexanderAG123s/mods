package com.sammwy.retrocraftcinebloco.social;

import net.minecraft.nbt.CompoundTag;

import java.util.UUID;

/**
 * Real player account profile for PeraGram.
 * Supports personalized handles, biographies, metrics, and Touch ID / Face ID security.
 */
public class PeraGramAccount {

    public String username;
    public String displayName;
    public String bio;
    public UUID ownerUUID;
    public String ownerPlayerName;
    public boolean useBiometrics = true;
    public long createdAt;
    public int postCount = 0;
    public int followersCount = 0;
    public int followingCount = 0;

    public PeraGramAccount(String username, String displayName, String bio, UUID ownerUUID, String ownerPlayerName, boolean useBiometrics) {
        this.username = username != null ? username : "usuario";
        this.displayName = displayName != null ? displayName : this.username;
        this.bio = bio != null ? bio : "Gamer en el servidor";
        this.ownerUUID = ownerUUID != null ? ownerUUID : UUID.nameUUIDFromBytes(this.username.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        this.ownerPlayerName = ownerPlayerName != null ? ownerPlayerName : this.displayName;
        this.useBiometrics = useBiometrics;
        this.createdAt = System.currentTimeMillis();
    }

    public PeraGramAccount(String username, String displayName, String bio, UUID ownerUUID, boolean useBiometrics) {
        this(username, displayName, bio, ownerUUID, displayName, useBiometrics);
    }

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Username", username);
        tag.putString("DisplayName", displayName);
        tag.putString("Bio", bio);
        tag.putString("OwnerPlayerName", ownerPlayerName != null ? ownerPlayerName : "");
        tag.putUUID("OwnerUUID", ownerUUID);
        tag.putString("OwnerUUIDStr", ownerUUID.toString());
        tag.putBoolean("UseBiometrics", useBiometrics);
        tag.putLong("CreatedAt", createdAt);
        tag.putInt("PostCount", postCount);
        tag.putInt("Followers", followersCount);
        tag.putInt("Following", followingCount);
        return tag;
    }

    public static PeraGramAccount fromTag(CompoundTag tag) {
        UUID owner = null;
        if (tag.hasUUID("OwnerUUID")) {
            try {
                owner = tag.getUUID("OwnerUUID");
            } catch (Exception ignored) {}
        }
        if (owner == null && tag.contains("OwnerUUIDStr")) {
            try {
                owner = UUID.fromString(tag.getString("OwnerUUIDStr"));
            } catch (Exception ignored) {}
        }
        String ownerPlayer = tag.getString("OwnerPlayerName");
        if (owner == null) owner = UUID.nameUUIDFromBytes(tag.getString("Username").getBytes(java.nio.charset.StandardCharsets.UTF_8));

        PeraGramAccount acc = new PeraGramAccount(
                tag.getString("Username"),
                tag.getString("DisplayName"),
                tag.getString("Bio"),
                owner,
                ownerPlayer,
                tag.getBoolean("UseBiometrics")
        );
        acc.createdAt = tag.getLong("CreatedAt");
        acc.postCount = tag.getInt("PostCount");
        acc.followersCount = tag.getInt("Followers");
        acc.followingCount = tag.getInt("Following");
        return acc;
    }
}

