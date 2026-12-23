package com.djnightclub.client;

import com.djnightclub.block.entity.DJTableBlockEntity;
import com.djnightclub.client.audio.AudioEngine;
import com.djnightclub.client.audio.BeatDetector;
import com.djnightclub.client.audio.TableChannel;
import com.djnightclub.client.library.MusicLibrary;
import com.djnightclub.client.library.TrackBpm;
import com.djnightclub.config.DJNightclubConfig;
import com.djnightclub.dj.DeckAction;
import com.djnightclub.dj.DeckState;
import com.djnightclub.dj.QueueEntry;
import com.djnightclub.dj.RepeatMode;
import com.djnightclub.dj.SourceType;
import com.djnightclub.network.DeckActionPacket;
import com.djnightclub.network.MixerPacket;
import com.djnightclub.network.ModNetwork;
import com.djnightclub.network.QueuePacket;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;

public final class AutoMix {
   private static final Map<BlockPos, AutoMix.State> STATES = new HashMap<>();

   private AutoMix() {
   }

   public static AutoMix.State get(BlockPos pos) {
      return STATES.computeIfAbsent(pos.immutable(), (p) -> {
         return new AutoMix.State();
      });
   }

   public static AutoMix.State peek(BlockPos pos) {
      return STATES.get(pos);
   }

   public static boolean skip(BlockPos pos) {
      AutoMix.State automix$state = STATES.get(pos);
      if (automix$state != null && automix$state.enabled) {
         automix$state.skip = true;
         return true;
      } else {
         return false;
      }
   }

   public static boolean isFading(BlockPos pos) {
      AutoMix.State automix$state = STATES.get(pos);
      return automix$state != null && (automix$state.manualTo >= 0 || automix$state.enabled && automix$state.phase == AutoMix.Phase.FADING);
   }

