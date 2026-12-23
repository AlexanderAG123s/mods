package com.djnightclub.client.gui.widget;

import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;
import java.util.function.DoubleSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

public class Knob extends AbstractWidget {
   private static final double START = Math.toRadians(135.0D);
   private static final double SWEEP = Math.toRadians(270.0D);
   private static final int BAR_H = 64;
   private final String label;
   private final int accent;
   private final DoubleSupplier source;
   private final DoubleConsumer onChange;
   private final Runnable onCommit;
   private final DoubleFunction<String> formatter;
   private final double defaultValue;
   private final boolean bipolar;
   private boolean dragging;
   private double value;
   private double dragStartY;
   private double dragStartValue;
   private long lastClick;

   public Knob(int x, int y, int size, String label, int accent, double defaultValue, boolean bipolar, DoubleSupplier source, DoubleConsumer onChange, Runnable onCommit, DoubleFunction<String> formatter) {
      super(x, y, size, size, Component.literal(label));
      this.label = label;
      this.accent = accent;
      this.defaultValue = defaultValue;
      this.bipolar = bipolar;
      this.source = source;
      this.onChange = onChange;
      this.onCommit = onCommit;
      this.formatter = formatter;
      this.value = source.getAsDouble();
   }

   public Knob tooltip(Component text) {
      this.setTooltip(Tooltip.create(text));
      return this;
   }

   protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      if (!this.dragging) {
         this.value = Mth.clamp(this.source.getAsDouble(), 0.0D, 1.0D);
      }

      int i = this.getWidth();
      float f = (float)this.getX() + (float)i / 2.0F;
      float f1 = (float)this.getY() + (float)i / 2.0F;
      float f2 = (float)i / 2.0F;
      boolean flag = this.isHoveredOrFocused() || this.dragging;

      for(int j = 0; j < i; ++j) {
         float f3 = (float)j + 0.5F - f2;
         int k = (int)Math.floor(Math.sqrt((double)Math.max(0.0F, f2 * f2 - f3 * f3)));
         int l = j < i / 2 ? -13946816 : -14933973;
         g.fill((int)(f - (float)k), this.getY() + j, (int)(f + (float)k), this.getY() + j + 1, l);
      }

      int l1 = Math.max(16, i * 2);
      double d2 = this.bipolar ? 0.5D : 0.0D;

      for(int i2 = 0; i2 <= l1; ++i2) {
         double d0 = (double)i2 / (double)l1;
         double d1 = START + SWEEP * d0;
         int j1 = (int)Math.floor((double)f + Math.cos(d1) * ((double)f2 + 1.2D));
         int k1 = (int)Math.floor((double)f1 + Math.sin(d1) * ((double)f2 + 1.2D));
         boolean flag1 = this.bipolar ? d0 >= Math.min(d2, this.value) && d0 <= Math.max(d2, this.value) : d0 <= this.value;
         g.fill(j1, k1, j1 + 1, k1 + 1, flag1 ? this.accent : -12959664);
      }

      double d3 = START + SWEEP * this.value;

      for(float f4 = 0.25F; f4 <= 0.95F; f4 += 0.08F) {
         int j2 = (int)Math.floor((double)f + Math.cos(d3) * (double)f2 * (double)f4);
         int i1 = (int)Math.floor((double)f1 + Math.sin(d3) * (double)f2 * (double)f4);
         g.fill(j2, i1, j2 + 1, i1 + 1, flag ? -1 : -2564632);
      }

