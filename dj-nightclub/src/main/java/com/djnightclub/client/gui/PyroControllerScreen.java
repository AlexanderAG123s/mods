package com.djnightclub.client.gui;

import com.djnightclub.DJNightclub;
import com.djnightclub.block.entity.ClientTrackedBlockEntities;
import com.djnightclub.block.entity.LightControllerBlockEntity;
import com.djnightclub.block.entity.PyroControllerBlockEntity;
import com.djnightclub.block.entity.PyroMachineBlockEntity;
import com.djnightclub.client.ClientScreens;
import com.djnightclub.client.gui.widget.LockButton;
import com.djnightclub.client.gui.widget.NeonButton;
import com.djnightclub.client.gui.widget.SwitchDeskTab;
import com.djnightclub.client.render.WorldOverlays;
import com.djnightclub.config.DJNightclubConfig;
import com.djnightclub.light.LightGroupService;
import com.djnightclub.network.ControllerPackets;
import com.djnightclub.network.ModNetwork;
import com.djnightclub.pyro.PyroType;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;

public class PyroControllerScreen extends ScaledScreen {
   public static final int AREA_COLOR = 16744480;
   private static final int[] SECONDS = new int[]{1, 2, 5, 10};
   private static final int PRESET_ROW_H = 16;
   private final BlockPos pos;
   private int left;
   private int top;
   private int panelW;
   private int panelH;
   private static String selectedName;
   private boolean editing;
   private String editingOriginal;
   private EnumSet<PyroType> editTypes = EnumSet.noneOf(PyroType.class);
   private String editName = "";
   private EditBox nameBox;
   private Component status = Component.empty();
   private int rowH = 14;

   public PyroControllerScreen(BlockPos pos) {
      super(Component.translatable("block.dj_nightclub.pyro_controller"));
      this.pos = pos.immutable();
   }

   private PyroPresets.Preset selected() {
      if (selectedName == null) {
         return null;
      } else {
         for(PyroPresets.Preset pyropresets$preset : PyroPresets.all()) {
            if (pyropresets$preset.name().equals(selectedName)) {
               return pyropresets$preset;
            }
         }

         selectedName = null;
         return null;
      }
   }

   private List<PyroMachineBlockEntity> machines(int mask) {
      List<PyroMachineBlockEntity> list = new ArrayList();
      if (this.minecraft != null && this.minecraft.level != null) {
         int i = LightGroupService.range();

         for(PyroMachineBlockEntity pyromachineblockentity : ClientTrackedBlockEntities.pyro()) {
            if (!pyromachineblockentity.isRemoved() && pyromachineblockentity.getLevel() == this.minecraft.level && LightGroupService.inArea(this.minecraft.level, this.pos, pyromachineblockentity.getBlockPos(), i) && (mask == 0 || (mask & 1 << pyromachineblockentity.pyroType().ordinal()) != 0)) {
               list.add(pyromachineblockentity);
            }
         }

         return list;
      } else {
         return list;
      }
   }

   private static int maskOf(PyroType type) {
      return 1 << type.ordinal();
   }

   private int bandMask() {
      PyroPresets.Preset pyropresets$preset = this.selected();
      return pyropresets$preset == null ? 0 : pyropresets$preset.mask();
   }

   protected double pixelsPerUnit() {
      return DJTableScreen.deskScale(DJNightclubConfig.PYRO_DESK_UI_SCALE, 480, 310);
   }

   protected double maxPixelsPerUnit() {
      return DJTableScreen.maxScale(480, 310);
   }

