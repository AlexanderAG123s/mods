package com.sammwy.perapay.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.sammwy.perapay.bank.BankAccount;
import com.sammwy.perapay.bank.BankManager;
import com.sammwy.perapay.network.BankActionPacket;
import com.sammwy.perapay.network.PeraPayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class AtmScreen extends Screen {

    private static final int BG_COLOR = 0xEE121214;
    private static final int CARD_BG = 0xFF1C1C1E;
    private static final int BORDER_COLOR = 0xFF2C2C2E;
    private static final int ACCENT_GREEN = 0xFF30D158;
    private static final int ACCENT_BLUE = 0xFF0A84FF;
    private static final int ACCENT_GOLD = 0xFFFFD60A;
    private static final int TEXT_PRIMARY = 0xFFFFFFFF;
    private static final int TEXT_SECONDARY = 0xFF8E8E93;

    private int guiLeft;
    private int guiTop;
    private final int xSize = 240;
    private final int ySize = 190;

    public AtmScreen() {
        super(Component.literal("Cajero Automático PeraPay"));
    }

    @Override
    protected void init() {
        super.init();
        this.guiLeft = (this.width - this.xSize) / 2;
        this.guiTop = (this.height - this.ySize) / 2;
        PeraPayNetworking.sendToServer(BankActionPacket.requestSync());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTicks) {
        this.renderBackground(g);

        // Main ATM Box
        g.fill(guiLeft, guiTop, guiLeft + xSize, guiTop + ySize, BG_COLOR);
        renderBorder(g, guiLeft, guiTop, xSize, ySize, BORDER_COLOR);

        // Header
        g.fill(guiLeft, guiTop, guiLeft + xSize, guiTop + 28, 0xFF18181A);
        g.drawString(this.font, "🏧 CAJERO AUTOMÁTICO PERAPAY", guiLeft + 12, guiTop + 10, ACCENT_BLUE, false);

        BankAccount acc = BankManager.getClientAccount();
        String name = (acc != null) ? acc.ownerName : (Minecraft.getInstance().player != null ? Minecraft.getInstance().player.getGameProfile().getName() : "Cliente");
        long balance = (acc != null) ? acc.balance : 0;
        String tier = (acc != null) ? acc.tier.displayName : "Estándar";

        // Balance Card
        int cardY = guiTop + 36;
        g.fill(guiLeft + 12, cardY, guiLeft + xSize - 12, cardY + 44, CARD_BG);
        renderBorder(g, guiLeft + 12, cardY, xSize - 24, 44, BORDER_COLOR);

        g.drawString(this.font, "Titular: @" + name + " • Tarjeta " + tier, guiLeft + 20, cardY + 8, TEXT_SECONDARY, false);
        g.drawString(this.font, "Saldo: §a" + balance + " §fCréditos/Esmeraldas", guiLeft + 20, cardY + 24, TEXT_PRIMARY, false);

        // Section 1: Depósito de Esmeraldas
        int depY = cardY + 52;
        g.drawString(this.font, "📥 DEPOSITAR ESMERALDAS:", guiLeft + 14, depY, ACCENT_GREEN, false);
        drawAtmButton(g, mouseX, mouseY, guiLeft + 14, depY + 12, 48, 20, "+1 🟩", () -> deposit(1));
        drawAtmButton(g, mouseX, mouseY, guiLeft + 68, depY + 12, 48, 20, "+5 🟩", () -> deposit(5));
        drawAtmButton(g, mouseX, mouseY, guiLeft + 122, depY + 12, 48, 20, "+10 🟩", () -> deposit(10));
        drawAtmButton(g, mouseX, mouseY, guiLeft + 176, depY + 12, 50, 20, "+64 🟩", () -> deposit(64));

        // Section 2: Retiro de Esmeraldas
        int withY = depY + 40;
        g.drawString(this.font, "📤 RETIRAR ESMERALDAS:", guiLeft + 14, withY, ACCENT_GOLD, false);
        drawAtmButton(g, mouseX, mouseY, guiLeft + 14, withY + 12, 48, 20, "-1 🟩", () -> withdraw(1));
        drawAtmButton(g, mouseX, mouseY, guiLeft + 68, withY + 12, 48, 20, "-5 🟩", () -> withdraw(5));
        drawAtmButton(g, mouseX, mouseY, guiLeft + 122, withY + 12, 48, 20, "-10 🟩", () -> withdraw(10));
        drawAtmButton(g, mouseX, mouseY, guiLeft + 176, withY + 12, 50, 20, "-64 🟩", () -> withdraw(64));

        // Close Button
        int closeY = guiTop + ySize - 22;
        boolean closeHover = isMouseOver(mouseX, mouseY, guiLeft + xSize - 50, closeY, 38, 16);
        g.fill(guiLeft + xSize - 50, closeY, guiLeft + xSize - 12, closeY + 16, closeHover ? 0xFFFF453A : 0xFF2C2C2E);
        g.drawCenteredString(this.font, "Salir", guiLeft + xSize - 31, closeY + 4, TEXT_PRIMARY);

        super.render(g, mouseX, mouseY, partialTicks);
    }

    private void drawAtmButton(GuiGraphics g, int mx, int my, int x, int y, int w, int h, String label, Runnable action) {
        boolean hover = isMouseOver(mx, my, x, y, w, h);
        g.fill(x, y, x + w, y + h, hover ? 0xFF3A3A3C : 0xFF242426);
        renderBorder(g, x, y, w, h, hover ? ACCENT_BLUE : BORDER_COLOR);
        g.drawCenteredString(this.font, label, x + w / 2, y + 6, hover ? 0xFFFFFFFF : TEXT_SECONDARY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int mx = (int) mouseX;
            int my = (int) mouseY;

            int depY = guiTop + 36 + 52 + 12;
            if (isMouseOver(mx, my, guiLeft + 14, depY, 48, 20)) { deposit(1); return true; }
            if (isMouseOver(mx, my, guiLeft + 68, depY, 48, 20)) { deposit(5); return true; }
            if (isMouseOver(mx, my, guiLeft + 122, depY, 48, 20)) { deposit(10); return true; }
            if (isMouseOver(mx, my, guiLeft + 176, depY, 50, 20)) { deposit(64); return true; }

            int withY = guiTop + 36 + 52 + 40 + 12;
            if (isMouseOver(mx, my, guiLeft + 14, withY, 48, 20)) { withdraw(1); return true; }
            if (isMouseOver(mx, my, guiLeft + 68, withY, 48, 20)) { withdraw(5); return true; }
            if (isMouseOver(mx, my, guiLeft + 122, withY, 48, 20)) { withdraw(10); return true; }
            if (isMouseOver(mx, my, guiLeft + 176, withY, 50, 20)) { withdraw(64); return true; }

            int closeY = guiTop + ySize - 22;
            if (isMouseOver(mx, my, guiLeft + xSize - 50, closeY, 38, 16)) {
                this.onClose();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void deposit(int amount) {
        PeraPayNetworking.sendToServer(BankActionPacket.deposit(amount));
    }

    private void withdraw(int amount) {
        PeraPayNetworking.sendToServer(BankActionPacket.withdraw(amount));
    }

    private boolean isMouseOver(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    private void renderBorder(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y, x + 1, y + h, color);
        g.fill(x + w - 1, y, x + w, y + h, color);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

