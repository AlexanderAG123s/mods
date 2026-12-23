package com.djnightclub.client.audio;

import com.djnightclub.DJNightclub;
import com.djnightclub.config.DJNightclubConfig;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;
import net.minecraft.core.BlockPos;

public final class AudioEngine {
   public static final int SAMPLE_RATE = 44100;
   private static final int BLOCK = 512;
   private static final long IDLE_CLOSE_NANOS = TimeUnit.SECONDS.toNanos(3L);
   private static final AudioEngine INSTANCE = new AudioEngine();
   private final Map<BlockPos, TableChannel> channels = new ConcurrentHashMap<>();
   private final ConcurrentLinkedQueue<Runnable> commands = new ConcurrentLinkedQueue<>();
   private final ExecutorService loader = Executors.newSingleThreadExecutor((r) -> {
      Thread thread = new Thread(r, "DJNightclub-AudioLoader");
      thread.setDaemon(true);
      return thread;
   });
   private Thread thread;
   private volatile boolean running;
   private volatile boolean closed;
   private volatile boolean gamePaused;
   private volatile String deviceError = "";
   private SourceDataLine line;
   private long lastActiveNanos;
   private long lastDeviceAttempt;
   private volatile float muffleTarget;
   private float muffle;
   private final ChannelDsp.Biquad[] muffleA = new ChannelDsp.Biquad[]{new ChannelDsp.Biquad(), new ChannelDsp.Biquad()};
   private final ChannelDsp.Biquad[] muffleB = new ChannelDsp.Biquad[]{new ChannelDsp.Biquad(), new ChannelDsp.Biquad()};
   private volatile float outputDb;

   public static AudioEngine get() {
      return INSTANCE;
   }

   private AudioEngine() {
      for(int i = 0; i < 2; ++i) {
         this.muffleA[i].lowPass(44100.0D, 320.0D, 0.707D);
         this.muffleB[i].lowPass(44100.0D, 320.0D, 0.707D);
      }

      this.outputDb = -100.0F;
   }

   public synchronized TableChannel channel(BlockPos pos) {
      this.ensureThread();
      return this.channels.computeIfAbsent(pos.immutable(), (p) -> {
         return new TableChannel(p, 44100);
      });
   }

   public TableChannel getChannel(BlockPos pos) {
      return this.channels.get(pos);
   }

   public Iterable<TableChannel> channels() {
      return this.channels.values();
   }

   public void release(BlockPos pos) {
      TableChannel tablechannel = this.channels.remove(pos);
      if (tablechannel != null) {
         this.commands.add(tablechannel::releaseAll);
      }

   }

   public void releaseAll() {
      for(BlockPos blockpos : this.channels.keySet()) {
         this.release(blockpos);
      }

      CueMonitor.clear();
   }

   public void setMuffle(float amount) {
      this.muffleTarget = Math.max(0.0F, Math.min(1.0F, amount));
   }

   private void applyMuffle(float[] mix, int frames) {
      float f = this.muffleTarget;

      for(int i = 0; i < frames; ++i) {
         this.muffle += (f - this.muffle) * 5.0E-4F;

         for(int j = 0; j < 2; ++j) {
            float f1 = mix[i * 2 + j];
            float f2 = this.muffleB[j].process(this.muffleA[j].process(f1)) * 0.75F;
            mix[i * 2 + j] = f1 + (f2 - f1) * this.muffle;
         }
      }

   }

   public void setGamePaused(boolean paused) {
      this.gamePaused = paused;
   }

   public String deviceError() {
      return this.deviceError;
   }

   void load(TableChannel ch, int deck, String trackId, Path file) {
      this.load(ch, deck, trackId, () -> {
         return DecoderFactory.open(file);
      }, this.loader);
   }

