package com.sammwy.perapay.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.sammwy.perapay.bank.BankAccount;
import com.sammwy.perapay.bank.BankManager;
import com.sammwy.perapay.network.BankActionPacket;
import com.sammwy.perapay.network.PeraPayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

public class PosTerminalScreen extends Screen {

    public enum State {
        KEYPAD,
        WAITING_NFC,
        NFC_ANIMATING,
        RECEIPT
    }

    // Apple Cupertino Palette
    private static final int TITANIUM_FRAME = 0xFF282B32;
    private static final int TITANIUM_BORDER = 0xFF3D424D;
    private static final int SCREEN_OBSIDIAN = 0xFF0A0C0F;
    private static final int DYNAMIC_ISLAND = 0xFF000000;
    private static final int APPLE_GREEN = 0xFF30D158;
    private static final int APPLE_EMERALD = 0xFF10AC84;
    private static final int APPLE_BLUE = 0xFF0A84FF;
    private static final int APPLE_RED = 0xFFFF453A;
    private static final int TEXT_WHITE = 0xFFFFFFFF;
    private static final int TEXT_SECONDARY = 0xFF8E8E93;
    private static final int TEXT_TERTIARY = 0xFF636366;

    private final InteractionHand hand;
    private final ItemStack terminalStack;

    // Compact iPhone / Handheld Terminal Form Factor
    private final int devW = 168;
    private final int devH = 330;
    private int guiLeft;
    private int guiTop;

    // State & Input
    private State state = State.KEYPAD;
    private int currentAmount = 5;
    private String amountInput = "5";
    private String customerTarget = "";
    private String authCode = "#PP-89214";

    // Spring Animations
    private float openProgress = 0.0f;
    private long openStartTime;
    private long nfcAnimStartTime = 0;
    private long receiptStartTime = 0;
    private int soundStep = 0;

    public PosTerminalScreen(ItemStack terminalStack, InteractionHand hand) {
        super(Component.literal("Terminal POS Apple"));
        this.terminalStack = terminalStack;
        this.hand = hand;
    }

    @Override
    public boolean isPauseScreen() {
        // Keeps the Minecraft world alive in the background (like CineBloco PeraPhone)
        return false;
    }

