package com.djnightclub.client;

import com.djnightclub.client.library.MusicLibrary;
import com.djnightclub.client.library.TrackInfo;
import com.djnightclub.client.share.ShareClient;
import com.djnightclub.dj.QueueEntry;
import com.djnightclub.dj.SourceType;
import com.djnightclub.network.ModNetwork;
import com.djnightclub.network.QueuePacket;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

public final class ClientQueue {
   private static final ArrayDeque<ClientQueue.Pending> PENDING = new ArrayDeque<>();
   private static int cooldown;

   private ClientQueue() {
   }

   public static QueueEntry fromTrack(TrackInfo t) {
      return QueueEntry.of(SourceType.LOCAL_FILE, t.id(), "", t.durationMs(), t.title()).orElseThrow();
   }

   public static int add(BlockPos pos, List<QueueEntry> entries) {
      List<CompletableFuture<Optional<QueueEntry>>> list = new ArrayList<>();

      for(QueueEntry queueentry : entries) {
         if (queueentry.source() == SourceType.LOCAL_FILE && queueentry.hash().isEmpty()) {
            Optional<Path> optional = MusicLibrary.get().resolve(queueentry.id());
            if (!optional.isEmpty()) {
               list.add(ShareClient.hash(optional.get()).handle((h, err) -> {
                  return QueueEntry.of(queueentry.source(), queueentry.id(), err == null && h != null ? h : "", queueentry.durationMs(), queueentry.title());
               }));
            }
         } else {
            list.add(CompletableFuture.completedFuture(Optional.of(queueentry)));
         }
      }

      int i = list.size();
      cooldown = Math.max(cooldown, 3);
      BlockPos blockpos = pos.immutable();
      CompletableFuture.allOf(list.toArray((x$0) -> {
         return new CompletableFuture[x$0];
      })).whenComplete((v, err) -> {
         Minecraft.getInstance().execute(() -> {
            List<QueueEntry> list1 = new ArrayList<>();

            for(CompletableFuture<Optional<QueueEntry>> completablefuture : list) {
               completablefuture.getNow(Optional.empty()).ifPresent(list1::add);
            }

            for(int j = 0; j < list1.size(); j += 50) {
               PENDING.add(new ClientQueue.Pending(blockpos, List.copyOf(list1.subList(j, Math.min(list1.size(), j + 50)))));
            }

         });
      });
      return i;
   }

   public static void tick() {
      if (cooldown > 0) {
         --cooldown;
      } else {
         ClientQueue.Pending clientqueue$pending = PENDING.poll();
         if (clientqueue$pending != null) {
            ModNetwork.sendToServer(QueuePacket.add(clientqueue$pending.pos(), clientqueue$pending.entries()));
            cooldown = 3;
         }
      }
   }

   public static void clear() {
      PENDING.clear();
   }

   private static record Pending(BlockPos pos, List<QueueEntry> entries) {
   }
}
