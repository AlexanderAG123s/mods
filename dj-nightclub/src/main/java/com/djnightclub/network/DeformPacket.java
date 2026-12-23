package com.djnightclub.network;

import com.djnightclub.client.PartyDeform;
import com.djnightclub.util.Sides;
import net.minecraft.network.FriendlyByteBuf;

public record DeformPacket(int entityId, int kind, int ticks, int tipsy) implements ModPacket {
   public void encode(FriendlyByteBuf buf) {
      buf.writeVarInt(this.entityId);
      buf.writeVarInt(this.kind);
      buf.writeVarInt(this.ticks);
      buf.writeVarInt(this.tipsy);
   }

   public static DeformPacket decode(FriendlyByteBuf buf) {
      return new DeformPacket(buf.readVarInt(), buf.readVarInt(), Math.min(buf.readVarInt(), 2400), Math.min(buf.readVarInt(), 4));
   }

   public void handle(PacketContext ctx) {
      Sides.runOnClient(() -> {
         return () -> {
            PartyDeform.start(this.entityId, this.kind, this.ticks, this.tipsy);
         };
      });
   }
}
