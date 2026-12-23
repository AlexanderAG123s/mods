package com.djnightclub.block.entity;

import com.djnightclub.block.LightBlockHelper;
import com.djnightclub.block.LightPanelBlock;
import com.djnightclub.block.RgbTorchBlock;
import com.djnightclub.block.RgbWallTorchBlock;
import com.djnightclub.compat.SubLevels;
import com.djnightclub.config.DJNightclubConfig;
import com.djnightclub.light.ColorMode;
import com.djnightclub.light.LightConfig;
import com.djnightclub.light.LightType;
import com.djnightclub.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class ColoredLightBlockEntity extends SyncedBlockEntity {
   private boolean on = true;
   private int color = 2117887;
   private int intensity = 80;
   private ColorMode colorMode = ColorMode.FIXED;
   private float speed = 1.0F;
   private int number;
   private int variant;
   public float clientR = 1.0F;
   public float clientG = 1.0F;
   public float clientB = 1.0F;
   public float clientBrightness;
   public SubLevels.Pose clientShip;

   public ColoredLightBlockEntity(BlockPos pos, BlockState state) {
      this((BlockEntityType)ModBlockEntities.COLORED_LIGHT.get(), pos, state);
   }

   protected ColoredLightBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
      super(type, pos, state);
   }

   public boolean isOn() {
      return this.on;
   }

   public int getColor() {
      return this.color;
   }

   public int getIntensity() {
      return this.intensity;
   }

   public ColorMode getColorMode() {
      return this.colorMode;
   }

   public float getSpeed() {
      return this.speed;
   }

   public int getNumber() {
      return this.number;
   }

   public int getVariant() {
      return this.variant;
   }

   public void setNumber(int n) {
      this.number = Mth.clamp(n, 0, 999);
   }

   public void setVariant(int v) {
      this.variant = Mth.clamp(v, 0, 16);
   }

   public LightType lightType() {
      Block block = this.getBlockState().getBlock();
      if (!(block instanceof RgbTorchBlock) && !(block instanceof RgbWallTorchBlock)) {
         return block instanceof LightPanelBlock ? LightType.PANEL : LightType.LAMP;
      } else {
         return LightType.TORCH;
      }
   }

   public void setOn(boolean on) {
      this.on = on;
   }

   public void setColor(int color) {
      this.color = color & 16777215;
   }

   public void setIntensity(int intensity) {
      this.intensity = Mth.clamp(intensity, 0, 100);
   }

   public void setColorMode(ColorMode mode) {
      this.colorMode = mode == null ? ColorMode.FIXED : mode;
   }

   public void setSpeed(float speed) {
      this.speed = Float.isNaN(speed) ? 1.0F : Mth.clamp(speed, 0.05F, 4.0F);
   }

   public int vanillaLightLevel() {
      int i = DJNightclubConfig.VANILLA_LIGHT_MAX.get();
      return this.on && this.intensity > 0 && i > 0 ? Mth.clamp(Math.round((float)(this.intensity * i) / 100.0F), 1, i) : 0;
   }

   public float colorRadius() {
      return 3.0F + (float)this.intensity / 100.0F * 9.0F;
   }

   public void commit() {
      if (this.level != null && !this.level.isClientSide) {
         LightBlockHelper.updateLightState(this.level, this.worldPosition, this.vanillaLightLevel());
      }

      this.sync();
   }

   public void onLoad() {
      super.onLoad();
      Level level = this.level;
      if (level instanceof ServerLevel serverlevel) {
         serverlevel.getServer().execute(() -> {
            if (!this.isRemoved() && this.level.getBlockEntity(this.worldPosition) == this && LightBlockHelper.lightEmission(this.getBlockState()) != this.vanillaLightLevel()) {
               LightBlockHelper.updateLightState(this.level, this.worldPosition, this.vanillaLightLevel());
            }

         });
      }

   }

   public void applyConfig(LightConfig config) {
      config.applyTo(this);
      this.commit();
   }

   protected void saveAdditional(CompoundTag tag) {
      super.saveAdditional(tag);
      CompoundTag compoundtag = new CompoundTag();
      compoundtag.putBoolean("On", this.on);
      compoundtag.putInt("Color", this.color);
      compoundtag.putInt("Intensity", this.intensity);
      compoundtag.putInt("ColorMode", this.colorMode.ordinal());
      compoundtag.putFloat("Speed", this.speed);
      compoundtag.putInt("Number", this.number);
      compoundtag.putInt("Variant", this.variant);
      tag.put("Light", compoundtag);
   }

   public void load(CompoundTag tag) {
      super.load(tag);
      if (tag.contains("Light")) {
         CompoundTag compoundtag = tag.getCompound("Light");
         this.on = compoundtag.getBoolean("On");
         this.setColor(compoundtag.getInt("Color"));
         this.setIntensity(compoundtag.getInt("Intensity"));
         this.setColorMode(ColorMode.byId(compoundtag.getInt("ColorMode")));
         this.setSpeed(compoundtag.contains("Speed") ? compoundtag.getFloat("Speed") : 1.0F);
         this.setNumber(compoundtag.getInt("Number"));
         this.setVariant(compoundtag.getInt("Variant"));
      }

   }
}
