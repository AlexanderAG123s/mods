package com.djnightclub.client.share;

import com.djnightclub.DJNightclub;
import com.djnightclub.client.library.MusicLibrary;
import com.djnightclub.client.library.TrackInfo;
import com.djnightclub.dj.DeckAction;
import com.djnightclub.network.DeckActionPacket;
import com.djnightclub.network.ModNetwork;
import com.djnightclub.network.SharePackets;
import com.djnightclub.share.SharedTracks;
import java.io.IOException;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.ArrayDeque;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

public final class ShareClient {
   private static final int UPLOAD_CHUNKS_PER_TICK = 6;
   private static final long MAX_DOWNLOAD = 1073741824L;
   private static final long REQUEST_RETRY_MS = 5000L;
   private static final ExecutorService HASHER = Executors.newSingleThreadExecutor((r) -> {
      Thread thread = new Thread(r, "DJNightclub-Hash");
      thread.setDaemon(true);
      return thread;
   });
   private static final Map<ShareClient.HashKey, String> hashCache = new ConcurrentHashMap<>();
   private static final Map<String, Path> localByHash = new ConcurrentHashMap<>();
   private static final ArrayDeque<ShareClient.Upload> uploads = new ArrayDeque<>();
   private static final Map<String, ShareClient.Incoming> incoming = new ConcurrentHashMap<>();
   private static final Map<String, Long> requestedAt = new ConcurrentHashMap<>();

   private ShareClient() {
   }

   public static CompletableFuture<String> hash(Path file) {
      return CompletableFuture.supplyAsync(() -> {
         try {
            ShareClient.HashKey shareclient$hashkey = new ShareClient.HashKey(file, Files.size(file), Files.getLastModifiedTime(file).toMillis());
            String s = hashCache.get(shareclient$hashkey);
            if (s == null) {
               s = SharedTracks.hashFile(file);
               hashCache.put(shareclient$hashkey, s);
            }

            localByHash.put(s, file);
            return s;
         } catch (IOException ioexception) {
            return "";
         }
      }, HASHER);
   }

   public static Optional<Path> localPath(String hash) {
      Path path = localByHash.get(hash);
      return path != null && Files.isRegularFile(path) ? Optional.of(path) : Optional.empty();
   }

   public static void loadLocal(BlockPos table, int deck, TrackInfo t, boolean autoplay) {
      Optional<Path> optional = MusicLibrary.get().resolve(t.id());
      CompletableFuture<String> completablefuture = optional.map(ShareClient::hash).orElseGet(() -> {
         return CompletableFuture.completedFuture("");
      });
      completablefuture.whenComplete((hash, err) -> {
         Minecraft.getInstance().execute(() -> {
            String s = err == null && hash != null ? hash : "";
            ModNetwork.sendToServer(new DeckActionPacket(table, deck, DeckAction.LOAD_LOCAL, t.id(), s, Math.max(0L, t.durationMs())));
            if (autoplay) {
               ModNetwork.sendToServer(DeckActionPacket.simple(table, deck, DeckAction.PLAY));
            }

         });
      });
   }

   public static void onUploadRequested(String hash) {
      Path path = localByHash.get(hash);
      if (path == null) {
         path = SharedTracks.find(hash).orElse((Path)null);
      }

      if (path != null && !uploads.stream().anyMatch((u) -> {
         return u.hash.equals(hash);
      })) {
         try {
            uploads.add(new ShareClient.Upload(hash, path, Files.size(path)));
            DJNightclub.LOGGER.info("Compartiendo {} con el servidor", path.getFileName());
         } catch (IOException ioexception) {
            DJNightclub.LOGGER.warn("No se puede compartir {}: {}", path, ioexception.getMessage());
         }

      }
   }

   public static void tick() {
      ShareClient.Upload shareclient$upload = uploads.peek();
      if (shareclient$upload != null) {
         if (Minecraft.getInstance().getConnection() == null) {
            uploads.clear();
         } else {
            try (RandomAccessFile randomaccessfile = new RandomAccessFile(shareclient$upload.file.toFile(), "r")) {
               for(int i = 0; i < 6 && shareclient$upload.offset < shareclient$upload.total; ++i) {
                  int j = (int)Math.min(30000L, shareclient$upload.total - shareclient$upload.offset);
                  byte[] abyte = new byte[j];
                  randomaccessfile.seek(shareclient$upload.offset);
                  randomaccessfile.readFully(abyte);
                  ModNetwork.sendToServer(new SharePackets.UploadChunk(shareclient$upload.hash, shareclient$upload.total, shareclient$upload.offset, abyte));
                  shareclient$upload.offset += (long)j;
               }
            } catch (IOException ioexception) {
               DJNightclub.LOGGER.warn("Error al compartir {}: {}", shareclient$upload.file, ioexception.getMessage());
               shareclient$upload.offset = shareclient$upload.total;
            }

            if (shareclient$upload.offset >= shareclient$upload.total) {
               uploads.poll();
            }

         }
      }
   }

