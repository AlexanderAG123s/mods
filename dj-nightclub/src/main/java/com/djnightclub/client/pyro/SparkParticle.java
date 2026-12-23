package com.djnightclub.client.pyro;

import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

public class SparkParticle extends TextureSheetParticle {
   public static final int MAX_ALIVE = 1200;
   private static final AtomicInteger ALIVE = new AtomicInteger();

   public static boolean canSpawn() {
      return ALIVE.get() < 1200;
   }

   public void remove() {
      if (this.isAlive()) {
         ALIVE.decrementAndGet();
      }

      super.remove();
   }

   protected SparkParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
      super(level, x, y, z, vx, vy, vz);
      this.xd = vx;
      this.yd = vy;
      this.zd = vz;
      float f = this.random.nextFloat();
      this.rCol = 1.0F;
      this.gCol = 0.78F + f * 0.2F;
      this.bCol = 0.35F + f * 0.5F;
      this.quadSize = 0.035F + this.random.nextFloat() * 0.03F;
      this.lifetime = 16 + this.random.nextInt(16);
      this.gravity = 0.5F;
      this.friction = 0.96F;
      this.hasPhysics = true;
      ALIVE.incrementAndGet();
   }

   public void tick() {
      super.tick();
      float f = (float)this.age / (float)this.lifetime;
      this.quadSize *= 0.985F;
      this.bCol = Math.max(0.1F, this.bCol - 0.02F);
      this.alpha = 1.0F - f * f;
   }

   protected int getLightColor(float partialTick) {
      return 15728880;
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
         SparkParticle sparkparticle = new SparkParticle(level, x, y, z, vx, vy, vz);
         sparkparticle.pickSprite(this.sprites);
         return sparkparticle;
      }
   }
}
