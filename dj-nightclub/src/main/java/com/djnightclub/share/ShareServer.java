package com.djnightclub.share;

import com.djnightclub.DJNightclub;
import com.djnightclub.block.entity.DJTableBlockEntity;
import com.djnightclub.config.DJNightclubConfig;
import com.djnightclub.dj.DeckState;
import com.djnightclub.network.ModNetwork;
import com.djnightclub.network.SharePackets;
import java.io.IOException;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileTime;
import java.security.MessageDigest;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;

public final class ShareServer {
   private static final int CHUNKS_PER_TICK = 8;
   private static final long REQUEST_TIMEOUT_MS = 60000L;
   private static final int MAX_QUEUED_DOWNLOADS = 4;
   private static final Map<String, ShareServer.Request> requested = new HashMap<>();
   private static final Map<UUID, ShareServer.Upload> uploads = new HashMap<>();
   private static final Map<String, Set<GlobalPos>> waiting = new HashMap<>();
   private static final Map<UUID, ArrayDeque<ShareServer.Download>> downloads = new HashMap<>();

   private ShareServer() {
   }

   private static boolean enabled() {
      return DJNightclubConfig.SHARE_TRACKS.get();
   }

   private static long maxBytes() {
      return (long)DJNightclubConfig.SHARE_MAX_MB.get().intValue() * 1024L * 1024L;
   }

   public static void onLoadLocal(ServerPlayer player, DJTableBlockEntity table, DeckState deck) {
      String s = deck.hash();
      if (enabled() && SharedTracks.isValidHash(s)) {
         if (SharedTracks.find(s).isPresent()) {
            deck.setShared(true);
         } else {
            waiting.computeIfAbsent(s, (h) -> {
               return new HashSet();
            }).add(GlobalPos.of(table.getLevel().dimension(), table.getBlockPos()));
            ShareServer.Request shareserver$request = requested.get(s);
            if (shareserver$request == null || System.currentTimeMillis() - shareserver$request.since() > 60000L) {
               requested.put(s, new ShareServer.Request(player.getUUID(), System.currentTimeMillis()));
               ModNetwork.sendToPlayer(player, new SharePackets.RequestUpload(s));
            }

         }
      }
   }

   public static void markShared(DeckState deck) {
      if (enabled() && SharedTracks.isValidHash(deck.hash()) && SharedTracks.find(deck.hash()).isPresent()) {
         deck.setShared(true);
      }

   }

   public static void onPadAssigned(ServerPlayer player, String hash) {
      if (enabled() && SharedTracks.isValidHash(hash) && !SharedTracks.find(hash).isPresent()) {
         ShareServer.Request shareserver$request = requested.get(hash);
         if (shareserver$request == null || System.currentTimeMillis() - shareserver$request.since() > 60000L) {
            requested.put(hash, new ShareServer.Request(player.getUUID(), System.currentTimeMillis()));
            ModNetwork.sendToPlayer(player, new SharePackets.RequestUpload(hash));
         }

      }
   }

   public static void onUploadChunk(ServerPlayer player, SharePackets.UploadChunk c) {
      if (enabled()) {
         ShareServer.Request shareserver$request = requested.get(c.hash());
         if (shareserver$request != null && shareserver$request.player().equals(player.getUUID())) {
            requested.put(c.hash(), new ShareServer.Request(shareserver$request.player(), System.currentTimeMillis()));
            ShareServer.Upload shareserver$upload = uploads.get(player.getUUID());

            try {
               if (c.offset() == 0L) {
                  if (shareserver$upload != null) {
                     shareserver$upload.abort();
                  }

                  if (c.total() <= 0L || c.total() > maxBytes()) {
                     reject(player, c.hash(), Component.translatable("dj_nightclub.message.share_too_big", new Object[]{DJNightclubConfig.SHARE_MAX_MB.get()}));
                     return;
                  }

                  String s = SharedTracks.detectExtension(c.data(), c.data().length);
                  if (s == null) {
                     reject(player, c.hash(), Component.translatable("dj_nightclub.message.share_bad_format"));
                     return;
                  }

                  Files.createDirectories(SharedTracks.directory());
                  Path path = Files.createTempFile(SharedTracks.directory(), "up-", ".part");
                  shareserver$upload = new ShareServer.Upload(c.hash(), c.total(), s, path, Files.newOutputStream(path));
                  uploads.put(player.getUUID(), shareserver$upload);
               } else if (shareserver$upload == null || !shareserver$upload.hash.equals(c.hash()) || c.offset() != shareserver$upload.received || c.total() != shareserver$upload.total) {
                  if (shareserver$upload != null) {
                     shareserver$upload.abort();
                  }

                  uploads.remove(player.getUUID());
                  return;
               }

               shareserver$upload.out.write(c.data());
               shareserver$upload.digest.update(c.data());
               shareserver$upload.received += (long)c.data().length;
               if (shareserver$upload.received > shareserver$upload.total) {
                  shareserver$upload.abort();
                  uploads.remove(player.getUUID());
                  return;
               }

               if (shareserver$upload.received == shareserver$upload.total) {
                  finishUpload(player, shareserver$upload);
               }
            } catch (IOException ioexception) {
               DJNightclub.LOGGER.warn("Error al recibir la canci\u00f3n {}: {}", c.hash(), ioexception.getMessage());
               if (shareserver$upload != null) {
                  shareserver$upload.abort();
               }

               uploads.remove(player.getUUID());
            }

         }
      }
   }

