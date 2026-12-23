package com.djnightclub.dj;

import com.djnightclub.share.SharedTracks;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;

public record QueueEntry(SourceType source, String id, String hash, long durationMs, String title) {
   public static final long MAX_DURATION_MS = 86400000L;

   public static Optional<QueueEntry> of(SourceType source, String id, String hash, long durationMs, String title) {
      if (source != null && id != null) {
         boolean flag1;
         switch (source) {
            case LOCAL_FILE:
               flag1 = TrackIds.isValid(id);
               break;
            case URL:
               flag1 = AudioUrls.isValid(id);
               break;
            case YOUTUBE:
               flag1 = YouTubeLinks.isValidVideoId(id);
               break;
            default:
               flag1 = false;
         }

         boolean flag = flag1;
         if (!flag) {
            return Optional.empty();
         } else {
            String s = source == SourceType.LOCAL_FILE && hash != null && SharedTracks.isValidHash(hash) ? hash : "";
            long i = Math.max(0L, Math.min(durationMs, 86400000L));
            return Optional.of(new QueueEntry(source, id, s, i, YouTubeLinks.sanitizeTitle(title == null ? "" : title)));
         }
      } else {
         return Optional.empty();
      }
   }

   public static Optional<QueueEntry> fromDeck(DeckState d) {
      return d.isLive() ? Optional.empty() : of(d.source(), d.trackId(), d.hash(), d.durationMs(), d.title());
   }

   public void loadInto(DeckState d) {
      switch (this.source) {
         case LOCAL_FILE:
            d.loadLocal(this.id, this.durationMs, this.hash);
            break;
         case URL:
            d.loadUrl(this.id, this.title, this.durationMs, false);
            break;
         case YOUTUBE:
            d.loadYouTube(this.id, this.title);
            d.setDuration(this.durationMs);
      }

   }

   public String displayName() {
      if (!this.title.isEmpty()) {
         return this.title;
      } else {
         return this.source == SourceType.LOCAL_FILE ? TrackIds.displayName(this.id) : (this.source == SourceType.URL ? AudioUrls.defaultTitle(this.id) : this.id);
      }
   }

   public CompoundTag save() {
      CompoundTag compoundtag = new CompoundTag();
      compoundtag.putInt("Source", this.source.ordinal());
      compoundtag.putString("Id", this.id);
      compoundtag.putString("Hash", this.hash);
      compoundtag.putLong("Duration", this.durationMs);
      compoundtag.putString("Title", this.title);
      return compoundtag;
   }

   public static Optional<QueueEntry> load(CompoundTag t) {
      return of(SourceType.byId(t.getInt("Source")), t.getString("Id"), t.getString("Hash"), t.getLong("Duration"), t.getString("Title"));
   }

   public void write(FriendlyByteBuf buf) {
      buf.writeVarInt(this.source.ordinal());
      buf.writeUtf(this.id, 1000);
      buf.writeUtf(this.hash, 64);
      buf.writeVarLong(this.durationMs);
      buf.writeUtf(this.title, 256);
   }

   public static Optional<QueueEntry> read(FriendlyByteBuf buf) {
      return of(SourceType.byId(buf.readVarInt()), buf.readUtf(1000), buf.readUtf(64), buf.readVarLong(), buf.readUtf(256));
   }
}
