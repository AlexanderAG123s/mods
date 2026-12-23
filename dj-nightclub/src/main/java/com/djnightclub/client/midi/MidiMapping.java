package com.djnightclub.client.midi;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;

public final class MidiMapping {
   private final List<MidiMapping.Binding> bindings = new ArrayList<>();

   public List<MidiMapping.Binding> bindings() {
      return List.copyOf(this.bindings);
   }

   public MidiMapping.Binding find(MidiAction a, int deck) {
      return this.find(a, deck, false);
   }

   public MidiMapping.Binding find(MidiAction a, int deck, boolean shifted) {
      int d = a.perDeck ? deck : -1;
      boolean sh = a != MidiAction.SHIFT && shifted;
      for(MidiMapping.Binding b : this.bindings) {
         if (b.action() == a && b.deck() == d && b.shifted() == sh) {
            return b;
         }
      }
      return null;
   }

   public List<MidiMapping.Binding> matching(MidiMapping.Message m) {
      return this.matching(m, false);
   }

   public List<MidiMapping.Binding> matching(MidiMapping.Message m, boolean shiftActive) {
      List<MidiMapping.Binding> shiftButtons = new ArrayList<>();
      for(MidiMapping.Binding b : this.bindings) {
         if (b.action() == MidiAction.SHIFT && b.matches(m)) {
            shiftButtons.add(b);
         }
      }
      if (!shiftButtons.isEmpty()) {
         return shiftButtons;
      }

      if (shiftActive) {
         List<MidiMapping.Binding> shiftedList = new ArrayList<>();
         for(MidiMapping.Binding b : this.bindings) {
            if (b.shifted() && b.matches(m)) {
               shiftedList.add(b);
            }
         }
         if (!shiftedList.isEmpty()) {
            return shiftedList;
         }
      }

      List<MidiMapping.Binding> normalList = new ArrayList<>();
      for(MidiMapping.Binding b : this.bindings) {
         if (!b.shifted() && b.matches(m)) {
            normalList.add(b);
         }
      }
      return normalList;
   }

   public MidiMapping.Binding learn(MidiAction a, int deck, MidiMapping.Message m) {
      return this.learn(a, deck, false, m);
   }

   public MidiMapping.Binding learn(MidiAction a, int deck, boolean shifted, MidiMapping.Message m) {
      int d = a.perDeck ? deck : -1;
      boolean sh = a != MidiAction.SHIFT && shifted;
      this.bindings.removeIf((bx) -> {
         if (bx.action() == a && bx.deck() == d && bx.shifted() == sh) {
            return true;
         }
         return bx.shifted() == sh && bx.matches(m);
      });
      boolean centered = a.kind == MidiAction.Kind.RELATIVE && m.value() >= 48 && m.value() <= 80;
      MidiMapping.Binding binding = new MidiMapping.Binding(a, d, m.note(), m.channel(), m.number(), centered, sh, false, 1.0F, false);
      this.bindings.add(binding);
      return binding;
   }

   public void update(MidiMapping.Binding oldBinding, MidiMapping.Binding newBinding) {
      int idx = this.bindings.indexOf(oldBinding);
      if (idx >= 0) {
         this.bindings.set(idx, newBinding);
      }
   }

   public void clear(MidiAction a, int deck) {
      this.clear(a, deck, false);
   }

   public void clear(MidiAction a, int deck, boolean shifted) {
      int d = a.perDeck ? deck : -1;
      boolean sh = a != MidiAction.SHIFT && shifted;
      this.bindings.removeIf((b) -> b.action() == a && b.deck() == d && b.shifted() == sh);
   }

   public void clearAll() {
      this.bindings.clear();
   }

   public static float absolute(MidiMapping.Binding b, int value) {
      float f = Math.max(0.0F, Math.min(1.0F, (float)value / 127.0F));
      return b.invert() ? 1.0F - f : f;
   }

   public static int relative(MidiMapping.Binding b, int value) {
      int raw = b.centered() ? value - 64 : (value >= 64 ? value - 128 : value);
      if (b.invert()) {
         raw = -raw;
      }
      if (raw == 0) {
         return 0;
      }
      float scaled = raw * b.sensitivity();
      if (Math.abs(scaled) < 1.0F) {
         return raw > 0 ? 1 : -1;
      }
      return Math.round(scaled);
   }

   public JsonObject toJson(String device) {
      JsonObject jsonobject = new JsonObject();
      jsonobject.addProperty("device", device);
      JsonArray jsonarray = new JsonArray();

      for(MidiMapping.Binding b : this.bindings) {
         jsonarray.add(b.toJson());
      }

      jsonobject.add("bindings", jsonarray);
      return jsonobject;
   }

   public void load(JsonObject o) {
      this.bindings.clear();
      if (o.has("bindings")) {
         for(JsonElement el : o.getAsJsonArray("bindings")) {
            try {
               this.bindings.add(MidiMapping.Binding.fromJson(el.getAsJsonObject()));
            } catch (Exception ignored) {
            }
         }
      }
   }

