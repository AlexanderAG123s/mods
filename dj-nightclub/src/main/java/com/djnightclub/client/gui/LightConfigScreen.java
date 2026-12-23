package com.djnightclub.client.gui;

import com.djnightclub.block.entity.ColoredLightBlockEntity;
import com.djnightclub.block.entity.LedScreenBlockEntity;
import com.djnightclub.block.entity.NeonSignBlockEntity;
import com.djnightclub.client.gui.widget.Dropdown;
import com.djnightclub.client.gui.widget.NeonButton;
import com.djnightclub.config.DJNightclubConfig;
import com.djnightclub.light.LightConfig;
import com.djnightclub.light.LightType;
import com.djnightclub.network.LedSyncGroupPacket;
import com.djnightclub.network.LightConfigPacket;
import com.djnightclub.network.ModNetwork;
import com.djnightclub.network.NeonTextPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntity;

public class LightConfigScreen extends Screen {
   private static final long SEND_INTERVAL_MS = 120L;
   private final BlockPos pos;
   private final boolean spotlight;
   private final LightType type;
   private LightEditor editor;
   private boolean dirty;
   private long lastSent;
   private int left;
   private int top;
   private int panelW;
   private int panelH;
   private int usedHeight;
   private final boolean neon;
   private EditBox neonBox;
   private String neonText = "";
   private String neonSent = "";
   private long neonEdited;

   public LightConfigScreen(BlockPos pos, ColoredLightBlockEntity light) {
      super(light.getBlockState().getBlock().getName());
      this.pos = pos.immutable();
      this.type = light.lightType();
      this.spotlight = this.type.isMoving();
      this.editor = new LightEditor(LightConfig.of(light), this::onEdit);
      this.neon = light instanceof NeonSignBlockEntity;
      if (light instanceof NeonSignBlockEntity neonsignblockentity) {
         this.neonText = this.neonSent = neonsignblockentity.text();
      }

   }

   protected void init() {
      this.panelW = Math.min(this.width - 16, 330);
      Dropdown.close();
      this.panelH = Math.min(this.height - 8, 24 + LightEditor.height(this.type) + (this.neon ? 20 : 0) + (this.ledScreen() ? 22 : 0) + 30);
      this.left = (this.width - this.panelW) / 2;
      this.top = (this.height - this.panelH) / 2;
      LightConfig lightconfig = this.editor.toConfig();
      this.editor = new LightEditor(lightconfig, this::onEdit);
      int i = this.editor.build((x$0) -> {
         AbstractWidget abstractwidget = (AbstractWidget)this.addRenderableWidget(x$0);
      }, this.left + 8, this.top + 24, this.panelW - 16, this.type);
      this.usedHeight = i;
      if (this.neon) {
         this.neonBox = (EditBox)this.addRenderableWidget(new EditBox(this.font, this.left + 9, this.top + 26 + i, this.panelW - 18, 14, Component.translatable("dj_nightclub.gui.neon_text")));
         this.neonBox.setMaxLength(24);
         this.neonBox.setHint(Component.translatable("dj_nightclub.gui.neon_text").withStyle(ChatFormatting.DARK_GRAY));
         this.neonBox.setValue(this.neonText);
         this.neonBox.setResponder((t) -> {
            this.neonText = t;
            this.neonEdited = System.currentTimeMillis();
            if (this.minecraft != null && this.minecraft.level != null) {
               BlockEntity blockentity = this.minecraft.level.getBlockEntity(this.pos);
               if (blockentity instanceof NeonSignBlockEntity) {
                  NeonSignBlockEntity neonsignblockentity = (NeonSignBlockEntity)blockentity;
                  neonsignblockentity.setText(t);
               }
            }

         });
      }

      if (this.ledScreen()) {
         int j = this.top + 26 + i + (this.neon ? 20 : 0);
         int k = this.left + 8 + this.font.width(Component.translatable("dj_nightclub.gui.sync_group").getString()) + 8;
         this.addRenderableWidget(new NeonButton(k, j, 16, 16, Component.literal("\u25c0"), -7695450, () -> {
            this.changeGroup(-1);
         }));
         this.addRenderableWidget((new NeonButton(k + 18, j, 22, 16, () -> {
            return Component.literal(LedScreenBlockEntity.groupName(this.syncGroup()));
         }, () -> {
            return -55096;
         }, () -> {
         })).tooltip(Component.translatable("dj_nightclub.gui.sync_group.tooltip")));
         this.addRenderableWidget(new NeonButton(k + 42, j, 16, 16, Component.literal("\u25b6"), -7695450, () -> {
            this.changeGroup(1);
         }));
      }

      this.addRenderableWidget(new NeonButton(this.left + this.panelW - 68, this.top + this.panelH - 22, 60, 16, Component.translatable("gui.done"), -16718337, this::onClose));
   }

