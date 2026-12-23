package com.djnightclub.client.gui;

import com.djnightclub.util.ErrorText;
import java.util.Arrays;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class Theme {
   public static final int BACKDROP = -1073215216;
   public static final int PANEL = -266987230;
   public static final int PANEL_INNER = -14868176;
   public static final int PANEL_DARK = -15724006;
   public static final int BORDER = -13354420;
   public static final int BORDER_LIGHT = -11906456;
   public static final int TEXT = -1512204;
   public static final int TEXT_DIM = -7695450;
   public static final int CYAN = -16718337;
   public static final int MAGENTA = -55096;
   public static final int LIME = -8585392;
   public static final int ORANGE = -26082;
   public static final int RED = -49072;
   public static final int YT_RED = -54742;
   public static final int YELLOW = -7859;
   public static final int VIOLET = -5226241;

   private Theme() {
   }

   public static Component errorText(String s) {
      if (!ErrorText.isEncoded(s)) {
         return Component.literal(s == null ? "" : s);
      } else {
         String[] astring = s.substring(1).split(String.valueOf('\u0001'), -1);
         return Component.translatable(astring[0], (Object[])Arrays.copyOfRange(astring, 1, astring.length));
      }
   }

   public static int deckAccent(int deck) {
      return deck == 0 ? -16718337 : -55096;
   }

   public static void panel(GuiGraphics g, int x, int y, int w, int h) {
      g.fill(x, y, x + w, y + h, -266987230);
      g.renderOutline(x, y, w, h, -13354420);
   }

   public static void scissor(GuiGraphics g, int x0, int y0, int x1, int y1) {
      Matrix4f matrix4f = g.pose().last().pose();
      Vector3f vector3f = matrix4f.transformPosition((float)x0, (float)y0, 0.0F, new Vector3f());
      Vector3f vector3f1 = matrix4f.transformPosition((float)x1, (float)y1, 0.0F, new Vector3f());
      g.enableScissor((int)Math.floor((double)Math.min(vector3f.x, vector3f1.x)), (int)Math.floor((double)Math.min(vector3f.y, vector3f1.y)), (int)Math.ceil((double)Math.max(vector3f.x, vector3f1.x)), (int)Math.ceil((double)Math.max(vector3f.y, vector3f1.y)));
   }

   public static void inset(GuiGraphics g, int x, int y, int w, int h) {
      g.fill(x, y, x + w, y + h, -15724006);
      g.fill(x, y, x + w, y + 1, -16119024);
      g.fill(x, y + h - 1, x + w, y + h, -13354420);
   }

   public static void glowLine(GuiGraphics g, int x0, int y, int x1, int color) {
      g.fill(x0, y - 1, x1, y + 2, withAlpha(color, 48));
      g.fill(x0, y, x1, y + 1, color);
   }

   public static int withAlpha(int color, int alpha) {
      return alpha << 24 | color & 16777215;
   }

   public static int mix(int a, int b, float t) {
      int i = a >> 16 & 255;
      int j = a >> 8 & 255;
      int k = a & 255;
      int l = a >>> 24;
      int i1 = b >> 16 & 255;
      int j1 = b >> 8 & 255;
      int k1 = b & 255;
      int l1 = b >>> 24;
      int i2 = (int)((float)i + (float)(i1 - i) * t);
      int j2 = (int)((float)j + (float)(j1 - j) * t);
      int k2 = (int)((float)k + (float)(k1 - k) * t);
      int l2 = (int)((float)l + (float)(l1 - l) * t);
      return l2 << 24 | i2 << 16 | j2 << 8 | k2;
   }

   public static String formatTime(long ms) {
      if (ms < 0L) {
         return "--:--";
      } else {
         long i = ms / 1000L;
         long j = i / 3600L;
         return j > 0L ? String.format("%d:%02d:%02d", j, i / 60L % 60L, i % 60L) : String.format("%d:%02d", i / 60L, i % 60L);
      }
   }

   public static String formatSize(long bytes) {
      if (bytes < 1024L) {
         return bytes + " B";
      } else {
         return bytes < 1048576L ? String.format("%.1f KB", (double)bytes / 1024.0D) : String.format("%.1f MB", (double)bytes / 1048576.0D);
      }
   }
}
