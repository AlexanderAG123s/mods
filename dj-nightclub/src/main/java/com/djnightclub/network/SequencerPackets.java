package com.djnightclub.network;

import com.djnightclub.block.entity.LightControllerBlockEntity;
import com.djnightclub.compat.SubLevels;
import com.djnightclub.light.LightGroupService;
import com.djnightclub.light.SceneAdvance;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

public final class SequencerPackets {
   private SequencerPackets() {
   }

   public static record Configure(BlockPos controller, int[] steps, SceneAdvance advance, boolean running) implements ModPacket {
      public void encode(FriendlyByteBuf buf) {
         buf.writeBlockPos(this.controller);
         buf.writeVarIntArray(this.steps);
         buf.writeVarInt(this.advance.ordinal());
         buf.writeBoolean(this.running);
      }

      public static SequencerPackets.Configure decode(FriendlyByteBuf buf) {
         return new SequencerPackets.Configure(buf.readBlockPos(), buf.readVarIntArray(8), SceneAdvance.byId(buf.readVarInt()), buf.readBoolean());
      }

      public void handle(PacketContext ctx) {
         PacketValidation.blockEntity(ctx, this.controller, LightControllerBlockEntity.class, 100L).ifPresent((be) -> {
            be.configure(this.steps, this.advance, this.running, ctx.sender());
         });
      }
   }

   public static record Drop(BlockPos controller) implements ModPacket {
      public void encode(FriendlyByteBuf buf) {
         buf.writeBlockPos(this.controller);
      }

      public static SequencerPackets.Drop decode(FriendlyByteBuf buf) {
         return new SequencerPackets.Drop(buf.readBlockPos());
      }

      public void handle(PacketContext ctx) {
         ServerPlayer serverplayer = ctx.sender();
         if (serverplayer != null && serverplayer.isAlive() && serverplayer.level().isLoaded(this.controller)) {
            if (!(SubLevels.distSq(serverplayer.level(), serverplayer.position(), Vec3.atCenterOf(this.controller)) > 4096.0D)) {
               BlockEntity blockentity = serverplayer.level().getBlockEntity(this.controller);
               if (blockentity instanceof LightControllerBlockEntity) {
                  LightControllerBlockEntity lightcontrollerblockentity = (LightControllerBlockEntity)blockentity;
                  lightcontrollerblockentity.onDrop(serverplayer);
               }

            }
         }
      }
   }

   public static record StepPreset(BlockPos controller, int step, String name, List<ControllerPackets.ApplyPreset.Entry> entries, boolean legacyAim) implements ModPacket {
      public void encode(FriendlyByteBuf buf) {
         buf.writeBlockPos(this.controller);
         buf.writeVarInt(this.step);
         buf.writeUtf(this.name, 64);
         (new ControllerPackets.ApplyPreset(this.controller, this.entries, this.legacyAim)).encode(buf);
      }

      public static SequencerPackets.StepPreset decode(FriendlyByteBuf buf) {
         BlockPos blockpos = buf.readBlockPos();
         int i = buf.readVarInt();
         String s = buf.readUtf(64);
         ControllerPackets.ApplyPreset controllerpackets$applypreset = ControllerPackets.ApplyPreset.decode(buf);
         return new SequencerPackets.StepPreset(blockpos, i, s, controllerpackets$applypreset.entries(), controllerpackets$applypreset.legacyAim());
      }

      public void handle(PacketContext ctx) {
         if (this.step >= 0 && this.step < 8 && !this.entries.isEmpty()) {
            PacketValidation.blockEntity(ctx, this.controller, LightControllerBlockEntity.class, 250L).ifPresent((be) -> {
               List<ControllerPackets.ApplyPreset.Entry> list = this.legacyAim ? LightGroupService.convertLegacyAim(be.getLevel(), this.controller, this.entries) : this.entries;
               String s = this.name.replaceAll("[\\p{Cntrl}\u00a7]", "").strip();
               be.setStepPreset(this.step, s.length() > 32 ? s.substring(0, 32) : s, list);
            });
         }
      }
   }
}
