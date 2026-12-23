package com.djnightclub.client.gui;

import com.djnightclub.DJNightclub;
import com.djnightclub.block.entity.DJTableBlockEntity;
import com.djnightclub.client.AutoMix;
import com.djnightclub.client.ClientQueue;
import com.djnightclub.client.ClientScreens;
import com.djnightclub.client.audio.AudioAnalysis;
import com.djnightclub.client.audio.AudioEngine;
import com.djnightclub.client.audio.BeatDetector;
import com.djnightclub.client.audio.CueMonitor;
import com.djnightclub.client.audio.SamplerSounds;
import com.djnightclub.client.audio.ScratchClient;
import com.djnightclub.client.audio.SessionRecorder;
import com.djnightclub.client.audio.TableChannel;
import com.djnightclub.client.audio.VideoWaves;
import com.djnightclub.client.audio.WaveformCache;
import com.djnightclub.client.audio.YtDlpAudio;
import com.djnightclub.client.external.TrustedHosts;
import com.djnightclub.client.external.UrlAudio;
import com.djnightclub.client.external.SpotifyResolver;
import com.djnightclub.client.external.YouTubeMetadata;
import com.djnightclub.client.gui.widget.Dropdown;
import com.djnightclub.client.gui.widget.HeadphoneButton;
import com.djnightclub.client.gui.widget.Knob;
import com.djnightclub.client.gui.widget.LockButton;
import com.djnightclub.client.gui.widget.NeonButton;
import com.djnightclub.client.gui.widget.NeonSlider;
import com.djnightclub.client.gui.widget.TrackListWidget;
import com.djnightclub.client.gui.widget.VerticalFader;
import com.djnightclub.client.library.CoverArt;
import com.djnightclub.client.library.LibraryFiles;
import com.djnightclub.client.library.MusicLibrary;
import com.djnightclub.client.library.Playlists;
import com.djnightclub.client.library.TrackBpm;
import com.djnightclub.client.library.TrackInfo;
import com.djnightclub.client.midi.MidiAction;
import com.djnightclub.client.midi.MidiController;
import com.djnightclub.client.midi.MidiMapping;
import com.djnightclub.client.share.ShareClient;
import com.djnightclub.compat.WaterMedia;
import com.djnightclub.config.DJNightclubConfig;
import com.djnightclub.dj.AudioUrls;
import com.djnightclub.dj.ChannelSettings;
import com.djnightclub.dj.DeckAction;
import com.djnightclub.dj.DeckFx;
import com.djnightclub.dj.DeckState;
import com.djnightclub.dj.MusicKey;
import com.djnightclub.dj.PlayState;
import com.djnightclub.dj.QueueEntry;
import com.djnightclub.dj.QueueMode;
import com.djnightclub.dj.RepeatMode;
import com.djnightclub.dj.SamplerPad;
import com.djnightclub.dj.SourceType;
import com.djnightclub.dj.SpotifyLinks;
import com.djnightclub.dj.TrackIds;
import com.djnightclub.dj.VideoWave;
import com.djnightclub.dj.YouTubeLinks;
import com.djnightclub.network.ChannelPacket;
import com.djnightclub.network.DeckActionPacket;
import com.djnightclub.network.MixerPacket;
import com.djnightclub.network.ModNetwork;
import com.djnightclub.network.QueuePacket;
import com.djnightclub.network.SamplerPackets;
import com.djnightclub.platform.ConfigValue;
import com.mojang.blaze3d.platform.Window;
import com.mojang.math.Axis;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.concurrent.CompletionException;
import java.util.function.BiFunction;
import java.util.function.DoubleFunction;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import java.util.stream.IntStream;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;

public class DJTableScreen extends ScaledScreen implements MidiController.Target {
   private static final ResourceLocation VINYL = DJNightclub.id("textures/gui/vinyl.png");
   private static final long SEND_INTERVAL_MS = 80L;
   private static final int WAVE_HISTORY = 96;
   private final BlockPos pos;
   private DJTableScreen.Tab tab = DJTableScreen.Tab.MIX;
   private int left;
   private int top;
   private int panelW;
   private int panelH;
   private int contentY;
   private int contentH;
   private int deckW;
   private int mixX;
   private int mixW;
   private final int[] deckX = new int[2];
   private int rowH;
   private int knobSize = 14;
   private int upperBottom;
   private int bottomTop;
   private int waveTop;
   private int waveH;
   private int masterY;
   private final int[] buttonsY = new int[2];
   private final int[] vinylCX = new int[2];
   private final int[] vinylCY = new int[2];
   private final int[] vinylSize = new int[2];
   private int scratchDeck = -1;
   private double scratchAngle;
   private double scratchPosMs;
   private int waveDragDeck = -1;
   private long waveDragMs;
   private double scratchVel;
   private long lastDragNanos;
   private boolean flinging;
   private long lastFlingNanos;
   private static final double FLING_TAU = 0.6D;
   private static final double MS_PER_TURN = 1800.0D;
   private final List<AbstractWidget> tabWidgets = new ArrayList();
   private TrackListWidget trackList;
   private EditBox urlBox;
   private EditBox searchBox;
   private static String librarySearch = "";
   private int promptPad = -1;
   private DJTableScreen.Prompt prompt = DJTableScreen.Prompt.NONE;
   private TrackListWidget.Entry promptEntry;
   private EditBox promptBox;
   private final List<AbstractWidget> promptWidgets = new ArrayList();
   private TrackListWidget.Entry moving;
   private NeonButton cancelMoveButton;
   private Component status = Component.empty();
   private int statusColor = -7695450;
   private long statusUntil;
   private int targetDeck;
   private boolean linkBusy;
   private String linkPending = "";
   private final NeonButton[] allowButtons = new NeonButton[2];
   private boolean mixerDirty;
   private final boolean[] channelDirty = new boolean[2];
   private final float[] pendingVolume = new float[]{Float.NaN, Float.NaN};
   private float pendingCrossfader = Float.NaN;
   private float pendingMaster = Float.NaN;
   private final ChannelSettings[] pendingChannel = new ChannelSettings[2];
   private long lastSent;
   private final float[][] wave = new float[2][96];
   private int wavePos;
   private static final int SIZE_BUTTON_W = 74;
   private static final int MIN_CANVAS_W = 600;
   private static final int MIN_CANVAS_H = 340;
   private final String[] gridSent = new String[]{"", ""};
   private static final double[] LOOPS = new double[]{1.0D, 2.0D, 4.0D, 8.0D};
   private static final double[] SHORT_LOOPS = new double[]{0.5D, 0.25D, 0.125D, 0.0625D};
   private final boolean[] shortLoops = new boolean[2];
   private static final int[] cueBank = new int[2];
   private static final int[] PAD_COLORS = new int[]{-49072, -26082, -16718337, -5226241, -7859, -8585392, -55096, -12948481};
   private final Set<Integer> heldPads = new HashSet<>();
   private final Set<Integer> heldKeys = new HashSet<>();
   private final int[] padVolumeDrag = new int[]{-1, -1, -1, -1, -1, -1, -1, -1};
   private int padsX;
   private int padsW;
   private TrackListWidget.Entry pendingDelete;
   private static final int PAD = 8;
   private static final int GAP = 6;
   private static final int CARD_HEAD = 22;
   private static final int ROW_H = 18;
   private int builtQueueSignature;
   private EditBox playlistBox;
   private String playlistName = "";
   private List<String> playlists = List.of();
   private List<Integer> playlistSizes = List.of();
   private int queueScroll;
   private int playlistScroll;
   private String editingPlaylist;
   private List<QueueEntry> editingEntries = List.of();
   private static final int PLAYLIST_INPUT = 26;
   private Component confirmTitle;
   private Component confirmText;
   private Runnable confirmYes;
   private final List<NeonButton> confirmButtons = new ArrayList();
   private static final int CONFIRM_W = 260;
   private List<QueueEntry> pickerEntries;
   private final List<NeonButton> pickerButtons = new ArrayList();
   private int pickerScroll;
   private static final int PICKER_W = 240;
   private static final int PICKER_ROWS = 7;
   private String linkText = "";
   private final float[] tempoDrag = new float[]{1.0F, 1.0F};
   private final long[] tempoSentAt = new long[2];
   private static final double JOG_STEPS_PER_TURN = 300.0D;
   private final long[] nudgeUntil = new long[2];
   private final float[] nudgeBase = new float[2];
   private final boolean[] jogTouched = new boolean[2];
   private final Map<String, Optional<Path>> resolvedFiles = new HashMap<>();

   private void setVolumeLocal(DJTableBlockEntity t, int d, float v) {
      t.deck(d).setVolume(v);
      this.pendingVolume[d] = v;
      this.mixerDirty = true;
   }

   private void setCrossfaderLocal(DJTableBlockEntity t, float v) {
      t.setCrossfader(v);
      this.pendingCrossfader = v;
      this.mixerDirty = true;
   }

   private void setMasterLocal(DJTableBlockEntity t, float v) {
      t.setMaster(v);
      this.pendingMaster = v;
      this.mixerDirty = true;
   }

   private static float or(float pending, float current) {
      return Float.isNaN(pending) ? current : pending;
   }

   public DJTableScreen(BlockPos pos) {
      super(Component.translatable("block.dj_nightclub.dj_table"));
      this.pos = pos.immutable();
   }

   private Optional<DJTableBlockEntity> table() {
      if (this.minecraft != null && this.minecraft.level != null) {
         BlockEntity blockentity = this.minecraft.level.getBlockEntity(this.pos);
         Optional optional;
         if (blockentity instanceof DJTableBlockEntity) {
            DJTableBlockEntity djtableblockentity = (DJTableBlockEntity)blockentity;
            optional = Optional.of(djtableblockentity);
         } else {
            optional = Optional.empty();
         }

         return optional;
      } else {
         return Optional.empty();
      }
   }

   protected void init() {
      this.applyScale();
      MusicLibrary musiclibrary = MusicLibrary.get();
      if (musiclibrary.lastScanMillis() == 0L && !musiclibrary.isScanning()) {
         musiclibrary.refresh();
      }

      this.panelW = Math.min(this.width - 8, 760);
      this.panelH = Math.min(this.height - 8, 440);
      this.left = (this.width - this.panelW) / 2;
      this.top = (this.height - this.panelH) / 2;
      this.contentY = this.top + 32;
      this.contentH = this.top + this.panelH - 4 - this.contentY;
      this.addRenderableWidget((new NeonButton(this.left + this.panelW - 14, this.top + 3, 11, 11, Component.literal("\u00d7"), -49072, this::onClose)).tooltip(Component.translatable("gui.done")));
      this.addRenderableWidget(new LockButton(this.left + this.panelW - 14 - 74 - 3 - 14, this.top + 3, this.pos));
      this.addRenderableWidget((new NeonButton(this.left + this.panelW - 14 - 74 - 3 - 14 - 14, this.top + 3, 11, 11, Component.literal("\u2699"), -7695450, () -> {
         this.minecraft.setScreen(new ModConfigScreen(this));
      })).tooltip(Component.translatable("dj_nightclub.gui.settings.tooltip")));
      this.addRenderableWidget((new NeonButton(this.left + this.panelW - 14 - 74 - 3, this.top + 3, 74, 11, () -> {
         return Component.translatable("dj_nightclub.gui.ui_size", new Object[]{this.scaleLabel()});
      }, () -> {
         return -7695450;
      }, this::cycleScale)).tooltip(Component.translatable("dj_nightclub.gui.ui_size.tooltip")));
      DJTableScreen.Tab[] adjtablescreen$tab = DJTableScreen.Tab.values();
      int i = 66;

      for(int j = 0; j < adjtablescreen$tab.length; ++j) {
         DJTableScreen.Tab djtablescreen$tab = adjtablescreen$tab[j];
         this.addRenderableWidget((new NeonButton(this.left + 4 + j * (i + 2), this.top + 16, i, 13, Component.translatable("dj_nightclub.gui.tab." + djtablescreen$tab.name().toLowerCase(Locale.ROOT)), djtablescreen$tab == DJTableScreen.Tab.LINK ? -26082 : (djtablescreen$tab == DJTableScreen.Tab.SESSION ? -8585392 : (djtablescreen$tab == DJTableScreen.Tab.PADS ? -55096 : -16718337)), () -> {
            this.switchTab(djtablescreen$tab);
         })).toggled(() -> {
            return this.tab == djtablescreen$tab;
         }));
      }

      this.rebuildTab();
   }

   protected double pixelsPerUnit() {
      double d0 = DJNightclubConfig.DJ_TABLE_UI_SCALE.get();
      return d0 > 0.0D ? d0 : Math.min(maxScale(), Math.max(1.0D, Math.floor((double)Minecraft.getInstance().getWindow().getHeight() / 400.0D * 2.0D) / 2.0D));
   }

   public static double maxScale() {
      return maxScale(600, 340);
   }

   public static double maxScale(int minW, int minH) {
      Window window = Minecraft.getInstance().getWindow();
      double d0 = Math.min((double)window.getWidth() / (double)minW, (double)window.getHeight() / (double)minH);
      return Math.max(1.0D, Math.floor(d0 * 2.0D) / 2.0D);
   }

   public static double deskScale(ConfigValue<Double> setting, int minW, int minH) {
      double d0 = setting.get();
      double d1 = maxScale(minW, minH);
      return d0 > 0.0D ? Math.min(d1, d0) : Math.min(d1, Minecraft.getInstance().getWindow().getGuiScale());
   }

   protected double maxPixelsPerUnit() {
      return maxScale();
   }

   private String scaleLabel() {
      double d0 = DJNightclubConfig.DJ_TABLE_UI_SCALE.get();
      return d0 <= 0.0D ? tr("dj_nightclub.gui.ui_size.auto") : (d0 == Math.floor(d0) ? String.valueOf((int)d0) : String.valueOf(d0).replace('.', ',')) + "\u00d7";
   }

   private void cycleScale() {
      double d0 = maxScale();
      double d1 = DJNightclubConfig.DJ_TABLE_UI_SCALE.get();
      double d2 = d1 <= 0.0D ? 1.0D : d1 + 0.5D;
      if (d2 > d0) {
         d2 = 0.0D;
      }

      DJNightclubConfig.DJ_TABLE_UI_SCALE.set(d2);
      DJNightclubConfig.DJ_TABLE_UI_SCALE.save();
      this.rebuildWidgets();
   }

   private void switchTab(DJTableScreen.Tab t) {
      this.tab = t;
      this.rebuildTab();
   }

   private void rebuildTab() {
      Dropdown.close();
      this.tabWidgets.forEach((x$0) -> {
         this.removeWidget(x$0);
      });
      this.tabWidgets.clear();
      this.trackList = null;
      this.urlBox = null;
      this.searchBox = null;
      this.promptBox = null;
      this.promptWidgets.clear();
      this.prompt = DJTableScreen.Prompt.NONE;
      this.cancelMoveButton = null;
      this.allowButtons[0] = this.allowButtons[1] = null;
      switch (this.tab.ordinal()) {
         case 0:
            this.buildMix();
            break;
         case 1:
            this.buildLibrary();
            break;
         case 2:
            this.buildPads();
            break;
         case 3:
            this.buildLink();
            break;
         case 4:
            this.buildSession();
      }

      if (this.tab == DJTableScreen.Tab.LIBRARY) {
         this.buildTargetDeckSelector();
      }

   }

   private <T extends AbstractWidget> T add(T widget) {
      this.tabWidgets.add(widget);
      return (T)(this.addRenderableWidget(widget));
   }

   private void buildMix() {
      int i = 4;
      this.mixW = Mth.clamp(this.panelW * 40 / 100, 170, 280);
      this.deckW = (this.panelW - this.mixW - i * 4) / 2;
      this.deckX[0] = this.left + i;
      this.mixX = this.deckX[0] + this.deckW + i;
      this.deckX[1] = this.mixX + this.mixW + i;
      int j = 93;
      int k = Mth.clamp(this.contentH / 9, 22, 40);
      int l = 58 + k;
      this.rowH = Mth.clamp((this.contentH - l - 4 - j) / 5, 18, 34);
      this.knobSize = Mth.clamp(this.rowH - 10, 14, 20);
      int i1 = this.contentY + 14 + this.rowH * 5 + 17 + this.knobSize + 12;
      this.masterY = i1 + 2;
      this.upperBottom = Math.max(this.masterY + 15 + 13, this.contentY + this.contentH - l - 4);
      this.bottomTop = this.upperBottom + 4;
      this.waveTop = this.bottomTop + 10 + 11 + 17 + 17 + 3;
      this.waveH = this.contentY + this.contentH - this.waveTop;

      for(int j1 = 0; j1 < 2; ++j1) {
         this.buildDeck(j1);
      }

      this.buildMixer();
   }

   private void buildDeck(int d) {
      int i = this.deckX[d];
      int j = this.contentY;
      int k = this.deckW;
      int l = Theme.deckAccent(d);
      int i1 = this.bottomTop + 21;
      this.buttonsY[d] = i1;
      int j1 = j + 32;
      int k1 = this.upperBottom - 4;
      int l1 = Math.max(24, Math.min(k - 12, k1 - j1));
      this.vinylSize[d] = l1;
      this.vinylCX[d] = i + k / 2;
      this.vinylCY[d] = j1 + (k1 - j1) / 2;
      int[] aint = this.waveBounds(d);
      int i2 = (aint[2] - 12) / 7;
      int j2 = aint[0] + 30;
      int k2 = aint[2] - 30 - 34 - 14;
      this.add((new NeonSlider(j2, this.bottomTop - 2, k2, 11, tr("dj_nightclub.gui.tempo"), l, () -> {
         return this.table().map((t) -> {
            return (double)((t.deck(d).tempo() - 0.75F) / 0.5F);
         }).orElse(0.5D);
      }, (tv) -> {
         this.tempoDrag[d] = (float)(0.75D + tv * 0.5D);
         long j4 = System.currentTimeMillis();
         if (j4 - this.tempoSentAt[d] >= 60L) {
            this.tempoSentAt[d] = j4;
            this.sendTempo(d, this.tempoDrag[d]);
         }

      }, () -> {
         this.sendTempo(d, this.tempoDrag[d]);
      }, (tv) -> {
         return String.format("%+.1f%%", (0.75D + tv * 0.5D - 1.0D) * 100.0D);
      })).centerMark());
      this.add((new NeonButton(j2 + k2 + 2, this.bottomTop - 2, 11, 11, Component.literal("\u21ba"), -7695450, () -> {
         this.sendTempo(d, 1.0F);
      })).tooltip(Component.translatable("dj_nightclub.gui.reset", new Object[]{tr("dj_nightclub.gui.tempo")})));
      this.add(new HeadphoneButton(i + 6 + this.font.width(Component.translatable("dj_nightclub.gui.deck", new Object[]{d == 0 ? "A" : "B"})) + 4, j + 2, l, () -> {
         return CueMonitor.isActive(this.pos, d);
      }, () -> {
         this.toggleCue(d);
      }, Component.translatable("dj_nightclub.gui.cue.tooltip")));
      int l2 = aint[0];
      this.add((new NeonButton(l2, i1, i2, 15, Component.literal("|\u25c0"), l, () -> {
         this.skipTrack(d, -1);
      })).tooltip(Component.translatable("dj_nightclub.gui.prev")));
      l2 += i2 + 2;
      this.add((new NeonButton(l2, i1, i2, 15, () -> {
         return Component.literal(!this.isPlaying(d) && !this.previewPlaying(d) ? "\u25b6" : "\u275a\u275a");
      }, () -> {
         return l;
      }, () -> {
         this.playPause(d);
      })).toggled(() -> {
         return this.isPlaying(d) || this.previewPlaying(d);
      }).tooltip(Component.translatable("dj_nightclub.gui.play_pause")));
      l2 += i2 + 2;
      this.add((new NeonButton(l2, i1, i2, 15, Component.literal("\u25a0"), l, () -> {
         this.stopDeck(d);
      })).tooltip(Component.translatable("dj_nightclub.gui.stop")));
      l2 += i2 + 2;
      this.add((new NeonButton(l2, i1, i2, 15, Component.literal("\u25b6|"), l, () -> {
         this.skipTrack(d, 1);
      })).tooltip(Component.translatable("dj_nightclub.gui.next")));
      l2 += i2 + 2;
      this.add((new NeonButton(l2, i1, i2, 15, Component.literal("\u23cf"), l, () -> {
         this.sendDeck(d, DeckAction.EJECT);
      })).tooltip(Component.translatable("dj_nightclub.gui.eject")));
      l2 += i2 + 2;
      this.add((new NeonButton(l2, i1, i2, 15, () -> {
         return Component.literal(repeatLabel(this.deckRepeat(d)));
      }, () -> {
         return l;
      }, () -> {
         this.cycleRepeat(d);
      })).toggled(() -> {
         return this.deckRepeat(d) != RepeatMode.OFF;
      }).tooltip(Component.translatable("dj_nightclub.gui.repeat.tooltip")));
      l2 += i2 + 2;
      this.add((new NeonButton(l2, i1, i2, 15, Component.literal("AUTO"), l, () -> {
         this.toggleAutoNext(d);
      })).toggled(() -> {
         return this.table().map((t) -> {
            return t.deck(d).autoNext();
         }).orElse(false);
      }).tooltip(Component.translatable("dj_nightclub.gui.autonext.tooltip")));
      int i3 = i1 + 17;
      int j3 = (aint[2] - 22) / 12;
      int k3 = aint[0];
      this.add((new NeonButton(k3, i3, j3 * 2, 13, Component.literal("SYNC"), -7859, () -> {
         this.syncDeck(d);
      })).tooltip(Component.translatable("dj_nightclub.gui.sync.tooltip", new Object[]{d == 0 ? "B" : "A"})));
      k3 += j3 * 2 + 2;

      for(int l3 = 0; l3 < 4; ++l3) {
         final int fl3 = l3;
         this.add((new NeonButton(k3, i3, j3, 13, () -> {
            return Component.literal(loopLabel(this.loopSet(d)[fl3]));
         }, () -> {
            return -8585392;
         }, () -> {
            this.toggleLoop(d, this.loopSet(d)[fl3]);
         })).toggled(() -> {
            return this.loopBeats(d) == this.loopSet(d)[fl3];
         }).tooltip(Component.translatable("dj_nightclub.gui.loop.tooltip", new Object[]{loopLabel(this.loopSet(d)[fl3])})));
         k3 += j3 + 2;
      }

      this.add((new NeonButton(k3, i3, j3, 13, () -> {
         return Component.literal(this.shortLoops[d] ? "\u00d7" : "\u00f7");
      }, () -> {
         return -8585392;
      }, () -> {
         this.shortLoops[d] = !this.shortLoops[d];
      })).toggled(() -> {
         return this.shortLoops[d];
      }).tooltip(Component.translatable("dj_nightclub.gui.loop_short.tooltip")));
      k3 += j3 + 2;
      this.add((new NeonButton(k3, i3, j3, 13, () -> {
         return Component.literal(cueBank[d] == 0 ? "\u00b9" : "\u00b2");
      }, () -> {
         return -7695450;
      }, () -> {
         cueBank[d] = 1 - cueBank[d];
      })).tooltip(Component.translatable("dj_nightclub.gui.cue_bank.tooltip")));
      k3 += j3 + 2;

      for(int i4 = 0; i4 < 4; ++i4) {
         final int fi4 = i4;
         this.add((new NeonButton(k3, i3, j3, 13, () -> {
            return Component.literal(String.valueOf(cueBank[d] * 4 + fi4 + 1));
         }, () -> {
            return this.cueSet(d, cueBank[d] * 4 + fi4) ? DeckState.CUE_COLORS[cueBank[d] * 4 + fi4] : -7695450;
         }, () -> {
            this.pressCue(d, cueBank[d] * 4 + fi4);
         })).toggled(() -> {
            return this.cueSet(d, cueBank[d] * 4 + fi4);
         }).tooltip(Component.translatable("dj_nightclub.gui.hotcue.tooltip", new Object[]{"1-8"})));
         k3 += j3 + 2;
      }

   }

   private Optional<BeatDetector.Result> beat(int d) {
      return this.table().flatMap((t) -> {
         return this.overview(t.deck(d));
      }).map(WaveformCache.Waveform::beat).filter(BeatDetector.Result::known);
   }

   private long deckPosition(int d) {
      if (this.minecraft != null && this.minecraft.level != null) {
         long i = this.minecraft.level.getGameTime();
         return this.table().map((t) -> {
            return t.deck(d).positionMs(i);
         }).orElse(0L);
      } else {
         return 0L;
      }
   }

   private void syncDeck(int d) {
      int i = 1 - d;
      Optional<BeatDetector.Result> optional = this.beat(d);
      Optional<BeatDetector.Result> optional1 = this.beat(i);
      if (!optional.isEmpty() && !optional1.isEmpty()) {
         Optional<DJTableBlockEntity> optional2 = this.table();
         if (!optional2.isEmpty()) {
            DeckState deckstate = optional2.get().deck(d);
            DeckState deckstate1 = optional2.get().deck(i);
            double d0 = (double)(optional1.get().bpm() * deckstate1.tempo());
            float f = -1.0F;

            for(double d1 : new double[]{1.0D, 0.5D, 2.0D}) {
               double d3 = d0 * d1 / (double)optional.get().bpm();
               if (d3 >= 0.75D && d3 <= 1.25D && (f < 0.0F || Math.abs(d3 - 1.0D) < (double)Math.abs(f - 1.0F))) {
                  f = (float)d3;
               }
            }

            if (f < 0.0F) {
               this.setStatus(Component.translatable("dj_nightclub.status.sync_far", new Object[]{String.format("%.0f", optional.get().bpm()), String.format("%.0f", d0)}), -26082);
            } else {
               this.sendTempo(d, f);
               if (deckstate.isPlaying() && deckstate1.isPlaying()) {
                  double d6 = optional1.get().beatMs();
                  double d7 = optional.get().beatMs();
                  double d2 = (double)(this.deckPosition(i) - optional1.get().firstBeatMs()) / d6 % 1.0D;
                  if (d2 < 0.0D) {
                     ++d2;
                  }

                  double d4 = (double)this.deckPosition(d);
                  double d5 = (double)Math.round((d4 - (double)optional.get().firstBeatMs()) / d7 - d2);
                  long j = Math.round((double)optional.get().firstBeatMs() + (d5 + d2) * d7);
                  if (Math.abs((double)j - d4) > 15.0D) {
                     this.seekDeck(d, Math.max(0L, j));
                  }
               }

               this.setStatus(Component.translatable("dj_nightclub.status.synced", new Object[]{d == 0 ? "A" : "B", String.format("%.1f", optional.get().bpm() * f)}), -7859);
            }
         }
      } else {
         this.setStatus(Component.translatable("dj_nightclub.status.sync_no_bpm"), -26082);
      }
   }

