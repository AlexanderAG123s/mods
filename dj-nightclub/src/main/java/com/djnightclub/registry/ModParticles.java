package com.djnightclub.registry;

import com.djnightclub.platform.Platform;
import com.djnightclub.platform.Services;
import java.util.function.Supplier;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;

public final class ModParticles {
   public static final Platform.Registrar<ParticleType<?>> PARTICLES = Services.platform().registrar(Registries.PARTICLE_TYPE);
   public static final Supplier<SimpleParticleType> CONFETTI = PARTICLES.register("confetti", () -> {
      return new SimpleParticleType(false);
   });
   public static final Supplier<SimpleParticleType> STAGE_SMOKE = PARTICLES.register("stage_smoke", () -> {
      return new SimpleParticleType(true);
   });
   public static final Supplier<SimpleParticleType> SPARK = PARTICLES.register("spark", () -> {
      return new SimpleParticleType(true);
   });
   public static final Supplier<SimpleParticleType> STREAMER = PARTICLES.register("streamer", () -> {
      return new SimpleParticleType(false);
   });
   public static final Supplier<SimpleParticleType> BUBBLE = PARTICLES.register("party_bubble", () -> {
      return new SimpleParticleType(false);
   });
   public static final Supplier<SimpleParticleType> FOAM = PARTICLES.register("foam", () -> {
      return new SimpleParticleType(true);
   });
   public static final Supplier<SimpleParticleType> CO2 = PARTICLES.register("co2", () -> {
      return new SimpleParticleType(true);
   });

   private ModParticles() {
   }
}
