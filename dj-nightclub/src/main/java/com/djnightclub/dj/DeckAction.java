package com.djnightclub.dj;

public enum DeckAction {
   PLAY,
   PAUSE,
   STOP,
   SEEK,
   LOAD_LOCAL,
   LOAD_YOUTUBE,
   EJECT,
   LOAD_URL,
   SET_TEMPO,
   LOOP,
   CUE_SET,
   CUE_CLEAR,
   CUE_JUMP,
   BEAT_GRID,
   SET_REPEAT,
   SET_AUTONEXT,
   SET_DURATION;

   public static DeckAction byId(int id) {
      DeckAction[] adeckaction = values();
      return id >= 0 && id < adeckaction.length ? adeckaction[id] : STOP;
   }
}
