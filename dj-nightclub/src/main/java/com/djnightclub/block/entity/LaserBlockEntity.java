package com.djnightclub.block.entity;

import com.djnightclub.light.LightType;
import com.djnightclub.light.MovePattern;
import com.djnightclub.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public class LaserBlockEntity extends DiscoSpotlightBlockEntity {
   public static final int DEFAULT_RAYS = 6;
   public float[] clientRayLengths = new float[0];

   public LaserBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ModBlockEntities.LASER.get(), pos, state);
      this.setVariant(6);
      this.setPattern(MovePattern.SWEEP);
      this.setTilt(25.0F);
      this.setBeamWidth(14.0F);
      this.setIntensity(100);
   }

   public LightType lightType() {
      return LightType.LASER;
   }

   public int rays() {
      return Math.max(1, Math.min(16, this.getVariant()));
   }

   public float colorRadius() {
      return 2.0F;
   }

   public AABB getRenderBoundingBox() {
      return (new AABB(this.worldPosition)).inflate(0.6D);
   }
}
