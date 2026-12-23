package com.djnightclub.light;

public enum LightType {
   SPOTLIGHT(true, LightType.VariantKind.NONE),
   LASER(true, LightType.VariantKind.LASER_RAYS),
   LAMP(false, LightType.VariantKind.NONE),
   TORCH(false, LightType.VariantKind.NONE),
   PANEL(false, LightType.VariantKind.NONE),
   FLOOR_PAD(false, LightType.VariantKind.PAD_PATTERN),
   DISCO_BALL(false, LightType.VariantKind.BALL_SPOTS),
   STROBE(false, LightType.VariantKind.NONE),
   LED_BAR(false, LightType.VariantKind.BAR_PATTERN),
   LED_SCREEN(false, LightType.VariantKind.SCREEN_MODE),
   NEON(false, LightType.VariantKind.NONE),
   WASH(true, LightType.VariantKind.WASH_PATTERN);

   private final boolean moving;
   private final LightType.VariantKind variantKind;

   private LightType(boolean moving, LightType.VariantKind variantKind) {
      this.moving = moving;
      this.variantKind = variantKind;
   }

   public boolean isMoving() {
      return this.moving;
   }

   public LightType.VariantKind variantKind() {
      return this.variantKind;
   }

   public String translationKey() {
      return "dj_nightclub.light_type." + this.name().toLowerCase();
   }

   public static LightType byId(int id) {
      LightType[] alighttype = values();
      return id >= 0 && id < alighttype.length ? alighttype[id] : LAMP;
   }

   public static enum VariantKind {
      NONE,
      LASER_RAYS,
      PAD_PATTERN,
      BALL_SPOTS,
      BAR_PATTERN,
      SCREEN_MODE,
      WASH_PATTERN;
   }
}
