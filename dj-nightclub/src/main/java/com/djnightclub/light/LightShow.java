package com.djnightclub.light;

import com.djnightclub.pyro.PyroType;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import org.jetbrains.annotations.Nullable;

public final class LightShow {
   public static final int MAX_SONGS = 64;
   public static final int MAX_CUES = 128;
   public static final int FIRE_SHORT = 20;
   public static final int FIRE_LONG = 100;
   public static final int MAX_SNAPSHOT_LIGHTS = 256;
   public static final int MAX_SNAPSHOTS = 16;
   private final Map<String, LightShow.Song> songs = new LinkedHashMap<>();

   public LightShow.Song song(String key) {
      return key == null ? null : this.songs.get(key);
   }

   public List<LightShow.Cue> cues(String key) {
      LightShow.Song lightshow$song = this.song(key);
      return lightshow$song == null ? List.of() : lightshow$song.cues();
   }

   public Map<String, LightShow.Song> songs() {
      return Collections.unmodifiableMap(this.songs);
   }

   public boolean isEmpty() {
      return this.songs.isEmpty();
   }

   public boolean add(String key, String title, LightShow.Cue cue) {
      LightShow.Song lightshow$song = this.songs.get(key);
      if (lightshow$song == null) {
         if (this.songs.size() >= 64) {
            return false;
         }

         lightshow$song = new LightShow.Song(title, new ArrayList<>());
         this.songs.put(key, lightshow$song);
      }

      if (lightshow$song.cues().size() >= 128) {
         return false;
      } else if (cue.kind() == LightShow.Kind.SNAPSHOT && lightshow$song.cues().stream().filter((c) -> {
         return c.kind() == LightShow.Kind.SNAPSHOT;
      }).count() >= 16L) {
         return false;
      } else {
         List<LightShow.Cue> list = new ArrayList<>(lightshow$song.cues());
         list.add(cue);
         list.sort(Comparator.comparingLong(LightShow.Cue::timeMs));
         this.songs.put(key, new LightShow.Song(title.isEmpty() ? lightshow$song.title() : title, list));
         return true;
      }
   }

   public void remove(String key, int index) {
      LightShow.Song lightshow$song = this.songs.get(key);
      if (lightshow$song != null && index >= 0 && index < lightshow$song.cues().size()) {
         List<LightShow.Cue> list = new ArrayList<>(lightshow$song.cues());
         list.remove(index);
         if (list.isEmpty()) {
            this.songs.remove(key);
         } else {
            this.songs.put(key, new LightShow.Song(lightshow$song.title(), list));
         }

      }
   }

   public void clear(String key) {
      this.songs.remove(key);
   }

   public List<LightShow.Cue> between(String key, long fromMs, long toMs) {
      List<LightShow.Cue> list = new ArrayList<>();

      for(LightShow.Cue lightshow$cue : this.cues(key)) {
         if (lightshow$cue.timeMs() > fromMs && lightshow$cue.timeMs() <= toMs) {
            list.add(lightshow$cue);
         }
      }

      return list;
   }

   public ListTag save() {
      return this.save(true);
   }

   public ListTag save(boolean withData) {
      ListTag listtag = new ListTag();

      for(Map.Entry<String, LightShow.Song> entry : this.songs.entrySet()) {
         CompoundTag compoundtag = new CompoundTag();
         compoundtag.putString("Key", entry.getKey());
         compoundtag.putString("Title", entry.getValue().title());
         ListTag listtag1 = new ListTag();

         for(LightShow.Cue lightshow$cue : entry.getValue().cues()) {
            listtag1.add(lightshow$cue.save(withData));
         }

         compoundtag.put("Cues", listtag1);
         listtag.add(compoundtag);
      }

      return listtag;
   }

   public void load(ListTag list) {
      this.songs.clear();

      for(int i = 0; i < list.size() && this.songs.size() < 64; ++i) {
         CompoundTag compoundtag = list.getCompound(i);
         String s = compoundtag.getString("Key");
         if (!s.isEmpty() && s.length() <= 1100) {
            List<LightShow.Cue> cues = new ArrayList<>();
            ListTag listtag = compoundtag.getList("Cues", 10);

            for(int j = 0; j < listtag.size() && cues.size() < 128; ++j) {
               cues.add(LightShow.Cue.load(listtag.getCompound(j)));
            }

            cues.sort(Comparator.comparingLong(LightShow.Cue::timeMs));
            if (!cues.isEmpty()) {
               this.songs.put(s, new LightShow.Song(compoundtag.getString("Title"), cues));
            }
         }
      }

   }

