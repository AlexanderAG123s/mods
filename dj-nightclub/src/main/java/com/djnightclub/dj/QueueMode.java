package com.djnightclub.dj;

import java.util.Locale;

public enum QueueMode {
   OFF,
   REPEAT,
   SHUFFLE;

   public String translationKey() {
      return "dj_nightclub.queue_mode." + this.name().toLowerCase(Locale.ROOT);
   }

   public QueueMode next() {
      return values()[(this.ordinal() + 1) % values().length];
   }

   public static QueueMode byId(int id) {
      return id >= 0 && id < values().length ? values()[id] : OFF;
   }
}
