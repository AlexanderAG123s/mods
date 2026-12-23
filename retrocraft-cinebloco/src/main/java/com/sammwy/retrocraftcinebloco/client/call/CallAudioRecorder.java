package com.sammwy.retrocraftcinebloco.client.call;

import com.sammwy.retrocraftcinebloco.RetrocraftCineBlocoMod;
import net.minecraft.client.Minecraft;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Real-time Simple Voice Chat PCM WAV recorder for PeraPhone calls.
 * Captures 48kHz 16-bit mono PCM audio (mixing local mic and remote peers) and writes
 * a standard playable .wav file into <gameDir>/cinebloco/recordings/.
 */
public final class CallAudioRecorder {

    private static final int SAMPLE_RATE = 48000;
    private static final int CHANNELS = 1;
    private static final int BITS_PER_SAMPLE = 16;

    private volatile boolean recording = false;
    private long startedAtMs = 0L;
    private File currentFile = null;
    private BufferedOutputStream outStream = null;
    private long totalBytesWritten = 0L;
    private int savedRecordingsCount = 0;
    private String lastSavedFileName = "";

    private final Object lock = new Object();

    // Small ring accumulator to mix local and remote frames smoothly
    private short[] pendingLocal = null;

    public boolean isRecording() {
        return recording;
    }

    public long getDurationMs() {
        return recording ? Math.max(0L, System.currentTimeMillis() - startedAtMs) : 0L;
    }

    public int getSavedRecordingsCount() {
        return savedRecordingsCount;
    }

    public String getLastSavedFileName() {
        return lastSavedFileName;
    }

    public synchronized boolean start(String peerName) {
        if (recording) return true;
        try {
            File dir = getRecordingsDir();
            if (!dir.exists() && !dir.mkdirs()) {
                return false;
            }
            String safePeer = (peerName == null || peerName.isEmpty())
                    ? "llamada"
                    : peerName.replaceAll("[^a-zA-Z0-9_-]", "_");
            String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.ROOT).format(new Date());
            currentFile = new File(dir, "call_" + safePeer + "_" + stamp + ".wav");
            outStream = new BufferedOutputStream(new FileOutputStream(currentFile), 16384);
            // Reserve 44-byte WAV header
            outStream.write(new byte[44]);
            totalBytesWritten = 0L;
            pendingLocal = null;
            startedAtMs = System.currentTimeMillis();
            recording = true;
            return true;
        } catch (Throwable t) {
            RetrocraftCineBlocoMod.LOGGER.error("[PeraPhone] Failed to start WAV recording", t);
            cleanupFailed();
            return false;
        }
    }

    public void pushLocalPcm(short[] pcm) {
        if (!recording || pcm == null || pcm.length == 0) return;
        synchronized (lock) {
            if (!recording || outStream == null) return;
            if (pendingLocal != null) {
                // Flush previous local frame if no remote audio arrived to mix with it
                writePcmLocked(pendingLocal);
            }
            pendingLocal = pcm.clone();
        }
    }

    public void pushRemotePcm(short[] pcm) {
        if (!recording || pcm == null || pcm.length == 0) return;
        synchronized (lock) {
            if (!recording || outStream == null) return;
            if (pendingLocal != null) {
                int len = Math.max(pendingLocal.length, pcm.length);
                short[] mixed = new short[len];
                for (int i = 0; i < len; i++) {
                    int a = i < pendingLocal.length ? pendingLocal[i] : 0;
                    int b = i < pcm.length ? pcm[i] : 0;
                    int sum = a + b;
                    if (sum > Short.MAX_VALUE) sum = Short.MAX_VALUE;
                    else if (sum < Short.MIN_VALUE) sum = Short.MIN_VALUE;
                    mixed[i] = (short) sum;
                }
                pendingLocal = null;
                writePcmLocked(mixed);
            } else {
                writePcmLocked(pcm);
            }
        }
    }

    private void writePcmLocked(short[] samples) {
        if (outStream == null) return;
        try {
            byte[] buf = new byte[samples.length * 2];
            for (int i = 0; i < samples.length; i++) {
                short s = samples[i];
                buf[i * 2] = (byte) (s & 0xFF);
                buf[i * 2 + 1] = (byte) ((s >> 8) & 0xFF);
            }
            outStream.write(buf);
            totalBytesWritten += buf.length;
        } catch (Throwable ignored) {
        }
    }

    public synchronized String stop() {
        if (!recording) return null;
        recording = false;
        File fileToFinalize;
        long bytesWritten;
        synchronized (lock) {
            if (pendingLocal != null) {
                writePcmLocked(pendingLocal);
                pendingLocal = null;
            }
            fileToFinalize = currentFile;
            bytesWritten = totalBytesWritten;
            if (outStream != null) {
                try {
                    outStream.flush();
                    outStream.close();
                } catch (Throwable ignored) {}
                outStream = null;
            }
            currentFile = null;
            totalBytesWritten = 0L;
        }

        if (fileToFinalize == null || !fileToFinalize.exists()) return null;

        try (RandomAccessFile raf = new RandomAccessFile(fileToFinalize, "rw")) {
            writeWavHeader(raf, bytesWritten);
            savedRecordingsCount++;
            lastSavedFileName = fileToFinalize.getName();
            return lastSavedFileName;
        } catch (Throwable t) {
            RetrocraftCineBlocoMod.LOGGER.error("[PeraPhone] Failed to finalize WAV header", t);
            return fileToFinalize.getName();
        }
    }

    private void cleanupFailed() {
        recording = false;
        if (outStream != null) {
            try { outStream.close(); } catch (Throwable ignored) {}
            outStream = null;
        }
        currentFile = null;
        totalBytesWritten = 0L;
    }

    public static File getRecordingsDir() {
        File gameDir = Minecraft.getInstance().gameDirectory;
        return new File(new File(gameDir, "cinebloco"), "recordings");
    }

    private static void writeWavHeader(RandomAccessFile raf, long dataLength) throws Exception {
        long totalDataLen = dataLength + 36;
        long byteRate = (long) SAMPLE_RATE * CHANNELS * (BITS_PER_SAMPLE / 8);

        raf.seek(0);
        raf.write("RIFF".getBytes(StandardCharsets.US_ASCII));
        writeIntLE(raf, (int) totalDataLen);
        raf.write("WAVE".getBytes(StandardCharsets.US_ASCII));
        raf.write("fmt ".getBytes(StandardCharsets.US_ASCII));
        writeIntLE(raf, 16); // PCM chunk size
        writeShortLE(raf, (short) 1); // AudioFormat = 1 (PCM)
        writeShortLE(raf, (short) CHANNELS);
        writeIntLE(raf, SAMPLE_RATE);
        writeIntLE(raf, (int) byteRate);
        writeShortLE(raf, (short) (CHANNELS * (BITS_PER_SAMPLE / 8)));
        writeShortLE(raf, (short) BITS_PER_SAMPLE);
        raf.write("data".getBytes(StandardCharsets.US_ASCII));
        writeIntLE(raf, (int) dataLength);
    }

    private static void writeIntLE(RandomAccessFile raf, int value) throws Exception {
        raf.write(value & 0xFF);
        raf.write((value >> 8) & 0xFF);
        raf.write((value >> 16) & 0xFF);
        raf.write((value >> 24) & 0xFF);
    }

    private static void writeShortLE(RandomAccessFile raf, short value) throws Exception {
        raf.write(value & 0xFF);
        raf.write((value >> 8) & 0xFF);
    }
}
