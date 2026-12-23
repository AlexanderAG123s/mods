package com.djnightclub.dj;

import java.util.Locale;

public enum RepeatMode {
   OFF,
   ONE;

   public String translationKey() {
      return "dj_nightclub.repeat." + this.name().toLowerCase(Locale.ROOT);
   }

   public RepeatMode next() {
      return values()[(this.ordinal() + 1) % values().length];
   }

   public static RepeatMode byId(int id) {
      RepeatMode[] arepeatmode = values();
      return id >= 0 && id < arepeatmode.length ? arepeatmode[id] : OFF;
   }
}
