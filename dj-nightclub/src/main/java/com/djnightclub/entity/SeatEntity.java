package com.djnightclub.entity;

import com.djnightclub.block.BarStoolBlock;
import com.djnightclub.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class SeatEntity extends Entity {
   private static final double SEAT_TOP = 0.75D;

   public SeatEntity(EntityType<? extends SeatEntity> type, Level level) {
      super(type, level);
      this.noPhysics = true;
   }

   public static boolean sit(Level level, BlockPos pos, Player player) {
      if (!player.isPassenger() && !player.isShiftKeyDown()) {
         if (!level.getEntitiesOfClass(SeatEntity.class, new AABB(pos)).isEmpty()) {
            return false;
         } else {
            SeatEntity seatentity = new SeatEntity((EntityType)ModEntities.SEAT.get(), level);
            seatentity.setPos((double)pos.getX() + 0.5D, (double)pos.getY() + 0.75D - (double)seatentity.getBbHeight(), (double)pos.getZ() + 0.5D);
            level.addFreshEntity(seatentity);
            return player.startRiding(seatentity);
         }
      } else {
         return false;
      }
   }

   public void tick() {
      super.tick();
      if (!this.level().isClientSide) {
         if (this.getPassengers().isEmpty() || !(this.level().getBlockState(this.blockPosition()).getBlock() instanceof BarStoolBlock)) {
            this.discard();
         }

      }
   }

   public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
      Vec3 vec3 = DismountHelper.findSafeDismountLocation(passenger.getType(), this.level(), this.blockPosition().relative(passenger.getDirection()), false);
      return vec3 != null ? vec3 : new Vec3(this.getX(), (double)(this.blockPosition().getY() + 1), this.getZ());
   }

   public boolean shouldBeSaved() {
      return false;
   }

   protected void defineSynchedData() {
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
   }
}
