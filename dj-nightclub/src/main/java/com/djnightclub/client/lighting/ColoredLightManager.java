package com.djnightclub.client.lighting;

import com.djnightclub.block.LightPanelBlock;
import com.djnightclub.block.RgbTorchBlock;
import com.djnightclub.block.RgbWallTorchBlock;
import com.djnightclub.block.entity.ClientTrackedBlockEntities;
import com.djnightclub.block.entity.ColoredLightBlockEntity;
import com.djnightclub.block.entity.DiscoBallBlockEntity;
import com.djnightclub.block.entity.DiscoSpotlightBlockEntity;
import com.djnightclub.block.entity.FloorPadBlockEntity;
import com.djnightclub.block.entity.LaserBlockEntity;
import com.djnightclub.block.entity.PyroMachineBlockEntity;
import com.djnightclub.block.entity.WashLightBlockEntity;
import com.djnightclub.client.GlowSticks;
import com.djnightclub.compat.SubLevels;
import com.djnightclub.config.DJNightclubConfig;
import com.djnightclub.item.GlowStickItem;
import com.djnightclub.light.ColorMode;
import com.djnightclub.light.LightColors;
import com.djnightclub.light.WashPattern;
import com.djnightclub.pyro.PyroType;
import com.djnightclub.registry.ModItems;
import java.util.Arrays;
import java.util.Comparator;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public final class ColoredLightManager {
   public static final int MAX_LIGHTS = 64;
   private static final double HANDHELD_RANGE = 48.0D;
   private static final ColoredLightManager.Light[] POOL = new ColoredLightManager.Light[512];
   private static int count;
   private static final LightAnimator.State STATE = new LightAnimator.State();
   private static final Comparator<ColoredLightManager.Light> BY_DISTANCE = Comparator.comparingDouble((l) -> {
      return l.sortKey;
   });
   private static SubLevels.Pose ship;
   private static float fx;
   private static float fy;
   private static float fz;
   private static double viewHalfAngle;
   private static final double SECONDARY = 1000000.0D;

   private ColoredLightManager() {
   }

   private static double collectRange() {
      return (double)DJNightclubConfig.LIGHT_DISTANCE.get().intValue();
   }

   public static int count() {
      return count;
   }

   public static ColoredLightManager.Light get(int i) {
      return POOL[i];
   }

   public static void update(Camera camera, float partialTick) {
      count = 0;
      Minecraft minecraft = Minecraft.getInstance();
      ClientLevel clientlevel = minecraft.level;
      if (clientlevel != null) {
         Vec3 vec3 = camera.getPosition();
         Vector3f vector3f = camera.getLookVector();
         fx = vector3f.x();
         fy = vector3f.y();
         fz = vector3f.z();
         double d0 = Math.max(1.0D, (double)minecraft.getWindow().getWidth() / (double)Math.max(1, minecraft.getWindow().getHeight()));
         double d1 = Math.toRadians((double)((Integer)minecraft.options.fov().get()).intValue() * 1.15D / 2.0D);
         viewHalfAngle = Math.min(Math.PI, Math.atan(Math.tan(d1) * Math.sqrt(1.0D + d0 * d0)) + Math.toRadians(8.0D));
         double d2 = (double)((float)clientlevel.getGameTime() + partialTick) / 20.0D;
         double d3 = collectRange() * collectRange();

         for(ColoredLightBlockEntity coloredlightblockentity : ClientTrackedBlockEntities.lights()) {
            if (!coloredlightblockentity.isRemoved() && coloredlightblockentity.getLevel() == clientlevel) {
               coloredlightblockentity.clientShip = SubLevels.renderPose(coloredlightblockentity.getBlockPos(), partialTick);
               ship = coloredlightblockentity.clientShip;
               Vec3 vec31 = ship == null ? Vec3.atCenterOf(coloredlightblockentity.getBlockPos()) : ship.point(Vec3.atCenterOf(coloredlightblockentity.getBlockPos()));
               if (!(vec31.distanceToSqr(vec3) > d3)) {
                  LightAnimator.evaluate(coloredlightblockentity, d2, STATE);
                  if (coloredlightblockentity instanceof FloorPadBlockEntity) {
                     FloorPadBlockEntity floorpadblockentity = (FloorPadBlockEntity)coloredlightblockentity;
                     LightAnimator.evaluatePad(floorpadblockentity, d2, STATE);
                  }

                  coloredlightblockentity.clientR = STATE.r;
                  coloredlightblockentity.clientG = STATE.g;
                  coloredlightblockentity.clientB = STATE.b;
                  coloredlightblockentity.clientBrightness = STATE.brightness;
                  if (coloredlightblockentity instanceof LaserBlockEntity) {
                     LaserBlockEntity laserblockentity = (LaserBlockEntity)coloredlightblockentity;
                     SpotlightAnimator.update(laserblockentity, d2, clientlevel);
                     if (!(STATE.brightness <= 0.01F) && laserblockentity.clientBeamLength > 0.0F && laserblockentity.clientBeamLength < (float)DJNightclubConfig.MAX_BEAM_LENGTH.get().intValue() - 0.5F) {
                        Vec3 vec35 = SpotlightAnimator.direction(laserblockentity);
                        secondary(add(SpotlightAnimator.pivot(laserblockentity).add(vec35.scale((double)laserblockentity.clientBeamLength - 0.2D)), vec3, 1.6F, STATE.brightness * 0.7F));
                     }
                  } else if (coloredlightblockentity instanceof FloorPadBlockEntity) {
                     FloorPadBlockEntity floorpadblockentity1 = (FloorPadBlockEntity)coloredlightblockentity;
                     BlockPos blockpos = floorpadblockentity1.getBlockPos();
                     if (Math.floorMod(blockpos.getX(), 3) == 1 && Math.floorMod(blockpos.getZ(), 3) == 1 && STATE.brightness > 0.05F) {
                        add(Vec3.atCenterOf(blockpos).add(0.0D, 0.8D, 0.0D), vec3, floorpadblockentity1.colorRadius(), STATE.brightness * 0.7F);
                     }
                  } else if (coloredlightblockentity instanceof DiscoBallBlockEntity) {
                     DiscoBallBlockEntity discoballblockentity = (DiscoBallBlockEntity)coloredlightblockentity;
                     updateDiscoBall(discoballblockentity, d2, clientlevel);
                     if (!(STATE.brightness <= 0.01F)) {
                        double[] adouble = discoballblockentity.clientSpots;

                        for(int i = 0; i + 2 < adouble.length; i += 3) {
                           if (!Double.isNaN(adouble[i])) {
                              ColoredLightManager.Light coloredlightmanager$light = secondary(add(new Vec3(adouble[i], adouble[i + 1], adouble[i + 2]), vec3, 1.4F, STATE.brightness));
                              if (coloredlightmanager$light != null && discoballblockentity.getColorMode() == ColorMode.CYCLE) {
                                 int j = LightColors.hsvToRgb((float)(d2 * 0.1D + (double)i * 0.07D), 0.8F, 1.0F);
                                 coloredlightmanager$light.r = (float)(j >> 16 & 255) / 255.0F;
                                 coloredlightmanager$light.g = (float)(j >> 8 & 255) / 255.0F;
                                 coloredlightmanager$light.b = (float)(j & 255) / 255.0F;
                              }
                           }
                        }
                     }
                  } else if (coloredlightblockentity instanceof DiscoSpotlightBlockEntity) {
                     DiscoSpotlightBlockEntity discospotlightblockentity = (DiscoSpotlightBlockEntity)coloredlightblockentity;
                     SpotlightAnimator.update(discospotlightblockentity, d2, clientlevel);
                     if (!(STATE.brightness <= 0.01F)) {
                        Vec3 vec32;
                        Vec3 vec33;
                        boolean flag1;
                        label111: {
                           vec32 = SpotlightAnimator.pivot(discospotlightblockentity);
                           vec33 = SpotlightAnimator.direction(discospotlightblockentity);
                           secondary(add(vec32.add(vec33.scale(0.6D)), vec3, 2.5F, STATE.brightness * 0.8F));
                           if (discospotlightblockentity instanceof WashLightBlockEntity) {
                              WashLightBlockEntity washlightblockentity = (WashLightBlockEntity)discospotlightblockentity;
                              if (washlightblockentity.pattern() != WashPattern.WASH) {
                                 flag1 = true;
                                 break label111;
                              }
                           }

                           flag1 = false;
                        }

                        boolean flag = flag1;
                        if (!flag && discospotlightblockentity.clientBeamLength > 0.0F && discospotlightblockentity.clientBeamLength < (float)DJNightclubConfig.MAX_BEAM_LENGTH.get().intValue() - 0.5F) {
                           double d4 = (double)discospotlightblockentity.clientBeamLength;
                           float f = (float)(Math.tan(Math.toRadians((double)discospotlightblockentity.getBeamWidth())) * d4) * 1.6F + 1.2F;
                           Vec3 vec34 = vec32.add(vec33.scale(0.45D + d4 - 0.35D));
                           add(vec34, vec3, Math.min(f, 10.0F), STATE.brightness * 1.1F);
                        }
                     }
                  } else if (!(STATE.brightness <= 0.01F)) {
                     add(emissionPoint(coloredlightblockentity), vec3, coloredlightblockentity.colorRadius(), STATE.brightness);
                  }
               }
            }
         }

         ship = null;
         if (DJNightclubConfig.HANDHELD_LIGHTS.get()) {
            collectHandheld(minecraft, clientlevel, vec3, d2, partialTick);
         }

         collectFlames(clientlevel, vec3, d2, partialTick);
         ship = null;
         if (count > 1) {
            Arrays.sort(POOL, 0, count, BY_DISTANCE);
         }

      }
   }

   public static float discoBallAngle(DiscoBallBlockEntity ball, double seconds) {
      return (float)(seconds * (double)ball.getSpeed() * 40.0D % 360.0D);
   }

   private static void updateDiscoBall(DiscoBallBlockEntity ball, double seconds, ClientLevel level) {
      long i = level.getGameTime();
      if (i != ball.clientLastRaycast) {
         ball.clientLastRaycast = i;
         int j = ball.spots();
         if (ball.clientSpots.length != j * 3) {
            ball.clientSpots = new double[j * 3];
         }

         Vec3 vec3 = Vec3.atCenterOf(ball.getBlockPos()).add(0.0D, -0.25D, 0.0D);
         double d0 = Math.toRadians((double)discoBallAngle(ball, seconds));

         for(int k = 0; k < j; ++k) {
            double d1 = d0 + (double)k * 2.39996D;
            double d2 = Math.toRadians(-70.0D + 85.0D * ((double)k * 0.618034D % 1.0D));
            Vec3 vec31 = new Vec3(Math.cos(d2) * Math.cos(d1), Math.sin(d2), Math.cos(d2) * Math.sin(d1));
            float f = SpotlightAnimator.clip(level, vec3.add(vec31.scale(0.4D)), vec31, 24.0F);
            if (f >= 23.5F) {
               ball.clientSpots[k * 3] = Double.NaN;
            } else {
               Vec3 vec32 = vec3.add(vec31.scale(0.4D + (double)f - 0.15D));
               ball.clientSpots[k * 3] = vec32.x;
               ball.clientSpots[k * 3 + 1] = vec32.y;
               ball.clientSpots[k * 3 + 2] = vec32.z;
            }
         }

      }
   }

   private static void collectFlames(ClientLevel level, Vec3 cam, double seconds, float partialTick) {
      long i = level.getGameTime();

      for(PyroMachineBlockEntity pyromachineblockentity : ClientTrackedBlockEntities.pyro()) {
         if (!pyromachineblockentity.isRemoved() && pyromachineblockentity.getLevel() == level && pyromachineblockentity.pyroType() == PyroType.FLAME && pyromachineblockentity.isActive(i)) {
            ship = SubLevels.renderPose(pyromachineblockentity.getBlockPos(), partialTick);
            Direction direction = pyromachineblockentity.facing();

            for(int j = 0; j < 2; ++j) {
               double d0 = j == 0 ? 2.0D : 4.6D;
               Vec3 vec3 = Vec3.atCenterOf(pyromachineblockentity.getBlockPos()).add((double)direction.getStepX() * d0, (double)direction.getStepY() * d0, (double)direction.getStepZ() * d0);
               if (!(SubLevels.Pose.point(ship, vec3).distanceToSqr(cam) > collectRange() * collectRange())) {
                  float f = 0.8F + 0.2F * (float)Math.sin(seconds * (double)(29 + j * 7) + (double)pyromachineblockentity.getBlockPos().asLong());
                  ColoredLightManager.Light coloredlightmanager$light = add(vec3, cam, 11.0F, 1.4F * f);
                  if (coloredlightmanager$light != null) {
                     coloredlightmanager$light.r = 1.0F;
                     coloredlightmanager$light.g = 0.42F + 0.06F * (float)j;
                     coloredlightmanager$light.b = 0.06F;
                  }
               }
            }
         }
      }

   }

   private static Vec3 emissionPoint(ColoredLightBlockEntity light) {
      BlockState blockstate = light.getBlockState();
      Vec3 vec3 = Vec3.atCenterOf(light.getBlockPos());
      if (blockstate.getBlock() instanceof RgbWallTorchBlock) {
         Direction direction1 = ((Direction)blockstate.getValue(WallTorchBlock.FACING)).getOpposite();
         return vec3.add((double)direction1.getStepX() * 0.27D, 0.42D, (double)direction1.getStepZ() * 0.27D);
      } else if (blockstate.getBlock() instanceof RgbTorchBlock) {
         return vec3.add(0.0D, 0.15D, 0.0D);
      } else if (blockstate.getBlock() instanceof LightPanelBlock) {
         Direction direction = (Direction)blockstate.getValue(LightPanelBlock.FACING);
         return vec3.add((double)direction.getStepX() * -0.2D, (double)direction.getStepY() * -0.2D, (double)direction.getStepZ() * -0.2D);
      } else {
         return vec3;
      }
   }

   private static void collectHandheld(Minecraft mc, ClientLevel level, Vec3 cam, double seconds, float partialTick) {
      for(Player player : level.players()) {
         if (!player.isSpectator() && !(player.distanceToSqr(cam) > 2304.0D)) {
            ItemStack itemstack = player.getMainHandItem().getItem() instanceof GlowStickItem ? player.getMainHandItem() : (player.getOffhandItem().getItem() instanceof GlowStickItem ? player.getOffhandItem() : ItemStack.EMPTY);
            if (!itemstack.isEmpty()) {
               Vec3 vec31 = player.getEyePosition(partialTick).add(player.getViewVector(partialTick).scale(0.5D)).add(0.0D, -0.25D, 0.0D);
               int j = GlowSticks.lightColor(itemstack);
               ColoredLightManager.Light coloredlightmanager$light1 = add(vec31, cam, 6.0F, 0.75F);
               if (coloredlightmanager$light1 != null) {
                  coloredlightmanager$light1.r = (float)(j >> 16 & 255) / 255.0F;
                  coloredlightmanager$light1.g = (float)(j >> 8 & 255) / 255.0F;
                  coloredlightmanager$light1.b = (float)(j & 255) / 255.0F;
               }
            } else if (isLightItem(player.getMainHandItem()) || isLightItem(player.getOffhandItem())) {
               Vec3 vec3 = player.getEyePosition(partialTick).add(player.getViewVector(partialTick).scale(0.4D)).add(0.0D, -0.35D, 0.0D);
               float f = (float)((seconds * 0.05D + (double)player.getId() * 0.17D) % 1.0D);
               int i = LightColors.hsvToRgb(f, 1.0F, 1.0F);
               ColoredLightManager.Light coloredlightmanager$light = add(vec3, cam, 5.0F, 0.6F);
               if (coloredlightmanager$light != null) {
                  coloredlightmanager$light.r = (float)(i >> 16 & 255) / 255.0F;
                  coloredlightmanager$light.g = (float)(i >> 8 & 255) / 255.0F;
                  coloredlightmanager$light.b = (float)(i & 255) / 255.0F;
               }
            }
         }
      }

   }

   private static boolean isLightItem(ItemStack stack) {
      if (stack.isEmpty()) {
         return false;
      } else {
         Item item = stack.getItem();
         return item == ModItems.RGB_TORCH.get() || item == ModItems.RGB_LAMP.get() || item == ModItems.LIGHT_PANEL.get() || item == ModItems.FLOOR_PAD.get();
      }
   }

   private static boolean visible(double x, double y, double z, float radius) {
      double d0 = Math.sqrt(x * x + y * y + z * z);
      if (d0 <= (double)radius + 0.5D) {
         return true;
      } else {
         double d1 = Mth.clamp((x * (double)fx + y * (double)fy + z * (double)fz) / d0, -1.0D, 1.0D);
         return Math.acos(d1) <= viewHalfAngle + Math.asin(Math.min(1.0D, (double)radius / d0));
      }
   }

   private static ColoredLightManager.Light secondary(ColoredLightManager.Light l) {
      if (l != null) {
         l.sortKey += 1000000.0D;
      }

      return l;
   }

   private static ColoredLightManager.Light add(Vec3 worldPos, Vec3 cam, float radius, float intensity) {
      if (count >= POOL.length) {
         return null;
      } else {
         if (ship != null) {
            worldPos = ship.point(worldPos);
         }

         double d0 = worldPos.x - cam.x;
         double d1 = worldPos.y - cam.y;
         double d2 = worldPos.z - cam.z;
         if (!visible(d0, d1, d2, radius)) {
            return null;
         } else {
            ColoredLightManager.Light coloredlightmanager$light = POOL[count++];
            coloredlightmanager$light.x = (float)d0;
            coloredlightmanager$light.y = (float)d1;
            coloredlightmanager$light.z = (float)d2;
            coloredlightmanager$light.radius = radius;
            coloredlightmanager$light.r = STATE.r;
            coloredlightmanager$light.g = STATE.g;
            coloredlightmanager$light.b = STATE.b;
            coloredlightmanager$light.intensity = intensity;
            double d3 = Math.sqrt((double)(coloredlightmanager$light.x * coloredlightmanager$light.x + coloredlightmanager$light.y * coloredlightmanager$light.y + coloredlightmanager$light.z * coloredlightmanager$light.z));
            coloredlightmanager$light.sortKey = Math.max(0.0D, d3 - (double)radius);
            return coloredlightmanager$light;
         }
      }
   }

   public static void clear() {
      count = 0;
   }

   static {
      for(int i = 0; i < POOL.length; ++i) {
         POOL[i] = new ColoredLightManager.Light();
      }

      viewHalfAngle = Math.PI;
   }

   public static final class Light {
      public float x;
      public float y;
      public float z;
      public float radius;
      public float r;
      public float g;
      public float b;
      public float intensity;
      double sortKey;
   }
}
