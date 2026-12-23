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

public class Dropdown extends AbstractWidget {
   private static Dropdown open;
   private static final int ITEM_H = 13;
   private final Component name;
   private final List<Component> options;
   private final IntSupplier selected;
   private final IntConsumer onSelect;
   private final int accent;

   public Dropdown(int x, int y, int w, int h, Component name, List<Component> options, int accent, IntSupplier selected, IntConsumer onSelect) {
      super(x, y, w, h, name);
      this.name = name;
      this.options = options;
      this.selected = selected;
      this.onSelect = onSelect;
      this.accent = accent;
   }

   private Component current() {
      int i = this.selected.getAsInt();
      return (Component)(i >= 0 && i < this.options.size() ? (Component)this.options.get(i) : Component.empty());
   }

   public void onClick(double mouseX, double mouseY) {
      open = open == this ? null : this;
   }

   protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      Font font = Minecraft.getInstance().font;
      int i = this.getX();
      int j = this.getY();
      int k = this.getWidth();
      int l = this.getHeight();
      boolean flag = open == this;
      boolean flag1 = this.isHoveredOrFocused();
      g.fill(i, j, i + k, j + l, flag ? Theme.withAlpha(this.accent, 64) : (flag1 ? Theme.withAlpha(this.accent, 40) : -14868176));
      g.renderOutline(i, j, k, l, !flag && !flag1 ? Theme.mix(-11906456, this.accent, 0.35F) : this.accent);
      String s = flag ? "\u25b4" : "\u25be";
      int i1 = font.width(s);
      String s1 = font.plainSubstrByWidth(this.name.getString() + ": " + this.current().getString(), k - i1 - 10);
      g.drawString(font, s1, i + 4, j + (l - 8) / 2, !flag && !flag1 ? Theme.mix(-1512204, this.accent, 0.35F) : -1, false);
      g.drawString(font, s, i + k - i1 - 4, j + (l - 8) / 2, this.accent, false);
   }

   private Dropdown.Layout layout(int screenH) {
      int i = Math.max(1, this.options.size());
      int j = Minecraft.getInstance().screen != null ? Minecraft.getInstance().screen.width : Minecraft.getInstance().getWindow().getGuiScaledWidth();
      int k = i * 13 + 2;
      int l = screenH - 2 - (this.getY() + this.getHeight());
      int i1 = this.getY() - 2;
      if (k <= l) {
         return new Dropdown.Layout(this.getX(), this.getY() + this.getHeight(), 1, i, this.getWidth());
      } else if (k <= i1) {
         return new Dropdown.Layout(this.getX(), this.getY() - k, 1, i, this.getWidth());
      } else {
         int j1 = Math.max(l, i1);
         int k1 = Math.max(1, (j1 - 2) / 13);
         int l1 = (i + k1 - 1) / k1;
         k1 = (i + l1 - 1) / l1;
         int i2 = Math.max(40, Math.min(this.getWidth(), (j - 4) / l1));
         int j2 = Math.max(2, Math.min(this.getX(), j - 2 - l1 * i2));
         int k2 = k1 * 13 + 2;
         return new Dropdown.Layout(j2, l >= i1 ? this.getY() + this.getHeight() : this.getY() - k2, l1, k1, i2);
      }
   }

   public static void renderOpen(GuiGraphics g, int mouseX, int mouseY) {
      renderOpen(g, mouseX, mouseY, g.guiHeight());
   }

   public static void renderOpen(GuiGraphics g, int mouseX, int mouseY, int screenH) {
      Dropdown dropdown = open;
      if (dropdown != null) {
         if (!dropdown.visible) {
            open = null;
         } else {
            Font font = Minecraft.getInstance().font;
            g.pose().pushPose();
            g.pose().translate(0.0F, 0.0F, 400.0F);
            Dropdown.Layout dropdown$layout = dropdown.layout(screenH);
            int i = dropdown$layout.x();
            int j = dropdown$layout.y();
            int k = dropdown$layout.w();
            int l = dropdown$layout.h();
            int i1 = dropdown$layout.colW();
            g.fill(i, j, i + k, j + l, -267382247);
            g.renderOutline(i, j, k, l, dropdown.accent);

            for(int j1 = 1; j1 < dropdown$layout.cols(); ++j1) {
               g.fill(i + j1 * i1, j + 1, i + j1 * i1 + 1, j + l - 1, Theme.withAlpha(dropdown.accent, 96));
            }

            int j2 = dropdown.selected.getAsInt();

            for(int k1 = 0; k1 < dropdown.options.size(); ++k1) {
               int[] aint = dropdown$layout.item(k1);
               int l1 = aint[0];
               int i2 = aint[1];
               boolean flag = mouseX >= l1 && mouseX < l1 + i1 && mouseY >= i2 && mouseY < i2 + 13;
               if (k1 == j2) {
                  g.fill(l1 + 1, i2, l1 + i1 - 1, i2 + 13, Theme.withAlpha(dropdown.accent, 80));
               } else if (flag) {
                  g.fill(l1 + 1, i2, l1 + i1 - 1, i2 + 13, 687865855);
               }

               if (k1 == j2) {
                  g.fill(l1 + 1, i2, l1 + 3, i2 + 13, dropdown.accent);
               }

               String s = font.plainSubstrByWidth(((Component)dropdown.options.get(k1)).getString(), i1 - 16);
               g.drawString(font, s, l1 + 7, i2 + 3, k1 != j2 && !flag ? -1512204 : -1, false);
               if (k1 == j2) {
                  g.drawString(font, "\u2714", l1 + i1 - 4 - font.width("\u2714"), i2 + 3, dropdown.accent, false);
               }
            }

            g.pose().popPose();
         }
      }
   }

   public static boolean clickOpen(double mouseX, double mouseY, int screenH) {
      Dropdown dropdown = open;
      if (dropdown == null) {
         return false;
      } else {
         Dropdown.Layout dropdown$layout = dropdown.layout(screenH);
         open = null;

         for(int i = 0; i < dropdown.options.size(); ++i) {
            int[] aint = dropdown$layout.item(i);
            if (mouseX >= (double)aint[0] && mouseX < (double)(aint[0] + dropdown$layout.colW()) && mouseY >= (double)aint[1] && mouseY < (double)(aint[1] + 13)) {
               dropdown.playDownSound(Minecraft.getInstance().getSoundManager());
               dropdown.onSelect.accept(i);
               break;
            }
         }

         return true;
      }
   }

   public static boolean close() {
      boolean flag = open != null;
      open = null;
      return flag;
   }

   protected void updateWidgetNarration(NarrationElementOutput out) {
      out.add(NarratedElementType.TITLE, Component.empty().append(this.name).append(": ").append(this.current()));
   }

   private static record Layout(int x, int y, int cols, int rows, int colW) {
      int w() {
         return this.cols * this.colW;
      }

      int h() {
         return this.rows * 13 + 2;
      }

      int[] item(int i) {
         return new int[]{this.x + i / this.rows * this.colW, this.y + 1 + i % this.rows * 13};
      }
   }
}