   private void sendBeatGrids() {
      this.table().ifPresent((t) -> {
         for(int i = 0; i < 2; ++i) {
            DeckState deckstate = t.deck(i);
            if (deckstate.isPlayable() && !deckstate.isLive() && !(deckstate.bpm() > 0.0F)) {
               String s = deckstate.trackId() + "#" + deckstate.revision();
               if (!s.equals(this.gridSent[i])) {
                  Optional<BeatDetector.Result> optional = this.beat(i);
                  if (!optional.isEmpty()) {
                     this.gridSent[i] = s;
                     ModNetwork.sendToServer(new DeckActionPacket(this.pos, i, DeckAction.BEAT_GRID, deckstate.trackId(), String.valueOf(optional.get().firstBeatMs()), (long)Math.round(optional.get().bpm() * 100.0F)));
                  }
               }
            }
         }

      });
   }

   private double[] loopSet(int d) {
      return this.shortLoops[d] ? SHORT_LOOPS : LOOPS;
   }

   private static String loopLabel(double beats) {
      return beats >= 1.0D ? String.valueOf((int)beats) : "1/" + Math.round(1.0D / beats);
   }

   private double loopBeats(int d) {
      Optional<DJTableBlockEntity> optional = this.table();
      if (!optional.isEmpty() && optional.get().deck(d).hasLoop()) {
         DeckState deckstate = optional.get().deck(d);
         double d0 = this.beat(d).map(BeatDetector.Result::beatMs).orElse(this.liveBeatMs(d));
         double d1 = (double)(deckstate.loopEndMs() - deckstate.loopStartMs()) / d0;

         for(double[] adouble : new double[][]{LOOPS, SHORT_LOOPS}) {
            for(double d2 : adouble) {
               if (Math.abs(d1 - d2) < Math.max(0.05D * d2, 1.5D / d0)) {
                  return d2;
               }
            }
         }

         return -1.0D;
      } else {
         return 0.0D;
      }
   }

   private void toggleLoop(int d, double beats) {
      Optional<DJTableBlockEntity> optional = this.table();
      if (!optional.isEmpty() && timed(optional.get().deck(d))) {
         if (this.loopBeats(d) == beats) {
            ModNetwork.sendToServer(new DeckActionPacket(this.pos, d, DeckAction.LOOP, "", "", 0L));
         } else {
            Optional<BeatDetector.Result> optional1 = this.beat(d);
            double d0 = optional1.map(BeatDetector.Result::beatMs).orElse(this.liveBeatMs(d));
            long i = this.deckPosition(d);
            long j = i;
            double d1 = d0 * Math.min(1.0D, beats);
            if (optional1.isPresent()) {
               j = Math.round((double)optional1.get().firstBeatMs() + Math.floor((double)(i - optional1.get().firstBeatMs()) / d1) * d1);
            }

            if (j > i || j < 0L) {
               j = i;
            }

            long k = Math.round(beats * d0);
            ModNetwork.sendToServer(new DeckActionPacket(this.pos, d, DeckAction.LOOP, "", String.valueOf(j), k));
            if (optional1.isEmpty() && this.liveBeatMs(d) == 500.0D) {
               this.setStatus(Component.translatable("dj_nightclub.status.loop_no_bpm"), -26082);
            }

         }
      }
   }

   private static boolean timed(DeckState s) {
      return (s.isPlayable() || s.source() == SourceType.YOUTUBE) && !s.isLive();
   }

   private double liveBeatMs(int d) {
      TableChannel tablechannel = AudioEngine.get().getChannel(this.pos);
      float f = tablechannel == null ? 0.0F : tablechannel.analysis().bpm();
      return f >= 60.0F && f <= 200.0F ? 60000.0D / (double)f : 500.0D;
   }

   private boolean cueSet(int d, int i) {
      return this.table().map((t) -> {
         return t.deck(d).cue(i) >= 0L;
      }).orElse(false);
   }

   private void pressCue(int d, int i) {
      if (this.table().map((t) -> {
         return timed(t.deck(d));
      }).orElse(false)) {
         DeckAction deckaction = !this.cueSet(d, i) ? DeckAction.CUE_SET : (hasShiftDown() ? DeckAction.CUE_CLEAR : DeckAction.CUE_JUMP);
         ModNetwork.sendToServer(new DeckActionPacket(this.pos, d, deckaction, "", "", (long)i));
      }
   }

   private void buildMixer() {
      int i = (this.mixW - 6) / 2;
      int j = this.knobSize;

      for(int k = 0; k < 2; ++k) {
         int i1 = Theme.deckAccent(k);
         int j1 = this.mixX + 3 + k * i;
         int k1 = k == 0 ? j1 + 4 : j1 + i - 4 - j;
         int l1 = k == 0 ? j1 + i - 16 : j1 + 4;
         int i2 = this.contentY + 14;
         Knob[] aknob = new Knob[]{this.knob(k1, i2, j, "GAIN", -1512204, 0.5D, true, k, ChannelSettings::gain, ChannelSettings::withGain, (v) -> {
            return String.format("%+.1f dB", (v - 0.5D) * 24.0D);
         }), this.knob(k1, i2 + this.rowH, j, "HIGH", i1, 0.5D, true, k, ChannelSettings::high, ChannelSettings::withHigh, DJTableScreen::eqLabel), this.knob(k1, i2 + this.rowH * 2, j, "MID", i1, 0.5D, true, k, ChannelSettings::mid, ChannelSettings::withMid, DJTableScreen::eqLabel), this.knob(k1, i2 + this.rowH * 3, j, "LOW", i1, 0.5D, true, k, ChannelSettings::low, ChannelSettings::withLow, DJTableScreen::eqLabel), this.knob(k1, i2 + this.rowH * 4, j, "FILTER", -26082, 0.5D, true, k, ChannelSettings::filter, ChannelSettings::withFilter, (v) -> {
            return Math.abs(v - 0.5D) < 0.03D ? "OFF" : (v < 0.5D ? "LPF " : "HPF ") + Math.round(Math.abs(v - 0.5D) * 200.0D) + "%";
         })};
         int j2 = k == 0 ? l1 - 5 : l1 + 14;
         int k2 = k == 0 ? j2 - 4 - 10 : j2 + 3 + 4;

         for(int l2 = 0; l2 < aknob.length; ++l2) {
            this.add(aknob[l2]);
            this.resetButton(aknob[l2], k2, i2 + this.rowH * l2 + (j - 10) / 2);
         }

         int j6 = this.contentY + 14;
         int i3 = this.rowH * 5 - 4;
         final int fk = k;
         this.add(new VerticalFader(l1, j6, 12, i3, "Fader " + (k == 0 ? "A" : "B"), i1, () -> {
            return this.table().map((t) -> {
               return (double)t.deck(fk).volume();
            }).orElse(0.8D);
         }, (v) -> {
            this.table().ifPresent((t) -> {
               this.setVolumeLocal(t, fk, (float)v);
            });
         }, this::flushNow));
         int j3 = i2 + this.rowH * 5;
         Dropdown dropdown = this.add(new Dropdown(j1 + 3, j3, i - 6, 13, Component.literal("FX"), Arrays.stream(DeckFx.values()).map((f) -> {
            return (Component)Component.translatable(f.translationKey());
         }).toList(), -55096, () -> {
            return this.channel(fk).fx().ordinal();
         }, (ix) -> {
            this.updateChannel(fk, (c) -> {
               return c.withFx(DeckFx.values()[ix]);
            }, true);
         }));
         dropdown.setTooltip(Tooltip.create(Component.translatable("dj_nightclub.gui.fx.tooltip")));
         int k3 = j3 + 17;
         int l3 = j + 2 + 10;
         int i4 = j1 + i / 4 - l3 / 2;
         int j4 = j1 + 3 * i / 4 - l3 / 2;
         Knob knob = this.add(this.knob(i4, k3, j, "PARAM", -55096, 0.5D, false, k, ChannelSettings::fxParam, ChannelSettings::withFxParam, (v) -> {
            return Math.round(v * 100.0D) + "%";
         }));
         this.resetButton(knob, i4 + j + 2, k3 + 2);
         Knob knob1 = this.add(this.knob(j4, k3, j, "D/W", -55096, 0.5D, false, k, ChannelSettings::fxMix, ChannelSettings::withFxMix, (v) -> {
            return Math.round(v * 100.0D) + "%";
         }));
         this.resetButton(knob1, j4 + j + 2, k3 + 2);
      }

      int k4 = this.masterY;
      this.add(new NeonSlider(this.mixX + 4, k4, this.mixW - 8, 12, tr("dj_nightclub.gui.master"), -26082, () -> {
         return this.table().map((t) -> {
            return (double)t.getMaster();
         }).orElse(0.8D);
      }, (v) -> {
         this.table().ifPresent((t) -> {
            this.setMasterLocal(t, (float)v);
         });
      }, this::flushNow, NeonSlider::percent));
      int l = Math.max(30, this.font.width(tr("dj_nightclub.gui.fade")) + 8);
      this.add((new NeonSlider(this.mixX + 4, k4 + 15, this.mixW - 8 - 13 - 2 - l - 5, 12, "A", -1512204, () -> {
         return this.table().map((t) -> {
            return (double)t.getCrossfader();
         }).orElse(0.5D);
      }, (v) -> {
         this.table().ifPresent((t) -> {
            this.setCrossfaderLocal(t, (float)v);
         });
      }, this::flushNow, (v) -> {
         return "B";
      })).centerMark());
      this.add((new NeonButton(this.mixX + this.mixW - 4 - l - 2 - 13, k4 + 15, 13, 12, Component.literal("\u21ba"), -7695450, () -> {
         this.setCrossfader(0.5F);
      })).tooltip(Component.translatable("dj_nightclub.gui.reset", new Object[]{tr("dj_nightclub.gui.crossfader")})));
      this.add((new NeonButton(this.mixX + this.mixW - 4 - l, k4 + 15, l, 12, Component.translatable("dj_nightclub.gui.fade"), -8585392, this::fadeDecks)).toggled(() -> {
         return AutoMix.isFading(this.pos);
      }).tooltip(Component.translatable("dj_nightclub.gui.fade.tooltip")));
      int l4 = k4 + 31;
      int i5 = l4 + 28 <= this.upperBottom - 2 ? 4 : (l4 + 13 <= this.upperBottom - 2 ? 8 : 0);
      if (i5 > 0) {
         final int j5 = (this.mixW - 8 - (i5 - 1) * 2) / i5;

         for(int k5 = 0; k5 < 8; ++k5) {
            final int fk5 = k5;
            int l5 = this.mixX + 4 + k5 % i5 * (j5 + 2);
            int i6 = l4 + k5 / i5 * 14;
            this.add((new NeonButton(l5, i6, j5, 12, () -> {
               return (Component)(this.padEmpty(fk5) ? Component.literal(String.valueOf(fk5 + 1)) : this.padLabel(fk5, j5 - 4));
            }, () -> {
               return this.padEmpty(fk5) ? -7695450 : PAD_COLORS[fk5 % PAD_COLORS.length];
            }, () -> {
               this.pressPad(fk5);
            })).onRelease(() -> {
               this.releasePad(fk5);
            }).toggled(() -> {
               return this.heldPads.contains(fk5);
            }).tooltip(Component.translatable("dj_nightclub.gui.pad.tooltip", new Object[]{k5 + 1})));
         }
      }

   }

   public boolean keyReleased(int key, int scan, int mods) {
      if (key >= 49 && key <= 56 && this.heldKeys.remove(key - 49)) {
         this.releasePad(key - 49);
         return true;
      } else {
         return super.keyReleased(key, scan, mods);
      }
   }

   private void pressPad(int i) {
      if (this.padEmpty(i)) {
         this.setStatus(Component.translatable("dj_nightclub.status.pad_empty", new Object[]{i + 1}), -26082);
      } else if (!this.padSlot(i).hold() || this.heldPads.add(i)) {
         ModNetwork.sendToServer(new SamplerPackets.Press(this.pos, i, true));
      }
   }

   private void releasePad(int i) {
      if (this.heldPads.remove(i)) {
         ModNetwork.sendToServer(new SamplerPackets.Press(this.pos, i, false));
      }

   }

   private void releaseAllPads() {
      for(int i : List.copyOf(this.heldPads)) {
         this.releasePad(i);
      }

   }

   private void sendPadOptions(int i, int volume, boolean hold) {
      if (!this.padEmpty(i)) {
         ModNetwork.sendToServer(new SamplerPackets.Options(this.pos, i, volume, hold));
      }
   }

   private void resetButton(Knob k, int x, int y) {
      this.add((new NeonButton(x, y, 10, 10, Component.literal("\u21ba"), -7695450, k::reset)).tooltip(Component.translatable("dj_nightclub.gui.reset", new Object[]{k.label()})));
   }

   private static String eqLabel(double v) {
      if (v <= 0.02D) {
         return "KILL";
      } else if (Math.abs(v - 0.5D) < 0.016D) {
         return "0 dB";
      } else {
         double d0 = v >= 0.5D ? (v - 0.5D) * 12.0D : -36.0D * Math.pow((0.5D - v) * 2.0D, 1.3D);
         return String.format("%+.1f dB", d0);
      }
   }

   private Knob knob(int x, int y, int size, String label, int accent, double def, boolean bipolar, int deck, Function<ChannelSettings, Float> getter, BiFunction<ChannelSettings, Float, ChannelSettings> setter, DoubleFunction<String> fmt) {
      return new Knob(x, y, size, label, accent, def, bipolar, () -> {
         return (double)getter.apply(this.channel(deck)).floatValue();
      }, (v) -> {
         this.updateChannel(deck, (c) -> {
            return setter.apply(c, (float)v);
         }, false);
      }, this::flushNow, fmt);
   }

   private ChannelSettings channel(int deck) {
      return this.table().map((t) -> {
         return t.deck(deck).channel();
      }).orElse(ChannelSettings.DEFAULT);
   }

   private void updateChannel(int deck, UnaryOperator<ChannelSettings> change, boolean sendNow) {
      this.table().ifPresent((t) -> {
         ChannelSettings channelsettings = this.pendingChannel[deck] != null ? this.pendingChannel[deck] : t.deck(deck).channel();
         ChannelSettings channelsettings1 = change.apply(channelsettings);
         t.deck(deck).setChannel(channelsettings1);
         this.pendingChannel[deck] = channelsettings1;
         this.channelDirty[deck] = true;
      });
      if (sendNow) {
         this.flushNow();
      }

   }

   private void buildTargetDeckSelector() {
      for(int i = 0; i < 2; ++i) {
         int j = i;
         this.add((new NeonButton(this.left + this.panelW - 4 - 120 + i * 60, this.top + 16, 58, 13, Component.translatable("dj_nightclub.gui.target_deck", new Object[]{i == 0 ? "A" : "B"}), Theme.deckAccent(i), () -> {
            this.targetDeck = j;
         })).toggled(() -> {
            return this.targetDeck == j;
         }).tooltip(Component.translatable("dj_nightclub.gui.target_deck.tooltip")));
      }

   }

   private void buildLibrary() {
      int i = this.left + 4;
      int j = this.contentY;
      int k = this.panelW - 8;
      int l = this.contentH;
      int i1 = 96;
      int j1 = k - i1 - 4;
      MusicLibrary musiclibrary = MusicLibrary.get();
      this.trackList = this.add((new TrackListWidget(i, j, j1, l - 14, musiclibrary::tracks, musiclibrary::folders, this::loadTrack, this::moveEntry)).marked(() -> {
         return this.moving == null ? "" : this.moving.path();
      }).playing(this::deckPlaying, (d) -> {
         return this.isPlaying(d);
      }).loadInto((t, d) -> {
         if (d == 2) {
            if (t.playable()) {
               this.queueEntries(List.of(ClientQueue.fromTrack(t)));
            }
         } else if (d == 3) {
            if (t.playable()) {
               this.openPlaylistPicker(List.of(ClientQueue.fromTrack(t)));
            }
         } else {
            this.loadTrackInto(d, t, false);
         }

      }));
      this.trackList.setFilter(librarySearch);
      int k1 = i + k - i1;
      this.searchBox = this.add(new EditBox(this.font, k1 + 1, j + 1, i1 - 2, 12, Component.translatable("dj_nightclub.gui.search")));
      this.searchBox.setHint(Component.translatable("dj_nightclub.gui.search").withStyle(ChatFormatting.DARK_GRAY));
      this.searchBox.setMaxLength(64);
      this.searchBox.setValue(librarySearch);
      this.searchBox.setResponder((text) -> {
         librarySearch = text;
         if (this.trackList != null) {
            this.trackList.setFilter(text);
         }

      });
      this.add((new NeonButton(k1, j + 17, i1, 13, () -> {
         return Component.translatable("dj_nightclub.gui.sort", new Object[]{Component.translatable("dj_nightclub.gui.sort." + TrackListWidget.sort().name().toLowerCase(Locale.ROOT))});
      }, () -> {
         return -7695450;
      }, () -> {
         TrackListWidget.setSort(TrackListWidget.sort().next());
      })).tooltip(Component.translatable("dj_nightclub.gui.sort.tooltip")));
      int l1 = j + 36;
      this.add((new NeonButton(k1, l1, i1, 16, () -> {
         return Component.translatable("dj_nightclub.gui.load", new Object[]{this.targetDeck == 0 ? "A" : "B"});
      }, () -> {
         return Theme.deckAccent(this.targetDeck);
      }, () -> {
         TrackInfo trackinfo = this.trackList.selected();
         if (trackinfo == null) {
            this.setStatus(Component.translatable("dj_nightclub.status.select_track"), -26082);
         } else {
            this.loadTrack(trackinfo);
         }

      })).tooltip(Component.translatable("dj_nightclub.gui.load.tooltip")));
      this.add(new NeonButton(k1, l1 + 18, i1, 16, Component.translatable("dj_nightclub.gui.refresh"), -8585392, this::refreshLibrary));
      this.add(new NeonButton(k1, l1 + 36, i1, 16, Component.translatable("dj_nightclub.gui.open_folder"), -26082, () -> {
         if (musiclibrary.ensureDirectory()) {
            Path path = musiclibrary.directory();

            try {
               path = LibraryFiles.folder(musiclibrary.directory(), this.trackList.folder());
            } catch (LibraryFiles.Failure libraryfiles$failure) {
            }

            Util.getPlatform().openFile((path).toFile());
         }
      }));
      int i2 = l1 + 58;
      this.add((new NeonButton(k1, i2, i1, 16, Component.translatable("dj_nightclub.gui.new_folder"), -16718337, () -> {
         this.openPrompt(DJTableScreen.Prompt.NEW_FOLDER, (TrackListWidget.Entry)null);
      })).tooltip(Component.translatable("dj_nightclub.gui.new_folder.tooltip")));
      this.add((new NeonButton(k1, i2 + 18, i1, 16, Component.translatable("dj_nightclub.gui.rename"), -16718337, () -> {
         TrackListWidget.Entry tracklistwidget$entry = this.trackList.selectedEntry();
         if (tracklistwidget$entry == null) {
            this.setStatus(Component.translatable("dj_nightclub.status.select_item"), -26082);
         } else {
            this.openPrompt(DJTableScreen.Prompt.RENAME, tracklistwidget$entry);
         }

      })).tooltip(Component.translatable("dj_nightclub.gui.rename.tooltip")));
      this.add((new NeonButton(k1, i2 + 36, i1, 16, () -> {
         return Component.translatable(this.moving == null ? "dj_nightclub.gui.move" : "dj_nightclub.gui.move_here");
      }, () -> {
         return this.moving == null ? -16718337 : -8585392;
      }, this::pressMove)).tooltip(Component.translatable("dj_nightclub.gui.move.tooltip")));
      this.add((new NeonButton(k1, i2 + 54, i1, 16, Component.translatable("dj_nightclub.gui.delete"), -49072, this::pressDelete)).tooltip(Component.translatable("dj_nightclub.gui.delete.tooltip")));
      this.cancelMoveButton = this.add(new NeonButton(k1, i2 + 76, i1, 16, Component.translatable("gui.cancel"), -26082, () -> {
         this.moving = null;
         this.setStatus(Component.translatable("dj_nightclub.status.move_cancelled"), -7695450);
      }));
      this.cancelMoveButton.visible = this.moving != null;
      this.buildPromptBar(i, j + l - 13, j1);
   }

   private void buildPromptBar(int x, int py, int listW) {
      int i = Math.max(this.font.width(tr("dj_nightclub.gui.rename_label")), this.font.width(tr("dj_nightclub.gui.new_folder_label"))) + 6;
      this.promptBox = this.add(new EditBox(this.font, x + i + 1, py + 1, listW - i - 2 - 124, 12, Component.translatable("dj_nightclub.gui.name")));
      this.promptBox.setMaxLength(64);
      this.promptWidgets.add(this.promptBox);
      this.promptWidgets.add(this.add(new NeonButton(x + listW - 122, py, 60, 13, Component.translatable("gui.ok"), -8585392, this::confirmPrompt)));
      this.promptWidgets.add(this.add(new NeonButton(x + listW - 60, py, 60, 13, Component.translatable("gui.cancel"), -49072, this::closePrompt)));
      this.showPrompt(false);
   }

   private MusicLibrary activeLib() {
      return this.tab == DJTableScreen.Tab.PADS ? MusicLibrary.sampler() : MusicLibrary.get();
   }

