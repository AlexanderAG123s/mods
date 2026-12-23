package com.djnightclub.client.gui;

import com.djnightclub.block.entity.ClientTrackedBlockEntities;
import com.djnightclub.block.entity.ColoredLightBlockEntity;
import com.djnightclub.block.entity.LightControllerBlockEntity;
import com.djnightclub.block.entity.NeonSignBlockEntity;
import com.djnightclub.block.entity.PyroControllerBlockEntity;
import com.djnightclub.client.ClientScreens;
import com.djnightclub.client.gui.widget.ColorSwatch;
import com.djnightclub.client.gui.widget.Dropdown;
import com.djnightclub.client.gui.widget.IconTabButton;
import com.djnightclub.client.gui.widget.LightListWidget;
import com.djnightclub.client.gui.widget.LockButton;
import com.djnightclub.client.gui.widget.NeonButton;
import com.djnightclub.client.gui.widget.NeonSlider;
import com.djnightclub.client.gui.widget.SwitchDeskTab;
import com.djnightclub.client.render.WorldOverlays;
import com.djnightclub.config.DJNightclubConfig;
import com.djnightclub.dj.CueMemory;
import com.djnightclub.dj.DeckState;
import com.djnightclub.light.AmbientMode;
import com.djnightclub.light.ColorMode;
import com.djnightclub.light.LightColors;
import com.djnightclub.light.LightConfig;
import com.djnightclub.light.LightGroupService;
import com.djnightclub.light.LightShow;
import com.djnightclub.light.LightType;
import com.djnightclub.light.MovePattern;
import com.djnightclub.light.MovementMode;
import com.djnightclub.light.SceneAdvance;
import com.djnightclub.network.ControllerPackets;
import com.djnightclub.network.LightGroupPacket;
import com.djnightclub.network.ModNetwork;
import com.djnightclub.network.SequencerPackets;
import com.djnightclub.network.ShowPacket;
import com.djnightclub.pyro.PyroType;
import com.djnightclub.registry.ModItems;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

public class LightControllerScreen extends ScaledScreen {
   private static final long SEND_INTERVAL_MS = 120L;
   public static final int AREA_COLOR = 3211104;
   private final BlockPos pos;
   private LightType tab;
   private BlockPos selected;
   private LightEditor editor;
   private boolean dirty;
   private long lastSent;
   private int left;
   private int top;
   private int panelW;
   private int panelH;
   private AmbientMode lastAmbient;
   private EditBox presetName;
   private int presetPage;
   private Component presetStatus = Component.empty();
   private static final int PRESET_ROWS = 4;
   private static final String GRID_PREF = "light_presets_grid";
   private static String editingPreset;
   private static List<ControllerPackets.ApplyPreset.Entry> editingEntries = List.of();
   private static List<ControllerPackets.ApplyPreset.Entry> beforeEditing = List.of();
   private static BlockPos editingAt;
   private static boolean editingLegacy;
   private boolean sequencerView;
   private boolean showView;
   private int showScroll;
   private int showExtra;
   private int showCat;
   private int showTarget = -1;
   private int showHow;
   private int showScene = 2;
   private int showStep;
   private int showColor = 16719904;
   private int showSpeed = 100;
   private int[] seqSteps;
   private SceneAdvance seqAdvance;
   private int pendingStep = -1;
   private LightPresets.Preset pendingPreset;
   private int pendingTicks;
   private Component seqNotice = Component.empty();
   private static final AmbientMode[] SEQ_CYCLE = new AmbientMode[]{AmbientMode.RELAXED, AmbientMode.DISCO, AmbientMode.RAVE, AmbientMode.RAVE_MUSIC, AmbientMode.CUSTOM};
   private static final LightShow.Kind K_ON = LightShow.Kind.LIGHTS_ON;
   private static final LightShow.Kind K_OFF = LightShow.Kind.LIGHTS_OFF;
   private static final LightShow.Kind K_COLOR = LightShow.Kind.COLOR;
   private static final LightShow.Kind K_SCENE = LightShow.Kind.SCENE;
   private static final LightShow.Kind K_STEP = LightShow.Kind.STEP;
   private static final LightShow.Kind K_PYRO = LightShow.Kind.PYRO;
   private static final AmbientMode[] SHOW_SCENES = new AmbientMode[]{AmbientMode.RELAXED, AmbientMode.DISCO, AmbientMode.RAVE, AmbientMode.RAVE_MUSIC};
   private static final int[] SHOW_FIRE = new int[]{20, 0, 100};
   private static final int SHOW_ROW = 14;
   private int showListY;
   private int showActionY;
   private int showSignature;
   private boolean showDragging;
   private static final LightConfig FILLER = new LightConfig(true, 16720072, 80, ColorMode.CYCLE, 1.0F, MovementMode.AUTO, MovePattern.CIRCLE, 0.0F, 30.0F, 8.0F);
   private EditBox neonBox;
   private BlockPos neonTarget;
   private String neonText = "";
   private String neonSent = "";
   private long neonEdited;
   private boolean areaPopup;

   public LightControllerScreen(BlockPos pos, LightControllerBlockEntity be) {
      super(Component.translatable("block.dj_nightclub.light_controller"));
      this.pos = pos.immutable();
      this.lastAmbient = be.getAmbient();
      this.seqSteps = be.steps();
      this.seqAdvance = be.advance();
   }

   private LightControllerBlockEntity controller() {
      if (this.minecraft != null && this.minecraft.level != null) {
         BlockEntity blockentity = this.minecraft.level.getBlockEntity(this.pos);
         LightControllerBlockEntity lightcontrollerblockentity1;
         if (blockentity instanceof LightControllerBlockEntity) {
            LightControllerBlockEntity lightcontrollerblockentity = (LightControllerBlockEntity)blockentity;
            lightcontrollerblockentity1 = lightcontrollerblockentity;
         } else {
            lightcontrollerblockentity1 = null;
         }

         return lightcontrollerblockentity1;
      } else {
         return null;
      }
   }

   private List<ColoredLightBlockEntity> lightsOf(LightType type) {
      List<ColoredLightBlockEntity> list = new ArrayList();
      if (this.minecraft != null && this.minecraft.level != null) {
         int i = LightGroupService.range();

         for(ColoredLightBlockEntity coloredlightblockentity : ClientTrackedBlockEntities.lights()) {
            if (!coloredlightblockentity.isRemoved() && coloredlightblockentity.getLevel() == this.minecraft.level && coloredlightblockentity.lightType() == type && LightGroupService.inArea(this.minecraft.level, this.pos, coloredlightblockentity.getBlockPos(), i)) {
               list.add(coloredlightblockentity);
            }
         }

         list.sort(Comparator.comparingInt((ColoredLightBlockEntity lx) -> {
            return lx.getNumber() <= 0 ? Integer.MAX_VALUE : lx.getNumber();
         }).thenComparingLong((ColoredLightBlockEntity lx) -> {
            return lx.getBlockPos().asLong();
         }));
         return list;
      } else {
         return list;
      }
   }

   private ColoredLightBlockEntity selectedLight() {
      if (this.selected != null && this.minecraft != null && this.minecraft.level != null) {
         BlockEntity blockentity = this.minecraft.level.getBlockEntity(this.selected);
         ColoredLightBlockEntity coloredlightblockentity1;
         if (blockentity instanceof ColoredLightBlockEntity) {
            ColoredLightBlockEntity coloredlightblockentity = (ColoredLightBlockEntity)blockentity;
            coloredlightblockentity1 = coloredlightblockentity;
         } else {
            coloredlightblockentity1 = null;
         }

         return coloredlightblockentity1;
      } else {
         return null;
      }
   }

   protected double pixelsPerUnit() {
      return DJTableScreen.deskScale(DJNightclubConfig.LIGHT_DESK_UI_SCALE, 500, 280);
   }

   protected double maxPixelsPerUnit() {
      return DJTableScreen.maxScale(500, 280);
   }

