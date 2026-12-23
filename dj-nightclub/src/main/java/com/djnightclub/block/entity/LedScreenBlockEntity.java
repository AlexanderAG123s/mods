package com.djnightclub.block.entity;

import com.djnightclub.block.LightPanelBlock;
import com.djnightclub.light.ColorMode;
import com.djnightclub.light.LightType;
import com.djnightclub.light.ScreenMode;
import com.djnightclub.registry.ModBlockEntities;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class LedScreenBlockEntity extends ColoredLightBlockEntity {
   public static final int GROUPS = 26;
   private int group;

   public LedScreenBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ModBlockEntities.LED_SCREEN.get(), pos, state);
      this.setColor(16720072);
      this.setColorMode(ColorMode.MUSIC);
      this.setVariant(ScreenMode.SPECTRUM.ordinal());
      this.setIntensity(90);
   }

   public LightType lightType() {
      return LightType.LED_SCREEN;
   }

   public ScreenMode mode() {
      return ScreenMode.byId(this.getVariant());
   }

   public int group() {
      return this.group;
   }

   public void setGroup(int g) {
      this.group = Math.floorMod(g, 26);
   }

   public static String groupName(int g) {
      return String.valueOf((char)(65 + Math.floorMod(g, 26)));
   }

   public void onPlaced(boolean alone) {
      if (this.level != null && !this.level.isClientSide) {
         Direction direction = (Direction)this.getBlockState().getValue(LightPanelBlock.FACING);
         Set<Integer> set = new HashSet<>();
         Integer integer = null;

         for(Direction direction1 : Direction.values()) {
            BlockEntity blockentity = this.level.getBlockEntity(this.worldPosition.relative(direction1));
            if (blockentity instanceof LedScreenBlockEntity) {
               LedScreenBlockEntity ledscreenblockentity = (LedScreenBlockEntity)blockentity;
               if (ledscreenblockentity.getBlockState().getValue(LightPanelBlock.FACING) == direction) {
                  set.add(ledscreenblockentity.group);
                  if (integer == null) {
                     integer = ledscreenblockentity.group;
                  }
               }
            }
         }

         if (alone) {
            int i;
            for(i = 0; set.contains(i) && i < 25; ++i) {
            }

            this.group = i;
         } else if (integer != null) {
            this.group = integer;
         }

         this.commit();
      }
   }

   protected void saveAdditional(CompoundTag tag) {
      super.saveAdditional(tag);
      if (this.group != 0) {
         tag.putInt("SyncGroup", this.group);
      }

   }

   public void load(CompoundTag tag) {
      super.load(tag);
      this.setGroup(tag.getInt("SyncGroup"));
   }

   public float colorRadius() {
      return 2.5F + (float)this.getIntensity() / 100.0F * 4.0F;
   }
}