   private void buildPads() {
      int i = this.left + 4;
      int j = this.contentY;
      int k = this.panelW - 8;
      int l = this.contentH;
      MusicLibrary musiclibrary = MusicLibrary.sampler();
      if (musiclibrary.lastScanMillis() == 0L && !musiclibrary.isScanning()) {
         musiclibrary.refresh();
      }

      int i1 = 88;
      this.padsW = Math.max(190, (k - i1 - 8) * 9 / 20);
      int j1 = k - i1 - this.padsW - 8;
      this.padsX = i + j1 + 4 + i1 + 4;
      this.trackList = this.add((new TrackListWidget(i, j, j1, l - 14, musiclibrary::tracks, musiclibrary::folders, (t) -> {
         this.previewPadSound(t);
      }, this::moveEntry)).plain().rootLabel("dj_nightclub.gui.sampler_root").marked(() -> {
         return this.moving == null ? "" : this.moving.path();
      }));
      int k1 = i + j1 + 4;
      this.add(new NeonButton(k1, j, i1, 16, Component.translatable("dj_nightclub.gui.refresh"), -8585392, () -> {
         this.setStatus(Component.translatable("dj_nightclub.status.scanning"), -7695450);
         musiclibrary.refresh();
      }));
      this.add((new NeonButton(k1, j + 18, i1, 16, Component.translatable("dj_nightclub.gui.open_folder"), -26082, () -> {
         if (musiclibrary.ensureDirectory()) {
            Path path = musiclibrary.directory();

            try {
               path = LibraryFiles.folder(musiclibrary.directory(), this.trackList.folder());
            } catch (LibraryFiles.Failure libraryfiles$failure) {
            }

            Util.getPlatform().openFile((path).toFile());
         }
      })).tooltip(Component.translatable("dj_nightclub.gui.pads_folder.tooltip")));
      int l1 = j + 40;
      this.add((new NeonButton(k1, l1, i1, 16, Component.translatable("dj_nightclub.gui.new_folder"), -16718337, () -> {
         this.openPrompt(DJTableScreen.Prompt.NEW_FOLDER, (TrackListWidget.Entry)null);
      })).tooltip(Component.translatable("dj_nightclub.gui.new_folder.tooltip")));
      this.add((new NeonButton(k1, l1 + 18, i1, 16, Component.translatable("dj_nightclub.gui.rename"), -16718337, () -> {
         TrackListWidget.Entry tracklistwidget$entry = this.trackList.selectedEntry();
         if (tracklistwidget$entry == null) {
            this.setStatus(Component.translatable("dj_nightclub.status.select_item"), -26082);
         } else {
            this.openPrompt(DJTableScreen.Prompt.RENAME, tracklistwidget$entry);
         }

      })).tooltip(Component.translatable("dj_nightclub.gui.rename.tooltip")));
      this.add((new NeonButton(k1, l1 + 36, i1, 16, () -> {
         return Component.translatable(this.moving == null ? "dj_nightclub.gui.move" : "dj_nightclub.gui.move_here");
      }, () -> {
         return this.moving == null ? -16718337 : -8585392;
      }, this::pressMove)).tooltip(Component.translatable("dj_nightclub.gui.move.tooltip")));
      this.add((new NeonButton(k1, l1 + 54, i1, 16, Component.translatable("dj_nightclub.gui.delete"), -49072, this::pressDelete)).tooltip(Component.translatable("dj_nightclub.gui.delete.tooltip")));
      this.cancelMoveButton = this.add(new NeonButton(k1, l1 + 76, i1, 16, Component.translatable("gui.cancel"), -26082, () -> {
         this.moving = null;
         this.setStatus(Component.translatable("dj_nightclub.status.move_cancelled"), -7695450);
      }));
      this.cancelMoveButton.visible = this.moving != null;
      int i2 = Math.max(16, Math.min(22, (l - 30) / 8));

      for(int j2 = 0; j2 < 8; ++j2) {
         int k2 = j2;
         int l2 = j + 14 + j2 * i2;
         int i3 = 40;
         int j3 = this.padsX + 14;
         int k3 = this.padsW - 14 - 76 - i3 - 2;
         this.add((new NeonButton(j3, l2, k3, i2 - 3, () -> {
            return this.padLabel(k2, k3 - 8);
         }, () -> {
            return this.padEmpty(k2) ? -7695450 : PAD_COLORS[k2];
         }, () -> {
            this.pressPad(k2);
         })).onRelease(() -> {
            this.releasePad(k2);
         }).toggled(() -> {
            return this.heldPads.contains(k2);
         }).tooltip(Component.translatable("dj_nightclub.gui.pad_slot.tooltip", new Object[]{k2 + 1})));
         int l3 = j3 + k3 + 2;
         this.add((new NeonSlider(l3, l2, i3, i2 - 3, "", PAD_COLORS[k2], () -> {
            return (double)(this.padVolumeDrag[k2] >= 0 ? this.padVolumeDrag[k2] : this.padSlot(k2).volume()) / 100.0D;
         }, (v) -> {
            this.padVolumeDrag[k2] = (int)Math.round(v * 100.0D);
         }, () -> {
            if (this.padVolumeDrag[k2] >= 0) {
               this.sendPadOptions(k2, this.padVolumeDrag[k2], this.padSlot(k2).hold());
            }

            this.padVolumeDrag[k2] = -1;
         }, (DoubleFunction<String>)null)).tooltip(Component.translatable("dj_nightclub.gui.pad_volume.tooltip")));
         int i4 = l3 + i3 + 2;
         this.add((new NeonButton(i4, l2, 17, i2 - 3, Component.literal("\u221e"), -16718337, () -> {
            if (this.padEmpty(k2)) {
               this.setStatus(Component.translatable("dj_nightclub.status.pad_empty", new Object[]{k2 + 1}), -26082);
            } else {
               boolean flag = !this.padSlot(k2).hold();
               this.sendPadOptions(k2, this.padSlot(k2).volume(), flag);
               this.setStatus(Component.translatable(flag ? "dj_nightclub.status.pad_hold_on" : "dj_nightclub.status.pad_hold_off", new Object[]{k2 + 1}), -16718337);
            }
         })).toggled(() -> {
            return this.padSlot(k2).hold();
         }).tooltip(Component.translatable("dj_nightclub.gui.pad_hold.tooltip")));
         int j4 = i4 + 17;
         this.add((new NeonButton(j4 + 2, l2, 17, i2 - 3, Component.literal("\u2190"), -8585392, () -> {
            this.assignPad(k2);
         })).tooltip(Component.translatable("dj_nightclub.gui.pad_assign.tooltip")));
         this.add((new NeonButton(j4 + 21, l2, 17, i2 - 3, Component.literal("\u270e"), -7859, () -> {
            if (this.padEmpty(k2)) {
               this.setStatus(Component.translatable("dj_nightclub.status.pad_empty", new Object[]{k2 + 1}), -26082);
            } else {
               this.promptPad = k2;
               this.openPrompt(DJTableScreen.Prompt.PAD_NAME, (TrackListWidget.Entry)null);
            }
         })).tooltip(Component.translatable("dj_nightclub.gui.pad_rename.tooltip")));
         this.add((new NeonButton(j4 + 40, l2, 17, i2 - 3, Component.literal("\u2715"), -49072, () -> {
            ModNetwork.sendToServer(new SamplerPackets.Assign(this.pos, k2, "", ""));
            this.setStatus(Component.translatable("dj_nightclub.status.pad_cleared", new Object[]{k2 + 1}), -7695450);
         })).tooltip(Component.translatable("dj_nightclub.gui.pad_clear.tooltip")));
      }

      this.buildPromptBar(i, j + l - 13, j1);
   }

   private SamplerPad.Slot padSlot(int i) {
      return this.table().map((t) -> {
         return t.pad(i);
      }).orElse(SamplerPad.Slot.EMPTY);
   }

   private boolean padEmpty(int i) {
      return this.padSlot(i).isEmpty();
   }

   private Component padLabel(int i, int maxW) {
      SamplerPad.Slot samplerpad$slot = this.padSlot(i);
      if (samplerpad$slot.isEmpty()) {
         return Component.translatable("dj_nightclub.gui.pad_none");
      } else {
         String s = (samplerpad$slot.hold() ? "\u221e " : "") + (samplerpad$slot.name().isEmpty() ? "?" : samplerpad$slot.name());
         return Component.literal(this.font.plainSubstrByWidth(s, maxW));
      }
   }

   private void assignPad(int i) {
      TrackInfo trackinfo = this.trackList == null ? null : this.trackList.selected();
      if (trackinfo != null && trackinfo.playable()) {
         Optional<Path> optional = MusicLibrary.sampler().resolve(trackinfo.id());
         if (!optional.isEmpty()) {
            try {
               if (Files.size(optional.get()) > 4194304L) {
                  this.setStatus(Component.translatable("dj_nightclub.status.pad_too_big", new Object[]{4L}), -49072);
                  return;
               }
            } catch (IOException ioexception) {
               return;
            }

            String s = SamplerPad.cleanName(trackinfo.displayName());
            this.setStatus(Component.translatable("dj_nightclub.status.working"), -7695450);
            ShareClient.hash(optional.get()).whenComplete((hash, err) -> {
               this.minecraft.execute(() -> {
                  if (err == null && hash != null && !hash.isEmpty()) {
                     ModNetwork.sendToServer(new SamplerPackets.Assign(this.pos, i, s, hash));
                     SamplerSounds.warm(hash);
                     this.setStatus(Component.translatable("dj_nightclub.status.pad_assigned", new Object[]{s, i + 1}), -8585392);
                  } else {
                     this.setStatus(Component.translatable("dj_nightclub.library.err.io", new Object[]{trackinfo.displayName()}), -49072);
                  }
               });
            });
         }
      } else {
         this.setStatus(Component.translatable("dj_nightclub.status.pad_pick_sound"), -26082);
      }
   }

   private void previewPadSound(TrackInfo t) {
      MusicLibrary.sampler().resolve(t.id()).ifPresent((p) -> {
         SamplerSounds.preview(this.pos, p);
      });
   }

   public void openPadsForTest() {
      this.switchTab(DJTableScreen.Tab.PADS);
   }

   public void openMixForTest() {
      this.switchTab(DJTableScreen.Tab.MIX);
   }

   public void assignPadForTest(int pad, String soundId) {
      if (this.trackList != null) {
         this.trackList.select(soundId);
      }

      this.assignPad(pad);
   }

   private void showPrompt(boolean show) {
      for(AbstractWidget abstractwidget : this.promptWidgets) {
         abstractwidget.visible = show;
      }

      if (this.promptBox != null) {
         this.promptBox.setFocused(show);
         this.setFocused(show ? this.promptBox : null);
      }

   }

   private void openPrompt(DJTableScreen.Prompt kind, TrackListWidget.Entry entry) {
      if (this.promptBox != null) {
         if (kind != DJTableScreen.Prompt.RENAME || !this.inUse(entry)) {
            this.prompt = kind;
            this.promptEntry = entry;
            if (kind == DJTableScreen.Prompt.PAD_NAME) {
               this.promptBox.setMaxLength(20);
               this.promptBox.setValue(this.padSlot(this.promptPad).name());
               this.promptBox.setHint(Component.translatable("dj_nightclub.gui.pad_name_hint", new Object[]{this.promptPad + 1}).withStyle(ChatFormatting.DARK_GRAY));
               this.showPrompt(true);
            } else {
               this.promptBox.setMaxLength(64);
               this.promptBox.setValue(kind == DJTableScreen.Prompt.RENAME ? (entry.isFolder() ? entry.name() : TrackIds.displayName(entry.path())) : "");
               this.promptBox.setHint(Component.translatable(kind == DJTableScreen.Prompt.RENAME ? "dj_nightclub.gui.rename_hint" : "dj_nightclub.gui.new_folder_hint").withStyle(ChatFormatting.DARK_GRAY));
               this.showPrompt(true);
            }
         }
      }
   }

   private void closePrompt() {
      this.prompt = DJTableScreen.Prompt.NONE;
      this.promptEntry = null;
      this.showPrompt(false);
   }

   private void confirmPrompt() {
      if (this.prompt != DJTableScreen.Prompt.NONE && this.trackList != null) {
         String s = this.promptBox.getValue();
         TrackListWidget.Entry tracklistwidget$entry = this.promptEntry;
         String s1 = this.trackList.folder();
         if (this.prompt == DJTableScreen.Prompt.PAD_NAME) {
            SamplerPad.Slot samplerpad$slot = this.padSlot(this.promptPad);
            if (!samplerpad$slot.isEmpty()) {
               ModNetwork.sendToServer(new SamplerPackets.Assign(this.pos, this.promptPad, s, samplerpad$slot.hash()));
            }

            this.closePrompt();
         } else {
            if (this.prompt == DJTableScreen.Prompt.NEW_FOLDER) {
               this.runLibraryOp((root) -> {
                  return LibraryFiles.createFolder(root, s1, s);
               }, "dj_nightclub.status.folder_created");
            } else if (tracklistwidget$entry != null) {
               this.runLibraryOp((root) -> {
                  return LibraryFiles.rename(root, tracklistwidget$entry.path(), tracklistwidget$entry.isFolder(), s);
               }, "dj_nightclub.status.renamed");
            }

            this.closePrompt();
         }
      }
   }

   private void pressMove() {
      if (this.trackList != null) {
         if (this.moving == null) {
            TrackListWidget.Entry tracklistwidget$entry = this.trackList.selectedEntry();
            if (tracklistwidget$entry == null) {
               this.setStatus(Component.translatable("dj_nightclub.status.select_item"), -26082);
               return;
            }

            if (this.inUse(tracklistwidget$entry)) {
               return;
            }

            this.moving = tracklistwidget$entry;
            this.setStatus(Component.translatable("dj_nightclub.status.move_pick", new Object[]{tracklistwidget$entry.name()}), -16718337);
         } else {
            TrackListWidget.Entry tracklistwidget$entry1 = this.moving;
            this.moving = null;
            this.moveEntry(tracklistwidget$entry1, this.trackList.folder());
         }

      }
   }

   private void moveEntry(TrackListWidget.Entry e, String targetFolder) {
      if (!this.inUse(e)) {
         if (this.moving != null && this.moving.path().equals(e.path())) {
            this.moving = null;
         }

         this.runLibraryOp((root) -> {
            return LibraryFiles.move(root, e.path(), e.isFolder(), targetFolder);
         }, "dj_nightclub.status.moved");
      }
   }

   private void pressDelete() {
      if (this.trackList != null) {
         TrackListWidget.Entry tracklistwidget$entry = this.trackList.selectedEntry();
         if (tracklistwidget$entry == null) {
            this.setStatus(Component.translatable("dj_nightclub.status.select_item"), -26082);
         } else if (!this.inUse(tracklistwidget$entry)) {
            boolean flag;
            try {
               flag = tracklistwidget$entry.isFolder() && LibraryFiles.hasContents(this.activeLib().directory(), tracklistwidget$entry.path());
            } catch (LibraryFiles.Failure libraryfiles$failure) {
               this.setStatus(Component.translatable(libraryfiles$failure.key(), libraryfiles$failure.args()), -49072);
               return;
            }

            if (!flag) {
               this.deleteNow(tracklistwidget$entry);
            } else {
               this.pendingDelete = tracklistwidget$entry;
               this.minecraft.setScreen(new ConfirmScreen((yes) -> {
                  this.minecraft.setScreen(this);
                  if (yes) {
                     this.confirmDelete();
                  } else {
                     this.pendingDelete = null;
                  }

               }, Component.translatable("dj_nightclub.gui.delete_confirm_title", new Object[]{tracklistwidget$entry.name()}), Component.translatable("dj_nightclub.gui.delete_confirm_text", new Object[]{tracklistwidget$entry.count()}), Component.translatable("dj_nightclub.gui.delete_confirm_yes").withStyle(ChatFormatting.RED), CommonComponents.GUI_CANCEL));
            }
         }
      }
   }

   private void confirmDelete() {
      TrackListWidget.Entry tracklistwidget$entry = this.pendingDelete;
      this.pendingDelete = null;
      if (tracklistwidget$entry != null) {
         this.deleteNow(tracklistwidget$entry);
      }

   }

   private void deleteNow(TrackListWidget.Entry e) {
      if (this.moving != null && (this.moving.path().equals(e.path()) || this.moving.path().startsWith(e.path() + "/"))) {
         this.moving = null;
      }

      this.runLibraryOp((root) -> {
         return LibraryFiles.delete(root, e.path(), e.isFolder());
      }, "dj_nightclub.status.deleted", e.name());
   }

   private boolean inUse(TrackListWidget.Entry e) {
      if (this.tab == DJTableScreen.Tab.PADS) {
         return false;
      } else {
         Optional<DJTableBlockEntity> optional = this.table();
         if (optional.isEmpty()) {
            return false;
         } else {
            for(int i = 0; i < 2; ++i) {
               DeckState deckstate = optional.get().deck(i);
               if (deckstate.source() == SourceType.LOCAL_FILE) {
                  String s = deckstate.trackId();
                  if (s.equals(e.path()) || e.isFolder() && s.startsWith(e.path() + "/")) {
                     this.setStatus(Component.translatable("dj_nightclub.status.in_use", new Object[]{i == 0 ? "A" : "B"}), -26082);
                     return true;
                  }
               }
            }

            return false;
         }
      }
   }

   private void runLibraryOp(MusicLibrary.FileOp op, String doneKey) {
      this.runLibraryOp(op, doneKey, (String)null);
   }

   private void runLibraryOp(MusicLibrary.FileOp op, String doneKey, String shownName) {
      this.setStatus(Component.translatable("dj_nightclub.status.working"), -7695450);
      this.activeLib().modify(op).whenComplete((newPath, err) -> {
         if (this.minecraft != null) {
            this.minecraft.execute(() -> {
               if (err == null) {
                  this.setStatus(Component.translatable(doneKey, new Object[]{shownName != null ? shownName : LibraryFiles.fileName(newPath)}), -8585392);
                  if (this.trackList != null && shownName == null) {
                     this.trackList.select(newPath);
                  }

               } else {
                  Throwable throwable = err instanceof CompletionException && err.getCause() != null ? err.getCause() : err;
                  if (throwable instanceof LibraryFiles.Failure) {
                     LibraryFiles.Failure libraryfiles$failure = (LibraryFiles.Failure)throwable;
                     this.setStatus(Component.translatable(libraryfiles$failure.key(), libraryfiles$failure.args()), -49072);
                  } else {
                     this.setStatus(Component.translatable("dj_nightclub.library.err.io", new Object[]{String.valueOf((Object)throwable.getMessage())}), -49072);
                  }

               }
            });
         }
      });
   }

   private void card(GuiGraphics g, DJTableScreen.Box b, Component title, int accent) {
      g.fill(b.x(), b.y(), b.right(), b.bottom(), -15592420);
      g.renderOutline(b.x(), b.y(), b.w(), b.h(), -13354420);
      g.fill(b.x() + 1, b.y() + 1, b.right() - 1, b.y() + 2, Theme.withAlpha(accent, 176));
      g.fill(b.x() + 8, b.y() + 9, b.x() + 8 + 3, b.y() + 12, accent);
      g.drawString(this.font, title, b.x() + 8 + 7, b.y() + 7, accent, false);
      g.fill(b.x() + 8, b.y() + 22 - 1, b.right() - 8, b.y() + 22, -14275782);
   }

   private void cardNote(GuiGraphics g, DJTableScreen.Box b, Component title, String note) {
      g.drawString(this.font, note, b.x() + 8 + 7 + this.font.width(title) + 6, b.y() + 7, -7695450, false);
   }

   private EditBox styledBox(DJTableScreen.Box b, Component name, Component hint, int maxLength) {
      int i = b.y() + (b.h() - 8) / 2;
      EditBox editbox = this.add(new EditBox(this.font, b.x() + 6, i, b.w() - 12, b.bottom() - i, name));
      editbox.setBordered(false);
      editbox.setTextColor(-1512204);
      editbox.setMaxLength(maxLength);
      editbox.setHint(hint.copy().withStyle(ChatFormatting.DARK_GRAY));
      return editbox;
   }

   private void inputFrame(GuiGraphics g, DJTableScreen.Box b, EditBox e, int accent) {
      boolean flag = e != null && e.isFocused();
      g.fill(b.x(), b.y(), b.right(), b.bottom(), -16119024);
      g.renderOutline(b.x(), b.y(), b.w(), b.h(), flag ? accent : -11906456);
   }

   private int chip(GuiGraphics g, int x, int y, String text, int color) {
      int i = this.font.width(text) + 6;
      g.fill(x, y, x + i, y + 11, Theme.withAlpha(color, 44));
      g.renderOutline(x, y, i, 11, Theme.withAlpha(color, 160));
      g.drawString(this.font, text, x + 3, y + 2, color, false);
      return i;
   }

   private static void scrollBar(GuiGraphics g, int x, int y, int h, int first, int visible, int total) {
      if (total > visible) {
         g.fill(x, y, x + 2, y + h, -14275782);
         int i = Math.max(8, h * visible / total);
         int j = y + (h - i) * first / Math.max(1, total - visible);
         g.fill(x, j, x + 2, j + i, -11906456);
      }
   }

   private void centeredLines(GuiGraphics g, Component text, int cx, int y, int maxW, int color) {
      for(FormattedCharSequence formattedcharsequence : this.font.split(text, maxW)) {
         g.drawString(this.font, formattedcharsequence, cx - this.font.width(formattedcharsequence) / 2, y, color, false);
         y += 10;
      }

   }

   private static String sourceTagKey(SourceType s) {
      String s1;
      switch (s) {
         case YOUTUBE:
            s1 = "dj_nightclub.source.youtube";
            break;
         case URL:
            s1 = "dj_nightclub.source.url";
            break;
         default:
            s1 = "dj_nightclub.source.local";
      }

      return s1;
   }

   private static int sourceColor(SourceType s) {
      return s == SourceType.YOUTUBE ? -54742 : (s == SourceType.URL ? -26082 : -8585392);
   }

   protected boolean mouseScrolledScaled(double x, double y, double scrollX, double scrollY) {
      if (this.pickerEntries != null) {
         this.pickerScroll += scrollY > 0.0D ? -1 : 1;
         this.buildPicker();
         return true;
      } else {
         if (this.tab == DJTableScreen.Tab.SESSION && scrollY != 0.0D) {
            DJTableScreen.Box[] adjtablescreen$box = this.sessionLayout();
            int i = scrollY > 0.0D ? -1 : 1;
            if (inside(adjtablescreen$box[1], x, y)) {
               int i1 = Math.max(0, this.tableQueue().size() - this.listRows(adjtablescreen$box[1], 0));
               int j1 = Mth.clamp(this.queueScroll + i, 0, i1);
               if (j1 != this.queueScroll) {
                  this.queueScroll = j1;
                  this.rebuildTab();
               }

               return true;
            }

            if (inside(adjtablescreen$box[3], x, y)) {
               int j = this.editingPlaylist != null ? this.editingEntries.size() : this.playlists.size();
               int k = Math.max(0, j - this.listRows(adjtablescreen$box[3], 26));
               int l = Mth.clamp(this.playlistScroll + i, 0, k);
               if (l != this.playlistScroll) {
                  this.playlistScroll = l;
                  this.rebuildTab();
               }

               return true;
            }
         }

         return super.mouseScrolledScaled(x, y, scrollX, scrollY);
      }
   }

   private static boolean inside(DJTableScreen.Box b, double x, double y) {
      return x >= (double)b.x() && x < (double)b.right() && y >= (double)b.y() && y < (double)b.bottom();
   }

   private int queueSignature() {
      return this.table().map((t) -> {
         int i = t.queue().hashCode() * 31 + t.queueCurrent();

         for(int j = 0; j < t.queue().size(); ++j) {
            if (t.queuePlayed(j)) {
               i = i * 31 + j;
            }
         }

         return i * 31 + t.queueMode().ordinal();
      }).orElse(0);
   }

   private QueueMode queueMode() {
      return this.table().map(DJTableBlockEntity::queueMode).orElse(QueueMode.OFF);
   }

   private List<QueueEntry> tableQueue() {
      return this.table().map(DJTableBlockEntity::queue).orElse(List.of());
   }

   private DJTableScreen.Box[] sessionLayout() {
      int i = this.left + 8;
      int j = this.contentY + 4;
      int k = this.panelW - 16;
      int l = this.contentH - 8;
      int i1 = (k - 6) * 58 / 100;
      int j1 = k - 6 - i1;
      int k1 = i + i1 + 6;
      DJTableScreen.Box djtablescreen$box = new DJTableScreen.Box(i, j, i1, 66);
      DJTableScreen.Box djtablescreen$box1 = new DJTableScreen.Box(i, djtablescreen$box.bottom() + 6, i1, j + l - djtablescreen$box.bottom() - 6);
      DJTableScreen.Box djtablescreen$box2 = new DJTableScreen.Box(k1, j, j1, 66);
      DJTableScreen.Box djtablescreen$box3 = new DJTableScreen.Box(k1, djtablescreen$box2.bottom() + 6, j1, j + l - djtablescreen$box2.bottom() - 6);
      return new DJTableScreen.Box[]{djtablescreen$box, djtablescreen$box1, djtablescreen$box2, djtablescreen$box3};
   }

   private int listTop(DJTableScreen.Box b, int extra) {
      return b.y() + 22 + 6 + extra;
   }

   private int listRows(DJTableScreen.Box b, int extra) {
      return Math.max(1, (b.bottom() - 8 + 4 - this.listTop(b, extra)) / 18);
   }

   private int playlistSaveW() {
      return Math.max(78, this.font.width(tr("dj_nightclub.playlist.save")) + 14);
   }

   private int playlistNewW() {
      return this.font.width(tr("dj_nightclub.playlist.new")) + 14;
   }

   private DJTableScreen.Box playlistInput(DJTableScreen.Box b) {
      return new DJTableScreen.Box(b.x() + 8, b.y() + 22 + 6, b.w() - 16 - 12 - this.playlistSaveW() - this.playlistNewW(), 18);
   }

