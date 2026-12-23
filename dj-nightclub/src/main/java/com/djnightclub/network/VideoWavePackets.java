package com.djnightclub.network;

import com.djnightclub.client.audio.VideoWaves;
import com.djnightclub.dj.VideoWave;
import com.djnightclub.dj.VideoWaveStore;
import com.djnightclub.dj.YouTubeLinks;
import com.djnightclub.util.Sides;
import net.minecraft.network.FriendlyByteBuf;

public final class VideoWavePackets {
   private VideoWavePackets() {
   }

   public static record Data(String id, VideoWave wave) implements ModPacket {
      public void encode(FriendlyByteBuf buf) {
         buf.writeUtf(this.id, 16);
         this.wave.write(buf);
      }

      public static VideoWavePackets.Data decode(FriendlyByteBuf buf) {
         return new VideoWavePackets.Data(buf.readUtf(16), VideoWave.read(buf));
      }

      public void handle(PacketContext ctx) {
         if (YouTubeLinks.isValidVideoId(this.id)) {
            Sides.runOnClient(() -> {
               return () -> {
                  VideoWaves.received(this.id, this.wave);
               };
            });
         }
      }
   }

   public static record Request(String id) implements ModPacket {
      public void encode(FriendlyByteBuf buf) {
         buf.writeUtf(this.id, 16);
      }

      public static VideoWavePackets.Request decode(FriendlyByteBuf buf) {
         return new VideoWavePackets.Request(buf.readUtf(16));
      }

      public void handle(PacketContext ctx) {
         if (ctx.sender() != null && YouTubeLinks.isValidVideoId(this.id)) {
            if (RateLimiter.allow(ctx.sender().getUUID(), "video_wave_req", 100L)) {
               VideoWave videowave = VideoWaveStore.get(ctx.sender().getServer(), this.id);
               if (videowave != null && videowave.heardCount() > 0) {
                  ModNetwork.sendToPlayer(ctx.sender(), new VideoWavePackets.Data(this.id, videowave));
               }

            }
         }
      }
   }

   public static record Upload(String id, VideoWave wave) implements ModPacket {
      public void encode(FriendlyByteBuf buf) {
         buf.writeUtf(this.id, 16);
         this.wave.write(buf);
      }

      public static VideoWavePackets.Upload decode(FriendlyByteBuf buf) {
         return new VideoWavePackets.Upload(buf.readUtf(16), VideoWave.read(buf));
      }

      public void handle(PacketContext ctx) {
         if (ctx.sender() != null && YouTubeLinks.isValidVideoId(this.id)) {
            if (RateLimiter.allow(ctx.sender().getUUID(), "video_wave", 1000L)) {
               VideoWaveStore.add(ctx.sender().getServer(), this.id, this.wave);
            }
         }
      }
   }
}
