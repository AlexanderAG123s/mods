package com.djnightclub.dj;

public final class MusicKey {
   public static final int UNKNOWN = -1;
   private static final String[] NAMES = new String[]{"C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B"};

   private MusicKey() {
   }

   public static boolean known(int key) {
      return key >= 0 && key < 24;
   }

   public static boolean minor(int key) {
      return key >= 12;
   }

   public static int camelotNumber(int key) {
      if (!known(key)) {
         return 0;
      } else {
         int i = key % 12;
         int j = minor(key) ? (i + 3) % 12 : i;
         return (j * 7 + 7) % 12 + 1;
      }
   }

   public static String camelot(int key) {
      return known(key) ? camelotNumber(key) + (minor(key) ? "A" : "B") : "";
   }

   public static String name(int key) {
      return known(key) ? NAMES[key % 12] + (minor(key) ? "m" : "") : "";
   }

   public static boolean compatible(int a, int b) {
      if (known(a) && known(b)) {
         int i = camelotNumber(a);
         int j = camelotNumber(b);
         if (minor(a) != minor(b)) {
            return i == j;
         } else {
            int k = Math.floorMod(i - j, 12);
            return k == 0 || k == 1 || k == 11;
         }
      } else {
         return false;
      }
   }
}
