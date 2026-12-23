package com.djnightclub.client.audio;

import com.djnightclub.block.AcousticDoorBlock;
import com.djnightclub.block.entity.ClientTrackedBlockEntities;
import com.djnightclub.block.entity.DJTableBlockEntity;
import com.djnightclub.compat.SubLevels;
import com.djnightclub.config.DJNightclubConfig;
import com.djnightclub.registry.ModBlocks;
import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;

public final class RoomAcoustics {
   static final int RADIUS = 32;
   static final int MAX_CELLS = 24000;
   static final int AIR = 0;
   static final int SOLID = 1;
   static final int ACOUSTIC = 2;
   static final int FRAGILE = 3;
   static final int WATER = 4;
   static final int SOLID_BLOCKS = 5;
   static final int FRAGILE_BLOCKS = 8;
   static final int WATER_BLOCKS = 8;
   private static final double[][] RAYS = new double[][]{{0.0D, 0.0D, 0.0D}, {0.35D, 0.3D, 0.0D}, {-0.35D, -0.3D, 0.0D}, {0.0D, 0.3D, 0.35D}, {0.0D, -0.3D, -0.35D}};
   private static final int SIDE = 65;
   private static final long[] SEEN = new long[4292];
   private static final int[] QUEUE = new int[24008];
   private static int ticks;

   private RoomAcoustics() {
   }

   static float occlusion(RoomAcoustics.Grid g, int sx, int sy, int sz, int px, int py, int pz) {
      float f = blockedRays(g, sx, sy, sz, px, py, pz);
      if (f <= 0.0F) {
         return 0.0F;
      } else {
         boolean flag = Math.abs(px - sx) <= 32 && Math.abs(py - sy) <= 32 && Math.abs(pz - sz) <= 32;
         int i = flag ? openPathDetour(g, sx, sy, sz, px, py, pz) : -1;
         return i >= 0 ? f * Math.min(0.75F, (float)i / 16.0F) : f;
      }
   }

   static float weight(int cell) {
      float f;
      switch (cell) {
         case 1:
            f = 0.2F;
            break;
         case 2:
            f = 1.0F;
            break;
         case 3:
            f = 0.125F;
            break;
         case 4:
            f = 0.125F;
            break;
         default:
            f = 0.0F;
      }

      return f;
   }

   private static float blockedRays(RoomAcoustics.Grid g, int sx, int sy, int sz, int px, int py, int pz) {
      float f = 0.0F;

      for(double[] adouble : RAYS) {
         f += rayBlocked(g, (double)sx + 0.5D + adouble[0], (double)sy + 0.5D + adouble[1], (double)sz + 0.5D + adouble[2], (double)px + 0.5D + adouble[0], (double)py + 0.5D + adouble[1], (double)pz + 0.5D + adouble[2], sx, sy, sz, px, py, pz);
      }

      return f / (float)RAYS.length;
   }

   private static float rayBlocked(RoomAcoustics.Grid g, double x0, double y0, double z0, double x1, double y1, double z1, int sx, int sy, int sz, int px, int py, int pz) {
      double d0 = x1 - x0;
      double d1 = y1 - y0;
      double d2 = z1 - z0;
      double d3 = Math.sqrt(d0 * d0 + d1 * d1 + d2 * d2);
      int i = Math.max(1, (int)Math.ceil(d3 / 0.125D));
      double d4 = d3 / (double)i;
      float f = 0.0F;

      for(int j = 0; j < i; ++j) {
         double d5 = ((double)j + 0.5D) / (double)i;
         int k = (int)Math.floor(x0 + d0 * d5);
         int l = (int)Math.floor(y0 + d1 * d5);
         int i1 = (int)Math.floor(z0 + d2 * d5);
         if ((k != sx || l != sy || i1 != sz) && (k != px || l != py || i1 != pz)) {
            int j1 = g.cell(k, l, i1);
            if (j1 == 2) {
               return 1.0F;
            }

            f = (float)((double)f + (double)weight(j1) * d4);
            if (f >= 0.98F) {
               return 1.0F;
            }
         }
      }

      return f;
   }