   protected void init() {
      this.applyScale();
      Dropdown.close();
      ModNetwork.sendToServer(new ControllerPackets.Refresh(this.pos));
      this.panelW = Math.min(this.width - 8, 480);
      this.panelH = Math.min(this.height - 8, 262);
      this.left = (this.width - this.panelW) / 2;
      this.top = (this.height - this.panelH) / 2;
      this.addRenderableWidget(new NeonButton(this.left + this.panelW - 14, this.top + 3, 11, 11, Component.literal("\u00d7"), -49072, this::onClose));
      this.addRenderableWidget(new LockButton(this.left + this.panelW - 106, this.top + 3, this.pos));
      this.addRenderableWidget((new NeonButton(this.left + this.panelW - 120, this.top + 3, 11, 11, Component.literal("\u2699"), -7695450, () -> {
         this.minecraft.setScreen(new ModConfigScreen(this));
      })).tooltip(Component.translatable("dj_nightclub.gui.settings.tooltip")));
      BlockPos blockpos = SwitchDeskTab.findNear(this.minecraft.level, this.pos, PyroControllerBlockEntity.class);
      if (blockpos != null) {
         int i = Math.min(this.left + this.panelW + 1, this.width - 12 - 1);
         this.addRenderableWidget(new SwitchDeskTab(i, this.top + this.panelH / 2 - 20, true, -32736, Component.translatable("block.dj_nightclub.pyro_controller"), () -> {
            ClientScreens.openPyroController(blockpos);
         }));
      }

      this.addRenderableWidget((new NeonButton(this.left + this.panelW - 92, this.top + 2, 74, 12, () -> {
         return Component.translatable(WorldOverlays.isShowingArea(this.pos) ? "dj_nightclub.gui.hide_area" : "dj_nightclub.gui.show_area");
      }, () -> {
         return -13566112;
      }, () -> {
         WorldOverlays.toggleArea(this.pos, 3211104);
      })).toggled(() -> {
         return WorldOverlays.isShowingArea(this.pos);
      }).tooltip(Component.translatable("dj_nightclub.gui.show_area.tooltip")));
      LightType[] alighttype = LightType.values();
      Component component = Component.translatable("dj_nightclub.gui.tab.general");
      int j = this.font.width(component) + 12;
      int k = (this.panelW - 8 - j - 2 - (alighttype.length - 1) * 2) / alighttype.length;
      int l = this.top + 18;
      this.addRenderableWidget((new NeonButton(this.left + 4, l, j, 18, component, -55096, () -> {
         this.sequencerView = false;
         this.showView = false;
         this.switchTab((LightType)null);
         this.rebuildWidgets();
      })).toggled(() -> {
         return this.tab == null;
      }));

      for(int i1 = 0; i1 < alighttype.length; ++i1) {
         LightType lighttype = alighttype[i1];
         int j1 = this.lightsOf(lighttype).size();
         NeonButton neonbutton = (new IconTabButton(this.left + 4 + j + 2 + i1 * (k + 2), l, k, 18, iconFor(lighttype), j1, -16718337, () -> {
            this.switchTab(lighttype);
         })).toggled(() -> {
            return this.tab == lighttype;
         });
         boolean flag = !this.lightsOf(lighttype).isEmpty();
         neonbutton.active = flag;
         Component component1 = Component.translatable(lighttype.translationKey() + ".plural");
         neonbutton.tooltip(flag ? component1.copy().append(": ").append(Component.translatable("dj_nightclub.gui.type_count", new Object[]{j1})) : Component.translatable("dj_nightclub.gui.type_none", new Object[]{component1}));
         this.addRenderableWidget(neonbutton);
      }

      if (this.isEditingHere()) {
         int k1 = this.left + this.panelW - 4 - 222;
         this.addRenderableWidget((new NeonButton(k1, this.top + 36, 70, 13, Component.translatable("dj_nightclub.gui.preset_update"), -16718337, this::updateEditing)).tooltip(Component.translatable("dj_nightclub.gui.preset_update.tooltip")));
         this.addRenderableWidget((new NeonButton(k1 + 74, this.top + 36, 70, 13, Component.translatable("dj_nightclub.gui.preset_save"), -8585392, this::saveEditing)).tooltip(Component.translatable("dj_nightclub.gui.preset_save_edit.tooltip")));
         this.addRenderableWidget((new NeonButton(k1 + 148, this.top + 36, 70, 13, Component.translatable("dj_nightclub.gui.cancel"), -49072, this::cancelEditing)).tooltip(Component.translatable("dj_nightclub.gui.preset_cancel.tooltip")));
      }

      int l1 = this.top + 50;
      if (this.tab == null) {
         this.buildGeneral(l1);
      } else {
         this.buildTypeTab(l1);
      }

   }

   public void selectLightForTest(BlockPos p) {
      this.select(p);
   }

   public void openAreaPopupForTest(boolean open) {
      this.areaPopup = open;
   }

   public void showHowForTest(String how) {
      this.showHow = Math.max(0, Arrays.asList(this.showHows()).indexOf(how));
      this.rebuildWidgets();
   }

   public void openShowForTest() {
      this.switchTab((LightType)null);
      this.sequencerView = false;
      this.showView = true;
      this.rebuildWidgets();
   }

   public void selectTabForTest(LightType t) {
      this.switchTab(t);
   }

   private static ItemStack iconFor(LightType t) {
      Item item1;
      switch (t) {
         case SPOTLIGHT:
            item1 = (Item)ModItems.DISCO_SPOTLIGHT.get();
            break;
         case LASER:
            item1 = (Item)ModItems.LASER.get();
            break;
         case LAMP:
            item1 = (Item)ModItems.RGB_LAMP.get();
            break;
         case TORCH:
            item1 = (Item)ModItems.RGB_TORCH.get();
            break;
         case PANEL:
            item1 = (Item)ModItems.LIGHT_PANEL.get();
            break;
         case FLOOR_PAD:
            item1 = (Item)ModItems.FLOOR_PAD.get();
            break;
         case DISCO_BALL:
            item1 = (Item)ModItems.DISCO_BALL.get();
            break;
         case STROBE:
            item1 = (Item)ModItems.STROBE.get();
            break;
         case LED_BAR:
            item1 = (Item)ModItems.LED_BAR.get();
            break;
         case LED_SCREEN:
            item1 = (Item)ModItems.LED_SCREEN.get();
            break;
         case NEON:
            item1 = (Item)ModItems.NEON_SIGN.get();
            break;
         case WASH:
            item1 = (Item)ModItems.WASH_LIGHT.get();
            break;
         default:
            throw new IllegalStateException();
      }

      Item item = item1;
      return new ItemStack(item);
   }

   private void switchTab(LightType t) {
      if (this.tab != t) {
         this.flush(true);
         this.tab = t;
         this.selected = null;
         this.editor = null;
         this.rebuildWidgets();
      }
   }

   private void select(BlockPos p) {
      this.flush(true);
      this.selected = p;
      this.editor = null;
      this.rebuildWidgets();
   }

   private void buildGeneral(int y) {
      int i = this.left + 8;
      int j = this.panelW - 16;
      if (this.sequencerView) {
         this.buildSequencer(i, y, j);
      } else if (this.showView) {
         this.buildShow(i, y, j);
      } else {
         AmbientMode[] aambientmode = new AmbientMode[]{AmbientMode.RELAXED, AmbientMode.DISCO, AmbientMode.RAVE, AmbientMode.RAVE_MUSIC};
         int k = (j - (aambientmode.length - 1) * 4) / aambientmode.length;

         for(int l = 0; l < aambientmode.length; ++l) {
            AmbientMode ambientmode = aambientmode[l];
            this.addRenderableWidget((new NeonButton(i + l * (k + 4), y, k, 18, Component.translatable(ambientmode.translationKey()), ambientColor(ambientmode), () -> {
               this.lastAmbient = ambientmode;
               ModNetwork.sendToServer(new LightGroupPacket(this.pos, LightGroupPacket.Operation.APPLY, ambientmode, FILLER));
            })).toggled(() -> {
               return this.lastAmbient == ambientmode;
            }));
         }

         int j1 = (j - 12) / 4;
         this.addRenderableWidget(new NeonButton(i, y + 28, j1, 16, Component.translatable("dj_nightclub.gui.all_on"), -8585392, () -> {
            ModNetwork.sendToServer(new LightGroupPacket(this.pos, LightGroupPacket.Operation.ALL_ON, AmbientMode.CUSTOM, FILLER));
         }));
         this.addRenderableWidget(new NeonButton(i + j1 + 4, y + 28, j1, 16, Component.translatable("dj_nightclub.gui.all_off"), -49072, () -> {
            ModNetwork.sendToServer(new LightGroupPacket(this.pos, LightGroupPacket.Operation.ALL_OFF, AmbientMode.CUSTOM, FILLER));
         }));
         int k1 = j - 3 * (j1 + 4) - 22;
         this.addRenderableWidget((new NeonButton(i + 3 * (j1 + 4) + k1 + 4, y + 28, 18, 16, () -> {
            return Component.literal(this.controller() != null && this.controller().isShowOn() ? "\u25a0" : "\u25b6");
         }, () -> {
            return this.controller() != null && this.controller().isShowOn() ? -8585392 : -7695450;
         }, () -> {
            LightControllerBlockEntity lightcontrollerblockentity = this.controller();
            boolean flag = lightcontrollerblockentity == null || !lightcontrollerblockentity.isShowOn();
            ModNetwork.sendToServer(new ShowPacket(this.pos, flag ? ShowPacket.Op.ON : ShowPacket.Op.OFF, 0, 0, 0, 0));
         })).toggled(() -> {
            return this.controller() != null && this.controller().isShowOn();
         }).tooltip(Component.translatable("dj_nightclub.show.quick.tooltip")));
         this.addRenderableWidget((new NeonButton(i + 3 * (j1 + 4), y + 28, k1, 16, () -> {
            LightControllerBlockEntity lightcontrollerblockentity = this.controller();
            return Component.translatable(lightcontrollerblockentity != null && lightcontrollerblockentity.isShowOn() ? "dj_nightclub.show.button_on" : "dj_nightclub.show.button");
         }, () -> {
            return -7859;
         }, () -> {
            this.showView = true;
            this.rebuildWidgets();
         })).toggled(() -> {
            return this.controller() != null && this.controller().isShowOn();
         }).tooltip(Component.translatable("dj_nightclub.show.button.tooltip")));
         this.addRenderableWidget((new NeonButton(i + 2 * (j1 + 4), y + 28, j1, 16, () -> {
            LightControllerBlockEntity lightcontrollerblockentity = this.controller();
            return Component.translatable(lightcontrollerblockentity != null && lightcontrollerblockentity.isRunning() ? "dj_nightclub.gui.sequencer_running" : "dj_nightclub.gui.sequencer");
         }, () -> {
            return -5226241;
         }, () -> {
            this.sequencerView = true;
            this.rebuildWidgets();
         })).toggled(() -> {
            return this.controller() != null && this.controller().isRunning();
         }).tooltip(Component.translatable("dj_nightclub.gui.sequencer.tooltip")));
         this.buildPresets(i, y + 70, j);
         int i1 = this.font.width(Component.translatable("dj_nightclub.gui.area_button", new Object[]{this.totalLights()})) + 16;
         this.addRenderableWidget((new NeonButton(i, this.top + this.panelH - 22, i1, 16, () -> {
            return Component.translatable("dj_nightclub.gui.area_button", new Object[]{this.totalLights()});
         }, () -> {
            return -16718337;
         }, () -> {
            this.areaPopup = true;
         })).tooltip(Component.translatable("dj_nightclub.gui.area_button.tooltip")));
      }
   }