    @Override
    protected void init() {
        super.init();
        // Centered compact handheld device - leaves the rest of the world visible
        this.guiLeft = (this.width - this.devW) / 2;
        this.guiTop = (this.height - this.devH) / 2;
        this.openStartTime = System.currentTimeMillis();
        PeraPayNetworking.sendToServer(BankActionPacket.requestSync());

        if (terminalStack != null && terminalStack.hasTag() && terminalStack.getTag().contains("ChargeAmount")) {
            this.currentAmount = terminalStack.getTag().getInt("ChargeAmount");
            this.amountInput = String.valueOf(currentAmount);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTicks) {
        // Very subtle background darkening (Minecraft world stays crystal clear)
        g.fillGradient(0, 0, this.width, this.height, 0x33000000, 0x66000000);

        long now = System.currentTimeMillis();
        float openT = (now - openStartTime) / 280.0f;
        openProgress = Mth.clamp(1.0f - (float) Math.exp(-6.0 * openT), 0.0f, 1.0f);
        int animatedTop = guiTop + (int) ((1.0f - openProgress) * 120);

        // Render Apple Handheld Terminal Chassis
        renderAppleDevice(g, guiLeft, animatedTop, mouseX, mouseY, now);

        // State Content
        switch (state) {
            case KEYPAD -> renderKeypadView(g, guiLeft, animatedTop, mouseX, mouseY);
            case WAITING_NFC -> renderWaitingNfcView(g, guiLeft, animatedTop, mouseX, mouseY, now);
            case NFC_ANIMATING -> renderNfcAnimatingView(g, guiLeft, animatedTop, now);
            case RECEIPT -> renderAppleWalletPass(g, guiLeft, animatedTop, mouseX, mouseY, now);
        }

        // iOS Home Indicator line at bottom
        int homeY = animatedTop + devH - 10;
        drawRoundedRect(g, guiLeft + (devW / 2) - 18, homeY, 36, 3, 2, 0x66FFFFFF);
    }

    // =========================================================================
    // APPLE HARDWARE CHASSIS & DYNAMIC ISLAND
    // =========================================================================
    private void renderAppleDevice(GuiGraphics g, int x, int y, int mouseX, int mouseY, long now) {
        // Soft drop shadow around phone
        drawRoundedRect(g, x - 4, y - 4, devW + 8, devH + 8, 20, 0x44000000);
        drawRoundedRect(g, x - 2, y - 2, devW + 4, devH + 4, 18, 0x66000000);

        // Titanium Outer Frame
        drawRoundedRect(g, x, y, devW, devH, 16, TITANIUM_FRAME);
        drawRoundedOutline(g, x, y, devW, devH, 16, TITANIUM_BORDER);

        // Inner Glass Screen
        int screenPad = 4;
        drawRoundedRect(g, x + screenPad, y + screenPad, devW - (screenPad * 2), devH - (screenPad * 2), 14, SCREEN_OBSIDIAN);

        // Top Status Bar
        String timeStr = new SimpleDateFormat("HH:mm").format(new Date());
        g.drawString(font, timeStr, x + 14, y + 8, TEXT_WHITE, false);
        String icons = "📶 100%";
        g.drawString(font, icons, x + devW - font.width(icons) - 14, y + 8, TEXT_SECONDARY, false);

        // Dynamic Island
        renderDynamicIsland(g, x + (devW / 2), y + 7, now);
    }

    private void renderDynamicIsland(GuiGraphics g, int cx, int cy, long now) {
        int islandW = 38;
        int islandH = 10;
        int islandColor = DYNAMIC_ISLAND;

        if (state == State.WAITING_NFC) {
            // Breathing green halo
            float pulse = (float) Math.sin((now % 1200) / 1200.0 * Math.PI * 2.0);
            int alpha = (int) (40 + (pulse + 1.0f) * 25);
            drawRoundedRect(g, cx - 21, cy - 2, 42, islandH + 4, 6, (alpha << 24) | 0x30D158);
        } else if (state == State.NFC_ANIMATING) {
            float elapsed = (now - nfcAnimStartTime) / 1000.0f;
            if (elapsed >= 0.6f) {
                // Expanded Apple Pay pill
                islandW = 86;
                islandH = 12;
            }
        }

        drawRoundedRect(g, cx - (islandW / 2), cy, islandW, islandH, islandH / 2, islandColor);

        // Inside icon
        if (state == State.NFC_ANIMATING) {
            float elapsed = (now - nfcAnimStartTime) / 1000.0f;
            if (elapsed >= 0.6f) {
                String approved = "🟢 APROBADO";
                g.drawString(font, approved, cx - (font.width(approved) / 2), cy + 2, APPLE_GREEN, false);
                return;
            }
        }
        // Camera / Sensor dot
        g.fill(cx - 6, cy + 3, cx - 3, cy + 6, 0xFF141416);
        g.fill(cx + 4, cy + 4, cx + 6, cy + 6, 0xFF0D141F);
    }

    // =========================================================================
    // STATE 1: APPLE KEYPAD VIEW (Passcode / Phone Dialer Style)
    // =========================================================================
    private void renderKeypadView(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        // App Title
        String title = "PeraPay";
        g.drawString(font, title, x + (devW - font.width(title)) / 2, y + 26, TEXT_WHITE, true);
        String subtitle = "Tap to Pay";
        g.drawString(font, subtitle, x + (devW - font.width(subtitle)) / 2, y + 36, TEXT_SECONDARY, false);

        // Amount Display (Large Bold Apple Typography)
        String amountStr = (amountInput.isEmpty() ? "0" : amountInput) + " 🟩";
        int amountW = font.width(amountStr);
        g.drawString(font, amountStr, x + (devW - amountW) / 2, y + 54, APPLE_GREEN, true);

        // Quick Amount Capsule Chips
        int[] chips = {5, 10, 25, 50, 100};
        int chipW = 26;
        int chipH = 13;
        int chipSpacing = 4;
        int totalChipsW = (chips.length * chipW) + ((chips.length - 1) * chipSpacing);
        int chipStartX = x + (devW - totalChipsW) / 2;
        int chipY = y + 70;

        for (int i = 0; i < chips.length; i++) {
            int cx = chipStartX + (i * (chipW + chipSpacing));
            boolean hover = mouseX >= cx && mouseX <= cx + chipW && mouseY >= chipY && mouseY <= chipY + chipH;
            boolean active = (currentAmount == chips[i]);

            int chipBg = active ? 0x4430D158 : (hover ? 0x2AFFFFFF : 0x14FFFFFF);
            int chipBorder = active ? APPLE_GREEN : 0x24FFFFFF;

            drawRoundedRect(g, cx, chipY, chipW, chipH, 5, chipBg);
            drawRoundedOutline(g, cx, chipY, chipW, chipH, 5, chipBorder);

            String label = "+" + chips[i];
            g.drawString(font, label, cx + (chipW - font.width(label)) / 2, chipY + 3, active ? APPLE_GREEN : TEXT_WHITE, false);
        }

        // Apple Circular Keypad Grid
        int radius = 15;
        int startY = y + 104;
        int colSpacing = 46;
        int rowSpacing = 36;
        int c1 = x + (devW / 2) - colSpacing;
        int c2 = x + (devW / 2);
        int c3 = x + (devW / 2) + colSpacing;

        String[][] keys = {
                {"1", "2", "3"},
                {"4", "5", "6"},
                {"7", "8", "9"},
                {"⌫", "0", "C"}
        };

        for (int r = 0; r < 4; r++) {
            int cy = startY + (r * rowSpacing);
            int[] cols = {c1, c2, c3};

            for (int c = 0; c < 3; c++) {
                int cx = cols[c];
                boolean hover = isMouseInCircle(mouseX, mouseY, cx, cy, radius);

                int circleColor = hover ? 0x38FFFFFF : 0x18FFFFFF;
                drawCircle(g, cx, cy, radius, circleColor);
                drawCircleOutline(g, cx, cy, radius, 0x1AFFFFFF);

                String k = keys[r][c];
                int kw = font.width(k);
                int textColor = k.equals("⌫") ? APPLE_RED : (k.equals("C") ? TEXT_SECONDARY : TEXT_WHITE);
                g.drawString(font, k, cx - (kw / 2), cy - 4, textColor, false);
            }
        }

        // Action Capsule Button: [ ⚡ Cobrar con Contactless ]
        int btnW = 142;
        int btnH = 26;
        int btnX = x + (devW - btnW) / 2;
        int btnY = y + devH - 46;

        boolean btnHover = mouseX >= btnX && mouseX <= btnX + btnW && mouseY >= btnY && mouseY <= btnY + btnH;
        int btnBg = btnHover ? 0xFF00E676 : 0xFF10AC84;

        drawRoundedRect(g, btnX, btnY, btnW, btnH, 13, btnBg);
        drawRoundedOutline(g, btnX, btnY, btnW, btnH, 13, 0x44FFFFFF);

        String btnText = "⚡ Cobrar Contactless";
        g.drawString(font, btnText, btnX + (btnW - font.width(btnText)) / 2, btnY + 9, 0xFF0A2B14, true);
    }

    // =========================================================================
    // STATE 2: APPLE TAP TO PAY (WAITING FOR DEVICE)
    // =========================================================================
    private void renderWaitingNfcView(GuiGraphics g, int x, int y, int mouseX, int mouseY, long now) {
        int cx = x + (devW / 2);

        // Header Title
        String title = "Tap to Pay";
        g.drawString(font, title, cx - (font.width(title) / 2), y + 30, TEXT_WHITE, true);

        // Amount Hero Text
        String amt = currentAmount + " 🟩";
        g.drawString(font, amt, cx - (font.width(amt) / 2), y + 46, APPLE_GREEN, true);

        // 4 Apple Pay Status Indicator Dots
        int dotsY = y + 74;
        int dotSpacing = 12;
        int startDotX = cx - (dotSpacing * 3 / 2);

        for (int i = 0; i < 4; i++) {
            int dx = startDotX + (i * dotSpacing);
            float pulse = (float) Math.sin((now + i * 220) / 200.0);
            int dotColor = (pulse > 0) ? APPLE_GREEN : 0xFF1B3D2B;
            drawCircle(g, dx, dotsY, 3, dotColor);
        }

        // Animated Concentric Contactless Waves
        int waveCy = y + 140;
        float waveT = (now % 1600) / 1600.0f;

        for (int arc = 0; arc < 3; arc++) {
            float phase = (waveT + (arc * 0.33f)) % 1.0f;
            int r = (int) (16 + phase * 42);
            int alpha = (int) ((1.0f - phase) * 180);
            drawWaveArc(g, cx, waveCy, r, (alpha << 24) | 0x30D158);
        }

        // Center Contactless Glyphs
        String waveGlyph = "• )))";
        g.drawString(font, waveGlyph, cx - (font.width(waveGlyph) / 2), waveCy - 4, APPLE_GREEN, true);

        // Instructions
        String prompt = "Acerca tu PeraPhone";
        g.drawString(font, prompt, cx - (font.width(prompt) / 2), y + 205, TEXT_WHITE, false);
        String subPrompt = "o Tarjeta PeraPay";
        g.drawString(font, subPrompt, cx - (font.width(subPrompt) / 2), y + 218, TEXT_SECONDARY, false);

        // Action Buttons: Cancel Pill & NFC Tap Demo
        int cancelW = 58;
        int cancelH = 20;
        int cancelX = x + 14;
        int actionY = y + devH - 46;

        boolean cancelHover = mouseX >= cancelX && mouseX <= cancelX + cancelW && mouseY >= actionY && mouseY <= actionY + cancelH;
        drawRoundedRect(g, cancelX, actionY, cancelW, cancelH, 10, cancelHover ? 0x44FF453A : 0x1AFFFFFF);
        drawRoundedOutline(g, cancelX, actionY, cancelW, cancelH, 10, 0x22FFFFFF);
        g.drawString(font, "✕ Cancelar", cancelX + (cancelW - font.width("✕ Cancelar")) / 2, actionY + 6, TEXT_SECONDARY, false);

        // Demo / Auto-detect Customer button
        AbstractClientPlayer customer = findNearbyPlayer();
        String demoText = (customer != null) ? "@" + customer.getGameProfile().getName() : "📱 Toque NFC";
        int demoW = font.width(demoText) + 16;
        int demoX = x + devW - demoW - 14;

        boolean demoHover = mouseX >= demoX && mouseX <= demoX + demoW && mouseY >= actionY && mouseY <= actionY + cancelH;
        drawRoundedRect(g, demoX, actionY, demoW, cancelH, 10, demoHover ? 0xFF00E676 : 0xFF10AC84);
        g.drawString(font, demoText, demoX + 8, actionY + 6, 0xFF0A2B14, true);
    }

    // =========================================================================
    // STATE 3: APPLE PAY ANIMATION (HOVER, TAP, RING, CHECKMARK)
    // =========================================================================
    private void renderNfcAnimatingView(GuiGraphics g, int x, int y, long now) {
        float elapsed = (now - nfcAnimStartTime) / 1000.0f;
        int cx = x + (devW / 2);

        // Audio chimes
        if (elapsed >= 0.2f && soundStep == 0) {
            playSound(SoundEvents.NOTE_BLOCK_CHIME.get(), 1.5f);
            soundStep = 1;
        } else if (elapsed >= 0.4f && soundStep == 1) {
            playSound(SoundEvents.NOTE_BLOCK_CHIME.get(), 1.7f);
            soundStep = 2;
        } else if (elapsed >= 0.6f && soundStep == 2) {
            // Iconic Apple Pay Double-Beep
            playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.8f);
            playSound(SoundEvents.NOTE_BLOCK_CHIME.get(), 2.0f);
            soundStep = 3;
        }

        // Flying Mini PeraPhone approaching top sensor
        float flightT = Mth.clamp(elapsed / 0.55f, 0.0f, 1.0f);
        float ease = (float) (1.0 - Math.exp(-6.0 * flightT) * Math.cos(flightT * Math.PI * 2.0));

        int phoneStartX = cx + 50;
        int phoneStartY = y - 60;
        int phoneTargetX = cx;
        int phoneTargetY = y + 36;

        int curX = (int) Mth.lerp(ease, phoneStartX, phoneTargetX);
        int curY = (int) Mth.lerp(ease, phoneStartY, phoneTargetY);

        if (elapsed > 1.2f) {
            // Retract phone upwards
            float retT = Mth.clamp((elapsed - 1.2f) / 0.4f, 0.0f, 1.0f);
            curY -= (int) (retT * 70);
        }

        // Render sleek mini PeraPhone
        renderMiniPhone(g, curX, curY);

        // Emerald Contact Shockwave
        if (elapsed >= 0.55f && elapsed <= 1.2f) {
            float rippleT = (elapsed - 0.55f) / 0.65f;
            int r = (int) (10 + rippleT * 55);
            int alpha = (int) ((1.0f - rippleT) * 220);
            drawCircleOutline(g, cx, y + 36, r, (alpha << 24) | 0x30D158);
        }

        // Approval Checkmark & Feedback Card
        if (elapsed >= 0.6f) {
            int checkY = y + 145;

            // Green Glowing Circle
            drawCircle(g, cx, checkY, 20, 0x3330D158);
            drawCircle(g, cx, checkY, 16, APPLE_GREEN);
            g.drawString(font, "✓", cx - 3, checkY - 4, 0xFF0A2B14, true);

            // Text
            String appStr = "PAGO APROBADO";
            g.drawString(font, appStr, cx - (font.width(appStr) / 2), checkY + 28, APPLE_GREEN, true);

            String amtStr = "+" + currentAmount + " 🟩";
            g.drawString(font, amtStr, cx - (font.width(amtStr) / 2), checkY + 42, TEXT_WHITE, true);

            String clientStr = customerTarget.isEmpty() ? "@Cliente PeraPay" : customerTarget;
            g.drawString(font, clientStr, cx - (font.width(clientStr) / 2), checkY + 56, TEXT_SECONDARY, false);
        }

        // Automatically transition to Apple Wallet Digital Pass after 2.0s
        if (elapsed >= 2.2f) {
            this.state = State.RECEIPT;
            this.receiptStartTime = System.currentTimeMillis();
        }
    }

