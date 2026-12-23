package com.sammwy.retrocraftcinebloco.client.auraui;

public class AuraButton extends AuraComponent<AuraButton> {

    public enum Variant {
        PRIMARY(AuraTheme.ACCENT_BLUE, 0xFF0066CC, AuraTheme.TEXT_PRIMARY),
        SUCCESS_CASH(AuraTheme.ACCENT_GREEN, 0xFF249D43, AuraTheme.TEXT_PRIMARY),
        GOLD(AuraTheme.ACCENT_GOLD, 0xFFD4AC00, 0xFF000000),
        DANGER(AuraTheme.ACCENT_CORAL, 0xFFCC332A, AuraTheme.TEXT_PRIMARY),
        SECONDARY(AuraTheme.BG_ELEVATED, 0xFF3E3E44, AuraTheme.TEXT_PRIMARY),
        GHOST(0x00000000, 0x22FFFFFF, AuraTheme.TEXT_PRIMARY);

        public final int normalBg;
        public final int hoverBg;
        public final int textColor;

        Variant(int normalBg, int hoverBg, int textColor) {
            this.normalBg = normalBg;
            this.hoverBg = hoverBg;
            this.textColor = textColor;
        }
    }

    private String text;
    private Variant variant = Variant.PRIMARY;
    private int radius = AuraTheme.RADIUS_SM;
    private float textSize = 0.75f;
    private String icon = "";

    public AuraButton(String text) {
        this.text = text;
    }

    public AuraButton text(String text) {
        this.text = text;
        return this;
    }

    public AuraButton variant(Variant variant) {
        this.variant = variant;
        return this;
    }

    public AuraButton radius(int radius) {
        this.radius = radius;
        return this;
    }

    public AuraButton textSize(float size) {
        this.textSize = size;
        return this;
    }

    public AuraButton icon(String icon) {
        this.icon = icon;
        return this;
    }

    @Override
    public void render(AuraCanvas canvas, float partialTick) {
        if (!visible) return;

        scaleSpring.alvo(1.0f);
        float scale = scaleSpring.get();

        int drawX = x;
        int drawY = y;
        int drawW = width;
        int drawH = height;

        if (Math.abs(scale - 1.0f) > 0.005f) {
            int shrinkX = Math.round((width * (1.0f - scale)) / 2.0f);
            int shrinkY = Math.round((height * (1.0f - scale)) / 2.0f);
            drawX += shrinkX;
            drawY += shrinkY;
            drawW -= shrinkX * 2;
            drawH -= shrinkY * 2;
        }

        int bg = (!enabled) ? 0xFF2A2A2E : (hovered ? variant.hoverBg : variant.normalBg);
        int textColor = (!enabled) ? AuraTheme.TEXT_MUTED : variant.textColor;

        // Button background
        if (bg != 0) {
            canvas.drawRoundedRect(drawX, drawY, drawW, drawH, radius, bg);
        }

        // Outline if secondary or ghost
        if (variant == Variant.GHOST || variant == Variant.SECONDARY) {
            canvas.drawRoundedOutline(drawX, drawY, drawW, drawH, radius, 1, hovered ? AuraTheme.BORDER_FOCUS : AuraTheme.BORDER_SUBTLE);
        }

        // Button text
        String fullText = icon.isEmpty() ? text : (icon + " " + text);
        float textY = drawY + (drawH - 8 * textSize) / 2.0f;
        canvas.drawText(fullText, drawX + drawW / 2.0f, textY, textColor, textSize, true, true);
    }
}
