package com.djnightclub.block.entity;

import com.djnightclub.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class PyroControllerBlockEntity extends SyncedBlockEntity implements LockableDesk {
   private final DeskLock lock = new DeskLock();

   public PyroControllerBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ModBlockEntities.PYRO_CONTROLLER.get(), pos, state);
   }

   public DeskLock lock() {
      return this.lock;
   }

   protected void saveAdditional(CompoundTag tag) {
      super.saveAdditional(tag);
      this.lock.save(tag);
   }

   public void load(CompoundTag tag) {
      super.load(tag);
      this.lock.load(tag);
   }
}
