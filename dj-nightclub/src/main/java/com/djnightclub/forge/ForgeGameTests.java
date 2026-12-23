package com.djnightclub.forge;

import com.djnightclub.gametest.DJNightclubGameTests;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;

@GameTestHolder("dj_nightclub")
public final class ForgeGameTests {
   private static final String EMPTY = "dj_nightclub:empty";

   private ForgeGameTests() {
   }

   @GameTest(
      template = "dj_nightclub:empty"
   )
   public static void djTableStatePersists(GameTestHelper h) {
      DJNightclubGameTests.djTableStatePersists(h);
   }

   @GameTest(
      template = "dj_nightclub:empty",
      batch = "dj_nightclub_queue"
   )
   public static void djTableQueueAutoNextAndRepeat(GameTestHelper h) {
      DJNightclubGameTests.djTableQueueAutoNextAndRepeat(h);
   }

   @GameTest(
      template = "dj_nightclub:empty",
      batch = "dj_nightclub_queue2"
   )
   public static void djTableQueueDoesNotRepeatManualFirst(GameTestHelper h) {
      DJNightclubGameTests.djTableQueueDoesNotRepeatManualFirst(h);
   }

   @GameTest(
      template = "dj_nightclub:empty",
      batch = "dj_nightclub_v14"
   )
   public static void woolColorRecipes(GameTestHelper h) {
      DJNightclubGameTests.woolColorRecipes(h);
   }

   @GameTest(
      template = "dj_nightclub:empty",
      batch = "dj_nightclub_v14"
   )
   public static void ventDuctsConnect(GameTestHelper h) {
      DJNightclubGameTests.ventDuctsConnect(h);
   }

   @GameTest(
      template = "dj_nightclub:empty",
      batch = "dj_nightclub_yt_cues"
   )
   public static void youtubeCuesAndLoops(GameTestHelper h) {
      DJNightclubGameTests.youtubeCuesAndLoops(h);
   }

   @GameTest(
      template = "dj_nightclub:empty",
      batch = "dj_nightclub_waves"
   )
   public static void videoWavesShared(GameTestHelper h) {
      DJNightclubGameTests.videoWavesShared(h);
   }

   @GameTest(
      template = "dj_nightclub:empty",
      batch = "dj_nightclub_show3"
   )
   public static void lightShowSnapshot(GameTestHelper h) {
      DJNightclubGameTests.lightShowSnapshot(h);
   }

   @GameTest(
      template = "dj_nightclub:empty",
      batch = "dj_nightclub_show2"
   )
   public static void lightShowFollowsPlayingTable(GameTestHelper h) {
      DJNightclubGameTests.lightShowFollowsPlayingTable(h);
   }

   @GameTest(
      template = "dj_nightclub:empty",
      batch = "dj_nightclub_show",
      timeoutTicks = 100
   )
   public static void lightShowFires(GameTestHelper h) {
      DJNightclubGameTests.lightShowFires(h);
   }

   @GameTest(
      template = "dj_nightclub:empty",
      batch = "dj_nightclub_cues"
   )
   public static void cueMemory(GameTestHelper h) {
      DJNightclubGameTests.cueMemory(h);
   }

   @GameTest(
      template = "dj_nightclub:empty",
      batch = "dj_nightclub_screens"
   )
   public static void videoScreenBridgeAim(GameTestHelper h) {
      DJNightclubGameTests.videoScreenBridgeAim(h);
   }

   @GameTest(
      template = "dj_nightclub:empty",
      batch = "dj_nightclub_screens"
   )
   public static void videoScreenGrows(GameTestHelper h) {
      DJNightclubGameTests.videoScreenGrows(h);
   }

   @GameTest(
      template = "dj_nightclub:empty",
      batch = "dj_nightclub_screens"
   )
   public static void videoScreenLinks(GameTestHelper h) {
      DJNightclubGameTests.videoScreenLinks(h);
   }

   @GameTest(
      template = "dj_nightclub:empty",
      batch = "dj_nightclub_screens"
   )
   public static void videoScreensJoin(GameTestHelper h) {
      DJNightclubGameTests.videoScreensJoin(h);
   }

   @GameTest(
      template = "dj_nightclub:empty",
      batch = "dj_nightclub_lamp"
   )
   public static void lampVanillaLightFollowsIntensity(GameTestHelper h) {
      DJNightclubGameTests.lampVanillaLightFollowsIntensity(h);
   }

   @GameTest(
      template = "dj_nightclub:empty",
      batch = "dj_nightclub_group"
   )
   public static void groupControlAppliesAmbientModes(GameTestHelper h) {
      DJNightclubGameTests.groupControlAppliesAmbientModes(h);
   }