   private static void finishUpload(ServerPlayer player, ShareServer.Upload u) throws IOException {
      uploads.remove(player.getUUID());
      u.out.close();
      String s = SharedTracks.hex(u.digest.digest());
      if (!s.equals(u.hash)) {
         u.abort();
         requested.remove(u.hash);
         DJNightclub.LOGGER.warn("Canci\u00f3n descartada: la huella no coincide ({} != {})", s, u.hash);
      } else {
         Path path = SharedTracks.target(u.hash, u.ext);
         Files.move(u.temp, path, StandardCopyOption.REPLACE_EXISTING);
         requested.remove(u.hash);
         DJNightclub.LOGGER.info("Canci\u00f3n compartida guardada: {} ({} KB, de {})", new Object[]{path.getFileName(), u.total / 1024L, player.getGameProfile().getName()});
         trimStore(path);
         markShared(player.server, u.hash);
      }
   }

   private static void reject(ServerPlayer player, String hash, Component why) {
      requested.remove(hash);
      ShareServer.Upload shareserver$upload = uploads.remove(player.getUUID());
      if (shareserver$upload != null) {
         shareserver$upload.abort();
      }

      player.displayClientMessage(why, false);
   }

   private static void markShared(MinecraftServer server, String hash) {
      Set<GlobalPos> set = waiting.remove(hash);
      if (set != null) {
         for(GlobalPos globalpos : set) {
            ServerLevel serverlevel = server.getLevel(globalpos.dimension());
            if (serverlevel != null && serverlevel.isLoaded(globalpos.pos())) {
               BlockEntity changed = serverlevel.getBlockEntity(globalpos.pos());
               if (changed instanceof DJTableBlockEntity) {
                  DJTableBlockEntity djtableblockentity = (DJTableBlockEntity)changed;
                  boolean flag = false;

                  for(int i = 0; i < 2; ++i) {
                     DeckState deckstate = djtableblockentity.deck(i);
                     if (hash.equals(deckstate.hash()) && !deckstate.isShared()) {
                        deckstate.setShared(true);
                        flag = true;
                     }
                  }

                  if (flag) {
                     djtableblockentity.commit();
                  }
               }
            }
         }

      }
   }

   private static void trimStore(Path keep) {
      long i = (long)DJNightclubConfig.SHARE_STORE_MB.get().intValue() * 1024L * 1024L;

      try (Stream<Path> stream = Files.list(SharedTracks.directory())) {
         List<Path> list = stream.filter((px) -> {
            return !px.getFileName().toString().endsWith(".part");
         }).sorted(Comparator.comparing(ShareServer::modified)).toList();
         long j = 0L;

         for(Path path : list) {
            j += Files.size(path);
         }

         for(Path path1 : list) {
            if (j <= i) {
               break;
            }

            if (!path1.equals(keep)) {
               long k = Files.size(path1);
               Files.deleteIfExists(path1);
               j -= k;
            }
         }
      } catch (IOException ioexception) {
         DJNightclub.LOGGER.debug("No se pudo limpiar la carpeta de canciones compartidas", ioexception);
      }

   }