      if (this.dragging) {
         this.renderDragBar(g, f);
      } else {
         if (flag && this.formatter != null) {
            Font font = Minecraft.getInstance().font;
            String s = this.formatter.apply(this.value);
            g.pose().pushPose();
            g.pose().translate(0.0F, 0.0F, 200.0F);
            int k2 = font.width(s);
            int l2 = (int)f - k2 / 2;
            int i3 = this.getY() - 10;
            g.fill(l2 - 2, i3 - 1, l2 + k2 + 2, i3 + 9, -536870912);
            g.drawString(font, s, l2, i3, this.accent, false);
            g.pose().popPose();
         }

      }
   }

   private void renderDragBar(GuiGraphics g, float cx) {
      Font font = Minecraft.getInstance().font;
      int i = (int)Math.round(this.dragStartY - (1.0D - this.dragStartValue) * 64.0D);
      int j = (int)cx - 8;
      int k = (int)cx + 8;
      g.pose().pushPose();
      g.pose().translate(0.0F, 0.0F, 300.0F);
      g.fill(j - 1, i - 7, k + 1, i + 64 + 7, -267843056);
      g.renderOutline(j - 1, i - 7, k - j + 2, 78, this.accent);
      g.fill((int)cx - 1, i, (int)cx + 1, i + 64 + 1, -14012612);

      for(int l = 0; l <= 10; ++l) {
         int i1 = i + l * 64 / 10;
         int j1 = l == 5 && this.bipolar ? 6 : (l % 5 == 0 ? 4 : 2);
         int k1 = l == 5 && this.bipolar ? -1 : -10854288;
         g.fill(j + 1, i1, j + 1 + j1, i1 + 1, k1);
         g.fill(k - 1 - j1, i1, k - 1, i1 + 1, k1);
      }

      int j2 = i + (int)Math.round((1.0D - this.value) * 64.0D);
      int k2 = this.bipolar ? i + 32 : i + 64;
      g.fill((int)cx - 1, Math.min(k2, j2), (int)cx + 1, Math.max(k2, j2) + 1, this.accent);
      g.fill(j + 2, j2 - 4, k - 2, j2 + 5, -15855594);
      g.fill(j + 3, j2 - 3, k - 3, j2 + 4, -3551269);
      g.fill(j + 3, j2 - 3, k - 3, j2 - 2, -854792);
      g.fill(j + 3, j2, k - 3, j2 + 1, this.accent);
      g.fill(j + 4, j2 + 2, k - 4, j2 + 3, -7696224);
      if (this.formatter != null) {
         String s = this.label + " " + (String)this.formatter.apply(this.value);
         int l2 = font.width(s);
         int l1 = (int)cx - l2 / 2;
         int i2 = i - 18;
         g.fill(l1 - 2, i2 - 1, l1 + l2 + 2, i2 + 9, -268435456);
         g.drawString(font, s, l1, i2, this.accent, false);
      }

      g.pose().popPose();
   }

   public void reset() {
      this.set(this.defaultValue);
      this.onCommit.run();
   }

   private void set(double v) {
      double d0 = Mth.clamp(v, 0.0D, 1.0D);
      if (Math.abs(d0 - 0.5D) < 0.015D && this.bipolar) {
         d0 = 0.5D;
      }

      if (d0 != this.value) {
         this.value = d0;
         this.onChange.accept(this.value);
      }

   }

   public void onClick(double mouseX, double mouseY) {
      long i = System.currentTimeMillis();
      if (i - this.lastClick < 300L) {
         this.set(this.defaultValue);
         this.onCommit.run();
         this.lastClick = 0L;
      } else {
         this.lastClick = i;
         this.dragging = true;
         this.dragStartY = mouseY;
         this.dragStartValue = this.value;
      }
   }

   protected void onDrag(double mouseX, double mouseY, double dx, double dy) {
      this.set(this.dragStartValue + (this.dragStartY - mouseY) / 64.0D);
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
         this.set(this.value + Math.signum(scrollY) * 0.025D);
         this.onCommit.run();
         return true;
      }
   }

   public boolean keyPressed(int key, int scan, int mods) {
      if (!this.isFocused()) {
         return false;
      } else {
         if (key != 265 && key != 262) {
            if (key != 264 && key != 263) {
               return false;
            }

            this.set(this.value - 0.05D);
         } else {
            this.set(this.value + 0.05D);
         }

         this.onCommit.run();
         return true;
      }
   }

   protected void updateWidgetNarration(NarrationElementOutput out) {
      out.add(NarratedElementType.TITLE, Component.literal(this.label + " " + (this.formatter != null ? (String)this.formatter.apply(this.value) : "")));
   }

   public String label() {
      return this.label;
   }
}