    private void renderMiniPhone(GuiGraphics g, int px, int py) {
        int w = 54;
        int h = 90;
        int x = px - (w / 2);
        int y = py - (h / 2);

        // Shadow & Titanium edge
        drawRoundedRect(g, x - 2, y - 2, w + 4, h + 4, 10, 0x44000000);
        drawRoundedRect(g, x, y, w, h, 8, 0xFF2A2D34);
        drawRoundedRect(g, x + 2, y + 2, w - 4, h - 4, 6, 0xFF101216);

        // Dynamic Island dot on mini phone
        drawRoundedRect(g, x + (w / 2) - 6, y + 4, 12, 4, 2, 0xFF000000);

        // Apple Card inside mini phone
        int cardX = x + 6;
        int cardY = y + 16;
        int cardW = w - 12;
        int cardH = 30;
        drawRoundedRect(g, cardX, cardY, cardW, cardH, 4, 0xFF10AC84);
        g.drawString(font, "PeraPay", cardX + 3, cardY + 3, TEXT_WHITE, false);
        g.drawString(font, "••••", cardX + 3, cardY + 18, 0xAAFFFFFF, false);

        // Contactless icon on mini phone screen
        String nfc = "• )))";
        g.drawString(font, nfc, x + (w - font.width(nfc)) / 2, y + 55, APPLE_GREEN, false);
    }

