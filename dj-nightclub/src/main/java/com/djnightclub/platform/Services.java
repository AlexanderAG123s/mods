package com.djnightclub.platform;

public final class Services {
   private static Platform platform;

   private Services() {
   }

   public static void init(Platform p) {
      platform = p;
   }

   public static Platform platform() {
      if (platform == null) {
         throw new IllegalStateException("DJ Nightclub: el cargador no ha instalado su Platform");
      } else {
         return platform;
      }
   }
}
