package com.djnightclub.client.audio;

import com.djnightclub.DJNightclub;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class WaveformCache {
   public static final int BINS = 600;
   private static final int BLOCK = 1024;
   private static final int MAX_ENTRIES = 24;
   private static final Map<String, Object> CACHE = new LinkedHashMap<String, Object>(32, 0.75F, true) {
      protected boolean removeEldestEntry(Map.Entry<String, Object> e) {
         return this.size() > 24;
      }
   };
   private static final Object PENDING = new Object();
   private static final Object FAILED = new Object();
   private static final ExecutorService WORKER = Executors.newSingleThreadExecutor((r) -> {
      Thread thread = new Thread(r, "DJNightclub-Waveform");
      thread.setDaemon(true);
      thread.setPriority(1);
      return thread;
   });

   private WaveformCache() {
   }

   public static synchronized Optional<WaveformCache.Waveform> get(String key, Path file) {
      Object object = CACHE.get(key);
      if (object instanceof WaveformCache.Waveform waveformcache$waveform) {
         return Optional.of(waveformcache$waveform);
      } else {
         if (object == null && file != null) {
            CACHE.put(key, PENDING);
            WORKER.execute(() -> {
               Object object1;
               try {
                  object1 = analyze(file);
               } catch (Throwable throwable) {
                  DJNightclub.LOGGER.debug("No se pudo calcular la forma de onda de {}: {}", key, throwable.toString());
                  object1 = FAILED;
               }

               synchronized(WaveformCache.class) {
                  CACHE.put(key, object1);
               }
            });
         }

         return Optional.empty();
      }
   }

   public static synchronized boolean isPending(String key) {
      return CACHE.get(key) == PENDING;
   }

   static WaveformCache.Waveform analyze(Path file) throws Exception {
      try (AudioDecoder audiodecoder = DecoderFactory.open(file)) {
         int i = audiodecoder.channels();
         float[] afloat = new float[1024 * i];
         List<float[]> list = new ArrayList<>();
         float f = (float)(1.0D - Math.exp(-1256.6370614359173D / (double)audiodecoder.sampleRate()));
         float f1 = 0.0F;
         long j = 0L;

         BeatDetector beatdetector;
         int k;
         for(beatdetector = new BeatDetector(audiodecoder.sampleRate()); (k = audiodecoder.read(afloat, 1024)) > 0; j += (long)k) {
            float f2 = 0.0F;
            double d0 = 0.0D;
            double d1 = 0.0D;

            for(int l = 0; l < k; ++l) {
               float f3 = 0.0F;

               for(int i1 = 0; i1 < i; ++i1) {
                  f3 += afloat[l * i + i1];
               }

               f3 /= (float)i;
               beatdetector.feed(f3);
               f1 += f * (f3 - f1);
               f2 = Math.max(f2, Math.abs(f3));
               d0 += (double)(f3 * f3);
               d1 += (double)(f1 * f1);
            }

            list.add(new float[]{f2, (float)d0, (float)d1, (float)k});
         }

         float[] afloat3 = new float[600];
         float[] afloat4 = new float[600];
         float[] afloat1 = new float[600];
         if (list.isEmpty()) {
            return new WaveformCache.Waveform(afloat3, afloat4, afloat1, 0L, BeatDetector.Result.NONE);
         } else {
            double[] adouble1 = new double[600];
            double[] adouble = new double[600];
            double[] adouble2 = new double[600];

            for(int j1 = 0; j1 < list.size(); ++j1) {
               int k1 = (int)Math.min(599L, (long)j1 * 600L / (long)list.size());
               float[] afloat2 = list.get(j1);
               afloat3[k1] = Math.max(afloat3[k1], afloat2[0]);
               adouble1[k1] += (double)afloat2[1];
               adouble[k1] += (double)afloat2[2];
               adouble2[k1] += (double)afloat2[3];
            }

            float f4 = 1.0E-4F;

            for(int l1 = 0; l1 < 600; ++l1) {
               if (adouble2[l1] == 0.0D && l1 > 0) {
                  afloat3[l1] = afloat3[l1 - 1];
                  afloat4[l1] = afloat4[l1 - 1];
                  afloat1[l1] = afloat1[l1 - 1];
               } else {
                  afloat4[l1] = (float)Math.sqrt(adouble1[l1] / Math.max(1.0D, adouble2[l1]));
                  afloat1[l1] = adouble1[l1] > 0.0D ? (float)Math.min(1.0D, adouble[l1] / adouble1[l1]) : 0.0F;
                  f4 = Math.max(f4, afloat3[l1]);
               }
            }

            for(int i2 = 0; i2 < 600; ++i2) {
               afloat3[i2] = Math.min(1.0F, afloat3[i2] / f4);
               afloat4[i2] = Math.min(1.0F, afloat4[i2] / f4);
            }

            return new WaveformCache.Waveform(afloat3, afloat4, afloat1, j * 1000L / (long)audiodecoder.sampleRate(), beatdetector.result());
         }
      }
   }

   public static record Waveform(float[] peak, float[] rms, float[] low, long lengthMs, BeatDetector.Result beat) {
   }
}
