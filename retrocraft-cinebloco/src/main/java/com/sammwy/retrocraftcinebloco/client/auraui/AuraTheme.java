package com.sammwy.retrocraftcinebloco.client.auraui;

/**
 * AuraTheme: Comprehensive Apple iOS / Material You design tokens.
 */
public final class AuraTheme {

    private AuraTheme() {}

    // Backgrounds (Deep Obsidian to Surface)
    public static final int BG_VOID = 0xFF08080A;
    public static final int BG_SYSTEM = 0xFF121214;
    public static final int BG_SURFACE = 0xFF1C1C1E;
    public static final int BG_CARD = 0xFF242426;
    public static final int BG_CARD_HOVER = 0xFF2C2C2E;
    public static final int BG_INPUT = 0xFF18181A;
    public static final int BG_ELEVATED = 0xFF323236;
    public static final int BG_NAVBAR_GLASS = 0xF2141418;

    // Borders & Outlines
    public static final int BORDER_SUBTLE = 0xFF2A2A2E;
    public static final int BORDER_FOCUS = 0xFF0A84FF;
    public static final int BORDER_LIGHT = 0x22FFFFFF;
    public static final int DIVIDER = 0xFF232326;

    // Accent Colors
    public static final int ACCENT_BLUE = 0xFF0A84FF;       // Cupertino Primary
    public static final int ACCENT_GREEN = 0xFF30D158;      // Success & Cash
    public static final int ACCENT_GOLD = 0xFFFFD60A;       // Premium & Rare
    public static final int ACCENT_CORAL = 0xFFFF453A;      // Alert & Danger
    public static final int ACCENT_RED = 0xFFFF453A;        // Financial Bearish / Sell
    public static final int ACCENT_PURPLE = 0xFFBF5AF2;     // Special / Epic
    public static final int ACCENT_CYAN = 0xFF5AC8FA;       // Informational
    public static final int ACCENT_PINK = 0xFFFF2D55;       // Social / Heart

    // Typography Colors
    public static final int TEXT_PRIMARY = 0xFFFFFFFF;
    public static final int TEXT_SECONDARY = 0xFF8E8E93;
    public static final int TEXT_MUTED = 0xFF636366;
    public static final int TEXT_TERTIARY = 0xFF48484A;

    // Radii
    public static final int RADIUS_XS = 3;
    public static final int RADIUS_SM = 6;
    public static final int RADIUS_MD = 10;
    public static final int RADIUS_LG = 14;
    public static final int RADIUS_PILL = 999;

    // Drop Shadows
    public static final int SHADOW_COLOR = 0x66000000;
    public static final int SHADOW_COLOR_SUBTLE = 0x33000000;
    public static final int SHADOW_GLOW_GOLD = 0x44FFD60A;
    public static final int SHADOW_GLOW_BLUE = 0x440A84FF;
    public static final int SHADOW_GLOW_GREEN = 0x4430D158;

    /**
     * Smooth linear color blending (ARGB).
     */
    public static int blend(int c1, int c2, float ratio) {
        ratio = Math.max(0.0f, Math.min(1.0f, ratio));
        int a1 = (c1 >>> 24) & 0xFF, r1 = (c1 >>> 16) & 0xFF, g1 = (c1 >>> 8) & 0xFF, b1 = c1 & 0xFF;
        int a2 = (c2 >>> 24) & 0xFF, r2 = (c2 >>> 16) & 0xFF, g2 = (c2 >>> 8) & 0xFF, b2 = c2 & 0xFF;
        int a = Math.round(a1 + (a2 - a1) * ratio);
        int r = Math.round(r1 + (r2 - r1) * ratio);
        int g = Math.round(g1 + (g2 - g1) * ratio);
        int b = Math.round(b1 + (b2 - b1) * ratio);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
}
