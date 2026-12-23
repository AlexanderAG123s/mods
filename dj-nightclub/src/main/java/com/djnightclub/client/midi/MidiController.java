package com.djnightclub.client.midi;

import com.djnightclub.DJNightclub;
import com.djnightclub.util.ModPaths;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

public final class MidiController {
   private static final MidiMapping MAPPING = new MidiMapping();
   private static String device = "";
   private static boolean loaded;
   private static long nextRetry;
   private static MidiAction learning;
   private static int learningDeck;
   private static boolean learningShifted;
   private static MidiMapping.Message last;
   private static long lastAt;
   private static boolean shiftHeld;
   private static boolean shiftToggled;
   private static final Map<MidiMapping.Binding, Boolean> LIT = new HashMap<>();

   private MidiController() {
   }

   public static MidiMapping mapping() {
      load();
      return MAPPING;
   }

   public static String device() {
      load();
      return device;
   }

   public static MidiAction learning() {
      return learning;
   }

   public static int learningDeck() {
      return learningDeck;
   }

   public static boolean learningShifted() {
      return learningShifted;
   }

   public static void learn(MidiAction a, int deck) {
      learn(a, deck, false);
   }

   public static void learn(MidiAction a, int deck, boolean shifted) {
      learning = a;
      learningDeck = deck;
      learningShifted = a != MidiAction.SHIFT && shifted;
   }

   public static void cancelLearn() {
      learning = null;
      learningShifted = false;
   }

   public static boolean isShiftActive() {
      return shiftHeld || shiftToggled || Screen.hasShiftDown();
   }

   public static boolean isShiftToggled() {
      return shiftToggled;
   }

   public static void setShiftToggled(boolean v) {
      shiftToggled = v;
   }

   public static void resetShift() {
      shiftHeld = false;
      shiftToggled = false;
   }

   public static MidiMapping.Message lastMessage() {
      return last;
   }

   public static long lastMessageAt() {
      return lastAt;
   }

   private static Path dir() {
      return ModPaths.root().resolve("midi");
   }

   private static void load() {
      if (!loaded) {
         loaded = true;

         try {
            Path path = dir().resolve("settings.json");
            if (Files.isRegularFile(path)) {
               JsonObject jsonobject = JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8)).getAsJsonObject();
               device = jsonobject.has("device") ? jsonobject.get("device").getAsString() : "";
            }
         } catch (Exception exception) {
            DJNightclub.LOGGER.warn("Ajustes MIDI no v\u00e1lidos: {}", exception.toString());
         }

         loadMapping();
      }
   }

   private static void loadMapping() {
      MAPPING.clearAll();
      if (!device.isEmpty()) {
         try {
            Path path = dir().resolve(MidiDevices.fileName(device));
            if (Files.isRegularFile(path)) {
               MAPPING.load(JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8)).getAsJsonObject());
            }
         } catch (Exception exception) {
            DJNightclub.LOGGER.warn("Asignaciones MIDI no v\u00e1lidas: {}", exception.toString());
         }
      }
   }

   public static void save() {
      try {
         Files.createDirectories(dir());
         JsonObject jsonobject = new JsonObject();
         jsonobject.addProperty("device", device);
         Files.writeString(dir().resolve("settings.json"), jsonobject.toString(), StandardCharsets.UTF_8);
         if (!device.isEmpty()) {
            Files.writeString(dir().resolve(MidiDevices.fileName(device)), (new GsonBuilder()).setPrettyPrinting().create().toJson(MAPPING.toJson(device)), StandardCharsets.UTF_8);
         }
      } catch (Exception exception) {
         DJNightclub.LOGGER.warn("No se pudieron guardar los ajustes MIDI: {}", exception.toString());
      }
   }

   public static Path folder() {
      return dir();
   }

   public static void choose(String name) {
      load();
      lightsOff();
      resetShift();
      device = name == null ? "" : name;
      loadMapping();
      MidiDevices.close();
      if (!device.isEmpty()) {
         MidiDevices.open(device);
      }
      save();
   }

   public static void tick() {
      load();
      Minecraft minecraft = Minecraft.getInstance();
      if (!device.isEmpty() && !MidiDevices.isOpen() && System.currentTimeMillis() >= nextRetry) {
         nextRetry = System.currentTimeMillis() + 5000L;
         MidiDevices.open(device);
      }

      Screen screen = minecraft.screen;
      MidiController.Target target = screen instanceof MidiController.Target t ? t : null;
      int budget = 256;

      MidiMapping.Message msg;
      while(budget-- > 0 && (msg = MidiDevices.poll()) != null) {
         last = msg;
         lastAt = System.currentTimeMillis();
         if (learning != null) {
            if (!msg.note() || !msg.noteOff()) {
               MAPPING.learn(learning, learningDeck, learningShifted, msg);
               learning = null;
               learningShifted = false;
               save();
            }
         } else {
            boolean shiftNow = isShiftActive();
            for(MidiMapping.Binding b : MAPPING.matching(msg, shiftNow)) {
               if (b.action() == MidiAction.SHIFT) {
                  if (b.toggle()) {
                     if (msg.pressed()) {
                        shiftToggled = !shiftToggled;
                     }
                  } else {
                     shiftHeld = msg.pressed();
                  }
               } else if (target != null) {
                  target.midi(b, msg);
               }
            }
         }
      }

      updateLights(target);
   }

   private static void updateLights(MidiController.Target target) {
      if (MidiDevices.hasOutput()) {
         if (target == null) {
            lightsOff();
         } else {
            boolean shiftNow = isShiftActive();
            for(MidiMapping.Binding b : MAPPING.bindings()) {
               if (b.action().led) {
                  if (b.action() != MidiAction.SHIFT && b.shifted() != shiftNow) {
                     continue;
                  }
                  boolean lit = b.action() == MidiAction.SHIFT ? shiftNow : target.midiLed(b.action(), b.deck());
                  Boolean prev = LIT.get(b);
                  if (prev == null || prev != lit) {
                     MidiDevices.light(b, lit);
                     LIT.put(b, lit);
                  }
               }
            }
         }
      }
   }

   private static void lightsOff() {
      if (!LIT.isEmpty()) {
         for(Map.Entry<MidiMapping.Binding, Boolean> entry : LIT.entrySet()) {
            if (entry.getValue()) {
               MidiDevices.light(entry.getKey(), false);
            }
         }
         LIT.clear();
      }
   }

   public static void shutdown() {
      lightsOff();
      resetShift();
      MidiDevices.close();
   }

   public interface Target {
      void midi(MidiMapping.Binding var1, MidiMapping.Message var2);

      boolean midiLed(MidiAction var1, int var2);
   }
}