   private String[] showHows() {
      if (this.showCat == 1) {
         return new String[]{"fire_short", "fire_normal", "fire_long"};
      } else {
         return this.showTarget < 0 ? new String[]{"on", "off", "color", "speed", "scene", "step"} : new String[]{"on", "off", "color", "speed"};
      }
   }

   private int[] showPick() {
      String[] astring = this.showHows();
      int[] aint;
      switch (astring[Math.max(0, Math.min(this.showHow, astring.length - 1))]) {
         case "off":
            aint = new int[]{K_OFF.ordinal(), 0, this.showTarget};
            break;
         case "color":
            aint = new int[]{K_COLOR.ordinal(), this.showColor, this.showTarget};
            break;
         case "speed":
            aint = new int[]{LightShow.Kind.SPEED.ordinal(), this.showSpeed, this.showTarget};
            break;
         case "snapshot":
            aint = new int[]{LightShow.Kind.SNAPSHOT.ordinal(), 0, this.showTarget};
            break;
         case "scene":
            aint = new int[]{K_SCENE.ordinal(), SHOW_SCENES[this.showScene].ordinal(), -1};
            break;
         case "step":
            aint = new int[]{K_STEP.ordinal(), this.showStep, -1};
            break;
         case "fire_short":
            aint = new int[]{K_PYRO.ordinal(), SHOW_FIRE[0], this.showTarget};
            break;
         case "fire_normal":
            aint = new int[]{K_PYRO.ordinal(), SHOW_FIRE[1], this.showTarget};
            break;
         case "fire_long":
            aint = new int[]{K_PYRO.ordinal(), SHOW_FIRE[2], this.showTarget};
            break;
         default:
            aint = new int[]{K_ON.ordinal(), 0, this.showTarget};
      }

      return aint;
   }

   static Component showLabel(LightShow.Cue raw) {
      LightShow.Cue lightshow$cue = LightShow.Cue.clean(raw.timeMs(), raw.kind(), raw.arg(), raw.target());
      boolean flag = lightshow$cue.kind().lights();
      Component component = lightshow$cue.target() < 0 ? Component.translatable("dj_nightclub.show.all_lower") : Component.translatable(flag ? LightType.values()[lightshow$cue.target()].translationKey() : PyroType.values()[lightshow$cue.target()].translationKey());
      MutableComponent mutablecomponent;
      switch (lightshow$cue.kind()) {
         case SCENE:
            mutablecomponent = Component.translatable("dj_nightclub.show.do.scene", new Object[]{Component.translatable(AmbientMode.byId(lightshow$cue.arg()).translationKey())});
            break;
         case STEP:
            mutablecomponent = Component.translatable("dj_nightclub.show.do.step", new Object[]{lightshow$cue.arg() + 1});
            break;
         case LIGHTS_OFF:
         case STROBES_OFF:
            mutablecomponent = Component.translatable("dj_nightclub.show.do.off");
            break;
         case COLOR:
            mutablecomponent = Component.translatable("dj_nightclub.show.do.color").append(" ").append(Component.literal("\u25a0").withStyle((st) -> {
               return st.withColor(c2(lightshow$cue));
            }));
            break;
         case SPEED:
            mutablecomponent = Component.translatable("dj_nightclub.show.do.speed", new Object[]{String.format(Locale.ROOT, "%.2f", (float)lightshow$cue.arg() / 100.0F)});
            break;
         case SNAPSHOT:
            mutablecomponent = Component.translatable(lightshow$cue.arg() > 0 ? "dj_nightclub.show.do.snapshot_n" : "dj_nightclub.show.do.snapshot", new Object[]{lightshow$cue.arg()});
            break;
         case PYRO:
            mutablecomponent = Component.translatable(lightshow$cue.arg() == 0 ? "dj_nightclub.show.do.fire_normal" : (lightshow$cue.arg() <= 20 ? "dj_nightclub.show.do.fire_short" : "dj_nightclub.show.do.fire_long"));
            break;
         default:
            mutablecomponent = Component.translatable("dj_nightclub.show.do.on");
      }

      Component component1 = mutablecomponent;
      return Component.translatable("dj_nightclub.show.line", new Object[]{Component.translatable(flag ? "dj_nightclub.show.cat.lights" : "dj_nightclub.show.cat.pyro"), component, component1});
   }

   private static int c2(LightShow.Cue c) {
      return c.arg() & 16777215;
   }

   private DeckState showDeck() {
      return this.minecraft != null && this.minecraft.level != null ? LightControllerBlockEntity.showDeck(this.minecraft.level, this.pos) : null;
   }

   private int showListTop() {
      return this.showListY > 0 ? this.showListY : this.top + 50 + 208;
   }

   private int showRows() {
      return Math.max(2, (this.top + this.panelH - 6 - this.showListTop()) / 14);
   }

