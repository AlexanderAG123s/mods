package com.djnightclub.client;

import com.djnightclub.block.entity.ClientTrackedBlockEntities;
import com.djnightclub.block.entity.LightControllerBlockEntity;
import com.djnightclub.client.audio.AudioAnalysis;
import com.djnightclub.client.lighting.MusicContext;
import com.djnightclub.light.DropDetector;
import com.djnightclub.light.SceneAdvance;
import com.djnightclub.network.ModNetwork;
import com.djnightclub.network.SequencerPackets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

public final class SceneDropWatcher {
   private static final Map<BlockPos, DropDetector> DETECTORS = new HashMap<>();

   private SceneDropWatcher() {
   }

   public static void tick() {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.level != null && minecraft.player != null) {
         UUID uuid = minecraft.player.getUUID();
         long i = minecraft.level.getGameTime();
         Set<BlockPos> set = new HashSet();

         for(LightControllerBlockEntity lightcontrollerblockentity : ClientTrackedBlockEntities.controllers()) {
            if (lightcontrollerblockentity.isRunning() && lightcontrollerblockentity.advance() == SceneAdvance.DROP && uuid.equals(lightcontrollerblockentity.operator())) {
               BlockPos blockpos = lightcontrollerblockentity.getBlockPos();
               set.add(blockpos);
               AudioAnalysis audioanalysis = MusicContext.near(blockpos);
               if (DETECTORS.computeIfAbsent(blockpos, (k) -> {
                  return new DropDetector();
               }).update(audioanalysis.isSilent() ? 0.0F : audioanalysis.bass(), i)) {
                  ModNetwork.sendToServer(new SequencerPackets.Drop(blockpos));
               }
            }
         }

         DETECTORS.keySet().retainAll(set);
      } else {
         DETECTORS.clear();
      }
   }
}
