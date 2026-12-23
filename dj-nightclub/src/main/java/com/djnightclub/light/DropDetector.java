package com.djnightclub.light;

public final class DropDetector {
   static final int WARMUP = 60;
   static final int COOLDOWN = 160;
   private float slow;
   private float fast;
   private int warm;
   private long cooldownUntil = Long.MIN_VALUE;

   public boolean update(float bass, long tick) {
      if (!Float.isFinite(bass)) {
         bass = 0.0F;
      }

      this.fast += (bass - this.fast) * 0.35F;
      float f = this.slow;
      this.slow += (bass - this.slow) * 0.012F;
      if (this.warm < 60) {
         ++this.warm;
         return false;
      } else if (tick < this.cooldownUntil) {
         return false;
      } else if (this.fast > 0.3F && this.fast > f * 2.2F + 0.05F) {
         this.cooldownUntil = tick + 160L;
         this.slow = this.fast;
         return true;
      } else {
         return false;
      }
   }
}