   private void buildShow(int x, int y, int w) {
      this.addRenderableWidget(new NeonButton(x, y, 70, 14, Component.translatable("dj_nightclub.gui.back_general"), -7695450, () -> {
         this.showView = false;
         this.rebuildWidgets();
      }));
      this.addRenderableWidget((new NeonButton(x + w - 150, y, 150, 14, () -> {
         LightControllerBlockEntity lightcontrollerblockentity = this.controller();
         return Component.translatable(lightcontrollerblockentity != null && lightcontrollerblockentity.isShowOn() ? "dj_nightclub.show.auto_on" : "dj_nightclub.show.auto_off");
      }, () -> {
         return this.controller() != null && this.controller().isShowOn() ? -8585392 : -7695450;
      }, () -> {
         LightControllerBlockEntity lightcontrollerblockentity = this.controller();
         boolean flag2 = lightcontrollerblockentity == null || !lightcontrollerblockentity.isShowOn();
         ModNetwork.sendToServer(new ShowPacket(this.pos, flag2 ? ShowPacket.Op.ON : ShowPacket.Op.OFF, 0, 0, 0, 0));
      })).toggled(() -> {
         return this.controller() != null && this.controller().isShowOn();
      }).tooltip(Component.translatable("dj_nightclub.show.auto.tooltip")));
      int i = x + 70;
      int j = y + 34;
      String[] astring = new String[]{"dj_nightclub.show.cat.lights", "dj_nightclub.show.cat.pyro"};

      for(int k = 0; k < 2; ++k) {
         final int fk = k;
         this.addRenderableWidget((new NeonButton(i + k * 96, j, 92, 14, Component.translatable(astring[k]), k == 0 ? -16718337 : -26082, () -> {
            if (this.showCat != fk) {
               this.showCat = fk;
               this.showTarget = -1;
               this.showHow = 0;
               this.rebuildWidgets();
            }
         })).toggled(() -> {
            return this.showCat == fk;
         }));
      }

      List<Component> list = new ArrayList();
      list.add(Component.translatable(this.showCat == 0 ? "dj_nightclub.show.all_lights" : "dj_nightclub.show.all_pyro"));
      if (this.showCat == 0) {
         for(LightType lighttype : LightType.values()) {
            list.add(Component.translatable(lighttype.translationKey()));
         }
      } else {
         for(PyroType pyrotype : PyroType.values()) {
            list.add(Component.translatable(pyrotype.translationKey()));
         }
      }

      this.addRenderableWidget(new Dropdown(i, j + 20, 188, 14, Component.translatable("dj_nightclub.show.which"), list, this.showCat == 0 ? -16718337 : -26082, () -> {
         return this.showTarget + 1;
      }, (ix) -> {
         this.showTarget = ix - 1;
         this.showHow = Math.min(this.showHow, this.showHows().length - 1);
         this.rebuildWidgets();
      }));
      String[] astring1 = this.showHows();
      this.showHow = Math.max(0, Math.min(this.showHow, astring1.length - 1));
      int l1 = 0;

      for(String s : astring1) {
         l1 = Math.max(l1, this.font.width(Component.translatable("dj_nightclub.show.how." + s)) + 10);
      }

      int i2 = w - 70;
      int j2 = Math.max(1, Math.min(astring1.length, (i2 + 4) / (Math.min(90, l1) + 4)));
      int k2 = (astring1.length + j2 - 1) / j2;
      j2 = (astring1.length + k2 - 1) / k2;
      this.showExtra = (k2 - 1) * 20;
      int l2 = Math.min(90, (i2 - (j2 - 1) * 4) / j2);

      for(int l = 0; l < astring1.length; ++l) {
         int i1 = l;
         NeonButton actY = (NeonButton)this.addRenderableWidget((new NeonButton(i + l % j2 * (l2 + 4), j + 40 + l / j2 * 20, l2, 14, Component.translatable("dj_nightclub.show.how." + astring1[l]), -7859, () -> {
            this.showHow = i1;
            this.rebuildWidgets();
         })).toggled(() -> {
            return this.showHow == i1;
         }));
      }

      int i3 = j + 62 + this.showExtra;
      boolean flag1;
      switch (astring1[this.showHow]) {
         case "color":
         case "scene":
         case "speed":
         case "step":
            flag1 = true;
            break;
         default:
            flag1 = false;
      }

      boolean flag = flag1;
      int j3 = flag ? i3 + 24 : i3;
      this.showActionY = j3;
      this.showListY = j3 + 44;
      switch (astring1[this.showHow]) {
         case "color":
            int l3 = i;

            for(int k4 : LightColors.PRESETS) {
               this.addRenderableWidget(new ColorSwatch(l3, i3 + 1, 12, k4, () -> {
                  return this.showColor;
               }, (v) -> {
                  this.showColor = v & 16777215;
               }));
               l3 += 14;
            }
            break;
         case "scene":
            List<Component> list1 = new ArrayList();

            for(AmbientMode ambientmode : SHOW_SCENES) {
               list1.add(Component.translatable(ambientmode.translationKey()));
            }

            this.addRenderableWidget(new Dropdown(i, i3, 184, 14, Component.translatable("dj_nightclub.show.scene"), list1, -7859, () -> {
               return this.showScene;
            }, (ix) -> {
               this.showScene = ix;
            }));
            break;
         case "speed":
            this.addRenderableWidget(new NeonSlider(i, i3 + 1, 184, 12, I18n.get("dj_nightclub.show.speed", new Object[0]), -7859, () -> {
               return (double)(this.showSpeed - 5) / 395.0D;
            }, (v) -> {
               this.showSpeed = 5 + (int)Math.round(v * 395.0D);
            }, () -> {
            }, (v) -> {
               return String.format(Locale.ROOT, "%.2f\u00d7", (float)(5L + Math.round(v * 395.0D)) / 100.0F);
            }));
            break;
         case "step":
            for(int j1 = 0; j1 < 8; ++j1) {
               final int fj1 = j1;
               this.addRenderableWidget((new NeonButton(i + j1 * 20, i3, 18, 14, Component.literal(String.valueOf(j1 + 1)), -7859, () -> {
                  this.showStep = fj1;
               })).toggled(() -> {
                  return this.showStep == fj1;
               }));
            }
      }

      int k3 = 172;
      NeonButton neonbutton1 = (NeonButton)this.addRenderableWidget((new NeonButton(x + w - k3, j3, k3, 14, () -> {
         DeckState deckstate = this.showDeck();
         long i5 = deckstate != null && this.minecraft.level != null ? deckstate.positionMs(this.minecraft.level.getGameTime()) : 0L;
         return Component.translatable("dj_nightclub.show.add", new Object[]{Theme.formatTime(i5)});
      }, () -> {
         return -8585392;
      }, () -> {
         int[] aint = this.showPick();
         ModNetwork.sendToServer(new ShowPacket(this.pos, ShowPacket.Op.ADD, aint[0], aint[1], aint[2], 0));
      })).tooltip(Component.translatable("dj_nightclub.show.add.tooltip")));
      neonbutton1.active = this.showDeck() != null;
      if (this.showCat == 0) {
         NeonButton neonbutton2 = (NeonButton)this.addRenderableWidget((new NeonButton(x + w - k3, j3 + 20, k3, 14, () -> {
            DeckState deckstate = this.showDeck();
            long i5 = deckstate != null && this.minecraft.level != null ? deckstate.positionMs(this.minecraft.level.getGameTime()) : 0L;
            return Component.translatable("dj_nightclub.show.add_snapshot", new Object[]{Theme.formatTime(i5)});
         }, () -> {
            return -16718337;
         }, () -> {
            ModNetwork.sendToServer(new ShowPacket(this.pos, ShowPacket.Op.ADD, LightShow.Kind.SNAPSHOT.ordinal(), 0, this.showTarget, 0));
         })).tooltip(Component.translatable("dj_nightclub.show.how.snapshot.tooltip")));
         neonbutton2.active = neonbutton1.active;
      }

      NeonButton neonbutton3 = (NeonButton)this.addRenderableWidget((new NeonButton(x + w - 86, j, 86, 14, Component.translatable("dj_nightclub.show.clear"), -49072, () -> {
         ModNetwork.sendToServer(new ShowPacket(this.pos, ShowPacket.Op.CLEAR, 0, 0, 0, 0));
      })).tooltip(Component.translatable("dj_nightclub.show.clear.tooltip")));
      List<LightShow.Cue> list2 = this.currentShowCues();
      neonbutton3.active = !list2.isEmpty();
      int i4 = this.showRows();
      this.showScroll = Math.max(0, Math.min(this.showScroll, list2.size() - i4));

      for(int j4 = 0; j4 < i4 && this.showScroll + j4 < list2.size(); ++j4) {
         int l4 = this.showScroll + j4;
         int k1 = list2.size() > i4 ? x + w - 24 : x + w - 16;
         this.addRenderableWidget(new NeonButton(k1, this.showListY + j4 * 14, 14, 12, Component.literal("\u00d7"), -49072, () -> {
            ModNetwork.sendToServer(new ShowPacket(this.pos, ShowPacket.Op.REMOVE, 0, 0, 0, l4));
         }));
      }

   }

   private List<LightShow.Cue> currentShowCues() {
      LightControllerBlockEntity lightcontrollerblockentity = this.controller();
      DeckState deckstate = this.showDeck();
      String s = deckstate == null ? null : CueMemory.key(deckstate);
      return lightcontrollerblockentity != null && s != null ? lightcontrollerblockentity.show().cues(s) : List.of();
   }

   private int[] showBar(int total, int rows) {
      int i = this.left + 8 + this.panelW - 16 - 6;
      int j = this.showListTop();
      int k = rows * 14 - 2;
      int l = Math.max(8, k * rows / Math.max(1, total));
      int i1 = Math.max(1, total - rows);
      int j1 = j + (k - l) * Math.min(this.showScroll, i1) / i1;
      return new int[]{i, j, k, j1, l};
   }

   private boolean dragShowBar(double my) {
      List<LightShow.Cue> list = this.currentShowCues();
      int i = this.showRows();
      if (list.size() <= i) {
         return false;
      } else {
         int[] aint = this.showBar(list.size(), i);
         double d0 = (my - (double)aint[1] - (double)aint[4] / 2.0D) / (double)Math.max(1, aint[2] - aint[4]);
         int j = (int)Math.round(Math.max(0.0D, Math.min(1.0D, d0)) * (double)(list.size() - i));
         if (j != this.showScroll) {
            this.showScroll = j;
            this.rebuildWidgets();
         }

         return true;
      }
   }

