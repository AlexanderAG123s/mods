package com.djnightclub.command;

import com.djnightclub.block.DJTableBlock;
import com.djnightclub.block.DiscoBallBlock;
import com.djnightclub.block.DiscoSpotlightBlock;
import com.djnightclub.block.FloorPadBlock;
import com.djnightclub.block.LaserBlock;
import com.djnightclub.block.LightControllerBlock;
import com.djnightclub.block.LightPanelBlock;
import com.djnightclub.block.PyroControllerBlock;
import com.djnightclub.block.PyroMachineBlock;
import com.djnightclub.block.RgbLampBlock;
import com.djnightclub.block.RgbTorchBlock;
import com.djnightclub.block.RgbWallTorchBlock;
import com.djnightclub.block.SpeakerBlock;
import com.djnightclub.block.TrussBlock;
import com.djnightclub.block.entity.ColoredLightBlockEntity;
import com.djnightclub.block.entity.DiscoSpotlightBlockEntity;
import com.djnightclub.block.entity.LaserBlockEntity;
import com.djnightclub.light.ColorMode;
import com.djnightclub.light.LightGroupService;
import com.djnightclub.light.MovePattern;
import com.djnightclub.light.MovementMode;
import com.djnightclub.registry.ModBlocks;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class DemoStage {
   public static final int HALF = 7;
   public static final int HEIGHT = 7;

   private DemoStage() {
   }

   public static BlockPos build(ServerLevel level, BlockPos center) {
      BlockState blockstate = Blocks.WHITE_CONCRETE.defaultBlockState();
      BlockState blockstate1 = Blocks.SMOOTH_QUARTZ.defaultBlockState();

      for(int i = -7; i <= 7; ++i) {
         for(int j = -7; j <= 7; ++j) {
            for(int k = -1; k <= 7; ++k) {
               BlockPos blockpos = center.offset(i, k, j);
               boolean flag = k == -1 || k == 7 || Math.abs(i) == 7 || Math.abs(j) == 7;
               level.setBlock(blockpos, flag ? (k == -1 ? blockstate1 : blockstate) : Blocks.AIR.defaultBlockState(), 18);
            }
         }
      }

      BlockPos blockpos1 = center.offset(0, 0, -4);
      level.setBlock(blockpos1, (BlockState)((DJTableBlock)ModBlocks.DJ_TABLE.get()).defaultBlockState().setValue(DJTableBlock.FACING, Direction.SOUTH), 3);
      level.setBlock(blockpos1.east(2), (BlockState)((LightControllerBlock)ModBlocks.LIGHT_CONTROLLER.get()).defaultBlockState().setValue(LightControllerBlock.FACING, Direction.SOUTH), 3);
      lamp(level, center.offset(-5, 0, -5), 16719904);
      lamp(level, center.offset(5, 0, -5), 2162496);
      lamp(level, center.offset(-5, 0, 5), 2117887);
      lamp(level, center.offset(5, 0, 5), 10494207);
      wallTorch(level, center.offset(-6, 2, 0), Direction.EAST, 58879);
      wallTorch(level, center.offset(6, 2, 0), Direction.WEST, 16744464);
      torch(level, blockpos1.west(2), 16720072);
      BlockPos blockpos2 = center.offset(0, 6, 1);
      level.setBlock(blockpos2, (BlockState)((LightPanelBlock)ModBlocks.LIGHT_PANEL.get()).defaultBlockState().setValue(LightPanelBlock.FACING, Direction.DOWN), 3);
      configure(level, blockpos2, 16764960, 60, ColorMode.FIXED);
      spot(level, center.offset(-3, 6, -2), true, 16720072, MovePattern.CIRCLE);
      spot(level, center.offset(3, 6, -2), true, 58879, MovePattern.FIGURE_EIGHT);
      spot(level, center.offset(-3, 0, 2), false, 2162496, MovePattern.SWEEP);
      spot(level, center.offset(3, 0, 2), false, 2117887, MovePattern.WAVE);
      wallSpot(level, center.offset(-6, 4, 3), Direction.EAST, 16744464);
      wallSpot(level, center.offset(6, 4, 3), Direction.WEST, 10494207);

      for(int j1 = -7; j1 <= 7; ++j1) {
         for(int j2 = 0; j2 < 7; ++j2) {
            set(level, center.offset(j1, j2, -7), ((Block)ModBlocks.ACOUSTIC_PANEL.get()).defaultBlockState());
         }
      }

      for(int k1 = -6; k1 < 7; ++k1) {
         for(int k2 = -6; k2 < 7; ++k2) {
            set(level, center.offset(k1, -1, k2), ((Block)ModBlocks.DISCO_TILE_CHECKER.get()).defaultBlockState());
         }
      }

      for(int l1 = -2; l1 <= 2; ++l1) {
         for(int l2 = -1; l2 <= 3; ++l2) {
            BlockPos blockpos3 = center.offset(l1, -1, l2);
            set(level, blockpos3, ((FloorPadBlock)ModBlocks.FLOOR_PAD.get()).defaultBlockState());
            configure(level, blockpos3, 16720072, 90, ColorMode.CYCLE);
         }
      }

      laser(level, center.offset(-2, 4, -6), Direction.SOUTH, 2162496);
      laser(level, center.offset(2, 4, -6), Direction.SOUTH, 16719904);
      laser(level, center.offset(0, 6, 3), Direction.DOWN, 58879);
      set(level, center.offset(0, 6, 0), ((DiscoBallBlock)ModBlocks.DISCO_BALL.get()).defaultBlockState());

      for(int i2 = -6; i2 < 7; ++i2) {
         set(level, center.offset(i2, 6, -3), (BlockState)((TrussBlock)ModBlocks.TRUSS.get()).defaultBlockState().setValue(RotatedPillarBlock.AXIS, Axis.X));
      }

      for(int l : new int[]{-1, 1}) {
         for(int i1 = 0; i1 <= 1; ++i1) {
            set(level, blockpos1.offset(l, i1, -1), (BlockState)((SpeakerBlock)ModBlocks.SPEAKER.get()).defaultBlockState().setValue(SpeakerBlock.FACING, Direction.SOUTH));
         }
      }

      pyro(level, center.offset(-6, 0, -3), (Block)ModBlocks.FLAME_MACHINE.get(), Direction.UP);
      pyro(level, center.offset(6, 0, -3), (Block)ModBlocks.FLAME_MACHINE.get(), Direction.UP);
      pyro(level, center.offset(-4, 0, -6), (Block)ModBlocks.SMOKE_MACHINE.get(), Direction.SOUTH);
      pyro(level, center.offset(2, 6, 3), (Block)ModBlocks.CONFETTI_MACHINE.get(), Direction.DOWN);
      set(level, blockpos1.west(3), (BlockState)((PyroControllerBlock)ModBlocks.PYRO_CONTROLLER.get()).defaultBlockState().setValue(PyroControllerBlock.FACING, Direction.SOUTH));
      LightGroupService.ensureNumbers(level, blockpos1.east(2));
      return blockpos1;
   }

   public static void placePlayer(ServerPlayer player, ServerLevel level, BlockPos center) {
      level.setDayTime(18000L);
      player.teleportTo(level, (double)center.getX() + 0.5D, (double)center.getY(), (double)center.getZ() + 4.5D, Set.of(), 180.0F, 5.0F);
   }

   private static void set(ServerLevel level, BlockPos pos, BlockState state) {
      level.setBlock(pos, state, 3);
   }

   private static void laser(ServerLevel level, BlockPos pos, Direction facing, int color) {
      set(level, pos, (BlockState)((LaserBlock)ModBlocks.LASER.get()).defaultBlockState().setValue(LaserBlock.FACING, facing));
      BlockEntity blockentity = level.getBlockEntity(pos);
      if (blockentity instanceof LaserBlockEntity laserblockentity) {
         laserblockentity.setColor(color);
         laserblockentity.setMovementMode(MovementMode.AUTO);
         laserblockentity.setPattern(MovePattern.SWEEP);
         laserblockentity.commit();
      }

   }

   private static void pyro(ServerLevel level, BlockPos pos, Block block, Direction facing) {
      set(level, pos, (BlockState)block.defaultBlockState().setValue(PyroMachineBlock.FACING, facing));
   }

   private static void lamp(ServerLevel level, BlockPos pos, int color) {
      level.setBlock(pos, ((RgbLampBlock)ModBlocks.RGB_LAMP.get()).defaultBlockState(), 3);
      configure(level, pos, color, 90, ColorMode.FIXED);
   }

   private static void torch(ServerLevel level, BlockPos pos, int color) {
      level.setBlock(pos, ((RgbTorchBlock)ModBlocks.RGB_TORCH.get()).defaultBlockState(), 3);
      configure(level, pos, color, 80, ColorMode.FIXED);
   }

   private static void wallTorch(ServerLevel level, BlockPos pos, Direction facing, int color) {
      level.setBlock(pos, (BlockState)((RgbWallTorchBlock)ModBlocks.RGB_WALL_TORCH.get()).defaultBlockState().setValue(WallTorchBlock.FACING, facing), 3);
      configure(level, pos, color, 80, ColorMode.FIXED);
   }

   private static void wallSpot(ServerLevel level, BlockPos pos, Direction facing, int color) {
      spot(level, pos, facing, color, MovePattern.SWEEP);
      BlockEntity blockentity = level.getBlockEntity(pos);
      if (blockentity instanceof DiscoSpotlightBlockEntity discospotlightblockentity) {
         discospotlightblockentity.setMovementMode(MovementMode.STATIC);
         discospotlightblockentity.setPan(facing.toYRot());
         discospotlightblockentity.setTilt(-45.0F);
         discospotlightblockentity.commit();
      }

   }

   private static void spot(ServerLevel level, BlockPos pos, boolean hanging, int color, MovePattern pattern) {
      spot(level, pos, hanging ? Direction.DOWN : Direction.UP, color, pattern);
   }

   private static void spot(ServerLevel level, BlockPos pos, Direction facing, int color, MovePattern pattern) {
      level.setBlock(pos, (BlockState)((DiscoSpotlightBlock)ModBlocks.DISCO_SPOTLIGHT.get()).defaultBlockState().setValue(DiscoSpotlightBlock.FACING, facing), 3);
      BlockEntity blockentity = level.getBlockEntity(pos);
      if (blockentity instanceof DiscoSpotlightBlockEntity discospotlightblockentity) {
         discospotlightblockentity.setColor(color);
         discospotlightblockentity.setIntensity(90);
         discospotlightblockentity.setColorMode(ColorMode.FIXED);
         discospotlightblockentity.setMovementMode(MovementMode.AUTO);
         discospotlightblockentity.setPattern(pattern);
         discospotlightblockentity.setTilt(40.0F);
         discospotlightblockentity.setBeamWidth(7.0F);
         discospotlightblockentity.commit();
      }

   }

   private static void configure(ServerLevel level, BlockPos pos, int color, int intensity, ColorMode mode) {
      BlockEntity blockentity = level.getBlockEntity(pos);
      if (blockentity instanceof ColoredLightBlockEntity coloredlightblockentity) {
         coloredlightblockentity.setColor(color);
         coloredlightblockentity.setIntensity(intensity);
         coloredlightblockentity.setColorMode(mode);
         coloredlightblockentity.setOn(true);
         coloredlightblockentity.commit();
      }

   }
}
