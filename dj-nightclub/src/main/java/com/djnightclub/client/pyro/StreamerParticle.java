package com.djnightclub.client.pyro;

import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.particles.SimpleParticleType;

public class StreamerParticle extends TextureSheetParticle {
   private static final int[] PALETTE = new int[]{16723285, 16766474, 3199320, 689407, 12540658, 16752394, 6607615, 16777215};
   public static final int MAX_ALIVE = 500;
   private static final AtomicInteger ALIVE = new AtomicInteger();
   private final float spin;
   private final double phase;

   public static boolean canSpawn() {
      return ALIVE.get() < 500;
   }

   public void remove() {
      if (this.isAlive()) {
         ALIVE.decrementAndGet();
      }

      super.remove();
   }

   protected StreamerParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
      super(level, x, y, z, vx, vy, vz);
      this.xd = vx;
      this.yd = vy;
      this.zd = vz;
      int i = PALETTE[this.random.nextInt(PALETTE.length)];
      this.rCol = (float)(i >> 16 & 255) / 255.0F;
      this.gCol = (float)(i >> 8 & 255) / 255.0F;
      this.bCol = (float)(i & 255) / 255.0F;
      this.quadSize = 0.22F + this.random.nextFloat() * 0.12F;
      this.lifetime = 110 + this.random.nextInt(70);
      this.gravity = 0.03F;
      this.friction = 0.9F;
      this.spin = (this.random.nextFloat() - 0.5F) * 0.25F;
      this.phase = this.random.nextDouble() * Math.PI * 2.0D;
      this.roll = this.random.nextFloat() * ((float)Math.PI * 2F);
      this.oRoll = this.roll;
      ALIVE.incrementAndGet();
   }

   public void tick() {
      super.tick();
      this.oRoll = this.roll;
      this.roll += this.spin;
      if (this.yd < 0.0D) {
         this.xd += Math.sin((double)this.age * 0.12D + this.phase) * 0.003D;
         this.zd += Math.cos((double)this.age * 0.1D + this.phase) * 0.003D;
         this.yd = Math.max(this.yd, -0.05D);
      }

      if (this.lifetime - this.age < 20) {
         this.alpha = (float)(this.lifetime - this.age) / 20.0F;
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
         StreamerParticle streamerparticle = new StreamerParticle(level, x, y, z, vx, vy, vz);
         streamerparticle.pickSprite(this.sprites);
         return streamerparticle;
      }
   }
}
