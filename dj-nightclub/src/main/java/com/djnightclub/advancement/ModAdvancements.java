package com.djnightclub.advancement;

import com.djnightclub.DJNightclub;
import com.djnightclub.block.entity.ColoredLightBlockEntity;
import com.djnightclub.compat.SubLevels;
import com.djnightclub.light.LightGroupService;
import com.djnightclub.light.LightType;
import com.djnightclub.pyro.PyroType;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.advancements.Advancement;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

public final class ModAdvancements {
   public static final String CRITERION = "done";
   public static final String ACADEMY = "dj_academy";
   public static final String FIRST_TRACK = "first_track";
   public static final String ALL_LIGHTS = "all_lights";
   public static final String ALL_PYRO = "all_pyro";
   public static final String VILLAGER_DANCE = "villager_dance";

   private ModAdvancements() {
   }

   public static void award(ServerPlayer player, String id) {
      Advancement advancement = player.server.getAdvancements().getAdvancement(DJNightclub.id(id));
      if (advancement != null && !player.getAdvancements().getOrStartProgress(advancement).isDone()) {
         player.getAdvancements().award(advancement, "done");
      }
   }

   public static void checkLights(ServerPlayer player, Level level, BlockPos desk) {
      EnumSet<LightType> enumset = EnumSet.noneOf(LightType.class);

      for(ColoredLightBlockEntity coloredlightblockentity : LightGroupService.findLights(level, desk, LightGroupService.range())) {
         enumset.add(coloredlightblockentity.lightType());
      }

      if (enumset.size() == LightType.values().length) {
         award(player, "all_lights");
      }
   }

   public static void checkPyro(ServerPlayer player, Set<PyroType> fired) {
      if (fired.size() == PyroType.values().length) {
         award(player, "all_pyro");
      }
   }

   public static void checkVillagers(ServerLevel level, BlockPos table) {
      AABB aabb = (new AABB(table)).inflate(20.0D);
      if (!level.getEntitiesOfClass(AbstractVillager.class, aabb, (v) -> {
         return v.isAlive();
      }).isEmpty()) {
         for(ServerPlayer serverplayer : level.players()) {
            if (SubLevels.distSq(serverplayer.level(), serverplayer.position(), table.getCenter()) < 1024.0D) {
               award(serverplayer, "villager_dance");
            }
         }
      }
   }
}