   protected void init() {
      this.applyScale();
      this.panelW = Math.min(this.width - 8, 460);
      this.panelH = Math.min(this.height - 8, 296);
      this.left = (this.width - this.panelW) / 2;
      this.top = (this.height - this.panelH) / 2;
      this.addRenderableWidget(new NeonButton(this.left + this.panelW - 14, this.top + 3, 11, 11, Component.literal("\u00d7"), -49072, this::onClose));
      this.addRenderableWidget(new LockButton(this.left + this.panelW - 106, this.top + 3, this.pos));
      this.addRenderableWidget((new NeonButton(this.left + this.panelW - 120, this.top + 3, 11, 11, Component.literal("\u2699"), -7695450, () -> {
         this.minecraft.setScreen(new ModConfigScreen(this));
      })).tooltip(Component.translatable("dj_nightclub.gui.settings.tooltip")));
      BlockPos blockpos = SwitchDeskTab.findNear(this.minecraft.level, this.pos, LightControllerBlockEntity.class);
      if (blockpos != null) {
         int i = Math.max(1, this.left - 12 - 1);
         this.addRenderableWidget(new SwitchDeskTab(i, this.top + this.panelH / 2 - 20, false, -16718337, Component.translatable("block.dj_nightclub.light_controller"), () -> {
            ClientScreens.openLightController(blockpos);
         }));
      }

      this.addRenderableWidget((new NeonButton(this.left + this.panelW - 92, this.top + 2, 74, 12, () -> {
         return Component.translatable(WorldOverlays.isShowingArea(this.pos) ? "dj_nightclub.gui.hide_area" : "dj_nightclub.gui.show_area");
      }, () -> {
         return -32736;
      }, () -> {
         WorldOverlays.toggleArea(this.pos, 16744480);
      })).toggled(() -> {
         return WorldOverlays.isShowingArea(this.pos);
      }));
      this.buildPresetRow();
      this.rowH = buttonsH(this.card(1)[3]);

      for(int j = 0; j <= PyroType.values().length; ++j) {
         int[] aint = this.card(j);
         if (j == 0) {
            this.buildBand(aint[0] + 4, aint[1], aint[2] - 8, aint[3]);
         } else {
            this.buildSection(PyroType.values()[j - 1], aint[0] + 4, aint[1], aint[2] - 8, aint[3]);
         }
      }

   }

   private void buildPresetRow() {
      int i = this.left + 6;
      int j = this.top + 31;
      int k = this.left + this.panelW - 6;
      if (this.editing) {
         this.nameBox = new EditBox(this.font, i + 1, j + 1, k - i - 2 - 168, 13, Component.translatable("dj_nightclub.gui.preset_name"));
         this.nameBox.setMaxLength(24);
         this.nameBox.setHint(Component.translatable("dj_nightclub.gui.preset_name").withStyle(ChatFormatting.DARK_GRAY));
         this.nameBox.setValue(this.editName);
         this.nameBox.setResponder((s) -> {
            this.editName = s;
         });
         this.addRenderableWidget(this.nameBox);
         this.addRenderableWidget(new NeonButton(k - 164, j, 80, 15, Component.translatable("dj_nightclub.gui.preset_save"), -8585392, this::saveEdit));
         this.addRenderableWidget(new NeonButton(k - 80, j, 80, 15, Component.translatable("dj_nightclub.gui.cancel"), -49072, () -> {
            this.editing = false;
            this.status = Component.empty();
            this.rebuildWidgets();
         }));
      } else {
         Component component = Component.translatable("dj_nightclub.gui.pyro_preset_all");
         int i1 = this.font.width(component) + 12;
         this.addRenderableWidget((new NeonButton(i, j, i1, 15, component, -16718337, () -> {
            this.select((String)null);
         })).toggled(() -> {
            return this.selected() == null;
         }));
         int bx = i + i1 + 3;
         PyroPresets.Preset pyropresets$preset = this.selected();
         int j1 = 18 + (pyropresets$preset != null ? 38 : 0);
         int k1 = k - j1 - 3;

         for(PyroPresets.Preset pyropresets$preset1 : PyroPresets.all()) {
            int l1 = Math.min(110, this.font.width(pyropresets$preset1.name()) + 12);
            if (bx + l1 > k1) {
               break;
            }

            this.addRenderableWidget((new NeonButton(bx, j, l1, 15, Component.literal(this.font.plainSubstrByWidth(pyropresets$preset1.name(), l1 - 8)), -26082, () -> {
               this.select(pyropresets$preset1.name());
            })).toggled(() -> {
               return pyropresets$preset1.name().equals(selectedName);
            }).tooltip(this.typesTooltip(pyropresets$preset1)));
            bx += l1 + 3;
         }

         int i2 = k - j1;
         this.addRenderableWidget((new NeonButton(i2, j, 16, 15, Component.literal("+"), -8585392, () -> {
            this.startEdit((PyroPresets.Preset)null);
         })).tooltip(Component.translatable("dj_nightclub.gui.pyro_preset_new")));
         if (pyropresets$preset != null) {
            this.addRenderableWidget((new NeonButton(i2 + 19, j, 16, 15, Component.literal("\u270e"), -7859, () -> {
               this.startEdit(pyropresets$preset);
            })).tooltip(Component.translatable("dj_nightclub.gui.preset_edit")));
            this.addRenderableWidget((new NeonButton(i2 + 38, j, 16, 15, Component.literal("\u2715"), -49072, () -> {
               PyroPresets.delete(pyropresets$preset.name());
               this.status = Component.translatable("dj_nightclub.gui.preset_deleted", new Object[]{pyropresets$preset.name()});
               this.select((String)null);
            })).tooltip(Component.translatable("dj_nightclub.gui.preset_delete")));
         }

      }
   }

