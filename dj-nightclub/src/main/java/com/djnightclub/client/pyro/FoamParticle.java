package com.djnightclub.client.pyro;

import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

public class FoamParticle extends TextureSheetParticle {
   public static final int MAX_ALIVE = 1400;
   private static final AtomicInteger ALIVE = new AtomicInteger();
   private final float baseSize;

   public static boolean canSpawn() {
      return ALIVE.get() < 1400;
   }

   public void remove() {
      if (this.isAlive()) {
         ALIVE.decrementAndGet();
      }

      super.remove();
   }

   protected FoamParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
      super(level, x, y, z, vx, vy, vz);
      this.xd = vx;
      this.yd = vy;
      this.zd = vz;
      float f = 0.8F + this.random.nextFloat() * 0.1F;
      this.rCol = f;
      this.gCol = f;
      this.bCol = Math.min(1.0F, f + 0.03F);
      this.baseSize = 0.22F + this.random.nextFloat() * 0.25F;
      this.quadSize = this.baseSize;
      this.lifetime = 360 + this.random.nextInt(240);
      this.gravity = 0.08F;
      this.friction = 0.9F;
      this.hasPhysics = true;
      this.alpha = 0.92F;
      this.setSize(0.3F, 0.2F);
      ALIVE.incrementAndGet();
   }

   public void tick() {
      super.tick();
      if (this.onGround) {
         this.xd *= 0.6D;
         this.zd *= 0.6D;
         this.quadSize = Math.min(this.baseSize * 1.5F, this.quadSize * 1.004F);
      }

      if (this.lifetime - this.age < 60) {
         float f = (float)(this.lifetime - this.age) / 60.0F;
         this.alpha = 0.92F * f;
         this.quadSize = this.baseSize * (0.6F + 0.4F * f);
      }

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
         FoamParticle foamparticle = new FoamParticle(level, x, y, z, vx, vy, vz);
         foamparticle.pickSprite(this.sprites);
         return foamparticle;
      }
   }
}
