package com.djnightclub.util;

import com.djnightclub.DJNightclub;
import com.djnightclub.platform.Services;
import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.stream.Stream;

public final class ModPaths {
   public static final String COMMON_CONFIG = "dj_nightclub/common.toml";
   public static final String CLIENT_CONFIG = "dj_nightclub/client.toml";

   private ModPaths() {
   }

   public static Path root() {
      return Services.platform().configDir().resolve("dj_nightclub");
   }

   public static Path music() {
      return root().resolve("music");
   }

   public static Path sampler() {
      return root().resolve("sampler");
   }

   public static Path loadout() {
      return root().resolve("loadout");
   }

   public static Path shared() {
      return root().resolve("shared");
   }

   public static Path cache() {
      return root().resolve("cache");
   }

   public static Path legacyRoot() {
      return Services.platform().gameDir().resolve("DJCraft");
   }

   public static void migrate() {
      try {
         Files.createDirectories(root());
      } catch (IOException ioexception1) {
         DJNightclub.LOGGER.warn("No se pudo crear {}: {}", root(), ioexception1.getMessage());
      }

      migrateConfig("djcraft-common.toml", "dj_nightclub/common.toml");
      migrateConfig("djcraft-client.toml", "dj_nightclub/client.toml");
      Path path = legacyRoot();
      if (Files.isDirectory(path)) {
         for(String s : new String[]{"music", "shared", "cache"}) {
            Path path1 = path.resolve(s);
            if (Files.isDirectory(path1)) {
               Path path2 = root().resolve(s);

               try {
                  moveTree(path1, path2);
                  DJNightclub.LOGGER.info("Carpeta {} movida a {}", path1, path2);
               } catch (IOException ioexception) {
                  DJNightclub.LOGGER.warn("No se pudo mover {} a {}: {}", new Object[]{path1, path2, ioexception.getMessage()});
               }
            }
         }

         deleteIfEmpty(path);
      }
   }

   private static void migrateConfig(String oldName, String newName) {
      Path path = Services.platform().configDir();
      Path path1 = path.resolve(oldName);
      Path path2 = path.resolve(newName);
      if (Files.isRegularFile(path1) && !Files.exists(path2)) {
         try {
            Files.move(path1, path2);
            DJNightclub.LOGGER.info("Configuraci\u00f3n {} movida a {}", path1, path2);
         } catch (IOException ioexception) {
            DJNightclub.LOGGER.warn("No se pudo mover {} a {}: {}", new Object[]{path1, path2, ioexception.getMessage()});
         }

      }
   }

   private static void moveTree(final Path from, final Path to) throws IOException {
      Files.walkFileTree(from, new SimpleFileVisitor<Path>() {
         public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
            Files.createDirectories(to.resolve(from.relativize(dir).toString()));
            return FileVisitResult.CONTINUE;
         }

         public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
            Path path = to.resolve(from.relativize(file).toString());
            if (!Files.exists(path)) {
               Files.move(file, path, StandardCopyOption.ATOMIC_MOVE);
            }

            return FileVisitResult.CONTINUE;
         }

         public FileVisitResult postVisitDirectory(Path dir, IOException exc) {
            ModPaths.deleteIfEmpty(dir);
            return FileVisitResult.CONTINUE;
         }
      });
   }

   public static void deleteIfEmpty(Path dir) {
      try (Stream<Path> stream = Files.list(dir)) {
         if (stream.findAny().isEmpty()) {
            Files.delete(dir);
         }
      } catch (IOException ioexception) {
      }

   }
}
