package com.djnightclub.client.library;

import com.djnightclub.dj.TrackIds;
import java.io.IOException;
import java.nio.file.DirectoryNotEmptyException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.FileSystemException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Stream;

public final class LibraryFiles {
   public static final int MAX_NAME = 64;
   public static final int MAX_FOLDER_DEPTH = 3;
   private static final Set<String> RESERVED = Set.of("con", "prn", "aux", "nul", "com1", "com2", "com3", "com4", "com5", "com6", "com7", "com8", "com9", "lpt1", "lpt2", "lpt3", "lpt4", "lpt5", "lpt6", "lpt7", "lpt8", "lpt9");

   private LibraryFiles() {
   }

   public static String checkName(String raw) throws LibraryFiles.Failure {
      String s = raw == null ? "" : raw.strip();
      if (s.isEmpty()) {
         throw new LibraryFiles.Failure("dj_nightclub.library.err.name_empty");
      } else if (s.length() > 64) {
         throw new LibraryFiles.Failure("dj_nightclub.library.err.name_long", 64);
      } else {
         for(int i = 0; i < s.length(); ++i) {
            char c0 = s.charAt(i);
            if (c0 < ' ' || c0 == 127 || "/\\:*?\"<>|".indexOf(c0) >= 0) {
               throw new LibraryFiles.Failure("dj_nightclub.library.err.name_chars", "/ \\ : * ? \" < > |");
            }
         }

         if (!s.equals(".") && !s.equals("..") && !s.endsWith(".")) {
            String s1 = s.contains(".") ? s.substring(0, s.indexOf(46)) : s;
            if (RESERVED.contains(s1.toLowerCase(Locale.ROOT))) {
               throw new LibraryFiles.Failure("dj_nightclub.library.err.name_reserved", s);
            } else {
               return s;
            }
         } else {
            throw new LibraryFiles.Failure("dj_nightclub.library.err.name_dot");
         }
      }
   }

   public static String parent(String rel) {
      int i = rel.lastIndexOf(47);
      return i < 0 ? "" : rel.substring(0, i);
   }

   public static String fileName(String rel) {
      return rel.substring(rel.lastIndexOf(47) + 1);
   }

   public static String join(String folder, String name) {
      return folder.isEmpty() ? name : folder + "/" + name;
   }

   public static int depth(String folder) {
      return folder.isEmpty() ? 0 : (int)folder.chars().filter((c) -> {
         return c == 47;
      }).count() + 1;
   }

   public static String createFolder(Path root, String parent, String name) throws LibraryFiles.Failure {
      String s = checkName(name);
      if (depth(parent) + 1 > 3) {
         throw new LibraryFiles.Failure("dj_nightclub.library.err.too_deep", 3);
      } else {
         Path path = folder(root, parent);
         Path path1 = inside(root, path.resolve(s));
         if (Files.exists(path1, LinkOption.NOFOLLOW_LINKS)) {
            throw new LibraryFiles.Failure("dj_nightclub.library.err.exists", s);
         } else {
            try {
               Files.createDirectory(path1);
            } catch (FileAlreadyExistsException filealreadyexistsexception) {
               throw new LibraryFiles.Failure("dj_nightclub.library.err.exists", s);
            } catch (IOException ioexception) {
               throw io(ioexception);
            }

            return join(parent, s);
         }
      }
   }

   public static String rename(Path root, String rel, boolean isFolder, String newName) throws LibraryFiles.Failure {
      String s = checkName(newName);
      Path path = existing(root, rel, isFolder);
      String s1 = s;
      if (!isFolder) {
         String s2 = TrackIds.extension(rel);
         if (!s.toLowerCase(Locale.ROOT).endsWith("." + s2)) {
            s1 = s + "." + s2;
         }

         if (s1.length() > 68) {
            throw new LibraryFiles.Failure("dj_nightclub.library.err.name_long", 64);
         }
      }

      String s3 = join(parent(rel), s1);
      if (s3.equals(rel)) {
         return rel;
      } else if (!isFolder && !TrackIds.isValid(s3)) {
         throw new LibraryFiles.Failure("dj_nightclub.library.err.path_long");
      } else {
         Path path1 = inside(root, path.getParent().resolve(s1));
         move(path, path1, s1);
         return s3;
      }
   }

   public static String move(Path root, String rel, boolean isFolder, String targetFolder) throws LibraryFiles.Failure {
      Path path = existing(root, rel, isFolder);
      Path path1 = folder(root, targetFolder);
      if (!isFolder || !targetFolder.equals(rel) && !targetFolder.startsWith(rel + "/")) {
         String s = fileName(rel);
         String s1 = join(targetFolder, s);
         if (s1.equals(rel)) {
            return rel;
         } else {
            if (isFolder) {
               if (depth(targetFolder) + 1 + subfolderDepth(path) > 3) {
                  throw new LibraryFiles.Failure("dj_nightclub.library.err.too_deep", 3);
               }
            } else if (!TrackIds.isValid(s1)) {
               throw new LibraryFiles.Failure("dj_nightclub.library.err.path_long");
            }

            move(path, inside(root, path1.resolve(s)), s);
            return s1;
         }
      } else {
         throw new LibraryFiles.Failure("dj_nightclub.library.err.into_itself");
      }
   }

   public static boolean hasContents(Path root, String folderRel) throws LibraryFiles.Failure {
      Path path = folder(root, folderRel);

      try (Stream<Path> stream = Files.list(path)) {
         return stream.findAny().isPresent();
      } catch (IOException ioexception) {
         throw io(ioexception);
      }
   }

