package com.djnightclub.client.gui.widget;

import com.djnightclub.client.gui.Theme;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

public class PatternPicker extends AbstractWidget {
   public static final int LABEL_H = 10;
   public static final int ROW_H = 44;
   public static final int MAX_COLS = 6;
   private static final int GAP = 3;
   private final Component title;
   private final List<Component> options;
   private final IntSupplier selected;
   private final IntConsumer onSelect;
   private final PatternPicker.Preview preview;
   private final int accent;

   public static int heightFor(int n) {
      int i = (n + 6 - 1) / 6;
      return i * 44 + (i - 1) * 3;
   }

   public PatternPicker(int x, int y, int w, int h, Component title, List<Component> options, int accent, IntSupplier selected, IntConsumer onSelect, PatternPicker.Preview preview) {
      super(x, y, w, h, title);
      this.title = title;
      this.options = options;
      this.selected = selected;
      this.onSelect = onSelect;
      this.preview = preview;
      this.accent = accent;
   }

   private int cols() {
      return Math.min(this.options.size(), 6);
   }

   private int cellW() {
      return (this.getWidth() - (this.cols() - 1) * 3) / this.cols();
   }

   private int cellAt(double mouseX, double mouseY) {
      int i = this.cellW();
      int j = (int)((mouseX - (double)this.getX()) / (double)(i + 3));
      int k = (int)((mouseY - (double)this.getY()) / 47.0D);
      if (j >= 0 && j < this.cols() && k >= 0 && !(mouseX - (double)this.getX() - (double)(j * (i + 3)) >= (double)i) && !(mouseY - (double)this.getY() - (double)(k * 47) >= 44.0D)) {
         int l = k * this.cols() + j;
         return l < this.options.size() ? l : -1;
      } else {
         return -1;
      }
   }

   public void onClick(double mouseX, double mouseY) {
      int i = this.cellAt(mouseX, mouseY);
      if (i >= 0) {
         this.onSelect.accept(i);
      }

   }

   protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      Font font = Minecraft.getInstance().font;
      double d0 = (double)(System.currentTimeMillis() % 3600000L) / 1000.0D;
      int i = this.cellW();
      int j = 44;
      int k = this.selected.getAsInt();
      int l = this.isHovered() ? this.cellAt((double)mouseX, (double)mouseY) : -1;

      for(int i1 = 0; i1 < this.options.size(); ++i1) {
         int j1 = this.getX() + i1 % this.cols() * (i + 3);
         int k1 = this.getY() + i1 / this.cols() * 47;
         boolean flag = i1 == k;
         boolean flag1 = i1 == l;
         g.fill(j1, k1, j1 + i, k1 + j, flag ? Theme.withAlpha(this.accent, 48) : (flag1 ? 553648127 : -15855593));
         g.renderOutline(j1, k1, i, j, flag ? this.accent : (flag1 ? Theme.mix(-11906456, this.accent, 0.5F) : -13354420));
         int l1 = j1 + 3;
         int i2 = k1 + 3;
         int j2 = i - 6;
         int k2 = j - 10 - 6;
         g.fill(l1, i2, l1 + j2, i2 + k2, -16382198);
         g.enableScissor(l1, i2, l1 + j2, i2 + k2);
         this.preview.draw(g, i1, l1, i2, j2, k2, d0);
         g.disableScissor();
         String s = ((Component)this.options.get(i1)).getString();
         String s1 = font.plainSubstrByWidth(s, i - 4);
         if (flag1 && !s1.equals(s) && Minecraft.getInstance().screen != null) {
            Minecraft.getInstance().screen.setTooltipForNextRenderPass(List.of(((Component)this.options.get(i1)).getVisualOrderText()));
         }

         g.drawString(font, s1, j1 + (i - font.width(s1)) / 2, k1 + j - 10, flag ? -1 : (flag1 ? -1512204 : -7695450), false);
      }

   }

   protected void updateWidgetNarration(NarrationElementOutput out) {
      int i = this.selected.getAsInt();
      out.add(NarratedElementType.TITLE, Component.empty().append(this.title).append(": ").append((Component)(i >= 0 && i < this.options.size() ? (Component)this.options.get(i) : Component.empty())));
   }

   @FunctionalInterface
   public interface Preview {
      void draw(GuiGraphics var1, int var2, int var3, int var4, int var5, int var6, double var7);
   }
}