   public static OptionalInt uploadProgress(String hash) {
      for(ShareClient.Upload shareclient$upload : uploads) {
         if (shareclient$upload.hash.equals(hash)) {
            return OptionalInt.of((int)(shareclient$upload.offset * 100L / Math.max(1L, shareclient$upload.total)));
         }
      }

      return OptionalInt.empty();
   }

   public static void request(String hash) {
      if (SharedTracks.isValidHash(hash) && !incoming.containsKey(hash) && !SharedTracks.find(hash).isPresent()) {
         long i = System.currentTimeMillis();
         Long olong = requestedAt.get(hash);
         if (olong == null || i - olong >= 5000L) {
            requestedAt.put(hash, i);
            ModNetwork.sendToServer(new SharePackets.RequestDownload(hash));
         }
      }
   }

   public static void onDownloadChunk(String hash, long total, long offset, byte[] data) {
      ShareClient.Incoming shareclient$incoming = incoming.get(hash);

      try {
         if (offset == 0L) {
            if (shareclient$incoming != null) {
               shareclient$incoming.abort();
            }

            String s = SharedTracks.detectExtension(data, data.length);
            if (s == null || total <= 0L || total > 1073741824L) {
               return;
            }

            Files.createDirectories(SharedTracks.directory());
            Path path = Files.createTempFile(SharedTracks.directory(), "dl-", ".part");
            shareclient$incoming = new ShareClient.Incoming(total, s, path, Files.newOutputStream(path));
            incoming.put(hash, shareclient$incoming);
         } else if (shareclient$incoming == null || offset != shareclient$incoming.received || total != shareclient$incoming.total) {
            if (shareclient$incoming != null) {
               shareclient$incoming.abort();
            }

            incoming.remove(hash);
            return;
         }

         shareclient$incoming.out.write(data);
         shareclient$incoming.digest.update(data);
         shareclient$incoming.received += (long)data.length;
         if (shareclient$incoming.received >= shareclient$incoming.total) {
            incoming.remove(hash);
            shareclient$incoming.out.close();
            String s1 = SharedTracks.hex(shareclient$incoming.digest.digest());
            if (shareclient$incoming.received != shareclient$incoming.total || !s1.equals(hash)) {
               shareclient$incoming.abort();
               DJNightclub.LOGGER.warn("Canci\u00f3n compartida descartada: huella distinta ({})", hash);
               return;
            }

            Files.move(shareclient$incoming.temp, SharedTracks.target(hash, shareclient$incoming.ext), StandardCopyOption.REPLACE_EXISTING);
            requestedAt.remove(hash);
            DJNightclub.LOGGER.info("Canci\u00f3n compartida recibida: {}.{} ({} KB)", new Object[]{hash, shareclient$incoming.ext, shareclient$incoming.total / 1024L});
         }
      } catch (IOException ioexception) {
         DJNightclub.LOGGER.warn("Error al recibir la canci\u00f3n {}: {}", hash, ioexception.getMessage());
         if (shareclient$incoming != null) {
            shareclient$incoming.abort();
         }

         incoming.remove(hash);
      }

   }

   public static OptionalInt downloadProgress(String hash) {
      ShareClient.Incoming shareclient$incoming = incoming.get(hash);
      return shareclient$incoming == null ? OptionalInt.empty() : OptionalInt.of((int)(shareclient$incoming.received * 100L / Math.max(1L, shareclient$incoming.total)));
   }

   public static void clear() {
      uploads.clear();
      incoming.values().forEach(ShareClient.Incoming::abort);
      incoming.clear();
      requestedAt.clear();
   }

   private static record HashKey(Path path, long size, long modified) {
   }

   private static final class Incoming {
      final long total;
      final Path temp;
      final OutputStream out;
      final MessageDigest digest = SharedTracks.sha256();
      final String ext;
      long received;

      Incoming(long total, String ext, Path temp, OutputStream out) {
         this.total = total;
         this.ext = ext;
         this.temp = temp;
         this.out = out;
      }

      void abort() {
         try {
            this.out.close();
            Files.deleteIfExists(this.temp);
         } catch (IOException ioexception) {
         }

      }
   }

   private static final class Upload {
      final String hash;
      final Path file;
      final long total;
      long offset;

      Upload(String hash, Path file, long total) {
         this.hash = hash;
         this.file = file;
         this.total = total;
      }
   }
}
