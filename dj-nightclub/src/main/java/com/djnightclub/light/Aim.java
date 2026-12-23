package com.djnightclub.light;

import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class Aim {
   public static final float MIN_AMPLITUDE = 10.0F;
   public static final float MAX_AMPLITUDE = 80.0F;

   private Aim() {
   }

   public static Vec3 absolute(float heading, float elevation) {
      double d0 = Math.toRadians((double)heading);
      double d1 = Math.toRadians((double)Mth.clamp(elevation, -90.0F, 90.0F));
      return new Vec3(-Math.sin(d0) * Math.cos(d1), Math.sin(d1), Math.cos(d0) * Math.cos(d1));
   }

   public static Vec3 absoluteYoke(float heading) {
      double d0 = Math.toRadians((double)heading);
      return new Vec3(Math.cos(d0), 0.0D, Math.sin(d0));
   }

   private static Vec3[] basis(Direction axis) {
      Vec3 vec3 = new Vec3((double)axis.getStepX(), (double)axis.getStepY(), (double)axis.getStepZ());
      if (axis.getAxis() == Axis.Y) {
         return new Vec3[]{new Vec3(1.0D, 0.0D, 0.0D), new Vec3(0.0D, 0.0D, 1.0D)};
      } else {
         Vec3 vec31 = new Vec3(0.0D, -1.0D, 0.0D);
         return new Vec3[]{vec3.cross(vec31), vec31};
      }
   }

   public static Vec3 relative(Direction axis, float yaw, float tilt) {
      Vec3 vec3 = new Vec3((double)axis.getStepX(), (double)axis.getStepY(), (double)axis.getStepZ());
      Vec3[] avec3 = basis(axis);
      float f = yaw * ((float)Math.PI / 180F);
      float f1 = tilt * ((float)Math.PI / 180F);
      return vec3.scale((double)Mth.cos(f1)).add(avec3[0].scale((double)(Mth.sin(f) * Mth.sin(f1)))).add(avec3[1].scale((double)(Mth.cos(f) * Mth.sin(f1))));
   }

   public static Vec3 relativeYoke(Direction axis, float yaw) {
      Vec3 vec3 = new Vec3((double)axis.getStepX(), (double)axis.getStepY(), (double)axis.getStepZ());
      Vec3[] avec3 = basis(axis);
      float f = yaw * ((float)Math.PI / 180F);
      Vec3 vec31 = avec3[0].scale((double)Mth.sin(f)).add(avec3[1].scale((double)Mth.cos(f)));
      return vec3.cross(vec31).normalize();
   }

   public static float heading(Vec3 d) {
      return Mth.wrapDegrees((float)Math.toDegrees(Math.atan2(-d.x, d.z)));
   }

   public static float elevation(Vec3 d) {
      return (float)Math.toDegrees(Math.asin(Mth.clamp(d.y / Math.max(1.0E-9D, d.length()), -1.0D, 1.0D)));
   }

   public static float[] fromLegacyStatic(Direction axis, float pan, float tilt) {
      Vec3 vec3 = relative(axis, pan, tilt);
      return new float[]{heading(vec3), elevation(vec3)};
   }

   public static String compassKey(float heading) {
      String[] astring = new String[]{"s", "sw", "w", "nw", "n", "ne", "e", "se"};
      int i = Math.floorMod(Math.round(Mth.wrapDegrees(heading) / 45.0F), 8);
      return "dj_nightclub.compass." + astring[i];
   }
}
