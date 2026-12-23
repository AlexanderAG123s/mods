package com.djnightclub.network;

import com.djnightclub.block.entity.DJTableBlockEntity;
import com.djnightclub.client.audio.ScratchClient;
import com.djnightclub.util.Sides;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

public final class ScratchPackets {
   private static final long MAX_POSITION_MS = 86400000L;

   private ScratchPackets() {
   }

   public static record Relay(BlockPos pos, int deck, boolean active, long positionMs) implements ModPacket {
      public void encode(FriendlyByteBuf buf) {
         buf.writeBlockPos(this.pos);
         buf.writeVarInt(this.deck);
         buf.writeBoolean(this.active);
         buf.writeVarLong(this.positionMs);
      }

      public static ScratchPackets.Relay decode(FriendlyByteBuf buf) {
         return new ScratchPackets.Relay(buf.readBlockPos(), buf.readVarInt(), buf.readBoolean(), buf.readVarLong());
      }

      public void handle(PacketContext ctx) {
         if (this.deck >= 0 && this.deck < 2) {
            Sides.runOnClient(() -> {
               return () -> {
                  ScratchClient.onRemote(this.pos, this.deck, this.active, Math.max(0L, this.positionMs));
               };
            });
         }
      }
   }

   public static record Scratch(BlockPos pos, int deck, boolean active, long positionMs) implements ModPacket {
      public void encode(FriendlyByteBuf buf) {
         buf.writeBlockPos(this.pos);
         buf.writeVarInt(this.deck);
         buf.writeBoolean(this.active);
         buf.writeVarLong(this.positionMs);
      }

      public static ScratchPackets.Scratch decode(FriendlyByteBuf buf) {
         return new ScratchPackets.Scratch(buf.readBlockPos(), buf.readVarInt(), buf.readBoolean(), buf.readVarLong());
      }

      public void handle(PacketContext ctx) {
         if (this.deck >= 0 && this.deck < 2 && this.positionMs >= 0L && this.positionMs <= 86400000L) {
            ServerPlayer serverplayer = ctx.sender();
            if (serverplayer != null) {
               if (!this.active || RateLimiter.allow(serverplayer.getUUID(), "scratch", 35L)) {
                  PacketValidation.blockEntity(ctx, this.pos, DJTableBlockEntity.class).ifPresent((table) -> {
                     Level level = table.getLevel();
                     if (level instanceof ServerLevel serverlevel) {
                        ScratchPackets.Relay scratchpackets$relay = new ScratchPackets.Relay(this.pos, this.deck, this.active, this.positionMs);

                        for(ServerPlayer serverplayer1 : serverlevel.getChunkSource().chunkMap.getPlayers(new ChunkPos(this.pos), false)) {
                           if (serverplayer1 != serverplayer) {
                              ModNetwork.sendToPlayer(serverplayer1, scratchpackets$relay);
                           }
                        }

                     }
                  });
               }
            }
         }
      }
   }
}
