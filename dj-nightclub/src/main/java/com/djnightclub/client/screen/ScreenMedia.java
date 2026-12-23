package com.djnightclub.client.screen;

import com.djnightclub.DJNightclub;
import com.djnightclub.client.share.ShareClient;
import com.djnightclub.screen.ScreenContent;
import com.djnightclub.share.SharedTracks;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.minecraft.Util;
import net.minecraft.Util.OS;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.tinyfd.TinyFileDialogs;

public final class ScreenMedia {
   public static final long MAX_IMAGE = 16777216L;
   public static final long MAX_VIDEO = 536870912L;

   private ScreenMedia() {
   }

   public static void importFiles(List<Path> files, Consumer<ScreenMedia.Imported> done) {
      List<CompletableFuture<ScreenContent.Image>> list = new ArrayList<>();

      for(Path path : files) {
         list.add(importOne(path));
      }

      CompletableFuture.allOf(list.toArray((x$0) -> {
         return new CompletableFuture[x$0];
      })).whenComplete((v, err) -> {
         Minecraft.getInstance().execute(() -> {
            List<ScreenContent.Image> list1 = new ArrayList<>();
            int i = 0;

            for(CompletableFuture<ScreenContent.Image> completablefuture : list) {
               ScreenContent.Image screencontent$image = completablefuture.getNow((ScreenContent.Image)null);
               if (screencontent$image != null) {
                  list1.add(screencontent$image);
               } else {
                  ++i;
               }
            }

            done.accept(new ScreenMedia.Imported(list1, i));
         });
      });
   }

   private static CompletableFuture<ScreenContent.Image> importOne(Path file) {
      String s = cleanName(file.getFileName().toString());
      if (s != null && Files.isRegularFile(file)) {
         try {
            long i = Files.size(file);
            if (i <= 0L || i > (ScreenContent.isVideoName(s) ? 536870912L : 16777216L)) {
               return CompletableFuture.completedFuture((ScreenContent.Image)null);
            }
         } catch (Exception exception) {
            return CompletableFuture.completedFuture((ScreenContent.Image)null);
         }

         return ShareClient.hash(file).thenApplyAsync((hash) -> {
            if (hash != null && !hash.isEmpty()) {
               try {
                  byte[] abyte;
                  try (InputStream inputstream = Files.newInputStream(file)) {
                     abyte = inputstream.readNBytes(16);
                  }

                  String s1 = SharedTracks.detectExtension(abyte, abyte.length);
                  if (s1 != null && !s1.equals("ogg") && !s1.equals("wav") && !s1.equals("mp3")) {
                     Path path = SharedTracks.target(hash, s1);
                     if (!Files.isRegularFile(path)) {
                        Files.createDirectories(path.getParent());
                        Path path1 = Files.createTempFile(path.getParent(), "imp-", ".part");
                        Files.copy(file, path1, StandardCopyOption.REPLACE_EXISTING);
                        Files.move(path1, path, StandardCopyOption.REPLACE_EXISTING);
                     }

                     return ScreenContent.Image.of(false, s, hash).orElse((ScreenContent.Image)null);
                  } else {
                     return null;
                  }
               } catch (Exception exception1) {
                  DJNightclub.LOGGER.warn("No se pudo importar {}: {}", file, exception1.toString());
                  return null;
               }
            } else {
               return null;
            }
         }, Util.backgroundExecutor());
      } else {
         return CompletableFuture.completedFuture((ScreenContent.Image)null);
      }
   }

   static String cleanName(String raw) {
      StringBuilder stringbuilder = new StringBuilder();

      for(char c0 : raw.toCharArray()) {
         if (c0 != '/' && c0 != '\\' && c0 != ':' && c0 >= ' ' && c0 != 127 && c0 != 167) {
            stringbuilder.append(c0);
         } else {
            stringbuilder.append('_');
         }
      }

      String s = stringbuilder.toString().replace("..", "_");
      if (s.length() > 120) {
         s = s.substring(s.length() - 120);
      }

      return ScreenContent.Image.isValidName(s) ? s : null;
   }