   private static FileTime modified(Path p) {
      try {
         return Files.getLastModifiedTime(p);
      } catch (IOException ioexception) {
         return FileTime.fromMillis(0L);
      }
   }

   public static void onDownloadRequest(ServerPlayer player, String hash) {
      if (enabled()) {
         Optional<Path> optional = SharedTracks.find(hash);
         if (!optional.isEmpty()) {
            ArrayDeque<ShareServer.Download> arraydeque = downloads.computeIfAbsent(player.getUUID(), (k) -> {
               return new ArrayDeque<>();
            });
            if (arraydeque.size() < 4 && !arraydeque.stream().anyMatch((d) -> {
               return d.hash.equals(hash);
            })) {
               try {
                  Files.setLastModifiedTime(optional.get(), FileTime.fromMillis(System.currentTimeMillis()));
                  arraydeque.add(new ShareServer.Download(hash, optional.get(), Files.size(optional.get())));
               } catch (IOException ioexception) {
                  DJNightclub.LOGGER.warn("No se pudo preparar el env\u00edo de {}: {}", hash, ioexception.getMessage());
               }

            }
         }
      }
   }

   public static void onServerTick(MinecraftServer server) {
      if (!downloads.isEmpty()) {
         Iterator<Map.Entry<UUID, ArrayDeque<ShareServer.Download>>> iterator = downloads.entrySet().iterator();

         while(iterator.hasNext()) {
            Map.Entry<UUID, ArrayDeque<ShareServer.Download>> entry = iterator.next();
            ServerPlayer serverplayer = server.getPlayerList().getPlayer(entry.getKey());
            ArrayDeque<ShareServer.Download> arraydeque = entry.getValue();
            if (serverplayer != null && !arraydeque.isEmpty()) {
               ShareServer.Download shareserver$download = arraydeque.peek();

               try (RandomAccessFile randomaccessfile = new RandomAccessFile(shareserver$download.file.toFile(), "r")) {
                  for(int i = 0; i < 8 && shareserver$download.offset < shareserver$download.total; ++i) {
                     int j = (int)Math.min(30000L, shareserver$download.total - shareserver$download.offset);
                     byte[] abyte = new byte[j];
                     randomaccessfile.seek(shareserver$download.offset);
                     randomaccessfile.readFully(abyte);
                     ModNetwork.sendToPlayer(serverplayer, new SharePackets.DownloadChunk(shareserver$download.hash, shareserver$download.total, shareserver$download.offset, abyte));
                     shareserver$download.offset += (long)j;
                  }
               } catch (IOException ioexception) {
                  DJNightclub.LOGGER.warn("Error al enviar {} a {}: {}", new Object[]{shareserver$download.hash, serverplayer.getGameProfile().getName(), ioexception.getMessage()});
                  shareserver$download.offset = shareserver$download.total;
               }

               if (shareserver$download.offset >= shareserver$download.total) {
                  arraydeque.poll();
               }
            } else {
               iterator.remove();
            }
         }

      }
   }

   public static void onLogout(UUID id) {
      ShareServer.Upload shareserver$upload = uploads.remove(id);
      if (shareserver$upload != null) {
         shareserver$upload.abort();
      }

      downloads.remove(id);
      requested.values().removeIf((r) -> {
         return r.player().equals(id);
      });
   }

   private static final class Download {
      final String hash;
      final Path file;
      final long total;
      long offset;

      Download(String hash, Path file, long total) {
         this.hash = hash;
         this.file = file;
         this.total = total;
      }
   }

   private static record Request(UUID player, long since) {
   }

   private static final class Upload {
      final String hash;
      final long total;
      final Path temp;
      final OutputStream out;
      final MessageDigest digest = SharedTracks.sha256();
      final String ext;
      long received;

      Upload(String hash, long total, String ext, Path temp, OutputStream out) {
         this.hash = hash;
         this.total = total;
         this.ext = ext;
         this.temp = temp;
         this.out = out;
      }

      void abort() {
         try {
            this.out.close();
         } catch (IOException ioexception1) {
         }

         try {
            Files.deleteIfExists(this.temp);
         } catch (IOException ioexception) {
         }

      }
   }
}
