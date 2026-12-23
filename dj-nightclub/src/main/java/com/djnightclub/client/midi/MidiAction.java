package com.djnightclub.client.midi;

import java.util.Locale;

public enum MidiAction {
   PLAY(MidiAction.Kind.BUTTON, true, true),
   STOP(MidiAction.Kind.BUTTON, true, false),
   CUE_MONITOR(MidiAction.Kind.BUTTON, true, true),
   SYNC(MidiAction.Kind.BUTTON, true, false),
   LOAD(MidiAction.Kind.BUTTON, true, false),
   PREV(MidiAction.Kind.BUTTON, true, false),
   NEXT(MidiAction.Kind.BUTTON, true, false),
   HOTCUE_1(MidiAction.Kind.BUTTON, true, true),
   HOTCUE_2(MidiAction.Kind.BUTTON, true, true),
   HOTCUE_3(MidiAction.Kind.BUTTON, true, true),
   HOTCUE_4(MidiAction.Kind.BUTTON, true, true),
   HOTCUE_5(MidiAction.Kind.BUTTON, true, true),
   HOTCUE_6(MidiAction.Kind.BUTTON, true, true),
   HOTCUE_7(MidiAction.Kind.BUTTON, true, true),
   HOTCUE_8(MidiAction.Kind.BUTTON, true, true),
   HOTCUE_CLEAR_1(MidiAction.Kind.BUTTON, true, false),
   HOTCUE_CLEAR_2(MidiAction.Kind.BUTTON, true, false),
   HOTCUE_CLEAR_3(MidiAction.Kind.BUTTON, true, false),
   HOTCUE_CLEAR_4(MidiAction.Kind.BUTTON, true, false),
   HOTCUE_CLEAR_5(MidiAction.Kind.BUTTON, true, false),
   HOTCUE_CLEAR_6(MidiAction.Kind.BUTTON, true, false),
   HOTCUE_CLEAR_7(MidiAction.Kind.BUTTON, true, false),
   HOTCUE_CLEAR_8(MidiAction.Kind.BUTTON, true, false),
   LOOP_1(MidiAction.Kind.BUTTON, true, true),
   LOOP_2(MidiAction.Kind.BUTTON, true, true),
   LOOP_4(MidiAction.Kind.BUTTON, true, true),
   LOOP_8(MidiAction.Kind.BUTTON, true, true),
   LOOP_EXIT(MidiAction.Kind.BUTTON, true, false),
   VOLUME(MidiAction.Kind.ABSOLUTE, true, false),
   TEMPO(MidiAction.Kind.ABSOLUTE, true, false),
   TEMPO_RESET(MidiAction.Kind.BUTTON, true, false),
   GAIN(MidiAction.Kind.ABSOLUTE, true, false),
   HIGH(MidiAction.Kind.ABSOLUTE, true, false),
   MID(MidiAction.Kind.ABSOLUTE, true, false),
   LOW(MidiAction.Kind.ABSOLUTE, true, false),
   FILTER(MidiAction.Kind.ABSOLUTE, true, false),
   FX_MIX(MidiAction.Kind.ABSOLUTE, true, false),
   FX_PARAM(MidiAction.Kind.ABSOLUTE, true, false),
   FX_NEXT(MidiAction.Kind.BUTTON, true, false),
   FX_PREV(MidiAction.Kind.BUTTON, true, false),
   AUTO_NEXT(MidiAction.Kind.BUTTON, true, true),
   JOG(MidiAction.Kind.RELATIVE, true, false),
   JOG_TOUCH(MidiAction.Kind.TOUCH, true, false),
   SHIFT(MidiAction.Kind.TOUCH, false, true),
   CROSSFADER(MidiAction.Kind.ABSOLUTE, false, false),
   MASTER(MidiAction.Kind.ABSOLUTE, false, false),
   FADE(MidiAction.Kind.BUTTON, false, false),
   BROWSE(MidiAction.Kind.RELATIVE, false, false),
   BROWSE_PRESS(MidiAction.Kind.BUTTON, false, false),
   PAD_1(MidiAction.Kind.TOUCH, false, true),
   PAD_2(MidiAction.Kind.TOUCH, false, true),
   PAD_3(MidiAction.Kind.TOUCH, false, true),
   PAD_4(MidiAction.Kind.TOUCH, false, true),
   PAD_5(MidiAction.Kind.TOUCH, false, true),
   PAD_6(MidiAction.Kind.TOUCH, false, true),
   PAD_7(MidiAction.Kind.TOUCH, false, true),
   PAD_8(MidiAction.Kind.TOUCH, false, true);

   public final MidiAction.Kind kind;
   public final boolean perDeck;
   public final boolean led;

   private MidiAction(MidiAction.Kind kind, boolean perDeck, boolean led) {
      this.kind = kind;
      this.perDeck = perDeck;
      this.led = led;
   }

   public String translationKey() {
      return "dj_nightclub.midi.action." + this.name().toLowerCase(Locale.ROOT);
   }

   public int index() {
      String s = this.name();
      int i = s.lastIndexOf(95);
      if (i < 0) {
         return -1;
      } else {
         try {
            return Integer.parseInt(s.substring(i + 1)) - 1;
         } catch (NumberFormatException numberformatexception) {
            return -1;
         }
      }
   }

   public boolean isHotCue() {
      return this.name().startsWith("HOTCUE_") && !this.name().startsWith("HOTCUE_CLEAR_");
   }

   public boolean isHotCueClear() {
      return this.name().startsWith("HOTCUE_CLEAR_");
   }

   public boolean isPad() {
      return this.name().startsWith("PAD_");
   }

   public boolean isLoop() {
      return this.name().startsWith("LOOP_") && this != LOOP_EXIT;
   }

   public int loopBeats() {
      return this.isLoop() ? this.index() + 1 : 0;
   }

   public static enum Kind {
      BUTTON,
      TOUCH,
      ABSOLUTE,
      RELATIVE;
   }
}