   void load(TableChannel ch, int deck, String trackId, AudioEngine.DecoderOpener opener, Executor executor) {
      if (!this.closed) {
         ch.requestedTrack[deck] = trackId;
         this.commands.add(() -> {
            ch.decks[deck].detach();
         });
         executor.execute(() -> {
            AudioDecoder audiodecoder;
            try {
               audiodecoder = opener.open();
            } catch (RuntimeException | LinkageError | IOException ioexception) {
               DJNightclub.LOGGER.warn("No se pudo abrir la pista {}: {}", trackId, ioexception.getMessage());
               String s = ioexception.getMessage() == null ? ioexception.getClass().getSimpleName() : ioexception.getMessage();
               this.commands.add(() -> {
                  if (trackId.equals(ch.requestedTrack[deck])) {
                     ch.decks[deck].fail(trackId, s);
                  }

               });
               return;
            }

            this.commands.add(() -> {
               if (trackId.equals(ch.requestedTrack[deck]) && this.channels.get(ch.pos) == ch) {
                  ch.decks[deck].attach(trackId, audiodecoder, 44100);
               } else {
                  audiodecoder.close();
               }

            });
         });
      }
   }

   void fail(TableChannel ch, int deck, String trackId, String message) {
      ch.requestedTrack[deck] = trackId;
      this.commands.add(() -> {
         ch.decks[deck].fail(trackId, message);
      });
   }

   void unload(TableChannel ch, int deck) {
      ch.requestedTrack[deck] = "";
      this.commands.add(() -> {
         ch.decks[deck].detach();
      });
   }

   void apply(TableChannel ch, int deck, boolean playing, long positionMs, boolean seek) {
      this.commands.add(() -> {
         DeckPlayer deckplayer = ch.decks[deck];
         if (deckplayer.hasDecoder() && !deckplayer.isScratching()) {
            if (seek && Math.abs(deckplayer.positionMs() - positionMs) > 80L) {
               deckplayer.seekMs(positionMs);
            }

            deckplayer.setPlaying(playing);
         }
      });
   }

   public void scratch(TableChannel ch, int deck, long targetMs, double tau) {
      boolean flag = !ch.scratching[deck];
      ch.scratching[deck] = true;
      ch.scratchUpdated[deck] = System.currentTimeMillis();
      if (flag) {
         this.commands.add(() -> {
            ch.decks[deck].scratchStart(targetMs, tau);
         });
      } else {
         ch.decks[deck].scratchTargetMs(targetMs);
      }

   }

   public void scratchEnd(TableChannel ch, int deck) {
      if (ch.scratching[deck]) {
         ch.scratching[deck] = false;
         this.commands.add(() -> {
            ch.decks[deck].scratchEnd();
         });
      }
   }

   private void ensureThread() {
      if (!this.running && !this.closed) {
         this.running = true;
         this.thread = new Thread(this::run, "DJNightclub-Audio");
         this.thread.setDaemon(true);
         this.thread.setPriority(9);
         this.thread.start();
      }
   }

   public synchronized void shutdown() {
      this.closed = true;
      this.running = false;
      if (this.thread != null) {
         try {
            this.thread.join(1000L);
         } catch (InterruptedException interruptedexception) {
            Thread.currentThread().interrupt();
         }
      }

      for(TableChannel tablechannel : this.channels.values()) {
         tablechannel.releaseAll();
      }

      this.channels.clear();
      this.loader.shutdownNow();
      this.closeLine();
   }

   public float outputDb() {
      return this.outputDb;
   }

