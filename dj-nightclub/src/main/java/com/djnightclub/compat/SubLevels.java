package com.djnightclub.compat;

import com.djnightclub.DJNightclub;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Position;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class SubLevels {
   private static final String PKG = "dev.ryanhcode.sable.companion.";
   private static volatile boolean active;
   private static Object companion;
   private static MethodHandle project;
   private static MethodHandle distSq;
   private static MethodHandle containing;
   private static MethodHandle containingClient;
   private static MethodHandle intersecting;
   private static MethodHandle newBox;
   private static MethodHandle logicalPose;
   private static MethodHandle renderPose;
   private static MethodHandle transformPos;
   private static MethodHandle transformPosInv;
   private static MethodHandle transformNormal;

   private SubLevels() {
   }

   public static boolean active() {
      return active;
   }

   private static void fail(Throwable e) {
      if (active) {
         active = false;
         DJNightclub.LOGGER.warn("DJ Nightclub: la compatibilidad con Sable fall\u00f3 y se desactiva: {}", e.toString());
      }
   }

   public static Vec3 toWorld(Level level, Vec3 p) {
      if (active && level != null) {
         try {
            return (Vec3)project.invoke(companion, level, p);
         } catch (Throwable throwable) {
            fail(throwable);
            return p;
         }
      } else {
         return p;
      }
   }

   public static Vec3 toWorld(Level level, BlockPos pos) {
      return toWorld(level, Vec3.atCenterOf(pos));
   }

   public static double distSq(Level level, Vec3 a, Vec3 b) {
      if (active && level != null) {
         try {
            return (double)distSq.invoke(companion, level, a, b);
         } catch (Throwable throwable) {
            fail(throwable);
            return a.distanceToSqr(b);
         }
      } else {
         return a.distanceToSqr(b);
      }
   }

   public static double distSq(Level level, BlockPos a, BlockPos b) {
      return distSq(level, Vec3.atCenterOf(a), Vec3.atCenterOf(b));
   }

   public static List<BlockPos> areaCenters(Level level, BlockPos center, int range) {
      if (active && level != null) {
         try {
            Vec3 vec3 = toWorld(level, Vec3.atCenterOf(center));
            List<BlockPos> list = new ArrayList(2);
            list.add(center);
            BlockPos blockpos = BlockPos.containing(vec3);
            if (!blockpos.equals(center)) {
               list.add(blockpos);
            }

            Object object = newBox.invoke((new AABB(vec3, vec3)).inflate((double)range));

            for(Object object1 : (Iterable<?>)intersecting.invoke(companion, level, object)) {
               Vec3 vec31 = (Vec3)transformPosInv.invoke(logicalPose.invoke(object1), vec3);
               BlockPos blockpos1 = BlockPos.containing(vec31);
               if (!list.contains(blockpos1)) {
                  list.add(blockpos1);
               }
            }

            return list;
         } catch (Throwable throwable) {
            fail(throwable);
            return List.of(center);
         }
      } else {
         return List.of(center);
      }
   }

   public static SubLevels.Pose renderPose(BlockPos pos, float partialTick) {
      if (!active) {
         return null;
      } else {
         try {
            Object object = containingClient.invoke(companion, Vec3.atCenterOf(pos));
            return object == null ? null : new SubLevels.Pose(renderPose.invoke(object, partialTick));
         } catch (Throwable throwable) {
            fail(throwable);
            return null;
         }
      }
   }

   public static SubLevels.Pose logicalPose(Level level, BlockPos pos) {
      if (active && level != null) {
         try {
            Object object = containing.invoke(companion, level, Vec3.atCenterOf(pos));
            return object == null ? null : new SubLevels.Pose(logicalPose.invoke(object));
         } catch (Throwable throwable) {
            fail(throwable);
            return null;
         }
      } else {
         return null;
      }
   }

   static {
      try {
         Class<?> oclass = Class.forName("dev.ryanhcode.sable.companion.SableCompanion");
         Object object = oclass.getField("INSTANCE").get((Object)null);
         if (!object.getClass().getName().startsWith("dev.ryanhcode.sable.companion.impl.")) {
            Class<?> oclass1 = Class.forName("dev.ryanhcode.sable.companion.SubLevelAccess");
            Class<?> oclass2 = Class.forName("dev.ryanhcode.sable.companion.ClientSubLevelAccess");
            Class<?> oclass3 = Class.forName("dev.ryanhcode.sable.companion.math.Pose3dc");
            Class<?> oclass4 = Class.forName("dev.ryanhcode.sable.companion.math.BoundingBox3dc");
            Class<?> oclass5 = Class.forName("dev.ryanhcode.sable.companion.math.BoundingBox3d");
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            project = lookup.findVirtual(oclass, "projectOutOfSubLevel", MethodType.methodType(Vec3.class, Level.class, Vec3.class));
            distSq = lookup.findVirtual(oclass, "distanceSquaredWithSubLevels", MethodType.methodType(Double.TYPE, Level.class, Position.class, Position.class));
            containing = lookup.findVirtual(oclass, "getContaining", MethodType.methodType(oclass1, Level.class, Position.class));
            containingClient = lookup.findVirtual(oclass, "getContainingClient", MethodType.methodType(oclass2, Position.class));
            intersecting = lookup.findVirtual(oclass, "getAllIntersecting", MethodType.methodType(Iterable.class, Level.class, oclass4));
            newBox = lookup.findConstructor(oclass5, MethodType.methodType(Void.TYPE, AABB.class));
            logicalPose = lookup.findVirtual(oclass1, "logicalPose", MethodType.methodType(oclass3));
            renderPose = lookup.findVirtual(oclass2, "renderPose", MethodType.methodType(oclass3, Float.TYPE));
            transformPos = lookup.findVirtual(oclass3, "transformPosition", MethodType.methodType(Vec3.class, Vec3.class));
            transformPosInv = lookup.findVirtual(oclass3, "transformPositionInverse", MethodType.methodType(Vec3.class, Vec3.class));
            transformNormal = lookup.findVirtual(oclass3, "transformNormal", MethodType.methodType(Vec3.class, Vec3.class));
            companion = object;
            active = true;
            DJNightclub.LOGGER.info("DJ Nightclub: compatibilidad con Sable (naves de Create Aeronautics) activada");
         }
      } catch (ClassNotFoundException classnotfoundexception) {
      } catch (Throwable throwable) {
         DJNightclub.LOGGER.warn("DJ Nightclub: no se pudo activar la compatibilidad con Sable: {}", throwable.toString());
      }

   }

   public static final class Pose {
      private final Object pose;

      private Pose(Object pose) {
         this.pose = pose;
      }

      public Vec3 point(Vec3 p) {
         try {
            return (Vec3)SubLevels.transformPos.invoke(this.pose, p);
         } catch (Throwable throwable) {
            SubLevels.fail(throwable);
            return p;
         }
      }

      public Vec3 direction(Vec3 d) {
         try {
            return ((Vec3)SubLevels.transformNormal.invoke(this.pose, d)).normalize();
         } catch (Throwable throwable) {
            SubLevels.fail(throwable);
            return d;
         }
      }

      public static Vec3 point(SubLevels.Pose pose, Vec3 p) {
         return pose == null ? p : pose.point(p);
      }

      public static Vec3 direction(SubLevels.Pose pose, Vec3 d) {
         return pose == null ? d : pose.direction(d);
      }
   }
}
