package com.djnightclub.client.gui.widget;

import com.djnightclub.client.audio.BeatDetector;
import com.djnightclub.client.gui.CoverIcon;
import com.djnightclub.client.gui.Theme;
import com.djnightclub.client.library.CoverArt;
import com.djnightclub.client.library.LibraryFiles;
import com.djnightclub.client.library.TrackBpm;
import com.djnightclub.client.library.TrackInfo;
import com.djnightclub.dj.MusicKey;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.IntPredicate;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

public class TrackListWidget extends AbstractWidget {
   public static volatile int referenceKey = -1;
   private static final int HEADER = 14;
   private static final int FOLDER_COLOR = -20165;
   private static String lastFolder = "";
   private final Supplier<List<TrackInfo>> tracks;
   private final Supplier<List<String>> folders;
   private final Consumer<TrackInfo> onActivate;
   private final BiConsumer<TrackListWidget.Entry, String> onDrop;
   private BiConsumer<TrackInfo, Integer> loadInto = (t, d) -> {
   };
   private Supplier<String> marked = () -> {
      return "";
   };
   private ToIntFunction<String> playingDeck = (id) -> {
      return -1;
   };
   private IntPredicate deckBusy = (d) -> {
      return false;
   };
   private String filter = "";
   private String builtFilter = "";
   private static TrackListWidget.Sort sort = TrackListWidget.Sort.NAME;
   private TrackListWidget.Sort builtSort = TrackListWidget.Sort.NAME;
   private long builtAt;
   private String folder = lastFolder;
   private List<TrackListWidget.Entry> entries = List.of();
   private List<TrackInfo> builtTracks;
   private List<String> builtFolders;
   private String builtFolder;
   private int scroll;
   private String selectedPath = "";
   private long lastClickTime;
   private String lastClickPath = "";
   private TrackListWidget.Entry pressed;
   private double pressX;
   private double pressY;
   private double dragX;
   private double dragY;
   private boolean dragging;
   private final List<Object[]> crumbs = new ArrayList<>();
   private boolean musicExtras = true;
   private String rootKey = "dj_nightclub.gui.library_root";
   private static final int LOAD_W = 11;

   private static int row() {
      return CoverArt.enabled() ? 20 : 15;
   }

   private static int band() {
      return row() - 2;
   }

   public TrackListWidget(int x, int y, int w, int h, Supplier<List<TrackInfo>> tracks, Supplier<List<String>> folders, Consumer<TrackInfo> onActivate, BiConsumer<TrackListWidget.Entry, String> onDrop) {
      super(x, y, w, h, Component.translatable("dj_nightclub.gui.library"));
      this.tracks = tracks;
      this.folders = folders;
      this.onActivate = onActivate;
      this.onDrop = onDrop;
   }

   public TrackListWidget plain() {
      this.musicExtras = false;
      return this;
   }

   public TrackListWidget rootLabel(String translationKey) {
      this.rootKey = translationKey;
      return this;
   }

   public TrackListWidget loadInto(BiConsumer<TrackInfo, Integer> loadInto) {
      this.loadInto = loadInto;
      return this;
   }

   public void setFilter(String text) {
      String s = text == null ? "" : text.strip();
      if (!s.equals(this.filter)) {
         this.filter = s;
         this.scroll = 0;
      }

   }

   public String filter() {
      return this.filter;
   }

   public static TrackListWidget.Sort sort() {
      return sort;
   }

   public static void setSort(TrackListWidget.Sort s) {
      sort = s;
   }

   public TrackListWidget playing(ToIntFunction<String> playingDeck, IntPredicate deckBusy) {
      this.playingDeck = playingDeck;
      this.deckBusy = deckBusy;
      return this;
   }

   public TrackListWidget marked(Supplier<String> marked) {
      this.marked = marked;
      return this;
   }

   public String folder() {
      this.entries();
      return this.folder;
   }

   public void openFolder(String path) {
      this.folder = path;
      lastFolder = path;
      this.scroll = 0;
      this.builtFolder = null;
   }

