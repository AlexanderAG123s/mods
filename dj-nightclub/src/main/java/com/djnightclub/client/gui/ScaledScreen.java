package com.djnightclub.client.gui;

import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public abstract class ScaledScreen extends Screen {
   private double factor = 1.0D;

   protected ScaledScreen(Component title) {
      super(title);
   }

   protected double pixelsPerUnit() {
      return Minecraft.getInstance().getWindow().getGuiScale();
   }

   protected double maxPixelsPerUnit() {
      return Minecraft.getInstance().getWindow().getGuiScale();
   }

   protected double factor() {
      return this.factor;
   }

   protected void applyScale() {
      Window window = Minecraft.getInstance().getWindow();
      double d0 = window.getGuiScale();
      double d1 = Math.max(1.0D, Math.min(this.maxPixelsPerUnit(), this.pixelsPerUnit()));
      this.factor = d1 / d0;
      this.width = (int)Math.floor((double)window.getGuiScaledWidth() / this.factor);
      this.height = (int)Math.floor((double)window.getGuiScaledHeight() / this.factor);
   }

   public final void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      g.pose().pushPose();
      g.pose().scale((float)this.factor, (float)this.factor, 1.0F);
      this.renderScaled(g, (int)((double)mouseX / this.factor), (int)((double)mouseY / this.factor), partialTick);
      g.pose().popPose();
   }

   protected void renderScaled(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      super.render(g, mouseX, mouseY, partialTick);
   }

   public final boolean mouseClicked(double x, double y, int button) {
      return this.mouseClickedScaled(x / this.factor, y / this.factor, button);
   }

   protected boolean mouseClickedScaled(double x, double y, int button) {
      return super.mouseClicked(x, y, button);
   }

   public final boolean mouseReleased(double x, double y, int button) {
      return this.mouseReleasedScaled(x / this.factor, y / this.factor, button);
   }

   protected boolean mouseReleasedScaled(double x, double y, int button) {
      return super.mouseReleased(x, y, button);
   }

   public final boolean mouseDragged(double x, double y, int button, double dx, double dy) {
      return this.mouseDraggedScaled(x / this.factor, y / this.factor, button, dx / this.factor, dy / this.factor);
   }

   protected boolean mouseDraggedScaled(double x, double y, int button, double dx, double dy) {
      return super.mouseDragged(x, y, button, dx, dy);
   }

   public final boolean mouseScrolled(double x, double y, double scrollY) {
      return this.mouseScrolledScaled(x / this.factor, y / this.factor, 0.0D, scrollY);
   }

   public final boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
      return this.mouseScrolledScaled(x / this.factor, y / this.factor, scrollX, scrollY);
   }

   protected boolean mouseScrolledScaled(double x, double y, double scrollX, double scrollY) {
      return super.mouseScrolled(x, y, scrollY);
   }

   public final void mouseMoved(double x, double y) {
      super.mouseMoved(x / this.factor, y / this.factor);
   }
}