   private void buildSession() {
      this.builtQueueSignature = this.queueSignature();
      List<QueueEntry> list = this.tableQueue();
      DJTableScreen.Box[] adjtablescreen$box = this.sessionLayout();
      DJTableScreen.Box djtablescreen$box = adjtablescreen$box[0];
      DJTableScreen.Box djtablescreen$box1 = adjtablescreen$box[1];
      DJTableScreen.Box djtablescreen$box2 = adjtablescreen$box[2];
      DJTableScreen.Box djtablescreen$box3 = adjtablescreen$box[3];
      AutoMix.State automix$state = AutoMix.get(this.pos);
      int i = 112;
      this.add((new NeonButton(djtablescreen$box.x() + 8, djtablescreen$box.y() + 22 + 6, i, 16, () -> {
         return Component.translatable(automix$state.enabled ? "dj_nightclub.automix.on" : "dj_nightclub.automix.off");
      }, () -> {
         return automix$state.enabled ? -8585392 : -7695450;
      }, () -> {
         automix$state.enabled = !automix$state.enabled;
      })).toggled(() -> {
         return automix$state.enabled;
      }).tooltip(Component.translatable("dj_nightclub.automix.tooltip")));
      this.add(new NeonSlider(djtablescreen$box.x() + 8 + i + 10, djtablescreen$box.y() + 22 + 8, djtablescreen$box.w() - 16 - i - 10, 12, tr("dj_nightclub.automix.fade"), -8585392, () -> {
         return (double)(automix$state.fadeSeconds - 4) / 12.0D;
      }, (v) -> {
         automix$state.fadeSeconds = (int)Math.round(4.0D + v * 12.0D);
      }, () -> {
      }, (v) -> {
         return Math.round(4.0D + v * 12.0D) + " s";
      }));
      int j = this.font.width(tr("dj_nightclub.session.clear")) + 14;
      NeonButton neonbutton = this.add(new NeonButton(djtablescreen$box1.right() - 8 - j, djtablescreen$box1.y() + 5, j, 13, Component.translatable("dj_nightclub.session.clear"), -26082, () -> {
         this.queueOp(QueuePacket.Op.CLEAR, 0, 0);
      }));
      neonbutton.active = !list.isEmpty();
      int k = this.font.width(tr("dj_nightclub.session.restart")) + 14;
      NeonButton neonbutton1 = this.add((new NeonButton(neonbutton.getX() - 4 - k, djtablescreen$box1.y() + 5, k, 13, Component.translatable("dj_nightclub.session.restart"), -7695450, () -> {
         this.queueOp(QueuePacket.Op.RESTART, 0, 0);
      })).tooltip(Component.translatable("dj_nightclub.session.restart.tooltip")));
      neonbutton1.active = this.table().map((t) -> {
         return IntStream.range(0, t.queue().size()).anyMatch(t::queuePlayed);
      }).orElse(false);
      int l = 0;

      for(QueueMode queuemode : QueueMode.values()) {
         l = Math.max(l, this.font.width(tr(queuemode.translationKey())) + 14);
      }

      this.add((new NeonButton(neonbutton1.getX() - 4 - l, djtablescreen$box1.y() + 5, l, 13, () -> {
         return Component.translatable(this.queueMode().translationKey());
      }, () -> {
         return this.queueMode() == QueueMode.OFF ? -7695450 : -16718337;
      }, () -> {
         this.queueOp(QueuePacket.Op.SET_MODE, 0, this.queueMode().next().ordinal());
      })).toggled(() -> {
         return this.queueMode() != QueueMode.OFF;
      }).tooltip(Component.translatable("dj_nightclub.session.mode.tooltip")));
      int i2 = this.listRows(djtablescreen$box1, 0);
      this.queueScroll = Mth.clamp(this.queueScroll, 0, Math.max(0, list.size() - i2));
      int j2 = djtablescreen$box1.right() - 8 - 4 - 42 - 4;

      for(int k2 = 0; k2 < i2 && this.queueScroll + k2 < list.size(); ++k2) {
         int i3 = this.queueScroll + k2;
         int i1 = this.listTop(djtablescreen$box1, 0) + k2 * 18 + 2;
         NeonButton neonbutton2 = this.add(new NeonButton(j2, i1, 14, 14, Component.literal("\u25b2"), -7695450, () -> {
            this.queueOp(QueuePacket.Op.MOVE, i3, -1);
         }));
         neonbutton2.active = i3 > 0;
         NeonButton neonbutton3 = this.add(new NeonButton(j2 + 16, i1, 14, 14, Component.literal("\u25bc"), -7695450, () -> {
            this.queueOp(QueuePacket.Op.MOVE, i3, 1);
         }));
         neonbutton3.active = i3 < list.size() - 1;
         this.add((new NeonButton(j2 + 32, i1, 14, 14, Component.literal("\u00d7"), -49072, () -> {
            this.queueOp(QueuePacket.Op.REMOVE, i3, 0);
         })).tooltip(Component.translatable("dj_nightclub.session.remove.tooltip")));
      }

      int l2 = (djtablescreen$box2.w() - 16 - 6) * 55 / 100;
      this.add((new NeonButton(djtablescreen$box2.x() + 8, djtablescreen$box2.y() + 22 + 6, l2, 16, () -> {
         return Component.translatable(SessionRecorder.active(this.pos).isPresent() ? "dj_nightclub.rec.stop" : "dj_nightclub.rec.start");
      }, () -> {
         return SessionRecorder.active(this.pos).isPresent() ? -49072 : -1512204;
      }, this::toggleRecording)).toggled(() -> {
         return SessionRecorder.active(this.pos).isPresent();
      }).tooltip(Component.translatable("dj_nightclub.rec.tooltip", new Object[]{180})));
      this.add(new NeonButton(djtablescreen$box2.x() + 8 + l2 + 6, djtablescreen$box2.y() + 22 + 6, djtablescreen$box2.w() - 16 - l2 - 6, 16, Component.translatable("dj_nightclub.rec.open"), -26082, () -> {
         try {
            Files.createDirectories(SessionRecorder.directory());
            Util.getPlatform().openFile((SessionRecorder.directory().toFile()));
         } catch (IOException ioexception) {
            this.setStatus(Component.literal(String.valueOf((Object)ioexception.getMessage())), -49072);
         }

      }));
      if (this.editingPlaylist != null) {
         this.buildPlaylistEditor(djtablescreen$box3);
      } else {
         DJTableScreen.Box djtablescreen$box4 = this.playlistInput(djtablescreen$box3);
         this.playlistBox = this.styledBox(djtablescreen$box4, Component.translatable("dj_nightclub.playlist.name"), Component.translatable("dj_nightclub.playlist.name"), 32);
         this.playlistBox.setValue(this.playlistName);
         this.playlistBox.setResponder((v) -> {
            this.playlistName = v;
         });
         this.add((new NeonButton(djtablescreen$box4.right() + 6, djtablescreen$box4.y(), this.playlistNewW(), 18, Component.translatable("dj_nightclub.playlist.new"), -5226241, this::createPlaylist)).tooltip(Component.translatable("dj_nightclub.playlist.new.tooltip")));
         this.add((new NeonButton(djtablescreen$box4.right() + 6 + this.playlistNewW() + 6, djtablescreen$box4.y(), djtablescreen$box3.right() - 8 - (djtablescreen$box4.right() + 6 + this.playlistNewW() + 6), 18, Component.translatable("dj_nightclub.playlist.save"), -8585392, this::savePlaylist)).tooltip(Component.translatable("dj_nightclub.playlist.save.tooltip")));
         this.playlists = Playlists.names();
         List<Integer> list1 = new ArrayList<>();

         for(String s1 : this.playlists) {
            list1.add(Playlists.load(s1).size());
         }

         this.playlistSizes = list1;
         int j3 = this.listRows(djtablescreen$box3, 26);
         this.playlistScroll = Mth.clamp(this.playlistScroll, 0, Math.max(0, this.playlists.size() - j3));
         int k3 = this.font.width(tr("dj_nightclub.playlist.load")) + 14;

         for(int j1 = 0; j1 < j3 && this.playlistScroll + j1 < this.playlists.size(); ++j1) {
            String s = this.playlists.get(this.playlistScroll + j1);
            int k1 = this.listTop(djtablescreen$box3, 26) + j1 * 18 + 2;
            int l1 = djtablescreen$box3.right() - 8 - 4 - 14;
            this.add((new NeonButton(l1, k1, 14, 14, Component.literal("\u00d7"), -49072, () -> {
               this.deletePlaylist(s);
            })).tooltip(Component.translatable("dj_nightclub.playlist.delete.tooltip")));
            this.add((new NeonButton(l1 - 2 - k3, k1, k3, 14, Component.translatable("dj_nightclub.playlist.load"), -16718337, () -> {
               this.loadPlaylist(s, false);
            })).tooltip(Component.translatable("dj_nightclub.playlist.load.tooltip")));
            this.add((new NeonButton(l1 - 2 - k3 - 2 - 14, k1, 14, 14, Component.literal("\u21c4"), -26082, () -> {
               this.loadPlaylist(s, true);
            })).tooltip(Component.translatable("dj_nightclub.playlist.replace.tooltip")));
            this.add((new NeonButton(l1 - 2 - k3 - 2 - 14 - 2 - 14, k1, 14, 14, Component.literal("\u270e"), -5226241, () -> {
               this.editPlaylist(s);
            })).tooltip(Component.translatable("dj_nightclub.playlist.edit.tooltip")));
         }

      }
   }

   private void buildPlaylistEditor(DJTableScreen.Box pb) {
      DJTableScreen.Box djtablescreen$box = this.playlistInput(pb);
      int i = this.font.width(tr("dj_nightclub.playlist.back")) + 14;
      this.add(new NeonButton(pb.x() + 8, djtablescreen$box.y(), i, 18, Component.translatable("dj_nightclub.playlist.back"), -7695450, () -> {
         this.editingPlaylist = null;
         this.playlistScroll = 0;
         this.rebuildTab();
      }));
      int j = this.font.width(tr("dj_nightclub.playlist.load")) + 14;
      String s = this.editingPlaylist;
      NeonButton neonbutton = this.add((new NeonButton(pb.right() - 8 - j, djtablescreen$box.y(), j, 18, Component.translatable("dj_nightclub.playlist.load"), -16718337, () -> {
         this.loadPlaylist(s, false);
      })).tooltip(Component.translatable("dj_nightclub.playlist.load.tooltip")));
      neonbutton.active = !this.editingEntries.isEmpty();
      int k = this.font.width(tr("dj_nightclub.playlist.replace")) + 14;
      NeonButton neonbutton1 = this.add((new NeonButton(pb.right() - 8 - j - 4 - k, djtablescreen$box.y(), k, 18, Component.translatable("dj_nightclub.playlist.replace"), -26082, () -> {
         this.loadPlaylist(s, true);
      })).tooltip(Component.translatable("dj_nightclub.playlist.replace.tooltip")));
      neonbutton1.active = !this.editingEntries.isEmpty();
      int l = this.listRows(pb, 26);
      this.playlistScroll = Mth.clamp(this.playlistScroll, 0, Math.max(0, this.editingEntries.size() - l));
      int i1 = pb.right() - 8 - 4 - 42 - 4;

      for(int j1 = 0; j1 < l && this.playlistScroll + j1 < this.editingEntries.size(); ++j1) {
         int k1 = this.playlistScroll + j1;
         int l1 = this.listTop(pb, 26) + j1 * 18 + 2;
         NeonButton neonbutton2 = this.add(new NeonButton(i1, l1, 14, 14, Component.literal("\u25b2"), -7695450, () -> {
            this.editMove(k1, -1);
         }));
         neonbutton2.active = k1 > 0;
         NeonButton neonbutton3 = this.add(new NeonButton(i1 + 16, l1, 14, 14, Component.literal("\u25bc"), -7695450, () -> {
            this.editMove(k1, 1);
         }));
         neonbutton3.active = k1 < this.editingEntries.size() - 1;
         this.add((new NeonButton(i1 + 32, l1, 14, 14, Component.literal("\u00d7"), -49072, () -> {
            this.editRemove(k1);
         })).tooltip(Component.translatable("dj_nightclub.playlist.remove_track.tooltip")));
      }

   }

   private void editPlaylist(String name) {
      this.editingPlaylist = name;
      this.editingEntries = new ArrayList<>(Playlists.load(name));
      this.playlistScroll = 0;
      this.rebuildTab();
   }

   private void saveEditing() {
      if (this.editingPlaylist != null && !Playlists.save(this.editingPlaylist, this.editingEntries)) {
         this.setStatus(Component.translatable("dj_nightclub.playlist.save_failed", new Object[]{this.editingPlaylist}), -49072);
      }

      this.rebuildTab();
   }

   private void editMove(int i, int dir) {
      int j = i + dir;
      if (i >= 0 && j >= 0 && i < this.editingEntries.size() && j < this.editingEntries.size()) {
         Collections.swap(this.editingEntries, i, j);
         this.saveEditing();
      }
   }

   private void editRemove(int i) {
      if (i >= 0 && i < this.editingEntries.size()) {
         QueueEntry queueentry = this.editingEntries.remove(i);
         this.setStatus(Component.translatable("dj_nightclub.playlist.track_removed", new Object[]{queueentry.displayName(), this.editingPlaylist}), -7695450);
         this.saveEditing();
      }
   }

   private void renderSessionInfo(GuiGraphics g) {
      DJTableScreen.Box[] adjtablescreen$box = this.sessionLayout();
      DJTableScreen.Box djtablescreen$box = adjtablescreen$box[0];
      DJTableScreen.Box djtablescreen$box1 = adjtablescreen$box[1];
      DJTableScreen.Box djtablescreen$box2 = adjtablescreen$box[2];
      DJTableScreen.Box djtablescreen$box3 = adjtablescreen$box[3];
      AutoMix.State automix$state = AutoMix.get(this.pos);
      List<QueueEntry> list = this.tableQueue();
      Component component = Component.translatable("dj_nightclub.session.automix");
      this.card(g, djtablescreen$box, component, -8585392);
      if (automix$state.enabled) {
         boolean flag = System.currentTimeMillis() / 600L % 2L == 0L;
         g.fill(djtablescreen$box.right() - 8 - 5, djtablescreen$box.y() + 9, djtablescreen$box.right() - 8 - 2, djtablescreen$box.y() + 12, flag ? -8585392 : Theme.withAlpha(-8585392, 80));
      }

      String s1 = automix$state.enabled ? automix$state.status.getString() : tr("dj_nightclub.automix.hint");
      g.drawString(this.font, this.font.plainSubstrByWidth(s1, djtablescreen$box.w() - 16), djtablescreen$box.x() + 8, djtablescreen$box.bottom() - 8 - 8, automix$state.enabled ? -8585392 : -7695450, false);
      Component component1 = Component.translatable("dj_nightclub.session.queue");
      this.card(g, djtablescreen$box1, component1, -16718337);
      long i = 0L;
      boolean flag1 = false;

      for(QueueEntry queueentry : list) {
         if (queueentry.durationMs() > 0L) {
            i += queueentry.durationMs();
         } else {
            flag1 = true;
         }
      }

      if (!list.isEmpty()) {
         String s2 = list.size() == 1 ? tr("dj_nightclub.session.tracks_one") : Component.translatable("dj_nightclub.session.tracks", new Object[]{list.size()}).getString();
         String s3 = s2 + " \u00b7 " + Theme.formatTime(i) + (flag1 ? "+" : "");
         int j = 0;

         for(QueueMode queuemode : QueueMode.values()) {
            j = Math.max(j, this.font.width(tr(queuemode.translationKey())) + 14);
         }

         int i4 = djtablescreen$box1.right() - 8 - (this.font.width(tr("dj_nightclub.session.clear")) + 14) - 4 - (this.font.width(tr("dj_nightclub.session.restart")) + 14) - 4 - j;
         int k4 = djtablescreen$box1.x() + 8 + 7 + this.font.width(component1) + 6;
         g.drawString(this.font, this.font.plainSubstrByWidth(s3, i4 - 6 - k4), k4, djtablescreen$box1.y() + 7, -7695450, false);
      }

      int i3 = this.listRows(djtablescreen$box1, 0);
      int j3 = this.listTop(djtablescreen$box1, 0);
      if (list.isEmpty()) {
         int k3 = djtablescreen$box1.y() + 22 + (djtablescreen$box1.h() - 22) / 2 - 16;
         g.pose().pushPose();
         g.pose().translate((float)djtablescreen$box1.x() + (float)djtablescreen$box1.w() / 2.0F, (float)k3, 0.0F);
         g.pose().scale(2.0F, 2.0F, 1.0F);
         g.drawString(this.font, "\u266b", -this.font.width("\u266b") / 2, 0, Theme.withAlpha(-16718337, 144), false);
         g.pose().popPose();
         this.centeredLines(g, Component.translatable("dj_nightclub.automix.queue_empty"), djtablescreen$box1.x() + djtablescreen$box1.w() / 2, k3 + 22, djtablescreen$box1.w() - 32, -7695450);
      }

      int l3 = 0;

      for(SourceType sourcetype : new SourceType[]{SourceType.LOCAL_FILE, SourceType.URL, SourceType.YOUTUBE}) {
         l3 = Math.max(l3, this.font.width(tr(sourceTagKey(sourcetype))) + 6);
      }

      int j4 = djtablescreen$box1.right() - 8 - 4 - 42 - 4 - 8;
      int l4 = this.table().map(DJTableBlockEntity::queueNextIndex).orElse(-1);
      int i5 = this.table().map(DJTableBlockEntity::queueCurrent).orElse(-1);
      Set<Integer> set = new HashSet<>();
      this.table().ifPresent((t) -> {
         for(int j8 = 0; j8 < t.queue().size(); ++j8) {
            if (t.queuePlayed(j8)) {
               set.add(j8);
            }
         }

      });

      for(int k = 0; k < i3 && this.queueScroll + k < list.size(); ++k) {
         int l = this.queueScroll + k;
         QueueEntry queueentry1 = list.get(l);
         int i1 = j3 + k * 18;
         int j1 = djtablescreen$box1.x() + 8;
         int k1 = djtablescreen$box1.right() - 8 - 4;
         boolean flag2 = l == l4;
         boolean flag3 = l == i5;
         boolean flag4 = set.contains(l) && !flag3;
         g.fill(j1, i1, k1, i1 + 18 - 1, flag3 ? Theme.withAlpha(-8585392, 28) : (flag2 ? Theme.withAlpha(-16718337, 28) : (k % 2 == 0 ? 251658239 : 117440511)));
         if (flag3 || flag2) {
            g.fill(j1, i1, j1 + 2, i1 + 18 - 1, flag3 ? -8585392 : -16718337);
         }

         if (flag4) {
            int l1 = j1 + 12;
            int i2 = i1 + 9;
            g.fill(l1, i2, l1 + 2, i2 + 2, -7695450);
            g.fill(l1 + 1, i2 + 1, l1 + 3, i2 + 3, -7695450);

            for(int j2 = 0; j2 < 5; ++j2) {
               g.fill(l1 + 2 + j2, i2 + 1 - j2, l1 + 4 + j2, i2 + 3 - j2, -7695450);
            }
         } else {
            String s6 = flag3 ? "\u25b6" : String.valueOf(l + 1);
            g.drawString(this.font, s6, j1 + 20 - this.font.width(s6), i1 + 5, flag3 ? -8585392 : (flag2 ? -16718337 : -7695450), false);
         }

         int l6 = j1 + 26;
         if (CoverArt.enabled()) {
            CoverIcon.draw(g, this.font, l6 - 2, i1 + 1, 15, CoverArt.forEntry(queueentry1), CoverArt.label(queueentry1.source(), queueentry1.id()), sourceColor(queueentry1.source()));
            l6 += 19;
         }

         this.chip(g, l6, i1 + 3, tr(sourceTagKey(queueentry1.source())), sourceColor(queueentry1.source()));
         String s7 = queueentry1.durationMs() > 0L ? Theme.formatTime(queueentry1.durationMs()) : "--:--";
         int k7 = j4 - this.font.width(s7);
         g.drawString(this.font, s7, k7, i1 + 5, -7695450, false);
         int k2 = l6 + l3 + 6;
         g.drawString(this.font, this.font.plainSubstrByWidth(queueentry1.displayName(), k7 - 8 - k2), k2, i1 + 5, !flag3 && !flag2 ? (flag4 ? -7695450 : -1512204) : -1, false);
      }

      scrollBar(g, djtablescreen$box1.right() - 8 - 2, j3, i3 * 18 - 1, this.queueScroll, i3, list.size());
      Optional<SessionRecorder> optional = SessionRecorder.active(this.pos);
      Component component2 = Component.translatable("dj_nightclub.session.recording");
      this.card(g, djtablescreen$box2, component2, -49072);
      if (optional.isPresent()) {
         String s4 = Theme.formatTime(optional.get().seconds() * 1000L);
         int j5 = djtablescreen$box2.right() - 8 - this.font.width(s4);
         g.drawString(this.font, s4, j5, djtablescreen$box2.y() + 7, -49072, false);
         if (System.currentTimeMillis() / 500L % 2L == 0L) {
            g.fill(j5 - 7, djtablescreen$box2.y() + 9, j5 - 3, djtablescreen$box2.y() + 13, -49072);
         }
      }

      String s5 = optional.map((rx) -> {
         return rx.file().getFileName().toString();
      }).orElse(tr("dj_nightclub.session.rec_idle"));
      g.drawString(this.font, this.font.plainSubstrByWidth(s5, djtablescreen$box2.w() - 16), djtablescreen$box2.x() + 8, djtablescreen$box2.bottom() - 8 - 8, optional.isPresent() ? -1512204 : -7695450, false);
      Component component3 = Component.translatable("dj_nightclub.session.playlists");
      this.card(g, djtablescreen$box3, component3, -5226241);
      if (this.editingPlaylist != null) {
         this.renderPlaylistEditor(g, djtablescreen$box3, component3);
      } else {
         if (!this.playlists.isEmpty()) {
            this.cardNote(g, djtablescreen$box3, component3, String.valueOf(this.playlists.size()));
         }

         this.inputFrame(g, this.playlistInput(djtablescreen$box3), this.playlistBox, -5226241);
         int k5 = this.listRows(djtablescreen$box3, 26);
         int l5 = this.listTop(djtablescreen$box3, 26);
         if (this.playlists.isEmpty()) {
            this.centeredLines(g, Component.translatable("dj_nightclub.playlist.none"), djtablescreen$box3.x() + djtablescreen$box3.w() / 2, l5 + Math.max(4, (djtablescreen$box3.bottom() - l5) / 2 - 14), djtablescreen$box3.w() - 32, -7695450);
         }

         int i6 = this.font.width(tr("dj_nightclub.playlist.load")) + 14;

         for(int j6 = 0; j6 < k5 && this.playlistScroll + j6 < this.playlists.size(); ++j6) {
            int k6 = this.playlistScroll + j6;
            int i7 = l5 + j6 * 18;
            int j7 = djtablescreen$box3.x() + 8;
            int l7 = djtablescreen$box3.right() - 8 - 4;
            g.fill(j7, i7, l7, i7 + 18 - 1, j6 % 2 == 0 ? 251658239 : 117440511);
            int i8 = k6 < this.playlistSizes.size() ? this.playlistSizes.get(k6) : 0;
            String s = i8 == 1 ? tr("dj_nightclub.session.tracks_one") : Component.translatable("dj_nightclub.session.tracks", new Object[]{i8}).getString();
            int l2 = l7 - 14 - 2 - i6 - 2 - 14 - 2 - 14 - 8 - this.font.width(s);
            g.drawString(this.font, s, l2, i7 + 5, -7695450, false);
            g.drawString(this.font, this.font.plainSubstrByWidth(this.playlists.get(k6), l2 - 8 - (j7 + 6)), j7 + 6, i7 + 5, -1512204, false);
         }

         scrollBar(g, djtablescreen$box3.right() - 8 - 2, l5, k5 * 18 - 1, this.playlistScroll, k5, this.playlists.size());
      }
   }

   private void renderPlaylistEditor(GuiGraphics g, DJTableScreen.Box pb, Component pTitle) {
      int i = this.editingEntries.size();
      this.cardNote(g, pb, pTitle, "\u203a " + (i == 1 ? tr("dj_nightclub.session.tracks_one") : Component.translatable("dj_nightclub.session.tracks", new Object[]{i}).getString()));
      DJTableScreen.Box djtablescreen$box = this.playlistInput(pb);
      int j = this.font.width(tr("dj_nightclub.playlist.back")) + 14;
      int k = this.font.width(tr("dj_nightclub.playlist.load")) + 14;
      int l = this.font.width(tr("dj_nightclub.playlist.replace")) + 14;
      int i1 = pb.x() + 8 + j + 8;
      int j1 = pb.right() - 8 - k - 4 - l - 8;
      g.drawString(this.font, this.font.plainSubstrByWidth(this.editingPlaylist, j1 - i1), i1, djtablescreen$box.y() + 5, -5226241, false);
      int k1 = this.listRows(pb, 26);
      int l1 = this.listTop(pb, 26);
      if (this.editingEntries.isEmpty()) {
         this.centeredLines(g, Component.translatable("dj_nightclub.playlist.edit_empty"), pb.x() + pb.w() / 2, l1 + Math.max(4, (pb.bottom() - l1) / 2 - 14), pb.w() - 32, -7695450);
      }

      int i2 = 0;

      for(SourceType sourcetype : new SourceType[]{SourceType.LOCAL_FILE, SourceType.URL, SourceType.YOUTUBE}) {
         i2 = Math.max(i2, this.font.width(tr(sourceTagKey(sourcetype))) + 6);
      }

      int l3 = pb.right() - 8 - 4 - 42 - 4 - 8;

      for(int i4 = 0; i4 < k1 && this.playlistScroll + i4 < i; ++i4) {
         int j4 = this.playlistScroll + i4;
         QueueEntry queueentry = this.editingEntries.get(j4);
         int j2 = l1 + i4 * 18;
         int k2 = pb.x() + 8;
         int l2 = pb.right() - 8 - 4;
         g.fill(k2, j2, l2, j2 + 18 - 1, i4 % 2 == 0 ? 251658239 : 117440511);
         String s = String.valueOf(j4 + 1);
         g.drawString(this.font, s, k2 + 18 - this.font.width(s), j2 + 5, -7695450, false);
         int i3 = k2 + 24;
         if (CoverArt.enabled()) {
            CoverIcon.draw(g, this.font, i3 - 2, j2 + 1, 15, CoverArt.forEntry(queueentry), CoverArt.label(queueentry.source(), queueentry.id()), sourceColor(queueentry.source()));
            i3 += 19;
         }

         this.chip(g, i3, j2 + 3, tr(sourceTagKey(queueentry.source())), sourceColor(queueentry.source()));
         String s1 = queueentry.durationMs() > 0L ? Theme.formatTime(queueentry.durationMs()) : "--:--";
         int j3 = l3 - this.font.width(s1);
         g.drawString(this.font, s1, j3, j2 + 5, -7695450, false);
         int k3 = i3 + i2 + 6;
         g.drawString(this.font, this.font.plainSubstrByWidth(queueentry.displayName(), j3 - 8 - k3), k3, j2 + 5, -1512204, false);
      }

      scrollBar(g, pb.right() - 8 - 2, l1, k1 * 18 - 1, this.playlistScroll, k1, i);
   }

   private void openConfirm(Component title, Component text, Runnable yes) {
      this.confirmTitle = title;
      this.confirmText = text;
      this.confirmYes = yes;
      this.confirmButtons.clear();
      DJTableScreen.Box djtablescreen$box = this.confirmBox();
      int i = Math.max(70, Math.max(this.font.width(tr("dj_nightclub.confirm.yes")), this.font.width(tr("gui.cancel"))) + 16);
      this.confirmButtons.add(new NeonButton(djtablescreen$box.right() - 8 - i, djtablescreen$box.bottom() - 8 - 16, i, 16, Component.translatable("dj_nightclub.confirm.yes"), -26082, () -> {
         Runnable runnable = this.confirmYes;
         this.closeConfirm();
         if (runnable != null) {
            runnable.run();
         }

      }));
      this.confirmButtons.add(new NeonButton(djtablescreen$box.right() - 8 - 2 * i - 6, djtablescreen$box.bottom() - 8 - 16, i, 16, Component.translatable("gui.cancel"), -7695450, this::closeConfirm));
   }

   private void closeConfirm() {
      this.confirmTitle = null;
      this.confirmYes = null;
      this.confirmButtons.clear();
   }

   private DJTableScreen.Box confirmBox() {
      int i = this.confirmText == null ? 1 : this.font.split(this.confirmText, 244).size();
      int j = 28 + i * 10 + 8 + 16 + 8;
      return new DJTableScreen.Box(this.left + (this.panelW - 260) / 2, this.top + (this.panelH - j) / 2, 260, j);
   }

