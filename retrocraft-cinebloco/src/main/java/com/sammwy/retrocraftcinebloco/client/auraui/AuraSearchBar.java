package com.sammwy.retrocraftcinebloco.client.auraui;

import dev.cinebloco.client.peraos.Campo;

public class AuraSearchBar extends AuraComponent<AuraSearchBar> {

    private final Campo campo;
    private String placeholder = "Buscar en PeraShop...";
    private Runnable onSearch = null;

    public AuraSearchBar(int maxLen) {
        this.campo = new Campo(maxLen);
        this.height = 20;
    }

    public AuraSearchBar placeholder(String ph) {
        this.placeholder = ph;
        return this;
    }

    public AuraSearchBar onSearch(Runnable onSearch) {
        this.onSearch = onSearch;
        this.campo.enviar = onSearch;
        return this;
    }

    public String getText() {
        return campo.texto();
    }

    public void setText(String text) {
        campo.texto(text);
    }

    public Campo getCampo() {
        return campo;
    }

    public boolean isFocused() {
        return campo.foco();
    }

    public void setFocused(boolean focused) {
        campo.foco(focused);
    }

    public boolean keyPressed(int keyCode, int modifiers) {
        return campo.tecla(keyCode, modifiers);
    }

    public boolean charTyped(char c) {
        return campo.caractere(c);
    }

    @Override
    public boolean mouseClicked(int mx, int my, int button) {
        if (!visible || !enabled) return false;
        if (contains(mx, my)) {
            campo.foco(true);
            return true;
        } else {
            campo.foco(false);
        }
        return false;
    }

    @Override
    public void render(AuraCanvas canvas, float partialTick) {
        if (!visible) return;

        boolean focused = campo.foco();
        int bg = focused ? AuraTheme.BG_CARD_HOVER : AuraTheme.BG_INPUT;
        int border = focused ? AuraTheme.BORDER_FOCUS : (hovered ? AuraTheme.BORDER_SUBTLE : AuraTheme.BORDER_LIGHT);

        canvas.drawRoundedRect(x, y, width, height, AuraTheme.RADIUS_PILL, bg);
        canvas.drawRoundedOutline(x, y, width, height, AuraTheme.RADIUS_PILL, 1, border);

        // Minimal vector magnifying glass (no emoji)
        int ix = x + 6;
        int iy = y + (height - 7) / 2;
        int iconCol = focused ? AuraTheme.ACCENT_BLUE : AuraTheme.TEXT_SECONDARY;
        canvas.drawRoundedOutline(ix, iy, 6, 6, 3, 1, iconCol);
        canvas.drawRoundedRect(ix + 5, iy + 5, 2, 2, 0, iconCol);

        // Campo text input
        if (canvas.getTarget() == AuraCanvas.Target.PERA_TELA && canvas.getTela() != null) {
            campo.desenhar(canvas.getTela(), x + 20, y + 4, width - 26, 12, placeholder, AuraTheme.TEXT_PRIMARY, 0);
        } else {
            String current = campo.texto();
            if (current.isEmpty()) {
                canvas.drawText(placeholder, x + 20, y + 6, AuraTheme.TEXT_MUTED, 0.72f, false, false);
            } else {
                canvas.drawText(current, x + 20, y + 6, AuraTheme.TEXT_PRIMARY, 0.72f, false, false);
            }
        }
    }
}
