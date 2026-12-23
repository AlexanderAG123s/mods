package com.djnightclub.network;

import com.djnightclub.client.audio.ClientAudioSync;
import com.djnightclub.util.Sides;
import net.minecraft.network.FriendlyByteBuf;

public record AudioRangePacket(int tableDistance, int speakerDistance, int maxTables) implements ModPacket {
   public void encode(FriendlyByteBuf buf) {
      buf.writeVarInt(this.tableDistance);
      buf.writeVarInt(this.speakerDistance);
      buf.writeVarInt(this.maxTables);
   }

   public static AudioRangePacket decode(FriendlyByteBuf buf) {
      return new AudioRangePacket(Math.max(1, Math.min(buf.readVarInt(), 512)), Math.max(1, Math.min(buf.readVarInt(), 512)), Math.max(1, Math.min(buf.readVarInt(), 8)));
   }

   public void handle(PacketContext ctx) {
      Sides.runOnClient(() -> {
         return () -> {
            ClientAudioSync.setServerDistances(this.tableDistance, this.speakerDistance, this.maxTables);
         };
      });
   }
}
