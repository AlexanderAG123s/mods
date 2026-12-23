package com.djnightclub.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public abstract class SyncedBlockEntity extends BlockEntity {
   protected SyncedBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
      super(type, pos, state);
   }

   public void sync() {
      this.setChanged();
      if (this.level != null && !this.level.isClientSide) {
         BlockState blockstate = this.getBlockState();
         this.level.sendBlockUpdated(this.worldPosition, blockstate, blockstate, 2);
      }

   }

   public CompoundTag getUpdateTag() {
      CompoundTag compoundtag = this.saveWithoutMetadata();
      if (compoundtag.isEmpty()) {
         compoundtag.putBoolean("Synced", true);
      }

      return compoundtag;
   }

   public Packet<ClientGamePacketListener> getUpdatePacket() {
      return ClientboundBlockEntityDataPacket.create(this);
   }

   public void onLoad() {
      super.onLoad();
      if (this.level != null && this.level.isClientSide) {
         ClientTrackedBlockEntities.add(this);
      }

   }

   public void setRemoved() {
      super.setRemoved();
      if (this.level != null && this.level.isClientSide) {
         ClientTrackedBlockEntities.remove(this);
      }

   }

   public void onChunkUnloaded() {
      super.onChunkUnloaded();
      if (this.level != null && this.level.isClientSide) {
         ClientTrackedBlockEntities.remove(this);
      }

   }
}
