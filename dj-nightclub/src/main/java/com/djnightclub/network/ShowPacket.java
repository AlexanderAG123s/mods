package com.djnightclub.network;

import com.djnightclub.block.entity.LightControllerBlockEntity;
import com.djnightclub.light.LightShow;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;

public record ShowPacket(BlockPos desk, ShowPacket.Op op, int kind, int arg, int target, int index) implements ModPacket {
   public void encode(FriendlyByteBuf buf) {
      buf.writeBlockPos(this.desk);
      buf.writeVarInt(this.op.ordinal());
      buf.writeVarInt(this.kind);
      buf.writeVarInt(this.arg);
      buf.writeVarInt(this.target);
      buf.writeVarInt(this.index);
   }

   public static ShowPacket decode(FriendlyByteBuf buf) {
      BlockPos blockpos = buf.readBlockPos();
      int i = buf.readVarInt();
      ShowPacket.Op showpacket$op = i >= 0 && i < ShowPacket.Op.values().length ? ShowPacket.Op.values()[i] : ShowPacket.Op.OFF;
      return new ShowPacket(blockpos, showpacket$op, buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
   }

   public void handle(PacketContext ctx) {
      PacketValidation.blockEntity(ctx, this.desk, LightControllerBlockEntity.class, 100L).ifPresent((be) -> {
         switch (this.op.ordinal()) {
            case 0:
               if (!be.addShowCue(LightShow.Kind.byId(this.kind), this.arg, this.target) && ctx.sender() != null) {
                  ctx.sender().displayClientMessage(Component.translatable("dj_nightclub.show.cant_add"), true);
               }
               break;
            case 1:
               be.removeShowCue(this.index);
               break;
            case 2:
               be.clearShow();
               break;
            case 3:
               be.setShowOn(true);
               break;
            case 4:
               be.setShowOn(false);
         }

      });
   }

   public static enum Op {
      ADD,
      REMOVE,
      CLEAR,
      ON,
      OFF;
   }
}
