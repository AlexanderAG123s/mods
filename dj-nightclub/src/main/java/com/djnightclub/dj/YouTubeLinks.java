package com.djnightclub.dj;

import java.net.URI;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

public final class YouTubeLinks {
   private static final Pattern VIDEO_ID = Pattern.compile("[A-Za-z0-9_-]{11}");
   public static final int MAX_TITLE_LENGTH = 200;

   private YouTubeLinks() {
   }

   public static Optional<String> extractVideoId(String input) {
      if (input == null) {
         return Optional.empty();
      } else {
         String s = input.trim();
         if (s.length() > 300) {
            return Optional.empty();
         } else if (VIDEO_ID.matcher(s).matches()) {
            return Optional.of(s);
         } else {
            if (!s.contains("://")) {
               s = "https://" + s;
            }

            try {
               URI uri = new URI(s);
               String s1 = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
               if (!s1.equals("https") && !s1.equals("http")) {
                  return Optional.empty();
               }

               String s2 = uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.ROOT);
               String s3 = uri.getPath() == null ? "" : uri.getPath();
               String s4 = null;
               if (s2.equals("youtu.be")) {
                  s4 = firstSegment(s3);
               } else if (s2.equals("youtube.com") || s2.equals("www.youtube.com") || s2.equals("m.youtube.com") || s2.equals("music.youtube.com")) {
                  if (s3.equals("/watch")) {
                     s4 = queryParam(uri.getRawQuery(), "v");
                  } else if (s3.startsWith("/shorts/") || s3.startsWith("/embed/") || s3.startsWith("/live/")) {
                     s4 = firstSegment(s3.substring(s3.indexOf(47, 1)));
                  }
               }

               if (s4 != null && VIDEO_ID.matcher(s4).matches()) {
                  return Optional.of(s4);
               }
            } catch (Exception exception) {
            }

            return Optional.empty();
         }
      }
   }

   public static String watchUrl(String videoId) {
      return "https://www.youtube.com/watch?v=" + videoId;
   }

   public static boolean isValidVideoId(String id) {
      return id != null && VIDEO_ID.matcher(id).matches();
   }

   private static String firstSegment(String path) {
      if (path == null) {
         return null;
      } else {
         String s = path.startsWith("/") ? path.substring(1) : path;
         int i = s.indexOf(47);
         return i >= 0 ? s.substring(0, i) : s;
      }
   }

   private static String queryParam(String rawQuery, String key) {
      if (rawQuery == null) {
         return null;
      } else {
         for(String s : rawQuery.split("&")) {
            int i = s.indexOf(61);
            if (i > 0 && s.substring(0, i).equals(key)) {
               return s.substring(i + 1);
            }
         }

         return null;
      }
   }

   public static String sanitizeTitle(String title) {
      if (title == null) {
         return "";
      } else {
         StringBuilder stringbuilder = new StringBuilder();

         for(int i = 0; i < title.length() && stringbuilder.length() < 200; ++i) {
            char c0 = title.charAt(i);
            if (c0 >= ' ' && c0 != 127 && c0 != 167) {
               stringbuilder.append(c0);
            }
         }

         return stringbuilder.toString();
      }
   }
}
