package com.djnightclub.dj;

public enum PlayState {
   STOPPED,
   PLAYING,
   PAUSED;

   public static PlayState byId(int id) {
      PlayState[] aplaystate = values();
      return id >= 0 && id < aplaystate.length ? aplaystate[id] : STOPPED;
   }
}
