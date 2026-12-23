package com.sammwy.retrocraftcinebloco.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import com.sammwy.retrocraft.client.render.ClientScreenTextures;
import com.sammwy.retrocraft.content.block.entity.ConsoleBlockEntity;
import com.sammwy.retrocraftcinebloco.client.peraos.MobileNetworksClientBridge;
import com.sammwy.retrocraftcinebloco.link.CineBlocoLinkManager;
import com.sammwy.retrocraftcinebloco.tournament.EvoTournament;
import com.sammwy.retrocraftcinebloco.tournament.TournamentRegistry;
import dev.cinebloco.block.ScreenBlockEntity;
import dev.cinebloco.client.peraos.Mola;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.client.gui.overlay.ForgeGui;

import java.util.*;

/**
 * Apple Dynamic Island HUD Overlay for Minecraft.
 * Renders an ultra-smooth floating capsule at the top of the screen with
 * physics-driven spring animations (Mola), providing real-time live activities:
 * - Active EVO Tournament matches (Turn alert, Rival name, Live dynamic ELO odds).
 * - Cellular & Voice calls (Incoming call ring, Active duration timer, Audio equalizer waves).
 * - Social network mentions, likes, and stadium broadcast toasts.
 */
public final class DynamicIslandHud {

    public enum IslandState {
        IDLE,
        MATCH_TURN,
        INCOMING_CALL,
        ACTIVE_CALL,
        NOTIFICATION
    }

    public static class IslandToast {
        public final String icon;
        public final String title;
        public final String subtitle;
        public final int color;
        public int ticksRemaining;

        public IslandToast(String icon, String title, String subtitle, int color, int durationTicks) {
            this.icon = icon;
            this.title = title;
            this.subtitle = subtitle;
            this.color = color;
            this.ticksRemaining = durationTicks;
        }
    }

    // Spring physics (Stiffness, Damping, InitialValue)
    private static final Mola widthSpring = new Mola(0.3f, 0.85f, 0f);
    private static final Mola heightSpring = new Mola(0.3f, 0.85f, 0f);
    private static final Mola pulseSpring = new Mola(0.3f, 0.85f, 1f);

    // Toast Notification Queue
    private static final Deque<IslandToast> TOAST_QUEUE = new ArrayDeque<>();
    private static IslandToast activeToast = null;

    // Palette
    private static final int BG_COLOR = 0xF208080A; // Deep obsidian capsule
    private static final int BORDER_DEFAULT = 0x33FFFFFF;
    private static final int BORDER_GOLD = 0xAAFFD60A;
    private static final int BORDER_GREEN = 0xAA30D158;
    private static final int BORDER_CYAN = 0xAA5AC8FA;

    private DynamicIslandHud() {}

    /**
     * Post a temporary notification into the Dynamic Island.
     */
    public static void toast(String icon, String title, String subtitle, int color, int durationTicks) {
        TOAST_QUEUE.add(new IslandToast(icon, title, subtitle, color, durationTicks));
    }

    public static void toast(String icon, String title, String subtitle) {
        toast(icon, title, subtitle, 0xFFFFFFFF, 100);
    }

    /**
     * Ticks the notification queue.
     */
    public static void tick() {
        if (activeToast != null) {
            activeToast.ticksRemaining--;
            if (activeToast.ticksRemaining <= 0) {
                activeToast = null;
            }
        } else if (!TOAST_QUEUE.isEmpty()) {
            activeToast = TOAST_QUEUE.poll();
        }
    }

    /**
     * Main HUD render callback registered in RegisterGuiOverlaysEvent (in-world HUD).
     */
    public static void render(ForgeGui gui, GuiGraphics g, float partialTick, int screenWidth, int screenHeight) {
        Minecraft mc = Minecraft.getInstance();
        // When a screen (e.g., PeraOS phone or inventory) is open, renderOverScreen draws on top of it instead
        if (mc.screen != null) {
            return;
        }
        renderInternal(g, partialTick, screenWidth, screenHeight, false);
    }

