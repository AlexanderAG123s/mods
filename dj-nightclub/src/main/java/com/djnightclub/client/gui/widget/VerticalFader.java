package com.djnightclub.client.gui.widget;

import com.djnightclub.client.gui.Theme;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

public class VerticalFader extends AbstractWidget {
   private static final int CAP = 7;
   private final int accent;
   private final DoubleSupplier source;
   private final DoubleConsumer onChange;
   private final Runnable onCommit;
   private boolean dragging;
   private double value;

   public VerticalFader(int x, int y, int w, int h, String label, int accent, DoubleSupplier source, DoubleConsumer onChange, Runnable onCommit) {
      super(x, y, w, h, Component.literal(label));
      this.accent = accent;
      this.source = source;
      this.onChange = onChange;
      this.onCommit = onCommit;
      this.value = source.getAsDouble();
   }

   protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      if (!this.dragging) {
         this.value = Mth.clamp(this.source.getAsDouble(), 0.0D, 1.0D);
      }

      int i = this.getX();
      int j = this.getY();
      int k = this.getWidth();
      int l = this.getHeight();
      int i1 = i + k / 2;
      g.fill(i1 - 2, j, i1 + 2, j + l, -16316404);
      g.renderOutline(i1 - 2, j, 4, l, -13354420);

      for(int j1 = 0; j1 <= 10; ++j1) {
         int k1 = j + 3 + (l - 7) * j1 / 10;
         g.fill(i, k1, i + 2, k1 + 1, -11906456);
         g.fill(i + k - 2, k1, i + k, k1 + 1, -11906456);
      }

      int l1 = j + (int)Math.round((1.0D - this.value) * (double)(l - 7));
      g.fill(i1 - 1, l1 + 3, i1 + 1, j + l - 1, Theme.withAlpha(this.accent, 144));
      boolean flag = this.isHoveredOrFocused() || this.dragging;
      g.fill(i + 1, l1, i + k - 1, l1 + 7, flag ? -1 : -3617062);
      g.fill(i + 1, l1 + 3, i + k - 1, l1 + 3 + 1, this.accent);
   }

   private void setFromMouse(double mouseY) {
      double d0 = 1.0D - (mouseY - (double)this.getY() - 3.5D) / (double)Math.max(1, this.getHeight() - 7);
      this.set(d0);
   }

   private void set(double v) {
      double d0 = Mth.clamp(v, 0.0D, 1.0D);
      if (d0 != this.value) {
         this.value = d0;
         this.onChange.accept(this.value);
      }

   }

   public void onClick(double mouseX, double mouseY) {
      this.dragging = true;
      this.setFromMouse(mouseY);
   }

   protected void onDrag(double mouseX, double mouseY, double dx, double dy) {
      this.setFromMouse(mouseY);
   }

   public void onRelease(double mouseX, double mouseY) {
      if (this.dragging) {
         this.dragging = false;
         this.onCommit.run();
      }

   }

   @Override
   public boolean mouseScrolled(double mouseX, double mouseY, double scrollY) {
      if (!this.isMouseOver(mouseX, mouseY)) {
         return false;
      } else {
         this.set(this.value + Math.signum(scrollY) * 0.03D);
         this.onCommit.run();
         return true;
      }
   }

   public boolean keyPressed(int key, int scan, int mods) {
      if (!this.isFocused()) {
         return false;
      } else {
         if (key == 265) {
            this.set(this.value + 0.05D);
         } else {
            if (key != 264) {
               return false;
            }

            this.set(this.value - 0.05D);
         }

         this.onCommit.run();
         return true;
      }
   }

   protected void updateWidgetNarration(NarrationElementOutput out) {
      out.add(NarratedElementType.TITLE, Component.literal(this.getMessage().getString() + " " + Math.round(this.value * 100.0D) + "%"));
   }
}
