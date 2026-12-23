package com.djnightclub.network;

import com.djnightclub.block.entity.LedScreenBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;

public record LedSyncGroupPacket(BlockPos pos, int group) implements ModPacket {
   public void encode(FriendlyByteBuf buf) {
      buf.writeBlockPos(this.pos);
      buf.writeVarInt(this.group);
   }

   public static LedSyncGroupPacket decode(FriendlyByteBuf buf) {
      return new LedSyncGroupPacket(buf.readBlockPos(), buf.readVarInt());
   }

   public void handle(PacketContext ctx) {
      PacketValidation.blockEntity(ctx, this.pos, LedScreenBlockEntity.class, 50L).ifPresent((be) -> {
         be.setGroup(this.group);
         be.commit();
      });
   }
}