   private Component typesTooltip(PyroPresets.Preset p) {
      MutableComponent mutablecomponent = Component.empty();
      boolean flag = true;

      for(PyroType pyrotype : p.types()) {
         if (!flag) {
            mutablecomponent.append(", ");
         }

         mutablecomponent.append(Component.translatable(pyrotype.translationKey()));
         flag = false;
      }

      return mutablecomponent;
   }

   private void select(String name) {
      selectedName = name;
      this.rebuildWidgets();
   }

   private void startEdit(PyroPresets.Preset p) {
      this.editing = true;
      this.editingOriginal = p == null ? null : p.name();
      this.editTypes = p == null ? EnumSet.noneOf(PyroType.class) : EnumSet.copyOf(p.types());
      this.editName = p == null ? "" : p.name();
      this.status = Component.translatable("dj_nightclub.gui.pyro_preset_pick");
      this.rebuildWidgets();
   }

   private void saveEdit() {
      String s = this.editName.strip();
      if (s.isEmpty()) {
         s = Component.translatable("dj_nightclub.gui.preset_default_name", new Object[]{PyroPresets.all().size() + 1}).getString();
      }

      if (this.editTypes.isEmpty()) {
         this.status = Component.translatable("dj_nightclub.gui.pyro_preset_empty");
      } else {
         PyroPresets.Preset pyropresets$preset = PyroPresets.save(this.editingOriginal, s, this.editTypes);
         if (pyropresets$preset == null) {
            this.status = Component.translatable("dj_nightclub.gui.pyro_preset_full", new Object[]{24});
         } else {
            this.editing = false;
            selectedName = pyropresets$preset.name();
            this.status = Component.translatable("dj_nightclub.gui.preset_saved", new Object[]{pyropresets$preset.name(), pyropresets$preset.types().size()});
            this.rebuildWidgets();
         }
      }
   }

   public void savePresetForTest(String name, PyroType... types) {
      this.startEdit((PyroPresets.Preset)null);
      this.editName = name;
      this.editTypes = EnumSet.noneOf(PyroType.class);
      Collections.addAll(this.editTypes, types);
      this.saveEdit();
   }

   private int[] card(int i) {
      int topY = this.top + 32 + 16 + 2;
      int j = 32;
      if (i == 0) {
         return new int[]{this.left + 4, topY, this.panelW - 8, j};
      } else {
         int k = (PyroType.values().length + 1) / 2;
         int l = topY + j + 4;
         int i1 = (this.top + this.panelH - 4 - l) / k;
         int j1 = (this.panelW - 8 - 4) / 2;
         int k1 = i - 1;
         return new int[]{this.left + 4 + k1 % 2 * (j1 + 4), l + k1 / 2 * i1, j1, i1};
      }
   }

   private void buildBand(int x, int y, int w, int h) {
      List<NeonButton> list = new ArrayList();
      list.add((new NeonButton(0, 0, 0, 14, Component.translatable("dj_nightclub.gui.pyro_on"), -8585392, () -> {
         this.sendMask(1, 0);
      })).toggled(() -> {
         return this.machines(this.bandMask()).stream().anyMatch(PyroMachineBlockEntity::isContinuous);
      }).tooltip(Component.translatable("dj_nightclub.gui.pyro_on.tooltip")));
      list.add((new NeonButton(0, 0, 0, 14, Component.translatable("dj_nightclub.gui.pyro_off"), -49072, () -> {
         this.sendMask(2, 0);
      })).tooltip(Component.translatable("dj_nightclub.gui.pyro_off")));

      for(int i : SECONDS) {
         list.add((new NeonButton(0, 0, 0, 14, Component.literal(i + " s"), -16718337, () -> {
            this.sendMask(0, i * 20);
         })).tooltip(Component.translatable("dj_nightclub.gui.pyro_pulse.tooltip", new Object[]{i})));
      }

      this.layoutRow(list, x, buttonsY(y, h), w, !this.editing && !this.machines(this.bandMask()).isEmpty());
   }

