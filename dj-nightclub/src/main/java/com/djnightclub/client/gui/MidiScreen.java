package com.djnightclub.client.gui;

import com.djnightclub.client.gui.widget.Dropdown;
import com.djnightclub.client.gui.widget.NeonButton;
import com.djnightclub.client.midi.MidiAction;
import com.djnightclub.client.midi.MidiController;
import com.djnightclub.client.midi.MidiDevices;
import com.djnightclub.client.midi.MidiMapping;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

public class MidiScreen extends Screen {
   private static final int PAD = 8;
   private static final int ROW = 15;
   private static final float[] SENS_STEPS = new float[]{0.25F, 0.5F, 0.75F, 1.0F, 1.5F, 2.0F, 3.0F};

   private final Screen parent;
   private int left;
   private int top;
   private int panelW;
   private int panelH;
   private int listTop;
   private int listRows;
   private int scroll;
   private boolean draggingScroll;
   private List<String> devices = List.of();
   private final List<MidiScreen.Row> allRows = new ArrayList<>();
   private List<MidiScreen.Row> visibleRows = new ArrayList<>();
   private Filter filter = Filter.ALL;
   private boolean editShifted;
   private MidiScreen.Row selectedRow;
   private int signature;

   public MidiScreen(Screen parent) {
      super(Component.translatable("dj_nightclub.midi.title"));
      this.parent = parent;

      // Put SHIFT at the very top of global actions so it's easy to find
      this.allRows.add(new MidiScreen.Row(MidiAction.SHIFT, -1));

      for(int d = 0; d < 2; ++d) {
         for(MidiAction a : MidiAction.values()) {
            if (a.perDeck) {
               this.allRows.add(new MidiScreen.Row(a, d));
            }
         }
      }

      for(MidiAction a : MidiAction.values()) {
         if (!a.perDeck && a != MidiAction.SHIFT) {
            this.allRows.add(new MidiScreen.Row(a, -1));
         }
      }
   }

   private void refreshFilteredRows() {
      List<MidiScreen.Row> out = new ArrayList<>();
      for(MidiScreen.Row r : this.allRows) {
         if (this.editShifted && r.action() == MidiAction.SHIFT) {
            continue;
         }
         boolean keep = switch (this.filter) {
            case ALL -> true;
            case DECK_A -> r.deck() == 0;
            case DECK_B -> r.deck() == 1;
            case GLOBAL -> r.deck() < 0;
            case MAPPED -> MidiController.mapping().find(r.action(), r.deck(), this.editShifted) != null;
         };
         if (keep) {
            out.add(r);
         }
      }
      this.visibleRows = out;
      if (this.selectedRow != null && !this.visibleRows.contains(this.selectedRow)) {
         this.selectedRow = null;
      }
   }

   private int maxScroll() {
      return Math.max(0, this.visibleRows.size() - this.listRows);
   }

