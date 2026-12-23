package com.sammwy.retrocraftcinebloco.social;

import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;

import java.io.File;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Registry for real PeraGram accounts and local biometric session states.
 * Fully persistent to disk via NBT so accounts and logins are remembered forever.
 */
public final class PeraGramAccountManager {

    private static final PeraGramAccountManager INSTANCE = new PeraGramAccountManager();

    public static PeraGramAccountManager get() {
        return INSTANCE;
    }

    private final Map<UUID, PeraGramAccount> accountsByUUID = new ConcurrentHashMap<>();
    private final Map<String, PeraGramAccount> accountsByUsername = new ConcurrentHashMap<>();
    private final Map<UUID, Boolean> authenticatedSessions = new ConcurrentHashMap<>();
    private final Map<String, Boolean> authenticatedByUsername = new ConcurrentHashMap<>();

    private PeraGramAccountManager() {
        loadFromFile();
    }

    public synchronized PeraGramAccount getAccount(UUID uuid) {
        return getAccount(uuid, null);
    }

    public synchronized PeraGramAccount getAccount(UUID uuid, String username) {
        if (uuid != null && accountsByUUID.containsKey(uuid)) return accountsByUUID.get(uuid);
        if (username != null && accountsByUsername.containsKey(username.toLowerCase())) {
            PeraGramAccount acc = accountsByUsername.get(username.toLowerCase());
            if (uuid != null) {
                acc.ownerUUID = uuid;
                accountsByUUID.put(uuid, acc);
            }
            return acc;
        }
        // Match by owner player name or display name
        if (username != null) {
            for (PeraGramAccount acc : accountsByUsername.values()) {
                if (username.equalsIgnoreCase(acc.ownerPlayerName) || username.equalsIgnoreCase(acc.displayName)) {
                    if (uuid != null) {
                        acc.ownerUUID = uuid;
                        accountsByUUID.put(uuid, acc);
                    }
                    return acc;
                }
            }
        }
        // If client only has one account locally registered on this machine, reuse it
        if (!accountsByUsername.isEmpty()) {
            PeraGramAccount first = accountsByUsername.values().iterator().next();
            if (uuid != null) {
                first.ownerUUID = uuid;
                accountsByUUID.put(uuid, first);
            }
            return first;
        }
        return null;
    }

    public synchronized PeraGramAccount getAccountByUsername(String username) {
        if (username == null) return null;
        return accountsByUsername.get(username.toLowerCase());
    }

    public synchronized PeraGramAccount createAccount(String username, String displayName, String bio, UUID ownerUUID, boolean useBiometrics) {
        return createAccount(username, displayName, bio, ownerUUID, displayName, useBiometrics);
    }

    public synchronized PeraGramAccount createAccount(String username, String displayName, String bio, UUID ownerUUID, String ownerPlayerName, boolean useBiometrics) {
        if (username == null || username.isBlank()) username = "player";
        username = username.replaceAll("[^a-zA-Z0-9_]", "").toLowerCase();
        if (username.isEmpty()) username = "player";

        PeraGramAccount acc = new PeraGramAccount(username, displayName, bio, ownerUUID, ownerPlayerName, useBiometrics);
        if (ownerUUID != null) accountsByUUID.put(ownerUUID, acc);
        accountsByUsername.put(username, acc);
        if (ownerPlayerName != null && !ownerPlayerName.isBlank()) {
            accountsByUsername.put(ownerPlayerName.toLowerCase(), acc);
        }
        if (ownerUUID != null) authenticatedSessions.put(ownerUUID, true);
        authenticatedByUsername.put(username, true);
        if (ownerPlayerName != null && !ownerPlayerName.isBlank()) {
            authenticatedByUsername.put(ownerPlayerName.toLowerCase(), true);
        }
        saveToFile();
        return acc;
    }

    public synchronized void updateAccount(UUID uuid, String displayName, String bio, boolean useBiometrics) {
        updateAccount(uuid, null, displayName, bio, useBiometrics);
    }

    public synchronized void updateAccount(UUID uuid, String username, String displayName, String bio, boolean useBiometrics) {
        PeraGramAccount acc = getAccount(uuid, username);
        if (acc != null) {
            if (displayName != null && !displayName.isBlank()) acc.displayName = displayName.trim();
            if (bio != null) acc.bio = bio.trim();
            acc.useBiometrics = useBiometrics;
            saveToFile();
        }
    }

