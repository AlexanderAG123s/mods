package com.sammwy.retrocraftcinebloco.client.auraui;

public class AuraCard extends AuraComponent<AuraCard> {

    private int radius = AuraTheme.RADIUS_MD;
    private int backgroundColor = AuraTheme.BG_CARD;
    private int borderColor = AuraTheme.BORDER_SUBTLE;
    private int hoverBorderColor = AuraTheme.BORDER_FOCUS;
    private int shadowSpread = 2;
    private int glowColor = 0;

    public AuraCard() {
    }

    public AuraCard radius(int radius) {
        this.radius = radius;
        return this;
    }

    public AuraCard background(int color) {
        this.backgroundColor = color;
        return this;
    }

    public AuraCard border(int normal, int hover) {
        this.borderColor = normal;
        this.hoverBorderColor = hover;
        return this;
    }

    public AuraCard shadow(int spread) {
        this.shadowSpread = spread;
        return this;
    }

    public AuraCard glow(int glowColor) {
        this.glowColor = glowColor;
        return this;
    }

    @Override
    public void render(AuraCanvas canvas, float partialTick) {
        if (!visible) return;

        // Apply scale spring physics on press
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

        // 1. Soft Shadow / Glow
        if (glowColor != 0) {
            canvas.drawSoftShadow(drawX, drawY, drawW, drawH, radius, glowColor, 3);
        } else if (shadowSpread > 0) {
            canvas.drawSoftShadow(drawX, drawY, drawW, drawH, radius, AuraTheme.SHADOW_COLOR, shadowSpread);
        }

        // 2. Card Body
        int bg = hovered ? AuraTheme.blend(backgroundColor, AuraTheme.BG_CARD_HOVER, 0.6f) : backgroundColor;
        canvas.drawRoundedRect(drawX, drawY, drawW, drawH, radius, bg);

        // 3. Border Outline
        int border = hovered ? hoverBorderColor : borderColor;
        canvas.drawRoundedOutline(drawX, drawY, drawW, drawH, radius, 1, border);

        // 4. Render Children
        for (AuraComponent<?> child : children) {
            child.render(canvas, partialTick);
        }
    }
}
