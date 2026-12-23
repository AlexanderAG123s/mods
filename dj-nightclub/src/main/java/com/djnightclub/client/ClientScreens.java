package com.djnightclub.client;

import com.djnightclub.block.entity.ColoredLightBlockEntity;
import com.djnightclub.block.entity.DJTableBlockEntity;
import com.djnightclub.block.entity.LightControllerBlockEntity;
import com.djnightclub.block.entity.LockableDesk;
import com.djnightclub.block.entity.PyroControllerBlockEntity;
import com.djnightclub.block.entity.VideoScreenBlockEntity;
import com.djnightclub.client.gui.DJTableScreen;
import com.djnightclub.client.gui.GuideScreen;
import com.djnightclub.client.gui.LightConfigScreen;
import com.djnightclub.client.gui.LightControllerScreen;
import com.djnightclub.client.gui.PyroControllerScreen;
import com.djnightclub.client.gui.RenumberScreen;
import com.djnightclub.client.gui.VideoScreenConfigScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;

public final class ClientScreens {
   private ClientScreens() {
   }

   public static boolean lockedOut(BlockPos pos) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.level != null && minecraft.player != null) {
         BlockEntity blockentity = minecraft.level.getBlockEntity(pos);
         if (blockentity instanceof LockableDesk) {
            LockableDesk lockabledesk = (LockableDesk)blockentity;
            if (!lockabledesk.lock().canUse(minecraft.player)) {
               return true;
            }
         }
      }

      return false;
   }

   public static void openDJTable(BlockPos pos) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.level != null && minecraft.level.getBlockEntity(pos) instanceof DJTableBlockEntity) {
         minecraft.setScreen(new DJTableScreen(pos));
      }

   }

   public static void openLightConfig(BlockPos pos) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.level != null) {
         BlockEntity blockentity = minecraft.level.getBlockEntity(pos);
         if (blockentity instanceof ColoredLightBlockEntity) {
            ColoredLightBlockEntity coloredlightblockentity = (ColoredLightBlockEntity)blockentity;
            minecraft.setScreen(new LightConfigScreen(pos, coloredlightblockentity));
         }
      }

   }

   public static void openVideoScreen(BlockPos pos) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.level != null && minecraft.level.getBlockEntity(pos) instanceof VideoScreenBlockEntity) {
         minecraft.setScreen(new VideoScreenConfigScreen(pos));
      }

   }

   public static void openPyroController(BlockPos pos) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.level != null && minecraft.level.getBlockEntity(pos) instanceof PyroControllerBlockEntity) {
         minecraft.setScreen(new PyroControllerScreen(pos));
      }

   }

   public static void openRenumber(BlockPos controller, BlockPos target, ColoredLightBlockEntity light) {
      Minecraft.getInstance().setScreen(new RenumberScreen(controller, target, light));
   }

   public static void openGuide() {
      Minecraft.getInstance().setScreen(new GuideScreen());
   }

   public static void openLightController(BlockPos pos) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.level != null) {
         BlockEntity blockentity = minecraft.level.getBlockEntity(pos);
         if (blockentity instanceof LightControllerBlockEntity) {
            LightControllerBlockEntity lightcontrollerblockentity = (LightControllerBlockEntity)blockentity;
            minecraft.setScreen(new LightControllerScreen(pos, lightcontrollerblockentity));
         }
      }

   }
}
