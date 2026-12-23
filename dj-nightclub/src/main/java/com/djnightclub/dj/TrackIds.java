package com.djnightclub.dj;

import java.util.Locale;
import java.util.Set;

public final class TrackIds {
   public static final int MAX_LENGTH = 255;
   public static final Set<String> SUPPORTED_EXTENSIONS = Set.of("ogg", "wav", "mp3");

   private TrackIds() {
   }

   public static boolean isValid(String id) {
      if (id != null && !id.isEmpty() && id.length() <= 255) {
         if (!id.startsWith("/") && !id.startsWith("\\") && !id.contains("\\") && !id.contains(":")) {
            for(int i = 0; i < id.length(); ++i) {
               char c0 = id.charAt(i);
               if (c0 < ' ' || c0 == 127 || c0 == '<' || c0 == '>' || c0 == '"' || c0 == '|' || c0 == '?' || c0 == '*') {
                  return false;
               }
            }

            for(String s : id.split("/", -1)) {
               if (s.isEmpty() || s.equals(".") || s.equals("..")) {
                  return false;
               }
            }

            return SUPPORTED_EXTENSIONS.contains(extension(id));
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static String extension(String name) {
      int i = name.lastIndexOf(46);
      return i < 0 ? "" : name.substring(i + 1).toLowerCase(Locale.ROOT);
   }

   public static String displayName(String id) {
      if (id != null && !id.isEmpty()) {
         String s = id.substring(id.lastIndexOf(47) + 1);
         int i = s.lastIndexOf(46);
         return i > 0 ? s.substring(0, i) : s;
      } else {
         return "";
      }
   }
}