    /**
     * Renders the iOS top notification capsule above open screens (PeraOS phone, inventory, etc.)
     * whenever a push notification toast (AVISO, GRUPO, CHAT) is active.
     */
    public static void renderOverScreen(GuiGraphics g, float partialTick, int screenWidth, int screenHeight) {
        if (activeToast == null && widthSpring.get() < 6f) {
            return;
        }
        g.pose().pushPose();
        g.pose().translate(0.0f, 0.0f, 500.0f);
        renderInternal(g, partialTick, screenWidth, screenHeight, true);
        g.pose().popPose();
    }

    private static void renderInternal(GuiGraphics g, float partialTick, int screenWidth, int screenHeight, boolean overScreen) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.options.hideGui) {
            return;
        }

        String myName = player.getGameProfile().getName();

        // 1. Determine Current Priority State & Content
        IslandState state = IslandState.IDLE;
        String icon = "";
        String title = "";
        String subtitle = "";
        String rightBadge = "";
        int borderColor = BORDER_DEFAULT;
        float targetWidth = 0f;
        float targetHeight = 0f;

        // Check Priority 1: Incoming Phone Call (Simple VC PeraPhone or MobileNetworks)
        com.sammwy.retrocraftcinebloco.client.call.CallClientManager callMgr =
                com.sammwy.retrocraftcinebloco.client.call.CallClientManager.get();
        if (!overScreen && (callMgr.isIncoming() || MobileNetworksClientBridge.isIncoming())) {
            state = IslandState.INCOMING_CALL;
            if (callMgr.isIncoming() && callMgr.getView() != null) {
                boolean vid = callMgr.getView().videoCall();
                icon = vid ? "VIDEO" : "TEL";
                title = callMgr.getView().initiatorName();
                subtitle = vid ? "Videollamada · Abre PeraPhone" : "Llamada · Abre PeraPhone";
            } else {
                icon = "TEL";
                title = "Llamada Entrante";
                subtitle = "PeraPhone Celular";
            }
            borderColor = BORDER_GREEN;
            targetWidth = 205f;
            targetHeight = 28f;
        }
        // Check Priority 2: Active / Outgoing Phone Call
        else if (!overScreen && (callMgr.isInActiveCall() || callMgr.isOutgoing() || MobileNetworksClientBridge.isActive())) {
            state = IslandState.ACTIVE_CALL;
            if (callMgr.isInActiveCall() || callMgr.isOutgoing()) {
                boolean vid = callMgr.isLocalVideoEnabled() || (callMgr.getView() != null && callMgr.getView().anyVideoActive());
                icon = callMgr.getRecorder().isRecording() ? "REC" : (vid ? "VIDEO" : "VOZ");
                title = callMgr.getView() != null ? callMgr.getView().getDisplayName(callMgr.getSelfId()) : "En Llamada";
                subtitle = callMgr.getFormattedTimer();
            } else {
                icon = "VOZ";
                title = "En Llamada";
                subtitle = MobileNetworksClientBridge.getTimer();
            }
            rightBadge = "00:00"; // Dynamic equalizer will render on the right
            borderColor = callMgr.getRecorder().isRecording() ? 0xAAFF3B30 : BORDER_GREEN;
            targetWidth = 175f;
            targetHeight = 26f;
        }
        // Check Priority 3: Toast Notification (iOS Top Push Banner: AVISO, GRUPO, CHAT, SHOP)
        else if (activeToast != null) {
            state = IslandState.NOTIFICATION;
            icon = activeToast.icon;
            title = activeToast.title;
            subtitle = activeToast.subtitle;
            borderColor = (activeToast.color != 0) ? (activeToast.color & 0x00FFFFFF | 0xAA000000) : BORDER_CYAN;

            Font font = mc.font;
            int iconW = icon.isEmpty() ? 0 : (font.width(icon) + (font.width(icon) > 12 ? 18 : 10));
            int textW = Math.max(font.width(title), subtitle.isEmpty() ? 0 : font.width(subtitle));
            float neededW = iconW + textW + 54f;
            targetWidth = Math.max(185f, Math.min(screenWidth - 20, neededW));
            targetHeight = subtitle.isEmpty() ? 24f : 30f;
        }
        // Check Priority 4: Active EVO Tournament Live Combat (ONLY when in-game AND an arcade console is actively in match)
        else if (!overScreen && mc.screen == null) {
            EvoTournament activeTournament = findMyActiveClientTournament(myName);
            CineBlocoLinkManager.ScreenLinkConfig activeMatchCfg = findMyActiveMatch(myName);

            if (activeTournament != null) {
                state = IslandState.MATCH_TURN;
                icon = "⚡";
                title = "¡EN COMBATE!";
                String rival = activeTournament.getRival(myName);
                if (rival.isEmpty()) rival = "Rival";
                subtitle = "vs " + rival + " (" + activeTournament.game + ")";
                double myOdds = activeTournament.getOdds(myName);
                rightBadge = String.format(Locale.ROOT, "%.2fx", myOdds);
                borderColor = BORDER_GOLD;
                targetWidth = 210f;
                targetHeight = 26f;
            } else if (activeMatchCfg != null) {
                state = IslandState.MATCH_TURN;
                icon = "⚡";
                title = "¡EN COMBATE!";
                boolean amP1 = myName.equalsIgnoreCase(activeMatchCfg.matchP1);
                String rival = amP1 ? activeMatchCfg.matchP2 : activeMatchCfg.matchP1;
                if (rival.isEmpty()) rival = "Rival";
                subtitle = "vs " + rival;
                double myOdds = amP1 ? activeMatchCfg.p1Odds : activeMatchCfg.p2Odds;
                rightBadge = String.format(Locale.ROOT, "%.2fx", myOdds);
                borderColor = BORDER_GOLD;
                targetWidth = 210f;
                targetHeight = 26f;
            }
        }

        // 2. Animate capsule dimensions via Mola spring physics
        widthSpring.alvo(targetWidth);
        heightSpring.alvo(targetHeight);

        float currentW = widthSpring.get();
        float currentH = heightSpring.get();

        if (currentW < 6f || currentH < 6f) {
            return; // Fully collapsed / hidden
        }

        int w = Math.round(currentW);
        int h = Math.round(currentH);
        int x = (screenWidth - w) / 2;
        int y = 6;

        // 3. Render Rounded Capsule Body
        drawCapsule(g, x, y, w, h, BG_COLOR, borderColor);

        // 4. Render Internal Components when expanded enough
        if (w >= 40 && h >= 16) {
            Font font = mc.font;
            int cy = y + (h - 8) / 2;

            // Left Icon with animated pulse if ringing / turn
            long time = System.currentTimeMillis();
            if (state == IslandState.INCOMING_CALL || state == IslandState.MATCH_TURN) {
                float pulse = (float) Math.sin(time / 150.0);
                if (pulse > 0.4f && state == IslandState.MATCH_TURN) {
                    borderColor = 0xFFFFFFFF;
                }
            }

            int textLeft = x + 12;
            if (!icon.isEmpty()) {
                int iconTextW = font.width(icon);
                if (iconTextW > 12) {
                    // Render iOS colored mini-pill badge for text tags like "AVISO", "GRUPO", "CHAT"
                    int badgeW = iconTextW + 10;
                    int badgeH = 14;
                    int badgeY = y + (h - badgeH) / 2;
                    int accentRgb = (activeToast != null && activeToast.color != 0) ? (activeToast.color & 0x00FFFFFF) : 0x38BDF8;
                    int pillBg = (0x38 << 24) | accentRgb;
                    int pillTxt = (0xFF << 24) | accentRgb;
                    g.fill(textLeft, badgeY, textLeft + badgeW, badgeY + badgeH, pillBg);
                    g.fill(textLeft, badgeY, textLeft + badgeW, badgeY + 1, (0x88 << 24) | accentRgb);
                    g.drawString(font, icon, textLeft + 5, badgeY + 3, pillTxt, false);
                    textLeft += badgeW + 8;
                } else {
                    g.drawString(font, icon, textLeft, cy, 0xFFFFFFFF, false);
                    textLeft += iconTextW + 6;
                }
            }

            // Title and Subtitle with Scissor protection & strict truncation
            if (w >= 50) {
                int rightCapPadding = (h / 2) + 12;
                int availableTextW = Math.max(10, x + w - textLeft - rightCapPadding);
                if (!rightBadge.isEmpty() || state == IslandState.ACTIVE_CALL) {
                    availableTextW -= 36;
                }

                // Strictly keep text within safe interior capsule bounds
                g.enableScissor(x + (h / 4), y + 1, x + w - rightCapPadding, y + h - 1);
                if (h >= 24 && !subtitle.isEmpty()) {
                    // Two-line layout (iOS Compact Live Activity style)
                    String displayTitle = font.plainSubstrByWidth(title, availableTextW);
                    String displaySub = font.plainSubstrByWidth(subtitle, availableTextW);
                    g.drawString(font, displayTitle, textLeft, y + 4, 0xFFFFFFFF, false);
                    g.drawString(font, displaySub, textLeft, y + 15, 0xFFAAAAAA, false);
                } else {
                    // Single-line compact layout
                    String full = subtitle.isEmpty() ? title : (title + " §7" + subtitle);
                    String displayFull = font.plainSubstrByWidth(full, availableTextW);
                    g.drawString(font, displayFull, textLeft, cy, 0xFFFFFFFF, false);
                }
                g.disableScissor();
            }

            // Right Accent: Audio Wave Equalizer or Dynamic Odds Pill
            int rightX = x + w - 12;
            if (state == IslandState.ACTIVE_CALL) {
                // Mini 3-bar animated equalizer
                drawMiniEqualizer(g, rightX - 16, y + (h - 10) / 2, time);
            } else if (!rightBadge.isEmpty() && w >= 130) {
                // Dynamic Odds / Score badge
                int badgeW = font.width(rightBadge) + 6;
                int badgeX = rightX - badgeW;
                int badgeY = y + (h - 12) / 2;
                g.fill(badgeX, badgeY, badgeX + badgeW, badgeY + 12, 0x44FFD60A);
                g.drawString(font, rightBadge, badgeX + 3, badgeY + 2, 0xFFFFD60A, false);
            }
        }
    }

    private static EvoTournament findMyActiveClientTournament(String playerName) {
        if (playerName == null || playerName.isEmpty()) return null;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return null;
        for (EvoTournament t : TournamentRegistry.getClientTournaments()) {
            if (t.status == EvoTournament.Status.IN_PROGRESS && t.isMyTurn(playerName)) {
                if (t.linkedScreenPos != null && mc.player.blockPosition().distSqr(t.linkedScreenPos) <= 8 * 8) {
                    CineBlocoLinkManager.ScreenLinkConfig cfg = CineBlocoLinkManager.getClientCache().get(t.linkedScreenPos);
                    if (cfg != null && cfg.stageLocked && !cfg.matchP1.isEmpty() && !cfg.matchP2.isEmpty()) {
                        BlockEntity be = mc.level.getBlockEntity(t.linkedScreenPos);
                        if (be instanceof ScreenBlockEntity screenBe) {
                            ConsoleBlockEntity arcade = CineBlocoLinkManager.resolveBroadcastConsole(mc.level, screenBe);
                            if (arcade != null && arcade.getInstanceId() != null && ClientScreenTextures.getTexture(arcade.getInstanceId()) != null) {
                                return t;
                            }
                        }
                    }
                }
            }
        }
        return null;
    }

    /**
     * Checks all known CineBloco screens to find if the player is in an active match turn.
     * Only returns a valid match config if BOTH players are registered AND an arcade console
     * is actively running a live game session.
     */
    private static CineBlocoLinkManager.ScreenLinkConfig findMyActiveMatch(String myName) {
        if (myName == null || myName.isEmpty()) return null;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return null;
        for (Map.Entry<BlockPos, CineBlocoLinkManager.ScreenLinkConfig> entry : CineBlocoLinkManager.getClientCache().entrySet()) {
            CineBlocoLinkManager.ScreenLinkConfig cfg = entry.getValue();
            if (cfg != null && cfg.stageLocked && (!cfg.matchP1.isEmpty() && !cfg.matchP2.isEmpty())) {
                if (myName.equalsIgnoreCase(cfg.matchP1) || myName.equalsIgnoreCase(cfg.matchP2)) {
                    if (cfg.tournamentRound != null &&
                        !cfg.tournamentRound.isEmpty() &&
                        !cfg.tournamentRound.equalsIgnoreCase("FINALIZADO") &&
                        !cfg.tournamentRound.equalsIgnoreCase("INSCRIPCIONES ABIERTAS") &&
                        !cfg.tournamentRound.startsWith("🏆")) {
                        BlockPos pos = entry.getKey();
                        if (pos != null && mc.player.blockPosition().distSqr(pos) <= 8 * 8) {
                            BlockEntity be = mc.level.getBlockEntity(pos);
                            if (be instanceof ScreenBlockEntity screenBe) {
                                ConsoleBlockEntity arcade = CineBlocoLinkManager.resolveBroadcastConsole(mc.level, screenBe);
                                if (arcade != null && arcade.getInstanceId() != null) {
                                    if (ClientScreenTextures.getTexture(arcade.getInstanceId()) != null) {
                                        return cfg;
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        return null;
    }

    /**
     * Draws a mathematically antialiased capsule (pill) with rounded caps and borders.
     */
    private static void drawCapsule(GuiGraphics g, int x, int y, int w, int h, int bg, int border) {
        int r = h / 2;
        if (r <= 0) return;

        // Center rectangle body
        g.fill(x + r, y, x + w - r, y + h, bg);

        // Circular rounded caps (left & right)
        for (int dy = 0; dy < h; dy++) {
            float distFromCenter = Math.abs(dy - r + 0.5f);
            int dx = (int) Math.round(Math.sqrt(Math.max(0, r * r - distFromCenter * distFromCenter)));
            g.fill(x + r - dx, y + dy, x + r, y + dy + 1, bg);
            g.fill(x + w - r, y + dy, x + w - r + dx, y + dy + 1, bg);
        }

        // Top & Bottom Border lines
        g.fill(x + r, y, x + w - r, y + 1, border);
        g.fill(x + r, y + h - 1, x + w - r, y + h, border);

        // Rounded End Cap Outline
        for (int dy = 0; dy < h; dy++) {
            float distFromCenter = Math.abs(dy - r + 0.5f);
            int dx = (int) Math.round(Math.sqrt(Math.max(0, r * r - distFromCenter * distFromCenter)));
            if (dx > 0) {
                g.fill(x + r - dx, y + dy, x + r - dx + 1, y + dy + 1, border);
                g.fill(x + w - r + dx - 1, y + dy, x + w - r + dx, y + dy + 1, border);
            }
        }
    }

    /**
     * Draws a live animated 3-bar green audio waveform.
     */
    private static void drawMiniEqualizer(GuiGraphics g, int x, int y, long time) {
        int color = 0xFF30D158;
        int barW = 2;
        int gap = 2;

        float h1 = (float) (Math.sin(time / 110.0) * 3.5 + 4.5);
        float h2 = (float) (Math.cos(time / 130.0) * 4.0 + 5.0);
        float h3 = (float) (Math.sin(time / 90.0) * 3.0 + 4.0);

        int maxH = 10;
        int y1 = y + maxH - Math.round(h1);
        int y2 = y + maxH - Math.round(h2);
        int y3 = y + maxH - Math.round(h3);

        g.fill(x, y1, x + barW, y + maxH, color);
        g.fill(x + barW + gap, y2, x + barW * 2 + gap, y + maxH, color);
        g.fill(x + (barW + gap) * 2, y3, x + barW * 3 + gap * 2, y + maxH, color);
    }
}

