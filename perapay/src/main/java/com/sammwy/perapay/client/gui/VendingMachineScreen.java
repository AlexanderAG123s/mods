package com.sammwy.perapay.client.gui;

import com.sammwy.perapay.block.VendingMachineBlockEntity;
import com.sammwy.perapay.network.PeraPayNetworking;
import com.sammwy.perapay.network.VendingActionPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public class VendingMachineScreen extends Screen {

    private final VendingMachineBlockEntity be;
    private int leftPos;
    private int topPos;
    private final int imageWidth = 260;
    private final int imageHeight = 210;

    public VendingMachineScreen(VendingMachineBlockEntity be) {
        super(Component.literal("Expendedora NFC"));
        this.be = be;
    }

    @Override
    protected void init() {
        super.init();
        this.leftPos = (this.width - this.imageWidth) / 2;
        this.topPos = (this.height - this.imageHeight) / 2;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);

        int x = this.leftPos;
        int y = this.topPos;

        // Main Frosted Container
        g.fill(x, y, x + imageWidth, y + imageHeight, 0xEE111418);
        // Header Bar
        g.fill(x, y, x + imageWidth, y + 28, 0xFF1B1E26);
        // Outline
        drawOutline(g, x, y, imageWidth, imageHeight, 0xFF2D3340);

        // Header Text
        g.drawString(this.font, "🏪 Expendedora Contactless NFC", x + 10, y + 8, 0xFFFFFFFF, false);
        g.drawString(this.font, "PeraPay Tap-to-Pay", x + 10, y + 18, 0xFF8E8E93, false);

        // Close button
        boolean closeHover = mouseX >= x + imageWidth - 22 && mouseX <= x + imageWidth - 8 && mouseY >= y + 6 && mouseY <= y + 20;
        g.fill(x + imageWidth - 22, y + 6, x + imageWidth - 8, y + 20, closeHover ? 0xFFFF453A : 0xFF2C2C2E);
        g.drawCenteredString(this.font, "✕", x + imageWidth - 15, y + 8, 0xFFFFFFFF);

        // Render 8 Slots (2 rows of 4)
        boolean isOwner = (be.ownerUUID != null && Minecraft.getInstance().player != null && be.ownerUUID.equals(Minecraft.getInstance().player.getUUID())) || (Minecraft.getInstance().player != null && Minecraft.getInstance().player.hasPermissions(2));

        ItemStack hoveredStack = ItemStack.EMPTY;

        for (int i = 0; i < VendingMachineBlockEntity.SLOTS; i++) {
            int col = i % 4;
            int row = i / 4;
            int slotX = x + 10 + col * 60;
            int slotY = y + 34 + row * 76;

            // Slot Card
            boolean cardHover = mouseX >= slotX && mouseX <= slotX + 56 && mouseY >= slotY && mouseY <= slotY + 70;
            g.fill(slotX, slotY, slotX + 56, slotY + 70, cardHover ? 0xFF20242E : 0xFF181B22);
            drawOutline(g, slotX, slotY, 56, 70, 0xFF2A2F3C);

            ItemStack stack = be.getItems().get(i);
            int price = be.getPrice(i);

            // Item Display Frame
            int itemBoxX = slotX + 19;
            int itemBoxY = slotY + 6;
            g.fill(itemBoxX - 2, itemBoxY - 2, itemBoxX + 18, itemBoxY + 18, 0xFF0E1014);
            drawOutline(g, itemBoxX - 2, itemBoxY - 2, 20, 20, 0xFF353C4C);

            if (!stack.isEmpty()) {
                g.renderItem(stack, itemBoxX, itemBoxY);
                g.renderItemDecorations(this.font, stack, itemBoxX, itemBoxY);

                if (mouseX >= itemBoxX && mouseX <= itemBoxX + 16 && mouseY >= itemBoxY && mouseY <= itemBoxY + 16) {
                    hoveredStack = stack;
                }
            } else {
                g.drawCenteredString(this.font, "·", slotX + 28, slotY + 10, 0xFF555555);
            }

            // Price Tag
            g.drawCenteredString(this.font, price + " 🟩", slotX + 28, slotY + 28, 0xFFFFD60A);

            if (!isOwner) {
                // Customer Mode: Buy Button
                if (!stack.isEmpty()) {
                    boolean btnHover = mouseX >= slotX + 4 && mouseX <= slotX + 52 && mouseY >= slotY + 42 && mouseY <= slotY + 64;
                    g.fill(slotX + 4, slotY + 42, slotX + 52, slotY + 64, btnHover ? 0xFF34C759 : 0xFF248A3D);
                    g.drawCenteredString(this.font, "⚡ Pagar", slotX + 28, slotY + 48, 0xFFFFFFFF);
                } else {
                    g.fill(slotX + 4, slotY + 42, slotX + 52, slotY + 64, 0xFF23252A);
                    g.drawCenteredString(this.font, "Agotado", slotX + 28, slotY + 48, 0xFF636366);
                }
            } else {
                // Owner Mode: Price Adjustment & Restock / Withdraw
                // [-] Price [+]
                boolean minusHover = mouseX >= slotX + 3 && mouseX <= slotX + 15 && mouseY >= slotY + 40 && mouseY <= slotY + 52;
                g.fill(slotX + 3, slotY + 40, slotX + 15, slotY + 52, minusHover ? 0xFF3A3E4B : 0xFF2A2D36);
                g.drawCenteredString(this.font, "-", slotX + 9, slotY + 41, 0xFFFFFFFF);

                boolean plusHover = mouseX >= slotX + 41 && mouseX <= slotX + 53 && mouseY >= slotY + 40 && mouseY <= slotY + 52;
                g.fill(slotX + 41, slotY + 40, slotX + 53, slotY + 52, plusHover ? 0xFF3A3E4B : 0xFF2A2D36);
                g.drawCenteredString(this.font, "+", slotX + 47, slotY + 41, 0xFFFFFFFF);

                // [📥 In] [📤 Out]
                boolean inHover = mouseX >= slotX + 4 && mouseX <= slotX + 26 && mouseY >= slotY + 55 && mouseY <= slotY + 67;
                g.fill(slotX + 4, slotY + 55, slotX + 26, slotY + 67, inHover ? 0xFF0A84FF : 0xFF0058B8);
                g.drawCenteredString(this.font, "📥", slotX + 15, slotY + 56, 0xFFFFFFFF);

                boolean outHover = mouseX >= slotX + 30 && mouseX <= slotX + 52 && mouseY >= slotY + 55 && mouseY <= slotY + 67;
                g.fill(slotX + 30, slotY + 55, slotX + 52, slotY + 67, outHover ? 0xFFFF453A : 0xFFB8241B);
                g.drawCenteredString(this.font, "📤", slotX + 41, slotY + 56, 0xFFFFFFFF);
            }
        }

        // Bottom Footer Bar
        int footerY = y + imageHeight - 24;
        g.fill(x, footerY, x + imageWidth, y + imageHeight, 0xFF14171E);
        drawOutline(g, x, footerY, imageWidth, 24, 0xFF242934);

        if (isOwner) {
            String biz = (be.businessId != null && !be.businessId.isEmpty()) ? "Negocio: #" + be.businessId : "Personal: @" + be.ownerName;
            g.drawString(this.font, biz, x + 8, footerY + 7, 0xFF8E8E93, false);

            String earnings = "Recaudo: " + be.totalEarnings + " 🟩";
            g.drawString(this.font, earnings, x + 110, footerY + 7, 0xFFFFD60A, false);

            if (be.totalEarnings > 0) {
                boolean collectHover = mouseX >= x + imageWidth - 65 && mouseX <= x + imageWidth - 6 && mouseY >= footerY + 4 && mouseY <= footerY + 20;
                g.fill(x + imageWidth - 65, footerY + 4, x + imageWidth - 6, footerY + 20, collectHover ? 0xFF30D158 : 0xFF248A3D);
                g.drawCenteredString(this.font, "Retirar", x + imageWidth - 35, footerY + 7, 0xFFFFFFFF);
            }
        } else {
            String ownerText = (be.businessId != null && !be.businessId.isEmpty()) ? "Operado por #" + be.businessId : "Vendedor: @" + be.ownerName;
            g.drawString(this.font, ownerText, x + 8, footerY + 7, 0xFF8E8E93, false);
            g.drawString(this.font, "NFC Contactless Activo", x + imageWidth - 110, footerY + 7, 0xFF30D158, false);
        }

        // Render Tooltip on top if hovering an item
        if (!hoveredStack.isEmpty()) {
            g.renderTooltip(this.font, hoveredStack, mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);

        int x = this.leftPos;
        int y = this.topPos;

        // Close button
        if (mouseX >= x + imageWidth - 22 && mouseX <= x + imageWidth - 8 && mouseY >= y + 6 && mouseY <= y + 20) {
            this.onClose();
            return true;
        }

        boolean isOwner = (be.ownerUUID != null && Minecraft.getInstance().player != null && be.ownerUUID.equals(Minecraft.getInstance().player.getUUID())) || (Minecraft.getInstance().player != null && Minecraft.getInstance().player.hasPermissions(2));

        for (int i = 0; i < VendingMachineBlockEntity.SLOTS; i++) {
            int col = i % 4;
            int row = i / 4;
            int slotX = x + 10 + col * 60;
            int slotY = y + 34 + row * 76;

            if (!isOwner) {
                // Customer Click Buy
                if (mouseX >= slotX + 4 && mouseX <= slotX + 52 && mouseY >= slotY + 42 && mouseY <= slotY + 64) {
                    if (!be.getItems().get(i).isEmpty()) {
                        PeraPayNetworking.sendToServer(VendingActionPacket.buy(be.getBlockPos(), i));
                        return true;
                    }
                }
            } else {
                // Owner Click Minus Price
                if (mouseX >= slotX + 3 && mouseX <= slotX + 15 && mouseY >= slotY + 40 && mouseY <= slotY + 52) {
                    int p = Math.max(1, be.getPrice(i) - (hasShiftDown() ? 5 : 1));
                    PeraPayNetworking.sendToServer(VendingActionPacket.setPrice(be.getBlockPos(), i, p));
                    return true;
                }
                // Owner Click Plus Price
                if (mouseX >= slotX + 41 && mouseX <= slotX + 53 && mouseY >= slotY + 40 && mouseY <= slotY + 52) {
                    int p = be.getPrice(i) + (hasShiftDown() ? 5 : 1);
                    PeraPayNetworking.sendToServer(VendingActionPacket.setPrice(be.getBlockPos(), i, p));
                    return true;
                }
                // Owner Click Restock [📥]
                if (mouseX >= slotX + 4 && mouseX <= slotX + 26 && mouseY >= slotY + 55 && mouseY <= slotY + 67) {
                    PeraPayNetworking.sendToServer(VendingActionPacket.restock(be.getBlockPos(), i));
                    return true;
                }
                // Owner Click Withdraw [📤]
                if (mouseX >= slotX + 30 && mouseX <= slotX + 52 && mouseY >= slotY + 55 && mouseY <= slotY + 67) {
                    PeraPayNetworking.sendToServer(VendingActionPacket.withdrawStock(be.getBlockPos(), i));
                    return true;
                }
            }
        }

        // Owner Collect Earnings
        int footerY = y + imageHeight - 24;
        if (isOwner && be.totalEarnings > 0) {
            if (mouseX >= x + imageWidth - 65 && mouseX <= x + imageWidth - 6 && mouseY >= footerY + 4 && mouseY <= footerY + 20) {
                PeraPayNetworking.sendToServer(VendingActionPacket.collectEarnings(be.getBlockPos()));
                return true;
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void drawOutline(GuiGraphics g, int x, int y, int width, int height, int color) {
        g.fill(x, y, x + width, y + 1, color);
        g.fill(x, y + height - 1, x + width, y + height, color);
        g.fill(x, y, x + 1, y + height, color);
        g.fill(x + width - 1, y, x + width, y + height, color);
    }
}

