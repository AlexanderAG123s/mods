package com.djnightclub.registry;

import com.djnightclub.light.LightColors;
import com.djnightclub.platform.Platform;
import com.djnightclub.platform.Services;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

public final class ModCreativeTabs {
   public static final Platform.Registrar<CreativeModeTab> TABS = Services.platform().registrar(Registries.CREATIVE_MODE_TAB);
   public static final Supplier<CreativeModeTab> MAIN = TABS.register("main", () -> {
      return CreativeModeTab.builder().title(Component.translatable("itemGroup.dj_nightclub")).icon(() -> {
         return ((Item)ModItems.DJ_TABLE.get()).getDefaultInstance();
      }).displayItems((params, output) -> {
         output.accept((ItemLike)ModItems.DJ_MANUAL.get());
         output.accept((ItemLike)ModItems.DJ_TABLE.get());
         output.accept((ItemLike)ModItems.SPEAKER.get());
         output.accept((ItemLike)ModItems.SUBWOOFER.get());
         output.accept((ItemLike)ModItems.AUDIO_CABLE.get());
         output.accept((ItemLike)ModItems.LIGHT_CONTROLLER.get());
         output.accept((ItemLike)ModItems.LIGHT_REMOTE.get());
         output.accept((ItemLike)ModItems.DISCO_SPOTLIGHT.get());
         output.accept((ItemLike)ModItems.LASER.get());
         output.accept((ItemLike)ModItems.WASH_LIGHT.get());
         output.accept((ItemLike)ModItems.STROBE.get());
         output.accept((ItemLike)ModItems.RGB_LAMP.get());
         output.accept((ItemLike)ModItems.RGB_TORCH.get());
         output.accept((ItemLike)ModItems.LIGHT_PANEL.get());
         output.accept((ItemLike)ModItems.FLOOR_PAD.get());
         output.accept((ItemLike)ModItems.DISCO_BALL.get());
         output.accept((ItemLike)ModItems.LED_BAR.get());
         output.accept((ItemLike)ModItems.LED_SCREEN.get());
         output.accept((ItemLike)ModItems.VIDEO_SCREEN.get());
         output.accept((ItemLike)ModItems.NEON_SIGN.get());
         output.accept((ItemLike)ModItems.BEAT_SENSOR.get());
         output.accept((ItemLike)ModItems.GLOW_STICK.get());
         output.accept((ItemLike)ModItems.RGB_LED.get());
         output.accept((ItemLike)ModItems.PYRO_CONTROLLER.get());
         output.accept((ItemLike)ModItems.SMOKE_MACHINE.get());
         output.accept((ItemLike)ModItems.FLAME_MACHINE.get());
         output.accept((ItemLike)ModItems.CONFETTI_MACHINE.get());
         output.accept((ItemLike)ModItems.SPARK_MACHINE.get());
         output.accept((ItemLike)ModItems.STREAMER_CANNON.get());
         output.accept((ItemLike)ModItems.BUBBLE_MACHINE.get());
         output.accept((ItemLike)ModItems.FOAM_CANNON.get());
         output.accept((ItemLike)ModItems.CO2_JET.get());
         output.accept((ItemLike)ModItems.FIREWORK_LAUNCHER.get());
         output.accept((ItemLike)ModItems.DJ_BOOTH.get());
         output.accept((ItemLike)ModItems.DJ_BOOTH_SLAB.get());
         output.accept((ItemLike)ModItems.POLISHED_NIGHTCLUB.get());
         output.accept((ItemLike)ModItems.POLISHED_NIGHTCLUB_STAIRS.get());
         output.accept((ItemLike)ModItems.POLISHED_NIGHTCLUB_SLAB.get());
         output.accept((ItemLike)ModItems.POLISHED_NIGHTCLUB_WALL.get());
         output.accept((ItemLike)ModItems.POLISHED_NIGHTCLUB_BRICKS.get());
         output.accept((ItemLike)ModItems.POLISHED_NIGHTCLUB_BRICK_STAIRS.get());
         output.accept((ItemLike)ModItems.POLISHED_NIGHTCLUB_BRICK_SLAB.get());
         output.accept((ItemLike)ModItems.POLISHED_NIGHTCLUB_BRICK_WALL.get());
         output.accept((ItemLike)ModItems.VENTILATION_DUCT.get());
         output.accept((ItemLike)ModItems.VENTILATION_DUCT_GRILLE.get());
         output.accept((ItemLike)ModItems.WALL_FAN.get());
         output.accept((ItemLike)ModItems.TRUSS.get());
         output.accept((ItemLike)ModItems.STAGE.get());
         output.accept((ItemLike)ModItems.STAGE_BLOCK.get());
         output.accept((ItemLike)ModItems.DISCO_TILE.get());
         output.accept((ItemLike)ModItems.DISCO_TILE_CHECKER.get());
         output.accept((ItemLike)ModItems.ACOUSTIC_PANEL.get());
         output.accept((ItemLike)ModItems.ACOUSTIC_PANEL_SLAB.get());
         output.accept((ItemLike)ModItems.ACOUSTIC_PANEL_STAIRS.get());
         output.accept((ItemLike)ModItems.ACOUSTIC_DOOR.get());
         output.accept((ItemLike)ModItems.VIP_POST.get());
         output.accept((ItemLike)ModItems.VIP_GATE.get());
         output.accept((ItemLike)ModItems.BAR_COUNTER.get());
         output.accept((ItemLike)ModItems.BAR_STOOL.get());
         output.accept((ItemLike)ModItems.COCKTAIL_SHAKER.get());
         output.accept((ItemLike)ModItems.BLAZE_RUM.get());
         output.accept((ItemLike)ModItems.ENDER_MOJITO.get());
         output.accept((ItemLike)ModItems.SLIME_SHOT.get());
         output.accept((ItemLike)ModItems.HEADPHONES.get());

         for(DyeColor dyecolor : DyeColor.values()) {
            if (dyecolor != DyeColor.WHITE) {
               ItemStack itemstack = new ItemStack((ItemLike)ModItems.HEADPHONES.get());
               ModItems.setHeadphonesColor(itemstack, LightColors.dyeRgb(dyecolor) & 16777215);
               output.accept(itemstack);
            }
         }

      }).build();
   });

   private ModCreativeTabs() {
   }
}
