package com.djnightclub.network;

import com.djnightclub.block.entity.DJTableBlockEntity;
import com.djnightclub.client.audio.SamplerSounds;
import com.djnightclub.dj.SamplerPad;
import com.djnightclub.share.ShareServer;
import com.djnightclub.share.SharedTracks;
import com.djnightclub.util.Sides;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

public final class SamplerPackets {
   private SamplerPackets() {
   }

   public static void broadcast(ServerLevel level, BlockPos pos, int pad, boolean down) {
      SamplerPackets.Play samplerpackets$play = new SamplerPackets.Play(pos, pad, down);

      for(ServerPlayer serverplayer : level.getChunkSource().chunkMap.getPlayers(new ChunkPos(pos), false)) {
         ModNetwork.sendToPlayer(serverplayer, samplerpackets$play);
      }

   }

   public static record Assign(BlockPos pos, int pad, String name, String hash) implements ModPacket {
      public void encode(FriendlyByteBuf buf) {
         buf.writeBlockPos(this.pos);
         buf.writeVarInt(this.pad);
         buf.writeUtf(this.name, 64);
         buf.writeUtf(this.hash, 64);
      }

      public static SamplerPackets.Assign decode(FriendlyByteBuf buf) {
         return new SamplerPackets.Assign(buf.readBlockPos(), buf.readVarInt(), buf.readUtf(64), buf.readUtf(64));
      }

      public void handle(PacketContext ctx) {
         if (this.pad >= 0 && this.pad < 8 && (this.hash.isEmpty() || SharedTracks.isValidHash(this.hash))) {
            PacketValidation.blockEntity(ctx, this.pos, DJTableBlockEntity.class, 100L).ifPresent((table) -> {
               table.setPad(this.pad, this.name, this.hash);
               table.commit();
               if (!this.hash.isEmpty() && ctx.sender() != null) {
                  ShareServer.onPadAssigned(ctx.sender(), this.hash);
               }

            });
         }
      }
   }

   public static record Options(BlockPos pos, int pad, int volume, boolean hold) implements ModPacket {
      public void encode(FriendlyByteBuf buf) {
         buf.writeBlockPos(this.pos);
         buf.writeVarInt(this.pad);
         buf.writeVarInt(this.volume);
         buf.writeBoolean(this.hold);
      }

      public static SamplerPackets.Options decode(FriendlyByteBuf buf) {
         return new SamplerPackets.Options(buf.readBlockPos(), buf.readVarInt(), buf.readVarInt(), buf.readBoolean());
      }

      public void handle(PacketContext ctx) {
         if (this.pad >= 0 && this.pad < 8) {
            PacketValidation.blockEntity(ctx, this.pos, DJTableBlockEntity.class, 50L).ifPresent((table) -> {
               table.setPadOptions(this.pad, this.volume, this.hold);
               table.commit();
               if (!this.hold && table.releasePad(this.pad, (UUID)null)) {
                  Level level = table.getLevel();
                  if (level instanceof ServerLevel) {
                     ServerLevel serverlevel = (ServerLevel)level;
                     SamplerPackets.broadcast(serverlevel, this.pos, this.pad, false);
                  }
               }

            });
         }
      }
   }

   public static record Play(BlockPos pos, int pad, boolean down) implements ModPacket {
      public void encode(FriendlyByteBuf buf) {
         buf.writeBlockPos(this.pos);
         buf.writeVarInt(this.pad);
         buf.writeBoolean(this.down);
      }

      public static SamplerPackets.Play decode(FriendlyByteBuf buf) {
         return new SamplerPackets.Play(buf.readBlockPos(), buf.readVarInt(), buf.readBoolean());
      }

      public void handle(PacketContext ctx) {
         if (this.pad >= 0 && this.pad < 8) {
            Sides.runOnClient(() -> {
               return () -> {
                  SamplerSounds.play(this.pos, this.pad, this.down);
               };
            });
         }
      }
   }

   public static record Press(BlockPos pos, int pad, boolean down) implements ModPacket {
      public void encode(FriendlyByteBuf buf) {
         buf.writeBlockPos(this.pos);
         buf.writeVarInt(this.pad);
         buf.writeBoolean(this.down);
      }

      public static SamplerPackets.Press decode(FriendlyByteBuf buf) {
         return new SamplerPackets.Press(buf.readBlockPos(), buf.readVarInt(), buf.readBoolean());
      }

      public void handle(PacketContext ctx) {
         if (this.pad >= 0 && this.pad < 8 && ctx.sender() != null) {
            PacketValidation.blockEntity(ctx, this.pos, DJTableBlockEntity.class, this.down ? 60L : 0L).ifPresent((table) -> {
               Level level = table.getLevel();
               if (level instanceof ServerLevel serverlevel) {
                  if (!this.down) {
                     if (table.releasePad(this.pad, ctx.sender().getUUID())) {
                        SamplerPackets.broadcast(serverlevel, this.pos, this.pad, false);
                     }

                  } else {
                     SamplerPad.Slot samplerpad$slot = table.pad(this.pad);
                     if (!samplerpad$slot.isEmpty()) {
                        if (samplerpad$slot.hold()) {
                           table.holdPad(this.pad, ctx.sender().getUUID());
                        }

                        SamplerPackets.broadcast(serverlevel, this.pos, this.pad, true);
                     }
                  }
               }
            });
         }
      }
   }
}