   @Override
   protected void init() {
      Dropdown.close();
      this.panelW = Math.min(this.width - 16, 480);
      this.panelH = Math.min(this.height - 16, 340);
      this.left = (this.width - this.panelW) / 2;
      this.top = (this.height - this.panelH) / 2;
      int x = this.left + PAD;
      int w = this.panelW - PAD * 2;

      this.devices = MidiDevices.inputs();
      List<String> devIds = new ArrayList<>();
      devIds.add("");
      devIds.addAll(this.devices);
      String curDev = MidiController.device();
      if (!curDev.isEmpty() && !devIds.contains(curDev)) {
         devIds.add(curDev);
      }

      List<Component> devLabels = new ArrayList<>();
      for(String d : devIds) {
         devLabels.add(d.isEmpty() ? Component.translatable("dj_nightclub.midi.none") : Component.literal(d));
      }

      this.addRenderableWidget(new Dropdown(x, this.top + 23, w - 84, 15, Component.translatable("dj_nightclub.midi.device"), devLabels, -16718337, () -> {
         return Math.max(0, devIds.indexOf(MidiController.device()));
      }, (idx) -> {
         MidiController.choose(devIds.get(idx));
         this.rebuildWidgets();
      }));
      this.addRenderableWidget((new NeonButton(x + w - 80, this.top + 23, 80, 15, Component.translatable("dj_nightclub.midi.refresh"), -7695450, () -> {
         if (!MidiController.device().isEmpty()) {
            MidiController.choose(MidiController.device());
         }
         this.rebuildWidgets();
      })).tooltip(Component.translatable("dj_nightclub.midi.refresh.tooltip")));

      // Filter tabs + Normal/SHIFT layer selector bar
      int barY = this.top + 66;
      int fx = x;
      Filter[] filters = Filter.values();
      for(Filter f : filters) {
         int fw = Math.max(38, this.font.width(f.label()) + 10);
         int accent = f == Filter.DECK_A ? Theme.deckAccent(0) : (f == Filter.DECK_B ? Theme.deckAccent(1) : -16718337);
         this.addRenderableWidget((new NeonButton(fx, barY, fw, 14, Component.literal(f.label()), accent, () -> {
            this.filter = f;
            this.scroll = 0;
            this.rebuildWidgets();
         })).toggled(() -> this.filter == f));
         fx += fw + 3;
      }

      // Layer buttons on right: [NORMAL] [SHIFT]
      int shiftBtnW = 54;
      int normBtnW = 56;
      int layerX = x + w - shiftBtnW - normBtnW - 3;
      this.addRenderableWidget((new NeonButton(layerX, barY, normBtnW, 14, Component.translatable("dj_nightclub.midi.layer.normal"), -16718337, () -> {
         if (this.editShifted) {
            this.editShifted = false;
            MidiController.cancelLearn();
            this.scroll = 0;
            this.rebuildWidgets();
         }
      })).toggled(() -> !this.editShifted).tooltip(Component.translatable("dj_nightclub.midi.layer.normal.tooltip")));

      this.addRenderableWidget((new NeonButton(layerX + normBtnW + 3, barY, shiftBtnW, 14, Component.translatable("dj_nightclub.midi.layer.shift"), -7859, () -> {
         if (!this.editShifted) {
            this.editShifted = true;
            MidiController.cancelLearn();
            this.scroll = 0;
            this.rebuildWidgets();
         }
      })).toggled(() -> this.editShifted).tooltip(Component.translatable("dj_nightclub.midi.layer.shift.tooltip")));

      this.refreshFilteredRows();

      this.listTop = this.top + 86;
      int propsBarY = this.top + this.panelH - 44;
      this.listRows = Math.max(3, (propsBarY - 4 - this.listTop) / ROW);
      this.scroll = Mth.clamp(this.scroll, 0, this.maxScroll());

      boolean hasDevice = !MidiController.device().isEmpty();

      for(int l = 0; l < this.listRows && this.scroll + l < this.visibleRows.size(); ++l) {
         final MidiScreen.Row row = this.visibleRows.get(this.scroll + l);
         int ry = this.listTop + l * ROW;
         final boolean layer = this.editShifted;

         NeonButton learnBtn = (NeonButton)this.addRenderableWidget(new NeonButton(x + w - 92, ry, 68, 13, () -> {
            boolean waiting = MidiController.learning() == row.action() && MidiController.learningDeck() == row.deck() && MidiController.learningShifted() == layer;
            return Component.translatable(waiting ? "dj_nightclub.midi.waiting" : "dj_nightclub.midi.learn");
         }, () -> {
            return layer ? -7859 : -16718337;
         }, () -> {
            this.selectedRow = row;
            MidiController.learn(row.action(), row.deck(), layer);
         }));
         learnBtn.active = hasDevice;

         NeonButton clearBtn = (NeonButton)this.addRenderableWidget(new NeonButton(x + w - 21, ry, 14, 13, Component.literal("\u00d7"), -49072, () -> {
            MidiController.mapping().clear(row.action(), row.deck(), layer);
            MidiController.save();
            this.rebuildWidgets();
         }));
         clearBtn.active = MidiController.mapping().find(row.action(), row.deck(), layer) != null;
      }

      // Property editor bar for the selected binding (VirtualDJ style)
      MidiMapping.Binding selBinding = this.selectedRow == null ? null : MidiController.mapping().find(this.selectedRow.action(), this.selectedRow.deck(), this.editShifted);
      if (selBinding != null) {
         int px = x + 4;
         int py = propsBarY + 2;

         // Invert toggle
         this.addRenderableWidget((new NeonButton(px, py, 86, 14, () -> {
            return Component.translatable(selBinding.invert() ? "dj_nightclub.midi.opt.invert_on" : "dj_nightclub.midi.opt.invert_off");
         }, () -> selBinding.invert() ? -26082 : -7695450, () -> {
            MidiController.mapping().update(selBinding, selBinding.withInvert(!selBinding.invert()));
            MidiController.save();
            this.rebuildWidgets();
         })).toggled(selBinding::invert).tooltip(Component.translatable("dj_nightclub.midi.opt.invert.tooltip")));
         px += 90;

         // Sensitivity (for RELATIVE controls like JOG / BROWSE)
         if (selBinding.action().kind == MidiAction.Kind.RELATIVE) {
            this.addRenderableWidget((new NeonButton(px, py, 84, 14, () -> {
               return Component.translatable("dj_nightclub.midi.opt.sens", formatSens(selBinding.sensitivity()));
            }, () -> -16718337, () -> {
               MidiController.mapping().update(selBinding, selBinding.withSensitivity(nextSens(selBinding.sensitivity())));
               MidiController.save();
               this.rebuildWidgets();
            })).tooltip(Component.translatable("dj_nightclub.midi.opt.sens.tooltip")));
            px += 88;

            this.addRenderableWidget((new NeonButton(px, py, 96, 14, () -> {
               return Component.translatable(selBinding.centered() ? "dj_nightclub.midi.opt.enc_64" : "dj_nightclub.midi.opt.enc_2s");
            }, () -> -8585392, () -> {
               MidiController.mapping().update(selBinding, selBinding.withCentered(!selBinding.centered()));
               MidiController.save();
               this.rebuildWidgets();
            })).tooltip(Component.translatable("dj_nightclub.midi.opt.enc.tooltip")));
            px += 100;
         }

         // Toggle/Hold mode (for SHIFT and TOUCH controls like Pads)
         if (selBinding.action().kind == MidiAction.Kind.TOUCH) {
            this.addRenderableWidget((new NeonButton(px, py, 108, 14, () -> {
               return Component.translatable(selBinding.toggle() ? "dj_nightclub.midi.opt.mode_toggle" : "dj_nightclub.midi.opt.mode_hold");
            }, () -> selBinding.toggle() ? -7859 : -8585392, () -> {
               MidiController.mapping().update(selBinding, selBinding.withToggle(!selBinding.toggle()));
               MidiController.save();
               this.rebuildWidgets();
            })).toggled(selBinding::toggle).tooltip(Component.translatable("dj_nightclub.midi.opt.mode.tooltip")));
         }
      }

      // Footer buttons
      int footY = this.top + this.panelH - 22;
      this.addRenderableWidget((new NeonButton(x, footY, 96, 16, Component.translatable("dj_nightclub.midi.open_folder"), -26082, () -> {
         try {
            Files.createDirectories(MidiController.folder());
         } catch (IOException ignored) {
         }
         Util.getPlatform().openFile(MidiController.folder().toFile());
      })).tooltip(Component.translatable("dj_nightclub.midi.open_folder.tooltip")));

      NeonButton clearAllBtn = (NeonButton)this.addRenderableWidget(new NeonButton(x + 100, footY, 84, 16, Component.translatable("dj_nightclub.midi.clear_all"), -49072, () -> {
         MidiController.mapping().clearAll();
         MidiController.save();
         this.rebuildWidgets();
      }));
      clearAllBtn.active = hasDevice && !MidiController.mapping().bindings().isEmpty();

      this.addRenderableWidget(new NeonButton(this.left + this.panelW - PAD - 60, footY, 60, 16, Component.translatable("gui.done"), -8585392, this::onClose));
   }

