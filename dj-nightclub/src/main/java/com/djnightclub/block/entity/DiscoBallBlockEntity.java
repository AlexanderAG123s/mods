package com.djnightclub.block.entity;

import com.djnightclub.light.ColorMode;
import com.djnightclub.light.LightType;
import com.djnightclub.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public class DiscoBallBlockEntity extends ColoredLightBlockEntity {
   public static final int DEFAULT_SPOTS = 10;
   public double[] clientSpots = new double[0];
   public long clientLastRaycast = -1L;

   public DiscoBallBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ModBlockEntities.DISCO_BALL.get(), pos, state);
      this.setColor(16777215);
      this.setColorMode(ColorMode.FIXED);
      this.setVariant(10);
      this.setSpeed(0.6F);
      this.setIntensity(80);
   }

   public LightType lightType() {
      return LightType.DISCO_BALL;
   }

   public int spots() {
      return Math.max(4, Math.min(16, this.getVariant()));
   }

   public AABB getRenderBoundingBox() {
      return (new AABB(this.worldPosition)).inflate(0.5D);
   }
}