   private void buildSection(PyroType type, int x, int y, int w, int h) {
      int i = color(type);
      boolean flag = !this.machines(maskOf(type)).isEmpty();
      if (this.editing) {
         this.addRenderableWidget((new NeonButton(x - 2, y + 15, w + 4, h - 19, () -> {
            return Component.translatable(this.editTypes.contains(type) ? "dj_nightclub.gui.pyro_preset_in" : "dj_nightclub.gui.pyro_preset_out");
         }, () -> {
            return this.editTypes.contains(type) ? i : -7695450;
         }, () -> {
            if (!this.editTypes.remove(type)) {
               this.editTypes.add(type);
            }

         })).toggled(() -> {
            return this.editTypes.contains(type);
         }));
      } else {
         List<NeonButton> list = new ArrayList();
         list.add((new NeonButton(0, 0, 0, 14, Component.literal("\u25b6"), -8585392, () -> {
            this.send(type, 1, 0);
         })).toggled(() -> {
            return this.machines(maskOf(type)).stream().anyMatch(PyroMachineBlockEntity::isContinuous);
         }).tooltip(Component.translatable("dj_nightclub.gui.pyro_on.tooltip")));
         list.add((new NeonButton(0, 0, 0, 14, Component.literal("\u25a0"), -49072, () -> {
            this.send(type, 2, 0);
         })).tooltip(Component.translatable("dj_nightclub.gui.pyro_off")));

         for(int j : SECONDS) {
            list.add((new NeonButton(0, 0, 0, 14, Component.literal(String.valueOf(j)), i, () -> {
               this.send(type, 0, j * 20);
            })).tooltip(Component.translatable("dj_nightclub.gui.pyro_pulse.tooltip", new Object[]{j})));
         }

         this.layoutRow(list, x, buttonsY(y, h), w, flag);
      }
   }

   private static int buttonsY(int y, int h) {
      return y + Math.max(14, h - 18);
   }

   private static int buttonsH(int h) {
      return h < 32 ? 12 : 14;
   }

   private void layoutRow(List<NeonButton> buttons, int x, int y, int w, boolean active) {
      int i = buttons.size();
      int j = (w - (i - 1) * 3) / i;

      for(int k = 0; k < i; ++k) {
         NeonButton neonbutton = (NeonButton)buttons.get(k);
         neonbutton.setX(x + k * (j + 3));
         neonbutton.setY(y);
         neonbutton.setWidth(j);
         neonbutton.setHeight(this.rowH);
         neonbutton.active = active;
         this.addRenderableWidget(neonbutton);
      }

   }

   private void send(PyroType type, int op, int ticks) {
      ModNetwork.sendToServer(new ControllerPackets.Pyro(this.pos, type, op, ticks));
   }

   private void sendMask(int op, int ticks) {
      ModNetwork.sendToServer(new ControllerPackets.Pyro(this.pos, (PyroType)null, op, ticks, this.bandMask()));
   }

   private static ResourceLocation icon(PyroType type) {
      return DJNightclub.id("textures/gui/pyro_" + type.name().toLowerCase() + ".png");
   }

   private void drawIcons(GuiGraphics g, List<PyroType> list, int x, int y, int max) {
      for(int i = 0; i < Math.min(max, list.size()); ++i) {
         g.blit(icon(list.get(i)), x + i * 13, y, 0.0F, 0.0F, 12, 12, 12, 12);
      }

   }

   static int color(PyroType type) {
      if (type == null) {
         return -16718337;
      } else {
         int i;
         switch (type) {
            case SMOKE:
               i = -4668202;
               break;
            case FLAME:
               i = -26082;
               break;
            case CONFETTI:
               i = -55096;
               break;
            case SPARKS:
               i = -11654;
               break;
            case STREAMER:
               i = -8585392;
               break;
            case BUBBLES:
               i = -7347201;
               break;
            case FOAM:
               i = -854273;
               break;
            case CO2:
               i = -4656897;
               break;
            case FIREWORKS:
               i = -49056;
               break;
            default:
               throw new IllegalStateException();
         }

         return i;
      }
   }