   private void renderShow(GuiGraphics g) {
      int i = this.left + 8;
      int j = this.panelW - 16;
      int k = this.top + 50 + 18;
      DeckState deckstate = this.showDeck();
      String s = deckstate == null ? Component.translatable("dj_nightclub.show.no_song").getString() : deckstate.displayName() + "  \u00b7  " + Theme.formatTime(this.minecraft.level == null ? 0L : deckstate.positionMs(this.minecraft.level.getGameTime()));
      g.drawString(this.font, Component.translatable("dj_nightclub.show.following"), i, k + 4, -7695450, false);
      int l = i + this.font.width(Component.translatable("dj_nightclub.show.following")) + 6;
      g.drawString(this.font, this.font.plainSubstrByWidth(s, j - (l - i)), l, k + 4, deckstate == null ? -26082 : -1512204, false);
      int i1 = this.top + 50 + 34;
      String[] astring = new String[]{"dj_nightclub.show.step1", "dj_nightclub.show.step2", "dj_nightclub.show.step3"};

      for(int j1 = 0; j1 < 3; ++j1) {
         g.drawString(this.font, Component.translatable(astring[j1]), i, i1 + 3 + j1 * 20, -7695450, false);
      }

      int[] aint = this.showPick();
      Component component = showLabel(new LightShow.Cue(0L, LightShow.Kind.byId(aint[0]), aint[1], aint[2]));
      int k1 = this.showActionY + 3;

      for(FormattedCharSequence formattedcharsequence : this.font.split(Component.translatable("dj_nightclub.show.preview", new Object[]{component}), j - 180)) {
         if (k1 > this.showActionY + 33) {
            break;
         }

         g.drawString(this.font, formattedcharsequence, i, k1, -7695450, false);
         k1 += 10;
      }

      List<LightShow.Cue> list = this.currentShowCues();
      int k2 = this.showListTop();
      if (list.isEmpty()) {
         for(FormattedCharSequence formattedcharsequence1 : this.font.split(Component.translatable(deckstate == null ? "dj_nightclub.show.help_no_song" : "dj_nightclub.show.help"), j)) {
            g.drawString(this.font, formattedcharsequence1, i, k2 + 4, -7695450, false);
            k2 += 10;
         }
      }

      long l2 = deckstate != null && this.minecraft.level != null ? deckstate.positionMs(this.minecraft.level.getGameTime()) : -1L;
      int l1 = this.showRows();
      boolean flag = list.size() > l1;

      for(int i2 = 0; i2 < l1 && this.showScroll + i2 < list.size(); ++i2) {
         LightShow.Cue lightshow$cue = list.get(this.showScroll + i2);
         int j2 = this.showListTop() + i2 * 14;
         boolean flag1 = l2 >= lightshow$cue.timeMs();
         g.fill(i, j2, i + j - (flag ? 26 : 18), j2 + 12, i2 % 2 == 0 ? 352321535 : 184549375);
         g.drawString(this.font, Theme.formatTime(lightshow$cue.timeMs()), i + 3, j2 + 2, flag1 ? -7695450 : -7859, false);
         g.drawString(this.font, showLabel(lightshow$cue), i + 46, j2 + 2, flag1 ? -7695450 : -1512204, false);
      }

      if (flag) {
         int[] aint1 = this.showBar(list.size(), l1);
         g.fill(aint1[0], aint1[1], aint1[0] + 6, aint1[1] + aint1[2], -16777216);
         g.fill(aint1[0], aint1[3], aint1[0] + 6, aint1[3] + aint1[4], -8355712);
         g.fill(aint1[0], aint1[3], aint1[0] + 5, aint1[3] + aint1[4] - 1, this.showDragging ? -2039584 : -4144960);
      }

      int i3 = list.hashCode() * 31 + (deckstate == null ? 0 : (CueMemory.key(deckstate) == null ? 1 : CueMemory.key(deckstate).hashCode()));
      if (i3 != this.showSignature) {
         this.showSignature = i3;
         this.rebuildWidgets();
      }

   }

   private void buildSequencer(int x, int y, int w) {
      this.addRenderableWidget(new NeonButton(x, y, 70, 14, Component.translatable("dj_nightclub.gui.back_general"), -7695450, () -> {
         this.sequencerView = false;
         this.rebuildWidgets();
      }));
      int i = 8;
      int j = (w - (i - 1) * 3) / i;

      for(int k = 0; k < i; ++k) {
         final int fk = k;
         int i1 = x + k * (j + 3);
         this.addRenderableWidget((new NeonButton(i1, y + 34, j, 22, () -> {
            return Component.literal(this.font.plainSubstrByWidth(this.stepLabel(fk), j - 6));
         }, () -> {
            return this.seqSteps[fk] < 0 ? -7695450 : (this.seqSteps[fk] == 100 ? -7859 : ambientColor(AmbientMode.byId(this.seqSteps[fk])));
         }, () -> {
            this.seqSteps[fk] = nextScene(this.seqSteps[fk]);
            if (this.pendingStep == fk) {
               this.pendingStep = -1;
            }

            this.sendSequencer(this.isRunning());
         })).onRightClick(() -> {
            this.cycleStepPreset(fk);
         }).toggled(() -> {
            return this.isRunning() && this.controller().currentStep() == fk;
         }).tooltip(Component.translatable("dj_nightclub.gui.sequencer_step.tooltip")));
      }

      SceneAdvance[] asceneadvance = SceneAdvance.values();
      int l = (w - (asceneadvance.length - 1) * 3) / asceneadvance.length;

      for(int j1 = 0; j1 < asceneadvance.length; ++j1) {
         SceneAdvance sceneadvance = asceneadvance[j1];
         this.addRenderableWidget((new NeonButton(x + j1 * (l + 3), y + 82, l, 16, Component.translatable(sceneadvance.translationKey()), -16718337, () -> {
            this.seqAdvance = sceneadvance;
            this.sendSequencer(this.isRunning());
         })).toggled(() -> {
            return this.seqAdvance == sceneadvance;
         }).tooltip(Component.translatable(sceneadvance.translationKey() + ".tooltip")));
      }

      this.addRenderableWidget((new NeonButton(x, y + 106, 120, 18, () -> {
         return Component.translatable(this.isRunning() ? "dj_nightclub.gui.sequencer_stop" : "dj_nightclub.gui.sequencer_start");
      }, () -> {
         return this.isRunning() ? -49072 : -8585392;
      }, () -> {
         this.sendSequencer(!this.isRunning());
      })).toggled(this::isRunning));
   }

   private boolean isRunning() {
      LightControllerBlockEntity lightcontrollerblockentity = this.controller();
      return lightcontrollerblockentity != null && lightcontrollerblockentity.isRunning();
   }

   private static int nextScene(int s) {
      for(int i = 0; i < SEQ_CYCLE.length; ++i) {
         if (SEQ_CYCLE[i].ordinal() == s) {
            return i + 1 < SEQ_CYCLE.length ? SEQ_CYCLE[i + 1].ordinal() : -1;
         }
      }

      return SEQ_CYCLE[0].ordinal();
   }

   private String stepLabel(int i) {
      int step = this.seqSteps[i];
      if (step < 0) {
         return "\u2014";
      } else {
         return step == 100 ? "\u2605" + this.stepPresetName(i) : Component.translatable(AmbientMode.byId(step).translationKey() + ".short").getString();
      }
   }

   private String stepPresetName(int i) {
      if (this.pendingStep == i && this.pendingPreset != null) {
         return this.pendingPreset.name();
      } else {
         LightControllerBlockEntity lightcontrollerblockentity = this.controller();
         return lightcontrollerblockentity == null ? "" : lightcontrollerblockentity.stepPresetName(i);
      }
   }

   private void cycleStepPreset(int i) {
      List<LightPresets.Preset> list = LightPresets.all();
      if (list.isEmpty()) {
         this.seqNotice = Component.translatable("dj_nightclub.gui.sequencer_no_presets");
      } else {
         int cur = -1;
         if (this.seqSteps[i] == 100) {
            String s = this.stepPresetName(i);

            for(int j = 0; j < list.size(); ++j) {
               if (list.get(j).name().equals(s)) {
                  cur = j;
               }
            }
         }

         if (this.pendingStep >= 0 && this.pendingStep != i) {
            this.sendStepPreset();
         }

         this.pendingStep = i;
         this.pendingPreset = list.get((cur + 1) % list.size());
         this.pendingTicks = 0;
         this.seqSteps[i] = 100;
      }
   }

   private void sendStepPreset() {
      if (this.pendingStep >= 0 && this.pendingPreset != null) {
         LightPresets.Preset lightpresets$preset = this.pendingPreset;
         ModNetwork.sendToServer(new SequencerPackets.StepPreset(this.pos, this.pendingStep, lightpresets$preset.name(), lightpresets$preset.entries(), lightpresets$preset.legacyAim()));
         this.pendingStep = -1;
         this.pendingPreset = null;
      }
   }

   private void sendSequencer(boolean run) {
      this.sendStepPreset();
      ModNetwork.sendToServer(new SequencerPackets.Configure(this.pos, (int[])this.seqSteps.clone(), this.seqAdvance, run));
   }

