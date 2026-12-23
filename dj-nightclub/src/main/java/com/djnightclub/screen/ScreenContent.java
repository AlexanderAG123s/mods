package com.djnightclub.screen;

import com.djnightclub.dj.AudioUrls;
import com.djnightclub.dj.YouTubeLinks;
import com.djnightclub.share.SharedTracks;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Random;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

public record ScreenContent(boolean on, ScreenContent.Mode mode, List<ScreenContent.Image> images, ScreenContent.Fit fit, ScreenContent.Advance advance, int seconds, int beats, int brightness, String text, int textColor, int textSpeed, long countdownEnd, String countdownLabel, ScreenContent.Image video, long slideStart, boolean shuffle, String folder, List<ScreenContent.Image> folderItems, boolean paused, long pausedAt, long pauseOffset, int chroma, int chromaColor, int chromaTolerance, int labelColor, int textFx, int labelFx, boolean pulse) {
   public static final int FX_FIXED = 0;
   public static final int FX_MUSIC = 1;
   public static final int FX_CYCLE = 2;
   public static final int MAX_IMAGES = 32;
   public static final int MAX_FOLDER = 64;
   public static final int MAX_TEXT = 64;
   public static final int MAX_LABEL = 32;
   public static final int TRANSPARENT = -1;
   private static final String[] IMAGE_EXT = new String[]{".png", ".jpg", ".jpeg", ".gif"};
   private static final String[] VIDEO_EXT = new String[]{".mp4", ".webm", ".mkv", ".mov", ".m4v"};
   public static final ScreenContent DEFAULT = new ScreenContent(true, ScreenContent.Mode.TEXT, List.of(), ScreenContent.Fit.COVER, ScreenContent.Advance.SECONDS, 8, 8, 100, "DJ NIGHTCLUB", 16722120, 4, 0L, "", (ScreenContent.Image)null, 0L, false, "", List.of(), false, 0L, 0L, 0, 0, 40, 16777215, 0, 0, true);

   private static boolean endsWithAny(String s, String[] ext) {
      String lower = s.toLowerCase(Locale.ROOT);

      for(String s1 : ext) {
         if (lower.endsWith(s1)) {
            return true;
         }
      }

      return false;
   }

   public static boolean isVideoName(String name) {
      return endsWithAny(name, VIDEO_EXT);
   }

   public static boolean isMediaName(String name) {
      return endsWithAny(name, IMAGE_EXT) || endsWithAny(name, VIDEO_EXT);
   }

   public ScreenContent.Builder edit() {
      return new ScreenContent.Builder(this);
   }

   private static ListTag list(List<ScreenContent.Image> l) {
      ListTag listtag = new ListTag();

      for(ScreenContent.Image screencontent$image : l) {
         listtag.add(screencontent$image.save());
      }

      return listtag;
   }

   private static List<ScreenContent.Image> readList(CompoundTag t, String key, int max) {
      List<ScreenContent.Image> list = new ArrayList<>();
      ListTag listtag = t.getList(key, 10);

      for(int i = 0; i < listtag.size() && list.size() < max; ++i) {
         ScreenContent.Image.load(listtag.getCompound(i)).ifPresent(list::add);
      }

      return List.copyOf(list);
   }

   public CompoundTag save() {
      CompoundTag compoundtag = new CompoundTag();
      compoundtag.putBoolean("On", this.on);
      compoundtag.putInt("Mode", this.mode.ordinal());
      compoundtag.put("Images", list(this.images));
      compoundtag.putInt("Fit", this.fit.ordinal());
      compoundtag.putInt("Advance", this.advance.ordinal());
      compoundtag.putInt("Seconds", this.seconds);
      compoundtag.putInt("Beats", this.beats);
      compoundtag.putInt("Brightness", this.brightness);
      compoundtag.putString("Text", this.text);
      compoundtag.putInt("TextColor", this.textColor);
      compoundtag.putInt("TextSpeed", this.textSpeed);
      compoundtag.putLong("CountdownEnd", this.countdownEnd);
      compoundtag.putString("CountdownLabel", this.countdownLabel);
      compoundtag.putInt("LabelColor", this.labelColor);
      compoundtag.putInt("TextFx", this.textFx);
      compoundtag.putInt("LabelFx", this.labelFx);
      compoundtag.putBoolean("Pulse", this.pulse);
      if (this.video != null) {
         compoundtag.put("VideoItem", this.video.save());
      }

      compoundtag.putLong("SlideStart", this.slideStart);
      compoundtag.putBoolean("Shuffle", this.shuffle);
      compoundtag.putString("Folder", this.folder);
      compoundtag.put("FolderItems", list(this.folderItems));
      compoundtag.putBoolean("Paused", this.paused);
      compoundtag.putLong("PausedAt", this.pausedAt);
      compoundtag.putLong("PauseOffset", this.pauseOffset);
      compoundtag.putInt("Chroma", this.chroma);
      compoundtag.putInt("ChromaColor", this.chromaColor);
      compoundtag.putInt("ChromaTolerance", this.chromaTolerance);
      return compoundtag;
   }

