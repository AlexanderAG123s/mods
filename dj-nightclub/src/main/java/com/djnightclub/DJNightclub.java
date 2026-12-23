package com.djnightclub;

import com.djnightclub.platform.Services;
import com.djnightclub.registry.ModBlockEntities;
import com.djnightclub.registry.ModBlocks;
import com.djnightclub.registry.ModCreativeTabs;
import com.djnightclub.registry.ModEffects;
import com.djnightclub.registry.ModEntities;
import com.djnightclub.registry.ModItems;
import com.djnightclub.registry.ModParticles;
import com.djnightclub.util.ModPaths;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;

public final class DJNightclub {
   public static final String MODID = "dj_nightclub";
   public static final Logger LOGGER = LogUtils.getLogger();

   private DJNightclub() {
   }

   public static void init() {
      ModPaths.migrate();
      Object[] aobject = new Object[]{ModBlocks.BLOCKS, ModItems.ITEMS, ModBlockEntities.BLOCK_ENTITIES, ModCreativeTabs.TABS, ModParticles.PARTICLES, ModEntities.ENTITIES, ModEffects.EFFECTS};
      LOGGER.info("DJ Nightclub para {}: {} registros preparados", Services.platform().loaderName(), aobject.length);
   }

   public static ResourceLocation id(String path) {
      return new ResourceLocation("dj_nightclub", path);
   }
}