   public void tick() {
      if (this.minecraft == null || this.minecraft.player == null || !(this.minecraft.level.getBlockEntity(this.pos) instanceof PyroControllerBlockEntity) || ClientScreens.lockedOut(this.pos) || this.minecraft.player.distanceToSqr(this.pos.getCenter()) > DJNightclubConfig.interactDistanceSq()) {
         this.onClose();
      }

   }

   public boolean keyPressed(int key, int scan, int mods) {
      if (this.nameBox != null && this.nameBox.isFocused() && key != 256) {
         return this.nameBox.keyPressed(key, scan, mods) || super.keyPressed(key, scan, mods);
      } else {
         return super.keyPressed(key, scan, mods);
      }
   }

   protected void renderScaled(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      this.renderBackground(g);
      Theme.panel(g, this.left, this.top, this.panelW, this.panelH);
      g.drawString(this.font, this.title, this.left + 8, this.top + 4, -1512204, false);
      Theme.glowLine(g, this.left + 1, this.top + 15, this.left + this.panelW - 1, -26082);
      int i = LightGroupService.range();
      Component component = Component.translatable("dj_nightclub.gui.controller_area", new Object[]{i * 2 + 1, this.pos.getX(), this.pos.getY(), this.pos.getZ()});
      g.drawString(this.font, component, this.left + 8, this.top + 20, -7695450, false);
      if (!this.status.getString().isEmpty()) {
         int j = this.left + 14 + this.font.width(component);
         g.drawString(this.font, this.font.plainSubstrByWidth(this.status.getString(), this.left + this.panelW - 8 - j), j, this.top + 20, -8585392, false);
      }

      long i2 = this.minecraft.level.getGameTime();

      for(int k = 0; k <= PyroType.values().length; ++k) {
         PyroType pyrotype = k == 0 ? null : PyroType.values()[k - 1];
         int[] aint = this.card(k);
         int l = pyrotype == null ? (this.editing ? 0 : this.bandMask()) : maskOf(pyrotype);
         List<PyroMachineBlockEntity> list = this.machines(l);
         long i1 = list.stream().filter((m) -> {
            return m.isActive(i2);
         }).count();
         Theme.inset(g, aint[0], aint[1], aint[2], aint[3] - 2);
         int j1 = color(pyrotype);
         boolean flag = list.isEmpty() || this.editing && pyrotype != null && !this.editTypes.contains(pyrotype);
         g.fill(aint[0], aint[1], aint[0] + 2, aint[1] + aint[3] - 2, flag ? -13354420 : j1);
         PyroPresets.Preset pyropresets$preset = this.selected();
         Component component1;
         List<PyroType> list1;
         if (pyrotype == null) {
            if (this.editing) {
               component1 = Component.translatable("dj_nightclub.gui.pyro_preset_editing", new Object[]{this.editTypes.size()});
               list1 = new ArrayList<>(this.editTypes);
            } else if (pyropresets$preset != null) {
               component1 = Component.literal(pyropresets$preset.name());
               list1 = new ArrayList<>(pyropresets$preset.types());
            } else {
               component1 = Component.translatable("dj_nightclub.gui.pyro_all");
               list1 = List.of(PyroType.values());
            }
         } else {
            component1 = Component.translatable(pyrotype.translationKey());
            list1 = List.of(pyrotype);
         }

         Component component2 = list.isEmpty() ? Component.translatable(pyrotype == null ? "dj_nightclub.gui.pyro_none" : "dj_nightclub.gui.pyro_none_short") : Component.translatable("dj_nightclub.gui.pyro_count_short", new Object[]{list.size(), i1});
         int k1 = pyrotype == null ? Math.max(0, Math.min(9, (aint[2] - 160) / 13)) : 1;
         this.drawIcons(g, list1, aint[0] + 5, aint[1] + 3, k1);
         int l1 = aint[0] + 7 + Math.min(k1, list1.size()) * 13;
         g.drawString(this.font, this.font.plainSubstrByWidth(component1.getString(), aint[2] - (l1 - aint[0]) - this.font.width(component2) - 10), l1, aint[1] + 5, flag ? -7695450 : j1, false);
         g.drawString(this.font, component2, aint[0] + aint[2] - 5 - this.font.width(component2), aint[1] + 5, -7695450, false);
      }

      for(Renderable renderable : this.renderables) {
         renderable.render(g, mouseX, mouseY, partialTick);
      }

   }

   public boolean isPauseScreen() {
      return false;
   }
}