   public static Optional<String> normalizeVideo(String input) {
      Optional<String> optional = YouTubeLinks.extractVideoId(input);
      return optional.isPresent() ? Optional.of(YouTubeLinks.watchUrl(optional.get())) : AudioUrls.normalize(input);
   }

   public static boolean isValidVideo(String url) {
      return url != null && !url.isEmpty() && normalizeVideo(url).map(url::equals).orElse(false);
   }

   public static boolean isValidFolder(String f) {
      return f.isEmpty() || f.length() <= 100 && !f.startsWith("/") && !f.contains("\\") && !f.contains("..") && !f.contains(":");
   }

   public static ScreenContent load(CompoundTag t) {
      if (!t.contains("Mode")) {
         return DEFAULT;
      } else {
         ScreenContent.Image screencontent$image = null;
         if (t.contains("VideoItem")) {
            screencontent$image = ScreenContent.Image.load(t.getCompound("VideoItem")).orElse((ScreenContent.Image)null);
         } else if (isValidVideo(t.getString("Video"))) {
            screencontent$image = new ScreenContent.Image(true, t.getString("Video"), "");
         }

         String s = clean(t.getString("Folder"), 100);
         int i = t.getInt("ChromaColor");
         return new ScreenContent(t.getBoolean("On"), ScreenContent.Mode.byId(t.getInt("Mode")), readList(t, "Images", 32), ScreenContent.Fit.byId(t.getInt("Fit")), ScreenContent.Advance.byId(t.getInt("Advance")), clamp(t.getInt("Seconds"), 1, 120), clamp(t.getInt("Beats"), 1, 32), clamp(t.getInt("Brightness"), 10, 100), clean(t.getString("Text"), 64), t.getInt("TextColor") & 16777215, clamp(t.getInt("TextSpeed"), 0, 10), Math.max(0L, t.getLong("CountdownEnd")), clean(t.getString("CountdownLabel"), 32), screencontent$image, Math.max(0L, t.getLong("SlideStart")), t.getBoolean("Shuffle"), isValidFolder(s) ? s : "", readList(t, "FolderItems", 64), t.getBoolean("Paused"), Math.max(0L, t.getLong("PausedAt")), Math.max(0L, t.getLong("PauseOffset")), clamp(t.getInt("Chroma"), 0, 2), i == -1 ? -1 : i & 16777215, t.contains("ChromaTolerance") ? clamp(t.getInt("ChromaTolerance"), 5, 100) : 40, t.contains("LabelColor") ? t.getInt("LabelColor") & 16777215 : 16777215, clamp(t.getInt("TextFx"), 0, 2), clamp(t.getInt("LabelFx"), 0, 2), !t.contains("Pulse") || t.getBoolean("Pulse"));
      }
   }

   private static int clamp(int v, int min, int max) {
      return Math.max(min, Math.min(max, v));
   }

   static String clean(String s, int max) {
      StringBuilder stringbuilder = new StringBuilder();

      for(int i = 0; i < s.length() && stringbuilder.length() < max; ++i) {
         char c0 = s.charAt(i);
         if (c0 >= ' ' && c0 != 127 && c0 != 167) {
            stringbuilder.append(c0);
         }
      }

      return stringbuilder.toString();
   }

   public List<ScreenContent.Image> slides() {
      return this.mode == ScreenContent.Mode.FOLDER ? this.folderItems : (this.mode == ScreenContent.Mode.IMAGES ? this.images : List.of());
   }

   public long slideNumber(long gameTime, int beatCount) {
      if (this.slides().isEmpty()) {
         return -1L;
      } else {
         return this.advance == ScreenContent.Advance.BEATS ? (long)(beatCount / Math.max(1, this.beats)) : Math.max(0L, gameTime - this.slideStart) / ((long)this.seconds * 20L);
      }
   }

   public int slideIndex(long gameTime, int beatCount) {
      List<ScreenContent.Image> list = this.slides();
      if (list.isEmpty()) {
         return -1;
      } else if (list.size() == 1) {
         return 0;
      } else {
         long i = this.slideNumber(gameTime, beatCount);
         int j = list.size();
         int k = Math.floorMod(i, j);
         if (!this.shuffle) {
            return k;
         } else {
            long l = Math.floorDiv(i, j);
            int[] aint = new int[j];

            for(int i1 = 0; i1 < j; aint[i1] = i1++) {
            }

            Random random = new Random(this.slideStart * 31L + l * -7046029254386353131L);

            for(int j1 = j - 1; j1 > 0; --j1) {
               int k1 = random.nextInt(j1 + 1);
               int l1 = aint[j1];
               aint[j1] = aint[k1];
               aint[k1] = l1;
            }

            return aint[k];
         }
      }
   }

