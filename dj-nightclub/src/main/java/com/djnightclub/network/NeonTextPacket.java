package com.djnightclub.network;

import com.djnightclub.block.entity.NeonSignBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;

public record NeonTextPacket(BlockPos pos, String text) implements ModPacket {
   public void encode(FriendlyByteBuf buf) {
      buf.writeBlockPos(this.pos);
      buf.writeUtf(this.text, 64);
   }

   public static NeonTextPacket decode(FriendlyByteBuf buf) {
      return new NeonTextPacket(buf.readBlockPos(), buf.readUtf(64));
   }

   public void handle(PacketContext ctx) {
      PacketValidation.blockEntity(ctx, this.pos, NeonSignBlockEntity.class, 150L).ifPresent((sign) -> {
         sign.setText(this.text);
         sign.sync();
      });
   }
}