   private void renderConfirm(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      if (this.confirmTitle != null) {
         g.pose().pushPose();
         g.pose().translate(0.0F, 0.0F, 400.0F);
         g.fill(this.left, this.top, this.left + this.panelW, this.top + this.panelH, -1341782256);
         DJTableScreen.Box djtablescreen$box = this.confirmBox();
         this.card(g, djtablescreen$box, this.confirmTitle, -26082);
         g.renderOutline(djtablescreen$box.x(), djtablescreen$box.y(), djtablescreen$box.w(), djtablescreen$box.h(), Theme.withAlpha(-26082, 144));
         int i = djtablescreen$box.y() + 22 + 6;

         for(FormattedCharSequence formattedcharsequence : this.font.split(this.confirmText, djtablescreen$box.w() - 16)) {
            g.drawString(this.font, formattedcharsequence, djtablescreen$box.x() + 8, i, -1512204, false);
            i += 10;
         }

         for(NeonButton neonbutton : this.confirmButtons) {
            neonbutton.render(g, mouseX, mouseY, partialTick);
         }

         g.pose().popPose();
      }
   }

   public boolean confirmForTest() {
      if (this.confirmYes == null) {
         return false;
      } else {
         Runnable runnable = this.confirmYes;
         this.closeConfirm();
         runnable.run();
         return true;
      }
   }

   private void openPlaylistPicker(List<QueueEntry> entries) {
      if (!entries.isEmpty()) {
         this.pickerEntries = List.copyOf(entries);
         this.pickerScroll = 0;
         this.buildPicker();
      }
   }

   private void closePicker() {
      this.pickerEntries = null;
      this.pickerButtons.clear();
   }

   private DJTableScreen.Box pickerBox() {
      int i = Math.max(1, Math.min(7, Playlists.names().size()));
      int j = 44 + i * 18 + 6 + 16 + 8;
      return new DJTableScreen.Box(this.left + (this.panelW - 240) / 2, this.top + (this.panelH - j) / 2, 240, j);
   }

   private void buildPicker() {
      this.pickerButtons.clear();
      DJTableScreen.Box djtablescreen$box = this.pickerBox();
      List<String> list = Playlists.names();
      int i = djtablescreen$box.y() + 22 + 6 + 10 + 6;
      this.pickerScroll = Mth.clamp(this.pickerScroll, 0, Math.max(0, list.size() - 7));

      for(int j = 0; j < 7 && this.pickerScroll + j < list.size(); ++j) {
         String s = list.get(this.pickerScroll + j);
         this.pickerButtons.add(new NeonButton(djtablescreen$box.x() + 8, i + j * 18, djtablescreen$box.w() - 16 - 4, 16, Component.literal(s), -5226241, () -> {
            this.addToPlaylist(s);
         }));
      }

      int k = this.font.width(tr("gui.cancel")) + 16;
      this.pickerButtons.add(new NeonButton(djtablescreen$box.right() - 8 - k, djtablescreen$box.bottom() - 8 - 16, k, 16, Component.translatable("gui.cancel"), -7695450, this::closePicker));
   }

   private void addToPlaylist(String name) {
      List<QueueEntry> list = new ArrayList<>(Playlists.load(name));
      int i = list.size();

      for(QueueEntry queueentry : this.pickerEntries) {
         if (list.size() < 200) {
            list.add(queueentry);
         }
      }

      int j = list.size() - i;
      if (j == 0) {
         this.setStatus(Component.translatable("dj_nightclub.playlist.full", new Object[]{name, 200}), -26082);
      } else if (Playlists.save(name, list)) {
         this.setStatus(j == 1 ? Component.translatable("dj_nightclub.playlist.added_one", new Object[]{this.pickerEntries.get(0).displayName(), name}) : Component.translatable("dj_nightclub.playlist.added_many", new Object[]{j, name}), -8585392);
         if (name.equals(this.editingPlaylist)) {
            this.editingEntries = new ArrayList<>(list);
         }
      } else {
         this.setStatus(Component.translatable("dj_nightclub.playlist.save_failed", new Object[]{name}), -49072);
      }

      this.closePicker();
      if (this.tab == DJTableScreen.Tab.SESSION) {
         this.rebuildTab();
      }

   }

   private void renderPicker(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      if (this.pickerEntries != null) {
         g.pose().pushPose();
         g.pose().translate(0.0F, 0.0F, 400.0F);
         g.fill(this.left, this.top, this.left + this.panelW, this.top + this.panelH, -1341782256);
         DJTableScreen.Box djtablescreen$box = this.pickerBox();
         Component component = Component.translatable("dj_nightclub.playlist.picker_title");
         this.card(g, djtablescreen$box, component, -5226241);
         g.renderOutline(djtablescreen$box.x(), djtablescreen$box.y(), djtablescreen$box.w(), djtablescreen$box.h(), Theme.withAlpha(-5226241, 144));
         String s = this.pickerEntries.size() == 1 ? this.pickerEntries.get(0).displayName() : Component.translatable("dj_nightclub.session.tracks", new Object[]{this.pickerEntries.size()}).getString();
         g.drawString(this.font, this.font.plainSubstrByWidth(s, djtablescreen$box.w() - 16), djtablescreen$box.x() + 8, djtablescreen$box.y() + 22 + 6, -1512204, false);
         List<String> list = Playlists.names();
         int i = djtablescreen$box.y() + 22 + 6 + 10 + 6;
         if (list.isEmpty()) {
            this.centeredLines(g, Component.translatable("dj_nightclub.playlist.picker_none"), djtablescreen$box.x() + djtablescreen$box.w() / 2, i + 2, djtablescreen$box.w() - 16, -7695450);
         }

         scrollBar(g, djtablescreen$box.right() - 8 - 2, i, 124, this.pickerScroll, 7, list.size());

         for(NeonButton neonbutton : this.pickerButtons) {
            neonbutton.render(g, mouseX, mouseY, partialTick);
         }

         g.pose().popPose();
      }
   }

   private void queueOp(QueuePacket.Op op, int index, int arg) {
      ModNetwork.sendToServer(QueuePacket.simple(this.pos, op, index, arg));
   }

   private void createPlaylist() {
      String s = Playlists.clean(this.playlistName);
      if (s.isEmpty()) {
         this.setStatus(Component.translatable("dj_nightclub.playlist.no_name"), -26082);
      } else if (Playlists.names().stream().anyMatch((n) -> {
         return n.equalsIgnoreCase(s);
      })) {
         this.setStatus(Component.translatable("dj_nightclub.playlist.exists", new Object[]{s}), -26082);
      } else if (!Playlists.save(s, List.of())) {
         this.setStatus(Component.translatable("dj_nightclub.playlist.save_failed", new Object[]{s}), -49072);
      } else {
         this.setStatus(Component.translatable("dj_nightclub.playlist.created", new Object[]{s}), -8585392);
         this.playlistName = "";
         this.editPlaylist(s);
      }
   }

   private void savePlaylist() {
      String s = Playlists.clean(this.playlistName);
      List<QueueEntry> list = this.tableQueue();
      if (s.isEmpty()) {
         this.setStatus(Component.translatable("dj_nightclub.playlist.no_name"), -26082);
      } else if (list.isEmpty()) {
         this.setStatus(Component.translatable("dj_nightclub.playlist.queue_empty"), -26082);
      } else {
         if (Playlists.save(s, list)) {
            this.setStatus(Component.translatable("dj_nightclub.playlist.saved", new Object[]{s, list.size()}), -8585392);
         } else {
            this.setStatus(Component.translatable("dj_nightclub.playlist.save_failed", new Object[]{s}), -49072);
         }

         this.playlistName = "";
         this.rebuildTab();
      }
   }

   public String replaceQueueForTest(String name) {
      this.loadPlaylist(name, true);
      return this.statusForTest();
   }

   private static boolean youtubeAudioAvailable() {
      return YtDlpAudio.available() || WaterMedia.available();
   }

   private void loadPlaylist(String name, boolean replace) {
      List<QueueEntry> list = Playlists.load(name);
      if (!youtubeAudioAvailable()) {
         list = list.stream().filter((e) -> {
            return e.source() != SourceType.YOUTUBE;
         }).toList();
      }

      if (list.isEmpty()) {
         this.setStatus(Component.translatable("dj_nightclub.playlist.empty", new Object[]{name}), -26082);
      } else if (replace) {
         this.queueOp(QueuePacket.Op.CLEAR, 0, 0);
         this.table().ifPresent((t) -> {
            t.queueClear();
         });
         int i = ClientQueue.add(this.pos, list.size() > 200 ? list.subList(0, 200) : list);
         this.setStatus(Component.translatable("dj_nightclub.playlist.replaced", new Object[]{name, i}), i > 0 ? -8585392 : -26082);
      } else {
         this.queueEntries(list);
      }
   }

   private void deletePlaylist(String name) {
      Playlists.delete(name);
      if (name.equals(this.editingPlaylist)) {
         this.editingPlaylist = null;
      }

      this.setStatus(Component.translatable("dj_nightclub.playlist.deleted", new Object[]{name}), -7695450);
      this.rebuildTab();
   }

   private void toggleRecording() {
      Optional<SessionRecorder> optional = SessionRecorder.active(this.pos);
      if (optional.isPresent()) {
         Optional<Path> optional1 = SessionRecorder.stop(this.pos);
         optional1.ifPresent((p) -> {
            this.setStatus(Component.translatable("dj_nightclub.rec.saved", new Object[]{p.getFileName().toString()}), -8585392);
         });
      } else {
         Optional<Path> optional2 = SessionRecorder.start(this.pos);
         if (optional2.isPresent()) {
            this.setStatus(Component.translatable("dj_nightclub.rec.started", new Object[]{optional2.get().getFileName().toString()}), -49072);
         } else {
            this.setStatus(Component.translatable("dj_nightclub.rec.failed"), -49072);
         }
      }

   }

   private DJTableScreen.Box[] linkLayout() {
      int i = this.left + 8;
      int j = this.contentY + 4;
      int k = this.panelW - 16;
      int l = this.contentH - 8;
      DJTableScreen.Box djtablescreen$box = new DJTableScreen.Box(i, j, k, 98);
      int i1 = 80;
      int j1 = (k - 6) / 2;
      int k1 = djtablescreen$box.bottom() + 6;
      DJTableScreen.Box djtablescreen$box1 = new DJTableScreen.Box(i, k1, j1, i1);
      DJTableScreen.Box djtablescreen$box2 = new DJTableScreen.Box(i + j1 + 6, k1, k - j1 - 6, i1);
      DJTableScreen.Box djtablescreen$box3 = new DJTableScreen.Box(i, k1 + i1 + 6, k, j + l - (k1 + i1 + 6));
      return new DJTableScreen.Box[]{djtablescreen$box, djtablescreen$box3, djtablescreen$box1, djtablescreen$box2};
   }

   private DJTableScreen.Box linkInput(DJTableScreen.Box load) {
      return new DJTableScreen.Box(load.x() + 8, load.y() + 22 + 6, load.w() - 16, 20);
   }

   private void buildLink() {
      DJTableScreen.Box[] adjtablescreen$box = this.linkLayout();
      DJTableScreen.Box djtablescreen$box = adjtablescreen$box[0];
      boolean flag = youtubeAudioAvailable();
      this.urlBox = this.styledBox(this.linkInput(djtablescreen$box), Component.translatable("dj_nightclub.gui.link_url"), Component.translatable("dj_nightclub.gui.link_hint"), 1000);
      this.urlBox.setValue(this.linkText);
      this.urlBox.setResponder((v) -> {
         this.linkText = v;
      });
      int i = flag ? 4 : 5;
      int j = djtablescreen$box.y() + 22 + 32;
      int k = djtablescreen$box.w() - 16;
      int l = (k - 6 * (i - 1)) / i;

      for(int i1 = 0; i1 < 2; ++i1) {
         final int fi1 = i1;
         this.add((new NeonButton(djtablescreen$box.x() + 8 + i1 * (l + 6), j, l, 18, Component.translatable("dj_nightclub.gui.load", new Object[]{i1 == 0 ? "A" : "B"}), Theme.deckAccent(i1), () -> {
            this.loadLink(fi1);
         })).tooltip(Component.translatable("dj_nightclub.gui.link_load.tooltip")));
      }

      int j2 = djtablescreen$box.x() + 8 + 2 * (l + 6);
      this.add((new NeonButton(j2, j, l, 18, Component.translatable("dj_nightclub.gui.link_queue"), -8585392, () -> {
         this.loadLink(2);
      })).tooltip(Component.translatable("dj_nightclub.gui.link_queue.tooltip")));
      int j1 = djtablescreen$box.x() + 8 + 3 * (l + 6);
      this.add((new NeonButton(j1, j, flag ? djtablescreen$box.right() - 8 - j1 : l, 18, Component.translatable("dj_nightclub.gui.link_playlist"), -5226241, () -> {
         this.loadLink(3);
      })).tooltip(Component.translatable("dj_nightclub.gui.link_playlist.tooltip")));
      if (!flag) {
         int k1 = djtablescreen$box.x() + 8 + 4 * (l + 6);
         this.add((new NeonButton(k1, j, djtablescreen$box.right() - 8 - k1, 18, Component.translatable("dj_nightclub.gui.youtube_open"), -54742, () -> {
            Optional<String> optional = YouTubeLinks.extractVideoId(this.urlBox.getValue());
            if (optional.isPresent()) {
               ConfirmLinkScreen.confirmLinkNow(YouTubeLinks.watchUrl(optional.get()), this, true);
            } else {
               this.setStatus(Component.translatable("dj_nightclub.status.youtube_invalid"), -49072);
            }

         })).tooltip(Component.translatable("dj_nightclub.gui.youtube_open.tooltip")));
      }

      for(int k2 = 0; k2 < 2; ++k2) {
         int l1 = k2;
         DJTableScreen.Box djtablescreen$box1 = adjtablescreen$box[2 + k2];
         int i2 = 120;
         this.allowButtons[k2] = this.add(new NeonButton(djtablescreen$box1.right() - 8 - i2, djtablescreen$box1.y() + 22 + 17, i2, 12, () -> {
            return Component.translatable("dj_nightclub.gui.link_allow", new Object[]{this.untrustedHost(l1)});
         }, () -> {
            return -8585392;
         }, () -> {
            String s = this.untrustedHost(l1);
            if (!s.isEmpty()) {
               TrustedHosts.trust(s);
               this.setStatus(Component.translatable("dj_nightclub.chat.url_allowed", new Object[]{s}), -8585392);
            }

         }));
         this.allowButtons[k2].visible = false;
      }

   }

   private String untrustedHost(int d) {
      return this.table().map((t) -> {
         DeckState deckstate = t.deck(d);
         if (deckstate.source() != SourceType.URL) {
            return "";
         } else {
            String s = AudioUrls.host(deckstate.trackId());
            return TrustedHosts.isTrusted(s) ? "" : s;
         }
      }).orElse("");
   }

   private boolean isPlaying(int d) {
      return this.table().map((t) -> {
         return t.deck(d).isPlaying();
      }).orElse(false);
   }

   private void sendDeck(int d, DeckAction action) {
      ModNetwork.sendToServer(DeckActionPacket.simple(this.pos, d, action));
   }

   private boolean previewing(int d) {
      return CueMonitor.isActive(this.pos, d) && !this.isPlaying(d);
   }

   private boolean previewPlaying(int d) {
      return this.previewing(d) && CueMonitor.get(this.pos, d).playing();
   }

   private long localPosition(int d) {
      TableChannel tablechannel = AudioEngine.get().getChannel(this.pos);
      return tablechannel != null ? tablechannel.status(d).positionMs() : 0L;
   }

   private void sendTempo(int d, float tempo) {
      this.tempoDrag[d] = tempo;
      ModNetwork.sendToServer(new DeckActionPacket(this.pos, d, DeckAction.SET_TEMPO, "", "", (long)Math.round(tempo * 10000.0F)));
   }

   private void toggleCue(int d) {
      if (!CueMonitor.isActive(this.pos, d)) {
         CueMonitor.activate(this.pos, d);
         this.setStatus(Component.translatable("dj_nightclub.status.cue_on", new Object[]{d == 0 ? "A" : "B"}), Theme.deckAccent(d));
      } else {
         long i = CueMonitor.deactivate(this.pos, d);
         this.table().ifPresent((t) -> {
            DeckState deckstate = t.deck(d);
            long j = this.minecraft.level.getGameTime();
            if (i >= 0L && !deckstate.isPlaying() && deckstate.isPlayable() && !deckstate.isLive() && Math.abs(i - deckstate.positionMs(j)) > 250L) {
               ModNetwork.sendToServer(new DeckActionPacket(this.pos, d, DeckAction.SEEK, "", "", i));
               this.setStatus(Component.translatable("dj_nightclub.status.cue_parked", new Object[]{Theme.formatTime(i)}), Theme.deckAccent(d));
            } else {
               this.setStatus(Component.translatable("dj_nightclub.status.cue_off"), -7695450);
            }

         });
      }
   }

   private void stopDeck(int d) {
      if (this.previewing(d)) {
         CueMonitor.stop(this.pos, d);
      } else {
         this.sendDeck(d, DeckAction.STOP);
      }

   }

   private void setCrossfader(float x) {
      this.table().ifPresent((t) -> {
         this.setCrossfaderLocal(t, x);
         this.flushNow();
      });
   }

   private void fadeDecks() {
      if (this.automixOn()) {
         this.skipTrack(0, 1);
      } else {
         Component component = AutoMix.fadeToOther(this.pos);
         if (component != null) {
            this.setStatus(component, -26082);
         } else {
            this.setStatus(Component.translatable("dj_nightclub.status.fading"), -8585392);
         }

      }
   }

   private void playPause(int d) {
      if (this.previewing(d) && this.table().map((t) -> {
         return t.deck(d).isPlayable() || t.deck(d).source() == SourceType.YOUTUBE && YtDlpAudio.available();
      }).orElse(false)) {
         CueMonitor.togglePlay(this.pos, d, this.localPosition(d));
      } else {
         this.table().ifPresent((t) -> {
            DeckState deckstate = t.deck(d);
            switch (deckstate.source()) {
               case YOUTUBE:
                  if (youtubeAudioAvailable()) {
                     this.sendDeck(d, deckstate.isPlaying() ? DeckAction.PAUSE : DeckAction.PLAY);
                  } else {
                     ConfirmLinkScreen.confirmLinkNow(YouTubeLinks.watchUrl(deckstate.trackId()), this, true);
                  }
                  break;
               case URL:
               case LOCAL_FILE:
                  this.sendDeck(d, deckstate.isPlaying() ? DeckAction.PAUSE : DeckAction.PLAY);
                  break;
               case NONE:
                  this.setStatus(Component.translatable("dj_nightclub.status.no_track"), -26082);
            }

            boolean flag = t.deck(1 - d).isPlaying() && !AutoMix.failedHere(this.pos, t, 1 - d);
            if (!deckstate.isPlaying() && deckstate.source() != SourceType.NONE && !flag && TableChannel.crossfadeGain(d, t.getCrossfader()) < 0.5F) {
               this.setCrossfader(0.5F);
               this.setStatus(Component.translatable("dj_nightclub.status.crossfader_centered", new Object[]{d == 0 ? "A" : "B"}), -7859);
            }

         });
      }
   }

   private void loadTrack(TrackInfo t) {
      this.loadTrackInto(this.targetDeck, t, false);
   }

   private boolean automixOn() {
      AutoMix.State automix$state = AutoMix.peek(this.pos);
      return automix$state != null && automix$state.enabled;
   }

   private boolean blockedByAutomix() {
      if (!this.automixOn()) {
         return false;
      } else {
         this.setStatus(Component.translatable("dj_nightclub.status.automix_blocks_load"), -26082);
         return true;
      }
   }

   private int deckPlaying(String trackId) {
      return this.table().map((t) -> {
         int i = -1;

         for(int j = 0; j < 2; ++j) {
            DeckState deckstate = t.deck(j);
            if (deckstate.source() == SourceType.LOCAL_FILE && deckstate.trackId().equals(trackId)) {
               if (deckstate.isPlaying()) {
                  return j;
               }

               if (i < 0) {
                  i = j;
               }
            }
         }

         return i;
      }).orElse(-1);
   }

   private boolean askBeforeReplacing(int d, Component newName, Runnable then) {
      Optional<DeckState> optional = this.table().map((t) -> {
         return t.deck(d);
      });
      if (!optional.isEmpty() && optional.get().isPlaying()) {
         this.openConfirm(Component.translatable("dj_nightclub.confirm.replace_title", new Object[]{d == 0 ? "A" : "B"}), Component.translatable("dj_nightclub.confirm.replace", new Object[]{optional.get().displayName(), newName}), then);
         return true;
      } else {
         return false;
      }
   }

   private void loadTrackInto(int d, TrackInfo t, boolean autoplay) {
      if (!this.blockedByAutomix()) {
         if (!t.playable() || !this.askBeforeReplacing(d, Component.literal(t.displayName()), () -> {
            this.doLoadTrackInto(d, t, autoplay);
         })) {
            this.doLoadTrackInto(d, t, autoplay);
         }
      }
   }

   private void doLoadTrackInto(int d, TrackInfo t, boolean autoplay) {
      if (!t.playable()) {
         this.setStatus(Component.translatable("dj_nightclub.status.track_error", new Object[]{Theme.errorText(t.error())}), -49072);
      } else {
         ShareClient.loadLocal(this.pos, d, t, autoplay);
         this.setStatus(Component.translatable("dj_nightclub.status.loaded", new Object[]{t.displayName(), d == 0 ? "A" : "B"}), -8585392);
      }
   }

   private RepeatMode deckRepeat(int d) {
      return this.table().map((t) -> {
         return t.deck(d).repeat();
      }).orElse(RepeatMode.OFF);
   }

   private static String repeatLabel(RepeatMode m) {
      String s;
      switch (m) {
         case OFF:
            s = "REP";
            break;
         case ONE:
            s = "REP 1";
            break;
         default:
            throw new IllegalStateException();
      }

      return s;
   }

   private void cycleRepeat(int d) {
      RepeatMode repeatmode = this.deckRepeat(d).next();
      ModNetwork.sendToServer(new DeckActionPacket(this.pos, d, DeckAction.SET_REPEAT, "", "", (long)repeatmode.ordinal()));
      this.table().ifPresent((t) -> {
         t.deck(d).setRepeat(repeatmode);
      });
      this.setStatus(Component.translatable("dj_nightclub.status.repeat", new Object[]{d == 0 ? "A" : "B", Component.translatable(repeatmode.translationKey())}), -1512204);
   }

   private void toggleAutoNext(int d) {
      boolean flag = !this.table().map((t) -> {
         return t.deck(d).autoNext();
      }).orElse(false);
      ModNetwork.sendToServer(new DeckActionPacket(this.pos, d, DeckAction.SET_AUTONEXT, "", "", flag ? 1L : 0L));
      this.table().ifPresent((t) -> {
         t.deck(d).setAutoNext(flag);
      });
      this.setStatus(Component.translatable(flag ? "dj_nightclub.status.autonext_on" : "dj_nightclub.status.autonext_off", new Object[]{d == 0 ? "A" : "B"}), flag ? -8585392 : -7695450);
   }

   private void queueEntries(List<QueueEntry> entries) {
      if (!entries.isEmpty()) {
         int i = 200 - this.table().map((t) -> {
            return t.queue().size();
         }).orElse(0);
         if (i <= 0) {
            this.setStatus(Component.translatable("dj_nightclub.status.queue_full", new Object[]{200}), -26082);
         } else {
            List<QueueEntry> list = entries.size() > i ? entries.subList(0, i) : entries;
            int j = ClientQueue.add(this.pos, list);
            if (j == 1) {
               this.setStatus(Component.translatable("dj_nightclub.status.queued", new Object[]{list.get(0).displayName()}), -8585392);
            } else {
               this.setStatus(Component.translatable("dj_nightclub.status.queued_many", new Object[]{j}), j > 0 ? -8585392 : -26082);
            }

         }
      }
   }

   private void skipTrack(int d, int dir) {
      AutoMix.State automix$state = AutoMix.peek(this.pos);
      if (dir > 0 && automix$state != null && automix$state.enabled) {
         if (this.table().map((t) -> {
            return t.queueNextEntry().isEmpty();
         }).orElse(true)) {
            this.setStatus(Component.translatable("dj_nightclub.automix.last"), -26082);
         } else {
            AutoMix.skip(this.pos);
            this.setStatus(Component.translatable("dj_nightclub.automix.skipping"), -8585392);
         }

      } else if (dir > 0 && this.table().map((t) -> {
         return t.queueNextEntry().isPresent();
      }).orElse(false)) {
         boolean flag = this.isPlaying(d);
         ModNetwork.sendToServer(new QueuePacket(this.pos, QueuePacket.Op.LOAD_NEXT, 0, d, flag, List.of()));
      } else {
         List<TrackInfo> list = MusicLibrary.get().tracks().stream().filter(TrackInfo::playable).toList();
         if (list.isEmpty()) {
            this.setStatus(Component.translatable("dj_nightclub.status.library_empty"), -26082);
         } else {
            this.table().ifPresent((t) -> {
               DeckState deckstate = t.deck(d);
               int i = -1;

               for(int j = 0; j < list.size(); ++j) {
                  if (list.get(j).id().equals(deckstate.trackId())) {
                     i = j;
                  }
               }

               int k = i < 0 ? (dir > 0 ? 0 : list.size() - 1) : Math.floorMod(i + dir, list.size());
               this.loadTrackInto(d, list.get(k), deckstate.isPlaying());
               if (this.trackList != null) {
                  this.trackList.select(list.get(k).id());
               }

            });
         }
      }
   }