   @GameTest(
      template = "dj_nightclub:empty",
      timeoutTicks = 200,
      batch = "dj_nightclub_demo"
   )
   public static void demoStageBuilds(GameTestHelper h) {
      DJNightclubGameTests.demoStageBuilds(h);
   }

   @GameTest(
      template = "dj_nightclub:empty",
      batch = "dj_nightclub_numbering"
   )
   public static void numberingIsUniquePerTypeAndSwaps(GameTestHelper h) {
      DJNightclubGameTests.numberingIsUniquePerTypeAndSwaps(h);
   }

   @GameTest(
      template = "dj_nightclub:empty"
   )
   public static void areaIsA51Cube(GameTestHelper h) {
      DJNightclubGameTests.areaIsA51Cube(h);
   }

   @GameTest(
      template = "dj_nightclub:empty",
      batch = "dj_nightclub_type"
   )
   public static void typeControlOnlyAffectsThatType(GameTestHelper h) {
      DJNightclubGameTests.typeControlOnlyAffectsThatType(h);
   }

   @GameTest(
      template = "dj_nightclub:empty"
   )
   public static void pyroFiresOnRedstonePulse(GameTestHelper h) {
      DJNightclubGameTests.pyroFiresOnRedstonePulse(h);
   }

   @GameTest(
      template = "dj_nightclub:empty"
   )
   public static void flameMachineBurnsEntities(GameTestHelper h) {
      DJNightclubGameTests.flameMachineBurnsEntities(h);
   }

   @GameTest(
      template = "dj_nightclub:empty"
   )
   public static void recipesAndLootTablesLoad(GameTestHelper h) {
      DJNightclubGameTests.recipesAndLootTablesLoad(h);
   }

   @GameTest(
      template = "dj_nightclub:empty",
      batch = "dj_nightclub_beat",
      timeoutTicks = 260
   )
   public static void beatSensorPulsesOnBeat(GameTestHelper h) {
      DJNightclubGameTests.beatSensorPulsesOnBeat(h);
   }

   @GameTest(
      template = "dj_nightclub:empty",
      batch = "dj_nightclub_sequencer",
      timeoutTicks = 300
   )
   public static void sequencerAdvancesOnBeats(GameTestHelper h) {
      DJNightclubGameTests.sequencerAdvancesOnBeats(h);
   }

   @GameTest(
      template = "dj_nightclub:empty"
   )
   public static void trussJoinsAndVipGate(GameTestHelper h) {
      DJNightclubGameTests.trussJoinsAndVipGate(h);
   }

   @GameTest(
      template = "dj_nightclub:empty"
   )
   public static void barStoolSeats(GameTestHelper h) {
      DJNightclubGameTests.barStoolSeats(h);
   }

   @GameTest(
      template = "dj_nightclub:empty"
   )
   public static void samplerPadsPersist(GameTestHelper h) {
      DJNightclubGameTests.samplerPadsPersist(h);
   }

   @GameTest(
      template = "dj_nightclub:empty"
   )
   public static void ledBarsFollowLines(GameTestHelper h) {
      DJNightclubGameTests.ledBarsFollowLines(h);
   }

   @GameTest(
      template = "dj_nightclub:empty"
   )
   public static void barCornersLikeStairs(GameTestHelper h) {
      DJNightclubGameTests.barCornersLikeStairs(h);
   }

   @GameTest(
      template = "dj_nightclub:empty"
   )
   public static void speakersConnectWithCable(GameTestHelper h) {
      DJNightclubGameTests.speakersConnectWithCable(h);
   }

   @GameTest(
      template = "dj_nightclub:empty",
      timeoutTicks = 200
   )
   public static void cocktailShakerMakesDrinks(GameTestHelper h) {
      DJNightclubGameTests.cocktailShakerMakesDrinks(h);
   }

   @GameTest(
      template = "dj_nightclub:empty"
   )
   public static void advancementsLoad(GameTestHelper h) {
      DJNightclubGameTests.advancementsLoad(h);
   }

   @GameTest(
      template = "dj_nightclub:empty"
   )
   public static void sequencerUsesPresets(GameTestHelper h) {
      DJNightclubGameTests.sequencerUsesPresets(h);
   }

   @GameTest(
      template = "dj_nightclub:empty"
   )
   public static void newLightsAndNeonText(GameTestHelper h) {
      DJNightclubGameTests.newLightsAndNeonText(h);
   }

   @GameTest(
      template = "dj_nightclub:empty"
   )
   public static void acousticDoorBlocksLight(GameTestHelper h) {
      DJNightclubGameTests.acousticDoorBlocksLight(h);
   }

   @GameTest(
      template = "dj_nightclub:empty"
   )
   public static void desksCanBeLocked(GameTestHelper h) {
      DJNightclubGameTests.desksCanBeLocked(h);
   }
}
