package com.djnightclub.client.audio;

import com.djnightclub.DJNightclub;
import com.djnightclub.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.EXTEfx;

public final class HeadphonesAudio {
   static final float GAIN = 0.75F;
   static final float GAIN_HF = 0.04F;
   private static final int MAX_SOURCE_ID = 4096;
   private static boolean wearing;
   private static boolean triedEfx;
   private static int filter = -1;
   private static int ticks;

   private HeadphonesAudio() {
   }

   public static void tick() {
      Minecraft minecraft = Minecraft.getInstance();
      boolean flag = minecraft.player != null && minecraft.player.getItemBySlot(EquipmentSlot.HEAD).is((Item)ModItems.HEADPHONES.get());
      if (flag != wearing) {
         wearing = flag;
         AudioEngine.get().setMuffle(flag ? 1.0F : 0.0F);
         applyToAllSources(flag);
         ticks = 0;
      } else if (wearing && ++ticks % 20 == 0) {
         applyToAllSources(true);
      }

   }

   public static boolean isWearing() {
      return wearing;
   }

   private static void applyToAllSources(boolean on) {
      try {
         if (!ensureFilter()) {
            return;
         }

         int i = on ? filter : 0;

         for(int j = 1; j < 4096; ++j) {
            if (AL10.alIsSource(j)) {
               AL10.alSourcei(j, 131077, i);
            }
         }
      } catch (LinkageError | RuntimeException runtimeexception) {
         DJNightclub.LOGGER.warn("No se pudo aplicar el filtro de los cascos a los sonidos del juego: {}", runtimeexception.toString());
         filter = -1;
      }

   }

   private static boolean ensureFilter() {
      if (filter != -1) {
         return true;
      } else if (triedEfx) {
         return false;
      } else {
         triedEfx = true;
         long i = ALC10.alcGetCurrentContext();
         if (i == 0L) {
            return false;
         } else {
            long j = ALC10.alcGetContextsDevice(i);
            if (j != 0L && ALC10.alcIsExtensionPresent(j, "ALC_EXT_EFX")) {
               filter = EXTEfx.alGenFilters();
               EXTEfx.alFilteri(filter, 32769, 1);
               EXTEfx.alFilterf(filter, 1, 0.75F);
               EXTEfx.alFilterf(filter, 2, 0.04F);
               return true;
            } else {
               DJNightclub.LOGGER.info("Cascos: OpenAL sin EFX; solo se apaga la m\u00fasica del mod");
               return false;
            }
         }
      }
   }

   public static void onSoundReload() {
      filter = -1;
      triedEfx = false;
      if (wearing) {
         wearing = false;
      }

   }

   public static void reset() {
      if (wearing) {
         wearing = false;
         AudioEngine.get().setMuffle(0.0F);
         applyToAllSources(false);
      }

   }
}
