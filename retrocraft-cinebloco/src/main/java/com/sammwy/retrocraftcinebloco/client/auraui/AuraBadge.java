package com.sammwy.retrocraftcinebloco.client.auraui;

public class AuraBadge extends AuraComponent<AuraBadge> {

    public enum Type {
        SUCCESS(AuraTheme.ACCENT_GREEN, 0x4430D158),
        DEMAND(AuraTheme.ACCENT_GOLD, 0x44FFD60A),
        DISCOUNT(AuraTheme.ACCENT_CORAL, 0x44FF453A),
        INFO(AuraTheme.ACCENT_BLUE, 0x440A84FF),
        EPIC(AuraTheme.ACCENT_PURPLE, 0x44BF5AF2),
        NEUTRAL(AuraTheme.TEXT_SECONDARY, 0x33FFFFFF);

        public final int textColor;
        public final int bgColor;

        Type(int textColor, int bgColor) {
            this.textColor = textColor;
            this.bgColor = bgColor;
        }
    }

    private String text;
    private Type type = Type.INFO;
    private float textSize = 0.60f;

    public AuraBadge(String text, Type type) {
        this.text = text;
        this.type = type;
    }

    public AuraBadge text(String text) {
        this.text = text;
        return this;
    }

    public AuraBadge type(Type type) {
        this.type = type;
        return this;
    }

    public AuraBadge textSize(float size) {
        this.textSize = size;
        return this;
    }

    @Override
    public void render(AuraCanvas canvas, float partialTick) {
        if (!visible || text == null || text.isEmpty()) return;

        float textW = canvas.getTextWidth(text, textSize);
        int badgeW = Math.max(width, Math.round(textW + 10));
        int badgeH = Math.max(height, 12);

        canvas.drawRoundedRect(x, y, badgeW, badgeH, AuraTheme.RADIUS_PILL, type.bgColor);
        canvas.drawRoundedOutline(x, y, badgeW, badgeH, AuraTheme.RADIUS_PILL, 1, type.textColor & 0x66FFFFFF);

        float textY = y + (badgeH - 8 * textSize) / 2.0f;
        canvas.drawText(text, x + badgeW / 2.0f, textY, type.textColor, textSize, true, true);
    }
}
