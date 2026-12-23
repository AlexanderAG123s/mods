package com.djnightclub.block.entity;

import com.djnightclub.block.SubwooferBlock;
import com.djnightclub.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class SpeakerBlockEntity extends SyncedBlockEntity {
   public static final int MAX_LINK_DISTANCE = 48;
   private @Nullable BlockPos table;
   public float clientPump;

   public SpeakerBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ModBlockEntities.SPEAKER.get(), pos, state);
   }

   public @Nullable BlockPos table() {
      return this.table;
   }

   public void setTable(@Nullable BlockPos pos) {
      this.table = pos == null ? null : pos.immutable();
      this.sync();
   }

   public float reach() {
      return this.getBlockState().getBlock() instanceof SubwooferBlock ? 1.4F : 1.0F;
   }

   protected void saveAdditional(CompoundTag tag) {
      super.saveAdditional(tag);
      if (this.table != null) {
         tag.putLong("Table", this.table.asLong());
      }

   }

   public void load(CompoundTag tag) {
      super.load(tag);
      this.table = tag.contains("Table") ? BlockPos.of(tag.getLong("Table")) : null;
   }
}
