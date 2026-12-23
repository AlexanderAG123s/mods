package com.djnightclub.client.gui.widget;

import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;
import java.util.function.DoubleSupplier;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

public class NeonSlider extends AbstractWidget {
   private final DoubleSupplier source;
   private final DoubleConsumer onChange;
   private final Runnable onCommit;
   private final DoubleFunction<String> formatter;
   private final int accent;
   private Supplier<String> label;
   private boolean dragging;
   private double value;
   private boolean centerMark;

   public NeonSlider(int x, int y, int w, int h, String label, int accent, DoubleSupplier source, DoubleConsumer onChange, Runnable onCommit, DoubleFunction<String> formatter) {
      super(x, y, w, h, Component.literal(label));
      this.label = () -> {
         return label;
      };
      this.accent = accent;
      this.source = source;
      this.onChange = onChange;
      this.onCommit = onCommit;
      this.formatter = formatter;
      this.value = source.getAsDouble();
   }

   public NeonSlider dynamicLabel(Supplier<String> supplier) {
      this.label = supplier;
      return this;
   }

   public NeonSlider tooltip(Component text) {
      this.setTooltip(Tooltip.create(text));
      return this;
   }

   public NeonSlider centerMark() {
      this.centerMark = true;
      return this;
   }

   public static String percent(double v) {
      return Math.round(v * 100.0D) + "%";
   }

   private int trackX0() {
      Font font = Minecraft.getInstance().font;
      String s = this.label.get();
      return this.getX() + (s.isEmpty() ? 2 : font.width(s) + 6);
   }

   private int trackX1() {
      Font font = Minecraft.getInstance().font;
      if (this.formatter == null) {
         return this.getX() + this.getWidth() - 2;
      } else {
         int i = 0;

         for(double d0 = 0.0D; d0 <= 1.0001D; d0 += 0.25D) {
            i = Math.max(i, font.width(this.formatter.apply(d0)));
         }

         return this.getX() + this.getWidth() - i - 6;
      }
   }

   protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      if (!this.dragging) {
         this.value = Mth.clamp(this.source.getAsDouble(), 0.0D, 1.0D);
      }

      Font font = Minecraft.getInstance().font;
      int i = this.getX();
      int j = this.getY();
      int k = this.getWidth();
      int l = this.getHeight();
      int i1 = j + l / 2;
      String s = this.label.get();
      if (!s.isEmpty()) {
         g.drawString(font, s, i, i1 - 4, -7695450, false);
      }

      int j1 = this.trackX0();
      int k1 = this.trackX1();
      g.fill(j1, i1 - 2, k1, i1 + 2, -15724006);
      g.renderOutline(j1, i1 - 2, k1 - j1, 4, -13354420);
      int l1 = j1 + (int)Math.round(this.value * (double)(k1 - j1));
      if (this.centerMark) {
         g.fill((j1 + k1) / 2, i1 - 4, (j1 + k1) / 2 + 1, i1 + 4, -11906456);
      }

      g.fill(j1 + 1, i1 - 1, l1, i1 + 1, this.accent);
      boolean flag = this.isHoveredOrFocused() || this.dragging;
      g.fill(l1 - 3, j + 1, l1 + 3, j + l - 1, flag ? -1 : -3090718);
      g.fill(l1 - 1, j + 2, l1 + 1, j + l - 2, this.accent);
      if (this.formatter != null) {
         String s1 = this.formatter.apply(this.value);
         g.drawString(font, s1, i + k - font.width(s1), i1 - 4, flag ? -1512204 : -7695450, false);
      }

   }

   private void setFromMouse(double mouseX) {
      int i = this.trackX0();
      int j = this.trackX1();
      this.setValue((mouseX - (double)i) / (double)Math.max(1, j - i));
   }

   private void setValue(double v) {
      double d0 = Mth.clamp(v, 0.0D, 1.0D);
      if (d0 != this.value) {
         this.value = d0;
         this.onChange.accept(this.value);
      }

   }

   public void onClick(double mouseX, double mouseY) {
      this.dragging = true;
      this.setFromMouse(mouseX);
   }

   protected void onDrag(double mouseX, double mouseY, double dx, double dy) {
      this.setFromMouse(mouseX);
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
         this.setValue(this.value + Math.signum(scrollY) * 0.02D);
         this.onCommit.run();
         return true;
      }
   }

   public boolean keyPressed(int key, int scan, int mods) {
      if (!this.isFocused()) {
         return false;
      } else if (key != 263 && key != 264) {
         if (key != 262 && key != 265) {
            return false;
         } else {
            this.setValue(this.value + 0.05D);
            this.onCommit.run();
            return true;
         }
      } else {
         this.setValue(this.value - 0.05D);
         this.onCommit.run();
         return true;
      }
   }

   protected void updateWidgetNarration(NarrationElementOutput out) {
      out.add(NarratedElementType.TITLE, Component.literal((String)this.label.get() + " " + percent(this.value)));
   }
}
