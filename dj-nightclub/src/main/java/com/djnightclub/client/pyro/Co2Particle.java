package com.djnightclub.client.pyro;

import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

public class Co2Particle extends TextureSheetParticle {
   public static final int MAX_ALIVE = 900;
   private static final AtomicInteger ALIVE = new AtomicInteger();
   private final SpriteSet sprites;

   public static boolean canSpawn() {
      return ALIVE.get() < 900;
   }

   public void remove() {
      if (this.isAlive()) {
         ALIVE.decrementAndGet();
      }

      super.remove();
   }

   protected Co2Particle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
      super(level, x, y, z, vx, vy, vz);
      this.sprites = sprites;
      this.xd = vx;
      this.yd = vy;
      this.zd = vz;
      this.rCol = 0.96F;
      this.gCol = 0.98F;
      this.bCol = 1.0F;
      this.quadSize = 0.25F + this.random.nextFloat() * 0.2F;
      this.lifetime = 14 + this.random.nextInt(10);
      this.gravity = -0.01F;
      this.friction = 0.86F;
      this.alpha = 0.7F;
      this.setSpriteFromAge(sprites);
      ALIVE.incrementAndGet();
   }

   public void tick() {
      super.tick();
      this.setSpriteFromAge(this.sprites);
      this.quadSize *= 1.06F;
      this.alpha = 0.7F * (1.0F - (float)this.age / (float)this.lifetime);
   }

   public ParticleRenderType getRenderType() {
      return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
   }

   public static class Provider implements ParticleProvider<SimpleParticleType> {
      private final SpriteSet sprites;

      public Provider(SpriteSet sprites) {
         this.sprites = sprites;
      }

      public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
         return new Co2Particle(level, x, y, z, vx, vy, vz, this.sprites);
      }
   }
}
