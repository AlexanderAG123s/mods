package com.djnightclub.network;

import com.djnightclub.DJNightclub;
import com.djnightclub.block.entity.LockableDesk;
import com.djnightclub.compat.SubLevels;
import com.djnightclub.config.DJNightclubConfig;
import java.lang.StackWalker.Option;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

final class PacketValidation {
   private static final StackWalker CALLER = StackWalker.getInstance(Option.RETAIN_CLASS_REFERENCE);

   private PacketValidation() {
   }

   static <T extends BlockEntity> Optional<T> blockEntity(PacketContext ctx, BlockPos pos, Class<T> type) {
      return blockEntity(ctx, pos, type, 0L);
   }

   static <T extends BlockEntity> Optional<T> blockEntity(PacketContext ctx, BlockPos pos, Class<T> type, long minIntervalMs) {
      ServerPlayer serverplayer = ctx.sender();
      if (serverplayer != null && serverplayer.isAlive() && !serverplayer.isSpectator()) {
         if (minIntervalMs > 0L && !RateLimiter.allow(serverplayer.getUUID(), CALLER.getCallerClass().getName(), minIntervalMs)) {
            return Optional.empty();
         } else if (!serverplayer.level().isLoaded(pos)) {
            return Optional.empty();
         } else if (SubLevels.distSq(serverplayer.level(), serverplayer.position(), Vec3.atCenterOf(pos)) > DJNightclubConfig.interactDistanceSq()) {
            DJNightclub.LOGGER.debug("Paquete ignorado: {} est\u00e1 demasiado lejos de {}", serverplayer.getGameProfile().getName(), pos);
            return Optional.empty();
         } else {
            BlockEntity blockentity = serverplayer.level().getBlockEntity(pos);
            if (blockentity instanceof LockableDesk) {
               LockableDesk lockabledesk = (LockableDesk)blockentity;
               if (!lockabledesk.lock().canUse(serverplayer)) {
                  return Optional.empty();
               }
            }

            return type.isInstance(blockentity) ? Optional.of(type.cast(blockentity)) : Optional.empty();
         }
      } else {
         return Optional.empty();
      }
   }

   static float finite(float v, float fallback) {
      return Float.isFinite(v) ? v : fallback;
   }
}
