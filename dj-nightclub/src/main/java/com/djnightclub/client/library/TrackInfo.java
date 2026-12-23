package com.djnightclub.client.library;

import com.djnightclub.dj.TrackIds;
import java.util.Locale;

public record TrackInfo(String id, long sizeBytes, long durationMs, String title, String artist, String error) {
   public boolean playable() {
      return this.error.isEmpty();
   }

   public String format() {
      return TrackIds.extension(this.id).toUpperCase(Locale.ROOT);
   }

   public String displayName() {
      if (!this.title.isEmpty()) {
         return this.artist.isEmpty() ? this.title : this.artist + " - " + this.title;
      } else {
         return TrackIds.displayName(this.id);
      }
   }
}
