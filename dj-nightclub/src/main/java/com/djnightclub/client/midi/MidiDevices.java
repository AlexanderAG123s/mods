package com.djnightclub.client.midi;

import com.djnightclub.DJNightclub;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ConcurrentLinkedQueue;
import javax.sound.midi.MidiDevice;
import javax.sound.midi.MidiMessage;
import javax.sound.midi.MidiSystem;
import javax.sound.midi.Receiver;
import javax.sound.midi.Sequencer;
import javax.sound.midi.ShortMessage;
import javax.sound.midi.Synthesizer;

public final class MidiDevices {
   private static final ConcurrentLinkedQueue<MidiMapping.Message> INCOMING = new ConcurrentLinkedQueue<>();
   private static MidiDevice input;
   private static MidiDevice output;
   private static Receiver outReceiver;
   private static String openName = "";

   private MidiDevices() {
   }

   public static List<String> inputs() {
      List<String> list = new ArrayList<>();

      for(MidiDevice.Info info : infos()) {
         try {
            MidiDevice mididevice = MidiSystem.getMidiDevice(info);
            if (!(mididevice instanceof Sequencer) && !(mididevice instanceof Synthesizer) && mididevice.getMaxTransmitters() != 0 && !list.contains(info.getName())) {
               list.add(info.getName());
            }
         } catch (Exception exception) {
         }
      }

      return list;
   }

   private static MidiDevice.Info[] infos() {
      try {
         return MidiSystem.getMidiDeviceInfo();
      } catch (Throwable throwable) {
         return new MidiDevice.Info[0];
      }
   }

   public static boolean isOpen() {
      return input != null && input.isOpen();
   }

   public static boolean hasOutput() {
      return outReceiver != null;
   }

   public static String openName() {
      return openName;
   }

   public static synchronized boolean open(String name) {
      close();
      if (name != null && !name.isEmpty()) {
         for(MidiDevice.Info info : infos()) {
            if (info.getName().equals(name)) {
               try {
                  MidiDevice mididevice = MidiSystem.getMidiDevice(info);
                  if (!(mididevice instanceof Sequencer) && !(mididevice instanceof Synthesizer)) {
                     if (input == null && mididevice.getMaxTransmitters() != 0) {
                        mididevice.open();
                        mididevice.getTransmitter().setReceiver(new Receiver() {
                           public void send(MidiMessage message, long timeStamp) {
                              if (message instanceof ShortMessage shortmessage) {
                                 MidiMapping.Message midimapping$message = MidiMapping.Message.parse(shortmessage.getStatus(), shortmessage.getData1(), shortmessage.getData2());
                                 if (midimapping$message != null && MidiDevices.INCOMING.size() < 4096) {
                                    MidiDevices.INCOMING.add(midimapping$message);
                                 }
                              }

                           }

                           public void close() {
                           }
                        });
                        input = mididevice;
                     } else if (output == null && mididevice.getMaxReceivers() != 0) {
                        mididevice.open();
                        output = mididevice;
                        outReceiver = mididevice.getReceiver();
                     }
                  }
               } catch (Exception exception) {
                  DJNightclub.LOGGER.warn("No se pudo abrir el aparato MIDI {}: {}", name, exception.toString());
               }
            }
         }

         if (input == null) {
            close();
            return false;
         } else {
            openName = name;
            DJNightclub.LOGGER.info("Controladora MIDI conectada: {}{}", name, outReceiver != null ? " (con luces)" : "");
            return true;
         }
      } else {
         return false;
      }
   }

   public static synchronized void close() {
      try {
         if (input != null) {
            input.close();
         }
      } catch (Exception exception1) {
      }

      try {
         if (outReceiver != null) {
            outReceiver.close();
         }

         if (output != null) {
            output.close();
         }
      } catch (Exception exception) {
      }

      input = null;
      output = null;
      outReceiver = null;
      openName = "";
      INCOMING.clear();
   }

   public static MidiMapping.Message poll() {
      return INCOMING.poll();
   }

   public static void inject(MidiMapping.Message m) {
      INCOMING.add(m);
   }

   public static void light(MidiMapping.Binding b, boolean on) {
      Receiver receiver = outReceiver;
      if (receiver != null) {
         try {
            ShortMessage shortmessage = new ShortMessage();
            shortmessage.setMessage(b.note() ? 144 : 176, b.channel(), b.number(), on ? 127 : 0);
            receiver.send(shortmessage, -1L);
         } catch (Exception exception) {
         }

      }
   }

   public static String fileName(String device) {
      String s = device.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9._-]+", "_");
      if (s.length() > 60) {
         s = s.substring(0, 60);
      }

      return (s.isEmpty() ? "controladora" : s) + ".json";
   }
}
