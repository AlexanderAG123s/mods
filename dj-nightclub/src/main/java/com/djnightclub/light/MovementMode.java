package com.djnightclub.light;

public enum MovementMode {
   STATIC,
   AUTO,
   MUSIC;

   public String translationKey() {
      return "dj_nightclub.movement." + this.name().toLowerCase();
   }

   public static MovementMode byId(int id) {
      MovementMode[] amovementmode = values();
      return id >= 0 && id < amovementmode.length ? amovementmode[id] : AUTO;
   }

   public MovementMode next() {
      return values()[(this.ordinal() + 1) % values().length];
   }
}