   private static int openPathDetour(RoomAcoustics.Grid g, int sx, int sy, int sz, int tx, int ty, int tz) {
      Arrays.fill(SEEN, 0L);
      int i = 0;
      int j = 0;
      QUEUE[j++] = index(0, 0, 0);
      mark(index(0, 0, 0));
      int k = 0;
      int l = 0;
      int i1 = j;
      int j1 = Math.abs(tx - sx) + Math.abs(ty - sy) + Math.abs(tz - sz);

      while(i < j) {
         if (i == i1) {
            ++l;
            i1 = j;
         }

         int k1 = QUEUE[i++];
         int l1 = k1 % 65 - 32;
         int i2 = k1 / 65 % 65 - 32;
         int j2 = k1 / 4225 - 32;
         if (sx + l1 == tx && sy + i2 == ty && sz + j2 == tz) {
            return Math.max(0, l - j1);
         }

         for(int k2 = 0; k2 < 6; ++k2) {
            int l2 = l1 + (k2 == 0 ? 1 : (k2 == 1 ? -1 : 0));
            int i3 = i2 + (k2 == 2 ? 1 : (k2 == 3 ? -1 : 0));
            int j3 = j2 + (k2 == 4 ? 1 : (k2 == 5 ? -1 : 0));
            if (Math.abs(l2) <= 32 && Math.abs(i3) <= 32 && Math.abs(j3) <= 32) {
               int k3 = index(l2, i3, j3);
               if (!seen(k3)) {
                  mark(k3);
                  boolean flag = sx + l2 == tx && sy + i3 == ty && sz + j3 == tz;
                  if ((flag || g.cell(sx + l2, sy + i3, sz + j3) == 0) && k < 24000) {
                     QUEUE[j++] = k3;
                     ++k;
                  }
               }
            }
         }
      }

      return -1;
   }

   private static int index(int lx, int ly, int lz) {
      return lx + 32 + (ly + 32) * 65 + (lz + 32) * 65 * 65;
   }

   private static boolean seen(int i) {
      return (SEEN[i >>> 6] & 1L << (i & 63)) != 0L;
   }

   private static void mark(int i) {
      SEEN[i >>> 6] |= 1L << (i & 63);
   }

   public static void tick() {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.level != null && minecraft.player != null) {
         boolean flag = DJNightclubConfig.ROOM_ACOUSTICS.get();
         ++ticks;
         int i = 0;

         for(DJTableBlockEntity djtableblockentity : ClientTrackedBlockEntities.tables()) {
            TableChannel tablechannel = AudioEngine.get().getChannel(djtableblockentity.getBlockPos());
            if (tablechannel != null) {
               if (!flag) {
                  tablechannel.occlusion = 0.0F;
               } else if ((ticks + i++) % 10 == 0) {
                  BlockPos blockpos = tablechannel.source != null ? tablechannel.source : djtableblockentity.getBlockPos();
                  tablechannel.occlusion = compute(minecraft.level, blockpos, BlockPos.containing(minecraft.player.getEyePosition()));
               }
            }
         }

      }
   }

   private static float compute(Level level, BlockPos table, BlockPos ear) {
      if (SubLevels.active() && SubLevels.renderPose(table, 0.0F) != null) {
         return 0.0F;
      } else {
         BlockPos.MutableBlockPos mutableblockpos = new BlockPos.MutableBlockPos();
         RoomAcoustics.Grid roomacoustics$grid = (x, y, z) -> {
            BlockState blockstate = level.getBlockState(mutableblockpos.set(x, y, z));
            if (blockstate.isAir()) {
               return 0;
            } else if (blockstate.getFluidState().is(FluidTags.WATER)) {
               return 4;
            } else if (!blockstate.is((Block)ModBlocks.ACOUSTIC_PANEL.get()) && !blockstate.is((Block)ModBlocks.ACOUSTIC_PANEL_STAIRS.get())) {
               if (blockstate.is((Block)ModBlocks.ACOUSTIC_PANEL_SLAB.get())) {
                  return blockstate.getValue(SlabBlock.TYPE) == SlabType.DOUBLE ? 2 : 0;
               } else if (blockstate.getBlock() instanceof AcousticDoorBlock) {
                  return blockstate.getValue(AcousticDoorBlock.OPEN) ? 0 : 2;
               } else {
                  boolean flag = blockstate.getSoundType() == SoundType.GLASS || blockstate.is(BlockTags.LEAVES);
                  if (blockstate.isCollisionShapeFullBlock(level, mutableblockpos)) {
                     return flag ? 3 : 1;
                  } else {
                     Block block = blockstate.getBlock();
                     if (!(block instanceof DoorBlock) && !(block instanceof TrapDoorBlock) && !(block instanceof FenceGateBlock)) {
                        return block instanceof IronBarsBlock ? 3 : 0;
                     } else {
                        return blockstate.hasProperty(BlockStateProperties.OPEN) && blockstate.getValue(BlockStateProperties.OPEN) ? 0 : 1;
                     }
                  }
               }
            } else {
               return 2;
            }
         };
         return occlusion(roomacoustics$grid, table.getX(), table.getY(), table.getZ(), ear.getX(), ear.getY(), ear.getZ());
      }
   }

   interface Grid {
      int cell(int var1, int var2, int var3);
   }
}
