package com.djnightclub.client.gui;

import java.util.Map;
import java.util.Optional;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

public final class CoverIcon {
   private static final Map<Character, String[]> GLYPHS = Map.ofEntries(Map.entry('A', new String[]{".#.", "#.#", "###", "#.#", "#.#"}), Map.entry('C', new String[]{".##", "#..", "#..", "#..", ".##"}), Map.entry('F', new String[]{"###", "#..", "##.", "#..", "#.."}), Map.entry('G', new String[]{".##", "#..", "#.#", "#.#", ".##"}), Map.entry('L', new String[]{"#..", "#..", "#..", "#..", "###"}), Map.entry('M', new String[]{"#.#", "###", "#.#", "#.#", "#.#"}), Map.entry('O', new String[]{".#.", "#.#", "#.#", "#.#", ".#."}), Map.entry('P', new String[]{"##.", "#.#", "##.", "#..", "#.."}), Map.entry('R', new String[]{"##.", "#.#", "##.", "#.#", "#.#"}), Map.entry('S', new String[]{".##", "#..", ".#.", "..#", "##."}), Map.entry('T', new String[]{"###", ".#.", ".#.", ".#.", ".#."}), Map.entry('U', new String[]{"#.#", "#.#", "#.#", "#.#", "###"}), Map.entry('V', new String[]{"#.#", "#.#", "#.#", "#.#", ".#."}), Map.entry('W', new String[]{"#.#", "#.#", "#.#", "###", "#.#"}), Map.entry('Y', new String[]{"#.#", "#.#", ".#.", ".#.", ".#."}), Map.entry('?', new String[]{"##.", "..#", ".#.", "...", ".#."}), Map.entry('0', new String[]{"###", "#.#", "#.#", "#.#", "###"}), Map.entry('1', new String[]{".#.", "##.", ".#.", ".#.", "###"}), Map.entry('2', new String[]{"##.", "..#", ".#.", "#..", "###"}), Map.entry('3', new String[]{"##.", "..#", ".#.", "..#", "##."}), Map.entry('4', new String[]{"#.#", "#.#", "###", "..#", "..#"}), Map.entry('5', new String[]{"###", "#..", "##.", "..#", "##."}), Map.entry('6', new String[]{".##", "#..", "###", "#.#", "###"}), Map.entry('7', new String[]{"###", "..#", ".#.", ".#.", ".#."}), Map.entry('8', new String[]{"###", "#.#", "###", "#.#", "###"}), Map.entry('9', new String[]{"###", "#.#", "###", "..#", "##."}));

   private CoverIcon() {
   }

   public static void draw(GuiGraphics g, Font font, int x, int y, int size, Optional<ResourceLocation> cover, String label, int color) {
      if (cover.isPresent()) {
         g.blit((ResourceLocation)cover.get(), x, y, size, size, 0.0F, 0.0F, 64, 64, 64, 64);
         g.renderOutline(x, y, size, size, 1073741824);
      } else {
         g.fill(x, y, x + size, y + size, -16053230);
         g.renderOutline(x, y, size, size, Theme.withAlpha(color, 144));
         if (!label.isEmpty()) {
            int i = size >= 26 ? 2 : 1;
            int j = width(label) * i;
            if (j <= size - 2) {
               int k = x + (size - j + 1) / 2;
               int l = y + (size - 5 * i + 1) / 2;

               for(char c0 : label.toCharArray()) {
                  String[] astring = GLYPHS.get(c0);
                  if (astring != null) {
                     for(int i1 = 0; i1 < 5; ++i1) {
                        for(int j1 = 0; j1 < astring[i1].length(); ++j1) {
                           if (astring[i1].charAt(j1) == '#') {
                              g.fill(k + j1 * i, l + i1 * i, k + (j1 + 1) * i, l + (i1 + 1) * i, color);
                           }
                        }
                     }

                     k += (astring[0].length() + 1) * i;
                  }
               }

            }
         }
      }
   }

   private static int width(String label) {
      int i = 0;

      for(char c0 : label.toCharArray()) {
         String[] astring = GLYPHS.get(c0);
         if (astring != null) {
            i += astring[0].length() + 1;
         }
      }

      return Math.max(0, i - 1);
   }
}
