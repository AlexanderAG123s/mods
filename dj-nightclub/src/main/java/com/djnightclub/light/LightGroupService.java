package com.djnightclub.light;

import com.djnightclub.block.entity.ColoredLightBlockEntity;
import com.djnightclub.block.entity.DiscoSpotlightBlockEntity;
import com.djnightclub.compat.SubLevels;
import com.djnightclub.config.DJNightclubConfig;
import com.djnightclub.network.ControllerPackets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

public final class LightGroupService {
   private LightGroupService() {
   }

   public static int range() {
      return DJNightclubConfig.CONTROL_RADIUS.get();
   }

   public static boolean inArea(BlockPos center, BlockPos pos, int range) {
      return Math.abs(pos.getX() - center.getX()) <= range && Math.abs(pos.getY() - center.getY()) <= range && Math.abs(pos.getZ() - center.getZ()) <= range;
   }

   public static boolean inArea(Level level, BlockPos center, BlockPos pos, int range) {
      if (inArea(center, pos, range)) {
         return true;
      } else if (!SubLevels.active()) {
         return false;
      } else {
         Vec3 vec3 = SubLevels.toWorld(level, center);
         Vec3 vec31 = SubLevels.toWorld(level, pos);
         double d0 = (double)range + 0.5D;
         return Math.abs(vec31.x - vec3.x) <= d0 && Math.abs(vec31.y - vec3.y) <= d0 && Math.abs(vec31.z - vec3.z) <= d0;
      }
   }

   public static <T extends BlockEntity> List<T> findInArea(Level level, BlockPos center, int range, Class<T> type) {
      List<BlockPos> list = SubLevels.areaCenters(level, center, range);
      if (list.size() == 1) {
         return findInCube(level, (BlockPos)list.get(0), range, type);
      } else {
         Set<T> set = Collections.newSetFromMap(new IdentityHashMap());

         for(BlockPos blockpos : list) {
            set.addAll(findInCube(level, blockpos, range, type));
         }

         return new ArrayList(set);
      }
   }

   private static <T extends BlockEntity> List<T> findInCube(Level level, BlockPos center, int range, Class<T> type) {
      List<T> list = new ArrayList();
      int i = SectionPos.blockToSectionCoord(center.getX() - range);
      int j = SectionPos.blockToSectionCoord(center.getX() + range);
      int k = SectionPos.blockToSectionCoord(center.getZ() - range);
      int l = SectionPos.blockToSectionCoord(center.getZ() + range);

      for(int i1 = i; i1 <= j; ++i1) {
         for(int j1 = k; j1 <= l; ++j1) {
            LevelChunk levelchunk = level.getChunkSource().getChunkNow(i1, j1);
            if (levelchunk != null) {
               for(BlockEntity blockentity : levelchunk.getBlockEntities().values()) {
                  if (type.isInstance(blockentity) && !blockentity.isRemoved() && inArea(center, blockentity.getBlockPos(), range)) {
                     list.add(type.cast(blockentity));
                  }
               }
            }
         }
      }

      return list;
   }

   public static List<ColoredLightBlockEntity> findLights(Level level, BlockPos center, int range) {
      return findInArea(level, center, range, ColoredLightBlockEntity.class);
   }

   public static List<ColoredLightBlockEntity> findLights(Level level, BlockPos center, int range, LightType type) {
      List<ColoredLightBlockEntity> list = findLights(level, center, range);
      list.removeIf((l) -> {
         return l.lightType() != type;
      });
      return list;
   }

   public static int applyAmbient(Level level, BlockPos center, AmbientMode mode, LightConfig custom) {
      return forEach(findLights(level, center, range()), (light) -> {
         mode.apply(light, custom);
      });
   }

   public static int applyPreset(Level level, BlockPos center, List<ControllerPackets.ApplyPreset.Entry> entries, boolean legacyAim) {
      Map<Long, LightConfig> map = new HashMap<>();

      for(ControllerPackets.ApplyPreset.Entry controllerpackets$applypreset$entry : entries) {
         map.put(key(controllerpackets$applypreset$entry.type(), controllerpackets$applypreset$entry.number()), controllerpackets$applypreset$entry.config());
      }

      int i = 0;

      for(ColoredLightBlockEntity coloredlightblockentity : findLights(level, center, range())) {
         LightConfig lightconfig = map.get(key(coloredlightblockentity.lightType(), coloredlightblockentity.getNumber()));
         if (lightconfig != null && coloredlightblockentity.getNumber() > 0) {
            if (legacyAim) {
               lightconfig = fromLegacyAim(coloredlightblockentity, lightconfig);
            }

            lightconfig.applyTo(coloredlightblockentity);
            coloredlightblockentity.commit();
            ++i;
         }
      }

      return i;
   }

