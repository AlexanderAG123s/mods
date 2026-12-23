package com.djnightclub.block.entity;

import com.djnightclub.block.PyroMachineBlock;
import com.djnightclub.config.DJNightclubConfig;
import com.djnightclub.pyro.PyroType;
import com.djnightclub.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class PyroMachineBlockEntity extends SyncedBlockEntity {
   private long activeUntil;
   private boolean continuous;
   private boolean wasPowered;
   public boolean clientWasActive;
   public int clientLastBeat = -1;
   public long clientFlameStart = -1L;
   public static final double FLAME_LENGTH = 6.2D;

   public PyroMachineBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ModBlockEntities.PYRO_MACHINE.get(), pos, state);
   }

   public PyroType pyroType() {
      Block block = this.getBlockState().getBlock();
      PyroType pyrotype;
      if (block instanceof PyroMachineBlock pyromachineblock) {
         pyrotype = pyromachineblock.pyroType();
      } else {
         pyrotype = PyroType.SMOKE;
      }

      return pyrotype;
   }

   public Direction facing() {
      BlockState blockstate = this.getBlockState();
      return blockstate.hasProperty(PyroMachineBlock.FACING) ? (Direction)blockstate.getValue(PyroMachineBlock.FACING) : Direction.UP;
   }

   public boolean isContinuous() {
      return this.continuous;
   }

   public long getActiveUntil() {
      return this.activeUntil;
   }

   public void activate(int ticks) {
      if (this.level != null) {
         this.activeUntil = ticks <= 0 ? 0L : this.level.getGameTime() + (long)ticks;
         if (ticks > 0) {
            this.playStartSound();
         }

         this.sync();
      }
   }

   public void setContinuous(boolean on) {
      this.continuous = on;
      if (!on) {
         this.activeUntil = 0L;
      } else {
         this.playStartSound();
      }

      this.sync();
   }

   public boolean isActive(long gameTime) {
      return this.continuous || gameTime < this.activeUntil;
   }

   public void onRedstone(boolean powered) {
      if (powered && !this.wasPowered) {
         this.activate(this.pyroType().defaultPulseTicks());
      }

      this.wasPowered = powered;
      this.setChanged();
   }

   private void playStartSound() {
      if (this.level != null && !this.level.isClientSide) {
         SoundEvent soundevent1;
         switch (this.pyroType()) {
            case FLAME:
               soundevent1 = SoundEvents.BLAZE_SHOOT;
               break;
            case SMOKE:
               soundevent1 = SoundEvents.FIRE_EXTINGUISH;
               break;
            case CONFETTI:
               soundevent1 = SoundEvents.FIREWORK_ROCKET_TWINKLE;
               break;
            case SPARKS:
               soundevent1 = SoundEvents.FIRECHARGE_USE;
               break;
            case STREAMER:
            case FIREWORKS:
               soundevent1 = SoundEvents.FIREWORK_ROCKET_LAUNCH;
               break;
            case BUBBLES:
               soundevent1 = SoundEvents.BUBBLE_COLUMN_UPWARDS_INSIDE;
               break;
            case FOAM:
               soundevent1 = SoundEvents.SNOW_PLACE;
               break;
            case CO2:
               soundevent1 = SoundEvents.FIRE_EXTINGUISH;
               break;
            default:
               throw new IllegalStateException();
         }

         SoundEvent soundevent = soundevent1;
         this.level.playSound((Player)null, this.worldPosition, soundevent, SoundSource.BLOCKS, 0.8F, 1.0F);
      }
   }

   public AABB flameZone() {
      Direction direction = this.facing();
      Vec3 vec3 = Vec3.atCenterOf(this.worldPosition).add((double)direction.getStepX() * 0.5D, (double)direction.getStepY() * 0.5D, (double)direction.getStepZ() * 0.5D);
      Vec3 vec31 = vec3.add((double)direction.getStepX() * 6.2D, (double)direction.getStepY() * 6.2D, (double)direction.getStepZ() * 6.2D);
      return (new AABB(vec3, vec31)).inflate(0.45D);
   }

   public static void serverTick(Level level, BlockPos pos, BlockState state, PyroMachineBlockEntity be) {
      if (be.pyroType() == PyroType.FLAME && level.getGameTime() % 5L == 0L) {
         if (be.isActive(level.getGameTime()) && DJNightclubConfig.FLAME_DAMAGE.get()) {
            for(Entity entity : level.getEntities((Entity)null, be.flameZone(), (en) -> {
               return en instanceof LivingEntity && en.isAlive();
            })) {
               entity.setRemainingFireTicks(Math.max(entity.getRemainingFireTicks(), 80));
               entity.hurt(level.damageSources().inFire(), 2.0F);
            }

         }
      }
   }

   public AABB getRenderBoundingBox() {
      return (new AABB(this.worldPosition)).inflate(6.7D);
   }

   protected void saveAdditional(CompoundTag tag) {
      super.saveAdditional(tag);
      tag.putLong("ActiveUntil", this.activeUntil);
      tag.putBoolean("Continuous", this.continuous);
      tag.putBoolean("Powered", this.wasPowered);
   }

   public void load(CompoundTag tag) {
      super.load(tag);
      this.activeUntil = tag.getLong("ActiveUntil");
      this.continuous = tag.getBoolean("Continuous");
      this.wasPowered = tag.getBoolean("Powered");
   }
}
