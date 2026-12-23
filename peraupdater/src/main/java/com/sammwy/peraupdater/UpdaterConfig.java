package com.sammwy.peraupdater;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraftforge.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Persistent JSON configuration stored at config/peraupdater.json.
 */
public class UpdaterConfig {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static UpdaterConfig instance;

    public String manifestUrl = "";
    public boolean autoCheckOnLaunch = true;
    public boolean autoCheckOnServerJoin = true;
    public boolean allowReplaceMods = true;
    public boolean allowRemoveMods = true;
    public boolean requireSha256 = false;
    public String lastAppliedVersion = "0.0.0";

    public static Path getConfigPath() {
        return FMLPaths.CONFIGDIR.get().resolve("peraupdater.json");
    }

    public static synchronized UpdaterConfig get() {
        if (instance == null) {
            instance = load();
        }
        return instance;
    }

    public static synchronized UpdaterConfig load() {
        Path path = getConfigPath();
        if (Files.exists(path)) {
            try {
                String raw = Files.readString(path, StandardCharsets.UTF_8);
                UpdaterConfig parsed = GSON.fromJson(raw, UpdaterConfig.class);
                if (parsed != null) {
                    if (parsed.manifestUrl == null) parsed.manifestUrl = "";
                    if (parsed.lastAppliedVersion == null) parsed.lastAppliedVersion = "0.0.0";
                    instance = parsed;
                    return instance;
                }
            } catch (Exception e) {
                PeraUpdaterMod.LOGGER.error("[PeraUpdater] Failed reading config, using defaults: {}", e.getMessage());
            }
        }
        UpdaterConfig fresh = new UpdaterConfig();
        instance = fresh;
        fresh.save();
        return fresh;
    }

    public synchronized void save() {
        try {
            Path path = getConfigPath();
            Files.createDirectories(path.getParent());
            Files.writeString(path, GSON.toJson(this), StandardCharsets.UTF_8);
        } catch (IOException e) {
            PeraUpdaterMod.LOGGER.error("[PeraUpdater] Failed saving config: {}", e.getMessage());
        }
    }
}
