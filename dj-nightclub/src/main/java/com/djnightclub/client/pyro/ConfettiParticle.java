package com.djnightclub.client.pyro;

import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

public class ConfettiParticle extends TextureSheetParticle {
   public static final int MAX_ALIVE = 1500;
   private static final AtomicInteger ALIVE = new AtomicInteger();
   private static final int[] PALETTE = new int[]{16723285, 16766474, 3199320, 689407, 12540658, 16752394, 6607615, 16777215};
   private final float spin;
   private final double swayPhase;

   protected ConfettiParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
      super(level, x, y, z, vx, vy, vz);
      this.xd = vx;
      this.yd = vy;
      this.zd = vz;
      int i = PALETTE[this.random.nextInt(PALETTE.length)];
      this.rCol = (float)(i >> 16 & 255) / 255.0F;
      this.gCol = (float)(i >> 8 & 255) / 255.0F;
      this.bCol = (float)(i & 255) / 255.0F;
      this.quadSize = 0.06F + this.random.nextFloat() * 0.05F;
      this.lifetime = 70 + this.random.nextInt(50);
      this.gravity = 0.06F;
      this.friction = 0.92F;
      this.spin = (this.random.nextFloat() - 0.5F) * 0.6F;
      this.swayPhase = this.random.nextDouble() * Math.PI * 2.0D;
      this.roll = this.random.nextFloat() * ((float)Math.PI * 2F);
      this.oRoll = this.roll;
      ALIVE.incrementAndGet();
   }

   public static boolean canSpawn() {
      return ALIVE.get() < 1500;
   }

   public void tick() {
      super.tick();
      this.oRoll = this.roll;
      this.roll += this.spin;
      if (this.yd < 0.0D) {
         this.xd += Math.sin((double)this.age * 0.25D + this.swayPhase) * 0.004D;
         this.zd += Math.cos((double)this.age * 0.21D + this.swayPhase) * 0.004D;
         this.yd = Math.max(this.yd, -0.08D);
      }

   }

   public void remove() {
      if (this.isAlive()) {
         ALIVE.decrementAndGet();
      }

      super.remove();
   }

   public ParticleRenderType getRenderType() {
      return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
   }

   public static class Provider implements ParticleProvider<SimpleParticleType> {
      private final SpriteSet sprites;

      public Provider(SpriteSet sprites) {
         this.sprites = sprites;
      }

      public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
         ConfettiParticle confettiparticle = new ConfettiParticle(level, x, y, z, vx, vy, vz);
         confettiparticle.pickSprite(this.sprites);
         return confettiparticle;
      }
   }
}