   private void renderSequencer(GuiGraphics g) {
      int i = this.left + 8;
      int j = this.panelW - 16;
      int k = this.top + 50;
      g.drawString(this.font, Component.translatable("dj_nightclub.gui.sequencer"), i + 78, k + 3, -5226241, false);
      g.drawString(this.font, Component.translatable("dj_nightclub.gui.sequencer_steps"), i, k + 23, -1512204, false);
      int l = 8;
      int i1 = (j - (l - 1) * 3) / l;

      for(int j1 = 0; j1 < l; ++j1) {
         String s = String.valueOf(j1 + 1);
         g.drawString(this.font, s, i + j1 * (i1 + 3) + (i1 - this.font.width(s)) / 2, k + 59, -7695450, false);
      }

      g.drawString(this.font, Component.translatable("dj_nightclub.gui.sequencer_advance"), i, k + 71, -1512204, false);
      LightControllerBlockEntity lightcontrollerblockentity = this.controller();
      Component component1;
      if (lightcontrollerblockentity != null && lightcontrollerblockentity.isRunning()) {
         int k1 = lightcontrollerblockentity.currentStep();
         int l1 = k1 >= 0 ? lightcontrollerblockentity.steps()[k1] : -1;
         Component component = l1 == 100 ? Component.literal("\u2605 " + lightcontrollerblockentity.stepPresetName(k1)) : (l1 >= 0 ? Component.translatable(AmbientMode.byId(l1).translationKey()) : Component.literal("\u2014"));
         component1 = Component.translatable("dj_nightclub.gui.sequencer_status", new Object[]{k1 + 1, component});
      } else {
         component1 = Component.translatable("dj_nightclub.gui.sequencer_stopped");
      }

      g.drawString(this.font, this.font.plainSubstrByWidth(component1.getString(), j - 128), i + 128, k + 111, this.isRunning() ? -8585392 : -7695450, false);
      if (!this.seqNotice.getString().isEmpty()) {
         g.drawString(this.font, this.font.plainSubstrByWidth(this.seqNotice.getString(), j), i, k + 121, -26082, false);
      }

      int i2 = k + 132;
      Component component2 = Component.translatable(this.seqAdvance == SceneAdvance.DROP ? "dj_nightclub.gui.sequencer_help_drop" : "dj_nightclub.gui.sequencer_help");

      for(FormattedCharSequence formattedcharsequence : this.font.split(component2, j)) {
         if (i2 > this.top + this.panelH - 10) {
            break;
         }

         g.drawString(this.font, formattedcharsequence, i, i2, -7695450, false);
         i2 += 10;
      }

   }

   public void cycleStepPresetForTest(int i) {
      this.cycleStepPreset(i);
   }

   public void configureSequencerForTest(int[] steps, SceneAdvance advance, boolean run) {
      this.seqSteps = (int[])steps.clone();
      this.seqAdvance = advance;
      this.sequencerView = true;
      this.rebuildWidgets();
      this.sendSequencer(run);
   }

   private void buildPresets(int x, int y, int w) {
      LightPresets.refresh();
      this.presetName = new EditBox(this.font, x + 1, y + 1, w - 2 - 84, 14, Component.translatable("dj_nightclub.gui.preset_name"));
      this.presetName.setMaxLength(32);
      this.presetName.setHint(Component.translatable("dj_nightclub.gui.preset_name").withStyle(ChatFormatting.DARK_GRAY));
      this.addRenderableWidget(this.presetName);
      this.addRenderableWidget((new NeonButton(x + w - 80, y, 80, 16, Component.translatable("dj_nightclub.gui.preset_save"), -8585392, this::savePreset)).tooltip(Component.translatable("dj_nightclub.gui.preset_save.tooltip")));
      boolean flag = UiPrefs.getBool("light_presets_grid", false);
      int i = x + this.font.width(Component.translatable("dj_nightclub.gui.presets_title")) + 4;
      this.addRenderableWidget((new NeonButton(i, y - 15, 14, 10, Component.literal(flag ? "\u2630" : "\u25a6"), -7695450, () -> {
         UiPrefs.setBool("light_presets_grid", !flag);
         this.presetPage = 0;
         this.rebuildWidgets();
      })).tooltip(Component.translatable(flag ? "dj_nightclub.gui.presets_as_list" : "dj_nightclub.gui.presets_as_grid")));
      List<LightPresets.Preset> list = LightPresets.all();
      int j = flag ? 3 : 1;
      int k = 4 * j;
      int l = Math.max(1, (list.size() + k - 1) / k);
      this.presetPage = Math.min(this.presetPage, l - 1);
      int i1 = (w - (j - 1) * 4) / j;

      for(int j1 = 0; j1 < k; ++j1) {
         int k1 = this.presetPage * k + j1;
         if (k1 >= list.size()) {
            break;
         }

         LightPresets.Preset lightpresets$preset = list.get(k1);
         int l1 = x + j1 % j * (i1 + 4);
         int i2 = y + 22 + j1 / j * 17;
         Component component = flag ? Component.literal(this.font.plainSubstrByWidth(lightpresets$preset.name(), i1 - 44)) : Component.literal(lightpresets$preset.name() + "  ").append(Component.translatable("dj_nightclub.gui.preset_lights", new Object[]{lightpresets$preset.entries().size()}).withStyle(ChatFormatting.GRAY));
         this.addRenderableWidget((new NeonButton(l1, i2, i1 - 38, 13, component, -16718337, () -> {
            this.applyPreset(lightpresets$preset);
         })).toggled(() -> {
            return lightpresets$preset.name().equals(editingPreset);
         }).tooltip(flag ? Component.literal(lightpresets$preset.name()).append("\n").append(Component.translatable("dj_nightclub.gui.preset_lights", new Object[]{lightpresets$preset.entries().size()})).append("\n").append(Component.translatable("dj_nightclub.gui.preset_apply.tooltip")) : Component.translatable("dj_nightclub.gui.preset_apply.tooltip")));
         this.addRenderableWidget((new NeonButton(l1 + i1 - 36, i2, 17, 13, Component.literal("\u270e"), -7859, () -> {
            this.startEditing(lightpresets$preset);
         })).tooltip(Component.translatable("dj_nightclub.gui.preset_edit.tooltip")));
         this.addRenderableWidget((new NeonButton(l1 + i1 - 17, i2, 17, 13, Component.literal("\u2715"), -49072, () -> {
            LightPresets.delete(lightpresets$preset.name());
            if (lightpresets$preset.name().equals(editingPreset)) {
               editingPreset = null;
            }

            this.presetStatus = Component.translatable("dj_nightclub.gui.preset_deleted", new Object[]{lightpresets$preset.name()});
            this.rebuildWidgets();
         })).tooltip(Component.translatable("dj_nightclub.gui.preset_delete")));
      }

      if (l > 1) {
         int j2 = y + 24 + 68;
         this.addRenderableWidget(new NeonButton(x, j2, 20, 12, Component.literal("\u25c0"), -7695450, () -> {
            this.presetPage = Math.floorMod(this.presetPage - 1, l);
            this.rebuildWidgets();
         }));
         this.addRenderableWidget(new NeonButton(x + 24, j2, 20, 12, Component.literal("\u25b6"), -7695450, () -> {
            this.presetPage = (this.presetPage + 1) % l;
            this.rebuildWidgets();
         }));
      }

   }

   private void savePreset() {
      String s = this.presetName == null ? "" : this.presetName.getValue().strip();
      if (s.isEmpty()) {
         s = Component.translatable("dj_nightclub.gui.preset_default_name", new Object[]{LightPresets.all().size() + 1}).getString();
      }

      List<ColoredLightBlockEntity> list = new ArrayList();

      for(LightType lighttype : LightType.values()) {
         list.addAll(this.lightsOf(lighttype));
      }

      LightPresets.Preset lightpresets$preset = LightPresets.save(s, list);
      this.presetStatus = Component.translatable("dj_nightclub.gui.preset_saved", new Object[]{lightpresets$preset.name(), lightpresets$preset.entries().size()});
      this.presetPage = 0;
      this.rebuildWidgets();
   }

   private boolean isEditingHere() {
      return editingPreset != null && this.pos.equals(editingAt);
   }

   private List<ColoredLightBlockEntity> allLights() {
      List<ColoredLightBlockEntity> list = new ArrayList();

      for(LightType lighttype : LightType.values()) {
         list.addAll(this.lightsOf(lighttype));
      }

      return list;
   }

   private static List<ControllerPackets.ApplyPreset.Entry> capture(List<ColoredLightBlockEntity> lights) {
      List<ControllerPackets.ApplyPreset.Entry> list = new ArrayList<>();

      for(ColoredLightBlockEntity coloredlightblockentity : lights) {
         if (coloredlightblockentity.getNumber() > 0 && list.size() < 512) {
            list.add(new ControllerPackets.ApplyPreset.Entry(coloredlightblockentity.lightType(), coloredlightblockentity.getNumber(), LightConfig.of(coloredlightblockentity)));
         }
      }

      return list;
   }

