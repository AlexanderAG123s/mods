package com.djnightclub.light;

import com.djnightclub.block.entity.ColoredLightBlockEntity;
import com.djnightclub.block.entity.DiscoSpotlightBlockEntity;
import com.djnightclub.block.entity.LaserBlockEntity;

public enum AmbientMode {
   RELAXED,
   DISCO,
   RAVE,
   CUSTOM,
   RAVE_MUSIC;

   public String translationKey() {
      return "dj_nightclub.ambient." + this.name().toLowerCase();
   }

   public static AmbientMode byId(int id) {
      AmbientMode[] aambientmode = values();
      return id >= 0 && id < aambientmode.length ? aambientmode[id] : CUSTOM;
   }

   public void apply(ColoredLightBlockEntity light, LightConfig custom) {
      switch (this.ordinal()) {
         case 0:
            light.setColorMode(ColorMode.CYCLE);
            light.setSpeed(0.25F);
            light.setIntensity(55);
            light.setOn(true);
            if (light instanceof DiscoSpotlightBlockEntity discospotlightblockentity3) {
               discospotlightblockentity3.setMovementMode(MovementMode.AUTO);
               discospotlightblockentity3.setPattern(MovePattern.SWEEP);
            }
            break;
         case 1:
            light.setColorMode(ColorMode.MUSIC);
            light.setSpeed(1.0F);
            light.setIntensity(85);
            light.setOn(true);
            if (light instanceof DiscoSpotlightBlockEntity discospotlightblockentity2) {
               discospotlightblockentity2.setMovementMode(MovementMode.MUSIC);
               discospotlightblockentity2.setPattern(MovePattern.CIRCLE);
            }
            break;
         case 2:
            light.setColorMode(ColorMode.STROBE);
            light.setSpeed(2.5F);
            light.setIntensity(100);
            light.setOn(true);
            if (light instanceof DiscoSpotlightBlockEntity discospotlightblockentity1) {
               discospotlightblockentity1.setMovementMode(MovementMode.MUSIC);
               discospotlightblockentity1.setPattern(MovePattern.RANDOM);
            }
            break;
         case 3:
            custom.applyTo(light);
            break;
         case 4:
            light.setColorMode(ColorMode.MUSIC_STROBE);
            light.setSpeed(2.5F);
            light.setIntensity(100);
            light.setOn(true);
            if (light instanceof LaserBlockEntity laserblockentity) {
               laserblockentity.setMovementMode(MovementMode.MUSIC);
               laserblockentity.setPattern(MovePattern.SCAN);
               laserblockentity.setTilt(45.0F);
            } else if (light instanceof DiscoSpotlightBlockEntity discospotlightblockentity) {
               discospotlightblockentity.setMovementMode(MovementMode.MUSIC);
               discospotlightblockentity.setPattern(MovePattern.RANDOM);
            }
      }

   }
}
