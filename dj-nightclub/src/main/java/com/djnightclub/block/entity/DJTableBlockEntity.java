package com.djnightclub.block.entity;

import com.djnightclub.advancement.ModAdvancements;
import com.djnightclub.block.DJTableBlock;
import com.djnightclub.compat.SubLevels;
import com.djnightclub.config.DJNightclubConfig;
import com.djnightclub.dj.CueMemory;
import com.djnightclub.dj.DeckState;
import com.djnightclub.dj.QueueEntry;
import com.djnightclub.dj.QueueMode;
import com.djnightclub.dj.RepeatMode;
import com.djnightclub.dj.SamplerPad;
import com.djnightclub.network.SamplerPackets;
import com.djnightclub.registry.ModBlockEntities;
import com.djnightclub.share.ShareServer;
import com.djnightclub.share.SharedTracks;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public class DJTableBlockEntity extends SyncedBlockEntity implements LockableDesk {
   private final DeskLock lock = new DeskLock();
   public static final int DECKS = 2;
   private final DeckState[] decks = new DeckState[]{new DeckState(), new DeckState()};
   private float crossfader = 0.5F;
   private float master = 0.8F;
   private final SamplerPad.Slot[] pads = new SamplerPad.Slot[8];
   private final UUID[] heldBy;
   public static final int MAX_QUEUE = 200;
   private final List<QueueEntry> queue;
   private final List<Boolean> played;
   private QueueMode queueMode;
   private int queueCurrent;
   private int queueNext;

   public DeskLock lock() {
      return this.lock;
   }

   public DJTableBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ModBlockEntities.DJ_TABLE.get(), pos, state);
      Arrays.fill(this.pads, SamplerPad.Slot.EMPTY);
      this.heldBy = new UUID[8];
      this.queue = new ArrayList<>();
      this.played = new ArrayList<>();
      this.queueMode = QueueMode.OFF;
      this.queueCurrent = -1;
      this.queueNext = -1;
   }

   public DeckState deck(int i) {
      return this.decks[Mth.clamp(i, 0, 1)];
   }

   public float getCrossfader() {
      return this.crossfader;
   }

   public int loudestDeck() {
      int i = -1;
      float f = 0.0F;

      for(int j = 0; j < 2; ++j) {
         DeckState deckstate = this.deck(j);
         if (deckstate.isPlaying()) {
            float f1 = (float)(j == 0 ? Math.cos((double)this.crossfader * Math.PI / 2.0D) : Math.sin((double)this.crossfader * Math.PI / 2.0D));
            float f2 = deckstate.volume() * f1 * this.master;
            if (f2 > f || i < 0) {
               f = f2;
               i = j;
            }
         }
      }

      return i;
   }

   public float loudestGain() {
      int i = this.loudestDeck();
      if (i < 0) {
         return 0.0F;
      } else {
         float f = (float)(i == 0 ? Math.cos((double)this.crossfader * Math.PI / 2.0D) : Math.sin((double)this.crossfader * Math.PI / 2.0D));
         return Math.min(1.0F, this.deck(i).volume() * f * this.master);
      }
   }

   public float getMaster() {
      return this.master;
   }

   public void setCrossfader(float v) {
      this.crossfader = Float.isNaN(v) ? 0.5F : Mth.clamp(v, 0.0F, 1.0F);
   }

   public void setMaster(float v) {
      this.master = Float.isNaN(v) ? 0.8F : Mth.clamp(v, 0.0F, 1.0F);
   }

   public SamplerPad.Slot pad(int i) {
      return i >= 0 && i < this.pads.length ? this.pads[i] : SamplerPad.Slot.EMPTY;
   }

   public void setPad(int i, String name, String hash) {
      if (i >= 0 && i < this.pads.length) {
         SamplerPad.Slot samplerpad$slot = this.pads[i];
         this.pads[i] = hash.isEmpty() ? SamplerPad.Slot.EMPTY : new SamplerPad.Slot(SamplerPad.cleanName(name), hash, samplerpad$slot.volume(), samplerpad$slot.hold());
      }
   }

   public void setPadOptions(int i, int volume, boolean hold) {
      if (i >= 0 && i < this.pads.length && !this.pads[i].isEmpty()) {
         this.pads[i] = new SamplerPad.Slot(this.pads[i].name(), this.pads[i].hash(), volume, hold);
      }
   }

   public void holdPad(int i, UUID who) {
      if (i >= 0 && i < this.heldBy.length) {
         this.heldBy[i] = who;
      }

   }

   public boolean releasePad(int i, UUID who) {
      if (i >= 0 && i < this.heldBy.length && this.heldBy[i] != null && (who == null || who.equals(this.heldBy[i]))) {
         this.heldBy[i] = null;
         return true;
      } else {
         return false;
      }
   }

   private void checkHeldPads() {
      Level max = this.level;
      if (max instanceof ServerLevel serverlevel) {
         double d0 = Math.pow(Math.sqrt(DJNightclubConfig.interactDistanceSq()) + 8.0D, 2.0D);

         for(int i = 0; i < this.heldBy.length; ++i) {
            if (this.heldBy[i] != null) {
               ServerPlayer serverplayer = serverlevel.getServer().getPlayerList().getPlayer(this.heldBy[i]);
               boolean flag = serverplayer == null || serverplayer.level() != this.level || SubLevels.distSq(this.level, serverplayer.position(), this.worldPosition.getCenter()) > d0 || !this.pads[i].hold() || this.pads[i].isEmpty();
               if (flag && this.releasePad(i, (UUID)null)) {
                  SamplerPackets.broadcast(serverlevel, this.worldPosition, i, false);
               }
            }
         }

      }
   }

   public List<QueueEntry> queue() {
      return Collections.unmodifiableList(this.queue);
   }

   public boolean queuePlayed(int i) {
      return i >= 0 && i < this.played.size() && this.played.get(i);
   }

   public int queueCurrent() {
      return this.queueCurrent;
   }

   public int queueNextIndex() {
      return this.queueNext;
   }

   public Optional<QueueEntry> queueNextEntry() {
      return this.queueNext >= 0 && this.queueNext < this.queue.size() ? Optional.of(this.queue.get(this.queueNext)) : Optional.empty();
   }

   public QueueMode queueMode() {
      return this.queueMode;
   }

   public void setQueueMode(QueueMode mode) {
      this.queueMode = mode == null ? QueueMode.OFF : mode;
      this.recomputeNext();
   }

   public int queueAdd(List<QueueEntry> entries) {
      int i = 0;

      for(QueueEntry queueentry : entries) {
         if (this.queue.size() >= 200) {
            break;
         }

         this.queue.add(queueentry);
         this.played.add(false);
         ++i;
      }

      this.recomputeNext();
      return i;
   }

   public void queueRemove(int i) {
      if (i >= 0 && i < this.queue.size()) {
         this.queue.remove(i);
         this.played.remove(i);
         if (this.queueCurrent == i) {
            this.queueCurrent = -1;
         } else if (this.queueCurrent > i) {
            --this.queueCurrent;
         }

         if (this.queueNext == i) {
            this.queueNext = -1;
         } else if (this.queueNext > i) {
            --this.queueNext;
         }

         this.recomputeNext();
      }
   }

   public void queueMove(int i, int dir) {
      int j = i + Integer.signum(dir);
      if (i >= 0 && i < this.queue.size() && j >= 0 && j < this.queue.size()) {
         Collections.swap(this.queue, i, j);
         Collections.swap(this.played, i, j);
         if (this.queueCurrent == i) {
            this.queueCurrent = j;
         } else if (this.queueCurrent == j) {
            this.queueCurrent = i;
         }

         if (this.queueNext == i) {
            this.queueNext = j;
         } else if (this.queueNext == j) {
            this.queueNext = i;
         }

         if (this.queueMode != QueueMode.SHUFFLE) {
            this.queueNext = -1;
         }

         this.recomputeNext();
      }
   }

   public void queueClear() {
      this.queue.clear();
      this.played.clear();
      this.queueCurrent = this.queueNext = -1;
   }

   public void queueMarkPlayed(int i) {
      if (i >= 0 && i < this.queue.size()) {
         this.played.set(i, true);
         this.queueCurrent = i;
         if (this.queueNext == i) {
            this.queueNext = -1;
         }

         this.recomputeNext();
      }
   }

   private boolean deckHas(DeckState d, QueueEntry e) {
      return d.source() == e.source() && d.trackId().equals(e.id());
   }

   public void noteLoaded(int deck) {
      if (deck >= 0 && deck < 2 && this.queueNext >= 0 && this.queueNext < this.queue.size() && !this.played.get(this.queueNext)) {
         if (this.deckHas(this.decks[deck], this.queue.get(this.queueNext))) {
            this.queueMarkPlayed(this.queueNext);
         }

      }
   }

   public void queueRestart() {
      Collections.fill(this.played, false);
      this.queueNext = -1;
      this.recomputeNext();
   }

   private void recomputeNext() {
      int i = this.queue.size();
      if (i == 0) {
         this.queueNext = -1;
      } else if (this.queueMode != QueueMode.SHUFFLE) {
         for(int k = 0; k < i; ++k) {
            if (!this.played.get(k)) {
               this.queueNext = k;
               return;
            }
         }

         this.queueNext = this.queueMode == QueueMode.REPEAT ? 0 : -1;
      } else if (this.queueNext < 0 || this.queueNext >= i || this.played.get(this.queueNext)) {
         List<Integer> list = new ArrayList<>();

         for(int j = 0; j < i; ++j) {
            if (!this.played.get(j)) {
               list.add(j);
            }
         }

         if (list.isEmpty()) {
            for(int l = 0; l < i; ++l) {
               if (l != this.queueCurrent || i == 1) {
                  list.add(l);
               }
            }
         }

         this.queueNext = list.get(ThreadLocalRandom.current().nextInt(list.size()));
      }
   }

   public boolean loadNextFromQueue(int deck, boolean play, long gameTime) {
      this.recomputeNext();
      if (this.queueNext >= 0 && deck >= 0 && deck < 2) {
         int i = this.queueNext;
         if (this.played.get(i)) {
            Collections.fill(this.played, false);
         }

         this.played.set(i, true);
         this.queueCurrent = i;
         this.queueNext = -1;
         DeckState deckstate = this.decks[deck];
         this.queue.get(i).loadInto(deckstate);
         ShareServer.markShared(deckstate);
         if (this.level != null) {
            CueMemory.restore(this.level.getServer(), deckstate);
         }

         if (play) {
            deckstate.play(gameTime);
         }

         this.recomputeNext();
         return true;
      } else {
         return false;
      }
   }

   private void onDeckEnded(int deck, long gameTime) {
      DeckState deckstate = this.decks[deck];
      if (deckstate.repeat() == RepeatMode.ONE) {
         deckstate.play(gameTime);
      } else {
         if (deckstate.autoNext()) {
            if (this.queueNext >= 0 && this.queueNext < this.queue.size() && !this.played.get(this.queueNext) && this.deckHas(deckstate, this.queue.get(this.queueNext))) {
               this.queueMarkPlayed(this.queueNext);
            }

            this.loadNextFromQueue(deck, true, gameTime);
         }

      }
   }

   public boolean isAnyDeckPlaying() {
      return this.decks[0].isPlaying() || this.decks[1].isPlaying();
   }

   public void commit() {
      if (this.level != null && !this.level.isClientSide) {
         BlockState blockstate = this.getBlockState();
         boolean flag = this.isAnyDeckPlaying();
         if (blockstate.hasProperty(DJTableBlock.PLAYING) && blockstate.getValue(DJTableBlock.PLAYING) != flag) {
            this.level.setBlock(this.worldPosition, (BlockState)blockstate.setValue(DJTableBlock.PLAYING, flag), 3);
         }
      }

      this.sync();
   }

   public static void serverTick(Level level, BlockPos pos, BlockState state, DJTableBlockEntity be) {
      if (level.getGameTime() % 10L == 0L) {
         boolean flag = false;

         for(int i = 0; i < 2; ++i) {
            if (be.decks[i].tickEnd(level.getGameTime())) {
               flag = true;
               be.onDeckEnded(i, level.getGameTime());
            }
         }

         be.checkHeldPads();
         if (level.getGameTime() % 40L == 0L && be.isAnyDeckPlaying() && level instanceof ServerLevel) {
            ServerLevel serverlevel = (ServerLevel)level;
            ModAdvancements.checkVillagers(serverlevel, pos);
         }

         if (flag) {
            be.commit();
         }

      }
   }

   public AABB getRenderBoundingBox() {
      return (new AABB(this.worldPosition)).inflate(0.5D);
   }

   protected void saveAdditional(CompoundTag tag) {
      super.saveAdditional(tag);
      this.lock.save(tag);
      tag.put("DeckA", this.decks[0].save());
      tag.put("DeckB", this.decks[1].save());
      tag.putFloat("Crossfader", this.crossfader);
      tag.putFloat("Master", this.master);
      ListTag listtag = new ListTag();

      for(SamplerPad.Slot samplerpad$slot : this.pads) {
         CompoundTag compoundtag = new CompoundTag();
         compoundtag.putString("Name", samplerpad$slot.name());
         compoundtag.putString("Hash", samplerpad$slot.hash());
         compoundtag.putInt("Volume", samplerpad$slot.volume());
         compoundtag.putBoolean("Hold", samplerpad$slot.hold());
         listtag.add(compoundtag);
      }

      tag.put("Pads", listtag);
      ListTag listtag1 = new ListTag();

      for(int i = 0; i < this.queue.size(); ++i) {
         CompoundTag compoundtag1 = this.queue.get(i).save();
         compoundtag1.putBoolean("Played", this.played.get(i));
         listtag1.add(compoundtag1);
      }

      tag.put("Queue", listtag1);
      tag.putInt("QueueMode", this.queueMode.ordinal());
      tag.putInt("QueueCurrent", this.queueCurrent);
      tag.putInt("QueueNext", this.queueNext);
   }

   public void load(CompoundTag tag) {
      super.load(tag);
      this.lock.load(tag);
      this.decks[0].load(tag.getCompound("DeckA"));
      this.decks[1].load(tag.getCompound("DeckB"));
      this.setCrossfader(tag.contains("Crossfader") ? tag.getFloat("Crossfader") : 0.5F);
      this.setMaster(tag.contains("Master") ? tag.getFloat("Master") : 0.8F);
      ListTag listtag = tag.getList("Pads", 10);

      for(int i = 0; i < this.pads.length; ++i) {
         CompoundTag compoundtag = i < listtag.size() ? listtag.getCompound(i) : new CompoundTag();
         String s = compoundtag.getString("Hash");
         this.pads[i] = SamplerPad.Slot.EMPTY;
         this.setPad(i, compoundtag.getString("Name"), SharedTracks.isValidHash(s) ? s : "");
         this.setPadOptions(i, compoundtag.contains("Volume") ? compoundtag.getInt("Volume") : 100, compoundtag.getBoolean("Hold"));
      }

      this.queue.clear();
      this.played.clear();
      ListTag listtag1 = tag.getList("Queue", 10);

      for(int j = 0; j < listtag1.size() && this.queue.size() < 200; ++j) {
         CompoundTag compoundtag1 = listtag1.getCompound(j);
         QueueEntry.load(compoundtag1).ifPresent((entry) -> {
            this.queue.add(entry);
            this.played.add(compoundtag1.getBoolean("Played"));
         });
      }

      this.queueMode = QueueMode.byId(tag.getInt("QueueMode"));
      int k = tag.contains("QueueCurrent") ? tag.getInt("QueueCurrent") : -1;
      int l = tag.contains("QueueNext") ? tag.getInt("QueueNext") : -1;
      this.queueCurrent = k >= 0 && k < this.queue.size() ? k : -1;
      this.queueNext = l >= 0 && l < this.queue.size() ? l : -1;
      if (this.level == null || !this.level.isClientSide) {
         this.recomputeNext();
      }

   }
}