   private void startEditing(LightPresets.Preset p) {
      beforeEditing = capture(this.allLights());
      editingEntries = new ArrayList<>(p.entries());
      editingPreset = p.name();
      editingAt = this.pos;
      editingLegacy = p.legacyAim();
      ModNetwork.sendToServer(new ControllerPackets.ApplyPreset(this.pos, editingEntries, editingLegacy));
      this.presetStatus = Component.translatable("dj_nightclub.gui.preset_editing_help");
      this.rebuildWidgets();
   }

   private void updateEditing() {
      Set<Long> set = new HashSet<>();

      for(ControllerPackets.ApplyPreset.Entry controllerpackets$applypreset$entry : editingEntries) {
         set.add(key(controllerpackets$applypreset$entry.type(), controllerpackets$applypreset$entry.number()));
      }

      List<ControllerPackets.ApplyPreset.Entry> list = new ArrayList<>();

      for(ColoredLightBlockEntity coloredlightblockentity : this.allLights()) {
         if (coloredlightblockentity.getNumber() > 0 && !set.contains(key(coloredlightblockentity.lightType(), coloredlightblockentity.getNumber()))) {
            ControllerPackets.ApplyPreset.Entry controllerpackets$applypreset$entry1 = null;

            for(ControllerPackets.ApplyPreset.Entry controllerpackets$applypreset$entry2 : editingEntries) {
               if (controllerpackets$applypreset$entry2.type() == coloredlightblockentity.lightType() && (controllerpackets$applypreset$entry1 == null || Math.abs(controllerpackets$applypreset$entry2.number() - coloredlightblockentity.getNumber()) < Math.abs(controllerpackets$applypreset$entry1.number() - coloredlightblockentity.getNumber()))) {
                  controllerpackets$applypreset$entry1 = controllerpackets$applypreset$entry2;
               }
            }

            if (controllerpackets$applypreset$entry1 != null) {
               list.add(new ControllerPackets.ApplyPreset.Entry(coloredlightblockentity.lightType(), coloredlightblockentity.getNumber(), controllerpackets$applypreset$entry1.config()));
            }
         }
      }

      if (!list.isEmpty()) {
         List<ControllerPackets.ApplyPreset.Entry> list1 = new ArrayList<>(editingEntries);
         list1.addAll(list);
         editingEntries = list1;
         ModNetwork.sendToServer(new ControllerPackets.ApplyPreset(this.pos, list, editingLegacy));
      }

      this.presetStatus = Component.translatable("dj_nightclub.gui.preset_updated", new Object[]{list.size()});
   }

   private static long key(LightType t, int number) {
      return (long)t.ordinal() << 32 | (long)number & 4294967295L;
   }

   private void saveEditing() {
      String s = editingPreset;
      LightPresets.Preset lightpresets$preset = LightPresets.replace(s, s, this.allLights());
      editingPreset = null;
      this.presetStatus = Component.translatable("dj_nightclub.gui.preset_saved", new Object[]{lightpresets$preset.name(), lightpresets$preset.entries().size()});
      this.rebuildWidgets();
   }

   private void cancelEditing() {
      if (!beforeEditing.isEmpty()) {
         ModNetwork.sendToServer(new ControllerPackets.ApplyPreset(this.pos, beforeEditing));
      }

      this.presetStatus = Component.translatable("dj_nightclub.gui.preset_edit_cancelled", new Object[]{editingPreset});
      editingPreset = null;
      this.rebuildWidgets();
   }

   public void editPresetForTest(String name) {
      LightPresets.all().stream().filter((p) -> {
         return p.name().equals(name);
      }).findFirst().ifPresent(this::startEditing);
   }

   public void updatePresetForTest() {
      this.updateEditing();
   }

   public void savePresetEditForTest() {
      this.saveEditing();
   }

   public void setGridForTest(boolean grid) {
      UiPrefs.setBool("light_presets_grid", grid);
      this.rebuildWidgets();
   }

   private void applyPreset(LightPresets.Preset p) {
      ModNetwork.sendToServer(new ControllerPackets.ApplyPreset(this.pos, p.entries(), p.legacyAim()));
      this.lastAmbient = null;
      this.presetStatus = Component.translatable("dj_nightclub.gui.preset_applying", new Object[]{p.name()});
   }

   public void savePresetForTest(String name) {
      if (this.presetName != null) {
         this.presetName.setValue(name);
      }

      this.savePreset();
   }

   public void applyPresetForTest(String name) {
      LightPresets.all().stream().filter((p) -> {
         return p.name().equals(name);
      }).findFirst().ifPresent(this::applyPreset);
   }

   private void buildTypeTab(int y) {
      List<ColoredLightBlockEntity> list = this.lightsOf(this.tab);
      if (!list.isEmpty()) {
         int i = 118;
         int j = this.top + this.panelH - 6 - y;
         this.addRenderableWidget(new LightListWidget(this.left + 4, y, i, j, () -> {
            return this.lightsOf(this.tab);
         }, () -> {
            return this.selected;
         }, this::select));
         ColoredLightBlockEntity coloredlightblockentity = this.selectedLight();
         if (coloredlightblockentity == null) {
            this.selected = null;
            coloredlightblockentity = (ColoredLightBlockEntity)list.get(0);
         }

         this.editor = new LightEditor(LightConfig.of(coloredlightblockentity), this::onEdit);
         int k = this.editor.build((x$0) -> {
            AbstractWidget abstractwidget = (AbstractWidget)this.addRenderableWidget(x$0);
         }, this.left + i + 10, y + 14, this.panelW - i - 16, this.tab);
         this.neonBox = null;
         ColoredLightBlockEntity coloredlightblockentity1 = this.selectedLight();
         if (coloredlightblockentity1 instanceof NeonSignBlockEntity) {
            NeonSignBlockEntity neonsignblockentity = (NeonSignBlockEntity)coloredlightblockentity1;
            this.neonTarget = neonsignblockentity.getBlockPos();
            this.neonText = this.neonSent = neonsignblockentity.text();
            this.neonBox = (EditBox)this.addRenderableWidget(new EditBox(this.font, this.left + i + 11, y + 16 + k, this.panelW - i - 18, 14, Component.translatable("dj_nightclub.gui.neon_text")));
            this.neonBox.setMaxLength(24);
            this.neonBox.setHint(Component.translatable("dj_nightclub.gui.neon_text").withStyle(ChatFormatting.DARK_GRAY));
            this.neonBox.setValue(this.neonText);
            this.neonBox.setResponder((t) -> {
               this.neonText = t;
               this.neonEdited = System.currentTimeMillis();
               if (this.minecraft != null && this.minecraft.level != null) {
                  BlockEntity blockentity = this.minecraft.level.getBlockEntity(this.neonTarget);
                  if (blockentity instanceof NeonSignBlockEntity) {
                     NeonSignBlockEntity neonsignblockentity1 = (NeonSignBlockEntity)blockentity;
                     neonsignblockentity1.setText(t);
                  }
               }

            });
         }

      }
   }

   private void sendNeon() {
      if (this.neonTarget != null && !this.neonText.equals(this.neonSent)) {
         this.neonSent = this.neonText;
         ModNetwork.sendToServer(new ControllerPackets.SetNeonText(this.pos, this.neonTarget, this.neonText));
      }
   }

   protected boolean mouseClickedScaled(double mx, double my, int button) {
      if (Dropdown.clickOpen(mx, my, this.height)) {
         return true;
      } else {
         if (this.tab == null && this.showView && button == 0) {
            List<LightShow.Cue> list = this.currentShowCues();
            int i = this.showRows();
            if (list.size() > i) {
               int[] aint = this.showBar(list.size(), i);
               if (mx >= (double)(aint[0] - 1) && mx < (double)(aint[0] + 7) && my >= (double)aint[1] && my < (double)(aint[1] + aint[2])) {
                  this.showDragging = true;
                  return this.dragShowBar(my);
               }
            }
         }

         if (!this.areaPopup) {
            return super.mouseClickedScaled(mx, my, button);
         } else {
            int[] aint1 = this.areaPopupBox();
            boolean flag = mx >= (double)aint1[0] && mx < (double)(aint1[0] + aint1[2]) && my >= (double)aint1[1] && my < (double)(aint1[1] + aint1[3]);
            boolean flag1 = mx >= (double)(aint1[0] + aint1[2] - 16) && mx < (double)(aint1[0] + aint1[2] - 4) && my >= (double)(aint1[1] + 4) && my < (double)(aint1[1] + 16);
            if (!flag || flag1) {
               this.areaPopup = false;
            }

            return true;
         }
      }
   }

   public boolean keyPressed(int key, int scan, int mods) {
      if (key == 256 && Dropdown.close()) {
         return true;
      } else if (key == 256 && this.areaPopup) {
         this.areaPopup = false;
         return true;
      } else if (this.neonBox != null && this.neonBox.isFocused() && key != 256) {
         return this.neonBox.keyPressed(key, scan, mods) || super.keyPressed(key, scan, mods);
      } else {
         return super.keyPressed(key, scan, mods);
      }
   }

