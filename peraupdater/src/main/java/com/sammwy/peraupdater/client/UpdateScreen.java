package com.sammwy.peraupdater.client;

import com.sammwy.peraupdater.UpdaterConfig;
import com.sammwy.peraupdater.UpdaterEngine;
import com.sammwy.peraupdater.UpdaterModels.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Clean Obsidian Institutional UI for reviewing, downloading, verifying (SHA-256),
 * and applying mod updates & replacements safely on Windows/Linux/macOS.
 * Zero emojis, zero vanilla Minecraft chrome.
 */
public class UpdateScreen extends Screen {

    private static final int BG_BACKDROP = 0xCC06080C;
    private static final int BG_CARD = 0xFF0E121A;
    private static final int BG_INSET = 0xFF090C12;
    private static final int BG_ROW = 0xFF131926;
    private static final int BORDER = 0xFF222B3C;
    private static final int BORDER_ACTIVE = 0xFF334155;

    private static final int TXT_PRIMARY = 0xFFF8FAFC;
    private static final int TXT_SECONDARY = 0xFF94A3B8;
    private static final int TXT_MUTED = 0xFF64748B;

    private static final int GREEN = 0xFF22C55E;
    private static final int BLUE = 0xFF38BDF8;
    private static final int AMBER = 0xFFF59E0B;
    private static final int RED = 0xFFEF4444;

    private final Screen parent;
    private volatile UpdatePlan plan;
    private volatile boolean checking = false;
    private volatile boolean downloading = false;
    private volatile boolean stagedDone = false;
    private volatile String statusText = "Listo para verificar actualizaciones.";
    private volatile String errorText = "";
    private volatile String currentFile = "";
    private volatile int fileIndex = 0;
    private volatile int totalFiles = 0;
    private volatile long bytesRead = 0;
    private volatile long totalBytes = -1;

    private int scrollOffset = 0;
    private final List<ClickZone> clickZones = new ArrayList<>();

    private record ClickZone(int x, int y, int w, int h, Runnable action) {}

    public UpdateScreen(Screen parent, UpdatePlan initialPlan) {
        super(Component.literal("PeraUpdater"));
        this.parent = parent;
        this.plan = initialPlan;
        this.stagedDone = UpdaterEngine.isStagedReady();
        if (this.plan == null) {
            triggerCheck();
        } else if (this.plan.hasChanges()) {
            this.statusText = this.plan.changes.size() + " cambios detectados (v" + this.plan.manifest.packVersion + ").";
        } else {
            this.statusText = "Todos tus mods estan actualizados (v" + this.plan.manifest.packVersion + ").";
        }
    }

    private void triggerCheck() {
        if (checking || downloading) return;
        String url = UpdaterConfig.get().manifestUrl;
        if (url == null || url.isBlank()) {
            errorText = "No hay URL configurada en config/peraupdater.json ni recibida del servidor.";
            statusText = "Esperando configuracion.";
            return;
        }
        checking = true;
        errorText = "";
        statusText = "Consultando servidor de actualizaciones...";
        Thread t = new Thread(() -> {
            try {
                UpdatePlan fetched = UpdaterEngine.fetchAndPlan(url);
                this.plan = fetched;
                if (fetched.hasChanges()) {
                    this.statusText = fetched.changes.size() + " cambios pendientes para v" + fetched.manifest.packVersion + ".";
                } else {
                    this.statusText = "Tus mods ya estan al dia (v" + fetched.manifest.packVersion + ").";
                }
            } catch (Exception e) {
                this.errorText = "Error: " + e.getMessage();
                this.statusText = "No se pudo consultar el manifest.";
            } finally {
                this.checking = false;
            }
        }, "PeraUpdater-Check");
        t.setDaemon(true);
        t.start();
    }

