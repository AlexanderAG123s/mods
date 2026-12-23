package com.djnightclub.client.library;

import com.djnightclub.DJNightclub;
import com.djnightclub.client.audio.AudioDecoder;
import com.djnightclub.client.audio.DecoderFactory;
import com.djnightclub.client.audio.OggDecoder;
import com.djnightclub.client.share.ShareClient;
import com.djnightclub.dj.TrackIds;
import com.djnightclub.util.ErrorText;
import com.djnightclub.util.ModPaths;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Supplier;
import java.util.stream.Stream;

public final class MusicLibrary {
   private static final int MAX_DEPTH = 4;
   private static final int MAX_TRACKS = 2000;
   private static final MusicLibrary INSTANCE = new MusicLibrary(ModPaths::music, "Biblioteca musical", false);
   private static final MusicLibrary SAMPLER = new MusicLibrary(ModPaths::sampler, "Sampler", true);
   private final Supplier<Path> dir;
   private final String label;
   private final boolean hashFiles;
   private final ExecutorService scanner = Executors.newSingleThreadExecutor((r) -> {
      Thread thread = new Thread(r, "DJNightclub-LibraryScan");
      thread.setDaemon(true);
      return thread;
   });
   private volatile List<TrackInfo> tracks = List.of();
   private volatile List<String> folders = List.of();
   private volatile List<String> scannedFolders = List.of();
   private volatile boolean scanning;
   private volatile String lastError = "";
   private volatile long lastScanMillis;

   public static MusicLibrary get() {
      return INSTANCE;
   }

   public static MusicLibrary sampler() {
      return SAMPLER;
   }

   private MusicLibrary(Supplier<Path> dir, String label, boolean hashFiles) {
      this.dir = dir;
      this.label = label;
      this.hashFiles = hashFiles;
   }

   public Path directory() {
      return this.dir.get();
   }

   public boolean ensureDirectory() {
      try {
         Files.createDirectories(this.directory());
         return true;
      } catch (IOException ioexception) {
         this.lastError = "No se pudo crear la carpeta de m\u00fasica: " + ioexception.getMessage();
         DJNightclub.LOGGER.error(this.lastError);
         return false;
      }
   }

   public List<TrackInfo> tracks() {
      return this.tracks;
   }

   public List<String> folders() {
      return this.folders;
   }

   public CompletableFuture<String> modify(MusicLibrary.FileOp op) {
      this.scanning = true;
      return CompletableFuture.supplyAsync(() -> {
         String s1;
         try {
            if (!this.ensureDirectory()) {
               throw new LibraryFiles.Failure("dj_nightclub.library.err.missing", this.directory().toString());
            }

            String s = op.apply(this.directory());
            this.publish(this.scan());
            s1 = s;
         } catch (LibraryFiles.Failure libraryfiles$failure) {
            this.publish(this.scan());
            throw new CompletionException(libraryfiles$failure);
         } finally {
            this.scanning = false;
            this.lastScanMillis = System.currentTimeMillis();
         }

         return s1;
      }, this.scanner);
   }

   public boolean isScanning() {
      return this.scanning;
   }

   public String lastError() {
      return this.lastError;
   }

   public long lastScanMillis() {
      return this.lastScanMillis;
   }

   public Optional<TrackInfo> find(String id) {
      for(TrackInfo trackinfo : this.tracks) {
         if (trackinfo.id().equals(id)) {
            return Optional.of(trackinfo);
         }
      }

      return Optional.empty();
   }

   public CompletableFuture<List<TrackInfo>> refresh() {
      this.scanning = true;
      return CompletableFuture.supplyAsync(this::scan, this.scanner).whenComplete((list, err) -> {
         this.scanning = false;
         this.lastScanMillis = System.currentTimeMillis();
         if (err != null) {
            this.lastError = "Error al leer la biblioteca: " + err.getMessage();
            DJNightclub.LOGGER.error("Error al escanear la biblioteca musical", err);
         } else {
            this.publish(list);
         }

      });
   }

   private void publish(List<TrackInfo> list) {
      this.folders = this.scannedFolders;
      this.tracks = list;
   }

