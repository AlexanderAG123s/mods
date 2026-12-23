package com.djnightclub.block.entity;

import com.djnightclub.block.VideoScreenBlock;
import com.djnightclub.config.DJNightclubConfig;
import com.djnightclub.registry.ModBlockEntities;
import com.djnightclub.screen.ScreenContent;
import com.djnightclub.screen.ScreenGroups;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class VideoScreenBlockEntity extends SyncedBlockEntity {
   private ScreenContent content = ScreenContent.DEFAULT;
   private int link;
   private static volatile int generation;
   private ScreenGroups.Group cachedGroup;
   private int cachedGeneration = -1;

   public VideoScreenBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ModBlockEntities.VIDEO_SCREEN.get(), pos, state);
   }

   public ScreenContent content() {
      return this.content;
   }

   public ScreenContent groupContent() {
      if (this.level == null) {
         return this.content;
      } else {
         BlockPos blockpos = this.group().origin();
         if (!blockpos.equals(this.worldPosition)) {
            BlockEntity blockentity = this.level.getBlockEntity(blockpos);
            if (blockentity instanceof VideoScreenBlockEntity) {
               VideoScreenBlockEntity videoscreenblockentity = (VideoScreenBlockEntity)blockentity;
               return videoscreenblockentity.content;
            }
         }

         return this.content;
      }
   }

   public void setContent(ScreenContent c) {
      this.content = c;
      this.sync();
   }

   public int link() {
      return this.link;
   }

   public void setLink(int link) {
      if (this.link != link) {
         this.link = link;
         ++generation;
         this.sync();
      }
   }

   public static int generation() {
      return generation;
   }

   public void onLoad() {
      super.onLoad();
      ++generation;
   }

   public void setRemoved() {
      super.setRemoved();
      ++generation;
   }

   public static int maxSize() {
      return DJNightclubConfig.SCREEN_MAX_SIZE.get();
   }

   public ScreenGroups.Group group() {
      if (this.level == null) {
         return ScreenGroups.single(this.worldPosition, Direction.NORTH);
      } else {
         int i = generation;
         if (this.cachedGroup != null && this.cachedGeneration == i) {
            return this.cachedGroup;
         } else {
            Map<BlockPos, ScreenGroups.Group> map = ScreenGroups.compute(this.level, this.worldPosition, maxSize());

            for(Map.Entry<BlockPos, ScreenGroups.Group> entry : map.entrySet()) {
               BlockEntity blockentity = this.level.getBlockEntity((BlockPos)entry.getKey());
               if (blockentity instanceof VideoScreenBlockEntity) {
                  VideoScreenBlockEntity videoscreenblockentity = (VideoScreenBlockEntity)blockentity;
                  videoscreenblockentity.cachedGroup = entry.getValue();
                  videoscreenblockentity.cachedGeneration = i;
               }
            }

            ScreenGroups.Group screengroups$group = map.get(this.worldPosition);
            if (screengroups$group == null) {
               screengroups$group = ScreenGroups.single(this.worldPosition, Direction.NORTH);
            }

            this.cachedGroup = screengroups$group;
            this.cachedGeneration = i;
            return screengroups$group;
         }
      }
   }

   public void onPlaced(boolean alone, @Nullable Vec3 eye, @Nullable Vec3 look) {
      if (this.level != null && !this.level.isClientSide) {
         Direction direction = (Direction)this.getBlockState().getValue(VideoScreenBlock.FACING);
         Direction direction1 = ScreenGroups.right(direction);
         Direction direction2 = ScreenGroups.up(direction);
         List<VideoScreenBlockEntity> list = new ArrayList();
         List<Direction> list1 = new ArrayList();
         if (!alone) {
            for(Direction direction3 : new Direction[]{direction2.getOpposite(), direction1.getOpposite(), direction1, direction2}) {
               BlockEntity g = this.level.getBlockEntity(this.worldPosition.relative(direction3));
               if (g instanceof VideoScreenBlockEntity) {
                  VideoScreenBlockEntity videoscreenblockentity = (VideoScreenBlockEntity)g;
                  if (videoscreenblockentity.getBlockState().getValue(VideoScreenBlock.FACING) == direction) {
                     list.add(videoscreenblockentity);
                     list1.add(direction3);
                  }
               }
            }
         }

         if (list.isEmpty()) {
            this.setLink(this.freshLink(direction));
         } else {
            int i = this.aimedSide(list1, direction, eye, look);
            VideoScreenBlockEntity videoscreenblockentity3 = (VideoScreenBlockEntity)list.get(i);
            ScreenContent screencontent = videoscreenblockentity3.content();
            Set<BlockPos> set = this.piece(videoscreenblockentity3.getBlockPos(), direction, videoscreenblockentity3.link);
            int j = videoscreenblockentity3.link;

            for(VideoScreenBlockEntity videoscreenblockentity1 : list) {
               if (videoscreenblockentity1 != videoscreenblockentity3 && videoscreenblockentity1.link == j && !set.contains(videoscreenblockentity1.getBlockPos())) {
                  j = this.freshLink(direction);

                  for(BlockPos blockpos : set) {
                     BlockEntity blockentity1 = this.level.getBlockEntity(blockpos);
                     if (blockentity1 instanceof VideoScreenBlockEntity) {
                        VideoScreenBlockEntity videoscreenblockentity2 = (VideoScreenBlockEntity)blockentity1;
                        videoscreenblockentity2.setLink(j);
                     }
                  }
                  break;
               }
            }

            ScreenGroups.Group screengroups$group;
            ScreenContent screencontent2;
            label64: {
               this.setLink(j);
               screengroups$group = this.group();
               if (!screengroups$group.origin().equals(this.worldPosition)) {
                  BlockEntity blockentity2 = this.level.getBlockEntity(screengroups$group.origin());
                  if (blockentity2 instanceof VideoScreenBlockEntity) {
                     VideoScreenBlockEntity videoscreenblockentity4 = (VideoScreenBlockEntity)blockentity2;
                     screencontent2 = videoscreenblockentity4.content();
                     break label64;
                  }
               }

               screencontent2 = screencontent;
            }

            ScreenContent screencontent1 = screencontent2;
            if (screencontent1.equals(ScreenContent.DEFAULT)) {
               screencontent1 = screencontent;
            }

            for(BlockPos blockpos1 : screengroups$group.members()) {
               if (!screencontent1.equals(ScreenContent.DEFAULT)) {
                  break;
               }

               if (!blockpos1.equals(this.worldPosition)) {
                  BlockEntity blockentity3 = this.level.getBlockEntity(blockpos1);
                  if (blockentity3 instanceof VideoScreenBlockEntity) {
                     VideoScreenBlockEntity videoscreenblockentity5 = (VideoScreenBlockEntity)blockentity3;
                     screencontent1 = videoscreenblockentity5.content();
                  }
               }
            }

            this.applyToGroup(screencontent1);
         }
      }
   }

   public void onPlaced(boolean alone) {
      this.onPlaced(alone, (Vec3)null, (Vec3)null);
   }

   private int aimedSide(List<Direction> sides, Direction facing, @Nullable Vec3 eye, @Nullable Vec3 look) {
      if (sides.size() != 1 && eye != null && look != null) {
         Vec3 vec3 = Vec3.atLowerCornerOf(facing.getNormal());
         Vec3 vec31 = Vec3.atCenterOf(this.worldPosition).subtract(vec3.scale(0.4375D));
         double d0 = vec3.dot(look);
         Vec3 vec32;
         if (Math.abs(d0) < 1.0E-4D) {
            vec32 = look;
         } else {
            vec32 = eye.add(look.scale(vec3.dot(vec31.subtract(eye)) / d0)).subtract(vec31);
         }

         int i = 0;
         double d1 = -Double.MAX_VALUE;

         for(int j = 0; j < sides.size(); ++j) {
            double d2 = vec32.dot(Vec3.atLowerCornerOf(((Direction)sides.get(j)).getNormal()));
            if (d2 > d1 + 1.0E-6D) {
               d1 = d2;
               i = j;
            }
         }

         return i;
      } else {
         return 0;
      }
   }

   private Set<BlockPos> piece(BlockPos start, Direction facing, int link) {
      Set<BlockPos> set = new HashSet();
      ArrayDeque<BlockPos> arraydeque = new ArrayDeque();
      set.add(start);
      arraydeque.add(start);
      Direction direction = ScreenGroups.right(facing);
      Direction direction1 = ScreenGroups.up(facing);
      Direction[] adirection = new Direction[]{direction, direction.getOpposite(), direction1, direction1.getOpposite()};

      while(!arraydeque.isEmpty() && set.size() < 4096) {
         BlockPos blockpos = (BlockPos)arraydeque.poll();

         for(Direction direction2 : adirection) {
            BlockPos blockpos1 = blockpos.relative(direction2);
            if (!blockpos1.equals(this.worldPosition) && !set.contains(blockpos1)) {
               BlockEntity blockentity = this.level.getBlockEntity(blockpos1);
               if (blockentity instanceof VideoScreenBlockEntity) {
                  VideoScreenBlockEntity videoscreenblockentity = (VideoScreenBlockEntity)blockentity;
                  if (videoscreenblockentity.link == link && videoscreenblockentity.getBlockState().getValue(VideoScreenBlock.FACING) == facing) {
                     set.add(blockpos1);
                     arraydeque.add(blockpos1);
                  }
               }
            }
         }
      }

      return set;
   }

   private int freshLink(Direction facing) {
      int i;
      do {
         i = this.level.random.nextInt();
      } while(i == 0 || this.hasNeighborWithLink(facing, i));

      return i;
   }

   private boolean hasNeighborWithLink(Direction facing, int id) {
      for(Direction direction : Direction.values()) {
         BlockEntity blockentity = this.level.getBlockEntity(this.worldPosition.relative(direction));
         if (blockentity instanceof VideoScreenBlockEntity videoscreenblockentity) {
            if (videoscreenblockentity.link == id) {
               return true;
            }
         }
      }

      return false;
   }

   public void applyToGroup(ScreenContent c) {
      if (this.level != null) {
         for(BlockPos blockpos : this.group().members()) {
            BlockEntity blockentity = this.level.getBlockEntity(blockpos);
            if (blockentity instanceof VideoScreenBlockEntity) {
               VideoScreenBlockEntity videoscreenblockentity = (VideoScreenBlockEntity)blockentity;
               videoscreenblockentity.setContent(c);
            }
         }

      }
   }

   protected void saveAdditional(CompoundTag tag) {
      super.saveAdditional(tag);
      tag.put("Screen", this.content.save());
      if (this.link != 0) {
         tag.putInt("Link", this.link);
      }

   }

   public void load(CompoundTag tag) {
      super.load(tag);
      this.content = ScreenContent.load(tag.getCompound("Screen"));
      int i = tag.getInt("Link");
      if (i != this.link) {
         this.link = i;
         ++generation;
      }

   }

   public AABB getRenderBoundingBox() {
      if (this.level == null) {
         return new AABB(this.worldPosition);
      } else {
         ScreenGroups.Group screengroups$group = this.group();
         BlockPos blockpos = screengroups$group.origin().relative(screengroups$group.right(), screengroups$group.width() - 1).relative(screengroups$group.up(), screengroups$group.height() - 1);
         return new AABB(Math.min((screengroups$group.origin()).getX(), (blockpos).getX()), Math.min((screengroups$group.origin()).getY(), (blockpos).getY()), Math.min((screengroups$group.origin()).getZ(), (blockpos).getZ()), Math.max((screengroups$group.origin()).getX(), (blockpos).getX()) + 1, Math.max((screengroups$group.origin()).getY(), (blockpos).getY()) + 1, Math.max((screengroups$group.origin()).getZ(), (blockpos).getZ()) + 1).inflate(0.5D);
      }
   }
}
