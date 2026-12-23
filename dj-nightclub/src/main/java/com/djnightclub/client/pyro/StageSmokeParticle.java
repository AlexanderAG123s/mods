package com.djnightclub.client.pyro;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public class StageSmokeParticle extends TextureSheetParticle {
   public static final int MAX_ALIVE = 900;
   private static final AtomicInteger ALIVE = new AtomicInteger();
   private final SpriteSet sprites;
   private final float baseSize;
   private final float maxAlpha;
   private final double driftX;
   private final double driftZ;

   protected StageSmokeParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
      super(level, x, y, z, vx, vy, vz);
      this.sprites = sprites;
      this.xd = vx;
      this.yd = vy;
      this.zd = vz;
      float f = 0.92F + this.random.nextFloat() * 0.08F;
      this.rCol = f;
      this.gCol = f;
      this.bCol = f;
      this.baseSize = 0.55F + this.random.nextFloat() * 0.45F;
      this.quadSize = this.baseSize * 0.4F;
      this.maxAlpha = 0.42F + this.random.nextFloat() * 0.18F;
      this.alpha = 0.0F;
      this.lifetime = 220 + this.random.nextInt(140);
      this.gravity = 0.0F;
      this.friction = 0.94F;
      this.hasPhysics = true;
      this.driftX = (this.random.nextDouble() - 0.5D) * 0.004D;
      this.driftZ = (this.random.nextDouble() - 0.5D) * 0.004D;
      this.setSize(0.45F, 0.3F);
      this.setSpriteFromAge(sprites);
      ALIVE.incrementAndGet();
   }

   public static boolean canSpawn() {
      return ALIVE.get() < 900;
   }

   public void tick() {
      this.xo = this.x;
      this.yo = this.y;
      this.zo = this.z;
      if (this.age++ >= this.lifetime) {
         this.remove();
      } else {
         float f = (float)this.age / (float)this.lifetime;
         this.alpha = this.maxAlpha * Math.min(1.0F, (float)this.age / 8.0F) * (f > 0.7F ? (1.0F - f) / 0.3F : 1.0F);
         this.quadSize = this.baseSize * (0.4F + 1.6F * (float)Math.sqrt((double)Math.min(1.0F, f * 3.0F)));
         this.yd -= 0.0016D;
         if (this.yd < -0.035D) {
            this.yd = -0.035D;
         }

         this.xd += this.driftX + (this.random.nextDouble() - 0.5D) * 0.003D;
         this.zd += this.driftZ + (this.random.nextDouble() - 0.5D) * 0.003D;
         this.moveWithBlocks(this.xd, this.yd, this.zd);
         if (this.onGround) {
            this.yd = 0.0D;
            this.xd += (this.random.nextDouble() - 0.5D) * 0.006D;
            this.zd += (this.random.nextDouble() - 0.5D) * 0.006D;
            this.xd *= 0.9D;
            this.zd *= 0.9D;
         } else {
            this.xd *= (double)this.friction;
            this.yd *= 0.98D;
            this.zd *= (double)this.friction;
         }

         this.setSpriteFromAge(this.sprites);
      }
   }

   private void moveWithBlocks(double dx, double dy, double dz) {
      Vec3 vec3 = new Vec3(dx, dy, dz);
      Vec3 vec31 = Entity.collideBoundingBox((Entity)null, vec3, this.getBoundingBox(), this.level, List.of());
      if (vec31.lengthSqr() > 0.0D) {
         this.setBoundingBox(this.getBoundingBox().move(vec31));
         this.setLocationFromBoundingbox();
      }

      this.onGround = dy != vec31.y && dy < 0.0D;
      if (dx != vec31.x) {
         this.xd = 0.0D;
      }

      if (dy != vec31.y) {
         this.yd = 0.0D;
      }

      if (dz != vec31.z) {
         this.zd = 0.0D;
      }

   }

   public void remove() {
      if (this.isAlive()) {
         ALIVE.decrementAndGet();
      }

      super.remove();
   }

   public float getQuadSize(float partialTick) {
      return this.quadSize;
   }

   protected int getLightColor(float partialTick) {
      int i = super.getLightColor(partialTick);
      int j = Math.max((i & '\uffff') >> 4, 14);
      return i & -65536 | Mth.clamp(j, 0, 15) << 4;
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
         return new StageSmokeParticle(level, x, y, z, vx, vy, vz, this.sprites);
      }
   }
}
