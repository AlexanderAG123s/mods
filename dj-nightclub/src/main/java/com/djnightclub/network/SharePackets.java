package com.djnightclub.network;

import com.djnightclub.client.share.ShareClient;
import com.djnightclub.share.ShareServer;
import com.djnightclub.share.SharedTracks;
import com.djnightclub.util.Sides;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

public final class SharePackets {
   private SharePackets() {
   }

   private static byte[] readChunk(FriendlyByteBuf buf) {
      int i = buf.readVarInt();
      if (i >= 0 && i <= 30000) {
         byte[] abyte = new byte[i];
         buf.readBytes(abyte);
         return abyte;
      } else {
         throw new IllegalArgumentException("Trozo demasiado grande: " + i);
      }
   }

   private static String readHash(FriendlyByteBuf buf) {
      String s = buf.readUtf(64);
      if (!SharedTracks.isValidHash(s)) {
         throw new IllegalArgumentException("Huella no v\u00e1lida");
      } else {
         return s;
      }
   }

   public static record DownloadChunk(String hash, long total, long offset, byte[] data) implements ModPacket {
      public void encode(FriendlyByteBuf buf) {
         buf.writeUtf(this.hash, 64);
         buf.writeVarLong(this.total);
         buf.writeVarLong(this.offset);
         buf.writeVarInt(this.data.length);
         buf.writeBytes(this.data);
      }

      public static SharePackets.DownloadChunk decode(FriendlyByteBuf buf) {
         return new SharePackets.DownloadChunk(SharePackets.readHash(buf), buf.readVarLong(), buf.readVarLong(), SharePackets.readChunk(buf));
      }

      public void handle(PacketContext ctx) {
         Sides.runOnClient(() -> {
            return () -> {
               ShareClient.onDownloadChunk(this.hash, this.total, this.offset, this.data);
            };
         });
      }
   }

   public static record RequestDownload(String hash) implements ModPacket {
      public void encode(FriendlyByteBuf buf) {
         buf.writeUtf(this.hash, 64);
      }

      public static SharePackets.RequestDownload decode(FriendlyByteBuf buf) {
         return new SharePackets.RequestDownload(SharePackets.readHash(buf));
      }

      public void handle(PacketContext ctx) {
         ServerPlayer serverplayer = ctx.sender();
         if (serverplayer != null) {
            ShareServer.onDownloadRequest(serverplayer, this.hash);
         }

      }
   }

   public static record RequestUpload(String hash) implements ModPacket {
      public void encode(FriendlyByteBuf buf) {
         buf.writeUtf(this.hash, 64);
      }

      public static SharePackets.RequestUpload decode(FriendlyByteBuf buf) {
         return new SharePackets.RequestUpload(SharePackets.readHash(buf));
      }

      public void handle(PacketContext ctx) {
         Sides.runOnClient(() -> {
            return () -> {
               ShareClient.onUploadRequested(this.hash);
            };
         });
      }
   }

   public static record UploadChunk(String hash, long total, long offset, byte[] data) implements ModPacket {
      public void encode(FriendlyByteBuf buf) {
         buf.writeUtf(this.hash, 64);
         buf.writeVarLong(this.total);
         buf.writeVarLong(this.offset);
         buf.writeVarInt(this.data.length);
         buf.writeBytes(this.data);
      }

      public static SharePackets.UploadChunk decode(FriendlyByteBuf buf) {
         return new SharePackets.UploadChunk(SharePackets.readHash(buf), buf.readVarLong(), buf.readVarLong(), SharePackets.readChunk(buf));
      }

      public void handle(PacketContext ctx) {
         ServerPlayer serverplayer = ctx.sender();
         if (serverplayer != null && this.total > 0L && this.offset >= 0L) {
            ShareServer.onUploadChunk(serverplayer, this);
         }

      }
   }
}
