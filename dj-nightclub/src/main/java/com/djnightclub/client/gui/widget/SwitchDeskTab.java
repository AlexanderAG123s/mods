package com.djnightclub.client.gui.widget;

import com.djnightclub.client.gui.Theme;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

public class SwitchDeskTab extends AbstractButton {
   public static final int RANGE = 3;
   public static final int W = 12;
   public static final int H = 40;
   private final boolean pointsRight;
   private final int accent;
   private final Runnable onPress;

   public SwitchDeskTab(int x, int y, boolean pointsRight, int accent, Component target, Runnable onPress) {
      super(x, y, 12, 40, target);
      this.pointsRight = pointsRight;
      this.accent = accent;
      this.onPress = onPress;
      this.setTooltip(Tooltip.create(Component.translatable("dj_nightclub.gui.switch_desk", new Object[]{target})));
   }

   public static BlockPos findNear(Level level, BlockPos pos, Class<? extends BlockEntity> type) {
      BlockPos blockpos = null;
      double d0 = Double.MAX_VALUE;

      for(BlockPos blockpos1 : BlockPos.betweenClosed(pos.offset(-3, -1, -3), pos.offset(3, 1, 3))) {
         if (type.isInstance(level.getBlockEntity(blockpos1))) {
            double d1 = blockpos1.distSqr(pos);
            if (d1 < d0) {
               d0 = d1;
               blockpos = blockpos1.immutable();
            }
         }
      }

      return blockpos;
   }

   public void onPress() {
      this.onPress.run();
   }

   protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      int i = this.getX();
      int j = this.getY();
      int k = this.getWidth();
      int l = this.getHeight();
      boolean flag = this.isHoveredOrFocused();
      g.fill(i, j, i + k, j + l, flag ? Theme.withAlpha(this.accent, 64) : -14868176);
      g.renderOutline(i, j, k, l, flag ? this.accent : Theme.mix(-11906456, this.accent, 0.4F));
      int i1 = i + k / 2;
      int j1 = j + l / 2;
      int k1 = flag ? -1 : this.accent;

      for(int l1 = 0; l1 < 4; ++l1) {
         int i2 = this.pointsRight ? i1 - 2 + l1 : i1 + 1 - l1;
         g.fill(i2, j1 - 3 + l1, i2 + 1, j1 + 4 - l1, k1);
      }

   }

   protected void updateWidgetNarration(NarrationElementOutput out) {
      this.defaultButtonNarrationText(out);
   }
}
