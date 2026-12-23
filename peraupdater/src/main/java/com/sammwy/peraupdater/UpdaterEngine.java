package com.sammwy.peraupdater;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.sammwy.peraupdater.UpdaterModels.*;
import net.minecraftforge.fml.loading.FMLPaths;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Pattern;

/**
 * Core update engine: fetches remote manifests, diffs SHA-256 hashes against mods/,
 * streams verified downloads into staging, arms the detached shutdown applier,
 * and generates ready-to-publish server manifests.
 */
public final class UpdaterEngine {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL)
            .connectTimeout(Duration.ofSeconds(12))
            .build();

    private static final AtomicBoolean APPLIER_LAUNCHED = new AtomicBoolean(false);
    private static volatile boolean shutdownHookRegistered = false;
    private static volatile UpdatePlan latestPlan = null;
    private static volatile boolean stagedReady = false;

    public interface ProgressListener {
        void onProgress(String status, String currentFile, int fileIndex, int totalFiles, long bytesRead, long totalBytes);
    }

    private UpdaterEngine() {}

    public static Path getModsDir() {
        return FMLPaths.MODSDIR.get().toAbsolutePath().normalize();
    }

    public static Path getStagingDir() {
        return getModsDir().resolve(".peraupdater_staging");
    }

    public static UpdatePlan getLatestPlan() {
        return latestPlan;
    }

    public static boolean isStagedReady() {
        return stagedReady;
    }

    /**
     * Fetches manifest.json from the given URL and computes exact changes needed in mods/.
     */
    public static UpdatePlan fetchAndPlan(String manifestUrl) throws Exception {
        if (manifestUrl == null || manifestUrl.isBlank()) {
            throw new IllegalArgumentException("URL de manifest no configurada.");
        }
        String cleanUrl = manifestUrl.trim();
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(cleanUrl))
                .timeout(Duration.ofSeconds(15))
                .header("User-Agent", "PeraUpdater/1.0")
                .header("Cache-Control", "no-cache")
                .GET()
                .build();

        HttpResponse<String> resp = HTTP.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
            throw new IOException("HTTP " + resp.statusCode() + " al descargar manifest.");
        }

        UpdateManifest manifest = GSON.fromJson(resp.body(), UpdateManifest.class);
        if (manifest == null) {
            throw new IOException("El manifest JSON esta vacio o mal formado.");
        }
        if (manifest.mods == null) manifest.mods = new ArrayList<>();
        if (manifest.remove == null) manifest.remove = new ArrayList<>();

        UpdatePlan plan = computePlan(manifest, cleanUrl);
        latestPlan = plan;
        return plan;
    }

    private static UpdatePlan computePlan(UpdateManifest manifest, String sourceUrl) throws IOException {
        UpdaterConfig cfg = UpdaterConfig.get();
        Path modsDir = getModsDir();
        Files.createDirectories(modsDir);

        List<String> localJars = new ArrayList<>();
        try (var stream = Files.list(modsDir)) {
            stream.filter(Files::isRegularFile)
                    .map(p -> p.getFileName().toString())
                    .filter(UpdaterApplier::isSafeJarName)
                    .forEach(localJars::add);
        }

        UpdatePlan plan = new UpdatePlan(manifest, sourceUrl);
        Set<String> scheduledDeletes = new LinkedHashSet<>();
        Set<String> scheduledInstalls = new LinkedHashSet<>();

        for (ModEntry entry : manifest.mods) {
            if (entry == null || !UpdaterApplier.isSafeJarName(entry.file)) continue;
            if (entry.url == null || entry.url.isBlank()) continue;

            String expectedSha = entry.sha256 != null ? entry.sha256.trim().toLowerCase(Locale.ROOT) : "";
            if (cfg.requireSha256 && expectedSha.isEmpty()) {
                PeraUpdaterMod.LOGGER.warn("[PeraUpdater] Skipping {} (missing sha256 with requireSha256=true)", entry.file);
                continue;
            }

            Path localTarget = modsDir.resolve(entry.file);
            boolean existsExact = Files.exists(localTarget);
            boolean upToDate = false;

            if (existsExact) {
                if (!expectedSha.isEmpty()) {
                    String localSha = sha256(localTarget);
                    upToDate = expectedSha.equalsIgnoreCase(localSha);
                } else {
                    upToDate = true;
                }
            }

            // Find any older versions matched by "replaces" glob patterns
            List<String> matchedOld = new ArrayList<>();
            if (cfg.allowReplaceMods && entry.replaces != null) {
                for (String pattern : entry.replaces) {
                    if (pattern == null || pattern.isBlank()) continue;
                    for (String jar : localJars) {
                        if (jar.equalsIgnoreCase(entry.file)) continue;
                        if (matchesGlob(jar, pattern)) {
                            matchedOld.add(jar);
                        }
                    }
                }
            }

            if (!upToDate) {
                ChangeAction action;
                String replacedLabel = "";
                if (!matchedOld.isEmpty()) {
                    action = ChangeAction.REPLACE;
                    replacedLabel = String.join(", ", matchedOld);
                } else if (existsExact) {
                    action = ChangeAction.UPDATE;
                } else {
                    action = ChangeAction.INSTALL;
                }

                plan.changes.add(new PlannedChange(action, entry.file, replacedLabel, entry.url.trim(), expectedSha));
                scheduledInstalls.add(entry.file);
                if (existsExact) {
                    scheduledDeletes.add(entry.file);
                }
                scheduledDeletes.addAll(matchedOld);
            } else if (!matchedOld.isEmpty()) {
                // Target file is already up-to-date, but leftover duplicate old jars exist
                for (String oldJar : matchedOld) {
                    if (scheduledDeletes.add(oldJar)) {
                        plan.changes.add(new PlannedChange(ChangeAction.REMOVE, oldJar, "", "", ""));
                    }
                }
            }
        }

        // Explicit remove list
        if (cfg.allowRemoveMods) {
            for (String pattern : manifest.remove) {
                if (pattern == null || pattern.isBlank()) continue;
                for (String jar : localJars) {
                    if (scheduledInstalls.contains(jar)) continue;
                    if (matchesGlob(jar, pattern)) {
                        if (scheduledDeletes.add(jar)) {
                            plan.changes.add(new PlannedChange(ChangeAction.REMOVE, jar, "", "", ""));
                        }
                    }
                }
            }
        }

        plan.deleteFiles.addAll(scheduledDeletes);
        plan.installFiles.addAll(scheduledInstalls);
        return plan;
    }

    /**
     * Downloads all planned mods into mods/.peraupdater_staging/, verifies SHA-256,
     * writes apply-plan.txt, and arms the shutdown applier.
     */
    public static void downloadAndStage(UpdatePlan plan, ProgressListener listener) throws Exception {
        if (plan == null || !plan.hasChanges()) {
            return;
        }
        Path stagingDir = getStagingDir();
        Files.createDirectories(stagingDir);

        // Clean any leftover .part files
        try (var s = Files.list(stagingDir)) {
            s.forEach(p -> {
                try { Files.deleteIfExists(p); } catch (IOException ignored) {}
            });
        }

        int totalDownloads = plan.downloadCount();
        int done = 0;

        for (PlannedChange change : plan.changes) {
            if (!change.needsDownload()) continue;
            done++;
            if (!UpdaterApplier.isSafeJarName(change.targetFile)) {
                throw new IOException("Nombre de archivo inseguro: " + change.targetFile);
            }

            if (listener != null) {
                listener.onProgress("Descargando " + change.targetFile, change.targetFile, done, totalDownloads, 0, -1);
            }

            Path partFile = stagingDir.resolve(change.targetFile + ".part");
            Path finalStaged = stagingDir.resolve(change.targetFile);

            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(change.url))
                    .timeout(Duration.ofSeconds(60))
                    .header("User-Agent", "PeraUpdater/1.0")
                    .GET()
                    .build();

            HttpResponse<InputStream> resp = HTTP.send(req, HttpResponse.BodyHandlers.ofInputStream());
            if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
                throw new IOException("Error HTTP " + resp.statusCode() + " descargando " + change.targetFile);
            }

            long contentLen = resp.headers().firstValueAsLong("Content-Length").orElse(-1L);
            MessageDigest md = MessageDigest.getInstance("SHA-256");

            try (InputStream in = resp.body(); OutputStream out = Files.newOutputStream(partFile)) {
                byte[] buf = new byte[16384];
                long readTotal = 0;
                int n;
                while ((n = in.read(buf)) != -1) {
                    out.write(buf, 0, n);
                    md.update(buf, 0, n);
                    readTotal += n;
                    if (listener != null) {
                        listener.onProgress("Descargando " + change.targetFile, change.targetFile, done, totalDownloads, readTotal, contentLen);
                    }
                }
            }

            String actualSha = bytesToHex(md.digest());
            if (change.sha256 != null && !change.sha256.isBlank() && !change.sha256.equalsIgnoreCase(actualSha)) {
                Files.deleteIfExists(partFile);
                throw new IOException("SHA-256 invalido para " + change.targetFile + " (esperado " + change.sha256.substring(0, Math.min(8, change.sha256.length())) + ")");
            }

            Files.move(partFile, finalStaged, StandardCopyOption.REPLACE_EXISTING);
        }

        // Write simple pure-text apply plan for UpdaterApplier (zero external dependencies)
        List<String> planLines = new ArrayList<>();
        planLines.add("# PeraUpdater apply plan - version " + plan.manifest.packVersion);
        for (String del : plan.deleteFiles) {
            planLines.add("DELETE|" + del);
        }
        for (String inst : plan.installFiles) {
            planLines.add("INSTALL|" + inst);
        }
        Files.write(stagingDir.resolve("apply-plan.txt"), planLines, StandardCharsets.UTF_8);

        stagedReady = true;
        UpdaterConfig cfg = UpdaterConfig.get();
        cfg.lastAppliedVersion = plan.manifest.packVersion;
        if (plan.sourceUrl != null && !plan.sourceUrl.isBlank()) {
            cfg.manifestUrl = plan.sourceUrl;
        }
        cfg.save();

        ensureShutdownHookArmed();

        if (listener != null) {
            listener.onProgress("Descarga verificada. Lista para aplicar.", "", totalDownloads, totalDownloads, 1, 1);
        }
    }

    private static synchronized void ensureShutdownHookArmed() {
        if (shutdownHookRegistered) return;
        shutdownHookRegistered = true;
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            if (stagedReady && Files.exists(getStagingDir().resolve("apply-plan.txt"))) {
                spawnDetachedApplier();
            }
        }, "PeraUpdater-ShutdownHook"));
    }

    /**
     * Spawns the standalone Java UpdaterApplier process detached from this JVM.
     * Safe to call multiple times (only spawns once).
     */
    public static boolean spawnDetachedApplier() {
        if (!APPLIER_LAUNCHED.compareAndSet(false, true)) {
            return true;
        }
        try {
            Path stagingDir = getStagingDir();
            if (!Files.exists(stagingDir.resolve("apply-plan.txt"))) {
                APPLIER_LAUNCHED.set(false);
                return false;
            }

            // Copy our own JAR to temp so UpdaterApplier never locks mods/peraupdater*.jar
            Path selfJar = Paths.get(UpdaterApplier.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            Path tempApplierJar = Paths.get(System.getProperty("java.io.tmpdir")).resolve("peraupdater-applier.jar");
            Files.copy(selfJar, tempApplierJar, StandardCopyOption.REPLACE_EXISTING);

            String javaBin = resolveJavaExecutable();
            long pid = ProcessHandle.current().pid();

            ProcessBuilder pb = new ProcessBuilder(
                    javaBin,
                    "-Xmx64m",
                    "-cp", tempApplierJar.toAbsolutePath().toString(),
                    "com.sammwy.peraupdater.UpdaterApplier",
                    String.valueOf(pid),
                    getModsDir().toString(),
                    stagingDir.toString()
            );
            pb.redirectOutput(ProcessBuilder.Redirect.DISCARD);
            pb.redirectError(ProcessBuilder.Redirect.DISCARD);
            pb.start();

            PeraUpdaterMod.LOGGER.info("[PeraUpdater] Detached applier launched for PID {}", pid);
            return true;
        } catch (Throwable t) {
            APPLIER_LAUNCHED.set(false);
            PeraUpdaterMod.LOGGER.error("[PeraUpdater] Failed launching detached applier: {}", t.getMessage());
            return false;
        }
    }

    private static String resolveJavaExecutable() {
        Optional<String> cmd = ProcessHandle.current().info().command();
        if (cmd.isPresent() && !cmd.get().isBlank()) {
            return cmd.get();
        }
        boolean isWin = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
        Path bin = Paths.get(System.getProperty("java.home"), "bin", isWin ? "javaw.exe" : "java");
        if (Files.exists(bin)) return bin.toString();
        return isWin ? "javaw.exe" : "java";
    }

    /**
     * Admin utility: scans mods/ on the server and generates a ready-to-upload manifest.json with SHA-256 hashes.
     */
    public static int generateManifestFromMods(Path modsDir, Path outputFile, String baseUrl, String packVersion, String changelog) throws Exception {
        UpdateManifest m = new UpdateManifest();
        m.packVersion = (packVersion != null && !packVersion.isBlank()) ? packVersion : "1.0.0";
        m.changelog = (changelog != null && !changelog.isBlank()) ? changelog : "Actualizacion de mods del servidor.";
        m.mandatory = false;

        String cleanBase = (baseUrl != null ? baseUrl.trim() : "");
        if (!cleanBase.isEmpty() && !cleanBase.endsWith("/")) {
            cleanBase += "/";
        }

        try (var stream = Files.list(modsDir)) {
            List<Path> jars = stream
                    .filter(Files::isRegularFile)
                    .filter(p -> UpdaterApplier.isSafeJarName(p.getFileName().toString()))
                    .sorted(Comparator.comparing(p -> p.getFileName().toString().toLowerCase(Locale.ROOT)))
                    .toList();

            for (Path jar : jars) {
                String fileName = jar.getFileName().toString();
                if (fileName.toLowerCase(Locale.ROOT).startsWith("peraupdater")) continue;

                ModEntry entry = new ModEntry();
                entry.file = fileName;
                String baseId = extractBasePrefix(fileName);
                entry.id = baseId;
                entry.url = cleanBase + fileName;
                entry.sha256 = sha256(jar);
                entry.replaces.add(baseId + "-*.jar");
                m.mods.add(entry);
            }
        }

        Files.writeString(outputFile, GSON.toJson(m), StandardCharsets.UTF_8);
        return m.mods.size();
    }

    private static String extractBasePrefix(String jarName) {
        String noExt = jarName.substring(0, jarName.length() - 4);
        int dashDigit = -1;
        for (int i = 0; i < noExt.length() - 1; i++) {
            if (noExt.charAt(i) == '-' && Character.isDigit(noExt.charAt(i + 1))) {
                dashDigit = i;
                break;
            }
        }
        return dashDigit > 1 ? noExt.substring(0, dashDigit) : noExt;
    }

    public static String sha256(Path file) throws IOException {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            try (InputStream in = Files.newInputStream(file)) {
                byte[] buf = new byte[16384];
                int n;
                while ((n = in.read(buf)) != -1) {
                    md.update(buf, 0, n);
                }
            }
            return bytesToHex(md.digest());
        } catch (Exception e) {
            throw new IOException("SHA-256 error on " + file.getFileName(), e);
        }
    }

    private static String bytesToHex(byte[] hash) {
        StringBuilder sb = new StringBuilder(hash.length * 2);
        for (byte b : hash) {
            sb.append(Character.forDigit((b >> 4) & 0xF, 16));
            sb.append(Character.forDigit(b & 0xF, 16));
        }
        return sb.toString();
    }

    public static boolean matchesGlob(String fileName, String glob) {
        StringBuilder regex = new StringBuilder("^");
        for (int i = 0; i < glob.length(); i++) {
            char c = glob.charAt(i);
            switch (c) {
                case '*' -> regex.append(".*");
                case '?' -> regex.append('.');
                case '.', '(', ')', '+', '|', '^', '$', '@', '%', '[', ']', '{', '}', '\\' -> regex.append('\\').append(c);
                default -> regex.append(c);
            }
        }
        regex.append('$');
        return Pattern.compile(regex.toString(), Pattern.CASE_INSENSITIVE).matcher(fileName).matches();
    }
}
