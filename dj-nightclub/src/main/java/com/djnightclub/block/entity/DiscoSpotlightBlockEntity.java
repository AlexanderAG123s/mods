package com.djnightclub.block.entity;

import com.djnightclub.block.DiscoSpotlightBlock;
import com.djnightclub.block.LaserBlock;
import com.djnightclub.light.Aim;
import com.djnightclub.light.LightType;
import com.djnightclub.light.MovePattern;
import com.djnightclub.light.MovementMode;
import com.djnightclub.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public class DiscoSpotlightBlockEntity extends ColoredLightBlockEntity {
   private MovementMode movementMode = MovementMode.AUTO;
   private MovePattern pattern = MovePattern.SWEEP;
   private float pan = 0.0F;
   private float tilt = 30.0F;
   private float beamWidth = 8.0F;
   public double clientPhase;
   public long clientLastNanos;
   public float clientYaw;
   public float clientTilt;
   public boolean clientAbsolute;
   public float clientBeamLength = -1.0F;
   public long clientLastRaycast;

   public DiscoSpotlightBlockEntity(BlockPos pos, BlockState state) {
      this((BlockEntityType)ModBlockEntities.DISCO_SPOTLIGHT.get(), pos, state);
   }

   protected DiscoSpotlightBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
      super(type, pos, state);
   }

   public LightType lightType() {
      return LightType.SPOTLIGHT;
   }

   public MovementMode getMovementMode() {
      return this.movementMode;
   }

   public MovePattern getPattern() {
      return this.pattern;
   }

   public float getPan() {
      return this.pan;
   }

   public float getTilt() {
      return this.tilt;
   }

   public float getBeamWidth() {
      return this.beamWidth;
   }

   public void setMovementMode(MovementMode m) {
      this.movementMode = m == null ? MovementMode.AUTO : m;
   }

   public void setPattern(MovePattern p) {
      this.pattern = p == null ? MovePattern.SWEEP : p;
   }

   public void setPan(float v) {
      this.pan = Float.isNaN(v) ? 0.0F : Mth.wrapDegrees(v);
   }

   public void setTilt(float v) {
      this.tilt = Float.isNaN(v) ? 30.0F : Mth.clamp(v, -90.0F, 90.0F);
   }

   public Direction mountAxis() {
      BlockState blockstate = this.getBlockState();
      if (blockstate.hasProperty(LaserBlock.FACING)) {
         return (Direction)blockstate.getValue(LaserBlock.FACING);
      } else {
         return blockstate.hasProperty(DiscoSpotlightBlock.FACING) ? (Direction)blockstate.getValue(DiscoSpotlightBlock.FACING) : Direction.UP;
      }
   }

   public void setBeamWidth(float v) {
      this.beamWidth = Float.isNaN(v) ? 8.0F : Mth.clamp(v, 2.0F, 25.0F);
   }

   public long seed() {
      return this.worldPosition.asLong() * 31L + 17L;
   }

   public float colorRadius() {
      return 2.0F + (float)this.getIntensity() / 100.0F * 4.0F;
   }

   public AABB getRenderBoundingBox() {
      return (new AABB(this.worldPosition)).inflate(1.0D);
   }

   protected void saveAdditional(CompoundTag tag) {
      super.saveAdditional(tag);
      CompoundTag compoundtag = new CompoundTag();
      compoundtag.putInt("Movement", this.movementMode.ordinal());
      compoundtag.putInt("Pattern", this.pattern.ordinal());
      compoundtag.putFloat("Pan", this.pan);
      compoundtag.putFloat("Tilt", this.tilt);
      compoundtag.putFloat("BeamWidth", this.beamWidth);
      compoundtag.putInt("Aim", 2);
      tag.put("Spot", compoundtag);
   }

   public void load(CompoundTag tag) {
      super.load(tag);
      if (tag.contains("Spot")) {
         CompoundTag compoundtag = tag.getCompound("Spot");
         this.setMovementMode(MovementMode.byId(compoundtag.getInt("Movement")));
         this.setPattern(MovePattern.byId(compoundtag.getInt("Pattern")));
         this.setPan(compoundtag.getFloat("Pan"));
         this.setTilt(compoundtag.getFloat("Tilt"));
         this.setBeamWidth(compoundtag.getFloat("BeamWidth"));
         if (compoundtag.getInt("Aim") < 2 && this.movementMode == MovementMode.STATIC) {
            float[] afloat = Aim.fromLegacyStatic(this.mountAxis(), this.pan, this.tilt);
            this.setPan(afloat[0]);
            this.setTilt(afloat[1]);
         }
      }

   }
}
