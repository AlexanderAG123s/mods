package com.djnightclub.light;

public enum ColorMode {
   FIXED,
   CYCLE,
   MUSIC,
   STROBE,
   BLINK,
   MUSIC_STROBE;

   public static int blinkIntervalMs(float speed) {
      return Math.round(1000.0F / Math.max(0.05F, speed));
   }

   public static float speedForBlinkInterval(int ms) {
      return 1000.0F / (float)Math.max(1, ms);
   }

   public String translationKey() {
      return "dj_nightclub.color_mode." + this.name().toLowerCase();
   }

   public static ColorMode byId(int id) {
      ColorMode[] acolormode = values();
      return id >= 0 && id < acolormode.length ? acolormode[id] : FIXED;
   }

   public ColorMode next() {
      return values()[(this.ordinal() + 1) % values().length];
   }
}
