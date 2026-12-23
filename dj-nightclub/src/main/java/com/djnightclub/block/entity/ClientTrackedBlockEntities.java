package com.djnightclub.block.entity;

import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class ClientTrackedBlockEntities {
   private static final Set<ColoredLightBlockEntity> LIGHTS = ConcurrentHashMap.newKeySet();
   private static final Set<DJTableBlockEntity> TABLES = ConcurrentHashMap.newKeySet();
   private static final Set<PyroMachineBlockEntity> PYRO = ConcurrentHashMap.newKeySet();
   private static final Set<LightControllerBlockEntity> CONTROLLERS = ConcurrentHashMap.newKeySet();
   private static final Set<SpeakerBlockEntity> SPEAKERS = ConcurrentHashMap.newKeySet();

   private ClientTrackedBlockEntities() {
   }

   static void add(SyncedBlockEntity be) {
      if (be instanceof ColoredLightBlockEntity coloredlightblockentity) {
         LIGHTS.add(coloredlightblockentity);
      }

      if (be instanceof DJTableBlockEntity djtableblockentity) {
         TABLES.add(djtableblockentity);
      }

      if (be instanceof PyroMachineBlockEntity pyromachineblockentity) {
         PYRO.add(pyromachineblockentity);
      }

      if (be instanceof LightControllerBlockEntity lightcontrollerblockentity) {
         CONTROLLERS.add(lightcontrollerblockentity);
      }

      if (be instanceof SpeakerBlockEntity speakerblockentity) {
         SPEAKERS.add(speakerblockentity);
      }

   }

   static void remove(SyncedBlockEntity be) {
      LIGHTS.remove(be);
      TABLES.remove(be);
      PYRO.remove(be);
      CONTROLLERS.remove(be);
      SPEAKERS.remove(be);
   }

   public static Set<ColoredLightBlockEntity> lights() {
      return Collections.unmodifiableSet(LIGHTS);
   }

   public static Set<DJTableBlockEntity> tables() {
      return Collections.unmodifiableSet(TABLES);
   }

   public static Set<PyroMachineBlockEntity> pyro() {
      return Collections.unmodifiableSet(PYRO);
   }

   public static Set<LightControllerBlockEntity> controllers() {
      return Collections.unmodifiableSet(CONTROLLERS);
   }

   public static Set<SpeakerBlockEntity> speakers() {
      return Collections.unmodifiableSet(SPEAKERS);
   }

   public static void clear() {
      LIGHTS.clear();
      TABLES.clear();
      PYRO.clear();
      CONTROLLERS.clear();
      SPEAKERS.clear();
   }
}