   public static record Binding(
      MidiAction action,
      int deck,
      boolean note,
      int channel,
      int number,
      boolean centered,
      boolean shifted,
      boolean invert,
      float sensitivity,
      boolean toggle
   ) {
      public Binding(MidiAction action, int deck, boolean note, int channel, int number, boolean centered) {
         this(action, deck, note, channel, number, centered, false, false, 1.0F, false);
      }

      public boolean matches(MidiMapping.Message m) {
         return m.note() == this.note && m.channel() == this.channel && m.number() == this.number;
      }

      public String describe() {
         StringBuilder sb = new StringBuilder();
         if (this.shifted) {
            sb.append("[SHIFT] ");
         }
         sb.append(this.note ? "Note " : "CC ").append(this.number).append(" \u00b7 ch ").append(this.channel + 1);
         if (this.invert) {
            sb.append(" [INV]");
         }
         if (this.toggle) {
            sb.append(" [TGL]");
         }
         if (Math.abs(this.sensitivity - 1.0F) > 0.01F) {
            sb.append(" [").append(formatSens(this.sensitivity)).append("x]");
         }
         return sb.toString();
      }

      private static String formatSens(float s) {
         return s == (float)((int)s) ? String.valueOf((int)s) : String.format(java.util.Locale.ROOT, "%.2f", s).replaceAll("0+$", "").replaceAll("\\.$", "");
      }

      public Binding withInvert(boolean v) {
         return new Binding(this.action, this.deck, this.note, this.channel, this.number, this.centered, this.shifted, v, this.sensitivity, this.toggle);
      }

      public Binding withSensitivity(float v) {
         return new Binding(this.action, this.deck, this.note, this.channel, this.number, this.centered, this.shifted, this.invert, v, this.toggle);
      }

      public Binding withToggle(boolean v) {
         return new Binding(this.action, this.deck, this.note, this.channel, this.number, this.centered, this.shifted, this.invert, this.sensitivity, v);
      }

      public Binding withCentered(boolean v) {
         return new Binding(this.action, this.deck, this.note, this.channel, this.number, v, this.shifted, this.invert, this.sensitivity, this.toggle);
      }

      JsonObject toJson() {
         JsonObject o = new JsonObject();
         o.addProperty("action", this.action.name());
         o.addProperty("deck", this.deck);
         o.addProperty("type", this.note ? "note" : "cc");
         o.addProperty("channel", this.channel + 1);
         o.addProperty("number", this.number);
         if (this.centered) {
            o.addProperty("centered", true);
         }
         if (this.shifted) {
            o.addProperty("shifted", true);
         }
         if (this.invert) {
            o.addProperty("invert", true);
         }
         if (Math.abs(this.sensitivity - 1.0F) > 0.01F) {
            o.addProperty("sensitivity", this.sensitivity);
         }
         if (this.toggle) {
            o.addProperty("toggle", true);
         }
         return o;
      }

      static MidiMapping.Binding fromJson(JsonObject o) {
         MidiAction action = MidiAction.valueOf(o.get("action").getAsString());
         int deck = action.perDeck ? Math.max(0, Math.min(1, o.get("deck").getAsInt())) : -1;
         int ch = Math.max(1, Math.min(16, o.get("channel").getAsInt())) - 1;
         int num = Math.max(0, Math.min(127, o.get("number").getAsInt()));
         boolean centered = o.has("centered") && o.get("centered").getAsBoolean();
         boolean shifted = action != MidiAction.SHIFT && o.has("shifted") && o.get("shifted").getAsBoolean();
         boolean invert = o.has("invert") && o.get("invert").getAsBoolean();
         float sens = o.has("sensitivity") ? Math.max(0.1F, Math.min(5.0F, o.get("sensitivity").getAsFloat())) : 1.0F;
         boolean toggle = o.has("toggle") && o.get("toggle").getAsBoolean();
         return new MidiMapping.Binding(action, deck, "note".equals(o.get("type").getAsString()), ch, num, centered, shifted, invert, sens, toggle);
      }
   }

   public static record Message(boolean note, int channel, int number, int value, boolean noteOff) {
      public boolean pressed() {
         return this.note ? !this.noteOff && this.value > 0 : this.value >= 64;
      }

      public static MidiMapping.Message parse(int status, int data1, int data2) {
         int type = status & 240;
         int ch = status & 15;
         return switch (type) {
            case 128 -> new MidiMapping.Message(true, ch, data1, 0, true);
            case 144 -> new MidiMapping.Message(true, ch, data1, data2, data2 == 0);
            case 176 -> new MidiMapping.Message(false, ch, data1, data2, false);
            default -> null;
         };
      }

      public String describe() {
         return (this.note ? "Note " : "CC ") + this.number + " \u00b7 ch " + (this.channel + 1);
      }
   }
}
