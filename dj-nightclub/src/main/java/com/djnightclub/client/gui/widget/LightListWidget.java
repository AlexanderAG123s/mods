package com.djnightclub.client.gui.widget;

import com.djnightclub.block.entity.ColoredLightBlockEntity;
import com.djnightclub.client.gui.Theme;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

public class LightListWidget extends AbstractWidget {
   private static final int ROW = 12;
   private final Supplier<List<ColoredLightBlockEntity>> lights;
   private final Supplier<BlockPos> selected;
   private final Consumer<BlockPos> onSelect;
   private int scroll;
   private boolean dragging;
   private static final int BAR = 6;

   public LightListWidget(int x, int y, int w, int h, Supplier<List<ColoredLightBlockEntity>> lights, Supplier<BlockPos> selected, Consumer<BlockPos> onSelect) {
      super(x, y, w, h, Component.translatable("dj_nightclub.gui.light_list"));
      this.lights = lights;
      this.selected = selected;
      this.onSelect = onSelect;
   }

   private int rows() {
      return Math.max(1, (this.getHeight() - 2) / 12);
   }

   protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      List<ColoredLightBlockEntity> list = this.lights.get();
      int i = list.size() + 1;
      this.scroll = Mth.clamp(this.scroll, 0, Math.max(0, i - this.rows()));
      int j = this.getX();
      int k = this.getY();
      int l = this.getWidth();
      int i1 = this.getHeight();
      Theme.inset(g, j, k, l, i1);
      boolean flag = i > this.rows();
      int j1 = flag ? l - 6 - 1 : l;
      Font font = Minecraft.getInstance().font;
      Theme.scissor(g, j + 1, k + 1, j + j1 - 1, k + i1 - 1);
      BlockPos blockpos = (BlockPos)this.selected.get();

      for(int k1 = 0; k1 < this.rows() && this.scroll + k1 < i; ++k1) {
         int l1 = this.scroll + k1;
         int i2 = k + 1 + k1 * 12;
         boolean flag1 = mouseX >= j && mouseX < j + j1 && mouseY >= i2 && mouseY < i2 + 12;
         if (l1 == 0) {
            boolean flag2 = blockpos == null;
            if (flag2) {
               g.fill(j + 1, i2, j + j1 - 1, i2 + 12, 1442785480);
            } else if (flag1) {
               g.fill(j + 1, i2, j + j1 - 1, i2 + 12, 587202559);
            }

            g.drawString(font, Component.translatable("dj_nightclub.gui.all_of_type", new Object[]{list.size()}), j + 4, i2 + 2, -55096, false);
         } else {
            ColoredLightBlockEntity coloredlightblockentity = (ColoredLightBlockEntity)list.get(l1 - 1);
            boolean flag3 = coloredlightblockentity.getBlockPos().equals(blockpos);
            if (flag3) {
               g.fill(j + 1, i2, j + j1 - 1, i2 + 12, 1426122239);
            } else if (flag1) {
               g.fill(j + 1, i2, j + j1 - 1, i2 + 12, 587202559);
            }

            int j2 = -16777216 | coloredlightblockentity.getColor();
            g.fill(j + 4, i2 + 2, j + 12, i2 + 10, coloredlightblockentity.isOn() ? j2 : -13619152);
            String s = coloredlightblockentity.getNumber() > 0 ? "#" + coloredlightblockentity.getNumber() : "#?";
            g.drawString(font, s, j + 15, i2 + 2, flag3 ? -1 : -1512204, false);
            BlockPos blockpos1 = coloredlightblockentity.getBlockPos();
            String s1 = blockpos1.getX() + " " + blockpos1.getY() + " " + blockpos1.getZ();
            String s2 = font.plainSubstrByWidth(s1, j1 - 36);
            g.drawString(font, s2, j + j1 - 4 - font.width(s2), i2 + 2, -7695450, false);
         }
      }

      g.disableScissor();
      if (flag) {
         int[] aint = this.bar(i);
         g.fill(aint[0], aint[1], aint[0] + 6, aint[1] + aint[2], -16777216);
         g.fill(aint[0], aint[3], aint[0] + 6, aint[3] + aint[4], -8355712);
         g.fill(aint[0], aint[3], aint[0] + 6 - 1, aint[3] + aint[4] - 1, this.dragging ? -2039584 : -4144960);
      }

   }

   private int[] bar(int total) {
      int i = this.getX() + this.getWidth() - 6 - 1;
      int j = this.getY() + 1;
      int k = this.getHeight() - 2;
      int l = Math.max(8, k * this.rows() / Math.max(1, total));
      int i1 = Math.max(1, total - this.rows());
      return new int[]{i, j, k, j + (k - l) * Mth.clamp(this.scroll, 0, i1) / i1, l};
   }

   private void dragTo(double mouseY) {
      int i = this.lights.get().size() + 1;
      int[] aint = this.bar(i);
      double d0 = (mouseY - (double)aint[1] - (double)aint[4] / 2.0D) / (double)Math.max(1, aint[2] - aint[4]);
      this.scroll = (int)Math.round(Mth.clamp(d0, 0.0D, 1.0D) * (double)Math.max(0, i - this.rows()));
   }

   public void onClick(double mouseX, double mouseY) {
      int i = this.lights.get().size() + 1;
      if (i > this.rows() && mouseX >= (double)(this.getX() + this.getWidth() - 6 - 2)) {
         this.dragging = true;
         this.dragTo(mouseY);
      } else {
         int j = this.scroll + (int)((mouseY - (double)this.getY() - 1.0D) / 12.0D);
         List<ColoredLightBlockEntity> list = this.lights.get();
         if (j == 0) {
            this.onSelect.accept((net.minecraft.core.BlockPos)null);
         } else if (j - 1 < list.size()) {
            this.onSelect.accept(((ColoredLightBlockEntity)list.get(j - 1)).getBlockPos());
         }

      }
   }

   protected void onDrag(double mouseX, double mouseY, double dx, double dy) {
      if (this.dragging) {
         this.dragTo(mouseY);
      }

   }

   public void onRelease(double mouseX, double mouseY) {
      this.dragging = false;
   }

   @Override
   public boolean mouseScrolled(double mouseX, double mouseY, double scrollY) {
      if (!this.isMouseOver(mouseX, mouseY)) {
         return false;
      } else {
         this.scroll -= (int)Math.signum(scrollY) * 2;
         return true;
      }
   }

   protected void updateWidgetNarration(NarrationElementOutput out) {
      out.add(NarratedElementType.TITLE, this.getMessage());
   }
}
