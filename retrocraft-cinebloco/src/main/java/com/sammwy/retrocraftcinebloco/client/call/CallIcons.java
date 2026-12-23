package com.sammwy.retrocraftcinebloco.client.call;

import dev.cinebloco.client.peraos.Tela;

/**
 * Crisp pixel-clean vector icon renderer for the PeraPhone iOS Call & Video Call interfaces.
 * Draws faithful thin-outline icons matching both reference screenshots without relying on
 * unsupported Unicode emojis in Minecraft's default font.
 */
public final class CallIcons {

    private CallIcons() {}

    /**
     * Smooth vertical multi-stop gradient (used for the Image 2 iOS purple-to-black incoming screen
     * and Image 1 dark charcoal gradient).
     */
    public static void drawVerticalGradient(Tela t, int x, int y, int w, int h, int topColor, int midColor, int bottomColor, float midPos) {
        if (h <= 0 || w <= 0) return;
        int midY = Math.max(1, Math.min(h - 1, Math.round(h * midPos)));
        for (int row = 0; row < h; row++) {
            int col;
            if (row < midY) {
                col = Tela.mistura(topColor, midColor, (float) row / (float) midY);
            } else {
                col = Tela.mistura(midColor, bottomColor, (float) (row - midY) / (float) Math.max(1, h - midY));
            }
            t.ret(x, y + row, w, 1, col);
        }
    }

    /**
     * Subtle large user silhouette watermark (seen behind the top header in Image 1 Right).
     */
    public static void drawUserSilhouette(Tela t, int cx, int cy, int radius, int color) {
        int headR = Math.max(4, (int) (radius * 0.42f));
        int headY = cy - (int) (radius * 0.35f);
        t.arred(cx - headR, headY - headR, headR * 2, headR * 2, headR, color);

        int bodyW = (int) (radius * 1.55f);
        int bodyH = (int) (radius * 0.95f);
        t.arred(cx - bodyW / 2, headY + headR + 2, bodyW, bodyH, bodyW / 2, color);
    }

    /**
     * Microphone outline icon (with diagonal slash when muted, matching Image 1 "Mute").
     */
    public static void drawMicIcon(Tela t, int cx, int cy, int col, boolean slashed) {
        // Capsule body
        t.contorno(cx - 3, cy - 6, 6, 8, 3, col);
        // U-stand
        t.ret(cx - 5, cy - 1, 1, 3, col);
        t.ret(cx + 4, cy - 1, 1, 3, col);
        t.ret(cx - 4, cy + 2, 8, 1, col);
        // Stem & base
        t.ret(cx, cy + 3, 1, 3, col);
        t.ret(cx - 3, cy + 6, 7, 1, col);

        if (slashed) {
            drawDiagLine(t, cx - 6, cy + 5, cx + 6, cy - 6, col);
        }
    }

    /**
     * 3x3 hollow-dot keypad grid icon (matching Image 1 "Keypad").
     */
    public static void drawKeypadIcon(Tela t, int cx, int cy, int col) {
        int step = 4;
        for (int r = -1; r <= 1; r++) {
            for (int c = -1; c <= 1; c++) {
                int dx = cx + c * step - 1;
                int dy = cy + r * step - 1;
                t.arred(dx, dy, 3, 3, 1, col);
            }
        }
    }

    /**
     * Speaker cone with sound wave arcs (matching Image 1 "Speaker").
     */
    public static void drawSpeakerIcon(Tela t, int cx, int cy, int col, boolean activeWaves) {
        // Speaker body left box
        t.contorno(cx - 7, cy - 3, 4, 6, 1, col);
        // Flare cone
        t.ret(cx - 3, cy - 4, 1, 8, col);
        t.ret(cx - 2, cy - 5, 1, 10, col);
        t.ret(cx - 1, cy - 6, 1, 12, col);
        // Sound waves
        t.ret(cx + 2, cy - 2, 1, 4, col);
        t.ret(cx + 4, cy - 4, 1, 8, activeWaves ? col : (col & 0x00FFFFFF | 0xAA000000));
        t.ret(cx + 6, cy - 5, 1, 10, activeWaves ? col : (col & 0x00FFFFFF | 0x77000000));
    }

    /**
     * Camcorder / Video camera outline icon (matching Image 1 "Video call").
     */
    public static void drawVideoCameraIcon(Tela t, int cx, int cy, int col, boolean filled, boolean slashed) {
        if (filled) {
            t.arred(cx - 7, cy - 4, 10, 8, 2, col);
        } else {
            t.contorno(cx - 7, cy - 4, 10, 8, 2, col);
        }
        // Right lens trapezoid
        t.ret(cx + 3, cy - 2, 1, 4, col);
        t.ret(cx + 4, cy - 3, 1, 6, col);
        t.ret(cx + 5, cy - 4, 2, 8, col);

        if (slashed) {
            drawDiagLine(t, cx - 7, cy + 5, cx + 7, cy - 5, col);
        }
    }

    /**
     * Two overlapping people outline icon (matching Image 1 "Add call").
     */
    public static void drawAddCallIcon(Tela t, int cx, int cy, int col) {
        // Main person (left)
        t.contorno(cx - 5, cy - 6, 5, 5, 2, col);
        t.contorno(cx - 7, cy, 9, 6, 3, col);
        // Secondary person (right)
        t.contorno(cx + 1, cy - 5, 4, 4, 2, col);
        t.ret(cx + 3, cy + 1, 4, 1, col);
        t.ret(cx + 6, cy + 1, 1, 4, col);
    }

