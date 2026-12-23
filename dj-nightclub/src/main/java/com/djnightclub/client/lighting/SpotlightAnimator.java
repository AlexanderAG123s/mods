package com.djnightclub.client.lighting;

import com.djnightclub.block.entity.DiscoSpotlightBlockEntity;
import com.djnightclub.block.entity.LaserBlockEntity;
import com.djnightclub.client.audio.AudioAnalysis;
import com.djnightclub.client.render.BeamRenderer;
import com.djnightclub.compat.SubLevels;
import com.djnightclub.config.DJNightclubConfig;
import com.djnightclub.light.Aim;
import com.djnightclub.light.MovePattern;
import com.djnightclub.light.MovementMode;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.joml.Matrix3f;
import org.joml.Quaternionf;

public final class SpotlightAnimator {
   private static final float[] TMP = new float[2];

   private SpotlightAnimator() {
   }

   public static Direction axis(DiscoSpotlightBlockEntity spot) {
      return spot.mountAxis();
   }

   public static Vec3 pivot(DiscoSpotlightBlockEntity spot) {
      Vec3 vec3 = Vec3.atCenterOf(spot.getBlockPos());
      if (spot instanceof LaserBlockEntity) {
         Direction direction1 = axis(spot);
         return vec3.add((double)direction1.getStepX() * -0.125D, (double)direction1.getStepY() * -0.125D, (double)direction1.getStepZ() * -0.125D);
      } else {
         Direction direction = axis(spot);
         return vec3.add((double)direction.getStepX() * 0.125D, (double)direction.getStepY() * 0.125D, (double)direction.getStepZ() * 0.125D);
      }
   }

   public static Vec3 direction(DiscoSpotlightBlockEntity spot) {
      return spot.clientAbsolute ? Aim.absolute(spot.clientYaw, spot.clientTilt) : Aim.relative(axis(spot), spot.clientYaw, spot.clientTilt);
   }

   public static Vec3 yoke(DiscoSpotlightBlockEntity spot) {
      return spot.clientAbsolute ? Aim.absoluteYoke(spot.clientYaw) : Aim.relativeYoke(axis(spot), spot.clientYaw);
   }

   public static Quaternionf headRotation(DiscoSpotlightBlockEntity spot) {
      Vec3 vec3 = direction(spot);
      Vec3 vec31 = yoke(spot);
      vec31 = vec31.subtract(vec3.scale(vec31.dot(vec3)));
      if (vec31.lengthSqr() < 1.0E-8D) {
         vec31 = Math.abs(vec3.y) < 0.9D ? vec3.cross(new Vec3(0.0D, 1.0D, 0.0D)) : vec3.cross(new Vec3(1.0D, 0.0D, 0.0D));
      }

      vec31 = vec31.normalize();
      Vec3 vec32 = vec31.cross(vec3);
      Matrix3f matrix3f = new Matrix3f((float)vec31.x, (float)vec31.y, (float)vec31.z, (float)vec3.x, (float)vec3.y, (float)vec3.z, (float)vec32.x, (float)vec32.y, (float)vec32.z);
      return (new Quaternionf()).setFromNormalized(matrix3f);
   }

   public static Vec3[] laserRays(LaserBlockEntity laser) {
      Vec3 vec3 = direction(laser);
      Direction direction = axis(laser);
      new Vec3((double)direction.getStepX(), (double)direction.getStepY(), (double)direction.getStepZ());
      Vec3 vec31 = laser.getPattern() == MovePattern.SCAN && laser.getMovementMode() != MovementMode.STATIC ? vec3.cross(new Vec3(0.0D, 1.0D, 0.0D)) : yoke(laser);
      vec31 = vec31.subtract(vec3.scale(vec31.dot(vec3)));
      if (vec31.lengthSqr() < 1.0E-4D) {
         vec31 = direction.getAxis() == Axis.Y ? new Vec3(1.0D, 0.0D, 0.0D) : new Vec3(0.0D, 1.0D, 0.0D);
      }

      vec31 = vec31.normalize();
      int i = laser.rays();
      float f = Math.min(60.0F, laser.getBeamWidth() * 2.4F) * ((float)Math.PI / 180F);
      Vec3[] avec3 = new Vec3[i];

      for(int j = 0; j < i; ++j) {
         float f1 = i == 1 ? 0.0F : f * ((float)j / (float)(i - 1) * 2.0F - 1.0F);
         avec3[j] = vec3.scale((double)Mth.cos(f1)).add(vec31.scale((double)Mth.sin(f1))).normalize();
      }

      return avec3;
   }