    // =========================================================================
    // STATE 4: APPLE WALLET PASS (DIGITAL RECEIPT DRAWER)
    // =========================================================================
    private void renderAppleWalletPass(GuiGraphics g, int x, int y, int mouseX, int mouseY, long now) {
        float elapsed = (now - receiptStartTime) / 450.0f;
        float progress = Mth.clamp(1.0f - (float) Math.exp(-6.0 * elapsed), 0.0f, 1.0f);

        int passW = devW - 20;
        int passH = 210;
        int passX = x + 10;
        int passY = y + devH - (int) (progress * (passH + 35));

        // Apple Card Pass container
        drawRoundedRect(g, passX - 2, passY - 2, passW + 4, passH + 4, 12, 0x55000000);
        drawRoundedRect(g, passX, passY, passW, passH, 10, 0xFF1A1C22);
        drawRoundedOutline(g, passX, passY, passW, passH, 10, 0xFF2C303B);

        // Card Header Accent Line (Emerald)
        drawRoundedRect(g, passX + 1, passY + 1, passW - 2, 4, 2, APPLE_GREEN);

        // Content
        int ty = passY + 14;
        String passTitle = "COMPROBANTE DIGITAL";
        g.drawString(font, passTitle, passX + (passW - font.width(passTitle)) / 2, ty, TEXT_SECONDARY, false);
        ty += 14;

        String heroAmt = "+" + currentAmount + " 🟩";
        g.drawString(font, heroAmt, passX + (passW - font.width(heroAmt)) / 2, ty, APPLE_GREEN, true);
        ty += 16;

        // Details Grid
        drawPassRow(g, passX + 10, ty, "Comercio", "@Vendedor");
        ty += 13;
        String clientStr = customerTarget.isEmpty() ? "@Cliente" : customerTarget;
        drawPassRow(g, passX + 10, ty, "Cliente", clientStr);
        ty += 13;
        drawPassRow(g, passX + 10, ty, "Fecha", new SimpleDateFormat("HH:mm").format(new Date()));
        ty += 13;
        drawPassRow(g, passX + 10, ty, "Método", "Contactless NFC");
        ty += 13;
        drawPassRow(g, passX + 10, ty, "Auth ID", authCode);
        ty += 18;

        // Apple Wallet Verified Badge
        String authBadge = "✓ Verificado por PeraPay";
        g.drawString(font, authBadge, passX + (passW - font.width(authBadge)) / 2, ty, 0xFF4EBA6F, false);
        ty += 22;

        // [ Nueva Venta ] Action Capsule
        int btnW = 90;
        int btnH = 22;
        int btnX = passX + (passW - btnW) / 2;
        boolean btnHover = mouseX >= btnX && mouseX <= btnX + btnW && mouseY >= ty && mouseY <= ty + btnH;

        drawRoundedRect(g, btnX, ty, btnW, btnH, 11, btnHover ? 0xFF00E676 : 0xFF10AC84);
        String btnText = "Nueva Venta";
        g.drawString(font, btnText, btnX + (btnW - font.width(btnText)) / 2, ty + 7, 0xFF0A2B14, true);
    }

