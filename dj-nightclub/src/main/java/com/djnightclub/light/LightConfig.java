package com.djnightclub.light;

import com.djnightclub.block.entity.ColoredLightBlockEntity;
import com.djnightclub.block.entity.DiscoSpotlightBlockEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.Mth;

public record LightConfig(boolean on, int color, int intensity, ColorMode colorMode, float speed, MovementMode movement, MovePattern pattern, float pan, float tilt, float beamWidth, int variant) {
   public static final int MIN_INTENSITY = 0;
   public static final int MAX_INTENSITY = 100;
   public static final float MIN_SPEED = 0.05F;
   public static final float MAX_SPEED = 4.0F;
   public static final float MAX_TILT = 80.0F;
   public static final float MIN_BEAM_WIDTH = 2.0F;
   public static final float MAX_BEAM_WIDTH = 25.0F;
   public static final int MAX_NUMBER = 999;
   public static final int MAX_VARIANT = 16;

   public LightConfig {
      color &= 16777215;
      intensity = Mth.clamp(intensity, 0, 100);
      speed = sanitize(speed, 0.05F, 4.0F, 1.0F);
      pan = Mth.wrapDegrees(sanitize(pan, -360.0F, 360.0F, 0.0F));
      tilt = sanitize(tilt, -90.0F, 90.0F, 30.0F);
      beamWidth = sanitize(beamWidth, 2.0F, 25.0F, 8.0F);
      if (colorMode == null) {
         colorMode = ColorMode.FIXED;
      }

      if (movement == null) {
         movement = MovementMode.AUTO;
      }

      if (pattern == null) {
         pattern = MovePattern.SWEEP;
      }

      variant = Mth.clamp(variant, 0, 16);
   }

   public LightConfig(boolean on, int color, int intensity, ColorMode colorMode, float speed, MovementMode movement, MovePattern pattern, float pan, float tilt, float beamWidth) {
      this(on, color, intensity, colorMode, speed, movement, pattern, pan, tilt, beamWidth, 0);
   }

   private static float sanitize(float v, float min, float max, float def) {
      return !Float.isNaN(v) && !Float.isInfinite(v) ? Mth.clamp(v, min, max) : def;
   }

   public static LightConfig of(ColoredLightBlockEntity light) {
      if (light instanceof DiscoSpotlightBlockEntity discospotlightblockentity) {
         return new LightConfig(discospotlightblockentity.isOn(), discospotlightblockentity.getColor(), discospotlightblockentity.getIntensity(), discospotlightblockentity.getColorMode(), discospotlightblockentity.getSpeed(), discospotlightblockentity.getMovementMode(), discospotlightblockentity.getPattern(), discospotlightblockentity.getPan(), discospotlightblockentity.getTilt(), discospotlightblockentity.getBeamWidth(), discospotlightblockentity.getVariant());
      } else {
         return new LightConfig(light.isOn(), light.getColor(), light.getIntensity(), light.getColorMode(), light.getSpeed(), MovementMode.AUTO, MovePattern.SWEEP, 0.0F, 30.0F, 8.0F, light.getVariant());
      }
   }

   public void applyTo(ColoredLightBlockEntity light) {
      light.setOn(this.on);
      light.setColor(this.color);
      light.setIntensity(this.intensity);
      light.setColorMode(this.colorMode);
      light.setSpeed(this.speed);
      light.setVariant(this.variant);
      if (light instanceof DiscoSpotlightBlockEntity discospotlightblockentity) {
         discospotlightblockentity.setMovementMode(this.movement);
         discospotlightblockentity.setPattern(this.pattern);
         discospotlightblockentity.setPan(this.pan);
         discospotlightblockentity.setTilt(this.tilt);
         discospotlightblockentity.setBeamWidth(this.beamWidth);
      }

   }

   public void write(FriendlyByteBuf buf) {
      buf.writeBoolean(this.on);
      buf.writeInt(this.color);
      buf.writeVarInt(this.intensity);
      buf.writeVarInt(this.colorMode.ordinal());
      buf.writeFloat(this.speed);
      buf.writeVarInt(this.movement.ordinal());
      buf.writeVarInt(this.pattern.ordinal());
      buf.writeFloat(this.pan);
      buf.writeFloat(this.tilt);
      buf.writeFloat(this.beamWidth);
      buf.writeVarInt(this.variant);
   }

   public static LightConfig read(FriendlyByteBuf buf) {
      return new LightConfig(buf.readBoolean(), buf.readInt(), buf.readVarInt(), ColorMode.byId(buf.readVarInt()), buf.readFloat(), MovementMode.byId(buf.readVarInt()), MovePattern.byId(buf.readVarInt()), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readVarInt());
   }

   public CompoundTag save() {
      CompoundTag compoundtag = new CompoundTag();
      compoundtag.putBoolean("On", this.on);
      compoundtag.putInt("Color", this.color);
      compoundtag.putInt("Intensity", this.intensity);
      compoundtag.putInt("ColorMode", this.colorMode.ordinal());
      compoundtag.putFloat("Speed", this.speed);
      compoundtag.putInt("Movement", this.movement.ordinal());
      compoundtag.putInt("Pattern", this.pattern.ordinal());
      compoundtag.putFloat("Pan", this.pan);
      compoundtag.putFloat("Tilt", this.tilt);
      compoundtag.putFloat("BeamWidth", this.beamWidth);
      compoundtag.putInt("Variant", this.variant);
      return compoundtag;
   }

   public static LightConfig load(CompoundTag t) {
      return new LightConfig(t.getBoolean("On"), t.getInt("Color"), t.getInt("Intensity"), ColorMode.byId(t.getInt("ColorMode")), t.getFloat("Speed"), MovementMode.byId(t.getInt("Movement")), MovePattern.byId(t.getInt("Pattern")), t.getFloat("Pan"), t.getFloat("Tilt"), t.getFloat("BeamWidth"), t.getInt("Variant"));
   }

   public LightConfig withOn(boolean value) {
      return new LightConfig(value, this.color, this.intensity, this.colorMode, this.speed, this.movement, this.pattern, this.pan, this.tilt, this.beamWidth, this.variant);
   }
}