   private static float nextSens(float current) {
      for(int i = 0; i < SENS_STEPS.length; ++i) {
         if (SENS_STEPS[i] > current + 0.01F) {
            return SENS_STEPS[i];
         }
      }
      return SENS_STEPS[0];
   }

   private static String formatSens(float s) {
      return s == (float)((int)s) ? String.valueOf((int)s) : String.format(Locale.ROOT, "%.2f", s).replaceAll("0+$", "").replaceAll("\\.$", "");
   }

   @Override
   public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      this.renderBackground(g);
      Theme.panel(g, this.left, this.top, this.panelW, this.panelH);
      g.drawString(this.font, this.title, this.left + PAD, this.top + 6, -1512204, false);

      // Live SHIFT active indicator in header
      if (MidiController.isShiftActive()) {
         String badge = "SHIFT ACTIVO";
         int bw = this.font.width(badge) + 8;
         int bx = this.left + this.panelW - PAD - bw;
         g.fill(bx, this.top + 4, bx + bw, this.top + 15, -1426085632);
         g.renderOutline(bx, this.top + 4, bw, 11, -7859);
         g.drawString(this.font, badge, bx + 4, this.top + 6, -7859, false);
      }

      Theme.glowLine(g, this.left + 1, this.top + 17, this.left + this.panelW - 1, this.editShifted ? -7859 : -16718337);