   public static List<ControllerPackets.ApplyPreset.Entry> convertLegacyAim(Level level, BlockPos center, List<ControllerPackets.ApplyPreset.Entry> entries) {
      Map<Long, ColoredLightBlockEntity> map = new HashMap<>();

      for(ColoredLightBlockEntity coloredlightblockentity : findLights(level, center, range())) {
         map.put(key(coloredlightblockentity.lightType(), coloredlightblockentity.getNumber()), coloredlightblockentity);
      }

      List<ControllerPackets.ApplyPreset.Entry> list = new ArrayList<>(entries.size());

      for(ControllerPackets.ApplyPreset.Entry controllerpackets$applypreset$entry : entries) {
         ColoredLightBlockEntity coloredlightblockentity1 = (ColoredLightBlockEntity)map.get(key(controllerpackets$applypreset$entry.type(), controllerpackets$applypreset$entry.number()));
         list.add(coloredlightblockentity1 == null ? controllerpackets$applypreset$entry : new ControllerPackets.ApplyPreset.Entry(controllerpackets$applypreset$entry.type(), controllerpackets$applypreset$entry.number(), fromLegacyAim(coloredlightblockentity1, controllerpackets$applypreset$entry.config())));
      }

      return list;
   }

   private static LightConfig fromLegacyAim(ColoredLightBlockEntity l, LightConfig cfg) {
      if (cfg.movement() == MovementMode.STATIC && l instanceof DiscoSpotlightBlockEntity discospotlightblockentity) {
         float[] a = Aim.fromLegacyStatic(discospotlightblockentity.mountAxis(), cfg.pan(), cfg.tilt());
         return new LightConfig(cfg.on(), cfg.color(), cfg.intensity(), cfg.colorMode(), cfg.speed(), cfg.movement(), cfg.pattern(), a[0], a[1], cfg.beamWidth(), cfg.variant());
      } else {
         return cfg;
      }
   }

   private static long key(LightType type, int number) {
      return (long)type.ordinal() << 32 | (long)number & 4294967295L;
   }

   public static int setAllOn(Level level, BlockPos center, boolean on) {
      return forEach(findLights(level, center, range()), (light) -> {
         light.setOn(on);
      });
   }

   public static int applyToType(Level level, BlockPos center, LightType type, LightConfig config) {
      return forEach(findLights(level, center, range(), type), config::applyTo);
   }

   public static int setTypeOn(Level level, BlockPos center, LightType type, boolean on) {
      return forEach(findLights(level, center, range(), type), (light) -> {
         light.setOn(on);
      });
   }

   private static int forEach(List<ColoredLightBlockEntity> lights, Consumer<ColoredLightBlockEntity> action) {
      for(ColoredLightBlockEntity coloredlightblockentity : lights) {
         action.accept(coloredlightblockentity);
         coloredlightblockentity.commit();
      }

      return lights.size();
   }

   public static int ensureNumbers(Level level, BlockPos center) {
      int i = 0;
      List<ColoredLightBlockEntity> list = findLights(level, center, range());
      list.sort(Comparator.comparingInt((ColoredLightBlockEntity lx) -> {
         return lx.getNumber() <= 0 ? Integer.MAX_VALUE : lx.getNumber();
      }).thenComparingLong((ColoredLightBlockEntity lx) -> {
         return lx.getBlockPos().asLong();
      }));

      for(LightType lighttype : LightType.values()) {
         Set<Integer> set = new HashSet<>();
         List<ColoredLightBlockEntity> list1 = new ArrayList();

         for(ColoredLightBlockEntity coloredlightblockentity : list) {
            if (coloredlightblockentity.lightType() == lighttype && (coloredlightblockentity.getNumber() <= 0 || !set.add(coloredlightblockentity.getNumber()))) {
               list1.add(coloredlightblockentity);
            }
         }

         int j = 1;

         for(Iterator iterator = list1.iterator(); iterator.hasNext(); ++i) {
            ColoredLightBlockEntity coloredlightblockentity1;
            for(coloredlightblockentity1 = (ColoredLightBlockEntity)iterator.next(); set.contains(j); ++j) {
            }

            if (j > 999) {
               break;
            }

            coloredlightblockentity1.setNumber(j);
            set.add(j);
            coloredlightblockentity1.sync();
         }
      }

      return i;
   }

   public static ColoredLightBlockEntity renumber(Level level, BlockPos center, ColoredLightBlockEntity target, int newNumber) {
      int i = Math.max(1, Math.min(newNumber, 999));
      int j = target.getNumber();
      if (j == i) {
         return null;
      } else {
         ColoredLightBlockEntity coloredlightblockentity = null;

         for(ColoredLightBlockEntity coloredlightblockentity1 : findLights(level, center, range(), target.lightType())) {
            if (coloredlightblockentity1 != target && coloredlightblockentity1.getNumber() == i) {
               coloredlightblockentity = coloredlightblockentity1;
               break;
            }
         }

         target.setNumber(i);
         target.sync();
         if (coloredlightblockentity != null) {
            coloredlightblockentity.setNumber(j > 0 ? j : 0);
            coloredlightblockentity.sync();
            if (j <= 0) {
               ensureNumbers(level, center);
            }
         }

         return coloredlightblockentity;
      }
   }
}
