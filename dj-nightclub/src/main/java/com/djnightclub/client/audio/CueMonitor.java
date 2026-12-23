package com.djnightclub.client.audio;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;

public final class CueMonitor {
   private static final Map<BlockPos, CueMonitor.Cue[]> CUES = new ConcurrentHashMap<>();

   private CueMonitor() {
   }

   public static CueMonitor.Cue get(BlockPos table, int deck) {
      return (CUES.computeIfAbsent(table.immutable(), (p) -> {
         return new CueMonitor.Cue[]{new CueMonitor.Cue(), new CueMonitor.Cue()};
      }))[deck];
   }

   public static boolean isActive(BlockPos table, int deck) {
      CueMonitor.Cue[] acuemonitor$cue = CUES.get(table);
      return acuemonitor$cue != null && acuemonitor$cue[deck].active;
   }

   public static void activate(BlockPos table, int deck) {
      CueMonitor.Cue cuemonitor$cue = get(table, deck);
      cuemonitor$cue.track = "";
      cuemonitor$cue.playing = true;
      cuemonitor$cue.active = true;
   }

   public static long deactivate(BlockPos table, int deck) {
      CueMonitor.Cue cuemonitor$cue = get(table, deck);
      cuemonitor$cue.active = false;
      cuemonitor$cue.playing = false;
      long i = cuemonitor$cue.track.isEmpty() ? -1L : cuemonitor$cue.positionMs;
      cuemonitor$cue.track = "";
      return i;
   }

   public static void togglePlay(BlockPos table, int deck, long currentMs) {
      CueMonitor.Cue cuemonitor$cue = get(table, deck);
      cuemonitor$cue.positionMs = Math.max(0L, currentMs);
      cuemonitor$cue.playing = !cuemonitor$cue.playing;
      cuemonitor$cue.dirty = true;
   }

   public static void stop(BlockPos table, int deck) {
      CueMonitor.Cue cuemonitor$cue = get(table, deck);
      cuemonitor$cue.playing = false;
      cuemonitor$cue.positionMs = 0L;
      cuemonitor$cue.dirty = true;
   }

   public static void seek(BlockPos table, int deck, long ms) {
      CueMonitor.Cue cuemonitor$cue = get(table, deck);
      cuemonitor$cue.positionMs = Math.max(0L, ms);
      cuemonitor$cue.dirty = true;
   }

   public static void clear() {
      CUES.clear();
   }

   public static final class Cue {
      volatile boolean active;
      volatile boolean playing;
      volatile long positionMs;
      volatile boolean dirty;
      volatile String track = "";

      public boolean active() {
         return this.active;
      }

      public boolean playing() {
         return this.playing;
      }

      public long positionMs() {
         return this.positionMs;
      }
   }
}