      int x = this.left + PAD;
      int w = this.panelW - PAD * 2;
      Component stateText;
      int stateColor;
      if (MidiController.device().isEmpty()) {
         stateText = Component.translatable(this.devices.isEmpty() ? "dj_nightclub.midi.state.no_devices" : "dj_nightclub.midi.state.choose");
         stateColor = -7695450;
      } else if (MidiDevices.isOpen()) {
         stateText = Component.translatable(MidiDevices.hasOutput() ? "dj_nightclub.midi.state.connected_lights" : "dj_nightclub.midi.state.connected");
         stateColor = -8585392;
      } else {
         stateText = Component.translatable("dj_nightclub.midi.state.missing");
         stateColor = -26082;
      }
      g.drawString(this.font, this.font.plainSubstrByWidth(stateText.getString(), w), x, this.top + 42, stateColor, false);

      MidiMapping.Message lastMsg = MidiController.lastMessage();
      String statusLine;
      int statusColor;
      if (MidiController.learning() != null) {
         MidiScreen.Row lr = new MidiScreen.Row(MidiController.learning(), MidiController.learningDeck());
         String layerTag = MidiController.learningShifted() ? "[SHIFT] " : "";
         statusLine = I18n.get("dj_nightclub.midi.learning", layerTag + lr.label());
         statusColor = -7859;
      } else if (lastMsg != null && System.currentTimeMillis() - MidiController.lastMessageAt() < 5000L) {
         List<MidiMapping.Binding> matched = MidiController.mapping().matching(lastMsg, MidiController.isShiftActive());
         String mappedTo = matched.isEmpty() ? "" : " \u2192 " + (new MidiScreen.Row(matched.get(0).action(), matched.get(0).deck())).label();
         statusLine = I18n.get("dj_nightclub.midi.last", lastMsg.describe(), lastMsg.value()) + mappedTo;
         statusColor = -16718337;
      } else if (this.editShifted) {
         statusLine = I18n.get("dj_nightclub.midi.hint_shift");
         statusColor = -7859;
      } else {
         statusLine = I18n.get("dj_nightclub.midi.hint");
         statusColor = -7695450;
      }
      g.drawString(this.font, this.font.plainSubstrByWidth(statusLine, w), x, this.top + 53, statusColor, false);