   public static Component fadeToOther(BlockPos pos) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.level != null) {
         BlockEntity st = minecraft.level.getBlockEntity(pos);
         if (st instanceof DJTableBlockEntity) {
            DJTableBlockEntity djtableblockentity = (DJTableBlockEntity)st;
            AutoMix.State automix$state = get(pos);
            if (automix$state.manualTo >= 0) {
               return Component.translatable("dj_nightclub.status.fade_busy");
            }

            float f = djtableblockentity.getCrossfader();
            int i = fadeTarget(djtableblockentity.deck(0).isPlaying(), djtableblockentity.deck(1).isPlaying(), djtableblockentity.loudestDeck(), f);
            if (djtableblockentity.deck(i).source() == SourceType.NONE) {
               return Component.translatable("dj_nightclub.status.fade_empty", new Object[]{i == 0 ? "A" : "B"});
            }

            int j;
            label52: {
               j = 1 - i;
               if (i == 1) {
                  if (!(f > 0.5F)) {
                     break label52;
                  }
               } else if (!(f < 0.5F)) {
                  break label52;
               }

               f = j == 0 ? 0.0F : 1.0F;
            }

            if (djtableblockentity.deck(j).isPlaying() && !djtableblockentity.deck(i).isPlaying()) {
               matchTempo(pos, djtableblockentity, j, i);
            }

            if (!djtableblockentity.deck(i).isPlaying()) {
               ModNetwork.sendToServer(DeckActionPacket.simple(pos, i, DeckAction.PLAY));
            }

            automix$state.manualTo = i;
            automix$state.manualFrom = f;
            automix$state.manualStart = System.currentTimeMillis();
            return null;
         }
      }

      return Component.translatable("dj_nightclub.automix.no_table");
   }

   static int fadeTarget(boolean playingA, boolean playingB, int loudest, float crossfader) {
      if (playingA != playingB) {
         return playingA ? 1 : 0;
      } else if (playingA && loudest >= 0) {
         return 1 - loudest;
      } else {
         return crossfader <= 0.5F ? 1 : 0;
      }
   }

   private static void stepManual(Minecraft mc, BlockPos pos, DJTableBlockEntity table, AutoMix.State st) {
      double d0 = (double)(System.currentTimeMillis() - st.manualStart) / ((double)st.fadeSeconds * 1000.0D);
      double d1 = Mth.clamp(d0, 0.0D, 1.0D);
      d1 = d1 * d1 * (3.0D - 2.0D * d1);
      float f = st.manualTo == 0 ? 0.0F : 1.0F;
      float f1 = (float)((double)st.manualFrom + (double)(f - st.manualFrom) * d1);
      if (mc.player.tickCount - st.manualSentTick >= 2 || d0 >= 1.0D) {
         st.manualSentTick = mc.player.tickCount;
         table.setCrossfader(f1);
         ModNetwork.sendToServer(new MixerPacket(pos, table.deck(0).volume(), table.deck(1).volume(), f1, table.getMaster()));
      }

      if (d0 >= 1.0D) {
         int i = 1 - st.manualTo;
         if (table.deck(i).isPlaying()) {
            ModNetwork.sendToServer(DeckActionPacket.simple(pos, i, DeckAction.STOP));
         }

         st.manualTo = -1;
      }

   }

   private static void finishOnDisable(Minecraft mc, BlockPos pos, AutoMix.State st) {
      if (st.phase == AutoMix.Phase.FADING && st.toDeck >= 0) {
         BlockEntity target = mc.level.getBlockEntity(pos);
         if (target instanceof DJTableBlockEntity) {
            DJTableBlockEntity djtableblockentity = (DJTableBlockEntity)target;
            float f = st.toDeck == 0 ? 0.0F : 1.0F;
            djtableblockentity.setCrossfader(f);
            ModNetwork.sendToServer(new MixerPacket(pos, djtableblockentity.deck(0).volume(), djtableblockentity.deck(1).volume(), f, djtableblockentity.getMaster()));
            if (st.fromDeck >= 0 && djtableblockentity.deck(st.fromDeck).isPlaying()) {
               ModNetwork.sendToServer(DeckActionPacket.simple(pos, st.fromDeck, DeckAction.STOP));
            }
         }
      }

      st.phase = AutoMix.Phase.IDLE;
      st.prepared = "";
      st.toDeck = st.fromDeck = -1;
      st.skip = st.skipFade = false;
      st.requestedTick = -1000;
      st.status = Component.empty();
   }

   public static boolean failedHere(BlockPos pos, DJTableBlockEntity table, int deck) {
      if (table.deck(deck).source() == SourceType.YOUTUBE) {
         return false;
      } else {
         TableChannel tablechannel = AudioEngine.get().getChannel(pos);
         if (tablechannel == null) {
            return false;
         } else {
            String s = tablechannel.status(deck).error();
            return !s.isEmpty() && !s.equals("share-waiting") && !s.equals("share-downloading");
         }
      }
   }

   public static void clear() {
      STATES.clear();
   }

   public static void tick() {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.level != null && minecraft.player != null && !STATES.isEmpty()) {
         for(Map.Entry<BlockPos, AutoMix.State> entry : STATES.entrySet()) {
            AutoMix.State automix$state = entry.getValue();
            if (automix$state.manualTo >= 0) {
               BlockEntity blockentity1 = minecraft.level.getBlockEntity((BlockPos)entry.getKey());
               if (blockentity1 instanceof DJTableBlockEntity) {
                  DJTableBlockEntity djtableblockentity1 = (DJTableBlockEntity)blockentity1;
                  stepManual(minecraft, (BlockPos)entry.getKey(), djtableblockentity1, automix$state);
               } else {
                  automix$state.manualTo = -1;
               }
            } else {
               if (automix$state.enabled && !automix$state.wasEnabled) {
                  automix$state.startPending = true;
               }

               if (!automix$state.enabled && automix$state.wasEnabled) {
                  finishOnDisable(minecraft, (BlockPos)entry.getKey(), automix$state);
               }

               automix$state.wasEnabled = automix$state.enabled;
               if (automix$state.enabled) {
                  BlockEntity d = minecraft.level.getBlockEntity((BlockPos)entry.getKey());
                  if (!(d instanceof DJTableBlockEntity)) {
                     automix$state.status = Component.translatable("dj_nightclub.automix.no_table");
                  } else {
                     DJTableBlockEntity djtableblockentity = (DJTableBlockEntity)d;
                     if (!ClientScreens.lockedOut((BlockPos)entry.getKey()) && !(minecraft.player.distanceToSqr(((BlockPos)entry.getKey()).getCenter()) > DJNightclubConfig.interactDistanceSq())) {
                        if (minecraft.player.tickCount - automix$state.autoOffTick >= 20) {
                           for(int i = 0; i < 2; ++i) {
                              if (djtableblockentity.deck(i).autoNext()) {
                                 ModNetwork.sendToServer(new DeckActionPacket((BlockPos)entry.getKey(), i, DeckAction.SET_AUTONEXT, "", "", 0L));
                                 automix$state.autoOffTick = minecraft.player.tickCount;
                              }
                           }
                        }

                        step(minecraft, (BlockPos)entry.getKey(), djtableblockentity, automix$state);
                     } else {
                        automix$state.status = Component.translatable("dj_nightclub.automix.too_far");
                     }
                  }
               }
            }
         }

      }
   }

   private static Optional<QueueEntry> next(DJTableBlockEntity table) {
      return table.queueNextEntry();
   }

   private static boolean requestNext(Minecraft mc, BlockPos pos, AutoMix.State st, QueueEntry e, int deck, boolean play) {
      if (mc.player.tickCount - st.requestedTick < 40) {
         return false;
      } else {
         BlockEntity d = mc.level.getBlockEntity(pos);
         if (d instanceof DJTableBlockEntity) {
            DJTableBlockEntity djtableblockentity = (DJTableBlockEntity)d;

            for(int i = 0; i < 2; ++i) {
               DeckState deckstate = djtableblockentity.deck(i);
               if (deckstate.isPlaying() && deckstate.source() == e.source() && deckstate.trackId().equals(e.id()) && djtableblockentity.queueNextIndex() >= 0) {
                  ModNetwork.sendToServer(QueuePacket.simple(pos, QueuePacket.Op.MARK_PLAYED, djtableblockentity.queueNextIndex(), 0));
                  st.requestedTick = mc.player.tickCount;
                  return false;
               }
            }
         }

         st.requestedTick = mc.player.tickCount;
         st.prepared = e.id();
         st.toDeck = deck;
         ModNetwork.sendToServer(new QueuePacket(pos, QueuePacket.Op.LOAD_NEXT, 0, deck, play, List.of()));
         return true;
      }
   }

   private static void step(Minecraft mc, BlockPos pos, DJTableBlockEntity table, AutoMix.State st) {
      long i = mc.level.getGameTime();
      DeckState deckstate = table.deck(0);
      DeckState deckstate1 = table.deck(1);
      float f = table.getCrossfader();
      int j = !deckstate.isPlaying() || !(f <= 0.5F) && deckstate1.isPlaying() ? (deckstate1.isPlaying() ? 1 : -1) : 0;
      if (st.phase == AutoMix.Phase.FADING) {
         DeckState deckstate4 = st.fromDeck >= 0 ? table.deck(st.fromDeck) : null;
         if (deckstate4 != null && !st.skipFade && deckstate4.isPlaying() && deckstate4.durationMs() > 0L && remainingMs(deckstate4, i) > (long)st.fadeSeconds * 1000L + 3000L) {
            table.setCrossfader(st.fadeFrom);
            ModNetwork.sendToServer(new MixerPacket(pos, deckstate.volume(), deckstate1.volume(), st.fadeFrom, table.getMaster()));
            ModNetwork.sendToServer(DeckActionPacket.simple(pos, st.toDeck, DeckAction.PAUSE));
            ModNetwork.sendToServer(new DeckActionPacket(pos, st.toDeck, DeckAction.SEEK, "", "", 0L));
            st.phase = AutoMix.Phase.PLAYING;
            st.status = Component.translatable("dj_nightclub.automix.cancelled");
         } else {
            double d1 = (double)(System.currentTimeMillis() - st.fadeStart) / ((double)st.fadeSeconds * 1000.0D);
            double d0 = Mth.clamp(d1, 0.0D, 1.0D);
            d0 = d0 * d0 * (3.0D - 2.0D * d0);
            float f1 = st.toDeck == 0 ? 0.0F : 1.0F;
            float f2 = (float)((double)st.fadeFrom + (double)(f1 - st.fadeFrom) * d0);
            if (mc.player.tickCount - st.lastSentTick >= 2 || d1 >= 1.0D) {
               st.lastSentTick = mc.player.tickCount;
               table.setCrossfader(f2);
               ModNetwork.sendToServer(new MixerPacket(pos, deckstate.volume(), deckstate1.volume(), f2, table.getMaster()));
            }

            st.status = Component.translatable("dj_nightclub.automix.fading", new Object[]{Math.round(d0 * 100.0D)});
            if (d1 >= 1.0D) {
               if (deckstate4 != null && deckstate4.isPlaying()) {
                  ModNetwork.sendToServer(DeckActionPacket.simple(pos, st.fromDeck, DeckAction.STOP));
               }

               st.phase = AutoMix.Phase.PLAYING;
               st.prepared = "";
               st.toDeck = -1;
               st.fromDeck = -1;
               st.skipFade = false;
               st.requestedTick = -1000;
            }

         }
      } else if (j >= 0 || st.startPending || st.skip || st.lastRemaining <= 1500L || !st.prepared.isEmpty() && deckstate.trackId().equals(st.prepared)) {
         if (j < 0) {
            st.startPending = false;
            st.lastRemaining = Long.MAX_VALUE;
            if (!st.prepared.isEmpty() && deckstate.trackId().equals(st.prepared)) {
               st.status = Component.translatable("dj_nightclub.automix.loading");
               if (mc.player.tickCount - st.requestedTick >= 40) {
                  ModNetwork.sendToServer(DeckActionPacket.simple(pos, 0, DeckAction.PLAY));
                  st.requestedTick = mc.player.tickCount;
               }

            } else {
               Optional<QueueEntry> optional1 = next(table);
               st.skip = false;
               if (optional1.isEmpty()) {
                  st.status = Component.translatable("dj_nightclub.automix.empty");
                  st.phase = AutoMix.Phase.IDLE;
               } else if (!requestNext(mc, pos, st, optional1.get(), 0, true)) {
                  st.status = Component.translatable("dj_nightclub.automix.loading");
               } else {
                  table.setCrossfader(0.0F);
                  ModNetwork.sendToServer(new MixerPacket(pos, deckstate.volume(), deckstate1.volume(), 0.0F, table.getMaster()));
                  st.phase = AutoMix.Phase.PLAYING;
                  st.status = Component.translatable("dj_nightclub.automix.started", new Object[]{optional1.get().displayName()});
               }
            }
         } else {
            DeckState deckstate2 = table.deck(j);
            int k = 1 - j;
            long l = remainingMs(deckstate2, i);
            long i1 = (long)st.fadeSeconds * 1000L;
            int j1 = table.queueNextIndex();
            Optional<QueueEntry> optional = next(table);
            if (optional.isPresent() && !table.queuePlayed(j1) && deckstate2.source() == optional.get().source() && deckstate2.trackId().equals(optional.get().id()) && mc.player.tickCount - st.markTick >= 40) {
               st.markTick = mc.player.tickCount;
               ModNetwork.sendToServer(QueuePacket.simple(pos, QueuePacket.Op.MARK_PLAYED, j1, 0));
            }

            st.startPending = false;
            st.lastRemaining = l;
            if (st.toDeck == j) {
               st.prepared = "";
               st.toDeck = -1;
            }

            if (deckstate2.repeat() == RepeatMode.ONE && !st.skip) {
               st.status = Component.translatable("dj_nightclub.automix.repeating", new Object[]{deckstate2.displayName()});
            } else if (st.prepared.isEmpty()) {
               if (l > i1 + 6000L && !st.skip) {
                  Optional<QueueEntry> optional3 = next(table);
                  st.status = optional3.isEmpty() ? Component.translatable("dj_nightclub.automix.last") : Component.translatable("dj_nightclub.automix.next_in", new Object[]{optional3.get().displayName(), formatTime(l - i1)});
               } else {
                  Optional<QueueEntry> optional2 = next(table);
                  if (optional2.isEmpty()) {
                     st.skip = false;
                     st.status = Component.translatable("dj_nightclub.automix.last");
                     return;
                  }

                  if (table.deck(k).isPlaying()) {
                     st.status = Component.translatable("dj_nightclub.automix.other_busy", new Object[]{k == 0 ? "A" : "B"});
                     return;
                  }

                  requestNext(mc, pos, st, optional2.get(), k, false);
               }

            } else {
               DeckState deckstate3 = table.deck(st.toDeck);
               if (deckstate3.trackId().equals(st.prepared) && failedHere(pos, table, st.toDeck)) {
                  st.status = Component.translatable("dj_nightclub.automix.skip_failed", new Object[]{deckstate3.displayName()});
                  st.prepared = "";
                  st.requestedTick = -1000;
               } else if (!deckstate3.trackId().equals(st.prepared)) {
                  st.status = Component.translatable("dj_nightclub.automix.loading");
                  if (mc.player.tickCount - st.requestedTick >= 60) {
                     st.prepared = "";
                  }

               } else {
                  if (l > i1 && !st.skip) {
                     st.status = Component.translatable("dj_nightclub.automix.next_in", new Object[]{deckstate3.displayName(), formatTime(l - i1)});
                  } else {
                     matchTempo(pos, table, j, st.toDeck);
                     ModNetwork.sendToServer(DeckActionPacket.simple(pos, st.toDeck, DeckAction.PLAY));
                     st.phase = AutoMix.Phase.FADING;
                     st.fromDeck = j;
                     st.skipFade = st.skip;
                     st.skip = false;
                     st.fadeStart = System.currentTimeMillis();
                     st.fadeFrom = f;
                  }

               }
            }
         }
      } else {
         st.status = Component.translatable("dj_nightclub.automix.paused");
      }
   }

   private static long remainingMs(DeckState d, long now) {
      return d.durationMs() <= 0L ? Long.MAX_VALUE : Math.round((double)(d.durationMs() - d.positionMs(now)) / (double)Math.max(0.1F, d.tempo()));
   }

   private static void matchTempo(BlockPos pos, DJTableBlockEntity table, int live, int incoming) {
      Optional<BeatDetector.Result> optional = MusicLibrary.get().find(table.deck(live).trackId()).flatMap(TrackBpm::get);
      Optional<BeatDetector.Result> optional1 = MusicLibrary.get().find(table.deck(incoming).trackId()).flatMap(TrackBpm::get);
      float f = 1.0F;
      if (optional.isPresent() && optional1.isPresent()) {
         double d0 = (double)(optional.get().bpm() * table.deck(live).tempo() / optional1.get().bpm());
         if (Math.abs(d0 - 1.0D) <= 0.06D) {
            f = (float)d0;
         }
      }

      ModNetwork.sendToServer(new DeckActionPacket(pos, incoming, DeckAction.SET_TEMPO, "", "", (long)Math.round(f * 10000.0F)));
   }

   private static String formatTime(long ms) {
      long i = Math.max(0L, ms) / 1000L;
      return i / 60L + ":" + String.format("%02d", i % 60L);
   }

   public static enum Phase {
      IDLE,
      PLAYING,
      FADING;
   }

   public static final class State {
      public boolean enabled;
      public int fadeSeconds = 8;
      public AutoMix.Phase phase = AutoMix.Phase.IDLE;
      int toDeck = -1;
      String prepared = "";
      int requestedTick = -1000;
      int fromDeck = -1;
      boolean skip;
      boolean skipFade;
      boolean wasEnabled;
      boolean startPending;
      long lastRemaining = Long.MAX_VALUE;
      int markTick = -1000;
      int autoOffTick = -1000;
      int manualTo = -1;
      float manualFrom;
      long manualStart;
      int manualSentTick;
      long fadeStart;
      float fadeFrom;
      int lastSentTick;
      public Component status = Component.empty();
   }
}