   public long slideStartTick(long n) {
      return this.advance == ScreenContent.Advance.SECONDS && n >= 0L ? this.slideStart + n * (long)this.seconds * 20L : -1L;
   }

   public long videoPositionMs(long gameTime) {
      return this.paused ? this.pausedAt : Math.max(0L, (gameTime - this.slideStart) * 50L - this.pauseOffset);
   }

   public static enum Advance {
      SECONDS,
      BEATS;

      public String translationKey() {
         return "dj_nightclub.screen.advance." + this.name().toLowerCase(Locale.ROOT);
      }

      static ScreenContent.Advance byId(int id) {
         return id >= 0 && id < values().length ? values()[id] : SECONDS;
      }
   }

   public static final class Builder {
      public boolean on;
      public boolean shuffle;
      public boolean paused;
      public ScreenContent.Mode mode;
      public List<ScreenContent.Image> images;
      public List<ScreenContent.Image> folderItems;
      public ScreenContent.Fit fit;
      public ScreenContent.Advance advance;
      public int seconds;
      public int beats;
      public int brightness;
      public int textColor;
      public int textSpeed;
      public int chroma;
      public int chromaColor;
      public int chromaTolerance;
      public int labelColor;
      public int textFx;
      public int labelFx;
      public boolean pulse;
      public String text;
      public String countdownLabel;
      public String folder;
      public long countdownEnd;
      public long slideStart;
      public long pausedAt;
      public long pauseOffset;
      public ScreenContent.Image video;

      Builder(ScreenContent c) {
         this.on = c.on;
         this.mode = c.mode;
         this.images = c.images;
         this.fit = c.fit;
         this.advance = c.advance;
         this.seconds = c.seconds;
         this.beats = c.beats;
         this.brightness = c.brightness;
         this.text = c.text;
         this.textColor = c.textColor;
         this.textSpeed = c.textSpeed;
         this.countdownEnd = c.countdownEnd;
         this.countdownLabel = c.countdownLabel;
         this.labelColor = c.labelColor;
         this.textFx = c.textFx;
         this.labelFx = c.labelFx;
         this.pulse = c.pulse;
         this.video = c.video;
         this.slideStart = c.slideStart;
         this.shuffle = c.shuffle;
         this.folder = c.folder;
         this.folderItems = c.folderItems;
         this.paused = c.paused;
         this.pausedAt = c.pausedAt;
         this.pauseOffset = c.pauseOffset;
         this.chroma = c.chroma;
         this.chromaColor = c.chromaColor;
         this.chromaTolerance = c.chromaTolerance;
      }

      public ScreenContent.Builder on(boolean v) {
         this.on = v;
         return this;
      }

      public ScreenContent.Builder mode(ScreenContent.Mode v) {
         this.mode = v;
         return this;
      }

      public ScreenContent.Builder images(List<ScreenContent.Image> v) {
         this.images = List.copyOf(v);
         return this;
      }

      public ScreenContent.Builder fit(ScreenContent.Fit v) {
         this.fit = v;
         return this;
      }

      public ScreenContent.Builder advance(ScreenContent.Advance v) {
         this.advance = v;
         return this;
      }

      public ScreenContent.Builder seconds(int v) {
         this.seconds = v;
         return this;
      }

      public ScreenContent.Builder beats(int v) {
         this.beats = v;
         return this;
      }

      public ScreenContent.Builder brightness(int v) {
         this.brightness = v;
         return this;
      }

      public ScreenContent.Builder text(String v) {
         this.text = v;
         return this;
      }

      public ScreenContent.Builder textColor(int v) {
         this.textColor = v;
         return this;
      }

      public ScreenContent.Builder textSpeed(int v) {
         this.textSpeed = v;
         return this;
      }

      public ScreenContent.Builder countdownEnd(long v) {
         this.countdownEnd = v;
         return this;
      }

      public ScreenContent.Builder countdownLabel(String v) {
         this.countdownLabel = v;
         return this;
      }

      public ScreenContent.Builder labelColor(int v) {
         this.labelColor = v;
         return this;
      }

      public ScreenContent.Builder textFx(int v) {
         this.textFx = v;
         return this;
      }

      public ScreenContent.Builder labelFx(int v) {
         this.labelFx = v;
         return this;
      }

      public ScreenContent.Builder pulse(boolean v) {
         this.pulse = v;
         return this;
      }