   private boolean ledScreen() {
      return this.minecraft != null && this.minecraft.level != null && this.minecraft.level.getBlockEntity(this.pos) instanceof LedScreenBlockEntity;
   }

   private int syncGroup() {
      if (this.minecraft != null && this.minecraft.level != null) {
         BlockEntity blockentity = this.minecraft.level.getBlockEntity(this.pos);
         if (blockentity instanceof LedScreenBlockEntity) {
            LedScreenBlockEntity ledscreenblockentity = (LedScreenBlockEntity)blockentity;
            return ledscreenblockentity.group();
         }
      }

      return 0;
   }

   private void changeGroup(int dir) {
      if (this.minecraft != null && this.minecraft.level != null) {
         BlockEntity blockentity = this.minecraft.level.getBlockEntity(this.pos);
         if (blockentity instanceof LedScreenBlockEntity) {
            LedScreenBlockEntity ledscreenblockentity = (LedScreenBlockEntity)blockentity;
            ledscreenblockentity.setGroup(ledscreenblockentity.group() + dir);
            ModNetwork.sendToServer(new LedSyncGroupPacket(this.pos, ledscreenblockentity.group()));
            return;
         }
      }

   }

   private void onEdit() {
      this.dirty = true;
      if (this.minecraft != null && this.minecraft.level != null) {
         BlockEntity blockentity = this.minecraft.level.getBlockEntity(this.pos);
         if (blockentity instanceof ColoredLightBlockEntity) {
            ColoredLightBlockEntity coloredlightblockentity = (ColoredLightBlockEntity)blockentity;
            this.editor.toConfig().applyTo(coloredlightblockentity);
         }
      }

   }

   public void tick() {
      if (this.minecraft != null && this.minecraft.player != null && this.minecraft.level != null && this.minecraft.level.getBlockEntity(this.pos) instanceof ColoredLightBlockEntity && !(this.minecraft.player.distanceToSqr(this.pos.getCenter()) > DJNightclubConfig.interactDistanceSq())) {
         this.flush(false);
         if (this.neon && !this.neonText.equals(this.neonSent) && System.currentTimeMillis() - this.neonEdited > 400L) {
            this.sendNeon();
         }

      } else {
         this.onClose();
      }
   }

   private void sendNeon() {
      this.neonSent = this.neonText;
      ModNetwork.sendToServer(new NeonTextPacket(this.pos, this.neonText));
   }

   public boolean mouseClicked(double mx, double my, int button) {
      return Dropdown.clickOpen(mx, my, this.height) ? true : super.mouseClicked(mx, my, button);
   }

   public boolean keyPressed(int key, int scan, int mods) {
      if (key == 256 && Dropdown.close()) {
         return true;
      } else if (this.neonBox != null && this.neonBox.isFocused() && key != 256) {
         return this.neonBox.keyPressed(key, scan, mods) || super.keyPressed(key, scan, mods);
      } else {
         return super.keyPressed(key, scan, mods);
      }
   }

   private void flush(boolean force) {
      long i = System.currentTimeMillis();
      if (this.dirty && (force || i - this.lastSent >= 120L)) {
         ModNetwork.sendToServer(new LightConfigPacket(this.pos, this.editor.toConfig()));
         this.dirty = false;
         this.lastSent = i;
      }

   }

   public void removed() {
      this.flush(true);
      if (this.neon && !this.neonText.equals(this.neonSent)) {
         this.sendNeon();
      }

   }

   public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      this.renderBackground(g);
      Theme.panel(g, this.left, this.top, this.panelW, this.panelH);
      g.drawString(this.font, this.title, this.left + 8, this.top + 7, -1512204, false);
      Theme.glowLine(g, this.left + 1, this.top + 18, this.left + this.panelW - 1, -16718337);
      g.drawString(this.font, Component.translatable("dj_nightclub.gui.light_hint"), this.left + 8, this.top + this.panelH - 18, -7695450, false);
      this.editor.renderPreview(g);
      if (this.ledScreen()) {
         int i = this.top + 26 + this.usedHeight + (this.neon ? 20 : 0);
         g.drawString(this.font, Component.translatable("dj_nightclub.gui.sync_group"), this.left + 8, i + 4, -7695450, false);
      }

      for(Renderable renderable : this.renderables) {
         renderable.render(g, mouseX, mouseY, partialTick);
      }

      Dropdown.renderOpen(g, mouseX, mouseY);
   }

   public boolean isPauseScreen() {
      return false;
   }
}
