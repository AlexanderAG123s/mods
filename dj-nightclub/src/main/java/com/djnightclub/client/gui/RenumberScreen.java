package com.djnightclub.client.gui;

import com.djnightclub.block.entity.ColoredLightBlockEntity;
import com.djnightclub.client.gui.widget.NeonButton;
import com.djnightclub.network.ControllerPackets;
import com.djnightclub.network.ModNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

public class RenumberScreen extends Screen {
   private final BlockPos controller;
   private final BlockPos target;
   private final Component typeName;
   private final int current;
   private EditBox box;
   private int left;
   private int top;

   public RenumberScreen(BlockPos controller, BlockPos target, ColoredLightBlockEntity light) {
      super(Component.translatable("dj_nightclub.gui.renumber"));
      this.controller = controller.immutable();
      this.target = target.immutable();
      this.typeName = Component.translatable(light.lightType().translationKey());
      this.current = light.getNumber();
   }

   protected void init() {
      this.left = (this.width - 200) / 2;
      this.top = (this.height - 84) / 2;
      this.box = new EditBox(this.font, this.left + 60, this.top + 34, 80, 16, Component.translatable("dj_nightclub.gui.renumber"));
      this.box.setMaxLength(3);
      this.box.setFilter((s) -> {
         return s.chars().allMatch(Character::isDigit);
      });
      this.box.setValue(String.valueOf(Math.max(1, this.current)));
      this.addRenderableWidget(this.box);
      this.setInitialFocus(this.box);
      this.addRenderableWidget(new NeonButton(this.left + 8, this.top + 34, 46, 16, Component.literal("\u2212"), -16718337, () -> {
         this.step(-1);
      }));
      this.addRenderableWidget(new NeonButton(this.left + 146, this.top + 34, 46, 16, Component.literal("+"), -16718337, () -> {
         this.step(1);
      }));
      this.addRenderableWidget(new NeonButton(this.left + 8, this.top + 58, 88, 16, Component.translatable("gui.cancel"), -49072, this::onClose));
      this.addRenderableWidget(new NeonButton(this.left + 104, this.top + 58, 88, 16, Component.translatable("dj_nightclub.gui.apply"), -8585392, this::apply));
   }

   private int value() {
      try {
         return Mth.clamp(Integer.parseInt(this.box.getValue()), 1, 999);
      } catch (NumberFormatException numberformatexception) {
         return Math.max(1, this.current);
      }
   }

   private void step(int d) {
      this.box.setValue(String.valueOf(Mth.clamp(this.value() + d, 1, 999)));
   }

   private void apply() {
      ModNetwork.sendToServer(new ControllerPackets.Renumber(this.controller, this.target, this.value()));
      this.onClose();
   }

   public boolean keyPressed(int key, int scan, int mods) {
      if (key != 257 && key != 335) {
         return super.keyPressed(key, scan, mods);
      } else {
         this.apply();
         return true;
      }
   }

   public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      this.renderBackground(g);
      Theme.panel(g, this.left, this.top, 200, 84);
      g.drawString(this.font, this.title, this.left + 8, this.top + 5, -1512204, false);
      Theme.glowLine(g, this.left + 1, this.top + 16, this.left + 199, -16718337);
      Component component = Component.translatable("dj_nightclub.gui.renumber_info", new Object[]{this.typeName, this.current > 0 ? String.valueOf(this.current) : "?"});
      g.drawString(this.font, component, this.left + 8, this.top + 21, -7695450, false);

      for(Renderable renderable : this.renderables) {
         renderable.render(g, mouseX, mouseY, partialTick);
      }

   }

   public boolean isPauseScreen() {
      return false;
   }
}
