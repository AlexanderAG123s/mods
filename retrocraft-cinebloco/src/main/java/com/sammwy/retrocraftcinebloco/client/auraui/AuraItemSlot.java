package com.sammwy.retrocraftcinebloco.client.auraui;

import net.minecraft.world.item.ItemStack;

public class AuraItemSlot extends AuraComponent<AuraItemSlot> {

    private ItemStack stack = ItemStack.EMPTY;
    private int slotSize = 24;
    private float itemScale = 1.0f;
    private boolean showCount = true;
    private boolean drawBackground = true;

    public AuraItemSlot(ItemStack stack) {
        this.stack = stack;
        this.width = slotSize;
        this.height = slotSize;
    }

    public AuraItemSlot item(ItemStack stack) {
        this.stack = stack != null ? stack : ItemStack.EMPTY;
        return this;
    }

    public AuraItemSlot size(int size) {
        this.slotSize = size;
        this.width = size;
        this.height = size;
        return this;
    }

    public AuraItemSlot scale(float scale) {
        this.itemScale = scale;
        return this;
    }

    public AuraItemSlot showCount(boolean show) {
        this.showCount = show;
        return this;
    }

    public AuraItemSlot background(boolean draw) {
        this.drawBackground = draw;
        return this;
    }

    public ItemStack getItem() {
        return stack;
    }

    @Override
    public void render(AuraCanvas canvas, float partialTick) {
        if (!visible) return;

        if (drawBackground) {
            int bg = hovered ? AuraTheme.BG_CARD_HOVER : AuraTheme.BG_INPUT;
            canvas.drawRoundedRect(x, y, width, height, AuraTheme.RADIUS_SM, bg);
            canvas.drawRoundedOutline(x, y, width, height, AuraTheme.RADIUS_SM, 1, hovered ? AuraTheme.ACCENT_BLUE : AuraTheme.BORDER_SUBTLE);
        }

        if (!stack.isEmpty()) {
            int itemX = x + (width - 16) / 2;
            int itemY = y + (height - 16) / 2;
            canvas.drawItem(stack, itemX, itemY, itemScale);

            if (showCount && stack.getCount() > 1) {
                String countStr = String.valueOf(stack.getCount());
                canvas.drawText(countStr, x + width - 2, y + height - 7, 0xFFFFFFFF, 0.65f, true, true);
            }
        }
    }
}
