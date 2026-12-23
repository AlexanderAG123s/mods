package com.djnightclub.network;

import com.djnightclub.block.entity.LockableDesk;
import com.djnightclub.block.entity.SyncedBlockEntity;
import com.djnightclub.compat.SubLevels;
import com.djnightclub.config.DJNightclubConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

public record DeskLockPacket(BlockPos pos, boolean locked) implements ModPacket {
   public void encode(FriendlyByteBuf buf) {
      buf.writeBlockPos(this.pos);
      buf.writeBoolean(this.locked);
   }

   public static DeskLockPacket decode(FriendlyByteBuf buf) {
      return new DeskLockPacket(buf.readBlockPos(), buf.readBoolean());
   }

   public void handle(PacketContext ctx) {
      ServerPlayer serverplayer = ctx.sender();
      if (serverplayer != null && serverplayer.isAlive() && serverplayer.level().isLoaded(this.pos)) {
         if (RateLimiter.allow(serverplayer.getUUID(), "desk_lock", 250L)) {
            if (!(SubLevels.distSq(serverplayer.level(), serverplayer.position(), Vec3.atCenterOf(this.pos)) > DJNightclubConfig.interactDistanceSq())) {
               BlockEntity blockentity = serverplayer.level().getBlockEntity(this.pos);
               if (blockentity instanceof LockableDesk) {
                  LockableDesk lockabledesk = (LockableDesk)blockentity;
                  if (lockabledesk instanceof SyncedBlockEntity) {
                     SyncedBlockEntity syncedblockentity = (SyncedBlockEntity)lockabledesk;
                     if (!lockabledesk.lock().canChange(serverplayer)) {
                        serverplayer.displayClientMessage(Component.translatable("dj_nightclub.message.desk_locked", new Object[]{lockabledesk.lock().ownerName()}), true);
                        return;
                     }

                     lockabledesk.lock().setLocked(this.locked, serverplayer);
                     syncedblockentity.sync();
                     serverplayer.displayClientMessage(Component.translatable(this.locked ? "dj_nightclub.message.desk_now_locked" : "dj_nightclub.message.desk_now_unlocked"), true);
                     return;
                  }
               }

            }
         }
      }
   }
}