      // List rows
      int rowBoxW = w - 96;
      for(int j1 = 0; j1 < this.listRows && this.scroll + j1 < this.visibleRows.size(); ++j1) {
         MidiScreen.Row row = this.visibleRows.get(this.scroll + j1);
         int ry = this.listTop + j1 * ROW;
         boolean isSelected = row.equals(this.selectedRow);
         boolean isHovered = mouseX >= x && mouseX < x + rowBoxW && mouseY >= ry && mouseY < ry + 13;

         int bg = isSelected ? (this.editShifted ? 1157609728 : 1140916223) : (isHovered ? 520093695 : (j1 % 2 == 0 ? 352321535 : 184549375));
         g.fill(x, ry, x + rowBoxW, ry + 13, bg);
         if (isSelected) {
            g.renderOutline(x, ry, rowBoxW, 13, this.editShifted ? -7859 : -16718337);
         }

         int labelColor = row.action() == MidiAction.SHIFT ? -7859 : (row.deck() == 0 ? Theme.deckAccent(0) : (row.deck() == 1 ? Theme.deckAccent(1) : -1512204));
         g.drawString(this.font, this.font.plainSubstrByWidth(row.label(), rowBoxW / 2 + 12), x + 4, ry + 3, labelColor, false);

         MidiMapping.Binding b = MidiController.mapping().find(row.action(), row.deck(), this.editShifted);
         MidiMapping.Binding other = row.action() == MidiAction.SHIFT ? null : MidiController.mapping().find(row.action(), row.deck(), !this.editShifted);
         String desc = b == null ? "\u2014" : b.describe();
         if (other != null) {
            desc = desc + (this.editShifted ? " (+N)" : " (+S)");
         }
         int descColor = b == null ? (other != null ? -10066330 : -7695450) : (this.editShifted ? -7859 : -16718337);
         g.drawString(this.font, desc, x + rowBoxW - 4 - this.font.width(desc), ry + 3, descColor, false);
      }

      // Scrollbar
      if (this.visibleRows.size() > this.listRows) {
         int barH = this.listRows * ROW - 2;
         int thumbH = Math.max(12, barH * this.listRows / this.visibleRows.size());
         int thumbY = this.listTop + (barH - thumbH) * this.scroll / Math.max(1, this.maxScroll());
         int sbX = this.left + this.panelW - 6;
         g.fill(sbX, this.listTop, sbX + 3, this.listTop + barH, -15987438);
         g.fill(sbX, thumbY, sbX + 3, thumbY + thumbH, this.draggingScroll ? -16718337 : -11906456);
      }

      // Properties panel background
      int propsBarY = this.top + this.panelH - 44;
      g.fill(x, propsBarY, x + w, propsBarY + 18, -16119015);
      g.renderOutline(x, propsBarY, w, 18, -13354420);
      MidiMapping.Binding selBinding = this.selectedRow == null ? null : MidiController.mapping().find(this.selectedRow.action(), this.selectedRow.deck(), this.editShifted);
      if (selBinding == null) {
         String tip = I18n.get("dj_nightclub.midi.opt.empty");
         g.drawString(this.font, this.font.plainSubstrByWidth(tip, w - 8), x + 5, propsBarY + 5, -7695450, false);
      }

      for(Renderable renderable : this.renderables) {
         renderable.render(g, mouseX, mouseY, partialTick);
      }