    public synchronized boolean hasAccount(UUID uuid) {
        return hasAccount(uuid, null);
    }

    public synchronized boolean hasAccount(UUID uuid, String username) {
        if (getAccount(uuid, username) != null) return true;
        loadFromFile();
        if (getAccount(uuid, username) != null) return true;
        return !accountsByUsername.isEmpty() || !accountsByUUID.isEmpty();
    }

    public synchronized boolean isAuthenticated(UUID uuid) {
        return isAuthenticated(uuid, null);
    }

    public synchronized boolean isAuthenticated(UUID uuid, String username) {
        PeraGramAccount acc = getAccount(uuid, username);
        if (acc != null && !acc.useBiometrics) {
            return true; // No biometric lock required
        }
        if (uuid != null && Boolean.TRUE.equals(authenticatedSessions.get(uuid))) return true;
        if (username != null && Boolean.TRUE.equals(authenticatedByUsername.get(username.toLowerCase()))) return true;
        return false;
    }

    public synchronized void setAuthenticated(UUID uuid, boolean auth) {
        setAuthenticated(uuid, null, auth);
    }

    public synchronized void setAuthenticated(UUID uuid, String username, boolean auth) {
        if (uuid != null) authenticatedSessions.put(uuid, auth);
        if (username != null) authenticatedByUsername.put(username.toLowerCase(), auth);
    }

    public synchronized void logout(UUID uuid) {
        logout(uuid, null);
    }

    public synchronized void logout(UUID uuid, String username) {
        if (uuid != null) authenticatedSessions.put(uuid, false);
        if (username != null) authenticatedByUsername.put(username.toLowerCase(), false);
    }

    private static File getStorageFile() {
        try {
            return new File(Minecraft.getInstance().gameDirectory, "peraos_peragram.nbt");
        } catch (Throwable t) {
            return new File("peraos_peragram.nbt");
        }
    }

    public synchronized void saveToFile() {
        try {
            CompoundTag tag = saveToTag();
            NbtIo.write(tag, getStorageFile());
        } catch (Exception ignored) {}
    }

    public synchronized void loadFromFile() {
        try {
            File f = getStorageFile();
            if (f.exists()) {
                CompoundTag tag = NbtIo.read(f);
                if (tag != null) {
                    loadFromTag(tag);
                }
            }
        } catch (Exception ignored) {}
    }

    public CompoundTag saveToTag() {
        CompoundTag tag = new CompoundTag();
        ListTag list = new ListTag();
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (PeraGramAccount acc : accountsByUsername.values()) {
            if (acc.username != null && seen.add(acc.username.toLowerCase())) {
                list.add(acc.toTag());
            }
        }
        for (PeraGramAccount acc : accountsByUUID.values()) {
            if (acc.username != null && seen.add(acc.username.toLowerCase())) {
                list.add(acc.toTag());
            }
        }
        tag.put("Accounts", list);
        return tag;
    }

    public void loadFromTag(CompoundTag tag) {
        accountsByUUID.clear();
        accountsByUsername.clear();
        ListTag list = tag.getList("Accounts", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            PeraGramAccount acc = PeraGramAccount.fromTag(list.getCompound(i));
            if (acc.ownerUUID != null) {
                accountsByUUID.put(acc.ownerUUID, acc);
            }
            if (acc.username != null && !acc.username.isBlank()) {
                accountsByUsername.put(acc.username.toLowerCase(), acc);
            }
            if (acc.ownerPlayerName != null && !acc.ownerPlayerName.isBlank()) {
                accountsByUsername.put(acc.ownerPlayerName.toLowerCase(), acc);
            }
            if (!acc.useBiometrics) {
                if (acc.ownerUUID != null) authenticatedSessions.put(acc.ownerUUID, true);
                if (acc.username != null) authenticatedByUsername.put(acc.username.toLowerCase(), true);
                if (acc.ownerPlayerName != null) authenticatedByUsername.put(acc.ownerPlayerName.toLowerCase(), true);
            }
        }
    }
}
