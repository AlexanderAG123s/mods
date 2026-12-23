package com.djnightclub.dj;

public final class SamplerPad {
   public static final int COUNT = 8;
   public static final int MAX_NAME = 20;
   public static final int MAX_SECONDS = 20;
   public static final long MAX_BYTES = 4194304L;

   private SamplerPad() {
   }

   public static String cleanName(String s) {
      if (s == null) {
         return "";
      } else {
         StringBuilder stringbuilder = new StringBuilder();

         for(int i = 0; i < s.length() && stringbuilder.length() < 20; ++i) {
            char c0 = s.charAt(i);
            if (c0 >= ' ' && c0 != 127 && c0 != 167) {
               stringbuilder.append(c0);
            }
         }

         return stringbuilder.toString().strip();
      }
   }

   public static record Slot(String name, String hash, int volume, boolean hold) {
      public static final SamplerPad.Slot EMPTY = new SamplerPad.Slot("", "");

      public Slot {
         volume = Math.max(0, Math.min(100, volume));
      }

      public Slot(String name, String hash) {
         this(name, hash, 100, false);
      }

      public boolean isEmpty() {
         return this.hash.isEmpty();
      }
   }
}