   private void refreshLibrary() {
      this.setStatus(Component.translatable("dj_nightclub.status.scanning"), -7695450);
      MusicLibrary.get().refresh().whenComplete((list, err) -> {
         if (this.minecraft != null) {
            this.minecraft.execute(() -> {
               if (err != null) {
                  this.setStatus(Component.translatable("dj_nightclub.status.scan_error"), -49072);
               } else {
                  long i = list.stream().filter((t) -> {
                     return !t.playable();
                  }).count();
                  this.setStatus(Component.translatable("dj_nightclub.status.scanned", new Object[]{list.size(), i}), i > 0L ? -26082 : -8585392);
               }

            });
         }
      });
   }

   private void loadYouTube(String videoId, int d) {
      this.linkBusy = true;
      this.setStatus(Component.translatable("dj_nightclub.status.link_checking"), -7695450);
      YouTubeMetadata.fetch(videoId).whenComplete((info, err) -> {
         if (this.minecraft != null) {
            this.minecraft.execute(() -> {
               this.linkBusy = false;
               String s = err == null && info != null ? info.title() : "";
               if (d >= 2) {
                  QueueEntry.of(SourceType.YOUTUBE, videoId, "", 0L, s).ifPresent((e) -> {
                     if (d == 2) {
                        this.queueEntries(List.of(e));
                     } else {
                        this.openPlaylistPicker(List.of(e));
                     }

                  });
               } else {
                  ModNetwork.sendToServer(new DeckActionPacket(this.pos, d, DeckAction.LOAD_YOUTUBE, videoId, s, 0L));
                  this.setStatus(Component.translatable("dj_nightclub.status.link_loaded", new Object[]{s.isEmpty() ? videoId : s, d == 0 ? "A" : "B"}), -8585392);
               }
            });
         }
      });
   }

   private void loadLink(int d) {
      if (!this.linkBusy && this.urlBox != null) {
         if (d >= 2 || !this.blockedByAutomix()) {
            if (d >= 2 || !this.askBeforeReplacing(d, Component.literal(this.urlBox.getValue().trim()), () -> {
               this.doLoadLink(d);
            })) {
               this.doLoadLink(d);
            }
         }
      }
   }

   private void loadSpotify(SpotifyLinks.Ref ref, int d) {
      this.linkBusy = true;
      this.setStatus(Component.translatable("dj_nightclub.status.spotify_checking"), -8585392);
      SpotifyResolver.resolve(ref, (done, total) -> {
         if (this.minecraft != null && total > 1) {
            this.minecraft.execute(() -> {
               if (this.linkBusy) {
                  this.setStatus(Component.translatable("dj_nightclub.status.spotify_progress", done, total), -8585392);
               }
            });
         }
      }).whenComplete((res, err) -> {
         if (this.minecraft != null) {
            this.minecraft.execute(() -> {
               this.linkBusy = false;
               if (err != null || res == null || res.tracks().isEmpty()) {
                  Throwable t = err != null && err.getCause() != null ? err.getCause() : err;
                  String msg = t != null && t.getMessage() != null ? t.getMessage() : "error";
                  this.setStatus(Component.translatable("dj_nightclub.status.link_error", msg), -49072);
                  return;
               }

               List<SpotifyResolver.ResolvedTrack> tracks = res.tracks();
               List<QueueEntry> allEntries = new ArrayList<>(tracks.size());
               for(SpotifyResolver.ResolvedTrack rt : tracks) {
                  QueueEntry.of(SourceType.YOUTUBE, rt.videoId(), "", rt.durationMs(), rt.title()).ifPresent(allEntries::add);
               }

               if (allEntries.isEmpty()) {
                  this.setStatus(Component.translatable("dj_nightclub.status.link_error", "sin pistas v\u00e1lidas"), -49072);
                  return;
               }

               if (d == 2) {
                  this.queueEntries(allEntries);
                  this.setStatus(Component.translatable("dj_nightclub.status.spotify_queued", allEntries.size()), -8585392);
               } else if (d == 3) {
                  this.openPlaylistPicker(allEntries);
                  this.setStatus(Component.translatable("dj_nightclub.status.spotify_playlist_ready", allEntries.size()), -8585392);
               } else {
                  SpotifyResolver.ResolvedTrack first = tracks.get(0);
                  ModNetwork.sendToServer(new DeckActionPacket(this.pos, d, DeckAction.LOAD_YOUTUBE, first.videoId(), first.title(), first.durationMs()));
                  if (allEntries.size() > 1) {
                     this.queueEntries(allEntries.subList(1, allEntries.size()));
                     this.setStatus(Component.translatable("dj_nightclub.status.spotify_loaded_multi", first.title(), d == 0 ? "A" : "B", allEntries.size() - 1), -8585392);
                  } else {
                     this.setStatus(Component.translatable("dj_nightclub.status.link_loaded", first.title(), d == 0 ? "A" : "B"), -8585392);
                  }
               }
            });
         }
      });
   }

   private void doLoadLink(int d) {
      if (!this.linkBusy && this.urlBox != null) {
         String s = this.urlBox.getValue().trim();
         if (s.isEmpty()) {
            this.setStatus(Component.translatable("dj_nightclub.status.link_empty"), -26082);
         } else if (SpotifyLinks.isSpotify(s)) {
            Optional<SpotifyLinks.Ref> spRef = SpotifyLinks.parse(s);
            if (spRef.isPresent() && youtubeAudioAvailable()) {
               this.loadSpotify(spRef.get(), d);
            } else {
               this.setStatus(Component.translatable("dj_nightclub.status.link_spotify_watermedia"), -26082);
            }
         } else if (AudioUrls.isYouTube(s)) {
            Optional<String> optional1 = YouTubeLinks.extractVideoId(s);
            if (!optional1.isEmpty() && youtubeAudioAvailable()) {
               this.loadYouTube(optional1.get(), d);
            } else {
               this.setStatus(Component.translatable("dj_nightclub.status.link_youtube"), -26082);
            }
         } else {
            Optional<String> optional = AudioUrls.normalize(s);
            if (optional.isEmpty()) {
               this.setStatus(Component.translatable("dj_nightclub.status.link_invalid"), -49072);
            } else {
               TrustedHosts.trust(AudioUrls.host(optional.get()));
               this.linkBusy = true;
               this.linkPending = optional.get();
               this.setStatus(Component.translatable("dj_nightclub.status.link_checking"), -7695450);
               UrlAudio.prepare(optional.get()).whenComplete((info, err) -> {
                  if (this.minecraft != null) {
                     this.minecraft.execute(() -> {
                        this.linkBusy = false;
                        this.linkPending = "";
                        if (err != null) {
                           Throwable throwable = err.getCause() != null ? err.getCause() : err;
                           this.setStatus(Component.translatable("dj_nightclub.status.link_error", new Object[]{Theme.errorText(String.valueOf((Object)throwable.getMessage()))}), -49072);
                        } else if (d >= 2) {
                           if (info.live()) {
                              this.setStatus(Component.translatable("dj_nightclub.status.queue_live"), -26082);
                           } else {
                              QueueEntry.of(SourceType.URL, info.url(), "", info.durationMs(), info.title()).ifPresent((e) -> {
                                 if (d == 2) {
                                    this.queueEntries(List.of(e));
                                 } else {
                                    this.openPlaylistPicker(List.of(e));
                                 }

                              });
                           }

                        } else {
                           ModNetwork.sendToServer(new DeckActionPacket(this.pos, d, DeckAction.LOAD_URL, info.url(), info.title(), info.live() ? -1L : info.durationMs()));
                           this.setStatus(Component.translatable(info.live() ? "dj_nightclub.status.link_loaded_live" : "dj_nightclub.status.link_loaded", new Object[]{info.title(), d == 0 ? "A" : "B"}), -8585392);
                        }
                     });
                  }
               });
            }
         }
      }
   }

   private void flushNow() {
      this.lastSent = 0L;
      this.flush();
   }

   private void flush() {
      long i = System.currentTimeMillis();
      if (i - this.lastSent >= 80L) {
         Optional<DJTableBlockEntity> optional = this.table();
         if (!optional.isEmpty()) {
            DJTableBlockEntity djtableblockentity = optional.get();
            boolean flag = false;
            if (this.mixerDirty) {
               ModNetwork.sendToServer(new MixerPacket(this.pos, or(this.pendingVolume[0], djtableblockentity.deck(0).volume()), or(this.pendingVolume[1], djtableblockentity.deck(1).volume()), or(this.pendingCrossfader, djtableblockentity.getCrossfader()), or(this.pendingMaster, djtableblockentity.getMaster())));
               this.pendingVolume[0] = this.pendingVolume[1] = this.pendingCrossfader = this.pendingMaster = Float.NaN;
               this.mixerDirty = false;
               flag = true;
            }

            for(int j = 0; j < 2; ++j) {
               if (this.channelDirty[j]) {
                  ModNetwork.sendToServer(new ChannelPacket(this.pos, j, this.pendingChannel[j] != null ? this.pendingChannel[j] : djtableblockentity.deck(j).channel()));
                  this.pendingChannel[j] = null;
                  this.channelDirty[j] = false;
                  flag = true;
               }
            }

            if (flag) {
               this.lastSent = i;
            }

         }
      }
   }

   private void setStatus(Component c, int color) {
      this.status = c;
      this.statusColor = color;
      this.statusUntil = System.currentTimeMillis() + 6000L;
   }

   public void tick() {
      if (this.minecraft != null && this.minecraft.player != null && !this.table().isEmpty() && !ClientScreens.lockedOut(this.pos) && !(this.minecraft.player.distanceToSqr(this.pos.getCenter()) > DJNightclubConfig.interactDistanceSq())) {
         this.flush();
         if (this.scratchDeck >= 0 && !this.flinging) {
            ScratchClient.local(this.pos, this.scratchDeck, (long)this.scratchPosMs, !this.previewing(this.scratchDeck));
         }

         for(int i = 0; i < 2; ++i) {
            if (this.nudgeUntil[i] > 0L && System.currentTimeMillis() > this.nudgeUntil[i]) {
               this.nudgeUntil[i] = 0L;
               this.sendTempo(i, this.nudgeBase[i]);
            }
         }

         for(int k = 0; k < 2; ++k) {
            if (this.allowButtons[k] != null) {
               this.allowButtons[k].visible = !this.untrustedHost(k).isEmpty();
            }
         }

         if (this.cancelMoveButton != null) {
            this.cancelMoveButton.visible = this.moving != null;
         }

         this.sendBeatGrids();
         if (this.tab == DJTableScreen.Tab.SESSION && this.builtQueueSignature != this.queueSignature()) {
            this.rebuildTab();
         }

         TableChannel tablechannel = AudioEngine.get().getChannel(this.pos);
         this.wavePos = (this.wavePos + 1) % 96;

         for(int j = 0; j < 2; ++j) {
            this.wave[j][this.wavePos] = tablechannel != null ? tablechannel.status(j).peak() : 0.0F;
         }

      } else {
         this.onClose();
      }
   }

   public void removed() {
      this.releaseAllPads();
      this.endScratch();
      this.flushNow();
   }

   protected boolean mouseClickedScaled(double mx, double my, int button) {
      if (Dropdown.clickOpen(mx, my, this.height)) {
         return true;
      } else if (this.confirmTitle != null) {
         for(NeonButton neonbutton1 : List.copyOf(this.confirmButtons)) {
            if (neonbutton1.mouseClicked(mx, my, button)) {
               return true;
            }
         }

         if (!inside(this.confirmBox(), mx, my)) {
            this.closeConfirm();
         }

         return true;
      } else if (this.pickerEntries != null) {
         for(NeonButton neonbutton : List.copyOf(this.pickerButtons)) {
            if (neonbutton.mouseClicked(mx, my, button)) {
               return true;
            }
         }

         if (!inside(this.pickerBox(), mx, my)) {
            this.closePicker();
         }

         return true;
      } else {
         if (this.tab == DJTableScreen.Tab.MIX && button == 0) {
            for(int i = 0; i < 2; ++i) {
               double d0 = mx - (double)this.vinylCX[i];
               double d1 = my - (double)this.vinylCY[i];
               if (d0 * d0 + d1 * d1 <= (double)(this.vinylSize[i] * this.vinylSize[i]) / 4.0D && this.startScratch(i, mx, my)) {
                  return true;
               }

               int[] aint = this.waveBounds(i);
               if (mx >= (double)aint[0] && mx < (double)(aint[0] + aint[2]) && my >= (double)aint[1] && my < (double)(aint[1] + aint[3])) {
                  int j = i;
                  long k = this.table().map((t) -> {
                     return (t.deck(j).isPlayable() || t.deck(j).source() == SourceType.YOUTUBE) && !t.deck(j).isLive() ? this.deckLength(t, j) : 0L;
                  }).orElse(0L);
                  if (k > 0L) {
                     this.waveDragDeck = i;
                     this.waveDragMs = this.waveMs(i, mx, k);
                  }

                  return true;
               }
            }
         }

         return super.mouseClickedScaled(mx, my, button);
      }
   }

   protected boolean mouseDraggedScaled(double mx, double my, int button, double dragX, double dragY) {
      if (this.scratchDeck >= 0) {
         int l = this.scratchDeck;
         double d0 = Math.atan2(my - (double)this.vinylCY[l], mx - (double)this.vinylCX[l]);
         double d1 = Mth.wrapDegrees(Math.toDegrees(d0 - this.scratchAngle));
         this.scratchAngle = d0;
         long j = this.table().map((t) -> {
            return this.deckLength(t, l);
         }).orElse(0L);
         double d2 = this.scratchPosMs;
         this.scratchPosMs = Mth.clamp(this.scratchPosMs + d1 / 360.0D * 1800.0D, 0.0D, (double)Math.max(0L, j));
         long k = System.nanoTime();
         double d3 = (double)(k - this.lastDragNanos) / 1000000.0D;
         if (this.lastDragNanos != 0L && d3 > 0.5D) {
            double d4 = (this.scratchPosMs - d2) / d3;
            this.scratchVel = d3 > 100.0D ? d4 : this.scratchVel + (d4 - this.scratchVel) * Math.min(1.0D, d3 / 40.0D);
         }

         this.lastDragNanos = k;
         ScratchClient.local(this.pos, l, (long)this.scratchPosMs, !this.previewing(l));
         return true;
      } else if (this.waveDragDeck >= 0) {
         int i = this.waveDragDeck;
         this.table().ifPresent((t) -> {
            this.waveDragMs = this.waveMs(i, mx, this.deckLength(t, i));
         });
         return true;
      } else {
         return super.mouseDraggedScaled(mx, my, button, dragX, dragY);
      }
   }

   protected boolean mouseReleasedScaled(double mx, double my, int button) {
      if (this.scratchDeck >= 0 && !this.flinging) {
         boolean flag = System.nanoTime() - this.lastDragNanos < 80000000L;
         if (flag && Math.abs(this.scratchVel - this.restSpeed(this.scratchDeck)) > 0.25D) {
            this.flinging = true;
            this.lastFlingNanos = System.nanoTime();
         } else {
            this.endScratch();
         }

         return true;
      } else if (this.waveDragDeck >= 0) {
         int i = this.waveDragDeck;
         this.waveDragDeck = -1;
         this.seekDeck(i, this.waveDragMs);
         return true;
      } else if (this.trackList != null && this.trackList.isDragging()) {
         this.trackList.finishDrag(mx, my);
         this.setDragging(false);
         return true;
      } else {
         return super.mouseReleasedScaled(mx, my, button);
      }
   }

   private double restSpeed(int d) {
      boolean flag = this.isPlaying(d) || this.previewPlaying(d);
      return flag ? this.table().map((t) -> {
         return (double)t.deck(d).tempo();
      }).orElse(1.0D) : 0.0D;
   }

   private void endScratch() {
      int i = this.scratchDeck;
      if (i >= 0) {
         this.scratchDeck = -1;
         this.flinging = false;
         this.scratchVel = 0.0D;
         this.lastDragNanos = 0L;
         boolean flag = this.previewing(i);
         ScratchClient.localEnd(this.pos, i, (long)this.scratchPosMs, !flag);
         this.seekDeck(i, (long)this.scratchPosMs);
      }
   }

   private void updateFling() {
      if (this.flinging && this.scratchDeck >= 0) {
         int i = this.scratchDeck;
         long j = System.nanoTime();
         double d0 = Math.min(0.1D, (double)(j - this.lastFlingNanos) / 1.0E9D);
         this.lastFlingNanos = j;
         double d1 = this.restSpeed(i);
         this.scratchVel += (d1 - this.scratchVel) * (1.0D - Math.exp(-d0 / 0.6D));
         long k = this.table().map((t) -> {
            return this.deckLength(t, i);
         }).orElse(0L);
         this.scratchPosMs = Mth.clamp(this.scratchPosMs + this.scratchVel * d0 * 1000.0D, 0.0D, (double)Math.max(0L, k));
         ScratchClient.local(this.pos, i, (long)this.scratchPosMs, !this.previewing(i));
         boolean flag = this.scratchPosMs <= 0.0D || this.scratchPosMs >= (double)k;
         if (Math.abs(this.scratchVel - d1) < 0.03D || flag) {
            this.endScratch();
         }

      }
   }

   private boolean startScratch(int d, double mx, double my) {
      if (this.flinging && this.scratchDeck == d) {
         this.flinging = false;
         this.scratchAngle = Math.atan2(my - (double)this.vinylCY[d], mx - (double)this.vinylCX[d]);
         this.lastDragNanos = 0L;
         this.scratchVel = 0.0D;
         return true;
      } else {
         if (this.flinging) {
            this.endScratch();
         }

         Optional<DJTableBlockEntity> optional = this.table();
         TableChannel tablechannel = AudioEngine.get().getChannel(this.pos);
         if (!optional.isEmpty() && tablechannel != null) {
            DeckState deckstate = optional.get().deck(d);
            TableChannel.DeckStatus tablechannel$deckstatus = tablechannel.status(d);
            if ((deckstate.isPlayable() || deckstate.source() == SourceType.YOUTUBE && YtDlpAudio.available()) && !deckstate.isLive() && tablechannel$deckstatus.loaded()) {
               this.scratchDeck = d;
               this.scratchAngle = Math.atan2(my - (double)this.vinylCY[d], mx - (double)this.vinylCX[d]);
               this.scratchPosMs = tablechannel$deckstatus.playing() ? (double)tablechannel$deckstatus.positionMs() : (this.previewing(d) ? (double)CueMonitor.get(this.pos, d).positionMs() : (double)deckstate.positionMs(this.minecraft.level.getGameTime()));
               ScratchClient.local(this.pos, d, (long)this.scratchPosMs, !this.previewing(d));
               return true;
            } else {
               return false;
            }
         } else {
            return false;
         }
      }
   }

   private void seekDeck(int d, long ms) {
      if (this.previewing(d)) {
         CueMonitor.seek(this.pos, d, ms);
      } else {
         ModNetwork.sendToServer(new DeckActionPacket(this.pos, d, DeckAction.SEEK, "", "", ms));
      }

   }

   private int[] waveBounds(int d) {
      int i = (this.panelW - 8 - 4) / 2;
      return new int[]{this.left + 4 + d * (i + 4), this.waveTop, i, Math.max(10, this.waveH - 2)};
   }

   private long waveMs(int d, double mx, long len) {
      int[] aint = this.waveBounds(d);
      return (long)(Mth.clamp((mx - (double)aint[0]) / (double)aint[2], 0.0D, 1.0D) * (double)len);
   }

   public boolean keyPressed(int key, int scan, int mods) {
      if (key == 256 && Dropdown.close()) {
         return true;
      } else if (this.confirmTitle != null && key == 256) {
         this.closeConfirm();
         return true;
      } else if (this.pickerEntries != null && key == 256) {
         this.closePicker();
         return true;
      } else {
         if (this.prompt != DJTableScreen.Prompt.NONE && this.promptBox != null) {
            if (key == 256) {
               this.closePrompt();
               return true;
            }

            if (key == 257 || key == 335) {
               this.confirmPrompt();
               return true;
            }

            if (this.promptBox.isFocused()) {
               return this.promptBox.keyPressed(key, scan, mods) || super.keyPressed(key, scan, mods);
            }
         }

         if (key == 261 && (this.tab == DJTableScreen.Tab.LIBRARY || this.tab == DJTableScreen.Tab.PADS) && this.trackList != null && this.trackList.isFocused()) {
            this.pressDelete();
            return true;
         } else if (this.tab == DJTableScreen.Tab.MIX && key >= 49 && key <= 56 && !(this.getFocused() instanceof EditBox)) {
            int i = key - 49;
            if (this.heldKeys.add(i)) {
               this.pressPad(i);
            }

            return true;
         } else if (this.moving != null && key == 256) {
            this.moving = null;
            this.setStatus(Component.translatable("dj_nightclub.status.move_cancelled"), -7695450);
            return true;
         } else if (this.searchBox != null && this.searchBox.isFocused() && key != 256) {
            if (key != 257 && key != 335 && key != 264) {
               return this.searchBox.keyPressed(key, scan, mods) || super.keyPressed(key, scan, mods);
            } else {
               this.searchBox.setFocused(false);
               this.trackList.setFocused(true);
               this.setFocused(this.trackList);
               return true;
            }
         } else if (this.urlBox != null && this.urlBox.isFocused() && key != 256) {
            return this.urlBox.keyPressed(key, scan, mods) || super.keyPressed(key, scan, mods);
         } else {
            return super.keyPressed(key, scan, mods);
         }
      }
   }

   private long deckLength(DJTableBlockEntity t, int d) {
      long i = t.deck(d).durationMs();
      if (i <= 0L) {
         TableChannel tablechannel = AudioEngine.get().getChannel(this.pos);
         if (tablechannel != null) {
            i = tablechannel.status(d).lengthMs();
         }
      }

      return i;
   }

   protected void renderScaled(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      this.updateFling();
      this.renderBackground(g);
      Theme.panel(g, this.left, this.top, this.panelW, this.panelH);
      String s = tr("dj_nightclub.brand");
      g.drawString(this.font, s, this.left + 6, this.top + 5, -16718337, false);
      g.drawString(this.font, "\u00b7 " + this.title.getString(), this.left + 6 + this.font.width(s + " "), this.top + 5, -1512204, false);
      this.renderStatusLine(g);
      this.renderAutoMixBanner(g);
      Theme.glowLine(g, this.left + 1, this.top + 30, this.left + this.panelW - 1, -55096);
      Optional<DJTableBlockEntity> optional = this.table();
      if (optional.isPresent()) {
         DJTableBlockEntity djtableblockentity = optional.get();
         TableChannel tablechannel = AudioEngine.get().getChannel(this.pos);
         switch (this.tab.ordinal()) {
            case 0:
               for(int i = 0; i < 2; ++i) {
                  this.renderDeck(g, djtableblockentity, tablechannel, i, partialTick);
               }

               this.renderMixerBackground(g, djtableblockentity, tablechannel);
               break;
            case 1:
               this.renderLibraryInfo(g);
               break;
            case 2:
               this.renderPadsInfo(g, djtableblockentity);
               break;
            case 3:
               this.renderLinkInfo(g, djtableblockentity);
               break;
            case 4:
               this.renderSessionInfo(g);
         }
      }

      for(Renderable renderable : this.renderables) {
         renderable.render(g, mouseX, mouseY, partialTick);
      }

      this.renderPicker(g, mouseX, mouseY, partialTick);
      this.renderConfirm(g, mouseX, mouseY, partialTick);
      Dropdown.renderOpen(g, mouseX, mouseY, this.height);
   }

   private static void drawRoundCover(GuiGraphics g, ResourceLocation tex, int r) {
      int i = 2 * r;

      for(int j = -r - 1; j <= r; ++j) {
         double d0 = (double)j + 0.5D;
         int k = (int)Math.round(Math.sqrt(Math.max(0.0D, (double)((r + 1) * (r + 1)) - d0 * d0)));
         g.fill(-k, j, k, j + 1, -15987694);
      }

      for(int l = -r; l < r; ++l) {
         double d1 = (double)l + 0.5D;
         int i1 = (int)Math.round(Math.sqrt(Math.max(0.0D, (double)(r * r) - d1 * d1)));
         if (i1 > 0) {
            g.blit(tex, -i1, l, 2 * i1, 1, (float)(r - i1), (float)(l + r), 2 * i1, 1, i, i);
         }
      }

      g.fill(-1, -1, 1, 1, -15987694);
   }

   private void renderPadsInfo(GuiGraphics g, DJTableBlockEntity t) {
      int i = this.contentY;
      g.drawString(this.font, Component.translatable("dj_nightclub.gui.pads_title"), this.padsX, i + 2, -55096, false);
      int j = Math.max(16, Math.min(22, (this.contentH - 30) / 8));

      for(int k = 0; k < 8; ++k) {
         int l = i + 14 + k * j;
         g.drawString(this.font, String.valueOf(k + 1), this.padsX + 3, l + (j - 3 - 8) / 2, PAD_COLORS[k], false);
         SamplerPad.Slot samplerpad$slot = t.pad(k);
         if (!samplerpad$slot.isEmpty() && !SamplerSounds.isReady(samplerpad$slot.hash())) {
            g.drawString(this.font, "\u2026", this.padsX + this.padsW - 57 - 8, l + (j - 3 - 8) / 2, -7695450, false);
         }
      }

      int i1 = i + 14 + 8 * j + 2;

      for(FormattedCharSequence formattedcharsequence : this.font.split(Component.translatable("dj_nightclub.gui.pads_help"), this.padsW)) {
         if (i1 > this.contentY + this.contentH - 22) {
            break;
         }

         g.drawString(this.font, formattedcharsequence, this.padsX, i1, -7695450, false);
         i1 += 10;
      }

   }

