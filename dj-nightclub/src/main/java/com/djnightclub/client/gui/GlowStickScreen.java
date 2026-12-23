package com.djnightclub.client.gui;

import com.djnightclub.client.GlowSticks;
import com.djnightclub.client.gui.widget.ColorSwatch;
import com.djnightclub.client.gui.widget.NeonButton;
import com.djnightclub.item.GlowStickItem;
import com.djnightclub.light.LightColors;
import com.djnightclub.network.GlowStickPacket;
import com.djnightclub.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

public class GlowStickScreen extends Screen {
   private static final int[] COUNTS = new int[]{1, 2, 4};
   private final InteractionHand hand;
   private int[] colors;
   private int mode;
   private int selected;
   private int left;
   private int top;
   private static final int W = 270;
   private static final int H = 192;

   public GlowStickScreen(InteractionHand hand) {
      super(Component.translatable("item.dj_nightclub.glow_stick"));
      this.hand = hand;
      GlowStickItem.Settings glowstickitem$settings = GlowStickItem.settings(this.stack());
      this.colors = (int[])glowstickitem$settings.colors().clone();
      this.mode = glowstickitem$settings.mode();
   }

   private ItemStack stack() {
      Minecraft minecraft = this.minecraft != null ? this.minecraft : Minecraft.getInstance();
      return minecraft.player.getItemInHand(this.hand);
   }

   private ItemStack preview() {
      ItemStack itemstack = this.stack().copy();
      GlowStickItem.apply(itemstack, this.colors, this.mode);
      return itemstack;
   }

   private void send() {
      ModNetwork.sendToServer(new GlowStickPacket(this.hand == InteractionHand.OFF_HAND, (int[])this.colors.clone(), this.mode));
      GlowStickItem.apply(this.stack(), this.colors, this.mode);
   }

   private void setCount(int n) {
      if (n != this.colors.length) {
         int[] aint = new int[n];

         for(int i = 0; i < n; ++i) {
            aint[i] = i < this.colors.length ? this.colors[i] : (n == 4 && this.colors.length == 1 ? LightColors.PRESETS[i * 2 % LightColors.PRESETS.length] : this.colors[i % this.colors.length]);
         }

         if (this.colors.length == 1 && n > 1) {
            for(int j = 1; j < n; ++j) {
               aint[j] = LightColors.PRESETS[j * 3 % LightColors.PRESETS.length];
            }
         }

         this.colors = aint;
         this.selected = Math.min(this.selected, n - 1);
         this.send();
         this.rebuildWidgets();
      }
   }

   protected void init() {
      this.left = (this.width - 270) / 2;
      this.top = (this.height - 192) / 2;
      int i = this.left + 72;
      int j = this.top + 34;
      int k = 58;

      for(int l = 0; l < COUNTS.length; ++l) {
         int i1 = COUNTS[l];
         this.addRenderableWidget((new NeonButton(i + l * (k + 4), j, k, 16, Component.translatable("dj_nightclub.glow_stick.count." + i1), -16718337, () -> {
            this.setCount(i1);
         })).toggled(() -> {
            return this.colors.length == i1;
         }).tooltip(Component.translatable("dj_nightclub.glow_stick.count.tooltip")));
      }

      j += 34;

      for(int l1 = 0; l1 < this.colors.length; ++l1) {
         final int fl1 = l1;
         String s = String.valueOf(l1 + 1);
         this.addRenderableWidget((new NeonButton(i + l1 * 30, j, 26, 16, () -> {
            return Component.literal(s);
         }, () -> {
            return -16777216 | this.colors[Math.min(fl1, this.colors.length - 1)];
         }, () -> {
            this.selected = fl1;
            this.rebuildWidgets();
         })).toggled(() -> {
            return this.selected == fl1;
         }).tooltip(Component.translatable("dj_nightclub.glow_stick.slot.tooltip")));
      }

      int i2 = i;

      for(int j1 : LightColors.PRESETS) {
         this.addRenderableWidget(new ColorSwatch(i2, j + 22, 14, j1, () -> {
            return this.colors[this.selected];
         }, (v) -> {
            this.colors[this.selected] = v & 16777215;
            this.send();
         }));
         i2 += 18;
      }

      j += 56;
      int[] aint = new int[]{-7695450, -16718337, -55096, -7859, -8585392, -26082};

      for(int j2 = 0; j2 < 6; ++j2) {
         int k2 = j2;
         int l2 = i + j2 % 3 * (k + 4);
         int k1 = j + j2 / 3 * 20;
         this.addRenderableWidget((new NeonButton(l2, k1, k, 16, Component.translatable("dj_nightclub.glow_stick.btn." + j2), aint[j2], () -> {
            this.mode = k2;
            this.send();
         })).toggled(() -> {
            return this.mode == k2;
         }).tooltip(Component.translatable("dj_nightclub.glow_stick.mode." + k2 + ".tooltip")));
      }

      this.addRenderableWidget(new NeonButton(this.left + 270 - 70, this.top + 192 - 22, 60, 16, Component.translatable("gui.done"), -8585392, this::onClose));
   }

   public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      this.renderBackground(g);
      Theme.panel(g, this.left, this.top, 270, 192);
      g.drawString(this.font, this.title, this.left + 8, this.top + 7, -1512204, false);
      Theme.glowLine(g, this.left + 1, this.top + 18, this.left + 270 - 1, -55096);
      int i = this.left + 72;
      g.drawString(this.font, Component.translatable("dj_nightclub.glow_stick.count"), i, this.top + 24, -7695450, false);
      g.drawString(this.font, Component.translatable("dj_nightclub.glow_stick.pick", new Object[]{this.selected + 1}), i, this.top + 58, -7695450, false);
      g.drawString(this.font, Component.translatable("dj_nightclub.glow_stick.mode"), i, this.top + 114, -7695450, false);
      ItemStack itemstack = this.preview();
      int j = this.left + 24;
      int k = this.top + 28;
      int l = 16;
      int i1 = 22;
      g.fill(j - 2, k - 2, j + l + 2, k + 4 * i1 + 34, -16316404);

      for(int j1 = 0; j1 < 4; ++j1) {
         int k1 = -16777216 | GlowSticks.color(itemstack, 3 - j1);
         g.fill(j, k + j1 * i1, j + l, k + (j1 + 1) * i1 - 1, k1);
         g.fill(j + 2, k + j1 * i1 + 2, j + 5, k + (j1 + 1) * i1 - 3, Theme.withAlpha(16777215, 80));
      }

      int l1 = k + 4 * i1;
      g.fill(j + 1, l1, j + l - 1, l1 + 30, -1513236);
      g.fill(j + 1, l1 + 4, j + l - 1, l1 + 5, -5197640);

      for(Renderable renderable : this.renderables) {
         renderable.render(g, mouseX, mouseY, partialTick);
      }

   }

   public void tick() {
      if (this.minecraft != null && this.minecraft.player != null && !(this.stack().getItem() instanceof GlowStickItem)) {
         this.onClose();
      }

   }

   public boolean isPauseScreen() {
      return false;
   }
}