    /**
     * Single person outline icon (matching Image 1 "Contacts").
     */
    public static void drawContactsIcon(Tela t, int cx, int cy, int col) {
        t.contorno(cx - 3, cy - 6, 6, 6, 3, col);
        t.contorno(cx - 6, cy + 1, 12, 5, 3, col);
    }

    /**
     * Record icon: crisp hollow circle (matching Image 1 "Record"), turns glowing red when active.
     */
    public static void drawRecordIcon(Tela t, int cx, int cy, int col, boolean recording) {
        t.contorno(cx - 6, cy - 6, 12, 12, 6, recording ? 0xFFFF453A : col);
        if (recording) {
            t.arred(cx - 3, cy - 3, 6, 6, 3, 0xFFFF3B30);
        }
    }

    /**
     * Alarm clock with twin top bells (matching Image 1 & 2 "Reminder" / "Remind Me").
     */
    public static void drawReminderIcon(Tela t, int cx, int cy, int col) {
        // Clock body circle
        t.contorno(cx - 5, cy - 4, 10, 10, 5, col);
        // Twin top ears
        t.ret(cx - 6, cy - 6, 3, 2, col);
        t.ret(cx + 3, cy - 6, 3, 2, col);
        // Bottom feet
        t.ret(cx - 4, cy + 6, 2, 1, col);
        t.ret(cx + 2, cy + 6, 2, 1, col);
        // Clock hands (12 & 3)
        t.ret(cx, cy - 2, 1, 3, col);
        t.ret(cx, cy + 1, 3, 1, col);
    }

    /**
     * Speech bubble message icon (matching Image 1 & 2 "Message").
     */
    public static void drawMessageIcon(Tela t, int cx, int cy, int col) {
        t.contorno(cx - 6, cy - 5, 12, 9, 2, col);
        // Text lines inside
        t.ret(cx - 3, cy - 2, 6, 1, col);
        t.ret(cx - 3, cy, 4, 1, col);
        // Little tail bottom-left
        t.ret(cx - 3, cy + 4, 2, 2, col);
    }

    /**
     * Bell with slash icon (matching Image 1 "Silent").
     */
    public static void drawSilentBellIcon(Tela t, int cx, int cy, int col, boolean slashed) {
        t.contorno(cx - 4, cy - 5, 8, 8, 3, col);
        t.ret(cx - 6, cy + 3, 12, 1, col);
        t.ret(cx - 1, cy + 5, 2, 1, col);
        if (slashed) {
            drawDiagLine(t, cx - 6, cy + 5, cx + 6, cy - 6, col);
        }
    }

    /**
     * Phone handset icon: horizontal downward arc for Hangup/Decline, diagonal upward for Accept.
     */
    public static void drawPhoneHandset(Tela t, int cx, int cy, int col, boolean hangup) {
        if (hangup) {
            // Classic horizontal curved downward hangup receiver
            t.arred(cx - 7, cy - 2, 14, 3, 1, col);
            t.arred(cx - 8, cy, 4, 3, 1, col);
            t.arred(cx + 4, cy, 4, 3, 1, col);
        } else {
            // Classic diagonal answer handset
            t.arred(cx - 5, cy - 5, 4, 4, 2, col);
            t.arred(cx + 1, cy + 1, 4, 4, 2, col);
            for (int i = -3; i <= 2; i++) {
                t.ret(cx + i - 1, cy + i + 1, 3, 2, col);
            }
        }
    }

    /**
     * Flip camera icon (circular arrows) for switching Front Selfie <-> Rear World camera.
     */
    public static void drawFlipCameraIcon(Tela t, int cx, int cy, int col) {
        t.contorno(cx - 5, cy - 4, 10, 8, 4, col);
        // Top-right arrow notch
        t.ret(cx + 3, cy - 5, 3, 1, col);
        t.ret(cx + 5, cy - 5, 1, 3, col);
        // Bottom-left arrow notch
        t.ret(cx - 6, cy + 4, 3, 1, col);
        t.ret(cx - 6, cy + 2, 1, 3, col);
    }

    /**
     * Crisp X icon (matching Image 1 Left Decline / Close).
     */
    public static void drawCrossIcon(Tela t, int cx, int cy, int size, int col) {
        int half = size / 2;
        drawDiagLine(t, cx - half, cy - half, cx + half, cy + half, col);
        drawDiagLine(t, cx - half, cy + half, cx + half, cy - half, col);
    }

    /**
     * 3 horizontal dots icon ("More" sheet expander in Video Call mode).
     */
    public static void drawMoreDotsIcon(Tela t, int cx, int cy, int col) {
        t.arred(cx - 5, cy - 1, 2, 2, 1, col);
        t.arred(cx - 1, cy - 1, 2, 2, 1, col);
        t.arred(cx + 3, cy - 1, 2, 2, 1, col);
    }

    /**
     * Simple Bresenham line helper on Tela.
     */
    public static void drawDiagLine(Tela t, int x0, int y0, int x1, int y1, int col) {
        int dx = Math.abs(x1 - x0);
        int dy = Math.abs(y1 - y0);
        int sx = x0 < x1 ? 1 : -1;
        int sy = y0 < y1 ? 1 : -1;
        int err = dx - dy;
        while (true) {
            t.ret(x0, y0, 1, 1, col);
            if (x0 == x1 && y0 == y1) break;
            int e2 = 2 * err;
            if (e2 > -dy) { err -= dy; x0 += sx; }
            if (e2 < dx) { err += dx; y0 += sy; }
        }
    }
}