   static int ambientColor(AmbientMode m) {
      int i;
      switch (m) {
         case RELAXED:
            i = -16718337;
            break;
         case DISCO:
            i = -55096;
            break;
         case RAVE:
            i = -26082;
            break;
         case RAVE_MUSIC:
            i = -49072;
            break;
         case CUSTOM:
            i = -8585392;
            break;
         default:
            throw new IllegalStateException();
      }

      return i;
   }

   private void onEdit() {
      this.dirty = true;
      LightConfig lightconfig = this.editor.toConfig();
      if (this.selected == null) {
         for(ColoredLightBlockEntity coloredlightblockentity : this.lightsOf(this.tab)) {
            lightconfig.applyTo(coloredlightblockentity);
         }
      } else {
         ColoredLightBlockEntity coloredlightblockentity1 = this.selectedLight();
         if (coloredlightblockentity1 != null) {
            lightconfig.applyTo(coloredlightblockentity1);
         }
      }

   }

   private void flush(boolean force) {
      if (this.dirty && this.editor != null && this.tab != null) {
         long i = System.currentTimeMillis();
         if (force || i - this.lastSent >= 120L) {
            LightConfig lightconfig = this.editor.toConfig();
            if (this.selected == null) {
               ModNetwork.sendToServer(new ControllerPackets.SetType(this.pos, this.tab, 0, lightconfig));
            } else {
               ModNetwork.sendToServer(new ControllerPackets.SetLight(this.pos, this.selected, lightconfig));
            }

            this.dirty = false;
            this.lastSent = i;
         }
      }
   }

   public void tick() {
      if (this.minecraft != null && this.minecraft.player != null && this.minecraft.level.getBlockEntity(this.pos) instanceof LightControllerBlockEntity && !ClientScreens.lockedOut(this.pos) && !(this.minecraft.player.distanceToSqr(this.pos.getCenter()) > DJNightclubConfig.interactDistanceSq())) {
         this.flush(false);
         if (this.pendingStep >= 0 && ++this.pendingTicks >= 12) {
            this.sendStepPreset();
         }

         if (this.neonBox != null && !this.neonText.equals(this.neonSent) && System.currentTimeMillis() - this.neonEdited > 400L) {
            this.sendNeon();
         }

      } else {
         this.onClose();
      }
   }

   public void removed() {
      this.flush(true);
      this.sendNeon();
      this.sendStepPreset();
   }

   protected void renderScaled(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      this.renderBackground(g);
      Theme.panel(g, this.left, this.top, this.panelW, this.panelH);
      g.drawString(this.font, this.title, this.left + 8, this.top + 4, -1512204, false);
      Theme.glowLine(g, this.left + 1, this.top + 15, this.left + this.panelW - 1, -55096);
      int i = LightGroupService.range();
      if (this.isEditingHere()) {
         g.fill(this.left + 4, this.top + 37, this.left + this.panelW - 4, this.top + 49, 1090511181);
         g.drawString(this.font, this.font.plainSubstrByWidth(Component.translatable("dj_nightclub.gui.preset_editing", new Object[]{editingPreset}).getString(), this.panelW - 16 - 222), this.left + 8, this.top + 39, -7859, false);
      } else {
         g.drawString(this.font, Component.translatable("dj_nightclub.gui.controller_area", new Object[]{i * 2 + 1, this.pos.getX(), this.pos.getY(), this.pos.getZ()}), this.left + 8, this.top + 39, -7695450, false);
      }

      if (this.tab == null) {
         this.renderGeneral(g);
      } else {
         ColoredLightBlockEntity coloredlightblockentity = this.selectedLight();
         Component component = coloredlightblockentity == null ? Component.translatable("dj_nightclub.gui.editing_all", new Object[]{Component.translatable(this.tab.translationKey() + ".plural")}) : Component.translatable("dj_nightclub.gui.editing_one", new Object[]{Component.translatable(this.tab.translationKey()), coloredlightblockentity.getNumber()});
         g.drawString(this.font, component, this.left + 128, this.top + 51, coloredlightblockentity == null ? -55096 : -16718337, false);
         if (this.editor != null) {
            this.editor.renderPreview(g);
         }
      }

      boolean flag = this.areaPopup && this.tab == null && !this.showView && !this.sequencerView;

      for(Renderable renderable : this.renderables) {
         renderable.render(g, flag ? -1 : mouseX, flag ? -1 : mouseY, partialTick);
      }

      Dropdown.renderOpen(g, mouseX, mouseY, this.height);
      if (flag) {
         this.renderAreaPopup(g, mouseX, mouseY);
      }

   }

   private void renderGeneral(GuiGraphics g) {
      if (this.sequencerView) {
         this.renderSequencer(g);
      } else if (this.showView) {
         this.renderShow(g);
      } else {
         int i = this.left + 8;
         int j = this.top + 50 + 70;
         g.drawString(this.font, Component.translatable("dj_nightclub.gui.presets_title"), i, j - 14, -1512204, false);
         int k = i + this.font.width(Component.translatable("dj_nightclub.gui.presets_title")) + 22;
         g.drawString(this.font, this.font.plainSubstrByWidth(this.presetStatus.getString(), this.panelW - 16 - (k - i)), k, j - 14, -8585392, false);
         if (LightPresets.all().isEmpty()) {
            g.drawString(this.font, Component.translatable("dj_nightclub.gui.presets_empty"), i, j + 26, -7695450, false);
         }

      }
   }

   private int totalLights() {
      int i = 0;

      for(LightType lighttype : LightType.values()) {
         i += this.lightsOf(lighttype).size();
      }

      return i;
   }

   private int[] areaPopupBox() {
      int i = Math.min(this.panelW - 40, 360);
      int j = (LightType.values().length + 1) / 2;
      int k = this.font.split(Component.translatable("dj_nightclub.gui.controller_help"), i - 20).size();
      int l = 30 + j * 20 + 8 + k * 10 + 10;
      return new int[]{(this.width - i) / 2, (this.height - l) / 2, i, l};
   }

   private void renderAreaPopup(GuiGraphics g, int mouseX, int mouseY) {
      int[] aint = this.areaPopupBox();
      int i = aint[0];
      int j = aint[1];
      int k = aint[2];
      int l = aint[3];
      g.pose().pushPose();
      g.pose().translate(0.0F, 0.0F, 500.0F);
      g.fill(0, 0, this.width, this.height, -2013265920);
      Theme.panel(g, i, j, k, l);
      g.drawString(this.font, Component.translatable("dj_nightclub.gui.area_summary").getString().replaceAll(":\\s*$", ""), i + 10, j + 7, -1512204, false);
      boolean flag = mouseX >= i + k - 16 && mouseX < i + k - 4 && mouseY >= j + 4 && mouseY < j + 16;
      g.drawString(this.font, "\u00d7", i + k - 13, j + 6, flag ? -1 : -49072, false);
      Theme.glowLine(g, i + 1, j + 19, i + k - 1, -16718337);
      LightType[] alighttype = LightType.values();
      int i1 = (k - 20) / 2;

      for(int j1 = 0; j1 < alighttype.length; ++j1) {
         int k1 = i + 10 + j1 % 2 * i1;
         int l1 = j + 26 + j1 / 2 * 20;
         int i2 = this.lightsOf(alighttype[j1]).size();
         g.renderItem(iconFor(alighttype[j1]), k1, l1);
         g.drawString(this.font, Component.translatable(alighttype[j1].translationKey() + ".plural"), k1 + 20, l1 + 4, i2 > 0 ? -1512204 : -7695450, false);
         String s = String.valueOf(i2);
         g.drawString(this.font, s, k1 + i1 - 12 - this.font.width(s), l1 + 4, i2 > 0 ? -16718337 : -7695450, false);
      }

      int j2 = j + 26 + (alighttype.length + 1) / 2 * 20 + 6;

      for(FormattedCharSequence formattedcharsequence : this.font.split(Component.translatable("dj_nightclub.gui.controller_help"), k - 20)) {
         g.drawString(this.font, formattedcharsequence, i + 10, j2, -7695450, false);
         j2 += 10;
      }

      g.pose().popPose();
   }

   protected boolean mouseDraggedScaled(double mx, double my, int button, double dx, double dy) {
      return this.showDragging ? this.dragShowBar(my) : super.mouseDraggedScaled(mx, my, button, dx, dy);
   }

   protected boolean mouseReleasedScaled(double mx, double my, int button) {
      if (this.showDragging) {
         this.showDragging = false;
         return true;
      } else {
         return super.mouseReleasedScaled(mx, my, button);
      }
   }

   public boolean isPauseScreen() {
      return false;
   }

   protected boolean mouseScrolledScaled(double mx, double my, double sx, double sy) {
      if (this.tab == null && this.showView) {
         this.showScroll = Math.max(0, this.showScroll + (sy > 0.0D ? -1 : 1));
         this.rebuildWidgets();
         return true;
      } else {
         return super.mouseScrolledScaled(mx, my, sx, sy);
      }
   }
}
