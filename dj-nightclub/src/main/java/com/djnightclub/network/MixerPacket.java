package com.djnightclub.network;

import com.djnightclub.block.entity.DJTableBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;

public record MixerPacket(BlockPos pos, float volumeA, float volumeB, float crossfader, float master) implements ModPacket {
   public void encode(FriendlyByteBuf buf) {
      buf.writeBlockPos(this.pos);
      buf.writeFloat(this.volumeA);
      buf.writeFloat(this.volumeB);
      buf.writeFloat(this.crossfader);
      buf.writeFloat(this.master);
   }

   public static MixerPacket decode(FriendlyByteBuf buf) {
      return new MixerPacket(buf.readBlockPos(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat());
   }

   public void handle(PacketContext ctx) {
      PacketValidation.blockEntity(ctx, this.pos, DJTableBlockEntity.class).ifPresent((table) -> {
         table.deck(0).setVolume(PacketValidation.finite(this.volumeA, 0.8F));
         table.deck(1).setVolume(PacketValidation.finite(this.volumeB, 0.8F));
         table.setCrossfader(PacketValidation.finite(this.crossfader, 0.5F));
         table.setMaster(PacketValidation.finite(this.master, 0.8F));
         table.sync();
      });
   }
}
