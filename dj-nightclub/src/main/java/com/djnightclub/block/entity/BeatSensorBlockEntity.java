package com.djnightclub.block.entity;

import com.djnightclub.block.BeatSensorBlock;
import com.djnightclub.compat.SubLevels;
import com.djnightclub.light.LightGroupService;
import com.djnightclub.registry.ModBlockEntities;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class BeatSensorBlockEntity extends BlockEntity {
   public static final int RANGE = 16;
   private BlockPos table;
   private long lastBeat = Long.MIN_VALUE;
   private int level15;

   public BeatSensorBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ModBlockEntities.BEAT_SENSOR.get(), pos, state);
   }

   public int level15() {
      return this.level15;
   }

   public static void serverTick(Level level, BlockPos pos, BlockState state, BeatSensorBlockEntity be) {
      if (be.table == null || level.getGameTime() % 40L == 0L) {
         be.table = nearestTable(level, pos);
      }

      if (be.table != null) {
         BlockEntity now = level.getBlockEntity(be.table);
         if (now instanceof DJTableBlockEntity) {
            DJTableBlockEntity djtableblockentity = (DJTableBlockEntity)now;
            long k = level.getGameTime();
            float f = djtableblockentity.loudestGain();
            int i = f > 0.0F ? djtableblockentity.loudestDeck() : -1;
            be.setLevel15(level, pos, Math.round(f * 15.0F));
            if (i < 0) {
               be.lastBeat = Long.MIN_VALUE;
               return;
            }

            long j = djtableblockentity.deck(i).beatIndex(k);
            if (j >= 0L && j != be.lastBeat) {
               be.lastBeat = j;
               if (j % (long)BeatSensorBlock.beatsPerPulse(state) != 0L) {
                  return;
               }

               level.setBlock(pos, (BlockState)state.setValue(BeatSensorBlock.POWERED, true), 3);
               level.scheduleTick(pos, state.getBlock(), 2);
               return;
            }

            return;
         }
      }

      be.setLevel15(level, pos, 0);
   }

   private void setLevel15(Level level, BlockPos pos, int v) {
      if (v != this.level15) {
         this.level15 = v;
         level.updateNeighbourForOutputSignal(pos, this.getBlockState().getBlock());
      }
   }

   private static BlockPos nearestTable(Level level, BlockPos pos) {
      List<DJTableBlockEntity> list = LightGroupService.findInArea(level, pos, 16, DJTableBlockEntity.class);
      BlockPos blockpos = null;
      double d0 = Double.MAX_VALUE;

      for(DJTableBlockEntity djtableblockentity : list) {
         double d1 = SubLevels.distSq(level, djtableblockentity.getBlockPos(), pos);
         if (d1 < d0) {
            d0 = d1;
            blockpos = djtableblockentity.getBlockPos();
         }
      }

      return blockpos;
   }
}