   private void run() {
      float[] afloat = new float[1024];
      float[] afloat1 = new float[1024];
      byte[] abyte = new byte[2048];
      DJNightclub.LOGGER.info("Motor de audio de DJ Nightclub iniciado ({} Hz, est\u00e9reo)", 44100);

      while(this.running) {
         try {
            Runnable runnable;
            while((runnable = this.commands.poll()) != null) {
               runnable.run();
            }

            boolean flag = false;
            if (!this.gamePaused) {
               for(TableChannel tablechannel : this.channels.values()) {
                  if (tablechannel.isActive()) {
                     flag = true;
                     break;
                  }
               }
            }

            if (!flag) {
               this.idle();
            } else {
               this.lastActiveNanos = System.nanoTime();
               Arrays.fill(afloat, 0.0F);

               for(TableChannel tablechannel1 : this.channels.values()) {
                  tablechannel1.render(afloat, afloat1, 512);
               }

               if (this.muffle > 5.0E-4F || this.muffleTarget > 0.0F) {
                  this.applyMuffle(afloat, 512);
               }

               double d0 = 0.0D;

               for(float f : afloat) {
                  d0 += (double)(f * f);
               }

               double d1 = Math.sqrt(d0 / (double)afloat.length);
               this.outputDb = d1 < 1.0E-5D ? -100.0F : (float)(20.0D * Math.log10(d1));

               for(int j = 0; j < afloat.length; ++j) {
                  float f1 = softClip(afloat[j]);
                  int i = (int)(f1 * 32767.0F);
                  abyte[j * 2] = (byte)i;
                  abyte[j * 2 + 1] = (byte)(i >> 8);
               }

               if (this.ensureLine()) {
                  this.line.write(abyte, 0, abyte.length);
               } else {
                  Thread.sleep(11L);
               }
            }
         } catch (InterruptedException interruptedexception1) {
            Thread.currentThread().interrupt();
            break;
         } catch (Throwable throwable) {
            DJNightclub.LOGGER.error("Error en el hilo de audio de DJ Nightclub", throwable);

            try {
               Thread.sleep(100L);
            } catch (InterruptedException interruptedexception) {
               break;
            }
         }
      }

      this.closeLine();
      DJNightclub.LOGGER.info("Motor de audio de DJ Nightclub detenido");
   }

   private void idle() throws InterruptedException {
      this.outputDb = -100.0F;

      for(TableChannel tablechannel : this.channels.values()) {
         tablechannel.analyzer.feedSilence(441);
      }

      if (this.line != null) {
         if (this.gamePaused) {
            this.line.flush();
         }

         if (System.nanoTime() - this.lastActiveNanos > IDLE_CLOSE_NANOS) {
            this.closeLine();
         }
      }

      Thread.sleep(10L);
   }

   private static float softClip(float x) {
      if (x > 1.0F) {
         x = 1.0F;
      } else if (x < -1.0F) {
         x = -1.0F;
      }

      return x * (1.5F - 0.5F * x * x);
   }

   private boolean ensureLine() {
      if (this.line != null) {
         return true;
      } else {
         long i = System.currentTimeMillis();
         if (i - this.lastDeviceAttempt < 3000L) {
            return false;
         } else {
            this.lastDeviceAttempt = i;
            AudioFormat audioformat = new AudioFormat(44100.0F, 16, 2, true, false);

            try {
               DataLine.Info info = new DataLine.Info(SourceDataLine.class, audioformat);
               SourceDataLine sourcedataline = (SourceDataLine)AudioSystem.getLine(info);
               int j = (int)(176400L * (long)DJNightclubConfig.AUDIO_BUFFER_MS.get().intValue() / 1000L);
               j = Math.max(4096, j - j % 4);
               sourcedataline.open(audioformat, j);
               sourcedataline.start();
               this.line = sourcedataline;
               this.deviceError = "";
               return true;
            } catch (IllegalArgumentException | SecurityException | LineUnavailableException lineunavailableexception) {
               this.deviceError = "Sin salida de audio disponible: " + lineunavailableexception.getMessage();
               DJNightclub.LOGGER.warn("DJ Nightclub: {}", this.deviceError);
               return false;
            }
         }
      }
   }

   private void closeLine() {
      if (this.line != null) {
         try {
            this.line.stop();
            this.line.flush();
            this.line.close();
         } catch (Throwable throwable) {
            DJNightclub.LOGGER.debug("Error al cerrar la l\u00ednea de audio", throwable);
         }

         this.line = null;
      }

   }

   @FunctionalInterface
   public interface DecoderOpener {
      AudioDecoder open() throws IOException;
   }
}
