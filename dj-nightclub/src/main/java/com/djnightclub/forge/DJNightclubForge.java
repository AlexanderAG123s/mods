package com.djnightclub.forge;

import com.djnightclub.DJNightclub;
import com.djnightclub.config.DJNightclubConfig;
import com.djnightclub.platform.Services;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig.Type;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod("dj_nightclub")
public final class DJNightclubForge {
   private final ForgePlatform platform = new ForgePlatform();

   public DJNightclubForge() {
      FMLJavaModLoadingContext context = FMLJavaModLoadingContext.get();
      Services.init(this.platform);
      DJNightclub.init();
      IEventBus ieventbus = context.getModEventBus();
      this.platform.registerAll(ieventbus);
      ieventbus.addListener(this::commonSetup);
      ModLoadingContext.get().registerConfig(Type.COMMON, (ForgeConfigSpec)DJNightclubConfig.COMMON_SPEC, "dj_nightclub/common.toml");
      ModLoadingContext.get().registerConfig(Type.CLIENT, (ForgeConfigSpec)DJNightclubConfig.CLIENT_SPEC, "dj_nightclub/client.toml");
      if (this.platform.isClient()) {
         ForgeClientSetup.register();
      }
   }

   private void commonSetup(FMLCommonSetupEvent event) {
      event.enqueueWork(this.platform::registerNetwork);
   }
}