    private void triggerDownload() {
        UpdatePlan activePlan = this.plan;
        if (activePlan == null || !activePlan.hasChanges() || downloading || checking) return;
        downloading = true;
        errorText = "";
        statusText = "Preparando descarga segura...";

        Thread t = new Thread(() -> {
            try {
                UpdaterEngine.downloadAndStage(activePlan, (st, file, idx, tot, read, total) -> {
                    this.statusText = st;
                    this.currentFile = file;
                    this.fileIndex = idx;
                    this.totalFiles = tot;
                    this.bytesRead = read;
                    this.totalBytes = total;
                });
                this.stagedDone = true;
                this.statusText = "Descarga verificada (SHA-256 OK). Cierra el juego para aplicar.";
            } catch (Exception e) {
                this.errorText = e.getMessage();
                this.statusText = "Descarga cancelada. Tus mods actuales no fueron modificados.";
            } finally {
                this.downloading = false;
            }
        }, "PeraUpdater-Download");
        t.setDaemon(true);
        t.start();
    }

    private void triggerApplyAndExit() {
        boolean launched = UpdaterEngine.spawnDetachedApplier();
        if (launched) {
            this.statusText = "Cerrando Minecraft para reemplazar los mods...";
            Minecraft.getInstance().stop();
        } else {
            this.errorText = "No se pudo iniciar el aplicador. Revisa mods/.peraupdater_staging.";
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        clickZones.clear();

        // Backdrop
        g.fill(0, 0, this.width, this.height, BG_BACKDROP);

        int cardW = Math.min(390, this.width - 28);
        int cardH = Math.min(265, this.height - 28);
        int cx = (this.width - cardW) / 2;
        int cy = (this.height - cardH) / 2;

        // Card container
        fillBordered(g, cx, cy, cardW, cardH, BG_CARD, BORDER);

        // Top Header bar
        g.fill(cx + 1, cy + 1, cx + cardW - 1, cy + 32, 0xFF121824);
        g.fill(cx + 1, cy + 32, cx + cardW - 1, cy + 33, BORDER);

        // Brand mark (vector bars, zero emojis)
        fillBordered(g, cx + 12, cy + 8, 16, 16, 0xFF0E2230, 0x6638BDF8);
        g.fill(cx + 18, cy + 11, cx + 22, cy + 17, BLUE);
        g.fill(cx + 16, cy + 17, cx + 24, cy + 19, BLUE);
        g.fill(cx + 19, cy + 19, cx + 21, cy + 21, BLUE);

        g.drawString(this.font, "PeraUpdater", cx + 34, cy + 8, TXT_PRIMARY, false);
        String verSub = plan != null
                ? "Pack v" + plan.manifest.packVersion + "  |  Local v" + UpdaterConfig.get().lastAppliedVersion
                : "Gestor Automatico de Mods";
        g.drawString(this.font, verSub, cx + 34, cy + 19, TXT_MUTED, false);

        // Top-right status pill
        String pillTxt;
        int pillCol;
        if (stagedDone) {
            pillTxt = "LISTO PARA APLICAR";
            pillCol = GREEN;
        } else if (downloading) {
            pillTxt = "DESCARGANDO";
            pillCol = BLUE;
        } else if (checking) {
            pillTxt = "VERIFICANDO";
            pillCol = AMBER;
        } else if (plan != null && plan.hasChanges()) {
            pillTxt = "UPDATE DISPONIBLE";
            pillCol = AMBER;
        } else {
            pillTxt = "AL DIA";
            pillCol = GREEN;
        }
        int pillW = this.font.width(pillTxt) + 12;
        int pillX = cx + cardW - pillW - 12;
        fillBordered(g, pillX, cy + 10, pillW, 13, withAlpha(pillCol, 0x26), withAlpha(pillCol, 0x88));
        g.drawString(this.font, pillTxt, pillX + 6, cy + 13, pillCol, false);

        int curY = cy + 40;

        // Changelog strip
        if (plan != null && plan.manifest.changelog != null && !plan.manifest.changelog.isBlank()) {
            fillBordered(g, cx + 12, curY, cardW - 24, 24, BG_INSET, BORDER);
            g.drawString(this.font, "NOTAS:", cx + 18, curY + 4, BLUE, false);
            String clipped = this.font.plainSubstrByWidth(plan.manifest.changelog, cardW - 40);
            g.drawString(this.font, clipped, cx + 18, curY + 13, TXT_SECONDARY, false);
            curY += 30;
        }

        // Changes list box
        int listH = cardH - (curY - cy) - 72;
        fillBordered(g, cx + 12, curY, cardW - 24, listH, BG_INSET, BORDER);

        List<PlannedChange> changes = plan != null ? plan.changes : List.of();
        if (changes.isEmpty()) {
            String msg = checking ? "Buscando actualizaciones..."
                    : (!errorText.isEmpty() ? "No se pudo cargar la lista de cambios." : "No hay mods pendientes por instalar o reemplazar.");
            int mw = this.font.width(msg);
            g.drawString(this.font, msg, cx + (cardW - mw) / 2, curY + listH / 2 - 4, TXT_SECONDARY, false);
        } else {
            int rowH = 22;
            int maxScroll = Math.max(0, changes.size() * rowH - (listH - 8));
            scrollOffset = Math.max(0, Math.min(maxScroll, scrollOffset));

            g.enableScissor(cx + 13, curY + 2, cx + cardW - 13, curY + listH - 2);
            int ry = curY + 4 - scrollOffset;
            for (PlannedChange ch : changes) {
                if (ry + rowH >= curY && ry <= curY + listH) {
                    g.fill(cx + 16, ry, cx + cardW - 16, ry + rowH - 3, BG_ROW);

                    String tag = ch.action.label;
                    int tagW = this.font.width(tag) + 8;
                    g.fill(cx + 20, ry + 4, cx + 20 + tagW, ry + 15, withAlpha(ch.action.color, 0x2B));
                    g.drawString(this.font, tag, cx + 24, ry + 6, ch.action.color, false);

                    String desc = ch.targetFile;
                    if (ch.action == ChangeAction.REPLACE && !ch.replacedFile.isBlank()) {
                        desc = ch.targetFile + "  (reemplaza " + ch.replacedFile + ")";
                    }
                    String fitDesc = this.font.plainSubstrByWidth(desc, cardW - 50 - tagW);
                    g.drawString(this.font, fitDesc, cx + 26 + tagW, ry + 6, TXT_PRIMARY, false);
                }
                ry += rowH;
            }
            g.disableScissor();
        }

        // Progress & Status Footer
        int progY = cy + cardH - 64;
        String displayStatus = !errorText.isEmpty() ? errorText : statusText;
        int statusCol = !errorText.isEmpty() ? RED : (stagedDone ? GREEN : TXT_SECONDARY);
        int statusMaxW = cardW - 24 - (downloading ? 105 : 0);
        g.drawString(this.font, this.font.plainSubstrByWidth(displayStatus, Math.max(40, statusMaxW)), cx + 12, progY, statusCol, false);

        // Progress Bar
        int barY = progY + 13;
        int barW = cardW - 24;
        g.fill(cx + 12, barY, cx + 12 + barW, barY + 7, 0xFF1A2233);
        float progress = 0f;
        if (stagedDone) {
            progress = 1.0f;
        } else if (downloading && totalFiles > 0) {
            float fileFrac = (totalBytes > 0) ? Math.min(1f, (float) bytesRead / (float) totalBytes) : 0.35f;
            progress = ((fileIndex - 1) + fileFrac) / (float) totalFiles;
        }
        int fillW = Math.round(barW * Math.max(0f, Math.min(1f, progress)));
        if (fillW > 0) {
            g.fill(cx + 12, barY, cx + 12 + fillW, barY + 7, stagedDone ? GREEN : BLUE);
        }

        if (downloading && totalFiles > 0) {
            String mbStr = totalBytes > 0
                    ? String.format(Locale.ROOT, "%d/%d  (%.1f / %.1f MB)", fileIndex, totalFiles, bytesRead / 1048576.0, totalBytes / 1048576.0)
                    : String.format(Locale.ROOT, "%d/%d  (%.1f MB)", fileIndex, totalFiles, bytesRead / 1048576.0);
            int mw = this.font.width(mbStr);
            g.drawString(this.font, mbStr, cx + cardW - 12 - mw, progY, BLUE, false);
        }

        // Bottom Action Buttons
        int btnY = cy + cardH - 34;
        int btnH = 22;

        // Primary Action Button
        int primW = 164;
        int primX = cx + cardW - 12 - primW;
        if (stagedDone) {
            drawButton(g, primX, btnY, primW, btnH, "Aplicar y Cerrar Juego", GREEN, 0xFF04140A, true, mouseX, mouseY, this::triggerApplyAndExit);
        } else if (plan != null && plan.hasChanges() && !downloading) {
            drawButton(g, primX, btnY, primW, btnH, "Descargar Update (" + plan.changes.size() + ")", GREEN, 0xFF04140A, true, mouseX, mouseY, this::triggerDownload);
        } else if (downloading) {
            drawButton(g, primX, btnY, primW, btnH, "Descargando...", 0xFF1A2233, TXT_MUTED, false, mouseX, mouseY, null);
        } else {
            drawButton(g, primX, btnY, primW, btnH, "Verificar Ahora", BLUE, 0xFF04141F, !checking, mouseX, mouseY, this::triggerCheck);
        }

        // Secondary Close / Later Button
        boolean mandatory = plan != null && plan.manifest.mandatory && plan.hasChanges() && !stagedDone;
        int secW = 104;
        int secX = cx + 12;
        String closeLbl = mandatory ? "Salir del Juego" : (stagedDone ? "Aplicar al Cerrar" : "Cerrar");
        drawButton(g, secX, btnY, secW, btnH, closeLbl, 0xFF1A2233, TXT_PRIMARY, !downloading, mouseX, mouseY, () -> {
            if (mandatory) {
                Minecraft.getInstance().stop();
            } else {
                this.onClose();
            }
        });
    }

    private void drawButton(GuiGraphics g, int x, int y, int w, int h, String label, int bg, int txtCol,
                            boolean enabled, int mx, int my, Runnable action) {
        boolean hover = enabled && mx >= x && mx < x + w && my >= y && my < y + h;
        int fill = hover ? brighten(bg) : bg;
        fillBordered(g, x, y, w, h, fill, enabled ? BORDER_ACTIVE : BORDER);
        int tw = this.font.width(label);
        g.drawString(this.font, label, x + (w - tw) / 2, y + (h - 8) / 2, txtCol, false);
        if (enabled && action != null) {
            clickZones.add(new ClickZone(x, y, w, h, action));
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            for (ClickZone z : clickZones) {
                if (mouseX >= z.x && mouseX < z.x + z.w && mouseY >= z.y && mouseY < z.y + z.h) {
                    z.action.run();
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        scrollOffset -= (int) (delta * 18);
        return true;
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }

    private static void fillBordered(GuiGraphics g, int x, int y, int w, int h, int fill, int border) {
        g.fill(x, y, x + w, y + h, fill);
        g.fill(x, y, x + w, y + 1, border);
        g.fill(x, y + h - 1, x + w, y + h, border);
        g.fill(x, y, x + 1, y + h, border);
        g.fill(x + w - 1, y, x + w, y + h, border);
    }

    private static int withAlpha(int col, int alpha) {
        return ((alpha & 0xFF) << 24) | (col & 0x00FFFFFF);
    }

    private static int brighten(int argb) {
        int a = (argb >>> 24) & 0xFF;
        int r = Math.min(255, ((argb >>> 16) & 0xFF) + 18);
        int g = Math.min(255, ((argb >>> 8) & 0xFF) + 18);
        int b = Math.min(255, (argb & 0xFF) + 18);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
}
