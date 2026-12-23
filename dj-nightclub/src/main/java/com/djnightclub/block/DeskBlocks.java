package com.djnightclub.block;

import com.djnightclub.block.entity.LockableDesk;
import com.djnightclub.block.entity.SyncedBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

public final class DeskBlocks {
   private DeskBlocks() {
   }

   public static void onPlaced(Level level, BlockPos pos, LivingEntity placer) {
      if (!level.isClientSide && placer instanceof Player player) {
         BlockEntity be = level.getBlockEntity(pos);
         if (be instanceof LockableDesk lockabledesk) {
            lockabledesk.lock().setOwner(player);
            if (be instanceof SyncedBlockEntity syncedblockentity) {
               syncedblockentity.sync();
            }
         }
      }
   }

   public static boolean allowUse(Level level, BlockPos pos, Player player) {
      BlockEntity blockentity = level.getBlockEntity(pos);
      if (blockentity instanceof LockableDesk lockabledesk) {
         if (!lockabledesk.lock().canUse(player)) {
            if (!level.isClientSide) {
               player.displayClientMessage(Component.translatable("dj_nightclub.message.desk_locked", new Object[]{lockabledesk.lock().ownerName()}), true);
            }

            return false;
         }
      }

      return true;
   }

   public static float destroyProgress(float normal, Player player, BlockGetter level, BlockPos pos) {
      BlockEntity blockentity = level.getBlockEntity(pos);
      if (blockentity instanceof LockableDesk lockabledesk) {
         if (!lockabledesk.lock().canUse(player)) {
            return 0.0F;
         }
      }

      return normal;
   }
}