   public static void update(DiscoSpotlightBlockEntity spot, double seconds, Level level) {
      long i = System.nanoTime();
      double d0 = spot.clientLastNanos == 0L ? 0.0D : Math.min(0.25D, (double)(i - spot.clientLastNanos) / 1.0E9D);
      spot.clientLastNanos = i;
      float f = Mth.clamp(spot.getTilt(), 10.0F, 80.0F);
      MovementMode movementmode = spot.getMovementMode();
      spot.clientAbsolute = movementmode == MovementMode.STATIC;
      if (!spot.isOn() && movementmode != MovementMode.STATIC) {
         movementmode = null;
      }

      if (movementmode != null) {
         switch (movementmode) {
            case STATIC:
               spot.clientYaw = spot.getPan();
               spot.clientTilt = spot.getTilt();
               break;
            case AUTO:
               spot.clientPhase = seconds * (double)spot.getSpeed() * 0.12D;
               spot.getPattern().evaluate(spot.clientPhase, spot.seed(), f, TMP);
               spot.clientYaw = TMP[0] + spot.getPan();
               spot.clientTilt = TMP[1];
               break;
            case MUSIC:
               AudioAnalysis audioanalysis = MusicContext.forLight(spot.getBlockPos());
               double d1 = audioanalysis.isSilent() ? 0.25D : 0.3D + (double)audioanalysis.level() * 1.2D + (double)audioanalysis.beatPulse() * 1.5D;
               spot.clientPhase += d0 * (double)spot.getSpeed() * 0.12D * d1;
               spot.getPattern().evaluate(spot.clientPhase, spot.seed(), f, TMP);
               spot.clientYaw = TMP[0] + spot.getPan();
               spot.clientTilt = TMP[1];
         }
      }

      long j1 = level.getGameTime();
      int j = 1;
      Vec3 vec3 = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
      double d2 = SubLevels.toWorld(level, spot.getBlockPos()).distanceToSqr(vec3);
      int k = BeamRenderer.quality();
      if (k == 2) {
         j = d2 > 2304.0D ? 4 : (d2 > 576.0D ? 2 : 1);
      } else if (k == 1) {
         j = d2 > 576.0D ? 4 : (d2 > 144.0D ? 2 : 1);
      }

      if (!(spot.clientBeamLength >= 0.0F) || j1 != spot.clientLastRaycast && (j1 + (spot.seed() & 3L)) % (long)j == 0L) {
         spot.clientLastRaycast = j1;
         int l = DJNightclubConfig.MAX_BEAM_LENGTH.get();
         Vec3 vec31 = pivot(spot);
         if (!(spot instanceof LaserBlockEntity)) {
            Vec3 vec32 = direction(spot);
            float f1 = clip(level, vec31.add(vec32.scale(0.45D)), vec32, (float)l);
            spot.clientBeamLength = spot.clientBeamLength < 0.0F ? f1 : Mth.lerp(0.5F, spot.clientBeamLength, f1);
         } else {
            LaserBlockEntity laserblockentity = (LaserBlockEntity)spot;
            Vec3[] avec3 = laserRays(laserblockentity);
            if (laserblockentity.clientRayLengths.length != avec3.length) {
               laserblockentity.clientRayLengths = new float[avec3.length];
            }

            for(int i1 = 0; i1 < avec3.length; ++i1) {
               laserblockentity.clientRayLengths[i1] = clip(level, vec31.add(avec3[i1].scale(0.2D)), avec3[i1], (float)l);
            }

            spot.clientBeamLength = avec3.length > 0 ? laserblockentity.clientRayLengths[avec3.length / 2] : 0.0F;
         }
      }
   }

   public static float clip(Level level, Vec3 from, Vec3 dir, float max) {
      Vec3 vec3 = from.add(dir.scale((double)max));
      BlockHitResult blockhitresult = level.clip(new ClipContext(from, vec3, Block.VISUAL, Fluid.NONE, (net.minecraft.world.entity.Entity)null));
      return blockhitresult.getType() == Type.MISS ? max : (float)blockhitresult.getLocation().distanceTo(from);
   }
}
