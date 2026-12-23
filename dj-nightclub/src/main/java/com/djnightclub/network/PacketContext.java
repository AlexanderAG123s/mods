package com.djnightclub.network;

import net.minecraft.server.level.ServerPlayer;

public interface PacketContext {
   ServerPlayer sender();
}
