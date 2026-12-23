package com.djnightclub.network;

import net.minecraft.network.FriendlyByteBuf;

public interface ModPacket {
   void encode(FriendlyByteBuf var1);

   void handle(PacketContext var1);
}
