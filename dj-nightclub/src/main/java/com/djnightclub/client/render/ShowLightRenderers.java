package com.djnightclub.client.render;

import com.djnightclub.DJNightclub;
import com.djnightclub.block.LedBarBlock;
import com.djnightclub.block.LedScreenBlock;
import com.djnightclub.block.LightPanelBlock;
import com.djnightclub.block.entity.ColoredLightBlockEntity;
import com.djnightclub.block.entity.LedBarBlockEntity;
import com.djnightclub.block.entity.LedScreenBlockEntity;
import com.djnightclub.block.entity.NeonSignBlockEntity;
import com.djnightclub.block.entity.StrobeBlockEntity;
import com.djnightclub.block.entity.WashLightBlockEntity;
import com.djnightclub.client.audio.AudioAnalysis;
import com.djnightclub.client.lighting.MusicContext;
import com.djnightclub.client.lighting.SpotlightAnimator;
import com.djnightclub.light.LedBarPattern;
import com.djnightclub.light.LightColors;
import com.djnightclub.light.ScreenMode;
import com.djnightclub.screen.ScreenGroups;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class ShowLightRenderers {
   private static final ResourceLocation WHITE = DJNightclub.id("textures/block/rgb_torch_head.png");
   private static final ResourceLocation STROBE_FACE = DJNightclub.id("textures/block/strobe_face.png");
   private static final ResourceLocation STROBE_GLOW = DJNightclub.id("textures/block/strobe_glow.png");
   private static final ResourceLocation SCREEN_FACE = DJNightclub.id("textures/block/led_screen_face.png");
   private static final ResourceLocation BAR_LED = DJNightclub.id("textures/block/led_bar_led.png");
   private static final ResourceLocation WASH_HEAD = DJNightclub.id("textures/block/wash_head.png");
   private static final ResourceLocation WASH_LENS = DJNightclub.id("textures/block/wash_lens.png");

   private ShowLightRenderers() {
   }

   static double seconds(ColoredLightBlockEntity be, float partialTick) {
      return be.getLevel() == null ? 0.0D : (double)((float)be.getLevel().getGameTime() + partialTick) / 20.0D;
   }

   static void faceFrame(PoseStack pose, Direction facing) {
      pose.translate(0.5D, 0.5D, 0.5D);
      switch (facing) {
         case UP:
            pose.mulPose(Axis.XP.rotationDegrees(-90.0F));
            break;
         case DOWN:
            pose.mulPose(Axis.XP.rotationDegrees(90.0F));
            break;
         default:
            pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
      }

   }

   static void face(PoseStack.Pose p, VertexConsumer vc, float x0, float y0, float x1, float y1, float z, float r, float g, float b, float a, int light) {
      BoxDrawer.quad(p, vc, x0, y1, z, x0, y0, z, x1, y0, z, x1, y1, z, 0.0F, 0.0F, 1.0F, r, g, b, a, light);
   }

   static float visible(ColoredLightBlockEntity be) {
      float f = be.clientBrightness;
      return f > 0.01F ? 0.35F + 0.65F * Math.min(1.0F, f) : 0.18F;
   }

   public static class LedBar implements BlockEntityRenderer<LedBarBlockEntity> {
      public LedBar(BlockEntityRendererProvider.Context ctx) {
      }

      public void render(LedBarBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight, int overlay) {
         Direction.Axis axis = (Direction.Axis)be.getBlockState().getValue(LedBarBlock.AXIS);
         int i1;
         switch (axis) {
            case X:
               i1 = be.getBlockPos().getX();
               break;
            case Y:
               i1 = be.getBlockPos().getY();
               break;
            case Z:
               i1 = be.getBlockPos().getZ();
               break;
            default:
               throw new IllegalStateException();
         }

         int i = i1;
         boolean flag = be.clientBrightness > 0.01F;
         float f = ShowLightRenderers.visible(be);
         double d0 = ShowLightRenderers.seconds(be, partialTick) * (double)be.getSpeed();
         AudioAnalysis audioanalysis = MusicContext.forLight(be.getBlockPos());
         pose.pushPose();
         pose.translate(0.5D, 0.5D, 0.5D);
         if (axis == net.minecraft.core.Direction.Axis.Y) {
            pose.mulPose(Axis.ZP.rotationDegrees(90.0F));
         }

         if (axis == net.minecraft.core.Direction.Axis.Z) {
            pose.mulPose(Axis.YP.rotationDegrees(-90.0F));
         }

         pose.translate(-0.5D, -0.5D, -0.5D);
         VertexConsumer vertexconsumer = buffers.getBuffer(RenderType.entityCutoutNoCull(ShowLightRenderers.BAR_LED));
         float[] afloat = LightColors.rgbToHsv(rgb(be));

         for(int j = 0; j < 4; ++j) {
            int k = i * 4 + j;
            float f1 = segment(be, k, d0, audioanalysis);
            float f2 = be.clientR;
            float f3 = be.clientG;
            float f4 = be.clientB;
            if (be.pattern() == LedBarPattern.RAINBOW) {
               int l = LightColors.hsvToRgb(afloat[0] + (float)k * 0.06F + (float)(d0 * 0.1D), 1.0F, 1.0F);
               f2 = (float)(l >> 16 & 255) / 255.0F;
               f3 = (float)(l >> 8 & 255) / 255.0F;
               f4 = (float)(l & 255) / 255.0F;
            }

            float f7 = flag ? 0.12F + (f - 0.12F) * f1 : 0.15F;
            float f5 = (float)(j * 4) + 0.5F;
            float f6 = (float)(j * 4) + 3.5F;
            BoxDrawer.box(pose.last(), vertexconsumer, f5, 6.6F, 6.6F, f6, 9.4F, 9.4F, f2 * f7, f3 * f7, f4 * f7, 1.0F, flag && f1 > 0.05F ? 15728880 : packedLight);
         }

         pose.popPose();
      }

      private static int rgb(ColoredLightBlockEntity be) {
         return (int)(be.clientR * 255.0F) << 16 | (int)(be.clientG * 255.0F) << 8 | (int)(be.clientB * 255.0F);
      }

      static float segment(LedBarBlockEntity be, int idx, double sec, AudioAnalysis a) {
         switch (be.pattern()) {
            case CHASE:
               double d6 = (double)Math.floorMod((long)idx - (long)Math.floor(sec * 10.0D), 10);
               return d6 < 1.0D ? 1.0F : (d6 < 3.0D ? 0.45F : 0.05F);
            case BOUNCE:
               double d5 = sec * 6.0D % 32.0D;
               double d1 = d5 < 16.0D ? d5 : 32.0D - d5;
               double d3 = Math.abs((double)Math.floorMod(idx, 16) - d1);
               return (float)Math.max(0.05D, 1.0D - d3 / 2.5D);
            case VU:
               float f1 = a.isSilent() ? 0.0F : Math.min(1.0F, a.level() * 1.4F + a.beatPulse() * 0.25F);
               return Math.floorMod(idx, 8) < Math.round(f1 * 8.0F) ? 1.0F : 0.06F;
            case TWINKLE:
               int i = idx * -1640531535;
               i ^= i >>> 15;
               double d0 = (double)(i & '\uffff') / 65536.0D;
               double d2 = 0.6D + (double)(i >>> 16 & 255) / 255.0D;
               double d4 = 0.5D + 0.5D * Math.sin((sec * d2 * 2.4D + d0) * Math.PI * 2.0D);
               float f = (float)Math.pow(d4, 6.0D);
               return Math.max(0.12F, Math.min(1.0F, f + a.beatPulse() * 0.35F));
            default:
               return 1.0F;
         }
      }
   }

   public static class LedScreen implements BlockEntityRenderer<LedScreenBlockEntity> {
      private static final Map<BlockPos, ShowLightRenderers.LedScreen.CachedWall> WALLS = new HashMap<>();

      public LedScreen(BlockEntityRendererProvider.Context ctx) {
      }

      public void render(LedScreenBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight, int overlay) {
         boolean flag = be.clientBrightness > 0.01F;
         float f = ShowLightRenderers.visible(be);
         int i = flag ? 15728880 : packedLight;
         pose.pushPose();
         ShowLightRenderers.faceFrame(pose, (Direction)be.getBlockState().getValue(LightPanelBlock.FACING));
         float f1 = -0.3625F;
         float f2 = 0.45F;
         ShowLightRenderers.face(pose.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(ShowLightRenderers.SCREEN_FACE)), -f2, -f2, f2, f2, f1, 0.55F, 0.55F, 0.6F, 1.0F, i);
         if (flag) {
            drawContent(be, pose, buffers, f, f1 + 0.003F, f2, ShowLightRenderers.seconds(be, partialTick));
         }

         pose.popPose();
      }

      private static void drawContent(LedScreenBlockEntity be, PoseStack pose, MultiBufferSource buffers, float v, float z, float e, double sec) {
         VertexConsumer vertexconsumer = buffers.getBuffer(RenderType.entityCutoutNoCull(ShowLightRenderers.WHITE));
         AudioAnalysis audioanalysis = MusicContext.forLight(be.getBlockPos());
         float f = be.clientR * v;
         float f1 = be.clientG * v;
         float f2 = be.clientB * v;
         int i = 15728880;
         float f3 = 2.0F * e;
         switch (be.mode()) {
            case SPECTRUM:
            case VU:
               drawMeters(be, audioanalysis, pose, vertexconsumer, v, z, e);
               break;
            case PLASMA:
               int i1 = 8;
               float f5 = f3 / (float)i1;
               float[] afloat = LightColors.rgbToHsv((int)(be.clientR * 255.0F) << 16 | (int)(be.clientG * 255.0F) << 8 | (int)(be.clientB * 255.0F));

               for(int j = 0; j < i1; ++j) {
                  for(int k = 0; k < i1; ++k) {
                     double d0 = (double)(along(be, true) * (long)i1 + (long)j);
                     double d1 = (double)(along(be, false) * (long)i1 + (long)k);
                     double d2 = Math.sin(d0 * 0.35D + sec * 1.3D) + Math.sin(d1 * 0.3D - sec * 1.1D) + Math.sin((d0 + d1) * 0.22D + sec);
                     int l = LightColors.hsvToRgb(afloat[0] + (float)(d2 * 0.08D), 1.0F, 1.0F);
                     float f6 = (float)(0.55D + 0.45D * Math.sin(d2));
                     ShowLightRenderers.face(pose.last(), vertexconsumer, -e + (float)j * f5, -e + (float)k * f5, -e + (float)(j + 1) * f5 - 0.006F, -e + (float)(k + 1) * f5 - 0.006F, z, (float)(l >> 16 & 255) / 255.0F * v * f6, (float)(l >> 8 & 255) / 255.0F * v * f6, (float)(l & 255) / 255.0F * v * f6, 1.0F, i);
                  }
               }
               break;
            case BEAT:
               float f4 = audioanalysis.isSilent() ? 0.15F : 0.12F + 0.88F * audioanalysis.beatPulse();
               ShowLightRenderers.face(pose.last(), vertexconsumer, -e, -e, e, e, z, f * f4, f1 * f4, f2 * f4, 1.0F, i);
               break;
            case SOLID:
               ShowLightRenderers.face(pose.last(), vertexconsumer, -e, -e, e, e, z, f, f1, f2, 1.0F, i);
               break;
            default:
               drawCells(be, audioanalysis, pose, vertexconsumer, v, z, e, sec);
         }

      }

      static ShowLightRenderers.LedScreen.Wall wall(LedScreenBlockEntity be) {
         Level level = be.getLevel();
         long i = level == null ? 0L : level.getGameTime();
         ShowLightRenderers.LedScreen.CachedWall showlightrenderers$ledscreen$cachedwall = WALLS.get(be.getBlockPos());
         if (showlightrenderers$ledscreen$cachedwall != null && i - showlightrenderers$ledscreen$cachedwall.tick() < 20L && i >= showlightrenderers$ledscreen$cachedwall.tick()) {
            return showlightrenderers$ledscreen$cachedwall.wall();
         } else {
            if (WALLS.size() > 8192) {
               WALLS.clear();
            }

            Direction direction = (Direction)be.getBlockState().getValue(LightPanelBlock.FACING);
            Direction direction1 = ScreenGroups.right(direction);
            Direction direction2 = ScreenGroups.up(direction);
            Set<BlockPos> set = new HashSet();
            ArrayDeque<BlockPos> arraydeque = new ArrayDeque();
            set.add(be.getBlockPos());
            arraydeque.add(be.getBlockPos());
            Direction[] adirection = new Direction[]{direction1, direction1.getOpposite(), direction2, direction2.getOpposite()};

            while(!arraydeque.isEmpty() && set.size() < 256 && level != null) {
               BlockPos blockpos = (BlockPos)arraydeque.poll();

               for(Direction direction3 : adirection) {
                  BlockPos blockpos1 = blockpos.relative(direction3);
                  if (!set.contains(blockpos1)) {
                     BlockState blockstate = level.getBlockState(blockpos1);
                     if (blockstate.getBlock() instanceof LedScreenBlock && blockstate.getValue(LightPanelBlock.FACING) == direction) {
                        BlockEntity w = level.getBlockEntity(blockpos1);
                        if (w instanceof LedScreenBlockEntity) {
                           LedScreenBlockEntity ledscreenblockentity = (LedScreenBlockEntity)w;
                           if (ledscreenblockentity.group() == be.group()) {
                              set.add(blockpos1);
                              arraydeque.add(blockpos1);
                           }
                        }
                     }
                  }
               }
            }

            long l = Long.MAX_VALUE;
            long i1 = Long.MIN_VALUE;
            long j1 = Long.MAX_VALUE;
            long k1 = Long.MIN_VALUE;

            for(BlockPos blockpos2 : set) {
               long j = dot(blockpos2, direction1);
               long k = dot(blockpos2, direction2);
               l = Math.min(l, j);
               i1 = Math.max(i1, j);
               j1 = Math.min(j1, k);
               k1 = Math.max(k1, k);
            }

            ShowLightRenderers.LedScreen.Wall showlightrenderers$ledscreen$wall = new ShowLightRenderers.LedScreen.Wall(l, j1, (int)(i1 - l + 1L), (int)(k1 - j1 + 1L));
            ShowLightRenderers.LedScreen.CachedWall showlightrenderers$ledscreen$cachedwall1 = new ShowLightRenderers.LedScreen.CachedWall(showlightrenderers$ledscreen$wall, i);

            for(BlockPos blockpos3 : set) {
               WALLS.put(blockpos3.immutable(), showlightrenderers$ledscreen$cachedwall1);
            }

            return showlightrenderers$ledscreen$wall;
         }
      }

      private static long dot(BlockPos p, Direction d) {
         return (long)p.getX() * (long)d.getStepX() + (long)p.getY() * (long)d.getStepY() + (long)p.getZ() * (long)d.getStepZ();
      }

      private static void drawMeters(LedScreenBlockEntity be, AudioAnalysis a, PoseStack pose, VertexConsumer vc, float v, float z, float e) {
         int i = 8;
         float f = 2.0F * e / (float)i;
         float f1 = be.clientR * v;
         float f2 = be.clientG * v;
         float f3 = be.clientB * v;
         ShowLightRenderers.LedScreen.Wall showlightrenderers$ledscreen$wall = wall(be);
         int j = showlightrenderers$ledscreen$wall.cellsW();
         int k = showlightrenderers$ledscreen$wall.cellsH();
         long l = along(be, true);
         long i1 = along(be, false);
         float[] afloat = a.bands();
         boolean flag = be.mode() == ScreenMode.SPECTRUM;

         for(int j1 = 0; j1 < i; ++j1) {
            int k1 = (int)((l - showlightrenderers$ledscreen$wall.minU()) * (long)i + (long)j1);
            float f4;
            if (flag) {
               int l1 = Math.min(afloat.length - 1, k1 * afloat.length / Math.max(1, j));
               f4 = a.isSilent() ? 0.04F : Mth.clamp(afloat[l1], 0.04F, 1.0F);
            } else {
               f4 = a.isSilent() ? 0.0F : Mth.clamp(k1 < j / 2 ? a.peakL() : a.peakR(), 0.0F, 1.0F);
            }

            int k2 = Math.max(flag ? 1 : 0, Math.round(f4 * (float)k));

            for(int i2 = 0; i2 < i; ++i2) {
               int j2 = (int)((i1 - showlightrenderers$ledscreen$wall.minV()) * (long)i + (long)i2);
               if (j2 < k2) {
                  float f5 = k <= 1 ? 0.0F : (float)j2 / (float)(k - 1);
                  float f6;
                  float f7;
                  float f8;
                  if (flag) {
                     f6 = f1 + (v - f1) * f5 * 0.6F;
                     f7 = f2 + (v - f2) * f5 * 0.2F;
                     f8 = f3 + (v - f3) * f5 * 0.6F;
                  } else {
                     boolean flag1 = f5 >= 0.8F;
                     f6 = flag1 ? v : f1;
                     f7 = flag1 ? v * 0.2F : f2;
                     f8 = flag1 ? v * 0.2F : f3;
                  }

                  ShowLightRenderers.face(pose.last(), vc, -e + (float)j1 * f, -e + (float)i2 * f, -e + (float)(j1 + 1) * f - 0.006F, -e + (float)(i2 + 1) * f - 0.006F, z, f6, f7, f8, 1.0F, 15728880);
               }
            }
         }

      }

      static long along(LedScreenBlockEntity be, boolean right) {
         Direction direction = (Direction)be.getBlockState().getValue(LightPanelBlock.FACING);
         Direction direction1 = right ? ScreenGroups.right(direction) : ScreenGroups.up(direction);
         BlockPos blockpos = be.getBlockPos();
         long i = right ? (long)be.group() * 5L : (long)be.group() * 3L;
         return (long)blockpos.getX() * (long)direction1.getStepX() + (long)blockpos.getY() * (long)direction1.getStepY() + (long)blockpos.getZ() * (long)direction1.getStepZ() + i;
      }

      private static void drawCells(LedScreenBlockEntity be, AudioAnalysis a, PoseStack pose, VertexConsumer vc, float v, float z, float e, double sec) {
         int i = 8;
         float f = 2.0F * e / (float)i;
         float f1 = be.clientR * v;
         float f2 = be.clientG * v;
         float f3 = be.clientB * v;
         float[] afloat = LightColors.rgbToHsv((int)(be.clientR * 255.0F) << 16 | (int)(be.clientG * 255.0F) << 8 | (int)(be.clientB * 255.0F));
         float f4 = a.isSilent() ? 0.25F : Mth.clamp(a.level() * 1.4F, 0.15F, 1.0F);
         long j = along(be, true);
         long k = along(be, false);
         ShowLightRenderers.LedScreen.Wall showlightrenderers$ledscreen$wall = wall(be);
         float[] afloat1 = new float[1];

         for(int l = 0; l < i; ++l) {
            for(int i1 = 0; i1 < i; ++i1) {
               long j1 = j * (long)i + (long)l;
               long k1 = k * (long)i + (long)i1;
               float f5 = be.mode().cell(j1, k1, (int)(j1 - showlightrenderers$ledscreen$wall.minU() * (long)i), (int)(k1 - showlightrenderers$ledscreen$wall.minV() * (long)i), showlightrenderers$ledscreen$wall.cellsW(), showlightrenderers$ledscreen$wall.cellsH(), sec, f4, a.beatCount(), a.isSilent(), afloat1);
               if (!(f5 <= 0.0F)) {
                  float f6 = f1;
                  float f7 = f2;
                  float f8 = f3;
                  if (be.mode() == ScreenMode.RAINBOW) {
                     int l1 = LightColors.hsvToRgb((afloat[0] + afloat1[0]) % 1.0F, 1.0F, 1.0F);
                     f6 = (float)(l1 >> 16 & 255) / 255.0F * v;
                     f7 = (float)(l1 >> 8 & 255) / 255.0F * v;
                     f8 = (float)(l1 & 255) / 255.0F * v;
                  }

                  ShowLightRenderers.face(pose.last(), vc, -e + (float)l * f, -e + (float)i1 * f, -e + (float)(l + 1) * f - 0.006F, -e + (float)(i1 + 1) * f - 0.006F, z, f6 * f5, f7 * f5, f8 * f5, 1.0F, 15728880);
               }
            }
         }

      }

      private static record CachedWall(ShowLightRenderers.LedScreen.Wall wall, long tick) {
      }

      static record Wall(long minU, long minV, int width, int height) {
         int cellsW() {
            return this.width * 8;
         }

         int cellsH() {
            return this.height * 8;
         }
      }
   }

   public static class NeonSign implements BlockEntityRenderer<NeonSignBlockEntity> {
      private final Font font;
      static final int CHAR_W = 6;

      public NeonSign(BlockEntityRendererProvider.Context ctx) {
         this.font = ctx.getFont();
      }

      public void render(NeonSignBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight, int overlay) {
         String s = be.text();
         if (!s.isEmpty()) {
            boolean flag = be.clientBrightness > 0.01F;
            float f = ShowLightRenderers.visible(be);
            String[] astring = split(s);
            float f1 = scale(astring, this.font);
            pose.pushPose();
            ShowLightRenderers.faceFrame(pose, (Direction)be.getBlockState().getValue(LightPanelBlock.FACING));
            pose.translate(0.0F, 0.0F, -0.35625F);
            pose.scale(f1, -f1, f1);
            int i = (int)(be.clientR * 255.0F * f);
            int j = (int)(be.clientG * 255.0F * f);
            int k = (int)(be.clientB * 255.0F * f);
            int l = -16777216 | i << 16 | j << 8 | k;
            int i1 = -16777216 | Math.min(255, i + 150) << 16 | Math.min(255, j + 150) << 8 | Math.min(255, k + 150);
            int j1 = flag ? 15728880 : packedLight;
            float f2 = 10.0F;
            float f3 = (float)(-astring.length) * f2 / 2.0F + 1.0F;

            for(int k1 = 0; k1 < astring.length; ++k1) {
               FormattedCharSequence formattedcharsequence = FormattedCharSequence.forward(astring[k1], Style.EMPTY);
               float f4 = (float)(-this.font.width(astring[k1])) / 2.0F;
               float f5 = f3 + (float)k1 * f2;
               if (flag) {
                  this.font.drawInBatch8xOutline(formattedcharsequence, f4, f5, i1, l, pose.last().pose(), buffers, j1);
               } else {
                  this.font.drawInBatch(astring[k1], f4, f5, -12961212, false, pose.last().pose(), buffers, DisplayMode.POLYGON_OFFSET, 0, j1);
               }
            }

            pose.popPose();
         }
      }

      static float scale(String[] lines, Font font) {
         int i = 1;
         int j = 1;

         for(String s : lines) {
            i = Math.max(i, s.length());
            j = Math.max(j, font.width(s));
         }

         return Math.min(0.88F / (float)Math.max(i * 6, j), 0.8F / (float)lines.length / 9.0F);
      }

      static String[] split(String t) {
         if (t.length() <= 12) {
            return new String[]{t};
         } else {
            int i = t.length() / 2;
            int j = -1;

            for(int k = 0; k < t.length(); ++k) {
               if (t.charAt(k) == ' ' && (j < 0 || Math.abs(k - i) < Math.abs(j - i))) {
                  j = k;
               }
            }

            return j < 0 ? new String[]{t} : new String[]{t.substring(0, j).strip(), t.substring(j + 1).strip()};
         }
      }
   }

   public static class Strobe implements BlockEntityRenderer<StrobeBlockEntity> {
      public Strobe(BlockEntityRendererProvider.Context ctx) {
      }

      public void render(StrobeBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight, int overlay) {
         float f = ShowLightRenderers.visible(be);
         boolean flag = be.clientBrightness > 0.01F;
         int i = flag ? 15728880 : packedLight;
         pose.pushPose();
         ShowLightRenderers.faceFrame(pose, (Direction)be.getBlockState().getValue(LightPanelBlock.FACING));
         float f1 = -0.23124999F;
         ShowLightRenderers.face(pose.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(ShowLightRenderers.STROBE_FACE)), -0.40625F, -0.25F, 0.40625F, 0.25F, f1, be.clientR * f, be.clientG * f, be.clientB * f, 1.0F, i);
         if (be.clientBrightness > 0.6F) {
            float f2 = (be.clientBrightness - 0.6F) / 0.4F;
            ShowLightRenderers.face(pose.last(), buffers.getBuffer(RenderType.entityTranslucentEmissive(ShowLightRenderers.STROBE_GLOW)), -0.75F, -0.6F, 0.75F, 0.6F, f1 + 0.02F, be.clientR, be.clientG, be.clientB, 0.55F * f2, i);
         }

         pose.popPose();
      }
   }

   public static class Wash implements BlockEntityRenderer<WashLightBlockEntity> {
      public Wash(BlockEntityRendererProvider.Context ctx) {
      }

      public AABB getRenderBoundingBox(WashLightBlockEntity be) {
         return be.getRenderBoundingBox();
      }

      public void render(WashLightBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight, int overlay) {
         Direction direction = SpotlightAnimator.axis(be);
         Vec3 vec3 = SpotlightAnimator.direction(be);
         pose.pushPose();
         pose.translate(0.5D + (double)direction.getStepX() * 0.125D, 0.5D + (double)direction.getStepY() * 0.125D, 0.5D + (double)direction.getStepZ() * 0.125D);
         pose.mulPose(SpotlightAnimator.headRotation(be));
         BoxDrawer.box(pose.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(ShowLightRenderers.WASH_HEAD)), -4.0F, -3.0F, -4.0F, 4.0F, 4.0F, 4.0F, 1.0F, 1.0F, 1.0F, 1.0F, packedLight);
         float f = be.clientBrightness > 0.01F ? 0.5F + 0.5F * Math.min(1.0F, be.clientBrightness) : 0.22F;
         BoxDrawer.box(pose.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(ShowLightRenderers.WASH_LENS)), -3.5F, 4.0F, -3.5F, 3.5F, 4.3F, 3.5F, be.clientR * f, be.clientG * f, be.clientB * f, 1.0F, be.clientBrightness > 0.01F ? 15728880 : packedLight);
         pose.popPose();
      }

      public boolean shouldRenderOffScreen(WashLightBlockEntity be) {
         return false;
      }
   }
}