   public TrackListWidget.Entry selectedEntry() {
      for(TrackListWidget.Entry tracklistwidget$entry : this.entries()) {
         if (tracklistwidget$entry.kind != TrackListWidget.Kind.UP && tracklistwidget$entry.path.equals(this.selectedPath)) {
            return tracklistwidget$entry;
         }
      }

      return null;
   }

   public TrackInfo selected() {
      TrackListWidget.Entry tracklistwidget$entry = this.selectedEntry();
      return tracklistwidget$entry != null && tracklistwidget$entry.kind == TrackListWidget.Kind.TRACK ? tracklistwidget$entry.track : null;
   }

   public void moveSelection(int steps) {
      List<TrackListWidget.Entry> list = this.entries();
      if (!list.isEmpty() && steps != 0) {
         int i = -1;

         for(int j = 0; j < list.size(); ++j) {
            if ((list.get(j)).kind != TrackListWidget.Kind.UP && (list.get(j)).path.equals(this.selectedPath)) {
               i = j;
            }
         }

         int k = Mth.clamp(i < 0 ? 0 : i + steps, 0, list.size() - 1);
         if ((list.get(k)).kind == TrackListWidget.Kind.UP) {
            k = Math.min(list.size() - 1, k + 1);
         }

         if ((list.get(k)).kind != TrackListWidget.Kind.UP) {
            this.selectedPath = (list.get(k)).path;
            this.ensureVisible(k);
         }
      }
   }

   public void activateSelected() {
      for(TrackListWidget.Entry tracklistwidget$entry : this.entries()) {
         if (tracklistwidget$entry.kind != TrackListWidget.Kind.UP && tracklistwidget$entry.path.equals(this.selectedPath)) {
            this.activate(tracklistwidget$entry);
            return;
         }
      }

   }

   public void select(String path) {
      String s = LibraryFiles.parent(path);
      if (!s.equals(this.folder)) {
         this.openFolder(s);
      }

      this.selectedPath = path;
      List<TrackListWidget.Entry> list = this.entries();

      for(int i = 0; i < list.size(); ++i) {
         if ((list.get(i)).path.equals(path) && (list.get(i)).kind != TrackListWidget.Kind.UP) {
            this.ensureVisible(i);
            return;
         }
      }

   }

   public double[] rowCenterForTest(String path) {
      List<TrackListWidget.Entry> list = this.entries();

      for(int i = 0; i < this.visibleRows() && this.scroll + i < list.size(); ++i) {
         TrackListWidget.Entry tracklistwidget$entry = list.get(this.scroll + i);
         if (path.equals("..")) {
            if (tracklistwidget$entry.kind == TrackListWidget.Kind.UP) {
               return new double[]{(double)(this.getX() + 40), (double)(this.listTop() + 1 + i * row()) + (double)band() / 2.0D};
            }
         } else if (tracklistwidget$entry.kind != TrackListWidget.Kind.UP && tracklistwidget$entry.path.equals(path)) {
            return new double[]{(double)(this.getX() + 40), (double)(this.listTop() + 1 + i * row()) + (double)band() / 2.0D};
         }
      }

      return null;
   }

   public boolean isDragging() {
      return this.dragging;
   }

