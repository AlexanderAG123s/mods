package com.djnightclub.registry;

import com.djnightclub.platform.Platform;
import com.djnightclub.platform.Services;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

public final class ModEffects {
   public static final Platform.Registrar<MobEffect> EFFECTS = Services.platform().registrar(Registries.MOB_EFFECT);
   public static final Supplier<MobEffect> SWAY = EFFECTS.register("sway", () -> {
      return new ModEffects.PartyEffect(16742942);
   });
   public static final Supplier<MobEffect> STRETCH = EFFECTS.register("stretch", () -> {
      return new ModEffects.PartyEffect(11550975);
   });
   public static final Supplier<MobEffect> BOUNCE = EFFECTS.register("bounce", () -> {
      return new ModEffects.PartyEffect(8191824);
   });
   public static final Supplier<MobEffect> TIPSY = EFFECTS.register("tipsy", () -> {
      return new ModEffects.PartyEffect(16722120);
   });

   private ModEffects() {
   }

   public static MobEffect holder(Supplier<MobEffect> effect) {
      return (MobEffect)effect.get();
   }

   public static final class PartyEffect extends MobEffect {
      public PartyEffect(int color) {
         super(MobEffectCategory.NEUTRAL, color);
      }
   }
}