   public static String delete(Path root, String rel, boolean isFolder) throws LibraryFiles.Failure {
      Path path = existing(root, rel, isFolder);

      try {
         if (isFolder) {
            List<Path> list;
            try (Stream<Path> stream = Files.walk(path)) {
               list = stream.sorted(Comparator.reverseOrder()).toList();
            }

            for(Path path1 : list) {
               Files.delete(path1);
            }
         } else {
            Files.delete(path);
         }
      } catch (IOException ioexception) {
         throw io(ioexception);
      }

      return parent(rel);
   }

   public static Path folder(Path root, String rel) throws LibraryFiles.Failure {
      Path path = realRoot(root);
      if (rel.isEmpty()) {
         return path;
      } else {
         Path path1 = resolveRel(path, rel);
         if (!Files.isDirectory(path1, LinkOption.NOFOLLOW_LINKS)) {
            throw new LibraryFiles.Failure("dj_nightclub.library.err.missing", rel);
         } else {
            return inside(root, path1);
         }
      }
   }

   private static Path existing(Path root, String rel, boolean isFolder) throws LibraryFiles.Failure {
      if (rel.isEmpty()) {
         throw new LibraryFiles.Failure("dj_nightclub.library.err.missing", "/");
      } else if (isFolder) {
         return folder(root, rel);
      } else {
         Path path = resolveRel(realRoot(root), rel);
         if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)) {
            throw new LibraryFiles.Failure("dj_nightclub.library.err.missing", rel);
         } else {
            return inside(root, path);
         }
      }
   }

   private static Path resolveRel(Path realRoot, String rel) throws LibraryFiles.Failure {
      for(String s : rel.split("/", -1)) {
         if (s.isEmpty() || s.equals(".") || s.equals("..") || s.contains("\\") || s.contains(":")) {
            throw new LibraryFiles.Failure("dj_nightclub.library.err.missing", rel);
         }
      }

      try {
         return realRoot.resolve(rel).normalize();
      } catch (InvalidPathException invalidpathexception) {
         throw new LibraryFiles.Failure("dj_nightclub.library.err.missing", rel);
      }
   }

   static Path inside(Path root, Path p) throws LibraryFiles.Failure {
      Path path = realRoot(root);
      Path path1 = p.toAbsolutePath().normalize();
      if (path1.startsWith(path) && !path1.equals(path)) {
         try {
            Path path2 = Files.exists(path1, LinkOption.NOFOLLOW_LINKS) ? path1 : path1.getParent();
            if (Files.isSymbolicLink(path1)) {
               throw new LibraryFiles.Failure("dj_nightclub.library.err.outside");
            } else if (!path2.toRealPath().startsWith(path)) {
               throw new LibraryFiles.Failure("dj_nightclub.library.err.outside");
            } else {
               return path1;
            }
         } catch (IOException ioexception) {
            throw new LibraryFiles.Failure("dj_nightclub.library.err.outside");
         }
      } else {
         throw new LibraryFiles.Failure("dj_nightclub.library.err.outside");
      }
   }

   private static Path realRoot(Path root) throws LibraryFiles.Failure {
      try {
         return root.toRealPath();
      } catch (IOException ioexception) {
         throw new LibraryFiles.Failure("dj_nightclub.library.err.missing", root.toString());
      }
   }

   private static int subfolderDepth(Path dir) throws LibraryFiles.Failure {
      try (Stream<Path> stream = Files.walk(dir, 4)) {
         return stream.filter((p) -> {
            return Files.isDirectory(p, LinkOption.NOFOLLOW_LINKS);
         }).mapToInt((p) -> {
            return dir.relativize(p).getNameCount() - (p.equals(dir) ? 1 : 0);
         }).max().orElse(0);
      } catch (IOException ioexception) {
         throw io(ioexception);
      }
   }

   private static void move(Path source, Path target, String shownName) throws LibraryFiles.Failure {
      try {
         boolean flag = Files.exists(target, LinkOption.NOFOLLOW_LINKS) && Files.isSameFile(source, target);
         if (flag) {
            Path path = source.resolveSibling(String.valueOf((Object)source.getFileName()) + ".renaming");
            if (Files.exists(path, LinkOption.NOFOLLOW_LINKS)) {
               throw new LibraryFiles.Failure("dj_nightclub.library.err.exists", path.getFileName());
            } else {
               Files.move(source, path);
               Files.move(path, target);
            }
         } else if (Files.exists(target, LinkOption.NOFOLLOW_LINKS)) {
            throw new LibraryFiles.Failure("dj_nightclub.library.err.exists", shownName);
         } else {
            Files.move(source, target);
         }
      } catch (DirectoryNotEmptyException | FileAlreadyExistsException filealreadyexistsexception) {
         throw new LibraryFiles.Failure("dj_nightclub.library.err.exists", shownName);
      } catch (IOException ioexception) {
         throw io(ioexception);
      }
   }

   private static LibraryFiles.Failure io(IOException e) {
      if (e instanceof FileSystemException filesystemexception) {
         if (filesystemexception.getReason() != null) {
            return new LibraryFiles.Failure("dj_nightclub.library.err.io", filesystemexception.getReason());
         }
      }

      return new LibraryFiles.Failure("dj_nightclub.library.err.io", String.valueOf((Object)e.getMessage()));
   }

   public static final class Failure extends Exception {
      private final String key;
      private final Object[] args;

      public Failure(String key, Object... args) {
         super(key);
         this.key = key;
         this.args = args;
      }

      public String key() {
         return this.key;
      }

      public Object[] args() {
         return this.args;
      }
   }
}
