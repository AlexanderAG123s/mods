package com.djnightclub.pyro;

public enum PyroType {
   SMOKE(60),
   FLAME(20),
   CONFETTI(40),
   SPARKS(40),
   STREAMER(30),
   BUBBLES(100),
   FOAM(120),
   CO2(16),
   FIREWORKS(60);

   private final int defaultPulseTicks;

   private PyroType(int defaultPulseTicks) {
      this.defaultPulseTicks = defaultPulseTicks;
   }

   public int defaultPulseTicks() {
      return this.defaultPulseTicks;
   }

   public String translationKey() {
      return "dj_nightclub.pyro_type." + this.name().toLowerCase();
   }

   public static PyroType byId(int id) {
      PyroType[] apyrotype = values();
      return id >= 0 && id < apyrotype.length ? apyrotype[id] : SMOKE;
   }
}