   private List<TrackInfo> scan() {
      if (!this.ensureDirectory()) {
         return List.of();
      } else {
         this.lastError = "";
         Path path = this.directory();
         List<TrackInfo> list = new ArrayList<>();
         List<String> list1 = new ArrayList<>();

         try (Stream<Path> stream = Files.walk(path, 4)) {
            List<Path> list2 = stream.toList();

            for(Path path1 : list2) {
               if (!path1.equals(path) && path.relativize(path1).getNameCount() <= 3 && Files.isDirectory(path1, LinkOption.NOFOLLOW_LINKS)) {
                  list1.add(toId(path, path1));
               }
            }

            for(Path path2 : list2.stream().filter((px) -> {
               return Files.isRegularFile(px, LinkOption.NOFOLLOW_LINKS);
            }).filter((px) -> {
               return TrackIds.SUPPORTED_EXTENSIONS.contains(TrackIds.extension(px.getFileName().toString()));
            }).limit(2000L).toList()) {
               String s = toId(path, path2);
               if (!TrackIds.isValid(s)) {
                  list.add(new TrackInfo(s, 0L, -1L, "", "", ErrorText.encode("dj_nightclub.err.bad_name")));
               } else {
                  list.add(probe(s, path2));
               }
            }
         } catch (IOException ioexception) {
            this.lastError = "No se pudo leer la carpeta de m\u00fasica: " + ioexception.getMessage();
            DJNightclub.LOGGER.error(this.lastError);
         }

         list.sort(Comparator.comparing((tx) -> {
            return tx.id().toLowerCase(Locale.ROOT);
         }));
         list1.sort(Comparator.comparing((d) -> {
            return d.toLowerCase(Locale.ROOT);
         }));
         this.scannedFolders = List.copyOf(list1);
         DJNightclub.LOGGER.info("{}: {} archivo(s) en {}", new Object[]{this.label, list.size(), path});
         if (this.hashFiles) {
            for(TrackInfo trackinfo : list) {
               if (trackinfo.playable()) {
                  this.resolve(trackinfo.id()).ifPresent(ShareClient::hash);
               }
            }
         }

         return Collections.unmodifiableList(list);
      }
   }

   private static String toId(Path root, Path file) {
      Path path = root.relativize(file);
      StringBuilder stringbuilder = new StringBuilder();

      for(Path path1 : path) {
         if (!stringbuilder.isEmpty()) {
            stringbuilder.append('/');
         }

         stringbuilder.append(path1.toString());
      }

      return stringbuilder.toString();
   }

   private static TrackInfo probe(String id, Path file) {
      long i;
      try {
         i = Files.size(file);
      } catch (IOException ioexception) {
         return new TrackInfo(id, 0L, -1L, "", "", ErrorText.encode("dj_nightclub.err.unreadable"));
      }

      if (i == 0L) {
         return new TrackInfo(id, 0L, -1L, "", "", ErrorText.encode("dj_nightclub.err.empty_file"));
      } else {
         try (AudioDecoder audiodecoder = DecoderFactory.open(file)) {
            String s = "";
            String s1 = "";
            if (audiodecoder instanceof OggDecoder) {
               OggDecoder oggdecoder = (OggDecoder)audiodecoder;
               Map<String, String> map = oggdecoder.readComments();
               s = clean(map.getOrDefault("TITLE", ""));
               s1 = clean(map.getOrDefault("ARTIST", ""));
            }

            return new TrackInfo(id, i, audiodecoder.lengthMs(), s, s1, "");
         } catch (RuntimeException | LinkageError | IOException ioexception1) {
            return new TrackInfo(id, i, -1L, "", "", ioexception1.getMessage() == null ? ErrorText.encode("dj_nightclub.err.unknown_format") : ioexception1.getMessage());
         }
      }
   }

   private static String clean(String s) {
      StringBuilder stringbuilder = new StringBuilder();

      for(int i = 0; i < s.length() && stringbuilder.length() < 100; ++i) {
         char c0 = s.charAt(i);
         if (c0 >= ' ' && c0 != 127 && c0 != 167) {
            stringbuilder.append(c0);
         }
      }

      return stringbuilder.toString().trim();
   }

   public Optional<Path> resolve(String id) {
      return resolveIn(this.directory(), id);
   }

   public static Optional<Path> resolveIn(Path musicDir, String id) {
      if (!TrackIds.isValid(id)) {
         return Optional.empty();
      } else {
         try {
            Path path = musicDir.toRealPath();
            Path path1 = path.resolve(id).normalize();
            if (path1.startsWith(path) && Files.isRegularFile(path1)) {
               Path path2 = path1.toRealPath();
               return !path2.startsWith(path) ? Optional.empty() : Optional.of(path2);
            } else {
               return Optional.empty();
            }
         } catch (SecurityException | InvalidPathException | IOException ioexception) {
            return Optional.empty();
         }
      }
   }

   @FunctionalInterface
   public interface FileOp {
      String apply(Path var1) throws LibraryFiles.Failure;
   }
}
