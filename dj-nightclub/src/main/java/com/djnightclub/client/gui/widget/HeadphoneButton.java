package com.djnightclub.client.gui.widget;

import java.util.function.BooleanSupplier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

public class HeadphoneButton extends AbstractButton {
   private final int accent;
   private final BooleanSupplier on;
   private final Runnable onPress;

   public HeadphoneButton(int x, int y, int accent, BooleanSupplier on, Runnable onPress, Component tooltip) {
      super(x, y, 18, 13, Component.translatable("dj_nightclub.gui.cue"));
      this.accent = accent;
      this.on = on;
      this.onPress = onPress;
      this.setTooltip(Tooltip.create(tooltip));
   }

   public void onPress() {
      this.onPress.run();
   }

   protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      boolean flag = this.on.getAsBoolean();
      int i = this.getX();
      int j = this.getY();
      int k = this.getWidth();
      int l = this.getHeight();
      int i1 = flag ? this.accent & 16777215 | 1426063360 : (this.isHoveredOrFocused() ? 1090519039 : 553648127);
      g.fill(i, j, i + k, j + l, i1);
      g.renderOutline(i, j, k, l, flag ? this.accent : -12959664);
      int j1 = flag ? -1 : (this.isHoveredOrFocused() ? -2564632 : -7696224);
      int k1 = i + k / 2;
      g.fill(k1 - 3, j + 2, k1 + 3, j + 3, j1);
      g.fill(k1 - 5, j + 3, k1 - 3, j + 4, j1);
      g.fill(k1 + 3, j + 3, k1 + 5, j + 4, j1);
      g.fill(k1 - 6, j + 4, k1 - 5, j + 7, j1);
      g.fill(k1 + 5, j + 4, k1 + 6, j + 7, j1);
      g.fill(k1 - 7, j + 7, k1 - 4, j + 11, j1);
      g.fill(k1 + 4, j + 7, k1 + 7, j + 11, j1);
      if (flag) {
         g.fill(k1 - 6, j + 8, k1 - 5, j + 10, this.accent);
         g.fill(k1 + 5, j + 8, k1 + 6, j + 10, this.accent);
      }

   }

   protected void updateWidgetNarration(NarrationElementOutput out) {
      out.add(NarratedElementType.TITLE, this.getMessage());
   }
}
