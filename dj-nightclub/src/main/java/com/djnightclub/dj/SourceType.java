package com.djnightclub.dj;

public enum SourceType {
   NONE,
   LOCAL_FILE,
   YOUTUBE,
   URL;

   public static SourceType byId(int id) {
      SourceType[] asourcetype = values();
      return id >= 0 && id < asourcetype.length ? asourcetype[id] : NONE;
   }
}
