package com.djnightclub.network;

import com.djnightclub.block.entity.DJTableBlockEntity;
import com.djnightclub.dj.ChannelSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;

public record ChannelPacket(BlockPos pos, int deck, ChannelSettings settings) implements ModPacket {
   public void encode(FriendlyByteBuf buf) {
      buf.writeBlockPos(this.pos);
      buf.writeVarInt(this.deck);
      this.settings.write(buf);
   }

   public static ChannelPacket decode(FriendlyByteBuf buf) {
      return new ChannelPacket(buf.readBlockPos(), buf.readVarInt(), ChannelSettings.read(buf));
   }

   public void handle(PacketContext ctx) {
      if (this.deck >= 0 && this.deck < 2) {
         PacketValidation.blockEntity(ctx, this.pos, DJTableBlockEntity.class).ifPresent((table) -> {
            table.deck(this.deck).setChannel(this.settings);
            table.sync();
         });
      }
   }
}