    private void drawPassRow(GuiGraphics g, int x, int y, String label, String value) {
        g.drawString(font, label, x, y, TEXT_TERTIARY, false);
        g.drawString(font, value, x + devW - 40 - font.width(value), y, TEXT_WHITE, false);
    }

    // =========================================================================
    // MOUSE CLICK & KEYPAD INTERACTIONS
    // =========================================================================
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int x = guiLeft;
        int y = guiTop;

        if (state == State.KEYPAD) {
            // Quick amount capsule chips
            int[] chips = {5, 10, 25, 50, 100};
            int chipW = 26;
            int chipH = 13;
            int chipSpacing = 4;
            int totalChipsW = (chips.length * chipW) + ((chips.length - 1) * chipSpacing);
            int chipStartX = x + (devW - totalChipsW) / 2;
            int chipY = y + 70;

            for (int i = 0; i < chips.length; i++) {
                int cx = chipStartX + (i * (chipW + chipSpacing));
                if (mouseX >= cx && mouseX <= cx + chipW && mouseY >= chipY && mouseY <= chipY + chipH) {
                    this.currentAmount = chips[i];
                    this.amountInput = String.valueOf(chips[i]);
                    playSound(SoundEvents.UI_BUTTON_CLICK.get(), 1.4f);
                    return true;
                }
            }

            // Circular Keypad Clicks
            int radius = 15;
            int startY = y + 104;
            int colSpacing = 46;
            int rowSpacing = 36;
            int c1 = x + (devW / 2) - colSpacing;
            int c2 = x + (devW / 2);
            int c3 = x + (devW / 2) + colSpacing;

            String[][] keys = {
                    {"1", "2", "3"},
                    {"4", "5", "6"},
                    {"7", "8", "9"},
                    {"⌫", "0", "C"}
            };

            for (int r = 0; r < 4; r++) {
                int cy = startY + (r * rowSpacing);
                int[] cols = {c1, c2, c3};

                for (int c = 0; c < 3; c++) {
                    int cx = cols[c];
                    if (isMouseInCircle(mouseX, mouseY, cx, cy, radius)) {
                        handleKeypadInput(keys[r][c]);
                        return true;
                    }
                }
            }

            // [ ⚡ Cobrar con Contactless ]
            int btnW = 142;
            int btnH = 26;
            int btnX = x + (devW - btnW) / 2;
            int btnY = y + devH - 46;

            if (mouseX >= btnX && mouseX <= btnX + btnW && mouseY >= btnY && mouseY <= btnY + btnH) {
                if (currentAmount > 0) {
                    this.state = State.WAITING_NFC;
                    playSound(SoundEvents.NOTE_BLOCK_CHIME.get(), 1.2f);
                }
                return true;
            }
        } else if (state == State.WAITING_NFC) {
            int actionY = y + devH - 46;

            // Cancel button
            int cancelX = x + 14;
            int cancelW = 58;
            if (mouseX >= cancelX && mouseX <= cancelX + cancelW && mouseY >= actionY && mouseY <= actionY + 20) {
                this.state = State.KEYPAD;
                playSound(SoundEvents.UI_BUTTON_CLICK.get(), 1.0f);
                return true;
            }

            // Demo / Trigger NFC Tap
            AbstractClientPlayer customer = findNearbyPlayer();
            String demoText = (customer != null) ? "@" + customer.getGameProfile().getName() : "📱 Toque NFC";
            int demoW = font.width(demoText) + 16;
            int demoX = x + devW - demoW - 14;

            if (mouseX >= demoX && mouseX <= demoX + demoW && mouseY >= actionY && mouseY <= actionY + 20) {
                triggerNfcTap(customer != null ? customer.getGameProfile().getName() : "");
                return true;
            }
        } else if (state == State.RECEIPT) {
            // New sale button inside pass
            int passW = devW - 20;
            int passH = 210;
            int passX = x + 10;
            int passY = y + devH - (passH + 35);
            int btnW = 90;
            int btnH = 22;
            int btnX = passX + (passW - btnW) / 2;
            int btnY = passY + 144;

            if (mouseX >= btnX && mouseX <= btnX + btnW && mouseY >= btnY && mouseY <= btnY + btnH) {
                this.state = State.KEYPAD;
                this.amountInput = "5";
                this.currentAmount = 5;
                playSound(SoundEvents.UI_BUTTON_CLICK.get(), 1.2f);
                return true;
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void handleKeypadInput(String key) {
        playSound(SoundEvents.UI_BUTTON_CLICK.get(), 1.4f);

        if (key.equals("⌫")) {
            if (amountInput.length() > 0) {
                amountInput = amountInput.substring(0, amountInput.length() - 1);
            }
        } else if (key.equals("C")) {
            amountInput = "0";
        } else {
            if (amountInput.equals("0")) {
                amountInput = key;
            } else if (amountInput.length() < 6) {
                amountInput += key;
            }
        }

        try {
            this.currentAmount = amountInput.isEmpty() ? 0 : Integer.parseInt(amountInput);
        } catch (NumberFormatException e) {
            this.currentAmount = 0;
        }
    }

    private void triggerNfcTap(String customerName) {
        this.customerTarget = customerName.isEmpty() ? "@Steve (NFC)" : "@" + customerName;
        this.authCode = "#PP-" + (100000 + (int) (Math.random() * 900000));
        this.state = State.NFC_ANIMATING;
        this.nfcAnimStartTime = System.currentTimeMillis();
        this.soundStep = 0;

        // Process atomic payment via server networking
        PeraPayNetworking.sendToServer(BankActionPacket.posCharge(customerName, currentAmount, "Compra Tap to Pay"));
    }

    private AbstractClientPlayer findNearbyPlayer() {
        if (minecraft == null || minecraft.level == null || minecraft.player == null) return null;
        List<AbstractClientPlayer> players = minecraft.level.players();
        for (AbstractClientPlayer p : players) {
            if (!p.getUUID().equals(minecraft.player.getUUID()) && minecraft.player.distanceTo(p) <= 4.5f) {
                return p;
            }
        }
        return null;
    }

    // =========================================================================
    // GRAPHIC DRAWING HELPERS (APPLE GEOMETRY)
    // =========================================================================
    private boolean isMouseInCircle(double mx, double my, int cx, int cy, int radius) {
        double dx = mx - cx;
        double dy = my - cy;
        return (dx * dx + dy * dy) <= (radius * radius);
    }

    private void drawCircle(GuiGraphics g, int cx, int cy, int radius, int color) {
        for (int y = -radius; y <= radius; y++) {
            int dx = (int) Math.sqrt(radius * radius - y * y);
            g.fill(cx - dx, cy + y, cx + dx + 1, cy + y + 1, color);
        }
    }

    private void drawCircleOutline(GuiGraphics g, int cx, int cy, int radius, int color) {
        int points = 28;
        for (int i = 0; i < points; i++) {
            double a = (i * 2.0 * Math.PI) / points;
            int px = cx + (int) (Math.cos(a) * radius);
            int py = cy + (int) (Math.sin(a) * radius);
            g.fill(px, py, px + 1, py + 1, color);
        }
    }

    private void drawWaveArc(GuiGraphics g, int cx, int cy, int radius, int color) {
        int points = 16;
        for (int i = 0; i < points; i++) {
            double a = -Math.PI * 0.4 + (i * Math.PI * 0.8 / points);
            int px = cx + (int) (Math.cos(a) * radius);
            int py = cy + (int) (Math.sin(a) * radius);
            g.fill(px, py, px + 2, py + 2, color);
        }
    }

    private void drawRoundedRect(GuiGraphics g, int x, int y, int w, int h, int r, int color) {
        if (r <= 0) {
            g.fill(x, y, x + w, y + h, color);
            return;
        }
        r = Math.min(r, Math.min(w / 2, h / 2));
        g.fill(x + r, y, x + w - r, y + h, color);
        g.fill(x, y + r, x + r, y + h - r, color);
        g.fill(x + w - r, y + r, x + w, y + h - r, color);

        for (int cy = 0; cy < r; cy++) {
            int dx = (int) Math.sqrt(r * r - (r - cy - 1) * (r - cy - 1));
            int span = r - dx;
            g.fill(x + span, y + cy, x + r, y + cy + 1, color);
            g.fill(x + w - r, y + cy, x + w - span, y + cy + 1, color);
            g.fill(x + span, y + h - cy - 1, x + r, y + h - cy, color);
            g.fill(x + w - r, y + h - cy - 1, x + w - span, y + h - cy, color);
        }
    }

    private void drawRoundedOutline(GuiGraphics g, int x, int y, int w, int h, int r, int color) {
        g.fill(x + r, y, x + w - r, y + 1, color);
        g.fill(x + r, y + h - 1, x + w - r, y + h, color);
        g.fill(x, y + r, x + 1, y + h - r, color);
        g.fill(x + w - 1, y + r, x + w, y + h - r, color);
    }

    private void playSound(net.minecraft.sounds.SoundEvent sound, float pitch) {
        if (minecraft != null && minecraft.player != null) {
            minecraft.player.playSound(sound, 0.7f, pitch);
        }
    }
}