   private void renderAutoMixBanner(GuiGraphics g) {
      AutoMix.State automix$state = AutoMix.peek(this.pos);
      if (automix$state != null && automix$state.enabled) {
         int i = this.left + 4 + DJTableScreen.Tab.values().length * 68 + 4;
         int j = this.left + this.panelW - 4 - (this.tab == DJTableScreen.Tab.LIBRARY ? 124 : 0);
         if (j - i >= 40) {
            int k = this.top + 16;
            boolean flag = System.currentTimeMillis() / 600L % 2L == 0L;
            g.fill(i, k, j, k + 13, Theme.withAlpha(-8585392, 48));
            g.renderOutline(i, k, j - i, 13, -8585392);
            g.fill(i + 4, k + 5, i + 7, k + 8, flag ? -8585392 : Theme.withAlpha(-8585392, 96));
            int l = this.table().map((t) -> {
               return t.queue().size();
            }).orElse(0);
            String s = Component.translatable("dj_nightclub.automix.banner", new Object[]{l}).getString() + "  " + automix$state.status.getString().replaceFirst("^Automix[^:]*:\\s*", "");
            g.drawString(this.font, this.font.plainSubstrByWidth(s, j - i - 14), i + 10, k + 3, -1, false);
         }
      }
   }

   private void renderStatusLine(GuiGraphics g) {
      Component component;
      int i;
      if (System.currentTimeMillis() < this.statusUntil) {
         component = this.status;
         i = this.statusColor;
      } else if (!AudioEngine.get().deviceError().isEmpty()) {
         component = Component.translatable("dj_nightclub.status.no_device");
         i = -49072;
      } else if (MusicLibrary.get().isScanning()) {
         component = Component.translatable("dj_nightclub.status.scanning");
         i = -7695450;
      } else {
         component = Component.translatable("dj_nightclub.status.library_count", new Object[]{MusicLibrary.get().tracks().size()});
         i = -7695450;
      }

      String s = this.font.plainSubstrByWidth(component.getString(), this.panelW / 2);
      g.drawString(this.font, s, this.left + this.panelW - 18 - 74 - 6 - 28 - this.font.width(s), this.top + 5, i, false);
   }

   private void renderDeck(GuiGraphics g, DJTableBlockEntity t, TableChannel ch, int d, float partialTick) {
      int i = this.deckX[d];
      int j = this.contentY;
      int k = this.deckW;
      int l = this.upperBottom - this.contentY;
      int i1 = Theme.deckAccent(d);
      Theme.inset(g, i, j, k, l);
      g.fill(d == 0 ? i : i + k - 2, j, d == 0 ? i + 2 : i + k, j + l, i1);
      DeckState deckstate = t.deck(d);
      if (d == 0) {
         this.updateReferenceKey(t);
      }

      g.drawString(this.font, Component.translatable("dj_nightclub.gui.deck", new Object[]{d == 0 ? "A" : "B"}), i + 6, j + 4, i1, false);
      String s;
      int j1;
      switch (deckstate.source()) {
         case YOUTUBE:
            s = tr("dj_nightclub.source.youtube");
            j1 = -54742;
            break;
         case URL:
            s = tr(deckstate.isLive() ? "dj_nightclub.source.live" : "dj_nightclub.source.url");
            j1 = -26082;
            break;
         case LOCAL_FILE:
            s = tr("dj_nightclub.source.local");
            j1 = -8585392;
            break;
         default:
            s = tr("dj_nightclub.source.none");
            j1 = -7695450;
      }

      int k1 = this.font.width(s) + 6;
      g.fill(i + k - k1 - 5, j + 3, i + k - 5, j + 13, Theme.withAlpha(j1, 64));
      g.renderOutline(i + k - k1 - 5, j + 3, k1, 10, j1);
      g.drawString(this.font, s, i + k - k1 - 2, j + 4, j1, false);
      String s1 = this.deckMeta(d, deckstate);
      if (!s1.isEmpty()) {
         int l1 = i + k - k1 - 9 - this.font.width(s1);
         int i2 = deckKey(deckstate);
         int j2 = deckKey(t.deck(1 - d));
         boolean flag = MusicKey.compatible(i2, j2);
         g.drawString(this.font, s1, l1, j + 4, flag ? -8585392 : -7695450, false);
      }

      String s3 = deckstate.hasTrack() ? deckstate.displayName() : tr("dj_nightclub.gui.no_track");
      g.drawString(this.font, this.font.plainSubstrByWidth(s3, k - 12), i + 6, j + 19, deckstate.hasTrack() ? -1512204 : -7695450, false);
      long l3 = this.deckLength(t, d);
      long i4 = this.displayPosition(t, ch, d, partialTick);
      int k2 = this.vinylSize[d];
      float f = (float)((double)i4 / 1800.0D * 360.0D % 360.0D);
      g.pose().pushPose();
      g.pose().translate((float)this.vinylCX[d], (float)this.vinylCY[d], 0.0F);
      if (deckstate.hasTrack()) {
         g.pose().mulPose(Axis.ZP.rotationDegrees(f));
      }

      g.blit(VINYL, -k2 / 2, -k2 / 2, k2, k2, 0.0F, 0.0F, 64, 64, 64, 64);
      Optional<ResourceLocation> optional = deckstate.hasTrack() ? CoverArt.forDeck(deckstate) : Optional.empty();
      if (optional.isPresent()) {
         drawRoundCover(g, (ResourceLocation)optional.get(), Math.max(5, Math.round((float)k2 * 15.0F / 64.0F)));
      }

      g.pose().popPose();
      if (this.scratchDeck == d) {
         int l2 = k2 / 2;

         for(int i3 = 0; i3 < 64; ++i3) {
            double d0 = (double)i3 * Math.PI * 2.0D / 64.0D;
            int j3 = (int)Math.round((double)this.vinylCX[d] + Math.cos(d0) * (double)(l2 + 1));
            int k3 = (int)Math.round((double)this.vinylCY[d] + Math.sin(d0) * (double)(l2 + 1));
            g.fill(j3, k3, j3 + 1, k3 + 1, i1);
         }
      }

      int[] aint = this.waveBounds(d);
      int j4 = aint[0];
      int k4 = aint[2];
      Theme.inset(g, j4 - 2, this.bottomTop - 3, k4 + 4, this.contentY + this.contentH - this.bottomTop + 3);
      g.fill(d == 0 ? j4 - 2 : j4 + k4, this.bottomTop - 3, d == 0 ? j4 : j4 + k4 + 2, this.contentY + this.contentH, i1);
      if (deckstate.isPlayable() || deckstate.source() == SourceType.YOUTUBE && l3 > 0L) {
         g.drawString(this.font, Theme.formatTime(i4), j4 + 2, this.bottomTop, i1, false);
         String s2 = deckstate.isLive() ? tr("dj_nightclub.deck.live") : "-" + Theme.formatTime(Math.max(0L, l3 - i4));
         g.drawString(this.font, s2, j4 + k4 - 2 - this.font.width(s2), this.bottomTop, deckstate.isLive() ? -49072 : -7695450, false);
      }

      TableChannel.DeckStatus tablechannel$deckstatus = ch != null ? ch.status(d) : null;
      Component component = this.deckInfo(d, deckstate, tablechannel$deckstatus);
      if (component != null) {
         g.drawString(this.font, this.font.plainSubstrByWidth(component.getString(), k4 - 4), j4 + 2, this.bottomTop + 10, this.infoColor(d, deckstate, tablechannel$deckstatus), false);
      }

      this.renderTimeline(g, deckstate, d, l3, i4, i1);
   }

   private static int deckKey(DeckState s) {
      return s.source() != SourceType.LOCAL_FILE ? -1 : MusicLibrary.get().find(s.trackId()).map(TrackBpm::key).orElse(-1);
   }

   private String deckMeta(int d, DeckState s) {
      if (!s.hasTrack()) {
         return "";
      } else {
         StringBuilder stringbuilder = new StringBuilder();
         this.beat(d).ifPresent((b) -> {
            stringbuilder.append(String.format(Locale.ROOT, "%.0f", b.bpm() * s.tempo()));
         });
         String camelot = MusicKey.camelot(deckKey(s));
         if (!camelot.isEmpty()) {
            stringbuilder.append(stringbuilder.length() > 0 ? " \u00b7 " : "").append(camelot);
         }

         return stringbuilder.toString();
      }
   }

   private void updateReferenceKey(DJTableBlockEntity t) {
      DeckState deckstate = t.deck(0);
      DeckState deckstate1 = t.deck(1);
      float f = t.getCrossfader();
      DeckState deckstate2 = !deckstate.isPlaying() || !(f <= 0.5F) && deckstate1.isPlaying() ? (deckstate1.isPlaying() ? deckstate1 : (deckstate.hasTrack() ? deckstate : deckstate1)) : deckstate;
      TrackListWidget.referenceKey = deckKey(deckstate2);
   }

   public void midi(MidiMapping.Binding b, MidiMapping.Message m) {
      MidiAction midiaction = b.action();
      int i = Math.max(0, b.deck());
      float f = MidiMapping.absolute(b, m.value());
      boolean flag = m.pressed();
      switch (midiaction.kind) {
         case BUTTON:
            if (!flag) {
               return;
            }
         default:
            switch (midiaction) {
               case PLAY:
                  this.playPause(i);
                  break;
               case STOP:
                  this.stopDeck(i);
                  break;
               case CUE_MONITOR:
                  this.toggleCue(i);
                  break;
               case SYNC:
                  this.syncDeck(i);
                  break;
               case LOAD:
                  TrackInfo trackinfo = this.trackList != null ? this.trackList.selected() : null;
                  if (trackinfo != null && trackinfo.playable()) {
                     this.loadTrackInto(i, trackinfo, false);
                  }
                  break;
               case PREV:
                  this.skipTrack(i, -1);
                  break;
               case NEXT:
                  this.skipTrack(i, 1);
                  break;
               case HOTCUE_1:
               case HOTCUE_2:
               case HOTCUE_3:
               case HOTCUE_4:
               case HOTCUE_5:
               case HOTCUE_6:
               case HOTCUE_7:
               case HOTCUE_8:
                  this.pressCue(i, midiaction.index());
                  break;
               case HOTCUE_CLEAR_1:
               case HOTCUE_CLEAR_2:
               case HOTCUE_CLEAR_3:
               case HOTCUE_CLEAR_4:
               case HOTCUE_CLEAR_5:
               case HOTCUE_CLEAR_6:
               case HOTCUE_CLEAR_7:
               case HOTCUE_CLEAR_8:
                  if (this.cueSet(i, midiaction.index())) {
                     ModNetwork.sendToServer(new DeckActionPacket(this.pos, i, DeckAction.CUE_CLEAR, "", "", (long)midiaction.index()));
                  }
                  break;
               case LOOP_1:
               case LOOP_2:
               case LOOP_4:
               case LOOP_8:
                  this.toggleLoop(i, (double)midiaction.loopBeats());
                  break;
               case LOOP_EXIT:
                  double curLoop = this.loopBeats(i);
                  if (curLoop > 0.0D) {
                     this.toggleLoop(i, curLoop);
                  }
                  break;
               case VOLUME:
                  this.table().ifPresent((tx) -> {
                     this.setVolumeLocal(tx, i, f);
                  });
                  break;
               case TEMPO:
                  this.sendTempo(i, 0.75F + f * 0.5F);
                  break;
               case TEMPO_RESET:
                  this.sendTempo(i, 1.0F);
                  break;
               case GAIN:
                  this.updateChannel(i, (c) -> {
                     return c.withGain(f);
                  }, false);
                  break;
               case HIGH:
                  this.updateChannel(i, (c) -> {
                     return c.withHigh(f);
                  }, false);
                  break;
               case MID:
                  this.updateChannel(i, (c) -> {
                     return c.withMid(f);
                  }, false);
                  break;
               case LOW:
                  this.updateChannel(i, (c) -> {
                     return c.withLow(f);
                  }, false);
                  break;
               case FILTER:
                  this.updateChannel(i, (c) -> {
                     return c.withFilter(f);
                  }, false);
                  break;
               case FX_MIX:
                  this.updateChannel(i, (c) -> {
                     return c.withFxMix(f);
                  }, false);
                  break;
               case FX_PARAM:
                  this.updateChannel(i, (c) -> {
                     return c.withFxParam(f);
                  }, false);
                  break;
               case FX_NEXT:
                  this.updateChannel(i, (c) -> {
                     DeckFx[] vals = DeckFx.values();
                     return c.withFx(vals[(c.fx().ordinal() + 1) % vals.length]);
                  }, true);
                  break;
               case FX_PREV:
                  this.updateChannel(i, (c) -> {
                     DeckFx[] vals = DeckFx.values();
                     return c.withFx(vals[(c.fx().ordinal() + vals.length - 1) % vals.length]);
                  }, true);
                  break;
               case AUTO_NEXT:
                  this.toggleAutoNext(i);
                  break;
               case JOG:
                  this.jog(i, MidiMapping.relative(b, m.value()));
                  break;
               case JOG_TOUCH:
                  boolean touch = b.invert() ? !flag : flag;
                  this.jogTouched[i] = touch;
                  if (touch) {
                     if (this.scratchDeck != i) {
                        this.startScratchMidi(i);
                     }
                  } else if (this.scratchDeck == i) {
                     this.endScratch();
                  }
                  break;
               case CROSSFADER:
                  this.setCrossfader(f);
                  break;
               case MASTER:
                  this.table().ifPresent((tx) -> {
                     this.setMasterLocal(tx, f);
                  });
                  break;
               case FADE:
                  this.fadeDecks();
                  break;
               case BROWSE:
                  if (this.tab != DJTableScreen.Tab.LIBRARY) {
                     this.switchTab(DJTableScreen.Tab.LIBRARY);
                  }

                  if (this.trackList != null) {
                     this.trackList.moveSelection(MidiMapping.relative(b, m.value()));
                  }
                  break;
               case BROWSE_PRESS:
                  if (this.tab != DJTableScreen.Tab.LIBRARY) {
                     this.switchTab(DJTableScreen.Tab.LIBRARY);
                  } else if (this.trackList != null) {
                     this.trackList.activateSelected();
                  }
                  break;
               case PAD_1:
               case PAD_2:
               case PAD_3:
               case PAD_4:
               case PAD_5:
               case PAD_6:
               case PAD_7:
               case PAD_8:
                  if (b.toggle()) {
                     if (flag) {
                        if (this.heldPads.contains(midiaction.index())) {
                           this.releasePad(midiaction.index());
                        } else {
                           this.pressPad(midiaction.index());
                        }
                     }
                  } else if (flag) {
                     this.pressPad(midiaction.index());
                  } else {
                     this.releasePad(midiaction.index());
                  }
            }

      }
   }

   private void jog(int d, int steps) {
      if (steps != 0) {
         if (this.scratchDeck == d && !this.flinging) {
            long i = this.table().map((t) -> {
               return this.deckLength(t, d);
            }).orElse(0L);
            this.scratchPosMs = Mth.clamp(this.scratchPosMs + (double)steps * 1800.0D / 300.0D, 0.0D, (double)Math.max(0L, i));
            ScratchClient.local(this.pos, d, (long)this.scratchPosMs, !this.previewing(d));
         } else if (!this.isPlaying(d)) {
            this.seekDeck(d, Math.max(0L, this.deckPosition(d) + Math.round((double)steps * 1800.0D / 300.0D)));
         } else {
            if (this.nudgeUntil[d] == 0L) {
               this.nudgeBase[d] = this.table().map((t) -> {
                  return t.deck(d).tempo();
               }).orElse(1.0F);
            }

            this.nudgeUntil[d] = System.currentTimeMillis() + 180L;
            float f = Mth.clamp((float)steps * 0.01F, -0.08F, 0.08F);
            this.sendTempo(d, Mth.clamp(this.nudgeBase[d] * (1.0F + f), 0.75F, 1.25F));
         }
      }
   }

   private void startScratchMidi(int d) {
      if (this.flinging) {
         this.endScratch();
      }

      Optional<DJTableBlockEntity> optional = this.table();
      TableChannel tablechannel = AudioEngine.get().getChannel(this.pos);
      if (!optional.isEmpty() && tablechannel != null) {
         DeckState deckstate = optional.get().deck(d);
         TableChannel.DeckStatus tablechannel$deckstatus = tablechannel.status(d);
         if ((deckstate.isPlayable() || deckstate.source() == SourceType.YOUTUBE && YtDlpAudio.available()) && !deckstate.isLive() && tablechannel$deckstatus.loaded()) {
            this.scratchDeck = d;
            this.lastDragNanos = 0L;
            this.scratchVel = 0.0D;
            this.scratchPosMs = tablechannel$deckstatus.playing() ? (double)tablechannel$deckstatus.positionMs() : (this.previewing(d) ? (double)CueMonitor.get(this.pos, d).positionMs() : (double)deckstate.positionMs(this.minecraft.level.getGameTime()));
            ScratchClient.local(this.pos, d, (long)this.scratchPosMs, !this.previewing(d));
         }
      }
   }

   public boolean midiLed(MidiAction a, int deck) {
      int i = Math.max(0, deck);
      boolean flag;
      switch (a) {
         case PLAY:
            flag = this.isPlaying(i) || this.previewPlaying(i);
            break;
         case STOP:
         case SYNC:
         case LOAD:
         case PREV:
         case NEXT:
         case VOLUME:
         case TEMPO:
         case GAIN:
         case HIGH:
         case MID:
         case LOW:
         case FILTER:
         case FX_MIX:
         case JOG:
         case JOG_TOUCH:
         case CROSSFADER:
         case MASTER:
         case FADE:
         case BROWSE:
         case BROWSE_PRESS:
         default:
            flag = false;
            break;
         case CUE_MONITOR:
            flag = CueMonitor.isActive(this.pos, i);
            break;
         case HOTCUE_1:
         case HOTCUE_2:
         case HOTCUE_3:
         case HOTCUE_4:
         case HOTCUE_5:
         case HOTCUE_6:
         case HOTCUE_7:
         case HOTCUE_8:
            flag = this.cueSet(i, a.index());
            break;
         case LOOP_1:
         case LOOP_2:
         case LOOP_4:
         case LOOP_8:
            flag = this.loopBeats(i) == (double)a.loopBeats();
            break;
         case AUTO_NEXT:
            flag = this.table().map((t) -> t.deck(i).autoNext()).orElse(false);
            break;
         case PAD_1:
         case PAD_2:
         case PAD_3:
         case PAD_4:
         case PAD_5:
         case PAD_6:
         case PAD_7:
         case PAD_8:
            flag = !this.padEmpty(a.index());
      }

      return flag;
   }

   private long displayPosition(DJTableBlockEntity t, TableChannel ch, int d, float partialTick) {
      DeckState deckstate = t.deck(d);
      if (this.scratchDeck == d) {
         return (long)this.scratchPosMs;
      } else {
         long i = deckstate.positionMs(this.minecraft.level.getGameTime()) + (deckstate.isPlaying() ? (long)(partialTick * 50.0F) : 0L);
         TableChannel.DeckStatus tablechannel$deckstatus = ch != null ? ch.status(d) : null;
         if (tablechannel$deckstatus != null && tablechannel$deckstatus.loaded() && tablechannel$deckstatus.playing()) {
            i = tablechannel$deckstatus.positionMs();
         } else if (this.previewing(d) && tablechannel$deckstatus != null && tablechannel$deckstatus.loaded()) {
            i = CueMonitor.get(this.pos, d).positionMs();
         }

         return i;
      }
   }

   private void renderTimeline(GuiGraphics g, DeckState s, int d, long len, long posMs, int accent) {
      int[] aint = this.waveBounds(d);
      int i = aint[0];
      int j = aint[1];
      int k = aint[2];
      int l = aint[3];
      if (l >= 8) {
         g.fill(i, j, i + k, j + l, -16316404);
         g.renderOutline(i - 1, j - 1, k + 2, l + 2, Theme.withAlpha(accent, 144));
         Optional<WaveformCache.Waveform> optional = this.overview(s);
         if (optional.isPresent()) {
            double d0 = len > 0L ? Mth.clamp((double)posMs / (double)len, 0.0D, 1.0D) : 0.0D;
            this.renderOverview(g, optional.get(), i, j, k, l, d0);
            if (len > 0L) {
               this.drawLoopAndCues(g, s, i, j, k, l, len);
            }

            if (this.waveDragDeck == d && len > 0L) {
               int j1 = i + (int)Math.round((double)this.waveDragMs / (double)len * (double)(k - 1));
               g.fill(j1, j, j1 + 1, j + l, -7859);
               String dragStr = Theme.formatTime(this.waveDragMs);
               int k1 = Mth.clamp(j1 - this.font.width(dragStr) / 2, i, i + k - this.font.width(dragStr));
               g.fill(k1 - 1, j + 1, k1 + this.font.width(dragStr) + 1, j + 10, -536870912);
               g.drawString(this.font, dragStr, k1, j + 2, -7859, false);
            }
         } else if (s.source() == SourceType.YOUTUBE && len > 0L) {
            VideoWave videowave = VideoWaves.get(s.trackId());
            int i1 = j + l / 2;
            int j2 = i + (int)Math.round(Mth.clamp((double)posMs / (double)len, 0.0D, 1.0D) * (double)(k - 1));
            g.drawManaged(() -> {
               for(int l2 = 0; l2 < k; ++l2) {
                  int i3 = l2 * 600 / k;
                  float f = videowave != null && videowave.heard(i3) ? Math.min(1.0F, videowave.level(i3) * 1.4F) : 0.0F;
                  if (f <= 0.01F) {
                     g.fill(i + l2, i1, i + l2 + 1, i1 + 1, Theme.withAlpha(accent, 80));
                  } else {
                     int j3 = (int)(f * ((float)l / 2.0F - 1.0F));
                     int k3 = i + l2 <= j2 ? Theme.mix(accent, -1, f * 0.5F) : Theme.withAlpha(accent, 144);
                     g.fill(i + l2, i1 - j3, i + l2 + 1, i1 + j3 + 1, k3);
                  }
               }

            });
            g.fill(j2, j, j2 + 1, j + l, -1);
            this.drawLoopAndCues(g, s, i, j, k, l, len);
            if (this.waveDragDeck == d) {
               int k2 = i + (int)Math.round((double)this.waveDragMs / (double)len * (double)(k - 1));
               g.fill(k2, j, k2 + 1, j + l, -7859);
               String s1 = Theme.formatTime(this.waveDragMs);
               int l1 = Mth.clamp(k2 - this.font.width(s1) / 2, i, i + k - this.font.width(s1));
               g.fill(l1 - 1, j + 1, l1 + this.font.width(s1) + 1, j + 10, -536870912);
               g.drawString(this.font, s1, l1, j + 2, -7859, false);
            }
         } else {
            if (s.isPlayable() && !s.isLive() && WaveformCache.isPending(waveKey(s))) {
               g.drawCenteredString(this.font, tr("dj_nightclub.deck.waveform_loading"), i + k / 2, j + l / 2 - 4, -7695450);
            }

            int i2 = j + l / 2;
            g.drawManaged(() -> {
               for(int l2 = 0; l2 < k; ++l2) {
                  int i3 = Math.floorMod(this.wavePos - (k - 1 - l2) * 96 / k, 96);
                  float f = Math.min(1.0F, this.wave[d][i3] * 1.4F);
                  int j3 = (int)(f * ((float)l / 2.0F - 1.0F));
                  g.fill(i + l2, i2 - j3, i + l2 + 1, i2 + j3 + 1, Theme.mix(accent, -1, f * 0.5F));
               }

            });
         }

         g.drawString(this.font, d == 0 ? "A" : "B", i + 2, j + 1, accent, true);
      }
   }

   private void drawLoopAndCues(GuiGraphics g, DeckState s, int x, int y, int w, int h, long len) {
      if (s.hasLoop()) {
         int i = x + (int)Math.round((double)s.loopStartMs() / (double)len * (double)(w - 1));
         int j = x + (int)Math.round((double)s.loopEndMs() / (double)len * (double)(w - 1));
         g.fill(i, y, Math.max(i + 1, j), y + h, 1077411706);
         g.fill(i, y, i + 1, y + h, -8585392);
         g.fill(Math.max(i + 1, j) - 1, y, Math.max(i + 1, j), y + h, -8585392);
      }

      for(int i1 = 0; i1 < 8; ++i1) {
         long j1 = s.cue(i1);
         if (j1 >= 0L) {
            int k = x + (int)Math.round((double)j1 / (double)len * (double)(w - 1));
            int l = DeckState.CUE_COLORS[i1];
            g.fill(k, y, k + 1, y + h, l);
            g.fill(k, y, k + 7, y + 8, l);
            g.drawString(this.font, String.valueOf(i1 + 1), k + 1, y, -16777216, false);
         }
      }

   }

   private static String waveKey(DeckState s) {
      if (s.source() == SourceType.URL) {
         return "url:" + s.trackId();
      } else if (s.source() == SourceType.YOUTUBE) {
         return "youtube:" + s.trackId();
      } else {
         return s.trackId();
      }
   }

   private Optional<WaveformCache.Waveform> overview(DeckState s) {
      if ((s.isPlayable() || s.source() == SourceType.YOUTUBE && YtDlpAudio.available()) && !s.isLive()) {
         Path path1;
         switch (s.source()) {
            case URL:
               path1 = UrlAudio.cachedFile(s.trackId()).orElse((Path)null);
               break;
            case YOUTUBE:
               path1 = YtDlpAudio.cachedFile(s.trackId()).orElse((Path)null);
               break;
            case LOCAL_FILE:
               path1 = this.resolvedFiles.computeIfAbsent(s.trackId(), (id) -> {
                  return MusicLibrary.get().resolve(id);
               }).orElse((Path)null);
               break;
            default:
               path1 = null;
         }

         Path path = path1;
         return WaveformCache.get(waveKey(s), path);
      } else {
         return Optional.empty();
      }
   }