   public static record Cue(long timeMs, LightShow.Kind kind, int arg, int target, @Nullable CompoundTag data) {
      public Cue(long timeMs, LightShow.Kind kind, int arg, int target) {
         this(timeMs, kind, arg, target, (CompoundTag)null);
      }

      public Cue(long timeMs, LightShow.Kind kind, int arg) {
         this(timeMs, kind, arg, -1);
      }

      public static LightShow.Cue clean(long timeMs, LightShow.Kind kind, int arg, int target, @Nullable CompoundTag data) {
         LightShow.Cue lightshow$cue = clean(timeMs, kind, arg, target);
         return lightshow$cue.kind() == LightShow.Kind.SNAPSHOT ? new LightShow.Cue(lightshow$cue.timeMs(), lightshow$cue.kind(), lightshow$cue.arg(), lightshow$cue.target(), data) : lightshow$cue;
      }

      public static LightShow.Cue clean(long timeMs, LightShow.Kind kind, int arg, int target) {
         long i = Math.max(0L, timeMs);
         int j = LightType.values().length;
         int k = PyroType.values().length;
         LightShow.Cue lightshow$cue;
         switch (kind.ordinal()) {
            case 0:
               lightshow$cue = new LightShow.Cue(i, kind, Math.max(0, Math.min(AmbientMode.values().length - 1, arg)), -1);
               break;
            case 1:
               lightshow$cue = new LightShow.Cue(i, kind, Math.max(0, Math.min(7, arg)), -1);
               break;
            case 2:
            case 3:
               lightshow$cue = new LightShow.Cue(i, kind, 0, Math.max(-1, Math.min(j - 1, target)));
               break;
            case 4:
               lightshow$cue = new LightShow.Cue(i, LightShow.Kind.LIGHTS_ON, 0, LightType.STROBE.ordinal());
               break;
            case 5:
               lightshow$cue = new LightShow.Cue(i, LightShow.Kind.LIGHTS_OFF, 0, LightType.STROBE.ordinal());
               break;
            case 6:
               lightshow$cue = new LightShow.Cue(i, kind, Math.max(0, Math.min(200, arg)), Math.max(-1, Math.min(k - 1, target)));
               break;
            case 7:
               lightshow$cue = new LightShow.Cue(i, kind, arg & 16777215, Math.max(-1, Math.min(j - 1, target)));
               break;
            case 8:
               lightshow$cue = new LightShow.Cue(i, kind, Math.max(0, Math.min(256, arg)), Math.max(-1, Math.min(j - 1, target)));
               break;
            case 9:
               lightshow$cue = new LightShow.Cue(i, kind, Math.max(5, Math.min(400, arg)), Math.max(-1, Math.min(j - 1, target)));
               break;
            default:
               throw new IllegalStateException();
         }

         return lightshow$cue;
      }

      CompoundTag save(boolean withData) {
         CompoundTag compoundtag = new CompoundTag();
         compoundtag.putLong("T", this.timeMs);
         compoundtag.putInt("K", this.kind.ordinal());
         compoundtag.putInt("A", this.arg);
         compoundtag.putInt("Target", this.target);
         if (withData && this.data != null) {
            compoundtag.put("Data", this.data.copy());
         }

         return compoundtag;
      }

      static LightShow.Cue load(CompoundTag t) {
         LightShow.Kind lightshow$kind = LightShow.Kind.byId(t.getInt("K"));
         int i = t.getInt("A");
         return !t.contains("Target") ? clean(t.getLong("T"), lightshow$kind, lightshow$kind == LightShow.Kind.PYRO ? 40 : i, lightshow$kind == LightShow.Kind.PYRO ? i : -1) : clean(t.getLong("T"), lightshow$kind, i, t.getInt("Target"), t.contains("Data") ? t.getCompound("Data") : null);
      }
   }

   public static enum Kind {
      SCENE,
      STEP,
      LIGHTS_ON,
      LIGHTS_OFF,
      STROBES_ON,
      STROBES_OFF,
      PYRO,
      COLOR,
      SNAPSHOT,
      SPEED;

      public static LightShow.Kind byId(int id) {
         LightShow.Kind[] alightshow$kind = values();
         return id >= 0 && id < alightshow$kind.length ? alightshow$kind[id] : LIGHTS_ON;
      }

      public boolean lights() {
         return this != PYRO;
      }
   }

   public static record Song(String title, List<LightShow.Cue> cues) {
   }
}
