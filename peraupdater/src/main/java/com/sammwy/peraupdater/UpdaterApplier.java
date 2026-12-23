package com.sammwy.peraupdater;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Pure-Java 17 standalone shutdown applier (ZERO Forge/Minecraft dependencies).
 * Spawned detached when Minecraft closes so Windows file locks on loaded JARs
 * are completely released before deleting old mods and moving verified new JARs into mods/.
 */
public final class UpdaterApplier {

    private UpdaterApplier() {}

    public static void main(String[] args) {
        if (args.length < 3) {
            return;
        }

        long parentPid = -1L;
        try {
            parentPid = Long.parseLong(args[0]);
        } catch (NumberFormatException ignored) {}

        Path modsDir = Paths.get(args[1]).toAbsolutePath().normalize();
        Path stagingDir = Paths.get(args[2]).toAbsolutePath().normalize();
        Path planFile = stagingDir.resolve("apply-plan.txt");
        Path logFile = modsDir.resolve(".peraupdater_last.log");

        List<String> log = new ArrayList<>();
        log.add("PeraUpdater Applier started at " + Instant.now());
        log.add("Parent PID: " + parentPid);
        log.add("Mods dir: " + modsDir);

        // 1. Wait until parent Minecraft JVM completely exits and releases all Windows file handles
        if (parentPid > 0) {
            try {
                ProcessHandle.of(parentPid).ifPresent(handle -> {
                    try {
                        handle.onExit().join();
                    } catch (Throwable ignored) {}
                });
            } catch (Throwable ignored) {}
        }

        // Small safety buffer for Windows filesystem handle release
        sleepQuiet(600L);

        if (!Files.exists(planFile)) {
            log.add("No apply-plan.txt found. Exiting.");
            writeLog(logFile, log);
            return;
        }

        List<String> toDelete = new ArrayList<>();
        List<String> toInstall = new ArrayList<>();
        try {
            for (String rawLine : Files.readAllLines(planFile, StandardCharsets.UTF_8)) {
                String line = rawLine.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                int sep = line.indexOf('|');
                if (sep <= 0) continue;
                String cmd = line.substring(0, sep).trim();
                String file = line.substring(sep + 1).trim();
                if (!isSafeJarName(file)) {
                    log.add("SKIP unsafe filename: " + file);
                    continue;
                }
                if ("DELETE".equalsIgnoreCase(cmd)) {
                    toDelete.add(file);
                } else if ("INSTALL".equalsIgnoreCase(cmd)) {
                    toInstall.add(file);
                }
            }
        } catch (IOException e) {
            log.add("ERROR reading apply-plan.txt: " + e.getMessage());
            writeLog(logFile, log);
            return;
        }

        // 2. Delete replaced / removed old mod JARs
        for (String delName : toDelete) {
            Path target = modsDir.resolve(delName).normalize();
            if (!target.getParent().equals(modsDir)) continue;
            if (Files.exists(target)) {
                boolean deleted = deleteWithRetry(target);
                log.add((deleted ? "DELETED: " : "FAILED DELETE: ") + delName);
            }
        }

        // 3. Move staged verified JARs into mods/
        int installedCount = 0;
        for (String instName : toInstall) {
            Path src = stagingDir.resolve(instName).normalize();
            Path dst = modsDir.resolve(instName).normalize();
            if (!src.getParent().equals(stagingDir) || !dst.getParent().equals(modsDir)) continue;
            if (!Files.exists(src)) {
                log.add("MISSING staged file: " + instName);
                continue;
            }
            boolean ok = moveWithRetry(src, dst);
            if (ok) installedCount++;
            log.add((ok ? "INSTALLED: " : "FAILED INSTALL: ") + instName);
        }

        // 4. Clean staging directory
        cleanupDir(stagingDir);
        log.add("Finished. Installed=" + installedCount + ", Deleted=" + toDelete.size());
        writeLog(logFile, log);
    }

    public static boolean isSafeJarName(String name) {
        if (name == null || name.isBlank()) return false;
        if (name.contains("/") || name.contains("\\") || name.contains("..")) return false;
        return name.toLowerCase(Locale.ROOT).endsWith(".jar");
    }

    private static boolean deleteWithRetry(Path path) {
        for (int attempt = 0; attempt < 20; attempt++) {
            try {
                Files.deleteIfExists(path);
                if (!Files.exists(path)) return true;
            } catch (IOException ignored) {}
            sleepQuiet(300L);
        }
        return !Files.exists(path);
    }

    private static boolean moveWithRetry(Path src, Path dst) {
        for (int attempt = 0; attempt < 20; attempt++) {
            try {
                Files.move(src, dst, StandardCopyOption.REPLACE_EXISTING);
                return true;
            } catch (IOException e) {
                try {
                    Files.copy(src, dst, StandardCopyOption.REPLACE_EXISTING);
                    Files.deleteIfExists(src);
                    return true;
                } catch (IOException ignored) {}
            }
            sleepQuiet(300L);
        }
        return false;
    }

    private static void cleanupDir(Path dir) {
        try {
            if (!Files.exists(dir)) return;
            try (var stream = Files.list(dir)) {
                stream.forEach(p -> {
                    try { Files.deleteIfExists(p); } catch (IOException ignored) {}
                });
            }
            Files.deleteIfExists(dir);
        } catch (IOException ignored) {}
    }

    private static void writeLog(Path logFile, List<String> lines) {
        try {
            Files.write(logFile, lines, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        } catch (IOException ignored) {}
    }

    private static void sleepQuiet(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException ignored) {}
    }
}
