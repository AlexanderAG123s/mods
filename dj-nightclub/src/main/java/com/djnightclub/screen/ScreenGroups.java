package com.djnightclub.screen;

import com.djnightclub.block.VideoScreenBlock;
import com.djnightclub.block.entity.VideoScreenBlockEntity;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class ScreenGroups {
   private ScreenGroups() {
   }

   public static Direction right(Direction facing) {
      return facing.getAxis().isVertical() ? Direction.EAST : facing.getCounterClockWise();
   }

   public static Direction up(Direction facing) {
      return facing == Direction.UP ? Direction.NORTH : (facing == Direction.DOWN ? Direction.SOUTH : Direction.UP);
   }

   public static ScreenGroups.Group single(BlockPos pos, Direction facing) {
      return new ScreenGroups.Group(pos, facing, right(facing), up(facing), 1, 1);
   }

   private static int link(BlockGetter level, BlockPos p) {
      BlockEntity blockentity = level.getBlockEntity(p);
      int i;
      if (blockentity instanceof VideoScreenBlockEntity videoscreenblockentity) {
         i = videoscreenblockentity.link();
      } else {
         i = 0;
      }

      return i;
   }

   private static boolean same(BlockGetter level, BlockPos p, Direction facing, int link) {
      BlockState blockstate = level.getBlockState(p);
      return blockstate.getBlock() instanceof VideoScreenBlock && blockstate.getValue(VideoScreenBlock.FACING) == facing && link(level, p) == link;
   }

   public static Map<BlockPos, ScreenGroups.Group> compute(BlockGetter level, BlockPos pos, int maxSize) {
      Map<BlockPos, ScreenGroups.Group> map = new HashMap<>();
      BlockState blockstate = level.getBlockState(pos);
      if (!(blockstate.getBlock() instanceof VideoScreenBlock)) {
         map.put(pos, single(pos, Direction.NORTH));
         return map;
      } else {
         Direction direction = (Direction)blockstate.getValue(VideoScreenBlock.FACING);
         Direction direction1 = right(direction);
         Direction direction2 = up(direction);
         int i = link(level, pos);
         int j = 4096;
         Set<BlockPos> set = new HashSet();
         ArrayDeque<BlockPos> arraydeque = new ArrayDeque();
         set.add(pos.immutable());
         arraydeque.add(pos.immutable());
         boolean flag = false;
         Direction[] adirection = new Direction[]{direction1, direction1.getOpposite(), direction2, direction2.getOpposite()};

         while(!arraydeque.isEmpty()) {
            BlockPos blockpos = (BlockPos)arraydeque.poll();

            for(Direction direction3 : adirection) {
               BlockPos blockpos1 = blockpos.relative(direction3);
               if (!set.contains(blockpos1) && same(level, blockpos1, direction, i)) {
                  if (set.size() >= j) {
                     flag = true;
                     break;
                  }

                  set.add(blockpos1);
                  arraydeque.add(blockpos1);
               }
            }

            if (flag) {
               break;
            }
         }

         if (flag) {
            for(BlockPos blockpos2 : set) {
               map.put(blockpos2, single(blockpos2, direction));
            }

            return map;
         } else {
            Map<Long, BlockPos> map1 = new HashMap<>();

            for(BlockPos blockpos3 : set) {
               map1.put(key(dot(blockpos3, direction1), dot(blockpos3, direction2)), blockpos3);
            }

            List<BlockPos> list = new ArrayList(set);
            list.sort(Comparator.comparingInt((BlockPos p) -> {
               return dot(p, direction2);
            }).thenComparingInt((BlockPos p) -> {
               return dot(p, direction1);
            }));

            for(BlockPos blockpos4 : list) {
               if (!map.containsKey(blockpos4)) {
                  int l1 = dot(blockpos4, direction1);
                  int i2 = dot(blockpos4, direction2);

                  int k;
                  for(k = 1; k < maxSize && free(map1, map, l1 + k, i2); ++k) {
                  }

                  int l;
                  label87:
                  for(l = 1; l < maxSize; ++l) {
                     for(int i1 = l1; i1 < l1 + k; ++i1) {
                        if (!free(map1, map, i1, i2 + l)) {
                           break label87;
                        }
                     }
                  }

                  ScreenGroups.Group screengroups$group = new ScreenGroups.Group(blockpos4, direction, direction1, direction2, k, l);

                  for(int j1 = 0; j1 < k; ++j1) {
                     for(int k1 = 0; k1 < l; ++k1) {
                        map.put((BlockPos)map1.get(key(l1 + j1, i2 + k1)), screengroups$group);
                     }
                  }
               }
            }

            return map;
         }
      }
   }

   public static ScreenGroups.Group find(BlockGetter level, BlockPos pos, int maxSize) {
      ScreenGroups.Group screengroups$group = compute(level, pos, maxSize).get(pos);
      return screengroups$group != null ? screengroups$group : single(pos, Direction.NORTH);
   }

   private static long key(int u, int v) {
      return (long)u << 32 ^ (long)v & 4294967295L;
   }

   private static boolean free(Map<Long, BlockPos> cells, Map<BlockPos, ScreenGroups.Group> taken, int u, int v) {
      BlockPos blockpos = (BlockPos)cells.get(key(u, v));
      return blockpos != null && !taken.containsKey(blockpos);
   }

   private static int dot(BlockPos d, Direction dir) {
      return d.getX() * dir.getStepX() + d.getY() * dir.getStepY() + d.getZ() * dir.getStepZ();
   }

   public static record Group(BlockPos origin, Direction facing, Direction right, Direction up, int width, int height) {
      public boolean isOrigin(BlockPos p) {
         return this.origin.equals(p);
      }

      public List<BlockPos> members() {
         List<BlockPos> list = new ArrayList(this.width * this.height);

         for(int i = 0; i < this.width; ++i) {
            for(int j = 0; j < this.height; ++j) {
               list.add(this.origin.relative(this.right, i).relative(this.up, j));
            }
         }

         return list;
      }
   }
}
