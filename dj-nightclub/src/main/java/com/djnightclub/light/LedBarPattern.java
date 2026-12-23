package com.djnightclub.light;

import java.util.Locale;

public enum LedBarPattern {
   SOLID,
   CHASE,
   BOUNCE,
   VU,
   RAINBOW,
   TWINKLE;

   public String translationKey() {
      return "dj_nightclub.led_bar_pattern." + this.name().toLowerCase(Locale.ROOT);
   }

   public static LedBarPattern byId(int id) {
      LedBarPattern[] aledbarpattern = values();
      return id >= 0 && id < aledbarpattern.length ? aledbarpattern[id] : SOLID;
   }
}
