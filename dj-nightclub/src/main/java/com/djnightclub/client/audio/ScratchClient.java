package com.djnightclub.client.audio;

import com.djnightclub.network.ModNetwork;
import com.djnightclub.network.ScratchPackets;
import net.minecraft.core.BlockPos;

public final class ScratchClient {
   private static final double LOCAL_TAU = 0.025D;
   private static final double REMOTE_TAU = 0.07D;
   private static final long SEND_INTERVAL_MS = 50L;
   private static final long KEEPALIVE_MS = 250L;
   private static long lastSent;
   private static long lastSentPos = -1L;

   private ScratchClient() {
   }

   public static void local(BlockPos table, int deck, long positionMs, boolean broadcast) {
      TableChannel tablechannel = AudioEngine.get().getChannel(table);
      if (tablechannel != null) {
         AudioEngine.get().scratch(tablechannel, deck, positionMs, 0.025D);
         if (broadcast) {
            long i = System.currentTimeMillis();
            boolean flag = positionMs != lastSentPos;
            if (flag && i - lastSent >= 50L || i - lastSent >= 250L) {
               ModNetwork.sendToServer(new ScratchPackets.Scratch(table, deck, true, positionMs));
               lastSent = i;
               lastSentPos = positionMs;
            }

         }
      }
   }

   public static void localEnd(BlockPos table, int deck, long positionMs, boolean broadcast) {
      TableChannel tablechannel = AudioEngine.get().getChannel(table);
      if (tablechannel != null) {
         AudioEngine.get().scratchEnd(tablechannel, deck);
      }

      if (broadcast) {
         ModNetwork.sendToServer(new ScratchPackets.Scratch(table, deck, false, positionMs));
      }

      lastSentPos = -1L;
   }

   public static void onRemote(BlockPos table, int deck, boolean active, long positionMs) {
      TableChannel tablechannel = AudioEngine.get().getChannel(table);
      if (tablechannel != null && tablechannel.status(deck).loaded()) {
         if (active) {
            AudioEngine.get().scratch(tablechannel, deck, positionMs, 0.07D);
         } else {
            AudioEngine.get().scratchEnd(tablechannel, deck);
         }

      }
   }
}
