package com.djnightclub.dj;

public enum DeckFx {
   NONE,
   ECHO,
   FLANGER,
   REVERB,
   GATE,
   CRUSH,
   PHASER;

   public String translationKey() {
      return "dj_nightclub.fx." + this.name().toLowerCase();
   }

   public static DeckFx byId(int id) {
      DeckFx[] adeckfx = values();
      return id >= 0 && id < adeckfx.length ? adeckfx[id] : NONE;
   }

   public DeckFx next() {
      return values()[(this.ordinal() + 1) % values().length];
   }
}
