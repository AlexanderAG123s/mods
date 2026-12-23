package com.sammwy.peraupdater;

import java.util.ArrayList;
import java.util.List;

/**
 * Data models for PeraUpdater remote manifests and local replacement plans.
 */
public final class UpdaterModels {

    private UpdaterModels() {}

    public static class UpdateManifest {
        public String packVersion = "1.0.0";
        public String changelog = "";
        public boolean mandatory = false;
        public List<ModEntry> mods = new ArrayList<>();
        public List<String> remove = new ArrayList<>();
    }

    public static class ModEntry {
        public String id = "";
        public String file = "";
        public String url = "";
        public String sha256 = "";
        public List<String> replaces = new ArrayList<>();
    }

    public enum ChangeAction {
        INSTALL("NUEVO", 0xFF22C55E),
        UPDATE("ACTUALIZAR", 0xFF38BDF8),
        REPLACE("REEMPLAZAR", 0xFFF59E0B),
        REMOVE("ELIMINAR", 0xFFEF4444);

        public final String label;
        public final int color;

        ChangeAction(String label, int color) {
            this.label = label;
            this.color = color;
        }
    }

    public static class PlannedChange {
        public final ChangeAction action;
        public final String targetFile;
        public final String replacedFile;
        public final String url;
        public final String sha256;

        public PlannedChange(ChangeAction action, String targetFile, String replacedFile, String url, String sha256) {
            this.action = action;
            this.targetFile = targetFile != null ? targetFile : "";
            this.replacedFile = replacedFile != null ? replacedFile : "";
            this.url = url != null ? url : "";
            this.sha256 = sha256 != null ? sha256 : "";
        }

        public boolean needsDownload() {
            return action != ChangeAction.REMOVE && !url.isBlank();
        }
    }

    public static class UpdatePlan {
        public final UpdateManifest manifest;
        public final String sourceUrl;
        public final List<PlannedChange> changes = new ArrayList<>();
        public final List<String> deleteFiles = new ArrayList<>();
        public final List<String> installFiles = new ArrayList<>();

        public UpdatePlan(UpdateManifest manifest, String sourceUrl) {
            this.manifest = manifest;
            this.sourceUrl = sourceUrl != null ? sourceUrl : "";
        }

        public boolean hasChanges() {
            return !changes.isEmpty();
        }

        public int downloadCount() {
            int n = 0;
            for (PlannedChange c : changes) {
                if (c.needsDownload()) n++;
            }
            return n;
        }
    }
}