   public List<TrackListWidget.Entry> entries() {
      List<TrackInfo> list = this.tracks.get();
      List<String> list1 = this.folders.get();
      boolean flag = sort == TrackListWidget.Sort.BPM && System.currentTimeMillis() - this.builtAt > 1000L;
      if (list == this.builtTracks && list1 == this.builtFolders && this.folder.equals(this.builtFolder) && this.filter.equals(this.builtFilter) && sort == this.builtSort && !flag) {
         return this.entries;
      } else {
         this.builtAt = System.currentTimeMillis();
         this.builtFilter = this.filter;
         this.builtSort = sort;
         if (!this.filter.isEmpty()) {
            String s2 = this.filter.toLowerCase(Locale.ROOT);
            List<TrackListWidget.Entry> list4 = new ArrayList<>();

            for(TrackInfo trackinfo2 : list) {
               if (trackinfo2.displayName().toLowerCase(Locale.ROOT).contains(s2) || trackinfo2.id().toLowerCase(Locale.ROOT).contains(s2)) {
                  list4.add(new TrackListWidget.Entry(TrackListWidget.Kind.TRACK, trackinfo2.id(), trackinfo2.displayName(), trackinfo2, 0));
               }
            }

            sortSongs(list4);
            this.entries = List.copyOf(list4);
            this.builtTracks = list;
            this.builtFolders = list1;
            this.builtFolder = this.folder;
            return this.entries;
         } else {
            while(!this.folder.isEmpty() && !list1.contains(this.folder)) {
               this.folder = LibraryFiles.parent(this.folder);
            }

            lastFolder = this.folder;
            List<TrackListWidget.Entry> list2 = new ArrayList<>();
            if (!this.folder.isEmpty()) {
               list2.add(new TrackListWidget.Entry(TrackListWidget.Kind.UP, LibraryFiles.parent(this.folder), "..", (TrackInfo)null, 0));
            }

            for(String s : list1) {
               if (LibraryFiles.parent(s).equals(this.folder)) {
                  String s1 = s + "/";
                  int i = 0;

                  for(TrackInfo trackinfo : list) {
                     if (trackinfo.id().startsWith(s1)) {
                        ++i;
                     }
                  }

                  list2.add(new TrackListWidget.Entry(TrackListWidget.Kind.FOLDER, s, LibraryFiles.fileName(s), (TrackInfo)null, i));
               }
            }

            List<TrackListWidget.Entry> list3 = new ArrayList<>();

            for(TrackInfo trackinfo1 : list) {
               if (LibraryFiles.parent(trackinfo1.id()).equals(this.folder)) {
                  list3.add(new TrackListWidget.Entry(TrackListWidget.Kind.TRACK, trackinfo1.id(), trackinfo1.displayName(), trackinfo1, 0));
               }
            }

            sortSongs(list3);
            list2.addAll(list3);
            this.entries = List.copyOf(list2);
            this.builtTracks = list;
            this.builtFolders = list1;
            this.builtFolder = this.folder;
            return this.entries;
         }
      }
   }

   private static void sortSongs(List<TrackListWidget.Entry> songs) {
      Comparator<TrackListWidget.Entry> comparator = (a, b) -> {
         return a.name.toLowerCase(Locale.ROOT).compareTo(b.name.toLowerCase(Locale.ROOT));
      };
      switch (sort.ordinal()) {
         case 0:
            songs.sort(comparator);
            break;
         case 1:
            songs.sort(Comparator.<TrackListWidget.Entry>comparingDouble((e) -> {
               Optional<BeatDetector.Result> optional = TrackBpm.get(e.track);
               return optional.isPresent() ? (double)optional.get().bpm() : Double.MAX_VALUE;
            }).thenComparing(comparator));
            break;
         case 2:
            songs.sort(Comparator.<TrackListWidget.Entry>comparingLong((e) -> {
               return e.track.durationMs();
            }).thenComparing(comparator));
      }

   }

   private int loadButtonX(int deck) {
      return this.getX() + this.getWidth() - 6 - (4 - deck) * 13;
   }

   private int listTop() {
      return this.getY() + 14 + 1;
   }

   private int visibleRows() {
      return Math.max(1, (this.getHeight() - 14 - 2) / row());
   }

   private void ensureVisible(int idx) {
      if (idx < this.scroll) {
         this.scroll = idx;
      }

      if (idx >= this.scroll + this.visibleRows()) {
         this.scroll = idx - this.visibleRows() + 1;
      }

      this.clampScroll();
   }

   private void clampScroll() {
      this.scroll = Mth.clamp(this.scroll, 0, Math.max(0, this.entries().size() - this.visibleRows()));
   }

   private int indexAt(double mx, double my) {
      if (!(mx < (double)this.getX()) && !(mx >= (double)(this.getX() + this.getWidth() - 4)) && !(my < (double)this.listTop())) {
         int i = (int)((my - (double)this.listTop()) / (double)row());
         if (i >= this.visibleRows()) {
            return -1;
         } else {
            int j = this.scroll + i;
            return j < this.entries().size() ? j : -1;
         }
      } else {
         return -1;
      }
   }

