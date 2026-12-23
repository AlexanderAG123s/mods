package com.djnightclub.share;

import com.djnightclub.util.ModPaths;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Optional;
import java.util.regex.Pattern;

public final class SharedTracks {
   public static final int CHUNK = 30000;
   private static final Pattern HASH = Pattern.compile("[0-9a-f]{64}");
   private static final String[] EXTENSIONS = new String[]{"ogg", "wav", "mp3", "png", "jpg", "gif", "mp4", "mkv"};

   private SharedTracks() {
   }

   public static boolean isValidHash(String hash) {
      return hash != null && HASH.matcher(hash).matches();
   }

   public static Path directory() {
      return ModPaths.shared();
   }

   public static Optional<Path> find(String hash) {
      if (!isValidHash(hash)) {
         return Optional.empty();
      } else {
         for(String s : EXTENSIONS) {
            Path path = directory().resolve(hash + "." + s);
            if (Files.isRegularFile(path)) {
               return Optional.of(path);
            }
         }

         return Optional.empty();
      }
   }

   public static Path target(String hash, String ext) {
      return directory().resolve(hash + "." + ext);
   }

   public static String detectExtension(byte[] h, int n) {
      if (n >= 4 && h[0] == 79 && h[1] == 103 && h[2] == 103 && h[3] == 83) {
         return "ogg";
      } else if (n >= 12 && h[0] == 82 && h[1] == 73 && h[2] == 70 && h[3] == 70 && h[8] == 87 && h[9] == 65 && h[10] == 86 && h[11] == 69) {
         return "wav";
      } else if (n >= 3 && h[0] == 73 && h[1] == 68 && h[2] == 51) {
         return "mp3";
      } else if (n >= 2 && (h[0] & 255) == 255 && (h[1] & 224) == 224 && (h[1] & 6) != 0) {
         return "mp3";
      } else if (n >= 8 && (h[0] & 255) == 137 && h[1] == 80 && h[2] == 78 && h[3] == 71) {
         return "png";
      } else if (n >= 3 && (h[0] & 255) == 255 && (h[1] & 255) == 216 && (h[2] & 255) == 255) {
         return "jpg";
      } else if (n >= 6 && h[0] == 71 && h[1] == 73 && h[2] == 70 && h[3] == 56) {
         return "gif";
      } else if (n >= 8 && h[4] == 102 && h[5] == 116 && h[6] == 121 && h[7] == 112) {
         return "mp4";
      } else {
         return n >= 4 && (h[0] & 255) == 26 && (h[1] & 255) == 69 && (h[2] & 255) == 223 && (h[3] & 255) == 163 ? "mkv" : null;
      }
   }

   public static MessageDigest sha256() {
      try {
         return MessageDigest.getInstance("SHA-256");
      } catch (NoSuchAlgorithmException nosuchalgorithmexception) {
         throw new IllegalStateException(nosuchalgorithmexception);
      }
   }

   public static String hex(byte[] digest) {
      return HexFormat.of().formatHex(digest);
   }

   public static String hashFile(Path file) throws IOException {
      MessageDigest messagedigest = sha256();

      try (InputStream inputstream = Files.newInputStream(file)) {
         byte[] abyte = new byte[65536];

         int i;
         while((i = inputstream.read(abyte)) > 0) {
            messagedigest.update(abyte, 0, i);
         }
      }

      return hex(messagedigest.digest());
   }
}