   private void renderOverview(GuiGraphics g, WaveformCache.Waveform wf, int x, int y, int w, int h, double played) {
      int i = y + h / 2;
      float f = (float)h / 2.0F - 1.0F;
      int j = (int)Math.round(played * (double)(w - 1));
      g.drawManaged(() -> {
         renderOverviewColumns(g, wf, x, i, w, f, j);
      });
      g.fill(x + j, y, x + j + 1, y + h, -1);
      g.fill(x + j - 2, y, x + j + 3, y + 1, -1);
      g.fill(x + j - 2, y + h - 1, x + j + 3, y + h, -1);
   }

   private static void renderOverviewColumns(GuiGraphics g, WaveformCache.Waveform wf, int x, int mid, int w, float half, int head) {
      for(int i = 0; i < w; ++i) {
         int j = i * 600 / w;
         int k = Math.max(j + 1, (i + 1) * 600 / w);
         float f = 0.0F;
         float f1 = 0.0F;
         float f2 = 0.0F;

         for(int l = j; l < k && l < 600; ++l) {
            f = Math.max(f, wf.peak()[l]);
            f1 = Math.max(f1, wf.rms()[l]);
            f2 += wf.low()[l];
         }

         f2 /= (float)(k - j);
         int l1 = Theme.mix(-12994305, -34278, (float)Math.pow((double)Mth.clamp(f2, 0.0F, 1.0F), 0.7D));
         boolean flag = i <= head;
         int i1 = flag ? l1 : Theme.mix(l1, -16316404, 0.55F);
         int j1 = (int)(f * half);
         int k1 = (int)(Math.min(1.0F, f1 * 1.6F) * half);
         g.fill(x + i, mid - j1, x + i + 1, mid + j1 + 1, Theme.mix(i1, -16316404, 0.6F));
         g.fill(x + i, mid - k1, x + i + 1, mid + k1 + 1, i1);
      }

   }

   private Component deckInfo(int d, DeckState s, TableChannel.DeckStatus st) {
      if (s.source() == SourceType.YOUTUBE && !youtubeAudioAvailable()) {
         return Component.translatable("dj_nightclub.deck.youtube_external");
      } else if (!s.isPlayable() && !(s.source() == SourceType.YOUTUBE && YtDlpAudio.available())) {
         return null;
      } else if (CueMonitor.isActive(this.pos, d) && st != null && st.loaded() && st.error().isEmpty()) {
         return Component.translatable(s.isPlaying() ? "dj_nightclub.deck.cue_monitor" : "dj_nightclub.deck.cue_preview");
      } else {
         if (s.source() == SourceType.URL) {
            OptionalInt optionalint = UrlAudio.progress(s.trackId());
            if (optionalint.isPresent()) {
               return Component.translatable("dj_nightclub.deck.downloading", new Object[]{optionalint.getAsInt()});
            }
         }

         if (st == null) {
            return Component.translatable("dj_nightclub.deck.loading");
         } else {
            OptionalInt optionalint2 = ShareClient.uploadProgress(s.hash());
            if (optionalint2.isPresent() && st.error().isEmpty()) {
               return Component.translatable("dj_nightclub.deck.share_uploading", new Object[]{optionalint2.getAsInt()});
            } else if (!st.error().isEmpty()) {
               if (st.error().equals("missing")) {
                  return Component.translatable("dj_nightclub.deck.file_missing");
               } else if (st.error().equals("share-waiting")) {
                  return Component.translatable("dj_nightclub.deck.share_waiting");
               } else if (st.error().equals("share-downloading")) {
                  OptionalInt optionalint1 = ShareClient.downloadProgress(s.hash());
                  return Component.translatable("dj_nightclub.deck.share_downloading", new Object[]{optionalint1.isPresent() ? optionalint1.getAsInt() : 0});
               } else if (st.error().equals("disabled")) {
                  return Component.translatable("dj_nightclub.deck.url_disabled");
               } else {
                  return st.error().startsWith("untrusted:") ? Component.translatable("dj_nightclub.deck.url_untrusted", new Object[]{st.error().substring("untrusted:".length())}) : Component.translatable("dj_nightclub.deck.error", new Object[]{Theme.errorText(st.error())});
               }
            } else if (!st.loaded()) {
               return Component.translatable(s.source() == SourceType.URL ? "dj_nightclub.deck.connecting" : "dj_nightclub.deck.loading");
            } else {
               return st.buffering() && s.isPlaying() ? Component.translatable("dj_nightclub.deck.buffering") : Component.translatable(s.isPlaying() ? "dj_nightclub.deck.playing" : "dj_nightclub.deck.ready");
            }
         }
      }
   }

   private int infoColor(int d, DeckState s, TableChannel.DeckStatus st) {
      if (s.source() == SourceType.YOUTUBE) {
         return -54742;
      } else if (st != null && st.error().startsWith("share-")) {
         return -26082;
      } else if (st != null && !st.error().isEmpty()) {
         return st.error().startsWith("untrusted:") ? -26082 : -49072;
      } else {
         return CueMonitor.isActive(this.pos, d) ? -8585392 : -7695450;
      }
   }

   private void renderMixerBackground(GuiGraphics g, DJTableBlockEntity t, TableChannel ch) {
      int i = this.mixX;
      int j = this.contentY;
      int k = this.mixW;
      int l = this.upperBottom - this.contentY;
      Theme.inset(g, i, j, k, l);
      int i1 = (k - 6) / 2;
      AudioAnalysis audioanalysis = ch != null ? ch.analysis() : AudioAnalysis.SILENT;

      for(int j1 = 0; j1 < 2; ++j1) {
         int k1 = i + 3 + j1 * i1;
         int l1 = Theme.deckAccent(j1);
         int i2 = j1 == 0 ? k1 + 1 : k1 + 23;
         int j2 = j1 == 0 ? k1 + i1 - 23 : k1 + i1 - 1;
         g.fill(i2, j + 2, j2, j + 12, Theme.withAlpha(l1, 48));
         g.drawCenteredString(this.font, j1 == 0 ? "A" : "B", (i2 + j2) / 2, j + 3, l1);
         int k2 = j1 == 0 ? k1 + 4 : k1 + i1 - 4 - this.knobSize;
         int l2 = j1 == 0 ? k2 + this.knobSize + 3 : k2 - 3;
         String[] astring = new String[]{"GAIN", "HIGH", "MID", "LOW", "FLTR"};

         for(int i3 = 0; i3 < astring.length; ++i3) {
            int j3 = j + 14 + this.rowH * i3 + this.knobSize / 2 - 4;
            if (j1 == 0) {
               g.drawString(this.font, astring[i3], l2, j3, -7695450, false);
            } else {
               g.drawString(this.font, astring[i3], l2 - this.font.width(astring[i3]), j3, -7695450, false);
            }
         }

         int k5 = j1 == 0 ? k1 + i1 - 16 : k1 + 4;
         int l5 = j1 == 0 ? k5 - 5 : k5 + 14;
         int k3 = j + 14;
         int l3 = this.rowH * 5 - 4;
         float f = ch != null ? ch.status(j1).peak() : 0.0F;
         g.fill(l5, k3, l5 + 3, k3 + l3, -16316404);
         int i4 = 12;
         int j4 = Math.round(Math.min(1.0F, f * 1.3F) * (float)i4);

         for(int k4 = 0; k4 < i4; ++k4) {
            int l4 = k3 + l3 - (k4 + 1) * l3 / i4 + 1;
            int i5 = k3 + l3 - k4 * l3 / i4;
            int j5 = k4 >= i4 - 2 ? -49072 : (k4 >= i4 - 4 ? -26082 : -8585392);
            g.fill(l5, l4, l5 + 3, i5, k4 < j4 ? j5 : -15065818);
         }

         int i6 = j + 14 + this.rowH * 5 + 17;
         g.drawCenteredString(this.font, "P", k1 + 6 + this.knobSize / 2, i6 + this.knobSize + 2, -7695450);
         g.drawCenteredString(this.font, "D/W", k1 + i1 / 2 + 4 + this.knobSize / 2, i6 + this.knobSize + 2, -7695450);
      }

      String s = audioanalysis.bpm() > 0.0F ? String.format("%.0f BPM", audioanalysis.bpm()) : "-- BPM";
      g.drawCenteredString(this.font, s, i + k / 2, j + 3, audioanalysis.beatPulse() > 0.5F ? -1 : -7695450);
   }

   private void renderLibraryInfo(GuiGraphics g) {
      int i = this.left + 4;
      int j = this.panelW - 8;
      int k = this.contentY + this.contentH - 10;
      if (this.prompt != DJTableScreen.Prompt.NONE) {
         String s2 = tr(this.prompt == DJTableScreen.Prompt.RENAME ? "dj_nightclub.gui.rename_label" : "dj_nightclub.gui.new_folder_label");
         g.drawString(this.font, s2, i, k, -16718337, false);
      } else {
         TrackListWidget.Entry tracklistwidget$entry = this.trackList != null ? this.trackList.selectedEntry() : null;
         if (tracklistwidget$entry != null && tracklistwidget$entry.isFolder()) {
            String s3 = tr("dj_nightclub.gui.folder") + " " + tracklistwidget$entry.path() + " \u00b7 " + Component.translatable("dj_nightclub.gui.folder_tracks", new Object[]{tracklistwidget$entry.count()}).getString();
            g.drawString(this.font, this.font.plainSubstrByWidth(s3, j - 100), i, k, -7695450, false);
         } else {
            TrackInfo trackinfo = tracklistwidget$entry != null ? tracklistwidget$entry.track() : null;
            String s = MusicLibrary.get().directory().toString();
            String s1 = trackinfo == null ? tr("dj_nightclub.gui.folder") + " " + s : (trackinfo.playable() ? trackinfo.format() + " \u00b7 " + Theme.formatTime(trackinfo.durationMs()) + " \u00b7 " + Theme.formatSize(trackinfo.sizeBytes()) + " \u00b7 " + trackinfo.id() : tr("dj_nightclub.gui.invalid_file") + " " + Theme.errorText(trackinfo.error()).getString());
            g.drawString(this.font, this.font.plainSubstrByWidth(s1, j - 100), i, k, trackinfo != null && !trackinfo.playable() ? -49072 : -7695450, false);
         }
      }
   }

   private void renderLinkInfo(GuiGraphics g, DJTableBlockEntity t) {
      DJTableScreen.Box[] adjtablescreen$box = this.linkLayout();
      DJTableScreen.Box djtablescreen$box = adjtablescreen$box[0];
      DJTableScreen.Box djtablescreen$box1 = adjtablescreen$box[1];
      boolean flag = youtubeAudioAvailable();
      this.card(g, djtablescreen$box, Component.translatable("dj_nightclub.link.title"), -26082);
      this.inputFrame(g, this.linkInput(djtablescreen$box), this.urlBox, -26082);
      int i = djtablescreen$box.bottom() - 8 - 9;
      int j = djtablescreen$box.x() + 8;
      int k = djtablescreen$box.right() - 8;
      if (this.linkBusy) {
         OptionalInt optionalint = UrlAudio.progress(this.linkPending);
         Component component = optionalint.isPresent() ? Component.translatable("dj_nightclub.deck.downloading", new Object[]{optionalint.getAsInt()}) : Component.translatable("dj_nightclub.status.link_checking");
         g.drawString(this.font, component, j, i, -26082, false);
         int l = j + this.font.width(component) + 8;
         if (l < k - 20) {
            g.fill(l, i + 3, k, i + 6, -14275782);
            if (optionalint.isPresent()) {
               g.fill(l, i + 3, l + (k - l) * optionalint.getAsInt() / 100, i + 6, -26082);
            } else {
               int i1 = Math.max(12, (k - l) / 5);
               int j1 = (int)(System.currentTimeMillis() / 8L % (2L * (long)(k - l - i1)));
               if (j1 > k - l - i1) {
                  j1 = 2 * (k - l - i1) - j1;
               }

               g.fill(l + j1, i + 3, l + j1 + i1, i + 6, -26082);
            }
         }
      } else {
         g.drawString(this.font, this.font.plainSubstrByWidth(tr("dj_nightclub.link.hint"), k - j), j, i, -7695450, false);
      }

      if (djtablescreen$box1.h() > 34) {
         this.card(g, djtablescreen$box1, Component.translatable("dj_nightclub.link.formats"), -16718337);
         int j3 = djtablescreen$box1.x() + 8;
         int l3 = djtablescreen$box1.y() + 22 + 6;

         for(String s : new String[]{"MP3", "OGG", "WAV", tr("dj_nightclub.link.radio")}) {
            j3 += this.chip(g, j3, l3, s, -26082) + 4;
         }

         j3 += this.chip(g, j3, l3, "YOUTUBE", flag ? -54742 : -7695450) + 6;
         g.drawString(this.font, tr(flag ? "dj_nightclub.link.youtube_ok" : "dj_nightclub.link.youtube_needs"), j3, l3 + 2, flag ? -7695450 : Theme.withAlpha(-7695450, 176), false);
         int i4 = l3 + 19;

         for(FormattedCharSequence formattedcharsequence1 : this.font.split(Component.translatable("dj_nightclub.gui.link_explain"), djtablescreen$box1.w() - 16)) {
            if (i4 > djtablescreen$box1.bottom() - 8 - 8) {
               break;
            }

            g.drawString(this.font, formattedcharsequence1, djtablescreen$box1.x() + 8, i4, -7695450, false);
            i4 += 10;
         }

         i4 += 6;
         int[] aint = new int[]{-8585392, -26082, -54742, -16718337};

         for(int k4 = 1; k4 <= 4; ++k4) {
            List<FormattedCharSequence> list = this.font.split(Component.translatable("dj_nightclub.link.tip" + k4), djtablescreen$box1.w() - 16 - 10);
            if (i4 + list.size() * 10 > djtablescreen$box1.bottom() - 8 + 2) {
               break;
            }

            g.fill(djtablescreen$box1.x() + 8 + 1, i4 + 3, djtablescreen$box1.x() + 8 + 4, i4 + 6, aint[k4 - 1]);

            for(FormattedCharSequence formattedcharsequence : list) {
               g.drawString(this.font, formattedcharsequence, djtablescreen$box1.x() + 8 + 10, i4, -1512204, false);
               i4 += 10;
            }

            i4 += 4;
         }
      }

      long k3 = t.getLevel() != null ? t.getLevel().getGameTime() : 0L;

      for(int j4 = 0; j4 < 2; ++j4) {
         DJTableScreen.Box djtablescreen$box2 = adjtablescreen$box[2 + j4];
         DeckState deckstate = t.deck(j4);
         int l4 = Theme.deckAccent(j4);
         this.card(g, djtablescreen$box2, Component.translatable("dj_nightclub.link.deck", new Object[]{j4 == 0 ? "A" : "B"}), l4);
         boolean flag2 = deckstate.source() == SourceType.URL || deckstate.source() == SourceType.YOUTUBE;
         String s5 = flag2 ? tr(deckstate.isLive() ? "dj_nightclub.source.live" : sourceTagKey(deckstate.source())) : (deckstate.source() == SourceType.NONE ? tr("dj_nightclub.source.none") : tr("dj_nightclub.source.local"));
         int k1 = flag2 ? sourceColor(deckstate.source()) : (deckstate.source() == SourceType.NONE ? -7695450 : -8585392);
         this.chip(g, djtablescreen$box2.right() - 8 - this.font.width(s5) - 6, djtablescreen$box2.y() + 5, s5, k1);
         int l1 = djtablescreen$box2.x() + 8;
         int i2 = djtablescreen$box2.right() - 8;
         int j2 = djtablescreen$box2.y() + 22 + 6;
         String s1 = deckstate.source() == SourceType.NONE ? tr("dj_nightclub.link.empty") : deckstate.displayName();
         g.drawString(this.font, this.font.plainSubstrByWidth(s1, i2 - l1), l1, j2, deckstate.source() == SourceType.NONE ? -7695450 : -1512204, false);
         boolean flag1 = this.allowButtons[j4] != null && this.allowButtons[j4].visible;
         String s2 = deckstate.source() == SourceType.URL ? AudioUrls.host(deckstate.trackId()) : (deckstate.source() == SourceType.YOUTUBE ? "youtube.com" : "");
         if (!s2.isEmpty()) {
            int k2 = (flag1 ? this.allowButtons[j4].getX() - 6 : i2) - l1;
            g.drawString(this.font, this.font.plainSubstrByWidth(s2, k2), l1, j2 + 13, -7695450, false);
         }

         int i5 = djtablescreen$box2.bottom() - 8 - 15;
         g.fill(l1, i5, i2, i5 + 3, -14275782);
         long l2 = deckstate.durationMs();
         long i3 = deckstate.source() == SourceType.NONE ? 0L : deckstate.positionMs(k3);
         if (deckstate.isLive()) {
            g.fill(l1, i5, i2, i5 + 3, Theme.withAlpha(-49072, 144));
         } else if (l2 > 0L) {
            g.fill(l1, i5, l1 + (int)((double)(i2 - l1) * Math.min(1.0D, (double)i3 / (double)l2)), i5 + 3, l4);
         }

         String s3 = deckstate.source() == SourceType.NONE ? "" : (deckstate.isLive() && deckstate.isPlaying() ? tr("dj_nightclub.deck.live") : (deckstate.isPlaying() ? "\u25b6 " + tr("dj_nightclub.deck.playing") : (deckstate.state() == PlayState.PAUSED ? "\u275a\u275a " + tr("dj_nightclub.link.paused") : "\u25a0 " + tr("dj_nightclub.link.stopped"))));
         g.drawString(this.font, s3, l1, i5 + 6, deckstate.isPlaying() ? l4 : -7695450, false);
         if (deckstate.source() != SourceType.NONE && !deckstate.isLive()) {
            String s4 = Theme.formatTime(i3) + " / " + (l2 > 0L ? Theme.formatTime(l2) : "--:--");
            g.drawString(this.font, s4, i2 - this.font.width(s4), i5 + 6, -7695450, false);
         }
      }

   }

   public void showLinkForTest(String url) {
      this.switchTab(DJTableScreen.Tab.LINK);
      this.urlBox.setValue(url);
   }

   public void loadLinkForTest(String url, int deck) {
      this.switchTab(DJTableScreen.Tab.LINK);
      this.urlBox.setValue(url);
      this.loadLink(deck);
   }

   public void dragKnobForTest(String label, int deck, int dy) {
      int i = 0;

      for(AbstractWidget abstractwidget : this.tabWidgets) {
         if (abstractwidget instanceof Knob knob) {
            if (knob.label().equals(label) && i++ == deck) {
               double d0 = (double)knob.getX() + (double)knob.getWidth() / 2.0D;
               double d1 = (double)knob.getY() + (double)knob.getHeight() / 2.0D;
               this.mouseClickedScaled(d0, d1, 0);
               this.mouseDraggedScaled(d0, d1 + (double)dy, 0, 0.0D, (double)dy);
               return;
            }
         }
      }

   }

   public void flingVinylForTest(int d, double degrees) {
      double d0 = (double)this.vinylSize[d] * 0.35D;

      for(int i = 1; i <= 4; ++i) {
         double d1 = this.scratchAngle + Math.toRadians(degrees / 4.0D);
         this.lastDragNanos = System.nanoTime() - 15000000L;
         this.mouseDraggedScaled((double)this.vinylCX[d] + Math.cos(d1) * d0, (double)this.vinylCY[d] + Math.sin(d1) * d0, 0, 0.0D, 0.0D);
      }

      this.mouseReleasedScaled(0.0D, 0.0D, 0);
   }

   public boolean isFlingingForTest() {
      return this.flinging;
   }

   public void releaseMouseForTest() {
      this.mouseReleasedScaled(0.0D, 0.0D, 0);
   }

   public void toggleCueForTest(int d) {
      this.toggleCue(d);
   }

   public void grabVinylForTest(int d) {
      this.mouseClickedScaled((double)this.vinylCX[d], (double)this.vinylCY[d] - (double)this.vinylSize[d] * 0.35D, 0);
   }

   public void turnVinylForTest(int d, double degrees) {
      double d0 = (double)this.vinylSize[d] * 0.35D;
      double d1 = this.scratchAngle + Math.toRadians(degrees);
      this.mouseDraggedScaled((double)this.vinylCX[d] + Math.cos(d1) * d0, (double)this.vinylCY[d] + Math.sin(d1) * d0, 0, 0.0D, 0.0D);
   }

   public void dragTimelineForTest(int d, double fraction) {
      int[] aint = this.waveBounds(d);
      double d0 = (double)aint[1] + (double)aint[3] / 2.0D;
      this.mouseClickedScaled((double)(aint[0] + 2), d0, 0);
      this.mouseDraggedScaled((double)aint[0] + (double)aint[2] * fraction, d0, 0, 0.0D, 0.0D);
   }

   public void showLibraryForTest() {
      this.switchTab(DJTableScreen.Tab.LIBRARY);
   }

   public void createFolderForTest(String name) {
      this.openPrompt(DJTableScreen.Prompt.NEW_FOLDER, (TrackListWidget.Entry)null);
      this.promptBox.setValue(name);
      this.confirmPrompt();
   }

   public void typeRenameForTest(String path, String name) {
      this.trackList.select(path);
      this.openPrompt(DJTableScreen.Prompt.RENAME, this.trackList.selectedEntry());
      if (this.prompt == DJTableScreen.Prompt.RENAME) {
         this.promptBox.setValue(name);
      }

   }

   public void confirmPromptForTest() {
      this.confirmPrompt();
   }

   public void openFolderForTest(String folder) {
      this.trackList.openFolder(folder);
   }

   public boolean dragRowForTest(String from, String to, boolean release) {
      double[] adouble = this.trackList.rowCenterForTest(from);
      double[] adouble1 = this.trackList.rowCenterForTest(to);
      if (adouble != null && adouble1 != null) {
         this.mouseClickedScaled(adouble[0], adouble[1], 0);

         for(int i = 1; i <= 5; ++i) {
            this.mouseDraggedScaled(adouble[0] + (adouble1[0] - adouble[0]) * (double)i / 5.0D + 30.0D, adouble[1] + (adouble1[1] - adouble[1]) * (double)i / 5.0D, 0, 0.0D, 0.0D);
         }

         if (release) {
            this.mouseReleasedScaled(adouble1[0] + 30.0D, adouble1[1], 0);
         }

         return true;
      } else {
         return false;
      }
   }

   public void releaseAtRowForTest(String to) {
      double[] adouble = this.trackList.rowCenterForTest(to);
      if (adouble != null) {
         this.mouseReleasedScaled(adouble[0] + 30.0D, adouble[1], 0);
      }

   }

   public void deleteForTest(String path) {
      this.trackList.select(path);
      this.pressDelete();
   }

   public boolean confirmDeleteForTest() {
      if (this.pendingDelete == null) {
         return false;
      } else {
         this.minecraft.setScreen(this);
         this.confirmDelete();
         return true;
      }
   }

   public void searchForTest(String text) {
      if (this.searchBox != null) {
         this.searchBox.setValue(text);
      }

   }

   public boolean clickLoadForTest(String path, int deck) {
      return this.trackList != null && this.trackList.clickLoadForTest(path, deck);
   }

   public static String waveKeyForTest(DeckState s) {
      return waveKey(s);
   }

   public void pressPadForTest(int i) {
      this.pressPad(i);
   }

   public void pressSyncForTest(int d) {
      this.syncDeck(d);
   }

   public void toggleLoopForTest(int d, int beats) {
      this.toggleLoop(d, (double)beats);
   }

   public void pressCueForTest(int d, int i) {
      this.pressCue(d, i);
   }

   public String statusForTest() {
      return this.status.getString();
   }

   public List<String> editPlaylistForTest(String name) {
      this.switchTab(DJTableScreen.Tab.SESSION);
      this.editPlaylist(name);
      this.editMove(0, 1);
      this.editRemove(this.editingEntries.size() - 1);
      return Playlists.load(name).stream().map(QueueEntry::id).toList();
   }

   public void closePlaylistEditorForTest() {
      this.editingPlaylist = null;
      this.rebuildTab();
   }

   public void playPauseForTest(int d) {
      this.playPause(d);
   }

   public void fadeForTest() {
      this.fadeDecks();
   }

   public void openPickerForTest(String trackId) {
      MusicLibrary.get().find(trackId).ifPresent((t) -> {
         this.openPlaylistPicker(List.of(ClientQueue.fromTrack(t)));
      });
   }

   public int pickFirstPlaylistForTest() {
      List<String> list = Playlists.names();
      if (this.pickerEntries != null && !list.isEmpty()) {
         this.addToPlaylist(list.get(0));
         return Playlists.load(list.get(0)).size();
      } else {
         return -1;
      }
   }

   public void skipForTest(int d) {
      this.skipTrack(d, 1);
   }

   public void showSessionForTest() {
      this.switchTab(DJTableScreen.Tab.SESSION);
   }

   public void toggleRecordingForTest() {
      this.toggleRecording();
   }

   public void showMixForTest() {
      this.switchTab(DJTableScreen.Tab.MIX);
   }

   public void showLinkForTest() {
      this.switchTab(DJTableScreen.Tab.LINK);
   }

   public boolean isPauseScreen() {
      return false;
   }

   private static String tr(String key) {
      return Component.translatable(key).getString();
   }

   private static record Box(int x, int y, int w, int h) {
      int right() {
         return this.x + this.w;
      }

      int bottom() {
         return this.y + this.h;
      }
   }

   private static enum Prompt {
      NONE,
      NEW_FOLDER,
      RENAME,
      PAD_NAME;
   }

   private static enum Tab {
      MIX,
      LIBRARY,
      PADS,
      LINK,
      SESSION;
   }
}
