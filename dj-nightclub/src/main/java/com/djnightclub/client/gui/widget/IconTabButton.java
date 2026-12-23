package com.djnightclub.client.gui.widget;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public class IconTabButton extends NeonButton {
   private final ItemStack icon;
   private final int count;

   public IconTabButton(int x, int y, int w, int h, ItemStack icon, int count, int accent, Runnable onPress) {
      super(x, y, w, h, () -> {
         return Component.empty();
      }, () -> {
         return accent;
      }, onPress);
      this.icon = icon;
      this.count = count;
   }

   protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      super.renderWidget(g, mouseX, mouseY, partialTick);
      int i = this.getX() + this.getWidth() / 2 - 15;
      int j = this.getY() + (this.getHeight() - 16) / 2;
      g.renderItem(this.icon, i, j);
      if (!this.active) {
         g.fill(i, j, i + 16, j + 16, -1609559528);
      }

      String s = String.valueOf(this.count);
      g.drawString(Minecraft.getInstance().font, s, i + 19, this.getY() + (this.getHeight() - 8) / 2, this.active ? -1512204 : -7695450, false);
   }
}
