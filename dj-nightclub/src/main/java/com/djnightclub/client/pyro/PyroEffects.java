package com.djnightclub.client.pyro;

import com.djnightclub.block.entity.PyroMachineBlockEntity;
import com.djnightclub.client.audio.AudioAnalysis;
import com.djnightclub.client.lighting.MusicContext;
import com.djnightclub.compat.SubLevels;
import com.djnightclub.config.DJNightclubConfig;
import com.djnightclub.pyro.PyroType;
import com.djnightclub.registry.ModParticles;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class PyroEffects {
   private static final double VISIBLE_RANGE_SQ = 9216.0D;
   private static final int[] FIREWORK_COLORS = new int[]{16723285, 16766474, 3199320, 689407, 12540658, 16752394, 6607615, 16722120};

   private PyroEffects() {
   }

   public static void tick(PyroMachineBlockEntity m) {
      Level level = m.getLevel();
      Minecraft minecraft = Minecraft.getInstance();
      if (level != null && minecraft.player != null) {
         long i = level.getGameTime();
         boolean flag = m.isActive(i);
         if (!flag) {
            m.clientWasActive = false;
         } else if (!(minecraft.player.distanceToSqr(Vec3.atCenterOf(m.getBlockPos())) > 9216.0D)) {
            Direction direction = m.facing();
            Vec3 vec3 = new Vec3((double)direction.getStepX(), (double)direction.getStepY(), (double)direction.getStepZ());
            Vec3 vec31 = Vec3.atCenterOf(m.getBlockPos()).add(vec3.scale(0.55D));
            SubLevels.Pose sublevels$pose = SubLevels.logicalPose(level, m.getBlockPos());
            if (sublevels$pose != null) {
               vec31 = sublevels$pose.point(vec31);
               vec3 = sublevels$pose.direction(vec3);
            }

            RandomSource randomsource = level.random;
            double d0 = DJNightclubConfig.PYRO_PARTICLES.get();
            boolean flag1 = m.pyroType() == PyroType.FLAME || m.pyroType() == PyroType.FIREWORKS;
            if (!flag1 && d0 < 1.0D && randomsource.nextDouble() > d0) {
               m.clientWasActive = true;
            } else {
               switch (m.pyroType()) {
                  case FLAME:
                     flame(level, vec31, vec3, randomsource, i, m);
                     break;
                  case SMOKE:
                     smoke(level, vec31, vec3, randomsource);
                     break;
                  case CONFETTI:
                     confetti(level, vec31, vec3, randomsource);
                     break;
                  case SPARKS:
                     sparks(level, vec31, vec3, randomsource, i, m);
                     break;
                  case STREAMER:
                     streamers(level, vec31, vec3, randomsource, m);
                     break;
                  case BUBBLES:
                     bubbles(level, vec31, vec3, randomsource);
                     break;
                  case FOAM:
                     foam(level, vec31, vec3, randomsource, i, m);
                     break;
                  case CO2:
                     co2(level, vec31, vec3, randomsource, i, m);
                     break;
                  case FIREWORKS:
                     fireworks(level, vec31, vec3, randomsource, i, m);
               }

               m.clientWasActive = true;
            }
         }
      }
   }

   private static void flame(Level level, Vec3 nozzle, Vec3 dir, RandomSource r, long time, PyroMachineBlockEntity m) {
      if (time % 8L == 0L) {
         playSound(level, m, SoundEvents.FIRE_AMBIENT, 1.2F);
      }

      if (!m.clientWasActive) {
         playSound(level, m, SoundEvents.BLAZE_SHOOT, 0.6F);
      }

   }

   private static void smoke(Level level, Vec3 nozzle, Vec3 dir, RandomSource r) {
      for(int i = 0; i < 4 && StageSmokeParticle.canSpawn(); ++i) {
         Vec3 vec3 = jitter(dir, r, 0.3D).scale(0.22D + r.nextDouble() * 0.2D);
         level.addAlwaysVisibleParticle((ParticleOptions)ModParticles.STAGE_SMOKE.get(), true, nozzle.x + (r.nextDouble() - 0.5D) * 0.3D, nozzle.y + (r.nextDouble() - 0.5D) * 0.3D, nozzle.z + (r.nextDouble() - 0.5D) * 0.3D, vec3.x, vec3.y, vec3.z);
      }

   }

   private static void confetti(Level level, Vec3 nozzle, Vec3 dir, RandomSource r) {
      for(int i = 0; i < 10 && ConfettiParticle.canSpawn(); ++i) {
         Vec3 vec3 = jitter(dir, r, 0.45D).scale(0.35D + r.nextDouble() * 0.45D);
         level.addParticle((ParticleOptions)ModParticles.CONFETTI.get(), nozzle.x, nozzle.y, nozzle.z, vec3.x, vec3.y, vec3.z);
      }

   }

   private static void sparks(Level level, Vec3 nozzle, Vec3 dir, RandomSource r, long time, PyroMachineBlockEntity m) {
      for(int i = 0; i < 8 && SparkParticle.canSpawn(); ++i) {
         Vec3 vec3 = jitter(dir, r, 0.12D).scale(0.42D + r.nextDouble() * 0.25D);
         level.addParticle((ParticleOptions)ModParticles.SPARK.get(), nozzle.x, nozzle.y, nozzle.z, vec3.x, vec3.y, vec3.z);
      }

      if (time % 6L == 0L) {
         playSound(level, m, SoundEvents.FIREWORK_ROCKET_TWINKLE, 0.25F);
      }

      if (!m.clientWasActive) {
         playSound(level, m, SoundEvents.FIRECHARGE_USE, 0.4F);
      }

   }

   private static void streamers(Level level, Vec3 nozzle, Vec3 dir, RandomSource r, PyroMachineBlockEntity m) {
      int i = m.clientWasActive ? 2 : 45;

      for(int j = 0; j < i && StreamerParticle.canSpawn(); ++j) {
         Vec3 vec3 = jitter(dir, r, 0.3D).scale(0.5D + r.nextDouble() * 0.6D);
         level.addParticle((ParticleOptions)ModParticles.STREAMER.get(), nozzle.x, nozzle.y, nozzle.z, vec3.x, vec3.y, vec3.z);
      }

      if (!m.clientWasActive) {
         playSound(level, m, SoundEvents.FIREWORK_ROCKET_BLAST, 1.0F);
      }

   }

   private static void bubbles(Level level, Vec3 nozzle, Vec3 dir, RandomSource r) {
      for(int i = 0; i < 3 && BubbleParticle.canSpawn(); ++i) {
         Vec3 vec3 = jitter(dir, r, 0.6D).scale(0.05D + r.nextDouble() * 0.08D);
         level.addParticle((ParticleOptions)ModParticles.BUBBLE.get(), nozzle.x, nozzle.y, nozzle.z, vec3.x, vec3.y + 0.02D, vec3.z);
      }

   }

   private static void foam(Level level, Vec3 nozzle, Vec3 dir, RandomSource r, long time, PyroMachineBlockEntity m) {
      for(int i = 0; i < 6 && FoamParticle.canSpawn(); ++i) {
         Vec3 vec3 = jitter(dir, r, 0.35D).scale(0.3D + r.nextDouble() * 0.25D);
         level.addParticle((ParticleOptions)ModParticles.FOAM.get(), nozzle.x, nozzle.y, nozzle.z, vec3.x, vec3.y, vec3.z);
      }

      if (time % 20L == 0L) {
         playSound(level, m, SoundEvents.SNOW_STEP, 0.6F);
      }

   }

   private static void co2(Level level, Vec3 nozzle, Vec3 dir, RandomSource r, long time, PyroMachineBlockEntity m) {
      for(int i = 0; i < 14 && Co2Particle.canSpawn(); ++i) {
         Vec3 vec3 = jitter(dir, r, 0.07D).scale(0.9D + r.nextDouble() * 0.5D);
         level.addAlwaysVisibleParticle((ParticleOptions)ModParticles.CO2.get(), true, nozzle.x, nozzle.y, nozzle.z, vec3.x, vec3.y, vec3.z);
      }

      if (!m.clientWasActive || time % 10L == 0L) {
         playSound(level, m, SoundEvents.FIRE_EXTINGUISH, !m.clientWasActive ? 1.2F : 0.5F);
      }

   }

   private static void fireworks(Level level, Vec3 nozzle, Vec3 dir, RandomSource r, long time, PyroMachineBlockEntity m) {
      AudioAnalysis audioanalysis = MusicContext.near(m.getBlockPos());
      boolean flag;
      if (!m.clientWasActive) {
         flag = true;
      } else if (!audioanalysis.isSilent()) {
         flag = audioanalysis.beatCount() != m.clientLastBeat;
      } else {
         flag = time % 20L == 0L;
      }

      m.clientLastBeat = audioanalysis.beatCount();

      for(int i = 0; i < 2; ++i) {
         Vec3 vec3 = jitter(dir, r, 0.05D).scale(0.6D);
         level.addParticle(ParticleTypes.FIREWORK, nozzle.x, nozzle.y, nozzle.z, vec3.x * 0.3D, vec3.y * 0.3D, vec3.z * 0.3D);
      }

      if (flag && level instanceof ClientLevel clientlevel) {
         Vec3 vec31 = jitter(dir, r, 0.15D);
         double h = 7.0D + r.nextDouble() * 4.0D;

         for(double at = 1.0D; at < h; at += 0.5D) {
            if (!level.getBlockState(BlockPos.containing(nozzle.add(vec31.scale(at)))).getCollisionShape(level, BlockPos.containing(nozzle.add(vec31.scale(at)))).isEmpty()) {
               h = Math.max(1.5D, at - 1.5D);
               break;
            }
         }

         Vec3 vec32 = nozzle.add(vec31.scale(h));
         int j = FIREWORK_COLORS[r.nextInt(FIREWORK_COLORS.length)];
         int k = FIREWORK_COLORS[r.nextInt(FIREWORK_COLORS.length)];
         CompoundTag fireworksTag = new CompoundTag();
         ListTag explosions = new ListTag();
         CompoundTag exp = new CompoundTag();
         exp.putByte("Type", (byte)r.nextInt(5));
         exp.putIntArray("Colors", new int[]{j, k});
         exp.putIntArray("FadeColors", new int[]{16777215});
         exp.putBoolean("Trail", r.nextBoolean());
         exp.putBoolean("Flicker", r.nextBoolean());
         explosions.add(exp);
         fireworksTag.put("Explosions", explosions);
         clientlevel.createFireworks(vec32.x, vec32.y, vec32.z, 0.0D, 0.0D, 0.0D, fireworksTag);
         playSound(level, m, SoundEvents.FIREWORK_ROCKET_LAUNCH, 0.8F);
      }
   }

   private static Vec3 jitter(Vec3 dir, RandomSource r, double amount) {
      return dir.add((r.nextDouble() - 0.5D) * amount * 2.0D, (r.nextDouble() - 0.5D) * amount * 2.0D, (r.nextDouble() - 0.5D) * amount * 2.0D).normalize();
   }

   private static void playSound(Level level, PyroMachineBlockEntity m, SoundEvent sound, float volume) {
      Vec3 vec3 = SubLevels.toWorld(level, m.getBlockPos());
      level.playLocalSound(vec3.x, vec3.y, vec3.z, sound, SoundSource.BLOCKS, volume, 0.9F + level.random.nextFloat() * 0.2F, false);
   }
}
