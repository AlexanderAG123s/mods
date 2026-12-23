package com.djnightclub.client.pyro;

import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;

public class BubbleParticle extends TextureSheetParticle {
   public static final int MAX_ALIVE = 600;
   private static final AtomicInteger ALIVE = new AtomicInteger();
   private final double phase;

   public static boolean canSpawn() {
      return ALIVE.get() < 600;
   }

   public void remove() {
      if (this.isAlive()) {
         ALIVE.decrementAndGet();
      }

      super.remove();
   }

   protected BubbleParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
      super(level, x, y, z, vx, vy, vz);
      this.xd = vx;
      this.yd = vy;
      this.zd = vz;
      float f = this.random.nextFloat();
      this.rCol = 0.85F + 0.15F * (float)Math.sin((double)f * 6.28D);
      this.gCol = 0.85F + 0.15F * (float)Math.sin((double)f * 6.28D + 2.1D);
      this.bCol = 0.9F + 0.1F * (float)Math.sin((double)f * 6.28D + 4.2D);
      this.quadSize = 0.07F + this.random.nextFloat() * 0.12F;
      this.lifetime = 80 + this.random.nextInt(80);
      this.gravity = -0.004F;
      this.friction = 0.97F;
      this.hasPhysics = true;
      this.alpha = 0.75F;
      this.phase = this.random.nextDouble() * Math.PI * 2.0D;
      ALIVE.incrementAndGet();
   }

   public void tick() {
      super.tick();
      this.xd += Math.sin((double)this.age * 0.15D + this.phase) * 0.0015D;
      this.zd += Math.cos((double)this.age * 0.13D + this.phase) * 0.0015D;
      if ((this.onGround || this.age >= this.lifetime - 1) && this.isAlive()) {
         this.level.addParticle(ParticleTypes.SPLASH, this.x, this.y, this.z, 0.0D, 0.0D, 0.0D);
         this.remove();
      }

   }

   protected int getLightColor(float partialTick) {
      int i = super.getLightColor(partialTick);
      return LightTexture.pack(Math.max(11, LightTexture.block(i)), LightTexture.sky(i));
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
         BubbleParticle bubbleparticle = new BubbleParticle(level, x, y, z, vx, vy, vz);
         bubbleparticle.pickSprite(this.sprites);
         return bubbleparticle;
      }
   }
}
