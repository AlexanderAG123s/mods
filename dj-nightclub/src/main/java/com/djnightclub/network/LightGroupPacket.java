package com.djnightclub.network;

import com.djnightclub.block.entity.LightControllerBlockEntity;
import com.djnightclub.block.entity.SyncedBlockEntity;
import com.djnightclub.light.AmbientMode;
import com.djnightclub.light.LightConfig;
import com.djnightclub.light.LightGroupService;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public record LightGroupPacket(BlockPos source, LightGroupPacket.Operation operation, AmbientMode mode, LightConfig config) implements ModPacket {
   public void encode(FriendlyByteBuf buf) {
      buf.writeBlockPos(this.source);
      buf.writeVarInt(this.operation.ordinal());
      buf.writeVarInt(this.mode.ordinal());
      this.config.write(buf);
   }

   public static LightGroupPacket decode(FriendlyByteBuf buf) {
      return new LightGroupPacket(buf.readBlockPos(), LightGroupPacket.Operation.byId(buf.readVarInt()), AmbientMode.byId(buf.readVarInt()), LightConfig.read(buf));
   }

   public void handle(PacketContext ctx) {
      PacketValidation.blockEntity(ctx, this.source, SyncedBlockEntity.class, 250L).ifPresent((be) -> {
         if (be instanceof LightControllerBlockEntity) {
            int j;
            switch (this.operation.ordinal()) {
               case 0:
                  j = LightGroupService.applyAmbient(be.getLevel(), this.source, this.mode, this.config);
                  break;
               case 1:
                  j = LightGroupService.setAllOn(be.getLevel(), this.source, true);
                  break;
               case 2:
                  j = LightGroupService.setAllOn(be.getLevel(), this.source, false);
                  break;
               default:
                  throw new IllegalStateException();
            }

            int i = j;
            if (be instanceof LightControllerBlockEntity) {
               LightControllerBlockEntity lightcontrollerblockentity = (LightControllerBlockEntity)be;
               if (this.operation == LightGroupPacket.Operation.APPLY) {
                  lightcontrollerblockentity.remember(this.config, this.mode);
               }
            }

            ServerPlayer serverplayer = ctx.sender();
            if (serverplayer != null) {
               serverplayer.displayClientMessage(Component.translatable("dj_nightclub.message.lights_updated", new Object[]{i}), true);
            }

         }
      });
   }

   public static enum Operation {
      APPLY,
      ALL_ON,
      ALL_OFF;

      static LightGroupPacket.Operation byId(int id) {
         LightGroupPacket.Operation[] alightgrouppacket$operation = values();
         return id >= 0 && id < alightgrouppacket$operation.length ? alightgrouppacket$operation[id] : APPLY;
      }
   }
}
