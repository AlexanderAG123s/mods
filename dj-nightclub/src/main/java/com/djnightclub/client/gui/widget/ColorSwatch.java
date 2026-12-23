package com.djnightclub.client.gui.widget;

import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

public class ColorSwatch extends AbstractWidget {
   private final int color;
   private final IntSupplier current;
   private final IntConsumer onPick;

   public ColorSwatch(int x, int y, int size, int color, IntSupplier current, IntConsumer onPick) {
      super(x, y, size, size, Component.literal(String.format("#%06X", color)));
      this.color = color;
      this.current = current;
      this.onPick = onPick;
   }

   protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      int i = this.getX();
      int j = this.getY();
      int k = this.getWidth();
      boolean flag = (this.current.getAsInt() & 16777215) == this.color;
      g.fill(i, j, i + k, j + k, !flag && !this.isHoveredOrFocused() ? -16777216 : -1);
      g.fill(i + 1, j + 1, i + k - 1, j + k - 1, -16777216 | this.color);
      if (flag) {
         g.fill(i + k / 2 - 1, j + k / 2 - 1, i + k / 2 + 1, j + k / 2 + 1, -16777216);
      }

   }

   public void onClick(double mouseX, double mouseY) {
      this.onPick.accept(this.color);
   }

   protected void updateWidgetNarration(NarrationElementOutput out) {
      out.add(NarratedElementType.TITLE, this.getMessage());
   }
}
