package com.djnightclub.block.entity;

import com.djnightclub.compat.SubLevels;
import com.djnightclub.dj.CueMemory;
import com.djnightclub.dj.DeckState;
import com.djnightclub.light.AmbientMode;
import com.djnightclub.light.ColorMode;
import com.djnightclub.light.LightConfig;
import com.djnightclub.light.LightGroupService;
import com.djnightclub.light.LightShow;
import com.djnightclub.light.LightType;
import com.djnightclub.light.MovePattern;
import com.djnightclub.light.MovementMode;
import com.djnightclub.light.SceneAdvance;
import com.djnightclub.network.ControllerPackets;
import com.djnightclub.registry.ModBlockEntities;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class LightControllerBlockEntity extends SyncedBlockEntity implements LockableDesk {
   private final DeskLock lock = new DeskLock();
   private LightConfig groupConfig = new LightConfig(true, 16720072, 80, ColorMode.CYCLE, 1.0F, MovementMode.AUTO, MovePattern.CIRCLE, 0.0F, 30.0F, 8.0F);
   private AmbientMode ambient = AmbientMode.CUSTOM;
   public static final int STEPS = 8;
   public static final int PRESET_STEP = 100;
   private final int[] steps = new int[]{AmbientMode.RELAXED.ordinal(), AmbientMode.DISCO.ordinal(), AmbientMode.RAVE.ordinal(), AmbientMode.RAVE_MUSIC.ordinal(), -1, -1, -1, -1};
   private final String[] presetNames = new String[8];
   private final List<ControllerPackets.ApplyPreset.Entry>[] presetData = new List[8];
   private SceneAdvance advance;
   private boolean running;
   private int current;
   private UUID operator;
   private BlockPos table;
   private long lastBeat;
   private String lastTrack;
   private long lastAdvanceTick;
   private final LightShow show;
   private boolean showOn;
   private String showKey;
   private long showPos;

   public DeskLock lock() {
      return this.lock;
   }

   public LightControllerBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ModBlockEntities.LIGHT_CONTROLLER.get(), pos, state);
      Arrays.fill(this.presetNames, "");
      Arrays.fill(this.presetData, List.of());
      this.advance = SceneAdvance.BEATS_16;
      this.current = -1;
      this.lastBeat = Long.MIN_VALUE;
      this.lastAdvanceTick = Long.MIN_VALUE;
      this.show = new LightShow();
   }

   public LightConfig getGroupConfig() {
      return this.groupConfig;
   }

   public AmbientMode getAmbient() {
      return this.ambient;
   }

   public void remember(LightConfig config, AmbientMode mode) {
      this.groupConfig = config;
      this.ambient = mode;
      this.sync();
   }

   public int[] steps() {
      return (int[])this.steps.clone();
   }

   public SceneAdvance advance() {
      return this.advance;
   }

   public String stepPresetName(int i) {
      return i >= 0 && i < 8 ? this.presetNames[i] : "";
   }

   public void setStepPreset(int i, String name, List<ControllerPackets.ApplyPreset.Entry> entries) {
      if (i >= 0 && i < 8 && !entries.isEmpty()) {
         this.presetNames[i] = name;
         this.presetData[i] = List.copyOf(entries);
         this.steps[i] = 100;
         if (this.running && this.current == i) {
            this.apply(i);
         }

         this.sync();
      }
   }

   private boolean validStep(int i, int v) {
      return v >= 0 && v < AmbientMode.values().length || v == 100 && !this.presetData[i].isEmpty();
   }

   public boolean isRunning() {
      return this.running;
   }

   public int currentStep() {
      return this.current;
   }

   public UUID operator() {
      return this.operator;
   }

   public void configure(int[] newSteps, SceneAdvance mode, boolean run, ServerPlayer who) {
      for(int i = 0; i < 8; ++i) {
         int j = newSteps != null && i < newSteps.length ? newSteps[i] : -1;
         this.steps[i] = this.validStep(i, j) ? j : -1;
         if (this.steps[i] != 100) {
            this.presetNames[i] = "";
            this.presetData[i] = List.of();
         }
      }

      this.advance = mode == null ? SceneAdvance.BEATS_16 : mode;
      boolean flag = run && !this.running;
      this.running = run && Arrays.stream(this.steps).anyMatch((s) -> {
         return s >= 0;
      });
      if (!this.running) {
         this.current = -1;
      }

      if (flag && this.running) {
         this.operator = who == null ? null : who.getUUID();
         this.current = -1;
         this.lastBeat = Long.MIN_VALUE;
         this.lastTrack = null;
         this.nextStep();
      } else if (this.running && (this.current < 0 || this.steps[this.current] < 0)) {
         this.nextStep();
      }

      this.sync();
   }

   public void onDrop(ServerPlayer from) {
      if (this.running && this.advance == SceneAdvance.DROP && from != null && from.getUUID().equals(this.operator)) {
         if (this.level == null || this.level.getGameTime() - this.lastAdvanceTick >= 80L) {
            this.nextStep();
         }
      }
   }

   public static void serverTick(Level level, BlockPos pos, BlockState state, LightControllerBlockEntity be) {
      be.tickShow(level);
      if (be.running) {
         if (be.table == null || level.getGameTime() % 40L == 0L) {
            be.table = nearestTable(level, pos);
         }

         if (be.table != null) {
            BlockEntity d = level.getBlockEntity(be.table);
            if (d instanceof DJTableBlockEntity) {
               DJTableBlockEntity djtableblockentity = (DJTableBlockEntity)d;
               int k = djtableblockentity.loudestDeck();
               if (k < 0) {
                  be.lastBeat = Long.MIN_VALUE;
                  return;
               }

               DeckState deckstate = djtableblockentity.deck(k);
               if (be.advance == SceneAdvance.TRACK) {
                  String s = deckstate.trackId();
                  if (be.lastTrack != null && !be.lastTrack.equals(s)) {
                     be.nextStep();
                  }

                  be.lastTrack = s;
                  return;
               }

               int i = be.advance.beats();
               if (i <= 0) {
                  return;
               }

               long j = deckstate.beatIndex(level.getGameTime());
               if (j >= 0L && j != be.lastBeat) {
                  boolean flag = be.lastBeat == Long.MIN_VALUE;
                  be.lastBeat = j;
                  if (!flag && j % (long)i == 0L) {
                     be.nextStep();
                  }

                  return;
               }

               return;
            }
         }

      }
   }

   public LightShow show() {
      return this.show;
   }

   public boolean isShowOn() {
      return this.showOn;
   }

   public void setShowOn(boolean on) {
      this.showOn = on;
      this.showKey = null;
      this.sync();
   }

   public static DeckState showDeck(Level level, BlockPos desk) {
      BlockPos blockpos = nearestTable(level, desk);
      if (blockpos != null) {
         BlockEntity d = level.getBlockEntity(blockpos);
         if (d instanceof DJTableBlockEntity) {
            DJTableBlockEntity djtableblockentity = (DJTableBlockEntity)d;
            int j = djtableblockentity.loudestDeck();
            if (j >= 0) {
               return djtableblockentity.deck(j);
            }

            for(int i = 0; i < 2; ++i) {
               if (djtableblockentity.deck(i).hasTrack()) {
                  return djtableblockentity.deck(i);
               }
            }

            return null;
         }
      }

      return null;
   }

   public boolean addShowCue(LightShow.Kind kind, int arg, int target) {
      if (this.level == null) {
         return false;
      } else {
         DeckState deckstate = showDeck(this.level, this.worldPosition);
         String s = deckstate == null ? null : CueMemory.key(deckstate);
         if (s == null) {
            return false;
         } else {
            CompoundTag compoundtag = null;
            if (kind == LightShow.Kind.SNAPSHOT) {
               List<ColoredLightBlockEntity> list = target >= 0 && target < LightType.values().length ? LightGroupService.findLights(this.level, this.worldPosition, LightGroupService.range(), LightType.values()[target]) : LightGroupService.findLights(this.level, this.worldPosition, LightGroupService.range());
               ListTag listtag = new ListTag();

               for(ColoredLightBlockEntity coloredlightblockentity : list) {
                  if (listtag.size() >= 256) {
                     break;
                  }

                  CompoundTag compoundtag1 = LightConfig.of(coloredlightblockentity).save();
                  BlockPos blockpos = coloredlightblockentity.getBlockPos().subtract(this.worldPosition);
                  compoundtag1.putInt("DX", blockpos.getX());
                  compoundtag1.putInt("DY", blockpos.getY());
                  compoundtag1.putInt("DZ", blockpos.getZ());
                  listtag.add(compoundtag1);
               }

               if (listtag.isEmpty()) {
                  return false;
               }

               compoundtag = new CompoundTag();
               compoundtag.put("Lights", listtag);
               arg = listtag.size();
            }

            boolean flag = this.show.add(s, deckstate.displayName(), LightShow.Cue.clean(deckstate.positionMs(this.level.getGameTime()), kind, arg, target, compoundtag));
            this.sync();
            return flag;
         }
      }
   }

   public void removeShowCue(int index) {
      if (this.level != null) {
         DeckState deckstate = showDeck(this.level, this.worldPosition);
         String s = deckstate == null ? null : CueMemory.key(deckstate);
         if (s != null) {
            this.show.remove(s, index);
            this.sync();
         }
      }
   }

   public void clearShow() {
      if (this.level != null) {
         DeckState deckstate = showDeck(this.level, this.worldPosition);
         String s = deckstate == null ? null : CueMemory.key(deckstate);
         if (s != null) {
            this.show.clear(s);
            this.sync();
         }
      }
   }

   private void tickShow(Level level) {
      if (this.showOn && !this.show.isEmpty()) {
         if (this.table == null || level.getGameTime() % 40L == 0L) {
            this.table = nearestTable(level, this.worldPosition);
         }

         if (this.table != null) {
            BlockEntity d = level.getBlockEntity(this.table);
            if (d instanceof DJTableBlockEntity) {
               DJTableBlockEntity djtableblockentity = (DJTableBlockEntity)d;
               int j = djtableblockentity.loudestDeck();
               if (j < 0) {
                  return;
               }

               DeckState deckstate = djtableblockentity.deck(j);
               String s = CueMemory.key(deckstate);
               if (s == null) {
                  return;
               }

               long i = deckstate.positionMs(level.getGameTime());
               if (!s.equals(this.showKey) || i < this.showPos - 300L || i > this.showPos + 3000L) {
                  this.showKey = s;
                  this.showPos = i < 1000L ? -1L : i;
                  if (i >= 1000L) {
                     return;
                  }
               }

               for(LightShow.Cue lightshow$cue : this.show.between(s, this.showPos, i)) {
                  this.fireShow(level, lightshow$cue);
               }

               this.showPos = i;
               return;
            }
         }

      } else {
         this.showKey = null;
      }
   }

   private void fireShow(Level level, LightShow.Cue cue) {
      switch (cue.kind()) {
         case SCENE:
            AmbientMode ambientmode = AmbientMode.byId(cue.arg());
            if (ambientmode == AmbientMode.CUSTOM) {
               return;
            }

            LightGroupService.applyAmbient(level, this.worldPosition, ambientmode, this.groupConfig);
            this.ambient = ambientmode;
            this.sync();
            break;
         case STEP:
            int i = cue.arg();
            if (i >= 0 && i < 8 && this.steps[i] >= 0) {
               this.apply(i);
            }
            break;
         case LIGHTS_ON:
         case LIGHTS_OFF:
         case STROBES_ON:
         case STROBES_OFF:
            boolean flag = cue.kind() == LightShow.Kind.LIGHTS_ON || cue.kind() == LightShow.Kind.STROBES_ON;
            if (cue.target() < 0) {
               LightGroupService.setAllOn(level, this.worldPosition, flag);
            } else {
               LightGroupService.setTypeOn(level, this.worldPosition, LightType.values()[cue.target()], flag);
            }
            break;
         case COLOR:
            for(ColoredLightBlockEntity coloredlightblockentity2 : cue.target() < 0 ? LightGroupService.findLights(level, this.worldPosition, LightGroupService.range()) : LightGroupService.findLights(level, this.worldPosition, LightGroupService.range(), LightType.values()[cue.target()])) {
               coloredlightblockentity2.setColor(cue.arg());
               coloredlightblockentity2.setColorMode(ColorMode.FIXED);
               coloredlightblockentity2.commit();
            }
            break;
         case SPEED:
            for(ColoredLightBlockEntity coloredlightblockentity1 : cue.target() < 0 ? LightGroupService.findLights(level, this.worldPosition, LightGroupService.range()) : LightGroupService.findLights(level, this.worldPosition, LightGroupService.range(), LightType.values()[cue.target()])) {
               coloredlightblockentity1.setSpeed((float)cue.arg() / 100.0F);
               coloredlightblockentity1.commit();
            }
            break;
         case SNAPSHOT:
            if (cue.data() == null) {
               return;
            }

            ListTag listtag = cue.data().getList("Lights", 10);

            for(int j = 0; j < listtag.size(); ++j) {
               CompoundTag compoundtag = listtag.getCompound(j);
               BlockPos blockpos = this.worldPosition.offset(compoundtag.getInt("DX"), compoundtag.getInt("DY"), compoundtag.getInt("DZ"));
               if (level.isLoaded(blockpos)) {
                  BlockEntity blockentity = level.getBlockEntity(blockpos);
                  if (blockentity instanceof ColoredLightBlockEntity) {
                     ColoredLightBlockEntity coloredlightblockentity = (ColoredLightBlockEntity)blockentity;
                     LightConfig.load(compoundtag).applyTo(coloredlightblockentity);
                     coloredlightblockentity.commit();
                  }
               }
            }
            break;
         case PYRO:
            for(PyroMachineBlockEntity pyromachineblockentity : LightGroupService.findInArea(level, this.worldPosition, LightGroupService.range(), PyroMachineBlockEntity.class)) {
               if (cue.target() < 0 || pyromachineblockentity.pyroType().ordinal() == cue.target()) {
                  pyromachineblockentity.activate(cue.arg() > 0 ? cue.arg() : pyromachineblockentity.pyroType().defaultPulseTicks());
               }
            }
      }

   }

   private static BlockPos nearestTable(Level level, BlockPos pos) {
      BlockPos blockpos = null;
      int i = -1;
      double d0 = Double.MAX_VALUE;

      for(DJTableBlockEntity djtableblockentity : LightGroupService.findInArea(level, pos, LightGroupService.range(), DJTableBlockEntity.class)) {
         int j = djtableblockentity.loudestDeck() >= 0 ? 2 : (!djtableblockentity.deck(0).hasTrack() && !djtableblockentity.deck(1).hasTrack() ? 0 : 1);
         double d1 = SubLevels.distSq(level, djtableblockentity.getBlockPos(), pos);
         if (j > i || j == i && d1 < d0) {
            i = j;
            d0 = d1;
            blockpos = djtableblockentity.getBlockPos();
         }
      }

      return blockpos;
   }

   private void nextStep() {
      if (this.level != null && !this.level.isClientSide) {
         for(int i = 1; i <= 8; ++i) {
            int j = Math.floorMod(this.current + i, 8);
            if (this.steps[j] >= 0) {
               this.current = j;
               this.apply(j);
               this.lastAdvanceTick = this.level.getGameTime();
               this.sync();
               return;
            }
         }

      }
   }

   private void apply(int i) {
      if (this.level != null && !this.level.isClientSide) {
         if (this.steps[i] == 100) {
            LightGroupService.applyPreset(this.level, this.worldPosition, this.presetData[i], false);
            this.ambient = AmbientMode.CUSTOM;
         } else {
            AmbientMode ambientmode = AmbientMode.byId(this.steps[i]);
            LightGroupService.applyAmbient(this.level, this.worldPosition, ambientmode, this.groupConfig);
            this.ambient = ambientmode;
         }

      }
   }

   public CompoundTag getUpdateTag() {
      CompoundTag compoundtag = super.getUpdateTag();
      compoundtag.remove("SeqPresets");
      if (!this.show.isEmpty()) {
         compoundtag.put("Show", this.show.save(false));
      }

      return compoundtag;
   }

   protected void saveAdditional(CompoundTag tag) {
      super.saveAdditional(tag);
      this.lock.save(tag);
      CompoundTag compoundtag = new CompoundTag();
      compoundtag.putBoolean("On", this.groupConfig.on());
      compoundtag.putInt("Color", this.groupConfig.color());
      compoundtag.putInt("Intensity", this.groupConfig.intensity());
      compoundtag.putInt("ColorMode", this.groupConfig.colorMode().ordinal());
      compoundtag.putFloat("Speed", this.groupConfig.speed());
      compoundtag.putInt("Movement", this.groupConfig.movement().ordinal());
      compoundtag.putInt("Pattern", this.groupConfig.pattern().ordinal());
      compoundtag.putFloat("Pan", this.groupConfig.pan());
      compoundtag.putFloat("Tilt", this.groupConfig.tilt());
      compoundtag.putFloat("BeamWidth", this.groupConfig.beamWidth());
      tag.put("Group", compoundtag);
      tag.putInt("Ambient", this.ambient.ordinal());
      tag.putIntArray("SeqSteps", this.steps);
      ListTag listtag = new ListTag();
      ListTag listtag1 = new ListTag();

      for(int i = 0; i < 8; ++i) {
         listtag.add(StringTag.valueOf(this.presetNames[i]));
         ListTag listtag2 = new ListTag();

         for(ControllerPackets.ApplyPreset.Entry controllerpackets$applypreset$entry : this.presetData[i]) {
            CompoundTag compoundtag1 = controllerpackets$applypreset$entry.config().save();
            compoundtag1.putInt("Type", controllerpackets$applypreset$entry.type().ordinal());
            compoundtag1.putInt("Number", controllerpackets$applypreset$entry.number());
            listtag2.add(compoundtag1);
         }

         listtag1.add(listtag2);
      }

      tag.put("SeqPresetNames", listtag);
      tag.put("SeqPresets", listtag1);
      tag.putInt("SeqAdvance", this.advance.ordinal());
      tag.putBoolean("SeqRunning", this.running);
      tag.putInt("SeqCurrent", this.current);
      if (this.operator != null) {
         tag.putUUID("SeqOperator", this.operator);
      }

      if (!this.show.isEmpty()) {
         tag.put("Show", this.show.save());
      }

      tag.putBoolean("ShowOn", this.showOn);
   }

   public void load(CompoundTag tag) {
      super.load(tag);
      this.lock.load(tag);
      if (tag.contains("Group")) {
         CompoundTag compoundtag = tag.getCompound("Group");
         this.groupConfig = new LightConfig(compoundtag.getBoolean("On"), compoundtag.getInt("Color"), compoundtag.getInt("Intensity"), ColorMode.byId(compoundtag.getInt("ColorMode")), compoundtag.getFloat("Speed"), MovementMode.byId(compoundtag.getInt("Movement")), MovePattern.byId(compoundtag.getInt("Pattern")), compoundtag.getFloat("Pan"), compoundtag.getFloat("Tilt"), compoundtag.getFloat("BeamWidth"));
      }

      this.ambient = AmbientMode.byId(tag.getInt("Ambient"));
      if (tag.contains("SeqSteps")) {
         int[] aint = tag.getIntArray("SeqSteps");
         ListTag listtag = tag.getList("SeqPresetNames", 8);
         boolean flag = tag.contains("SeqPresets");
         ListTag listtag1 = tag.getList("SeqPresets", 9);

         for(int i = 0; i < 8; ++i) {
            this.presetNames[i] = i < listtag.size() ? listtag.getString(i) : "";
            if (flag) {
               List<ControllerPackets.ApplyPreset.Entry> list = new ArrayList<>();
               ListTag listtag2 = i < listtag1.size() ? listtag1.getList(i) : new ListTag();

               for(int j = 0; j < listtag2.size() && j < 512; ++j) {
                  CompoundTag compoundtag1 = listtag2.getCompound(j);
                  list.add(new ControllerPackets.ApplyPreset.Entry(LightType.byId(compoundtag1.getInt("Type")), compoundtag1.getInt("Number"), LightConfig.load(compoundtag1)));
               }

               this.presetData[i] = list;
            }

            int k = i < aint.length ? aint[i] : -1;
            boolean flag1 = k >= 0 && k < AmbientMode.values().length || k == 100 && (!flag || !this.presetData[i].isEmpty());
            this.steps[i] = flag1 ? k : -1;
         }
      }

      this.advance = tag.contains("SeqAdvance") ? SceneAdvance.byId(tag.getInt("SeqAdvance")) : SceneAdvance.BEATS_16;
      this.running = tag.getBoolean("SeqRunning");
      this.current = tag.contains("SeqCurrent") ? Math.max(-1, Math.min(7, tag.getInt("SeqCurrent"))) : -1;
      this.operator = tag.hasUUID("SeqOperator") ? tag.getUUID("SeqOperator") : null;
      this.show.load(tag.getList("Show", 10));
      this.showOn = tag.getBoolean("ShowOn");
   }
}