   public static void chooseFiles(boolean videos, Consumer<List<Path>> chosen) {
      Runnable runnable = () -> {
         List<Path> list = new ArrayList<>();

         try {
            MemoryStack memorystack = MemoryStack.stackPush();

            try {
               String[] astring = videos ? new String[]{"*.mp4", "*.webm", "*.mkv", "*.mov", "*.m4v"} : new String[]{"*.png", "*.jpg", "*.jpeg", "*.gif", "*.mp4", "*.webm", "*.mkv", "*.mov", "*.m4v"};
               PointerBuffer pointerbuffer = memorystack.mallocPointer(astring.length);

               for(String s : astring) {
                  pointerbuffer.put(memorystack.UTF8(s));
               }

               pointerbuffer.flip();
               String s2 = TinyFileDialogs.tinyfd_openFileDialog(I18n.get("dj_nightclub.screen.import_title", new Object[0]), (CharSequence)null, pointerbuffer, I18n.get(videos ? "dj_nightclub.screen.import_filter_video" : "dj_nightclub.screen.import_filter", new Object[0]), !videos);
               if (s2 != null) {
                  for(String s1 : s2.split("\\|")) {
                     if (!s1.isBlank()) {
                        list.add(Path.of(s1));
                     }
                  }
               }
            } catch (Throwable throwable1) {
               if (memorystack != null) {
                  try {
                     memorystack.close();
                  } catch (Throwable throwable) {
                     throwable1.addSuppressed(throwable);
                  }
               }

               throw throwable1;
            }

            if (memorystack != null) {
               memorystack.close();
            }
         } catch (Throwable throwable2) {
            DJNightclub.LOGGER.warn("No se pudo abrir la ventana para elegir archivos: {}", throwable2.toString());
         }

         Minecraft.getInstance().execute(() -> {
            chosen.accept(list);
         });
      };
      if (Util.getPlatform() == OS.OSX) {
         runnable.run();
      } else {
         Thread thread = new Thread(runnable, "DJNightclub-ChooseFile");
         thread.setDaemon(true);
         thread.start();
      }

   }

   public static List<String> folders() {
      List<String> list = new ArrayList<>();
      list.add("");
      Path path = ScreenImages.directory();
      if (!Files.isDirectory(path)) {
         return list;
      } else {
         try (Stream<Path> stream = Files.walk(path, 3)) {
            stream.filter((x$0) -> {
               return Files.isDirectory(x$0);
            }).filter((p) -> {
               return !p.equals(path);
            }).forEach((p) -> {
               String s = path.relativize(p).toString().replace('\\', '/');
               if (ScreenContent.isValidFolder(s)) {
                  list.add(s);
               }

            });
         } catch (Exception exception) {
         }

         list.subList(1, list.size()).sort(String.CASE_INSENSITIVE_ORDER);
         return list;
      }
   }

   public static List<String> filesIn(String folder) {
      List<String> list = new ArrayList<>();
      Path path = ScreenImages.directory();
      Path path1 = folder.isEmpty() ? path : path.resolve(folder).normalize();
      if (path1.startsWith(path.normalize()) && Files.isDirectory(path1)) {
         try (Stream<Path> stream = Files.list(path1)) {
            stream.filter((x$0) -> {
               return Files.isRegularFile(x$0);
            }).forEach((p) -> {
               String s = path.relativize(p).toString().replace('\\', '/');
               if (ScreenContent.Image.isValidName(s)) {
                  list.add(s);
               }

            });
         } catch (Exception exception) {
         }

         list.sort(String.CASE_INSENSITIVE_ORDER);
         return list.size() > 64 ? list.subList(0, 64) : list;
      } else {
         return list;
      }
   }

   public static void scanFolder(String folder, Consumer<List<ScreenContent.Image>> done) {
      List<String> list = filesIn(folder);
      List<CompletableFuture<ScreenContent.Image>> list1 = new ArrayList<>();

      for(String s : list) {
         Optional<Path> optional = ScreenImages.resolveLocal(s);
         if (!optional.isEmpty()) {
            list1.add(ShareClient.hash(optional.get()).thenApply((h) -> {
               return ScreenContent.Image.of(false, s, h).orElse((ScreenContent.Image)null);
            }));
         }
      }

      CompletableFuture.allOf(list1.toArray((x$0) -> {
         return new CompletableFuture[x$0];
      })).whenComplete((v, err) -> {
         Minecraft.getInstance().execute(() -> {
            List<ScreenContent.Image> list2 = new ArrayList<>();

            for(CompletableFuture<ScreenContent.Image> completablefuture : list1) {
               ScreenContent.Image screencontent$image = completablefuture.getNow((ScreenContent.Image)null);
               if (screencontent$image != null) {
                  list2.add(screencontent$image);
               }
            }

            done.accept(list2);
         });
      });
   }

   public static record Imported(List<ScreenContent.Image> items, int skipped) {
   }
}
