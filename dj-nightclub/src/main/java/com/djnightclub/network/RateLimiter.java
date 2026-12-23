package com.djnightclub.network;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class RateLimiter {
   private static final Map<UUID, Map<String, Long>> LAST = new HashMap<>();

   private RateLimiter() {
   }

   static boolean allow(UUID player, String key, long minIntervalMs) {
      long i = System.currentTimeMillis();
      Map<String, Long> map = LAST.computeIfAbsent(player, (k) -> {
         return new HashMap();
      });
      Long olong = map.get(key);
      if (olong != null && i - olong < minIntervalMs) {
         return false;
      } else {
         map.put(key, i);
         return true;
      }
   }

   public static void onLogout(UUID player) {
      LAST.remove(player);
   }
}
