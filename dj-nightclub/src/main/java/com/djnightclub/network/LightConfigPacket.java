package com.djnightclub.network;

import com.djnightclub.block.entity.ColoredLightBlockEntity;
import com.djnightclub.light.LightConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;

public record LightConfigPacket(BlockPos pos, LightConfig config) implements ModPacket {
   public void encode(FriendlyByteBuf buf) {
      buf.writeBlockPos(this.pos);
      this.config.write(buf);
   }

   public static LightConfigPacket decode(FriendlyByteBuf buf) {
      return new LightConfigPacket(buf.readBlockPos(), LightConfig.read(buf));
   }

   public void handle(PacketContext ctx) {
      PacketValidation.blockEntity(ctx, this.pos, ColoredLightBlockEntity.class).ifPresent((light) -> {
         light.applyConfig(this.config);
      });
   }
}
