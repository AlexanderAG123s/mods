package com.djnightclub.client.gui.widget;

import com.djnightclub.client.gui.Theme;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

public class NeonButton extends AbstractButton {
   private final Runnable onPress;
   private final IntSupplier accent;
   private Supplier<Component> label;
   private BooleanSupplier toggled = () -> {
      return false;
   };
   private Runnable onRightClick;
   private Runnable onMouseRelease;

   public NeonButton(int x, int y, int w, int h, Component label, int accent, Runnable onPress) {
      this(x, y, w, h, () -> {
         return label;
      }, () -> {
         return accent;
      }, onPress);
   }

   public NeonButton(int x, int y, int w, int h, Supplier<Component> label, IntSupplier accent, Runnable onPress) {
      super(x, y, w, h, (Component)label.get());
      this.label = label;
      this.accent = accent;
      this.onPress = onPress;
   }

   public NeonButton toggled(BooleanSupplier toggled) {
      this.toggled = toggled;
      return this;
   }

   public NeonButton onRightClick(Runnable action) {
      this.onRightClick = action;
      return this;
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      if (button == 1 && this.onRightClick != null && this.active && this.visible && this.isMouseOver(mouseX, mouseY)) {
         this.playDownSound(Minecraft.getInstance().getSoundManager());
         this.onRightClick.run();
         return true;
      } else {
         return super.mouseClicked(mouseX, mouseY, button);
      }
   }

   public NeonButton onRelease(Runnable action) {
      this.onMouseRelease = action;
      return this;
   }

   public void onRelease(double mouseX, double mouseY) {
      if (this.onMouseRelease != null) {
         this.onMouseRelease.run();
      }

   }

   public NeonButton tooltip(Component text) {
      this.setTooltip(Tooltip.create(text));
      return this;
   }

   public void setLabel(Supplier<Component> label) {
      this.label = label;
   }

   public void onPress() {
      this.onPress.run();
   }

   protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      Component component = (Component)this.label.get();
      this.setMessage(component);
      int i = this.getX();
      int j = this.getY();
      int k = this.getWidth();
      int l = this.getHeight();
      int i1 = this.accent.getAsInt();
      boolean flag = this.toggled.getAsBoolean();
      boolean flag1 = this.isHoveredOrFocused() && this.active;
      int j1 = flag ? Theme.withAlpha(i1, 85) : (flag1 ? Theme.withAlpha(i1, 40) : -14868176);
      if (!this.active) {
         j1 = -15395042;
      }

      g.fill(i, j, i + k, j + l, j1);
      int k1 = !this.active ? -13354420 : (!flag && !flag1 ? Theme.mix(-11906456, i1, 0.35F) : i1);
      g.renderOutline(i, j, k, l, k1);
      if (flag) {
         g.fill(i + 1, j + l - 2, i + k - 1, j + l - 1, i1);
      }

      Font font = Minecraft.getInstance().font;
      int l1 = !this.active ? -7695450 : (!flag && !flag1 ? Theme.mix(-1512204, i1, 0.35F) : -1);
      String s = font.plainSubstrByWidth(component.getString(), k - 4);
      g.drawString(font, s, i + (k - font.width(s)) / 2, j + (l - 8) / 2, l1, false);
   }

   protected void updateWidgetNarration(NarrationElementOutput out) {
      this.defaultButtonNarrationText(out);
   }
}
