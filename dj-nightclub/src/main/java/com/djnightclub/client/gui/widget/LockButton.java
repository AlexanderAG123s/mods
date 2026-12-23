package com.djnightclub.client.gui.widget;

import com.djnightclub.block.entity.DeskLock;
import com.djnightclub.block.entity.LockableDesk;
import com.djnightclub.client.gui.Theme;
import com.djnightclub.network.DeskLockPacket;
import com.djnightclub.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntity;

public class LockButton extends AbstractButton {
   private final BlockPos pos;
   private String lastTooltip = "";

   public LockButton(int x, int y, BlockPos pos) {
      super(x, y, 11, 11, Component.translatable("dj_nightclub.gui.lock"));
      this.pos = pos.immutable();
   }

   private DeskLock lock() {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.level != null) {
         BlockEntity blockentity = minecraft.level.getBlockEntity(this.pos);
         if (blockentity instanceof LockableDesk) {
            LockableDesk lockabledesk = (LockableDesk)blockentity;
            return lockabledesk.lock();
         }
      }

      return null;
   }

   public void onPress() {
      DeskLock desklock = this.lock();
      if (desklock != null) {
         ModNetwork.sendToServer(new DeskLockPacket(this.pos, !desklock.isLocked()));
      }

   }

   protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      DeskLock desklock = this.lock();
      boolean flag = desklock != null && desklock.isLocked();
      String s = desklock != null && !desklock.ownerName().isEmpty() ? desklock.ownerName() : "\u2014";
      Component component = Component.translatable(flag ? "dj_nightclub.gui.lock.locked" : "dj_nightclub.gui.lock.unlocked", new Object[]{s});
      if (!component.getString().equals(this.lastTooltip)) {
         this.lastTooltip = component.getString();
         this.setTooltip(Tooltip.create(component));
      }

      int i = this.getX();
      int j = this.getY();
      int k = this.getWidth();
      int l = this.getHeight();
      int i1 = flag ? -26082 : -7695450;
      boolean flag1 = this.isHoveredOrFocused();
      g.fill(i, j, i + k, j + l, flag1 ? Theme.withAlpha(i1, 48) : -14868176);
      g.renderOutline(i, j, k, l, !flag1 && !flag ? -11906456 : i1);
      int j1 = i + 3;
      int k1 = j + 2;
      int l1 = flag ? -26082 : -4670008;
      g.fill(j1, k1 + 3, j1 + 5, k1 + 7, l1);
      g.fill(j1 + 2, k1 + 4, j1 + 3, k1 + 6, -14868176);
      if (flag) {
         g.fill(j1 + 1, k1, j1 + 4, k1 + 1, l1);
         g.fill(j1, k1 + 1, j1 + 1, k1 + 3, l1);
         g.fill(j1 + 4, k1 + 1, j1 + 5, k1 + 3, l1);
      } else {
         g.fill(j1 + 2, k1 - 1, j1 + 5, k1, l1);
         g.fill(j1 + 1, k1, j1 + 2, k1 + 3, l1);
         g.fill(j1 + 5, k1, j1 + 6, k1 + 1, l1);
      }

   }

   protected void updateWidgetNarration(NarrationElementOutput out) {
      this.defaultButtonNarrationText(out);
   }
}
