package com.djnightclub.dj;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Optional;

public final class AudioUrls {
   public static final int MAX_LENGTH = 1000;

   private AudioUrls() {
   }

   public static Optional<String> normalize(String input) {
      if (input == null) {
         return Optional.empty();
      } else {
         String s = input.trim();
         if (!s.isEmpty() && s.length() <= 1000) {
            for(int i = 0; i < s.length(); ++i) {
               char c0 = s.charAt(i);
               if (c0 <= ' ' || c0 == 127 || c0 == 167 || c0 == '\\') {
                  return Optional.empty();
               }
            }

            if (!s.contains("://")) {
               s = "https://" + s;
            }

            try {
               URI uri = new URI(s);
               String s5 = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
               if (!s5.equals("http") && !s5.equals("https")) {
                  return Optional.empty();
               } else if (uri.getRawUserInfo() != null) {
                  return Optional.empty();
               } else {
                  String s1 = uri.getHost();
                  if (s1 != null && !s1.isEmpty()) {
                     s1 = s1.toLowerCase(Locale.ROOT);
                     if (isBlockedHost(s1)) {
                        return Optional.empty();
                     } else {
                        int j = uri.getPort();
                        if (j != 0 && j <= 65535) {
                           String s2 = uri.getRawPath() != null && !uri.getRawPath().isEmpty() ? uri.getRawPath() : "/";
                           String s3 = uri.getRawQuery();
                           String s4 = s5 + "://" + s1 + (j > 0 ? ":" + j : "") + s2 + (s3 != null ? "?" + s3 : "");
                           if (s4.length() > 1000) {
                              return Optional.empty();
                           } else {
                              new URI(s4);
                              return Optional.of(s4);
                           }
                        } else {
                           return Optional.empty();
                        }
                     }
                  } else {
                     return Optional.empty();
                  }
               }
            } catch (Exception exception) {
               return Optional.empty();
            }
         } else {
            return Optional.empty();
         }
      }
   }

   public static boolean isValid(String url) {
      return url != null && normalize(url).map(url::equals).orElse(false);
   }

   public static String host(String url) {
      try {
         String s = (new URI(url)).getHost();
         if (s == null) {
            return "";
         } else {
            s = s.toLowerCase(Locale.ROOT);
            return s.startsWith("[") && s.endsWith("]") ? s.substring(1, s.length() - 1) : s;
         }
      } catch (Exception exception) {
         return "";
      }
   }

   public static boolean isBlockedHost(String host) {
      String s = host.toLowerCase(Locale.ROOT);
      return matches(s, "youtube.com") || matches(s, "youtu.be") || matches(s, "googlevideo.com") || matches(s, "youtube-nocookie.com") || matches(s, "ytimg.com");
   }

   public static boolean isYouTube(String input) {
      if (YouTubeLinks.extractVideoId(input).isPresent()) {
         return true;
      } else {
         String s = input == null ? "" : input.trim();
         if (!s.contains("://")) {
            s = "https://" + s;
         }

         try {
            String s1 = (new URI(s)).getHost();
            return s1 != null && isBlockedHost(s1);
         } catch (Exception exception) {
            return false;
         }
      }
   }

   private static boolean matches(String host, String domain) {
      return host.equals(domain) || host.endsWith("." + domain);
   }

   public static String defaultTitle(String url) {
      try {
         URI uri = new URI(url);
         String s = uri.getRawPath() == null ? "" : uri.getRawPath();
         int i = s.lastIndexOf(47);
         String s1 = URLDecoder.decode(s.substring(i + 1), StandardCharsets.UTF_8);
         int j = s1.lastIndexOf(46);
         if (j > 0) {
            s1 = s1.substring(0, j);
         }

         s1 = YouTubeLinks.sanitizeTitle(s1.replace('_', ' ').trim());
         return s1.isEmpty() ? host(url) : s1;
      } catch (Exception exception) {
         return host(url);
      }
   }
}