   private int indexAtRow(double my) {
      if (my < (double)this.listTop()) {
         return -1;
      } else {
         int i = (int)((my - (double)this.listTop()) / (double)row());
         if (i >= this.visibleRows()) {
            return -1;
         } else {
            int j = this.scroll + i;
            return j < this.entries().size() ? j : -1;
         }
      }
   }

   private String dropTarget(double mx, double my) {
      if (this.pressed == null) {
         return null;
      } else {
         String s = null;
         if (my >= (double)this.getY() && my < (double)(this.getY() + 14)) {
            for(Object[] aobject : this.crumbs) {
               if (mx >= (double)((Integer)aobject[0]).intValue() && mx < (double)((Integer)aobject[1]).intValue()) {
                  s = (String)aobject[2];
               }
            }
         } else {
            int i = this.indexAt(mx, my);
            if (i >= 0 && (this.entries().get(i)).kind != TrackListWidget.Kind.TRACK) {
               s = (this.entries().get(i)).path;
            }
         }

         if (s != null && !s.equals(LibraryFiles.parent(this.pressed.path))) {
            return !this.pressed.isFolder() || !s.equals(this.pressed.path) && !s.startsWith(this.pressed.path + "/") ? s : null;
         } else {
            return null;
         }
      }
   }

   protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      List<TrackListWidget.Entry> list = this.entries();
      this.clampScroll();
      int i = this.getX();
      int j = this.getY();
      int k = this.getWidth();
      int l = this.getHeight();
      Theme.inset(g, i, j, k, l);
      Font font = Minecraft.getInstance().font;
      int i1 = this.dragging ? (int)this.dragX : mouseX;
      int j1 = this.dragging ? (int)this.dragY : mouseY;
      String s = this.dragging ? this.dropTarget((double)i1, (double)j1) : null;
      this.renderHeader(g, font, i, j, k, mouseX, mouseY, s);
      if (list.isEmpty()) {
         g.drawCenteredString(font, Component.translatable("dj_nightclub.gui.library_empty").getString(), i + k / 2, j + l / 2 - 9, -7695450);
         g.drawCenteredString(font, "config/dj_nightclub/music", i + k / 2, j + l / 2 + 2, -16718337);
      } else {
         Theme.scissor(g, i + 1, this.listTop(), i + k - 1, j + l - 1);
         int k1 = this.visibleRows();
         String s1 = this.marked.get();

         for(int l1 = 0; l1 < k1 && this.scroll + l1 < list.size(); ++l1) {
            TrackListWidget.Entry tracklistwidget$entry = list.get(this.scroll + l1);
            int i2 = this.listTop() + 1 + l1 * row();
            int j2 = i + 2;
            int k2 = i + k - 6;
            boolean flag = !this.dragging && mouseX >= i && mouseX < i + k - 4 && mouseY >= i2 && mouseY < i2 + band();
            boolean flag1 = tracklistwidget$entry.kind != TrackListWidget.Kind.UP && tracklistwidget$entry.path.equals(this.selectedPath);
            boolean flag2 = s != null && tracklistwidget$entry.kind != TrackListWidget.Kind.TRACK && tracklistwidget$entry.path.equals(s);
            int l2 = flag2 ? 1429733242 : (flag1 ? 1426122239 : (flag ? 822083583 : 352321535));
            g.fill(j2, i2, k2, i2 + band(), l2);
            if (flag1 || flag2) {
               int i3 = flag2 ? -8585392 : -16718337;
               g.fill(j2, i2, j2 + 1, i2 + band(), i3);
            }

            boolean flag5 = !s1.isEmpty() && tracklistwidget$entry.path.equals(s1) && tracklistwidget$entry.kind != TrackListWidget.Kind.UP;
            int j3 = i2 + (band() - 7) / 2;
            boolean flag3 = CoverArt.enabled();
            int k3 = flag3 ? j2 + band() + 5 : j2 + 16;
            int l3 = flag3 ? j2 + 2 + (band() - 2 - 10) / 2 : j2 + 4;
            int i4 = i2 + (band() - 9) / 2;
            switch (tracklistwidget$entry.kind.ordinal()) {
               case 0:
                  drawUpIcon(g, l3, i4);
                  g.drawString(font, "..", k3, j3, -7695450, false);
                  break;
               case 1:
                  drawFolderIcon(g, l3, i4 + 1, flag5 ? -8758752 : -20165);
                  String s5 = String.valueOf(tracklistwidget$entry.count);
                  int j9 = font.width(s5);
                  g.drawString(font, font.plainSubstrByWidth(tracklistwidget$entry.name, k2 - k3 - 8 - j9 - 8), k3, j3, flag5 ? -7695450 : (flag1 ? -1 : -7504), false);
                  g.drawString(font, s5, k2 - j9 - 12, j3, -7695450, false);
                  drawNoteIcon(g, k2 - 9, i4, -7695450);
                  break;
               case 2:
                  TrackInfo trackinfo = tracklistwidget$entry.track;
                  int j4 = this.playingDeck.applyAsInt(trackinfo.id());
                  if (j4 >= 0) {
                     int k4 = Theme.deckAccent(j4);
                     int l4 = Math.max(1, (k2 - j2) * 2 / 3);
                     int i5 = 3;

                     for(int j5 = 0; j5 < l4; j5 += i5) {
                        int k5 = (int)(112.0D * (1.0D - (double)j5 / (double)l4));
                        if (k5 <= 0) {
                           break;
                        }

                        g.fill(j2 + j5, i2, Math.min(j2 + j5 + i5, k2), i2 + band(), Theme.withAlpha(k4, k5));
                     }

                     g.fill(j2, i2, j2 + 2, i2 + band(), k4);
                  }

                  int k9 = !trackinfo.playable() ? -49072 : (flag5 ? -7695450 : (flag1 ? -1 : -1512204));
                  if (flag3) {
                     CoverIcon.draw(g, font, j2 + 2, i2 + 1, band() - 2, trackinfo.playable() ? CoverArt.local(trackinfo.id(), "") : Optional.empty(), trackinfo.format(), trackinfo.playable() ? -16718337 : -49072);
                  } else {
                     drawNoteIcon(g, j2 + 5, i4, trackinfo.playable() ? (flag5 ? -7695450 : -16718337) : -49072);
                  }

                  int l9 = k2;
                  if (this.musicExtras && trackinfo.playable()) {
                     for(int i10 = 0; i10 < 4; ++i10) {
                        int j10 = this.loadButtonX(i10);
                        boolean flag6 = !this.dragging && mouseX >= j10 && mouseX < j10 + 11 && mouseY >= i2 && mouseY < i2 + band();
                        int l5 = i10 == 3 ? -5226241 : (i10 == 2 ? -8585392 : Theme.deckAccent(i10));
                        boolean flag4 = i10 < 2 && this.deckBusy.test(i10);
                        g.fill(j10, i2 + 1, j10 + 11, i2 + band() - 1, flag6 ? l5 : Theme.withAlpha(l5, flag4 ? 22 : 64));
                        if (flag4 && !flag6) {
                           g.renderOutline(j10, i2 + 1, 11, band() - 2, Theme.withAlpha(l5, 80));
                        }

                        String s2 = i10 == 0 ? "A" : (i10 == 1 ? "B" : (i10 == 2 ? "+" : "\u266a"));
                        g.drawString(font, s2, j10 + (11 - font.width(s2) + 1) / 2, j3, flag6 ? -16777216 : (flag4 ? Theme.withAlpha(16777215, 112) : -1), false);
                     }

                     l9 = this.loadButtonX(0) - 4;
                  }

                  String s6 = trackinfo.playable() ? Theme.formatTime(trackinfo.durationMs()) : "!";
                  Optional<BeatDetector.Result> optional = this.musicExtras ? TrackBpm.get(trackinfo) : Optional.empty();
                  String s7 = optional.isPresent() ? String.format(Locale.ROOT, "%.0f", optional.get().bpm()) : (this.musicExtras && trackinfo.playable() ? "\u2026" : "");
                  String s8 = trackinfo.format();
                  int k10 = this.musicExtras ? TrackBpm.key(trackinfo) : -1;
                  String s9 = MusicKey.camelot(k10);
                  int i6 = font.width(s6);
                  int j6 = font.width(s8);
                  int k6 = font.width("000");
                  int l6 = this.musicExtras ? font.width("12A") : 0;
                  int i7 = l9 - i6;
                  int j7 = i7 - 6 - k6;
                  int k7 = j7 - 5 - l6;
                  int l7 = k7 - 6 - j6;
                  String s3 = font.plainSubstrByWidth(tracklistwidget$entry.name, l7 - k3 - 6);
                  g.drawString(font, s3, k3, j3, k9, false);
                  if (!this.filter.isEmpty()) {
                     String s4 = LibraryFiles.parent(tracklistwidget$entry.path);
                     int i8 = k3 + font.width(s3) + 6;
                     if (!s4.isEmpty() && i8 + 20 < l7) {
                        g.drawString(font, font.plainSubstrByWidth(s4, l7 - i8 - 6), i8, j3, -7695450, false);
                     }
                  }

                  g.drawString(font, s8, l7, j3, -7695450, false);
                  g.drawString(font, s7, j7 + k6 - font.width(s7), j3, Theme.mix(-7695450, -16718337, 0.4F), false);
                  if (!s9.isEmpty()) {
                     boolean flag7 = MusicKey.compatible(k10, referenceKey);
                     g.drawString(font, s9, k7 + l6 - font.width(s9), j3, flag7 ? -8585392 : Theme.mix(-7695450, -5226241, 0.35F), false);
                  }

                  g.drawString(font, s6, i7, j3, -7695450, false);
            }
         }

         g.disableScissor();
         if (list.size() > k1) {
            int j8 = this.listTop();
            int k8 = j + l - 1 - j8;
            int l8 = Math.max(8, k8 * k1 / list.size());
            int i9 = j8 + (k8 - l8) * this.scroll / Math.max(1, list.size() - k1);
            g.fill(i + k - 4, j8, i + k - 1, j + l - 1, -15987438);
            g.fill(i + k - 4, i9, i + k - 1, i9 + l8, -11906456);
         }

         if (this.dragging && this.pressed != null) {
            this.renderGhost(g, font, i1, j1, s != null);
         }

      }
   }

   private void renderHeader(GuiGraphics g, Font font, int x, int y, int w, int mouseX, int mouseY, String drop) {
      this.crumbs.clear();
      g.fill(x + 1, y + 14, x + w - 1, y + 14 + 1, -11906456);
      drawFolderIcon(g, x + 5, y + 4, -20165);
      int i = x + 17;
      List<String> list = new ArrayList<>();
      List<String> list1 = new ArrayList<>();
      list.add("");
      list1.add(Component.translatable(this.rootKey).getString());
      if (!this.folder.isEmpty()) {
         String s = "";

         for(String s1 : this.folder.split("/")) {
            s = LibraryFiles.join(s, s1);
            list.add(s);
            list1.add(s1);
         }
      }

      for(int j = 0; j < list.size(); ++j) {
         boolean flag1 = j == list.size() - 1;
         String s2 = font.plainSubstrByWidth(list1.get(j), 120);
         int k = font.width(s2);
         if (i + k > x + w - 4) {
            break;
         }

         boolean flag2 = mouseY >= y && mouseY < y + 14 && mouseX >= i - 2 && mouseX < i + k + 2;
         boolean flag = list.get(j).equals(drop);
         if (flag) {
            g.fill(i - 2, y + 2, i + k + 2, y + 14 - 1, 1429733242);
         } else if (flag2 && !flag1) {
            g.fill(i - 2, y + 2, i + k + 2, y + 14 - 1, 822083583);
         }

         g.drawString(font, s2, i, y + 4, flag1 ? -1512204 : -16718337, false);
         this.crumbs.add(new Object[]{i - 2, i + k + 2, list.get(j)});
         i += k;
         if (!flag1) {
            g.drawString(font, " \u203a ", i, y + 4, -7695450, false);
            i += font.width(" \u203a ");
         }
      }

   }

   private void renderGhost(GuiGraphics g, Font font, int mouseX, int mouseY, boolean canDrop) {
      g.pose().pushPose();
      g.pose().translate(0.0F, 0.0F, 200.0F);
      String s = font.plainSubstrByWidth(this.pressed.name, 140);
      int i = font.width(s) + 20;
      int j = mouseX + 6;
      int k = mouseY + 4;
      g.fill(j, k, j + i, k + 13, -535817704);
      int l = canDrop ? -8585392 : -11906456;
      g.fill(j, k, j + i, k + 1, l);
      g.fill(j, k + 12, j + i, k + 13, l);
      g.fill(j, k, j + 1, k + 13, l);
      g.fill(j + i - 1, k, j + i, k + 13, l);
      if (this.pressed.isFolder()) {
         drawFolderIcon(g, j + 4, k + 3, -20165);
      } else {
         drawNoteIcon(g, j + 5, k + 2, -16718337);
      }

      g.drawString(font, s, j + 16, k + 3, -1512204, false);
      g.pose().popPose();
   }

   private static void drawFolderIcon(GuiGraphics g, int x, int y, int color) {
      g.fill(x, y, x + 4, y + 1, color);
      g.fill(x, y + 1, x + 9, y + 7, color);
      g.fill(x + 1, y + 2, x + 8, y + 3, 1090519039);
   }

   private static void drawNoteIcon(GuiGraphics g, int x, int y, int color) {
      g.fill(x + 3, y, x + 4, y + 7, color);
      g.fill(x + 4, y, x + 6, y + 1, color);
      g.fill(x + 5, y + 1, x + 6, y + 2, color);
      g.fill(x, y + 6, x + 3, y + 9, color);
   }

   private static void drawUpIcon(GuiGraphics g, int x, int y) {
      int i = -7695450;
      g.fill(x + 3, y, x + 4, y + 9, i);
      g.fill(x + 2, y + 1, x + 5, y + 2, i);
      g.fill(x + 1, y + 2, x + 6, y + 3, i);
      g.fill(x, y + 3, x + 7, y + 4, i);
   }

   public void onClick(double mouseX, double mouseY) {
      this.dragging = false;
      this.pressed = null;
      if (mouseY < (double)(this.getY() + 14)) {
         for(Object[] aobject : this.crumbs) {
            if (mouseX >= (double)((Integer)aobject[0]).intValue() && mouseX < (double)((Integer)aobject[1]).intValue()) {
               this.openFolder((String)aobject[2]);
               return;
            }
         }

      } else {
         int i = this.indexAt(mouseX, mouseY);
         if (i < 0) {
            i = this.indexAtRow(mouseY);
            if (i < 0) {
               return;
            }
         }

         TrackListWidget.Entry tracklistwidget$entry = this.entries().get(i);
         if (this.musicExtras && tracklistwidget$entry.kind == TrackListWidget.Kind.TRACK && tracklistwidget$entry.track.playable()) {
            for(int j = 0; j < 4; ++j) {
               int k = this.loadButtonX(j);
               if (mouseX >= (double)k && mouseX < (double)(k + 11)) {
                  this.selectedPath = tracklistwidget$entry.path;
                  this.loadInto.accept(tracklistwidget$entry.track, j);
                  return;
               }
            }
         }

         if (!(mouseX >= (double)(this.getX() + this.getWidth() - 4))) {
            long l = System.currentTimeMillis();
            boolean flag = tracklistwidget$entry.path.equals(this.lastClickPath) && l - this.lastClickTime < 350L;
            this.lastClickPath = tracklistwidget$entry.path;
            this.lastClickTime = l;
            if (tracklistwidget$entry.kind == TrackListWidget.Kind.UP) {
               this.openFolder(tracklistwidget$entry.path);
               this.lastClickPath = "";
            } else {
               this.selectedPath = tracklistwidget$entry.path;
               if (flag) {
                  this.activate(tracklistwidget$entry);
                  this.lastClickPath = "";
               } else {
                  this.pressed = tracklistwidget$entry;
                  this.pressX = mouseX;
                  this.pressY = mouseY;
               }
            }
         }
      }
   }

   public boolean clickLoadForTest(String path, int deck) {
      double[] adouble = this.rowCenterForTest(path);
      if (adouble == null) {
         return false;
      } else {
         this.onClick((double)(this.loadButtonX(deck) + 3), adouble[1]);
         return true;
      }
   }

   private void activate(TrackListWidget.Entry e) {
      switch (e.kind.ordinal()) {
         case 0:
         case 1:
            this.openFolder(e.path);
            break;
         case 2:
            this.onActivate.accept(e.track);
      }

   }

   protected void onDrag(double mouseX, double mouseY, double dx, double dy) {
      if (this.pressed != null) {
         this.dragX = mouseX;
         this.dragY = mouseY;
         if (!this.dragging && Math.abs(mouseX - this.pressX) + Math.abs(mouseY - this.pressY) > 5.0D) {
            this.dragging = true;
         }

         if (this.dragging && mouseY < (double)(this.listTop() + 6)) {
            --this.scroll;
         }

         if (this.dragging && mouseY > (double)(this.getY() + this.getHeight() - 6)) {
            ++this.scroll;
         }

         this.clampScroll();
      }
   }

   public void onRelease(double mouseX, double mouseY) {
      this.finishDrag(mouseX, mouseY);
   }

   public void finishDrag(double mouseX, double mouseY) {
      if (this.dragging && this.pressed != null) {
         String s = this.dropTarget(mouseX, mouseY);
         if (s != null) {
            this.onDrop.accept(this.pressed, s);
         }
      }

      this.dragging = false;
      this.pressed = null;
   }

   @Override
   public boolean mouseScrolled(double mouseX, double mouseY, double scrollY) {
      if (!this.isMouseOver(mouseX, mouseY)) {
         return false;
      } else {
         this.scroll -= (int)Math.signum(scrollY) * 2;
         this.clampScroll();
         return true;
      }
   }

   public boolean keyPressed(int key, int scan, int mods) {
      if (!this.isFocused()) {
         return false;
      } else {
         List<TrackListWidget.Entry> list = this.entries();
         if (key == 259 && !this.folder.isEmpty()) {
            String s = this.folder;
            this.openFolder(LibraryFiles.parent(this.folder));
            this.select(s);
            return true;
         } else if (list.isEmpty()) {
            return false;
         } else {
            int i = -1;

            for(int j = 0; j < list.size(); ++j) {
               if ((list.get(j)).kind != TrackListWidget.Kind.UP && (list.get(j)).path.equals(this.selectedPath)) {
                  i = j;
               }
            }

            if (key != 264 && key != 265) {
               if ((key == 257 || key == 335) && i >= 0) {
                  this.activate(list.get(i));
                  return true;
               } else if ((key == 65 || key == 66) && i >= 0 && (list.get(i)).kind == TrackListWidget.Kind.TRACK) {
                  this.loadInto.accept((list.get(i)).track, key == 65 ? 0 : 1);
                  return true;
               } else {
                  return false;
               }
            } else {
               int k = Mth.clamp(i + (key == 264 ? 1 : -1), 0, list.size() - 1);
               if ((list.get(k)).kind == TrackListWidget.Kind.UP) {
                  k = Math.min(list.size() - 1, k + (key == 264 ? 1 : 0));
               }

               if ((list.get(k)).kind != TrackListWidget.Kind.UP) {
                  this.selectedPath = (list.get(k)).path;
                  this.ensureVisible(k);
               }

               return true;
            }
         }
      }
   }

   protected void updateWidgetNarration(NarrationElementOutput out) {
      TrackListWidget.Entry tracklistwidget$entry = this.selectedEntry();
      out.add(NarratedElementType.TITLE, (Component)(tracklistwidget$entry == null ? this.getMessage() : Component.literal(tracklistwidget$entry.name)));
   }

   public static record Entry(TrackListWidget.Kind kind, String path, String name, TrackInfo track, int count) {
      public boolean isFolder() {
         return this.kind == TrackListWidget.Kind.FOLDER;
      }
   }

   public static enum Kind {
      UP,
      FOLDER,
      TRACK;
   }

   public static enum Sort {
      NAME,
      BPM,
      DURATION;

      public TrackListWidget.Sort next() {
         return values()[(this.ordinal() + 1) % values().length];
      }
   }
}