      public ScreenContent.Builder video(ScreenContent.Image v) {
         this.video = v;
         return this;
      }

      public ScreenContent.Builder slideStart(long v) {
         this.slideStart = v;
         return this;
      }

      public ScreenContent.Builder shuffle(boolean v) {
         this.shuffle = v;
         return this;
      }

      public ScreenContent.Builder folder(String v, List<ScreenContent.Image> items) {
         this.folder = v;
         this.folderItems = List.copyOf(items);
         return this;
      }

      public ScreenContent.Builder paused(boolean v) {
         this.paused = v;
         return this;
      }

      public ScreenContent.Builder pausedAt(long v) {
         this.pausedAt = v;
         return this;
      }

      public ScreenContent.Builder pauseOffset(long v) {
         this.pauseOffset = v;
         return this;
      }

      public ScreenContent.Builder chroma(int v) {
         this.chroma = v;
         return this;
      }

      public ScreenContent.Builder chromaColor(int v) {
         this.chromaColor = v;
         return this;
      }

      public ScreenContent.Builder chromaTolerance(int v) {
         this.chromaTolerance = v;
         return this;
      }

      public ScreenContent build() {
         return new ScreenContent(this.on, this.mode, this.images, this.fit, this.advance, this.seconds, this.beats, this.brightness, this.text, this.textColor, this.textSpeed, this.countdownEnd, this.countdownLabel, this.video, this.slideStart, this.shuffle, this.folder, this.folderItems, this.paused, this.pausedAt, this.pauseOffset, this.chroma, this.chromaColor, this.chromaTolerance, this.labelColor, this.textFx, this.labelFx, this.pulse);
      }
   }

   public static enum Fit {
      COVER,
      CONTAIN,
      STRETCH;

      public String translationKey() {
         return "dj_nightclub.screen.fit." + this.name().toLowerCase(Locale.ROOT);
      }

      static ScreenContent.Fit byId(int id) {
         return id >= 0 && id < values().length ? values()[id] : COVER;
      }
   }

   public static record Image(boolean url, String id, String hash) {
      public static Optional<ScreenContent.Image> of(boolean url, String id, String hash) {
         if (id == null) {
            return Optional.empty();
         } else {
            if (url) {
               if (!AudioUrls.isValid(id) && !ScreenContent.isValidVideo(id)) {
                  return Optional.empty();
               }
            } else if (!isValidName(id)) {
               return Optional.empty();
            }

            String s = !url && hash != null && SharedTracks.isValidHash(hash) ? hash : "";
            return Optional.of(new ScreenContent.Image(url, id, s));
         }
      }

      public static boolean isValidName(String id) {
         return !id.isEmpty() && id.length() <= 200 && !id.startsWith("/") && !id.contains("\\") && !id.contains("..") && !id.contains(":") ? ScreenContent.isMediaName(id) : false;
      }

      public boolean isVideo() {
         if (!this.url) {
            return ScreenContent.isVideoName(this.id);
         } else if (YouTubeLinks.extractVideoId(this.id).isPresent()) {
            return true;
         } else {
            String s = this.id;
            int i = s.indexOf(63);
            if (i >= 0) {
               s = s.substring(0, i);
            }

            return ScreenContent.isVideoName(s);
         }
      }

      public String displayName() {
         String s = this.id;
         int i = s.indexOf(63);
         if (this.url && i >= 0 && YouTubeLinks.extractVideoId(this.id).isEmpty()) {
            s = s.substring(0, i);
         }

         int j = s.lastIndexOf(47);
         return j >= 0 && j < s.length() - 1 ? s.substring(j + 1) : s;
      }

      CompoundTag save() {
         CompoundTag compoundtag = new CompoundTag();
         compoundtag.putBoolean("Url", this.url);
         compoundtag.putString("Id", this.id);
         compoundtag.putString("Hash", this.hash);
         return compoundtag;
      }

      static Optional<ScreenContent.Image> load(CompoundTag t) {
         return of(t.getBoolean("Url"), t.getString("Id"), t.getString("Hash"));
      }
   }

   public static enum Mode {
      IMAGES,
      NOW_PLAYING,
      TEXT,
      COUNTDOWN,
      VIDEO,
      FOLDER;

      public static final ScreenContent.Mode[] MENU = new ScreenContent.Mode[]{IMAGES, FOLDER, VIDEO, NOW_PLAYING, TEXT, COUNTDOWN};

      public String translationKey() {
         return "dj_nightclub.screen.mode." + this.name().toLowerCase(Locale.ROOT);
      }

      static ScreenContent.Mode byId(int id) {
         return id >= 0 && id < values().length ? values()[id] : IMAGES;
      }

      public boolean media() {
         return this == IMAGES || this == FOLDER || this == VIDEO;
      }
   }
}
