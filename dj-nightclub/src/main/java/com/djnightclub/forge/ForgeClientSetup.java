package com.djnightclub.forge;

import com.djnightclub.client.gui.ModConfigScreen;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.fml.ModLoadingContext;

final class ForgeClientSetup {
   private ForgeClientSetup() {
   }

   static void register() {
      ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class, () -> {
         return new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> new ModConfigScreen(parent));
      });
   }
}
