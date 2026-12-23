package com.djnightclub.dj;

import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class SpotifyLinks {
   private static final Pattern URL_PATTERN = Pattern.compile(
      "(?:https?://)?open\\.spotify\\.com/(?:intl-[a-zA-Z-]+/)?(?:embed/)?(track|playlist|album)/([A-Za-z0-9]{22})(?:[/?#].*)?",
      Pattern.CASE_INSENSITIVE
   );
   private static final Pattern URI_PATTERN = Pattern.compile(
      "spotify:(track|playlist|album):([A-Za-z0-9]{22})",
      Pattern.CASE_INSENSITIVE
   );

   private SpotifyLinks() {
   }

   public static boolean isSpotify(String input) {
      return parse(input).isPresent();
   }

   public static Optional<SpotifyLinks.Ref> parse(String input) {
      if (input == null) {
         return Optional.empty();
      }
      String s = input.trim();
      if (s.isEmpty() || s.length() > 1000) {
         return Optional.empty();
      }

      Matcher m = URL_PATTERN.matcher(s);
      if (m.matches()) {
         return Optional.of(new Ref(Kind.fromPath(m.group(1)), m.group(2)));
      }

      Matcher m2 = URI_PATTERN.matcher(s);
      if (m2.matches()) {
         return Optional.of(new Ref(Kind.fromPath(m2.group(1)), m2.group(2)));
      }

      return Optional.empty();
   }

   public enum Kind {
      TRACK("track"),
      PLAYLIST("playlist"),
      ALBUM("album");

      public final String path;

      Kind(String path) {
         this.path = path;
      }

      static Kind fromPath(String p) {
         return switch (p.toLowerCase(Locale.ROOT)) {
            case "playlist" -> PLAYLIST;
            case "album" -> ALBUM;
            default -> TRACK;
         };
      }
   }

   public static record Ref(Kind kind, String id) {
      public String embedUrl() {
         return "https://open.spotify.com/embed/" + this.kind.path + "/" + this.id;
      }

      public String openUrl() {
         return "https://open.spotify.com/" + this.kind.path + "/" + this.id;
      }
   }
}
