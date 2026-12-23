package com.djnightclub.light;

public enum SceneAdvance {
   BEATS_4(4),
   BEATS_8(8),
   BEATS_16(16),
   BEATS_32(32),
   TRACK(0),
   DROP(0);

   private final int beats;

   private SceneAdvance(int beats) {
      this.beats = beats;
   }

   public int beats() {
      return this.beats;
   }

   public String translationKey() {
      return "dj_nightclub.scene_advance." + this.name().toLowerCase();
   }

   public static SceneAdvance byId(int id) {
      SceneAdvance[] asceneadvance = values();
      return id >= 0 && id < asceneadvance.length ? asceneadvance[id] : BEATS_16;
   }
}