      Dropdown.renderOpen(g, mouseX, mouseY);
   }

   @Override
   public boolean mouseClicked(double mx, double my, int button) {
      if (Dropdown.clickOpen(mx, my, this.height)) {
         return true;
      }

      // Check scrollbar click/drag
      if (button == 0 && this.visibleRows.size() > this.listRows) {
         int sbX = this.left + this.panelW - 8;
         int barH = this.listRows * ROW - 2;
         if (mx >= sbX && mx <= this.left + this.panelW && my >= this.listTop && my <= this.listTop + barH) {
            this.draggingScroll = true;
            this.updateScrollFromMouse(my);
            return true;
         }
      }

      // Check row selection click
      int x = this.left + PAD;
      int rowBoxW = this.panelW - PAD * 2 - 96;
      if (button == 0 && mx >= x && mx < x + rowBoxW && my >= this.listTop && my < this.listTop + this.listRows * ROW) {
         int idx = this.scroll + (int)((my - this.listTop) / ROW);
         if (idx >= 0 && idx < this.visibleRows.size()) {
            this.selectedRow = this.visibleRows.get(idx);
            this.rebuildWidgets();
            return true;
         }
      }

      return super.mouseClicked(mx, my, button);
   }

   @Override
   public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
      if (this.draggingScroll) {
         this.updateScrollFromMouse(my);
         return true;
      }
      return super.mouseDragged(mx, my, button, dx, dy);
   }

   @Override
   public boolean mouseReleased(double mx, double my, int button) {
      if (this.draggingScroll) {
         this.draggingScroll = false;
         return true;
      }
      return super.mouseReleased(mx, my, button);
   }

   private void updateScrollFromMouse(double my) {
      int barH = Math.max(1, this.listRows * ROW - 2);
      double frac = Mth.clamp((my - this.listTop) / (double)barH, 0.0D, 1.0D);
      int next = (int)Math.round(frac * (double)this.maxScroll());
      if (next != this.scroll) {
         this.scroll = next;
         this.rebuildWidgets();
      }
   }

   @Override
   public boolean mouseScrolled(double mx, double my, double delta) {
      int prev = this.scroll;
      int step = delta > 0.0D ? -2 : 2;
      this.scroll = Mth.clamp(this.scroll + step, 0, this.maxScroll());
      if (this.scroll != prev) {
         this.rebuildWidgets();
      }
      return true;
   }

   @Override
   public boolean keyPressed(int key, int scan, int mods) {
      if (key == 256 && Dropdown.close()) {
         return true;
      }
      if (key == 256 && MidiController.learning() != null) {
         MidiController.cancelLearn();
         return true;
      }
      if (key == 265) { // Up arrow
         int prev = this.scroll;
         this.scroll = Mth.clamp(this.scroll - 1, 0, this.maxScroll());
         if (this.scroll != prev) {
            this.rebuildWidgets();
         }
         return true;
      }
      if (key == 264) { // Down arrow
         int prev = this.scroll;
         this.scroll = Mth.clamp(this.scroll + 1, 0, this.maxScroll());
         if (this.scroll != prev) {
            this.rebuildWidgets();
         }
         return true;
      }
      if (key == 266) { // Page Up
         int prev = this.scroll;
         this.scroll = Mth.clamp(this.scroll - this.listRows, 0, this.maxScroll());
         if (this.scroll != prev) {
            this.rebuildWidgets();
         }
         return true;
      }
      if (key == 267) { // Page Down
         int prev = this.scroll;
         this.scroll = Mth.clamp(this.scroll + this.listRows, 0, this.maxScroll());
         if (this.scroll != prev) {
            this.rebuildWidgets();
         }
         return true;
      }
      return super.keyPressed(key, scan, mods);
   }

   @Override
   public void tick() {
      int sig = MidiController.mapping().bindings().hashCode() * 31
         + MidiController.device().hashCode()
         + (MidiDevices.isOpen() ? 1 : 0)
         + (MidiController.learning() != null ? 7 : 0);
      if (sig != this.signature) {
         this.signature = sig;
         this.rebuildWidgets();
      }
   }

   @Override
   public void onClose() {
      MidiController.cancelLearn();
      if (this.minecraft != null) {
         this.minecraft.setScreen(this.parent);
      }
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }

   private enum Filter {
      ALL("Todo"),
      DECK_A("Deck A"),
      DECK_B("Deck B"),
      GLOBAL("Global"),
      MAPPED("Mapeados");

      private final String label;

      Filter(String label) {
         this.label = label;
      }

      String label() {
         return this.label;
      }
   }

   private static record Row(MidiAction action, int deck) {
      String label() {
         String s = I18n.get(this.action.translationKey());
         return this.action.perDeck ? (this.deck == 0 ? "A \u00b7 " : "B \u00b7 ") + s : s;
      }
   }
}
