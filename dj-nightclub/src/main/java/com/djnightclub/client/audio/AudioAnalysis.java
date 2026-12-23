package com.djnightclub.client.audio;

public record AudioAnalysis(float[] bands, float level, float peakL, float peakR, int beatCount, float beatPulse, float bpm) {
   public static final int BANDS = 8;
   public static final AudioAnalysis SILENT = new AudioAnalysis(new float[8], 0.0F, 0.0F, 0.0F, 0, 0.0F, 0.0F);

   public float bass() {
      return (this.bands[0] + this.bands[1]) * 0.5F;
   }

   public boolean isSilent() {
      return this.level < 0.002F;
   }
}
