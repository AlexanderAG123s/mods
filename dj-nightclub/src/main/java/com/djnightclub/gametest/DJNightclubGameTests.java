package com.djnightclub.gametest;

import com.djnightclub.DJNightclub;
import com.djnightclub.advancement.ModAdvancements;
import com.djnightclub.block.AcousticDoorBlock;
import com.djnightclub.block.BarCounterBlock;
import com.djnightclub.block.BeatSensorBlock;
import com.djnightclub.block.DJTableBlock;
import com.djnightclub.block.DeskBlocks;
import com.djnightclub.block.DiscoSpotlightBlock;
import com.djnightclub.block.LedBarBlock;
import com.djnightclub.block.LightBlockHelper;
import com.djnightclub.block.TrussBlock;
import com.djnightclub.block.VentDuctBlock;
import com.djnightclub.block.VideoScreenBlock;
import com.djnightclub.block.VipGateBlock;
import com.djnightclub.block.VipPostBlock;
import com.djnightclub.block.WallFanBlock;
import com.djnightclub.block.entity.BeatSensorBlockEntity;
import com.djnightclub.block.entity.CocktailShakerBlockEntity;
import com.djnightclub.block.entity.ColoredLightBlockEntity;
import com.djnightclub.block.entity.DJTableBlockEntity;
import com.djnightclub.block.entity.DeskLock;
import com.djnightclub.block.entity.DiscoSpotlightBlockEntity;
import com.djnightclub.block.entity.LaserBlockEntity;
import com.djnightclub.block.entity.LightControllerBlockEntity;
import com.djnightclub.block.entity.NeonSignBlockEntity;
import com.djnightclub.block.entity.PyroMachineBlockEntity;
import com.djnightclub.block.entity.SpeakerBlockEntity;
import com.djnightclub.block.entity.VideoScreenBlockEntity;
import com.djnightclub.cocktail.Cocktail;
import com.djnightclub.command.DemoStage;
import com.djnightclub.dj.ChannelSettings;
import com.djnightclub.dj.CueMemory;
import com.djnightclub.dj.DeckFx;
import com.djnightclub.dj.DeckState;
import com.djnightclub.dj.PlayState;
import com.djnightclub.dj.QueueEntry;
import com.djnightclub.dj.QueueMode;
import com.djnightclub.dj.RepeatMode;
import com.djnightclub.dj.SourceType;
import com.djnightclub.dj.VideoWave;
import com.djnightclub.dj.VideoWaveStore;
import com.djnightclub.entity.SeatEntity;
import com.djnightclub.item.AudioCableItem;
import com.djnightclub.item.GlowStickItem;
import com.djnightclub.light.AmbientMode;
import com.djnightclub.light.ColorMode;
import com.djnightclub.light.LightConfig;
import com.djnightclub.light.LightGroupService;
import com.djnightclub.light.LightShow;
import com.djnightclub.light.LightType;
import com.djnightclub.light.MovePattern;
import com.djnightclub.light.MovementMode;
import com.djnightclub.light.SceneAdvance;
import com.djnightclub.network.ControllerPackets;
import com.djnightclub.registry.ModBlocks;
import com.djnightclub.registry.ModEffects;
import com.djnightclub.registry.ModItems;
import com.djnightclub.screen.ScreenContent;
import com.djnightclub.screen.ScreenGroups;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.Function;
import net.minecraft.advancements.Advancement;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.Direction.Axis;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class DJNightclubGameTests {
   private static final int UP = 101;

   private DJNightclubGameTests() {
   }

   public static void djTableStatePersists(GameTestHelper h) {
      BlockPos blockpos = new BlockPos(2, 1, 2);
      h.setBlock(blockpos, (Block)ModBlocks.DJ_TABLE.get());
      DJTableBlockEntity djtableblockentity = (DJTableBlockEntity)h.getBlockEntity(blockpos);
      long i = h.getLevel().getGameTime();
      djtableblockentity.deck(0).loadLocal("set/intro.ogg", 3000L);
      djtableblockentity.deck(0).play(i);
      djtableblockentity.deck(1).loadYouTube("dQw4w9WgXcQ", "V\u00eddeo");
      djtableblockentity.setCrossfader(0.25F);
      djtableblockentity.setMaster(0.6F);
      djtableblockentity.deck(0).setChannel(ChannelSettings.DEFAULT.withLow(0.0F).withFx(DeckFx.ECHO));
      djtableblockentity.commit();
      h.assertTrue(h.getBlockState(blockpos).getValue(DJTableBlock.PLAYING), "el bloque debe indicar reproducci\u00f3n");
      CompoundTag compoundtag = djtableblockentity.saveWithFullMetadata();
      BlockEntity blockentity = BlockEntity.loadStatic(h.absolutePos(blockpos), h.getBlockState(blockpos), compoundtag);
      h.assertTrue(blockentity instanceof DJTableBlockEntity, "tipo de entidad cargada");
      DJTableBlockEntity djtableblockentity1 = (DJTableBlockEntity)blockentity;
      h.assertTrue(djtableblockentity1.deck(0).trackId().equals("set/intro.ogg"), "pista del deck A");
      h.assertTrue(djtableblockentity1.deck(0).state() == PlayState.PLAYING, "estado del deck A");
      h.assertTrue(djtableblockentity1.deck(1).title().equals("V\u00eddeo"), "t\u00edtulo del deck B");
      h.assertTrue((double)Math.abs(djtableblockentity1.getCrossfader() - 0.25F) < 1.0E-6D, "crossfader");
      h.assertTrue(djtableblockentity1.deck(0).channel().low() == 0.0F && djtableblockentity1.deck(0).channel().fx() == DeckFx.ECHO, "ecualizador y efecto del canal");
      h.runAfterDelay(80L, () -> {
         h.assertTrue(djtableblockentity.deck(0).state() == PlayState.STOPPED, "el deck debe detenerse al terminar");
         h.assertFalse(h.getBlockState(blockpos).getValue(DJTableBlock.PLAYING), "indicador apagado");
         h.succeed();
      });
   }

   public static void djTableQueueAutoNextAndRepeat(GameTestHelper h) {
      BlockPos blockpos = new BlockPos(2, 1, 2);
      h.setBlock(blockpos, (Block)ModBlocks.DJ_TABLE.get());
      DJTableBlockEntity djtableblockentity = (DJTableBlockEntity)h.getBlockEntity(blockpos);
      long i = h.getLevel().getGameTime();
      QueueEntry queueentry = QueueEntry.of(SourceType.LOCAL_FILE, "set/one.ogg", "", 1000L, "Uno").orElseThrow();
      QueueEntry queueentry1 = QueueEntry.of(SourceType.LOCAL_FILE, "set/two.ogg", "", 1000L, "Dos").orElseThrow();
      QueueEntry queueentry2 = QueueEntry.of(SourceType.YOUTUBE, "dQw4w9WgXcQ", "", 0L, "V\u00eddeo").orElseThrow();
      djtableblockentity.queueAdd(List.of(queueentry, queueentry1, queueentry2));
      h.assertTrue(djtableblockentity.queueNextIndex() == 0, "la siguiente es la primera");
      h.assertTrue(djtableblockentity.loadNextFromQueue(0, true, i), "cargar la primera de la cola");
      h.assertTrue(djtableblockentity.deck(0).trackId().equals("set/one.ogg") && djtableblockentity.queue().size() == 3, "la primera se queda en la cola");
      h.assertTrue(djtableblockentity.queuePlayed(0) && djtableblockentity.queueCurrent() == 0 && djtableblockentity.queueNextIndex() == 1, "marcada como sonada; siguiente, la segunda");
      djtableblockentity.queueMove(1, 1);
      h.assertTrue(djtableblockentity.queueNextIndex() == 1 && djtableblockentity.queue().get(1).id().equals("dQw4w9WgXcQ"), "al mover, la siguiente es la primera sin sonar");
      djtableblockentity.queueMove(1, 1);
      djtableblockentity.deck(0).setAutoNext(true);
      djtableblockentity.deck(1).loadLocal("set/loop.ogg", 1000L);
      djtableblockentity.deck(1).setRepeat(RepeatMode.ONE);
      djtableblockentity.deck(1).play(i);
      djtableblockentity.commit();
      CompoundTag compoundtag = djtableblockentity.saveWithFullMetadata();
      DJTableBlockEntity djtableblockentity1 = (DJTableBlockEntity)BlockEntity.loadStatic(h.absolutePos(blockpos), h.getBlockState(blockpos), compoundtag);
      h.assertTrue(djtableblockentity1.queue().equals(djtableblockentity.queue()) && djtableblockentity1.queuePlayed(0) && !djtableblockentity1.queuePlayed(1), "la cola se guarda con la mesa");
      h.assertTrue(djtableblockentity1.deck(0).autoNext() && djtableblockentity1.deck(1).repeat() == RepeatMode.ONE, "ajustes de los decks guardados");
      h.runAfterDelay(30L, () -> {
         h.assertTrue(djtableblockentity.deck(0).trackId().equals("set/two.ogg"), "siguiente autom\u00e1tico: " + djtableblockentity.deck(0).trackId());
         h.assertTrue(djtableblockentity.deck(0).isPlaying(), "la siguiente suena");
         h.assertTrue(djtableblockentity.queue().size() == 3 && djtableblockentity.queueNextIndex() == 2, "queda el v\u00eddeo por sonar");
         h.assertTrue(djtableblockentity.deck(1).isPlaying() && djtableblockentity.deck(1).trackId().equals("set/loop.ogg"), "repetir esta canci\u00f3n: sigue sonando");
         h.assertTrue(djtableblockentity.deck(1).positionMs(h.getLevel().getGameTime()) < 1000L, "y vuelve a empezar");
         djtableblockentity.deck(1).setRepeat(RepeatMode.OFF);
         djtableblockentity.deck(1).stop();
         djtableblockentity.loadNextFromQueue(1, true, h.getLevel().getGameTime());
         h.assertTrue(djtableblockentity.deck(1).durationMs() == 0L, "v\u00eddeo sin duraci\u00f3n");
         djtableblockentity.deck(1).setDuration(1000L);
         h.assertTrue(djtableblockentity.deck(1).durationMs() == 1000L, "duraci\u00f3n del v\u00eddeo");
         djtableblockentity.deck(1).setDuration(5000L);
         h.assertTrue(djtableblockentity.deck(1).durationMs() == 1000L, "solo la primera vez");
         h.assertTrue(djtableblockentity.queueNextIndex() == -1 && !djtableblockentity.loadNextFromQueue(0, false, 0L), "cola terminada");
         djtableblockentity.setQueueMode(QueueMode.REPEAT);
         h.assertTrue(djtableblockentity.queueNextIndex() == 0, "repetir lista: vuelve a la primera");
         djtableblockentity.loadNextFromQueue(0, false, 0L);
         h.assertTrue(djtableblockentity.queuePlayed(0) && !djtableblockentity.queuePlayed(1) && !djtableblockentity.queuePlayed(2), "vuelta nueva");
         djtableblockentity.setQueueMode(QueueMode.SHUFFLE);
         Set<Integer> set = new HashSet<>();

         for(int j = 0; j < 2; ++j) {
            h.assertTrue(djtableblockentity.loadNextFromQueue(0, false, 0L), "aleatorio: siempre hay siguiente");
            set.add(djtableblockentity.queueCurrent());
         }

         h.assertTrue(set.equals(Set.of(1, 2)), "aleatorio: las que faltaban en la vuelta " + String.valueOf((Object)set));
         int k = djtableblockentity.queueCurrent();
         djtableblockentity.loadNextFromQueue(0, false, 0L);
         h.assertTrue(djtableblockentity.queueCurrent() != k, "vuelta nueva sin repetir la \u00faltima");
         djtableblockentity.queueRemove(0);
         h.assertTrue(djtableblockentity.queue().size() == 2, "quitar");
         h.succeed();
      });
   }

   public static void djTableQueueDoesNotRepeatManualFirst(GameTestHelper h) {
      BlockPos blockpos = new BlockPos(2, 1, 2);
      h.setBlock(blockpos, (Block)ModBlocks.DJ_TABLE.get());
      DJTableBlockEntity djtableblockentity = (DJTableBlockEntity)h.getBlockEntity(blockpos);
      long i = h.getLevel().getGameTime();
      QueueEntry queueentry = QueueEntry.of(SourceType.LOCAL_FILE, "set/x.ogg", "", 1000L, "X").orElseThrow();
      QueueEntry queueentry1 = QueueEntry.of(SourceType.LOCAL_FILE, "set/y.ogg", "", 1000L, "Y").orElseThrow();
      djtableblockentity.queueAdd(List.of(queueentry, queueentry1));
      djtableblockentity.deck(1).loadLocal("set/x.ogg", 1000L);
      djtableblockentity.noteLoaded(1);
      h.assertTrue(djtableblockentity.queuePlayed(0) && djtableblockentity.queueNextIndex() == 1, "cargada a mano: cuenta como puesta");
      djtableblockentity.queueClear();
      djtableblockentity.deck(0).loadLocal("set/x.ogg", 1000L);
      djtableblockentity.queueAdd(List.of(queueentry, queueentry1));
      djtableblockentity.deck(0).setAutoNext(true);
      djtableblockentity.deck(0).play(i);
      h.runAfterDelay(30L, () -> {
         h.assertTrue(djtableblockentity.deck(0).trackId().equals("set/y.ogg"), "al acabar, la siguiente de verdad: " + djtableblockentity.deck(0).trackId());
         h.assertTrue(djtableblockentity.queuePlayed(0) && djtableblockentity.queuePlayed(1), "las dos marcadas");
         h.succeed();
      });
   }

   public static void woolColorRecipes(GameTestHelper h) {
      RecipeManager recipemanager = h.getLevel().getRecipeManager();
      RegistryAccess registryaccess = h.getLevel().registryAccess();

      for(DyeColor dyecolor : DyeColor.values()) {
         float[] afloat = dyecolor.getTextureDiffuseColors();
         int i = ((int)(afloat[0] * 255.0F) << 16) | ((int)(afloat[1] * 255.0F) << 8) | (int)(afloat[2] * 255.0F);
         Recipe<?> recipeholder = recipemanager.byKey(DJNightclub.id("headphones_" + dyecolor.getName())).orElse(null);
         h.assertTrue(recipeholder != null, "receta de cascos " + dyecolor.getName());
         ItemStack itemstack = recipeholder.getResultItem(registryaccess);
         int j = ModItems.getHeadphonesColor(itemstack) & 16777215;
         if (dyecolor != DyeColor.WHITE) {
            h.assertTrue(j == i, "cascos " + dyecolor.getName() + ": " + Integer.toHexString(j));
         }

         Recipe<?> recipeholder1 = recipemanager.byKey(DJNightclub.id("glow_stick_" + dyecolor.getName())).orElse(null);
         h.assertTrue(recipeholder1 != null, "receta de palo de luz " + dyecolor.getName());
         int k = GlowStickItem.settings(recipeholder1.getResultItem(registryaccess)).colors()[0];
         h.assertTrue(k == i, "palo de luz " + dyecolor.getName() + ": " + Integer.toHexString(k));
      }

      h.succeed();
   }

   public static void ventDuctsConnect(GameTestHelper h) {
      BlockState blockstate = ((VentDuctBlock)ModBlocks.VENTILATION_DUCT.get()).defaultBlockState();
      BlockPos blockpos = new BlockPos(1, 2, 1);
      BlockPos blockpos1 = blockpos.east();
      BlockPos blockpos2 = blockpos1.south();

      for(BlockPos blockpos3 : new BlockPos[]{blockpos, blockpos1, blockpos2}) {
         h.setBlock(blockpos3, blockstate);
      }

      h.setBlock(blockpos.west(), (BlockState)((WallFanBlock)ModBlocks.WALL_FAN.get()).defaultBlockState().setValue(WallFanBlock.FACING, Direction.WEST));

      for(BlockPos blockpos5 : new BlockPos[]{blockpos, blockpos1, blockpos2}) {
         BlockPos blockpos4 = h.absolutePos(blockpos5);
         h.getLevel().setBlock(blockpos4, Block.updateFromNeighbourShapes(h.getLevel().getBlockState(blockpos4), h.getLevel(), blockpos4), 3);
      }

      BlockState blockstate1 = h.getBlockState(blockpos);
      BlockState blockstate2 = h.getBlockState(blockpos1);
      h.assertTrue(blockstate1.getValue(VentDuctBlock.EAST) && blockstate1.getValue(VentDuctBlock.WEST), "recto y al ventilador");
      h.assertTrue(blockstate2.getValue(VentDuctBlock.WEST) && blockstate2.getValue(VentDuctBlock.SOUTH) && !blockstate2.getValue(VentDuctBlock.EAST), "esquina");
      h.assertTrue(!blockstate1.getValue(VentDuctBlock.UP), "arriba no hay nada");
      h.setBlock(blockpos2.south(), Blocks.STONE);
      h.assertTrue(h.getBlockState(blockpos2).getValue(VentDuctBlock.SOUTH), "entra en la pared");
      h.succeed();
   }

   public static void youtubeCuesAndLoops(GameTestHelper h) {
      h.setBlock(new BlockPos(1, 1, 1), (Block)ModBlocks.DJ_TABLE.get());
      DJTableBlockEntity djtableblockentity = (DJTableBlockEntity)h.getBlockEntity(new BlockPos(1, 1, 1));
      DeckState deckstate = djtableblockentity.deck(0);
      long i = h.getLevel().getGameTime();
      deckstate.loadYouTube("dQw4w9WgXcQ", "V\u00eddeo");
      deckstate.setDuration(200000L);
      deckstate.seek(30000L, i);
      deckstate.setCue(2, i);
      h.assertTrue(deckstate.cue(2) == 30000L, "punto de memoria en YouTube: " + deckstate.cue(2));
      CueMemory.remember(h.getLevel().getServer(), deckstate);
      deckstate.setLoop(30000L, 2000L, i);
      h.assertTrue(deckstate.hasLoop(), "bucle en YouTube");
      deckstate.eject();
      deckstate.loadYouTube("dQw4w9WgXcQ", "V\u00eddeo");
      CueMemory.restore(h.getLevel().getServer(), deckstate);
      h.assertTrue(deckstate.cue(2) == 30000L, "al volver a cargarlo, su punto vuelve");
      h.succeed();
   }

   public static void videoWavesShared(GameTestHelper h) {
      MinecraftServer minecraftserver = h.getLevel().getServer();
      String s = "dQw4w9WgXcQ";
      VideoWave videowave = new VideoWave();
      videowave.record(5, 0.9F);
      VideoWaveStore.add(minecraftserver, s, videowave);
      VideoWave videowave1 = new VideoWave();
      videowave1.record(5, 0.1F);
      videowave1.record(6, 0.4F);
      VideoWaveStore.add(minecraftserver, s, videowave1);
      VideoWave videowave2 = VideoWaveStore.get(minecraftserver, s);
      h.assertTrue(videowave2 != null && videowave2.heardCount() == 2, "se juntan los dos");
      h.assertTrue(Math.abs(videowave2.level(5) - 0.9F) < 0.01F, "lo primero no se pisa");
      h.assertTrue(VideoWaveStore.get(minecraftserver, "no-valido") == null, "id no v\u00e1lido: nada");
      VideoWaveStore.clear(minecraftserver);
      h.assertTrue(VideoWaveStore.get(minecraftserver, s) == null, "se puede borrar");
      h.succeed();
   }

   public static void lightShowSnapshot(GameTestHelper h) {
      BlockPos blockpos = new BlockPos(1, 1, 1);
      BlockPos blockpos1 = new BlockPos(3, 1, 1);
      BlockPos blockpos2 = new BlockPos(5, 1, 1);
      h.setBlock(blockpos, (Block)ModBlocks.DJ_TABLE.get());
      h.setBlock(blockpos1, (Block)ModBlocks.LIGHT_CONTROLLER.get());
      h.setBlock(blockpos2, (Block)ModBlocks.RGB_LAMP.get());
      DJTableBlockEntity djtableblockentity = (DJTableBlockEntity)h.getBlockEntity(blockpos);
      LightControllerBlockEntity lightcontrollerblockentity = (LightControllerBlockEntity)h.getBlockEntity(blockpos1);
      ColoredLightBlockEntity coloredlightblockentity = (ColoredLightBlockEntity)h.getBlockEntity(blockpos2);
      coloredlightblockentity.setOn(true);
      coloredlightblockentity.setColor(16711680);
      coloredlightblockentity.commit();
      DeckState deckstate = djtableblockentity.deck(0);
      deckstate.loadLocal("foto.mp3", 120000L, "");
      deckstate.setVolume(1.0F);
      deckstate.play(h.getLevel().getGameTime());
      h.assertTrue(lightcontrollerblockentity.addShowCue(LightShow.Kind.SNAPSHOT, 0, -1), "se a\u00f1ade la foto");
      coloredlightblockentity.setColor(255);
      coloredlightblockentity.commit();
      lightcontrollerblockentity.setShowOn(true);
      h.runAfterDelay(10L, () -> {
         h.assertTrue(coloredlightblockentity.getColor() == 16711680, "vuelve a como estaba: " + Integer.toHexString(coloredlightblockentity.getColor()));
         h.succeed();
      });
   }

   public static void lightShowFollowsPlayingTable(GameTestHelper h) {
      BlockPos blockpos = new BlockPos(3, 1, 1);
      BlockPos blockpos1 = new BlockPos(7, 1, 1);
      BlockPos blockpos2 = new BlockPos(2, 1, 1);
      h.setBlock(blockpos, (Block)ModBlocks.DJ_TABLE.get());
      h.setBlock(blockpos1, (Block)ModBlocks.DJ_TABLE.get());
      h.setBlock(blockpos2, (Block)ModBlocks.LIGHT_CONTROLLER.get());
      DJTableBlockEntity djtableblockentity = (DJTableBlockEntity)h.getBlockEntity(blockpos);
      DJTableBlockEntity djtableblockentity1 = (DJTableBlockEntity)h.getBlockEntity(blockpos1);
      djtableblockentity.deck(0).loadLocal("parada.mp3", 120000L, "");
      djtableblockentity1.deck(0).loadLocal("sonando.mp3", 120000L, "");
      djtableblockentity1.deck(0).setVolume(1.0F);
      djtableblockentity1.deck(0).play(h.getLevel().getGameTime());
      DeckState deckstate = LightControllerBlockEntity.showDeck(h.getLevel(), h.absolutePos(blockpos2));
      h.assertTrue(deckstate != null && deckstate.trackId().equals("sonando.mp3"), "sigue la mesa que suena: " + (deckstate == null ? "ninguna" : deckstate.trackId()));
      h.succeed();
   }

   public static void lightShowFires(GameTestHelper h) {
      BlockPos blockpos = new BlockPos(1, 1, 1);
      BlockPos blockpos1 = new BlockPos(3, 1, 1);
      BlockPos blockpos2 = new BlockPos(5, 1, 1);
      h.setBlock(blockpos, (Block)ModBlocks.DJ_TABLE.get());
      h.setBlock(blockpos1, (Block)ModBlocks.LIGHT_CONTROLLER.get());
      h.setBlock(blockpos2, (Block)ModBlocks.RGB_LAMP.get());
      DJTableBlockEntity djtableblockentity = (DJTableBlockEntity)h.getBlockEntity(blockpos);
      LightControllerBlockEntity lightcontrollerblockentity = (LightControllerBlockEntity)h.getBlockEntity(blockpos1);
      ColoredLightBlockEntity coloredlightblockentity = (ColoredLightBlockEntity)h.getBlockEntity(blockpos2);
      coloredlightblockentity.setOn(true);
      coloredlightblockentity.commit();
      DeckState deckstate = djtableblockentity.deck(0);
      deckstate.loadLocal("show_prueba.mp3", 120000L, "");
      deckstate.setVolume(1.0F);
      deckstate.play(h.getLevel().getGameTime());
      String s = CueMemory.key(deckstate);
      lightcontrollerblockentity.show().add(s, "Prueba", new LightShow.Cue(500L, LightShow.Kind.LIGHTS_OFF, 0));
      lightcontrollerblockentity.setShowOn(true);
      h.runAfterDelay(4L, () -> {
         h.assertTrue(coloredlightblockentity.isOn(), "antes de los 0,5 s sigue encendida");
      });
      h.runAfterDelay(30L, () -> {
         h.assertFalse(coloredlightblockentity.isOn(), "a los 0,5 s se apaga sola");
         h.succeed();
      });
   }

   public static void cueMemory(GameTestHelper h) {
      MinecraftServer minecraftserver = h.getLevel().getServer();
      DeckState deckstate = new DeckState();
      deckstate.loadLocal("prueba_cues.mp3", 200000L, "");
      deckstate.play(0L);
      deckstate.setCue(0, 0L);
      deckstate.seek(150000L, 0L);
      deckstate.setCue(7, 0L);
      CueMemory.remember(minecraftserver, deckstate);
      deckstate.loadLocal("otra.mp3", 100000L, "");
      CueMemory.restore(minecraftserver, deckstate);
      h.assertTrue(deckstate.cue(0) < 0L && deckstate.cue(7) < 0L, "otra canci\u00f3n: sin puntos");
      deckstate.loadLocal("prueba_cues.mp3", 200000L, "");
      CueMemory.restore(minecraftserver, deckstate);
      h.assertTrue(deckstate.cue(0) >= 0L && deckstate.cue(0) < 1000L, "el punto 1 vuelve: " + deckstate.cue(0));
      h.assertTrue(Math.abs(deckstate.cue(7) - 150000L) < 1000L, "el punto 8 vuelve: " + deckstate.cue(7));
      deckstate.clearCue(0);
      deckstate.clearCue(7);
      CueMemory.remember(minecraftserver, deckstate);
      deckstate.loadLocal("prueba_cues.mp3", 200000L, "");
      CueMemory.restore(minecraftserver, deckstate);
      h.assertTrue(deckstate.cue(0) < 0L && deckstate.cue(7) < 0L, "olvidados");
      h.succeed();
   }

   public static void videoScreenLinks(GameTestHelper h) {
      BlockState blockstate = (BlockState)((VideoScreenBlock)ModBlocks.VIDEO_SCREEN.get()).defaultBlockState().setValue(VideoScreenBlock.FACING, Direction.NORTH);

      for(BlockPos blockpos : new BlockPos[]{new BlockPos(2, 2, 1), new BlockPos(1, 2, 1), new BlockPos(3, 2, 1), new BlockPos(2, 1, 1), new BlockPos(2, 3, 1)}) {
         h.setBlock(blockpos, blockstate);
      }

      Map<BlockPos, Integer> map = new HashMap<>();
      Set<BlockPos> set = new HashSet();

      for(BlockPos blockpos1 : new BlockPos[]{new BlockPos(2, 2, 1), new BlockPos(1, 2, 1), new BlockPos(3, 2, 1), new BlockPos(2, 1, 1), new BlockPos(2, 3, 1)}) {
         ScreenGroups.Group screengroups$group = ((VideoScreenBlockEntity)h.getBlockEntity(blockpos1)).group();
         h.assertTrue(screengroups$group.members().contains(h.absolutePos(blockpos1)), "la cruz: cada una dentro de su grupo " + String.valueOf((Object)blockpos1));
         if (set.add(screengroups$group.origin())) {
            for(BlockPos blockpos2 : screengroups$group.members()) {
               map.merge(blockpos2, 1, Integer::sum);
            }
         }
      }

      h.assertTrue(map.size() == 5 && map.values().stream().allMatch((n) -> {
         return n == 1;
      }), "la cruz: sin solaparse " + String.valueOf((Object)map));

      for(int i = 1; i <= 3; ++i) {
         h.setBlock(new BlockPos(i, 2, 4), blockstate);
      }

      VideoScreenBlockEntity videoscreenblockentity = (VideoScreenBlockEntity)h.getBlockEntity(new BlockPos(2, 2, 4));
      VideoScreenBlockEntity videoscreenblockentity1 = (VideoScreenBlockEntity)h.getBlockEntity(new BlockPos(1, 2, 4));
      h.assertTrue(videoscreenblockentity1.group().width() == 3, "fila de 3 junta");
      videoscreenblockentity.setLink(12345);
      h.assertTrue(videoscreenblockentity1.group().width() == 1 && videoscreenblockentity.group().width() == 1, "con otro enlace no se junta");
      videoscreenblockentity.setLink(0);
      ScreenContent screencontent = ScreenContent.DEFAULT.edit().mode(ScreenContent.Mode.TEXT).brightness(70).text("REPUESTA").textColor(16777215).textSpeed(3).build();
      videoscreenblockentity1.applyToGroup(screencontent);
      BlockPos blockpos3 = videoscreenblockentity1.group().origin();
      BlockPos blockpos4 = h.absolutePos(new BlockPos(3, 2, 4)).equals(blockpos3) ? new BlockPos(3, 2, 4) : new BlockPos(1, 2, 4);
      h.assertTrue(h.absolutePos(blockpos4).equals(blockpos3), "esquina principal en un extremo");
      h.setBlock(blockpos4, Blocks.AIR);
      h.setBlock(blockpos4, blockstate);
      VideoScreenBlockEntity videoscreenblockentity2 = (VideoScreenBlockEntity)h.getBlockEntity(blockpos4);
      h.assertTrue(!videoscreenblockentity2.content().equals(screencontent), "reci\u00e9n puesta, a\u00fan sin contenido");
      videoscreenblockentity2.onPlaced(false);
      h.assertTrue(videoscreenblockentity2.content().equals(screencontent), "la repuesta ense\u00f1a lo mismo que su grupo");
      h.assertTrue(videoscreenblockentity2.group().width() == 3, "y vuelve a ser de 3");
      h.succeed();
   }

   public static void videoScreenGrows(GameTestHelper h) {
      BlockState blockstate = (BlockState)((VideoScreenBlock)ModBlocks.VIDEO_SCREEN.get()).defaultBlockState().setValue(VideoScreenBlock.FACING, Direction.NORTH);
      ScreenContent screencontent = ScreenContent.DEFAULT.edit().mode(ScreenContent.Mode.COUNTDOWN).brightness(60).text("VIDEO").textColor(16777215).textSpeed(3).build();
      BlockPos[] ablockpos = new BlockPos[]{new BlockPos(2, 1, 2), new BlockPos(2, 2, 2), new BlockPos(1, 1, 2), new BlockPos(1, 2, 2)};
      h.setBlock(ablockpos[0], blockstate);
      ((VideoScreenBlockEntity)h.getBlockEntity(ablockpos[0])).setContent(screencontent);

      for(int i = 1; i < ablockpos.length; ++i) {
         h.setBlock(ablockpos[i], blockstate);
         ((VideoScreenBlockEntity)h.getBlockEntity(ablockpos[i])).onPlaced(false);

         for(int j = 0; j <= i; ++j) {
            VideoScreenBlockEntity videoscreenblockentity = (VideoScreenBlockEntity)h.getBlockEntity(ablockpos[j]);
            h.assertTrue(videoscreenblockentity.content().equals(screencontent) && videoscreenblockentity.groupContent().equals(screencontent), "al poner la " + (i + 1) + "\u00aa, " + String.valueOf((Object)ablockpos[j]) + " sigue con el v\u00eddeo");
         }
      }

      ScreenGroups.Group screengroups$group = ((VideoScreenBlockEntity)h.getBlockEntity(ablockpos[3])).group();
      h.assertTrue(screengroups$group.width() == 2 && screengroups$group.height() == 2, "acaba en 2\u00d72");
      h.succeed();
   }

   public static void videoScreenBridgeAim(GameTestHelper h) {
      BlockState blockstate = (BlockState)((VideoScreenBlock)ModBlocks.VIDEO_SCREEN.get()).defaultBlockState().setValue(VideoScreenBlock.FACING, Direction.NORTH);
      Function<String, ScreenContent> function = (t) -> {
         return ScreenContent.DEFAULT.edit().mode(ScreenContent.Mode.TEXT).text(t).textColor(16777215).textSpeed(3).build();
      };
      Vec3 vec3 = new Vec3(0.0D, 0.0D, 1.0D);

      for(int i = 0; i < 2; ++i) {
         int j = 1 + i * 2;
         BlockPos blockpos = new BlockPos(1, j, 2);
         BlockPos blockpos1 = new BlockPos(2, j, 2);
         BlockPos blockpos2 = new BlockPos(3, j, 2);
         h.setBlock(blockpos, blockstate);
         h.setBlock(blockpos2, blockstate);
         VideoScreenBlockEntity videoscreenblockentity = (VideoScreenBlockEntity)h.getBlockEntity(blockpos);
         VideoScreenBlockEntity videoscreenblockentity1 = (VideoScreenBlockEntity)h.getBlockEntity(blockpos2);
         if (i == 0) {
            videoscreenblockentity.onPlaced(false);
            videoscreenblockentity1.onPlaced(false);
            h.assertTrue(videoscreenblockentity.link() != 0 && videoscreenblockentity1.link() != 0 && videoscreenblockentity.link() != videoscreenblockentity1.link(), "puestas solas, enlaces propios");
         }

         videoscreenblockentity.setContent(function.apply("OESTE"));
         videoscreenblockentity1.setContent(function.apply("ESTE"));
         h.setBlock(blockpos1, blockstate);
         VideoScreenBlockEntity videoscreenblockentity2 = (VideoScreenBlockEntity)h.getBlockEntity(blockpos1);
         double d0 = i == 0 ? 0.3D : -0.3D;
         Vec3 vec31 = Vec3.atCenterOf(h.absolutePos(blockpos1)).add(d0, 0.0D, -2.0D);
         videoscreenblockentity2.onPlaced(false, vec31, vec3);
         VideoScreenBlockEntity videoscreenblockentity3 = i == 0 ? videoscreenblockentity1 : videoscreenblockentity;
         VideoScreenBlockEntity videoscreenblockentity4 = i == 0 ? videoscreenblockentity : videoscreenblockentity1;
         String s = i == 0 ? "ESTE" : "OESTE";
         String s1 = i == 0 ? "OESTE" : "ESTE";
         h.assertTrue(videoscreenblockentity2.content().equals(function.apply(s)), "fila " + i + ": ense\u00f1a lo de la que apuntaba");
         h.assertTrue(videoscreenblockentity2.group().width() == 2 && videoscreenblockentity2.group().members().contains(videoscreenblockentity3.getBlockPos()), "fila " + i + ": se une a esa");
         h.assertTrue(videoscreenblockentity4.group().width() == 1 && videoscreenblockentity4.content().equals(function.apply(s1)), "fila " + i + ": la otra no cambia");
      }

      h.succeed();
   }

   public static void videoScreensJoin(GameTestHelper h) {
      Direction direction = Direction.NORTH;
      BlockState blockstate = (BlockState)((VideoScreenBlock)ModBlocks.VIDEO_SCREEN.get()).defaultBlockState().setValue(VideoScreenBlock.FACING, direction);

      for(int i = 1; i <= 3; ++i) {
         for(int j = 1; j <= 2; ++j) {
            h.setBlock(new BlockPos(i, j, 2), blockstate);
         }
      }

      h.setBlock(new BlockPos(6, 1, 2), blockstate);
      VideoScreenBlockEntity videoscreenblockentity1 = (VideoScreenBlockEntity)h.getBlockEntity(new BlockPos(2, 2, 2));
      ScreenGroups.Group screengroups$group = videoscreenblockentity1.group();
      h.assertTrue(screengroups$group.width() == 3 && screengroups$group.height() == 2, "grupo de 3\u00d72: " + screengroups$group.width() + "\u00d7" + screengroups$group.height());
      h.assertTrue(screengroups$group.origin().equals(h.absolutePos(new BlockPos(3, 1, 2))), "esquina principal " + String.valueOf((Object)screengroups$group.origin()));
      ScreenContent screencontent = ScreenContent.DEFAULT.edit().mode(ScreenContent.Mode.COUNTDOWN).brightness(70).text("HOLA").textColor(16777215).textSpeed(3).build();
      videoscreenblockentity1.applyToGroup(screencontent);

      for(int k = 1; k <= 3; ++k) {
         for(int l = 1; l <= 2; ++l) {
            VideoScreenBlockEntity videoscreenblockentity = (VideoScreenBlockEntity)h.getBlockEntity(new BlockPos(k, l, 2));
            h.assertTrue(videoscreenblockentity.content().equals(screencontent), "todas iguales");
         }
      }

      VideoScreenBlockEntity videoscreenblockentity2 = (VideoScreenBlockEntity)h.getBlockEntity(new BlockPos(6, 1, 2));
      h.assertTrue(videoscreenblockentity2.group().width() == 1 && !videoscreenblockentity2.content().equals(screencontent), "la suelta va sola");
      h.succeed();
   }

   public static void lampVanillaLightFollowsIntensity(GameTestHelper h) {
      BlockPos blockpos = new BlockPos(3, 1, 3);
      int i = h.getLevel().getBrightness(LightLayer.BLOCK, h.absolutePos(blockpos.above()));
      h.setBlock(blockpos, (Block)ModBlocks.RGB_LAMP.get());
      ColoredLightBlockEntity coloredlightblockentity = (ColoredLightBlockEntity)h.getBlockEntity(blockpos);
      coloredlightblockentity.applyConfig(new LightConfig(true, 2117887, 100, ColorMode.FIXED, 1.0F, MovementMode.AUTO, MovePattern.SWEEP, 0.0F, 30.0F, 8.0F));
      h.assertTrue(h.getBlockState(blockpos).getValue(LightBlockHelper.LIGHT) == 0, "intensidad 100 => sin luz blanca");
      coloredlightblockentity.applyConfig(LightConfig.of(coloredlightblockentity).withOn(false));
      h.assertTrue(h.getBlockState(blockpos).getValue(LightBlockHelper.LIGHT) == 0, "apagada => nivel 0");
      coloredlightblockentity.applyConfig(new LightConfig(true, 16719904, 40, ColorMode.FIXED, 1.0F, MovementMode.AUTO, MovePattern.SWEEP, 0.0F, 30.0F, 8.0F));
      h.assertTrue(coloredlightblockentity.getIntensity() == 40, "intensidad guardada");
      h.assertTrue(h.getBlockState(blockpos).getValue(LightBlockHelper.LIGHT) == 0, "intensidad 40 => sin luz blanca");
      coloredlightblockentity.applyConfig(new LightConfig(true, 16719904, 100, ColorMode.FIXED, 1.0F, MovementMode.AUTO, MovePattern.SWEEP, 0.0F, 30.0F, 8.0F));
      CompoundTag compoundtag = coloredlightblockentity.saveWithFullMetadata();
      ColoredLightBlockEntity coloredlightblockentity1 = (ColoredLightBlockEntity)BlockEntity.loadStatic(h.absolutePos(blockpos), h.getBlockState(blockpos), compoundtag);
      h.assertTrue(coloredlightblockentity1 != null && coloredlightblockentity1.getColor() == 16719904 && coloredlightblockentity1.getIntensity() == 100 && coloredlightblockentity1.isOn(), "la l\u00e1mpara conserva color, intensidad y encendido");
      h.succeedWhen(() -> {
         int j = h.getLevel().getBrightness(LightLayer.BLOCK, h.absolutePos(blockpos.above()));
         h.assertTrue(j == i, "la l\u00e1mpara no a\u00f1ade luz blanca encima (base " + i + "): " + j);
      });
   }

   public static void groupControlAppliesAmbientModes(GameTestHelper h) {
      BlockPos blockpos = new BlockPos(8, 101, 8);
      h.setBlock(blockpos, (Block)ModBlocks.LIGHT_CONTROLLER.get());
      h.setBlock(new BlockPos(2, 101, 2), (Block)ModBlocks.RGB_LAMP.get());
      h.setBlock(new BlockPos(12, 101, 3), (Block)ModBlocks.LIGHT_PANEL.get());
      h.setBlock(new BlockPos(4, 101, 12), (Block)ModBlocks.RGB_TORCH.get());
      h.setBlock(new BlockPos(10, 101, 10), (BlockState)((DiscoSpotlightBlock)ModBlocks.DISCO_SPOTLIGHT.get()).defaultBlockState().setValue(DiscoSpotlightBlock.FACING, Direction.UP));
      int i = LightGroupService.applyAmbient(h.getLevel(), h.absolutePos(blockpos), AmbientMode.RAVE, LightConfig.of((ColoredLightBlockEntity)h.getBlockEntity(new BlockPos(2, 101, 2))));
      h.assertTrue(i == 4, "luces encontradas: " + i);
      ColoredLightBlockEntity coloredlightblockentity = (ColoredLightBlockEntity)h.getBlockEntity(new BlockPos(2, 101, 2));
      DiscoSpotlightBlockEntity discospotlightblockentity = (DiscoSpotlightBlockEntity)h.getBlockEntity(new BlockPos(10, 101, 10));
      h.assertTrue(coloredlightblockentity.getColorMode() == ColorMode.STROBE, "rave => estrobo");
      h.assertTrue(discospotlightblockentity.getMovementMode() == MovementMode.MUSIC && discospotlightblockentity.getPattern() == MovePattern.RANDOM, "rave => foco musical aleatorio");
      LightConfig lightconfig = new LightConfig(true, 2162496, 70, ColorMode.CYCLE, 2.0F, MovementMode.STATIC, MovePattern.CIRCLE, 45.0F, 20.0F, 10.0F);
      LightGroupService.applyAmbient(h.getLevel(), h.absolutePos(blockpos), AmbientMode.CUSTOM, lightconfig);
      h.assertTrue(coloredlightblockentity.getColor() == 2162496 && coloredlightblockentity.getColorMode() == ColorMode.CYCLE, "personalizado aplicado a la l\u00e1mpara");
      h.assertTrue(discospotlightblockentity.getMovementMode() == MovementMode.STATIC && (double)Math.abs(discospotlightblockentity.getPan() - 45.0F) < 0.001D, "personalizado aplicado al foco");
      LightGroupService.setAllOn(h.getLevel(), h.absolutePos(blockpos), false);
      h.assertFalse(coloredlightblockentity.isOn() || discospotlightblockentity.isOn(), "apagar todas");
      h.succeed();
   }

   public static void demoStageBuilds(GameTestHelper h) {
      BlockPos blockpos = h.absolutePos(new BlockPos(8, 2, 8)).above(40);
      BlockPos blockpos1 = DemoStage.build(h.getLevel(), blockpos);
      h.assertTrue(h.getLevel().getBlockEntity(blockpos1) instanceof DJTableBlockEntity, "mesa de la demo");
      int i = LightGroupService.findLights(h.getLevel(), blockpos, 12).size();
      h.assertTrue(i == 43, "luces en la demo: " + i);
      h.succeed();
   }

   public static void numberingIsUniquePerTypeAndSwaps(GameTestHelper h) {
      BlockPos blockpos = new BlockPos(8, 1, 8);
      h.setBlock(blockpos, (Block)ModBlocks.LIGHT_CONTROLLER.get());
      BlockPos[] ablockpos = new BlockPos[]{new BlockPos(2, 1, 2), new BlockPos(4, 1, 2), new BlockPos(6, 1, 2)};

      for(BlockPos blockpos1 : ablockpos) {
         h.setBlock(blockpos1, (Block)ModBlocks.DISCO_SPOTLIGHT.get());
      }

      h.setBlock(new BlockPos(2, 1, 6), (Block)ModBlocks.RGB_LAMP.get());
      h.setBlock(new BlockPos(4, 1, 6), (Block)ModBlocks.RGB_LAMP.get());
      BlockPos blockpos3 = h.absolutePos(blockpos);
      LightGroupService.ensureNumbers(h.getLevel(), blockpos3);
      List<ColoredLightBlockEntity> list = new ArrayList();

      for(BlockPos blockpos2 : ablockpos) {
         list.add((ColoredLightBlockEntity)h.getBlockEntity(blockpos2));
      }

      Set<Integer> set = new HashSet<>();

      for(ColoredLightBlockEntity coloredlightblockentity3 : list) {
         set.add(coloredlightblockentity3.getNumber());
      }

      h.assertTrue(set.size() == 3 && !set.contains(0), "focos con n\u00fameros \u00fanicos: " + String.valueOf((Object)set));
      ColoredLightBlockEntity coloredlightblockentity2 = (ColoredLightBlockEntity)h.getBlockEntity(new BlockPos(2, 1, 6));
      ColoredLightBlockEntity coloredlightblockentity4 = (ColoredLightBlockEntity)h.getBlockEntity(new BlockPos(4, 1, 6));
      h.assertTrue(coloredlightblockentity2.getNumber() > 0 && coloredlightblockentity4.getNumber() > 0 && coloredlightblockentity2.getNumber() != coloredlightblockentity4.getNumber(), "l\u00e1mparas numeradas aparte");
      list.sort(Comparator.comparingInt(ColoredLightBlockEntity::getNumber));
      ColoredLightBlockEntity coloredlightblockentity5 = (ColoredLightBlockEntity)list.get(0);
      ColoredLightBlockEntity coloredlightblockentity = (ColoredLightBlockEntity)list.get(2);
      int i = coloredlightblockentity5.getNumber();
      int j = coloredlightblockentity.getNumber();
      ColoredLightBlockEntity coloredlightblockentity1 = LightGroupService.renumber(h.getLevel(), blockpos3, coloredlightblockentity, i);
      h.assertTrue(coloredlightblockentity1 == coloredlightblockentity5 && coloredlightblockentity.getNumber() == i && coloredlightblockentity5.getNumber() == j, "intercambio de n\u00fameros");
      LightGroupService.renumber(h.getLevel(), blockpos3, coloredlightblockentity, 900);
      h.assertTrue(coloredlightblockentity.getNumber() == 900 && coloredlightblockentity5.getNumber() == j, "n\u00famero libre");
      h.succeed();
   }

   public static void areaIsA51Cube(GameTestHelper h) {
      BlockPos blockpos = h.absolutePos(new BlockPos(8, 1, 8));
      int i = LightGroupService.range();
      h.assertTrue(i == 25, "semilado por defecto 25");
      h.assertTrue(LightGroupService.inArea(blockpos, blockpos.offset(25, -25, 25), i), "esquina dentro");
      h.assertFalse(LightGroupService.inArea(blockpos, blockpos.offset(26, 0, 0), i), "fuera por X");
      h.assertFalse(LightGroupService.inArea(blockpos, blockpos.offset(0, 26, 0), i), "fuera por Y");
      h.succeed();
   }

   public static void typeControlOnlyAffectsThatType(GameTestHelper h) {
      BlockPos blockpos = new BlockPos(8, 1, 8);
      h.setBlock(blockpos, (Block)ModBlocks.LIGHT_CONTROLLER.get());
      h.setBlock(new BlockPos(2, 1, 2), (Block)ModBlocks.LASER.get());
      h.setBlock(new BlockPos(4, 1, 2), (Block)ModBlocks.LASER.get());
      h.setBlock(new BlockPos(6, 1, 2), (Block)ModBlocks.FLOOR_PAD.get());
      LightConfig lightconfig = new LightConfig(true, 16719904, 50, ColorMode.STROBE, 2.0F, MovementMode.STATIC, MovePattern.WAVE, 10.0F, 20.0F, 12.0F, 9);
      int i = LightGroupService.applyToType(h.getLevel(), h.absolutePos(blockpos), LightType.LASER, lightconfig);
      h.assertTrue(i == 2, "dos l\u00e1seres: " + i);
      LaserBlockEntity laserblockentity = (LaserBlockEntity)h.getBlockEntity(new BlockPos(2, 1, 2));
      h.assertTrue(laserblockentity.getColor() == 16719904 && laserblockentity.rays() == 9 && laserblockentity.getMovementMode() == MovementMode.STATIC, "configuraci\u00f3n universal aplicada al l\u00e1ser");
      ColoredLightBlockEntity coloredlightblockentity = (ColoredLightBlockEntity)h.getBlockEntity(new BlockPos(6, 1, 2));
      h.assertTrue(coloredlightblockentity.getColorMode() != ColorMode.STROBE, "el pad no cambia");
      h.assertTrue(h.getBlockState(new BlockPos(2, 1, 2)).getValue(LightBlockHelper.LIGHT) <= 3, "luz blanca limitada a 3");
      h.succeed();
   }

   public static void pyroFiresOnRedstonePulse(GameTestHelper h) {
      BlockPos blockpos = new BlockPos(4, 1, 4);
      h.setBlock(blockpos, (Block)ModBlocks.FLAME_MACHINE.get());
      PyroMachineBlockEntity pyromachineblockentity = (PyroMachineBlockEntity)h.getBlockEntity(blockpos);
      h.assertFalse(pyromachineblockentity.isActive(h.getLevel().getGameTime()), "inactiva al colocarla");
      h.setBlock(blockpos.east(), Blocks.REDSTONE_BLOCK);
      h.runAfterDelay(2L, () -> {
         h.assertTrue(pyromachineblockentity.isActive(h.getLevel().getGameTime()), "activa tras el pulso");
         h.runAfterDelay(25L, () -> {
            h.assertFalse(pyromachineblockentity.isActive(h.getLevel().getGameTime()), "se apaga al acabar el pulso (1 s)");
            h.succeed();
         });
      });
   }

   public static void flameMachineBurnsEntities(GameTestHelper h) {
      BlockPos blockpos = new BlockPos(4, 1, 4);
      h.setBlock(blockpos, (Block)ModBlocks.FLAME_MACHINE.get());
      PyroMachineBlockEntity pyromachineblockentity = (PyroMachineBlockEntity)h.getBlockEntity(blockpos);
      Pig pig = (Pig)h.spawn(EntityType.PIG, new BlockPos(4, 3, 4));
      pig.setNoAi(true);
      pyromachineblockentity.setContinuous(true);
      h.succeedWhen(() -> {
         h.assertTrue(pig.isOnFire() || pig.getHealth() < pig.getMaxHealth(), "el cerdo arde en la llamarada");
      });
   }

   public static void recipesAndLootTablesLoad(GameTestHelper h) {
      MinecraftServer minecraftserver = h.getLevel().getServer();
      String[] astring = new String[]{"rgb_led", "dj_table", "rgb_lamp", "rgb_torch", "light_panel", "disco_spotlight", "light_controller", "acoustic_door", "strobe", "led_bar", "led_screen", "neon_sign", "wash_light", "beat_sensor", "spark_machine", "streamer_cannon", "bubble_machine", "foam_cannon", "co2_jet", "firework_launcher", "bar_counter", "bar_stool", "vip_post", "stage", "subwoofer", "dj_booth", "stage_block", "vip_gate", "headphones_white", "dj_manual", "polished_nightclub", "polished_nightclub_bricks", "dj_booth_slab", "ventilation_duct", "ventilation_duct_grille", "wall_fan", "glow_stick_white"};

      for(String s : astring) {
         h.assertTrue(minecraftserver.getRecipeManager().byKey(DJNightclub.id(s)).isPresent(), "falta la receta " + s);
      }

      String[] astring1 = new String[]{"dj_table", "rgb_lamp", "rgb_torch", "light_panel", "disco_spotlight", "light_controller", "acoustic_door", "strobe", "led_bar", "led_screen", "neon_sign", "wash_light", "beat_sensor", "spark_machine", "streamer_cannon", "bubble_machine", "foam_cannon", "co2_jet", "firework_launcher", "bar_counter", "bar_stool", "vip_post", "stage", "subwoofer", "dj_booth", "stage_block", "vip_gate", "polished_nightclub", "polished_nightclub_stairs", "polished_nightclub_slab", "polished_nightclub_wall", "polished_nightclub_bricks", "polished_nightclub_brick_stairs", "polished_nightclub_brick_slab", "polished_nightclub_brick_wall", "dj_booth_slab", "ventilation_duct", "ventilation_duct_grille", "wall_fan"};

      for(String s1 : astring1) {
         LootTable loottable = minecraftserver.getLootData().getLootTable(DJNightclub.id("blocks/" + s1));
         h.assertTrue(loottable != LootTable.EMPTY, "falta la tabla de bot\u00edn de " + s1);
      }

      h.succeed();
   }

   public static void acousticDoorBlocksLight(GameTestHelper h) {
      BlockPos blockpos = new BlockPos(2, 1, 2);
      BlockState blockstate = ((AcousticDoorBlock)ModBlocks.ACOUSTIC_DOOR.get()).defaultBlockState();
      h.setBlock(blockpos, blockstate);
      h.setBlock(blockpos.above(), (BlockState)blockstate.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
      ServerLevel serverlevel = h.getLevel();
      BlockPos blockpos1 = h.absolutePos(blockpos);
      h.assertTrue(serverlevel.getBlockState(blockpos1).getLightBlock(serverlevel, blockpos1) == serverlevel.getMaxLightLevel(), "cerrada: bloquea toda la luz");
      h.assertFalse(serverlevel.getBlockState(blockpos1).propagatesSkylightDown(serverlevel, blockpos1), "cerrada: no deja pasar la luz del cielo");
      BlockState blockstate1 = Blocks.OAK_DOOR.defaultBlockState();
      h.assertTrue(blockstate1.getLightBlock(serverlevel, blockpos1) < serverlevel.getMaxLightLevel(), "referencia: la puerta de roble deja pasar luz");
      BlockState blockstate2 = (BlockState)blockstate.setValue(DoorBlock.OPEN, true);
      h.assertTrue(blockstate2.getLightBlock(serverlevel, blockpos1) < serverlevel.getMaxLightLevel(), "abierta: deja pasar la luz");
      h.succeed();
   }

   public static void beatSensorPulsesOnBeat(GameTestHelper h) {
      BlockPos blockpos = new BlockPos(1, 1, 1);
      BlockPos blockpos1 = new BlockPos(4, 1, 1);
      h.setBlock(blockpos, (Block)ModBlocks.DJ_TABLE.get());
      h.setBlock(blockpos1, (Block)ModBlocks.BEAT_SENSOR.get());
      DJTableBlockEntity djtableblockentity = (DJTableBlockEntity)h.getBlockEntity(blockpos);
      djtableblockentity.deck(0).loadLocal("set/beat.ogg", 120000L);
      djtableblockentity.deck(0).setBeatGrid(120.0F, 0L);
      djtableblockentity.deck(0).play(h.getLevel().getGameTime());
      djtableblockentity.setCrossfader(0.0F);
      djtableblockentity.commit();
      int[] aint = new int[2];
      boolean[] aboolean = new boolean[1];
      int[] aint1 = new int[1];
      h.onEachTick(() -> {
         boolean flag = h.getBlockState(blockpos1).getValue(BeatSensorBlock.POWERED);
         int l = aint1[0];
         int j = aint1[0];
         aint1[0] = l + 1;
         int i = j < 80 ? 0 : 1;
         if (flag && !aboolean[0]) {
            int k = aint[i]++;
         }

         aboolean[0] = flag;
         if (aint1[0] == 80) {
            h.setBlock(blockpos1, (BlockState)h.getBlockState(blockpos1).setValue(BeatSensorBlock.EVERY, 1));
         }

      });
      h.runAfterDelay(40L, () -> {
         BeatSensorBlockEntity beatsensorblockentity = (BeatSensorBlockEntity)h.getBlockEntity(blockpos1);
         h.assertTrue(beatsensorblockentity.level15() > 0, "con m\u00fasica el comparador lee el volumen");
      });
      h.runAfterDelay(160L, () -> {
         h.assertTrue(aint[0] >= 6 && aint[0] <= 9, "cada golpe: " + aint[0] + " pulsos");
         h.assertTrue(aint[1] >= 3 && aint[1] <= 5, "cada 2 golpes: " + aint[1] + " pulsos");
         djtableblockentity.deck(0).stop();
         djtableblockentity.commit();
      });
      h.runAfterDelay(200L, () -> {
         h.assertFalse(h.getBlockState(blockpos1).getValue(BeatSensorBlock.POWERED), "sin m\u00fasica: apagado");
         BeatSensorBlockEntity beatsensorblockentity = (BeatSensorBlockEntity)h.getBlockEntity(blockpos1);
         h.assertTrue(beatsensorblockentity.level15() == 0, "sin m\u00fasica: el comparador lee 0");
         h.succeed();
      });
   }

   public static void newLightsAndNeonText(GameTestHelper h) {
      Object[][] aobject = new Object[][]{{ModBlocks.STROBE.get(), LightType.STROBE}, {ModBlocks.LED_BAR.get(), LightType.LED_BAR}, {ModBlocks.LED_SCREEN.get(), LightType.LED_SCREEN}, {ModBlocks.NEON_SIGN.get(), LightType.NEON}, {ModBlocks.WASH_LIGHT.get(), LightType.WASH}};

      for(int i = 0; i < aobject.length; ++i) {
         boolean flag;
         label40: {
            BlockPos blockpos = new BlockPos(1 + i, 1, 1);
            h.setBlock(blockpos, (Block)aobject[i][0]);
            BlockEntity blockentity = h.getBlockEntity(blockpos);
            if (blockentity instanceof ColoredLightBlockEntity coloredlightblockentity) {
               if (coloredlightblockentity.lightType() == aobject[i][1]) {
                  flag = true;
                  break label40;
               }
            }

            flag = false;
         }

         h.assertTrue(flag, "tipo de luz de " + String.valueOf(aobject[i][1]));
      }

      NeonSignBlockEntity neonsignblockentity = (NeonSignBlockEntity)h.getBlockEntity(new BlockPos(4, 1, 1));
      neonsignblockentity.setText("\u00a7cHola\nmundo con un texto largu\u00edsimo");
      h.assertTrue(neonsignblockentity.text().indexOf(167) < 0 && neonsignblockentity.text().indexOf(10) < 0, "sin c\u00f3digos de formato ni saltos: " + neonsignblockentity.text());
      h.assertTrue(neonsignblockentity.text().length() <= 24, "largo limitado");
      String s = neonsignblockentity.text();
      CompoundTag compoundtag = neonsignblockentity.saveWithFullMetadata();
      NeonSignBlockEntity neonsignblockentity1 = (NeonSignBlockEntity)BlockEntity.loadStatic(neonsignblockentity.getBlockPos(), neonsignblockentity.getBlockState(), compoundtag);
      h.assertTrue(neonsignblockentity1 != null && neonsignblockentity1.text().equals(s), "el texto se guarda");
      h.setBlock(new BlockPos(1, 1, 3), (Block)ModBlocks.VIP_POST.get());
      h.setBlock(new BlockPos(2, 1, 3), (Block)ModBlocks.VIP_POST.get());
      h.setBlock(new BlockPos(1, 1, 4), Blocks.STONE);
      BlockState blockstate = h.getBlockState(new BlockPos(1, 1, 3));
      h.assertTrue(blockstate.getValue(VipPostBlock.EAST), "el poste se une al de al lado");
      h.assertFalse(blockstate.getValue(VipPostBlock.SOUTH), "no se une a la piedra");
      h.succeed();
   }

   public static void sequencerAdvancesOnBeats(GameTestHelper h) {
      BlockPos blockpos = new BlockPos(1, 1, 1);
      BlockPos blockpos1 = new BlockPos(3, 1, 1);
      BlockPos blockpos2 = new BlockPos(5, 1, 1);
      h.setBlock(blockpos, (Block)ModBlocks.DJ_TABLE.get());
      h.setBlock(blockpos1, (Block)ModBlocks.LIGHT_CONTROLLER.get());
      h.setBlock(blockpos2, (Block)ModBlocks.RGB_LAMP.get());
      DJTableBlockEntity djtableblockentity = (DJTableBlockEntity)h.getBlockEntity(blockpos);
      LightControllerBlockEntity lightcontrollerblockentity = (LightControllerBlockEntity)h.getBlockEntity(blockpos1);
      djtableblockentity.deck(0).loadLocal("set/a.ogg", 120000L);
      djtableblockentity.deck(0).setBeatGrid(120.0F, 0L);
      djtableblockentity.deck(0).play(h.getLevel().getGameTime());
      djtableblockentity.setCrossfader(0.0F);
      djtableblockentity.commit();
      int[] aint = new int[]{AmbientMode.RELAXED.ordinal(), -1, AmbientMode.RAVE.ordinal(), -1, -1, -1, -1, -1};
      lightcontrollerblockentity.configure(aint, SceneAdvance.BEATS_4, true, (ServerPlayer)null);
      h.assertTrue(lightcontrollerblockentity.isRunning() && lightcontrollerblockentity.currentStep() == 0, "empieza por el primer paso");
      ColoredLightBlockEntity coloredlightblockentity = (ColoredLightBlockEntity)h.getBlockEntity(blockpos2);
      h.assertTrue(coloredlightblockentity.getIntensity() == 55, "la escena Relajado llega a las luces: " + coloredlightblockentity.getIntensity());
      h.runAfterDelay(55L, () -> {
         h.assertTrue(lightcontrollerblockentity.currentStep() == 2, "a los 4 golpes salta el paso vac\u00edo y va al 3: " + lightcontrollerblockentity.currentStep());
      });
      h.runAfterDelay(95L, () -> {
         h.assertTrue(lightcontrollerblockentity.currentStep() == 0, "y vuelve al principio: " + lightcontrollerblockentity.currentStep());
         lightcontrollerblockentity.configure(aint, SceneAdvance.TRACK, true, (ServerPlayer)null);
      });
      h.runAfterDelay(110L, () -> {
         h.assertTrue(lightcontrollerblockentity.currentStep() == 0, "por canci\u00f3n no cambia con los golpes");
         djtableblockentity.deck(0).loadLocal("set/b.ogg", 120000L);
         djtableblockentity.deck(0).play(h.getLevel().getGameTime());
         djtableblockentity.commit();
      });
      h.runAfterDelay(115L, () -> {
         h.assertTrue(lightcontrollerblockentity.currentStep() == 2, "al cambiar la canci\u00f3n pasa al siguiente: " + lightcontrollerblockentity.currentStep());
         ServerPlayer serverplayer = h.makeMockServerPlayerInLevel();
         lightcontrollerblockentity.configure(aint, SceneAdvance.DROP, false, serverplayer);
         lightcontrollerblockentity.configure(aint, SceneAdvance.DROP, true, serverplayer);
         h.assertTrue(lightcontrollerblockentity.currentStep() == 0 && serverplayer.getUUID().equals(lightcontrollerblockentity.operator()), "operador y primer paso");
         h.runAfterDelay(90L, () -> {
            lightcontrollerblockentity.onDrop((ServerPlayer)null);
            h.assertTrue(lightcontrollerblockentity.currentStep() == 0, "un drop sin operador no cuenta");
            lightcontrollerblockentity.onDrop(serverplayer);
            h.assertTrue(lightcontrollerblockentity.currentStep() == 2, "el drop del operador s\u00ed");
            lightcontrollerblockentity.onDrop(serverplayer);
            h.assertTrue(lightcontrollerblockentity.currentStep() == 2, "dos drops seguidos: solo uno");
            CompoundTag compoundtag = lightcontrollerblockentity.saveWithFullMetadata();
            LightControllerBlockEntity lightcontrollerblockentity1 = (LightControllerBlockEntity)BlockEntity.loadStatic(lightcontrollerblockentity.getBlockPos(), lightcontrollerblockentity.getBlockState(), compoundtag);
            h.assertTrue(lightcontrollerblockentity1 != null && lightcontrollerblockentity1.isRunning() && lightcontrollerblockentity1.currentStep() == 2 && lightcontrollerblockentity1.advance() == SceneAdvance.DROP && Arrays.equals(lightcontrollerblockentity1.steps(), aint), "se guarda");
            lightcontrollerblockentity.configure(aint, SceneAdvance.DROP, false, serverplayer);
            h.assertFalse(lightcontrollerblockentity.isRunning(), "parado");
            h.succeed();
         });
      });
   }

   public static void trussJoinsAndVipGate(GameTestHelper h) {
      Direction.Axis axis = Axis.X;
      EnumProperty<Direction.Axis> enumproperty = RotatedPillarBlock.AXIS;
      h.setBlock(new BlockPos(2, 1, 2), ((TrussBlock)ModBlocks.TRUSS.get()).defaultBlockState());
      h.setBlock(new BlockPos(3, 1, 2), (BlockState)((TrussBlock)ModBlocks.TRUSS.get()).defaultBlockState().setValue(enumproperty, axis));
      h.setBlock(new BlockPos(4, 1, 2), (BlockState)((TrussBlock)ModBlocks.TRUSS.get()).defaultBlockState().setValue(enumproperty, axis));

      for(int i = 2; i <= 4; ++i) {
         BlockPos blockpos = h.absolutePos(new BlockPos(i, 1, 2));
         h.getLevel().setBlock(blockpos, Block.updateFromNeighbourShapes(h.getLevel().getBlockState(blockpos), h.getLevel(), blockpos), 3);
      }

      BlockState blockstate = h.getBlockState(new BlockPos(3, 1, 2));
      h.assertTrue(blockstate.getValue(TrussBlock.JOIN_NEG), "la horizontal se une a la vertical");
      h.assertFalse(blockstate.getValue(TrussBlock.JOIN_POS), "contra otra horizontal no se alarga");
      h.assertFalse(h.getBlockState(new BlockPos(4, 1, 2)).getValue(TrussBlock.JOIN_NEG), "dos horizontales seguidas no");
      BlockState blockstate1 = (BlockState)((VipGateBlock)ModBlocks.VIP_GATE.get()).defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH);
      h.setBlock(new BlockPos(1, 1, 5), (Block)ModBlocks.VIP_POST.get());
      h.setBlock(new BlockPos(2, 1, 5), blockstate1);
      h.setBlock(new BlockPos(3, 1, 5), (BlockState)blockstate1.setValue(VipGateBlock.SECOND, true));
      h.setBlock(new BlockPos(4, 1, 5), (Block)ModBlocks.VIP_POST.get());
      h.setBlock(new BlockPos(2, 1, 6), (Block)ModBlocks.VIP_POST.get());

      for(BlockPos blockpos1 : new BlockPos[]{new BlockPos(1, 1, 5), new BlockPos(4, 1, 5), new BlockPos(2, 1, 6)}) {
         BlockPos blockpos2 = h.absolutePos(blockpos1);
         h.getLevel().setBlock(blockpos2, Block.updateFromNeighbourShapes(h.getLevel().getBlockState(blockpos2), h.getLevel(), blockpos2), 3);
      }

      h.assertTrue(h.getBlockState(new BlockPos(1, 1, 5)).getValue(VipPostBlock.EAST), "poste unido a la puerta");
      h.assertTrue(h.getBlockState(new BlockPos(4, 1, 5)).getValue(VipPostBlock.WEST), "el otro poste tambi\u00e9n");
      h.assertFalse(h.getBlockState(new BlockPos(2, 1, 6)).getValue(VipPostBlock.NORTH), "por detr\u00e1s de la puerta no se une");
      ServerLevel serverlevel = h.getLevel();
      BlockPos blockpos4 = h.absolutePos(new BlockPos(2, 1, 5));
      BlockPos blockpos5 = h.absolutePos(new BlockPos(3, 1, 5));
      VoxelShape voxelshape = serverlevel.getBlockState(blockpos4).getCollisionShape(serverlevel, blockpos4);
      h.assertTrue(voxelshape.max(Axis.Y) > 1.4D && voxelshape.bounds().getXsize() > 0.9D, "cerrada: no se puede saltar");
      serverlevel.getBlockState(blockpos4).use(serverlevel, h.makeMockPlayer(), InteractionHand.MAIN_HAND, new BlockHitResult(blockpos4.getCenter(), Direction.NORTH, blockpos4, false));
      h.assertTrue(serverlevel.getBlockState(blockpos5).getValue(VipGateBlock.OPEN), "se abren las dos mitades");
      double d2 = 0.0D;

      for(int j = 0; j < 32; ++j) {
         double d0 = ((double)j + 0.5D) / 16.0D;
         BlockPos blockpos3 = d0 < 1.0D ? blockpos4 : blockpos5;
         double d1 = d0 < 1.0D ? d0 : d0 - 1.0D;
         boolean flag = serverlevel.getBlockState(blockpos3).getCollisionShape(serverlevel, blockpos3).toAabbs().stream().anyMatch((b) -> {
            return d1 > b.minX && d1 < b.maxX;
         });
         if (!flag) {
            d2 += 0.0625D;
         }
      }

      h.assertTrue(d2 > 1.6D, "abierta: hueco de " + d2 + " bloques");
      h.setBlock(new BlockPos(3, 1, 5), Blocks.AIR);
      h.assertTrue(h.getBlockState(new BlockPos(2, 1, 5)).isAir(), "sin la otra mitad, desaparece");
      h.succeed();
   }

   public static void barStoolSeats(GameTestHelper h) {
      BlockPos blockpos = new BlockPos(2, 1, 2);
      h.setBlock(blockpos, (Block)ModBlocks.BAR_STOOL.get());
      ServerPlayer serverplayer = h.makeMockServerPlayerInLevel();
      serverplayer.moveTo(h.absoluteVec(new Vec3(2.5D, 1.0D, 3.5D)));
      h.assertTrue(SeatEntity.sit(h.getLevel(), h.absolutePos(blockpos), serverplayer), "se sienta");
      h.assertTrue(serverplayer.getVehicle() instanceof SeatEntity, "montado en el asiento");
      double d0 = (double)h.absolutePos(blockpos).getY() + 0.75D;
      h.assertTrue(Math.abs(serverplayer.getVehicle().getY() + (double)serverplayer.getVehicle().getBbHeight() - d0) < 0.01D, "a la altura del asiento");
      ServerPlayer serverplayer1 = h.makeMockServerPlayerInLevel();
      h.assertFalse(SeatEntity.sit(h.getLevel(), h.absolutePos(blockpos), serverplayer1), "uno por taburete");
      Entity entity = serverplayer.getVehicle();
      h.setBlock(blockpos, Blocks.AIR);
      h.runAfterDelay(3L, () -> {
         h.assertTrue(entity.isRemoved(), "sin taburete el asiento desaparece");
         h.succeed();
      });
   }

   public static void samplerPadsPersist(GameTestHelper h) {
      BlockPos blockpos = new BlockPos(2, 1, 2);
      h.setBlock(blockpos, (Block)ModBlocks.DJ_TABLE.get());
      DJTableBlockEntity djtableblockentity = (DJTableBlockEntity)h.getBlockEntity(blockpos);
      String s = "56e59e4a63dffb25a52a2500d77c911588fb56a2349d7026fbb0c8640849010a";
      djtableblockentity.setPad(0, "\u00a7cBocina de aire con un nombre largu\u00edsimo", s);
      djtableblockentity.setPad(3, "Clap", s);
      djtableblockentity.setPad(3, "", "");
      djtableblockentity.setPadOptions(0, 40, true);
      djtableblockentity.setPad(0, "\u00a7cBocina de aire con un nombre largu\u00edsimo", s);
      djtableblockentity.setPadOptions(3, 10, true);
      UUID uuid = UUID.randomUUID();
      UUID uuid1 = UUID.randomUUID();
      djtableblockentity.holdPad(0, uuid);
      h.assertFalse(djtableblockentity.releasePad(0, uuid1), "otro jugador no lo suelta");
      h.assertTrue(djtableblockentity.releasePad(0, uuid), "quien lo puls\u00f3, s\u00ed");
      h.assertFalse(djtableblockentity.releasePad(0, uuid), "ya estaba suelto");
      CompoundTag compoundtag = djtableblockentity.saveWithFullMetadata();
      DJTableBlockEntity djtableblockentity1 = (DJTableBlockEntity)BlockEntity.loadStatic(h.absolutePos(blockpos), h.getBlockState(blockpos), compoundtag);
      h.assertTrue(djtableblockentity1 != null && djtableblockentity1.pad(0).hash().equals(s), "huella guardada");
      h.assertTrue(djtableblockentity1.pad(0).name().length() <= 20 && djtableblockentity1.pad(0).name().indexOf(167) < 0, "nombre limpio: " + djtableblockentity1.pad(0).name());
      h.assertTrue(djtableblockentity1.pad(3).isEmpty() && djtableblockentity1.pad(7).isEmpty(), "pads vac\u00edos");
      h.assertTrue(djtableblockentity1.pad(0).volume() == 40 && djtableblockentity1.pad(0).hold(), "volumen y modo guardados");
      h.assertTrue(djtableblockentity1.pad(3).volume() == 100 && !djtableblockentity1.pad(3).hold(), "el vac\u00edo sigue normal");
      h.succeed();
   }

   public static void ledBarsFollowLines(GameTestHelper h) {
      BlockPos blockpos = new BlockPos(3, 1, 3);
      h.setBlock(blockpos, (BlockState)((LedBarBlock)ModBlocks.LED_BAR.get()).defaultBlockState().setValue(LedBarBlock.AXIS, Axis.X));
      h.setBlock(blockpos.west().below(), Blocks.STONE);
      h.setBlock(new BlockPos(6, 0, 6), Blocks.STONE);
      Player player = h.makeMockPlayer();
      player.setYRot(0.0F);
      ItemStack itemstack = new ItemStack((ItemLike)ModItems.LED_BAR.get());
      BiFunction<BlockPos, Direction, Direction.Axis> bifunction = (on, face) -> {
         BlockPos blockpos1 = h.absolutePos(on);
         BlockHitResult blockhitresult = new BlockHitResult(blockpos1.getCenter(), face, blockpos1, false);
         BlockPlaceContext blockplacecontext = new BlockPlaceContext(h.getLevel(), player, InteractionHand.MAIN_HAND, itemstack, blockhitresult);
         return (Direction.Axis)((LedBarBlock)ModBlocks.LED_BAR.get()).getStateForPlacement(blockplacecontext).getValue(LedBarBlock.AXIS);
      };
      h.assertTrue(bifunction.apply(blockpos, Direction.EAST) == Axis.X, "en la punta sigue la l\u00ednea");
      h.assertTrue(bifunction.apply(blockpos, Direction.UP) == Axis.X, "encima queda paralela");
      h.assertTrue(bifunction.apply(blockpos.west().below(), Direction.UP) == Axis.X, "al lado de la punta sigue la l\u00ednea");
      h.assertTrue(bifunction.apply(new BlockPos(6, 0, 6), Direction.UP) == Axis.Z, "en el suelo, hacia donde mira");
      h.succeed();
   }

   public static void barCornersLikeStairs(GameTestHelper h) {
      for(boolean flag : new boolean[]{true, false}) {
         BlockPos blockpos = new BlockPos(flag ? 2 : 6, 1, 2);
         BlockState blockstate = ((BarCounterBlock)ModBlocks.BAR_COUNTER.get()).defaultBlockState();

         for(int i = -1; i <= 1; ++i) {
            for(int j = -1; j <= 1; ++j) {
               if (i != 0 || j != 0) {
                  Direction direction = j != 0 ? (j < 0 ? Direction.NORTH : Direction.SOUTH) : (i < 0 ? Direction.WEST : Direction.EAST);
                  h.setBlock(blockpos.offset(i, 0, j), (BlockState)blockstate.setValue(BarCounterBlock.FACING, flag ? direction : direction.getOpposite()));
               }
            }
         }

         for(int[] aint : new int[][]{{-1, -1}, {1, -1}, {-1, 1}, {1, 1}}) {
            BlockPos blockpos1 = h.absolutePos(blockpos.offset(aint[0], 0, aint[1]));
            StairsShape stairsshape = BarCounterBlock.shapeAt(h.getLevel().getBlockState(blockpos1), h.getLevel(), blockpos1);
            String s = stairsshape.getSerializedName();
            h.assertTrue(s.startsWith(flag ? "outer" : "inner"), (flag ? "esquina hacia fuera: " : "esquina hacia dentro: ") + s);
         }

         BlockPos blockpos2 = h.absolutePos(blockpos.offset(0, 0, -1));
         h.assertTrue(BarCounterBlock.shapeAt(h.getLevel().getBlockState(blockpos2), h.getLevel(), blockpos2) == StairsShape.STRAIGHT, "los lados siguen rectos");
      }

      h.succeed();
   }

   public static void speakersConnectWithCable(GameTestHelper h) {
      BlockPos blockpos = new BlockPos(1, 1, 1);
      BlockPos blockpos1 = new BlockPos(4, 1, 1);
      BlockPos blockpos2 = new BlockPos(4, 1, 3);
      h.setBlock(blockpos, (Block)ModBlocks.DJ_TABLE.get());
      h.setBlock(blockpos1, (Block)ModBlocks.SPEAKER.get());
      h.setBlock(blockpos2, (Block)ModBlocks.SUBWOOFER.get());
      ServerPlayer serverplayer = h.makeMockServerPlayerInLevel();
      ItemStack itemstack = new ItemStack((ItemLike)ModItems.AUDIO_CABLE.get());
      SpeakerBlockEntity speakerblockentity = (SpeakerBlockEntity)h.getBlockEntity(blockpos1);
      SpeakerBlockEntity speakerblockentity1 = (SpeakerBlockEntity)h.getBlockEntity(blockpos2);
      h.assertFalse(AudioCableItem.connect(h.getLevel(), serverplayer, itemstack, speakerblockentity), "sin mesa en el cable no conecta");
      AudioCableItem.setLink(itemstack, h.absolutePos(blockpos), h.getLevel().dimension().location());
      h.assertTrue(AudioCableItem.connect(h.getLevel(), serverplayer, itemstack, speakerblockentity), "conecta");
      h.assertTrue(h.absolutePos(blockpos).equals(speakerblockentity.table()), "el altavoz sabe su mesa");
      h.assertTrue(AudioCableItem.connect(h.getLevel(), serverplayer, itemstack, speakerblockentity1) && speakerblockentity1.reach() > speakerblockentity.reach(), "el subwoofer llega m\u00e1s lejos");
      CompoundTag compoundtag = speakerblockentity.saveWithFullMetadata();
      SpeakerBlockEntity speakerblockentity2 = (SpeakerBlockEntity)BlockEntity.loadStatic(speakerblockentity.getBlockPos(), speakerblockentity.getBlockState(), compoundtag);
      h.assertTrue(speakerblockentity2 != null && h.absolutePos(blockpos).equals(speakerblockentity2.table()), "se guarda");
      h.assertFalse(AudioCableItem.connect(h.getLevel(), serverplayer, itemstack, speakerblockentity), "otra vez: desconecta");
      h.assertTrue(speakerblockentity.table() == null, "desconectado");
      AudioCableItem.connect(h.getLevel(), serverplayer, itemstack, speakerblockentity);
      AudioCableItem.setLink(itemstack, h.absolutePos(blockpos).above(5), h.getLevel().dimension().location());
      AudioCableItem.disconnect(h.getLevel(), serverplayer, speakerblockentity);
      h.assertTrue(speakerblockentity.table() == null, "May\u00fas + clic derecho desconecta");
      h.succeed();
   }

   public static void cocktailShakerMakesDrinks(GameTestHelper h) {
      BlockPos blockpos = new BlockPos(2, 1, 2);
      h.setBlock(blockpos, (Block)ModBlocks.COCKTAIL_SHAKER.get());
      CocktailShakerBlockEntity cocktailshakerblockentity = (CocktailShakerBlockEntity)h.getBlockEntity(blockpos);
      ServerPlayer serverplayer = h.makeMockServerPlayerInLevel();
      serverplayer.setPos(h.absolutePos(blockpos).getCenter().add(0.0D, 0.0D, 1.5D));
      InteractionHand interactionhand = InteractionHand.MAIN_HAND;
      cocktailshakerblockentity.use(serverplayer, interactionhand, new ItemStack(Items.DIRT));
      h.assertTrue(cocktailshakerblockentity.ingredients().isEmpty(), "la tierra no es un ingrediente");

      for(Item item : new Item[]{Items.SUGAR, Items.BLAZE_POWDER, Items.SUGAR_CANE}) {
         cocktailshakerblockentity.use(serverplayer, interactionhand, new ItemStack(item));
      }

      h.assertTrue(cocktailshakerblockentity.ingredients().size() == 3, "tres ingredientes");
      h.assertTrue(Cocktail.match(cocktailshakerblockentity.ingredients()) == Cocktail.BLAZE_RUM, "en cualquier orden");
      cocktailshakerblockentity.use(serverplayer, interactionhand, new ItemStack(Items.GLASS_BOTTLE));
      h.assertTrue(cocktailshakerblockentity.shaking() > 0 && cocktailshakerblockentity.ingredients().isEmpty(), "la agita");
      h.runAfterDelay(32L, () -> {
         Item item1 = (Item)ModItems.BLAZE_RUM.get();
         boolean flag = serverplayer.getInventory().contains(new ItemStack(item1)) || !h.getLevel().getEntitiesOfClass(ItemEntity.class, (new AABB(h.absolutePos(blockpos))).inflate(2.0D), (e) -> {
            return e.getItem().is(item1);
         }).isEmpty();
         h.assertTrue(flag, "sirve el Ron de Blaze");
         ItemStack itemstack = new ItemStack(item1, 3);
         itemstack.finishUsingItem(h.getLevel(), serverplayer);
         h.assertTrue(serverplayer.hasEffect(MobEffects.FIRE_RESISTANCE), "resistencia al fuego");
         h.assertTrue(serverplayer.hasEffect(ModEffects.holder(ModEffects.SWAY)), "balanceo");
         MobEffect holder = ModEffects.holder(ModEffects.TIPSY);
         h.assertTrue(serverplayer.getEffect(holder).getAmplifier() == 0, "achispado I");
         h.assertFalse(serverplayer.hasEffect(MobEffects.CONFUSION), "con uno no te mareas");
         itemstack.finishUsingItem(h.getLevel(), serverplayer);
         itemstack.finishUsingItem(h.getLevel(), serverplayer);
         h.assertTrue(serverplayer.getEffect(holder).getAmplifier() == 2, "achispado III: " + serverplayer.getEffect(holder).getAmplifier());
         h.assertTrue(serverplayer.hasEffect(MobEffects.CONFUSION), "con tres te mareas");
         h.succeed();
      });
   }

   public static void advancementsLoad(GameTestHelper h) {
      MinecraftServer minecraftserver = h.getLevel().getServer();

      for(String s : new String[]{"root", "dj_academy", "first_track", "headphones", "villager_dance", "all_lights", "all_pyro", "cocktail"}) {
         h.assertTrue(minecraftserver.getAdvancements().getAdvancement(DJNightclub.id(s)) != null, "falta el logro " + s);
      }

      ServerPlayer serverplayer = h.makeMockServerPlayerInLevel();
      ModAdvancements.award(serverplayer, "dj_academy");
      Advancement advancementholder = minecraftserver.getAdvancements().getAdvancement(DJNightclub.id("dj_academy"));
      h.assertTrue(serverplayer.getAdvancements().getOrStartProgress(advancementholder).isDone(), "DJ Academy concedido");
      h.succeed();
   }

   public static void sequencerUsesPresets(GameTestHelper h) {
      BlockPos blockpos = new BlockPos(1, 1, 1);
      BlockPos blockpos1 = new BlockPos(3, 1, 1);
      h.setBlock(blockpos, (Block)ModBlocks.LIGHT_CONTROLLER.get());
      h.setBlock(blockpos1, (Block)ModBlocks.RGB_LAMP.get());
      LightControllerBlockEntity lightcontrollerblockentity = (LightControllerBlockEntity)h.getBlockEntity(blockpos);
      LightGroupService.ensureNumbers(h.getLevel(), h.absolutePos(blockpos));
      ColoredLightBlockEntity coloredlightblockentity = (ColoredLightBlockEntity)h.getBlockEntity(blockpos1);
      LightConfig lightconfig = new LightConfig(true, 16711680, 33, ColorMode.FIXED, 1.0F, MovementMode.AUTO, MovePattern.SWEEP, 0.0F, 30.0F, 8.0F);
      List<ControllerPackets.ApplyPreset.Entry> list = List.of(new ControllerPackets.ApplyPreset.Entry(coloredlightblockentity.lightType(), coloredlightblockentity.getNumber(), lightconfig));
      int i = 100;
      lightcontrollerblockentity.configure(new int[]{i, -1, -1, -1, -1, -1, -1, -1}, SceneAdvance.BEATS_4, false, (ServerPlayer)null);
      h.assertTrue(lightcontrollerblockentity.steps()[0] == -1, "paso de predeterminado sin datos: vac\u00edo");
      lightcontrollerblockentity.setStepPreset(1, "Rojo", list);
      int[] aint = lightcontrollerblockentity.steps();
      h.assertTrue(aint[1] == i && lightcontrollerblockentity.stepPresetName(1).equals("Rojo"), "el paso usa el predeterminado");
      aint[0] = AmbientMode.RELAXED.ordinal();
      lightcontrollerblockentity.configure(aint, SceneAdvance.DROP, true, (ServerPlayer)null);
      h.assertTrue(coloredlightblockentity.getIntensity() == 55, "paso 1: Relajado");
      lightcontrollerblockentity.configure(new int[]{-1, i, -1, -1, -1, -1, -1, -1}, SceneAdvance.DROP, true, (ServerPlayer)null);
      h.assertTrue(lightcontrollerblockentity.currentStep() == 1 && coloredlightblockentity.getIntensity() == 33 && coloredlightblockentity.getColor() == 16711680, "paso 2: el predeterminado llega a la luz: " + coloredlightblockentity.getIntensity());
      CompoundTag compoundtag = lightcontrollerblockentity.saveWithFullMetadata();
      LightControllerBlockEntity lightcontrollerblockentity1 = (LightControllerBlockEntity)BlockEntity.loadStatic(lightcontrollerblockentity.getBlockPos(), lightcontrollerblockentity.getBlockState(), compoundtag);
      h.assertTrue(lightcontrollerblockentity1 != null && lightcontrollerblockentity1.steps()[1] == i && lightcontrollerblockentity1.stepPresetName(1).equals("Rojo"), "se guarda");
      CompoundTag compoundtag1 = lightcontrollerblockentity.getUpdateTag();
      h.assertFalse(compoundtag1.contains("SeqPresets"), "a los clientes no les llegan las luces del predeterminado");
      h.assertTrue(compoundtag1.contains("SeqPresetNames"), "pero s\u00ed su nombre");
      lightcontrollerblockentity.configure(new int[]{AmbientMode.DISCO.ordinal(), -1, -1, -1, -1, -1, -1, -1}, SceneAdvance.DROP, false, (ServerPlayer)null);
      h.assertTrue(lightcontrollerblockentity.stepPresetName(1).isEmpty(), "al quitar el paso se borra su copia");
      h.succeed();
   }

   public static void desksCanBeLocked(GameTestHelper h) {
      BlockPos blockpos = new BlockPos(3, 1, 3);
      h.setBlock(blockpos, (Block)ModBlocks.LIGHT_CONTROLLER.get());
      LightControllerBlockEntity lightcontrollerblockentity = (LightControllerBlockEntity)h.getBlockEntity(blockpos);
      Player player = h.makeMockPlayer();
      Player player1 = h.makeMockPlayer();
      DeskLock desklock = lightcontrollerblockentity.lock();
      h.assertTrue(desklock.canUse(player) && desklock.canUse(player1) && desklock.canChange(player1), "sin bloquear ni due\u00f1o: todos");
      desklock.setLocked(true, player);
      h.assertTrue(player.getUUID().equals(desklock.owner()), "quien bloquea una mesa sin due\u00f1o pasa a ser su due\u00f1o");
      h.assertTrue(desklock.canUse(player), "el due\u00f1o puede usarla");
      h.assertFalse(desklock.canUse(player1), "otro jugador no puede usarla");
      h.assertFalse(desklock.canChange(player1), "otro jugador no puede desbloquearla");
      h.assertTrue(DeskBlocks.destroyProgress(1.0F, player1, h.getLevel(), h.absolutePos(blockpos)) == 0.0F, "otro jugador no puede romperla");
      CompoundTag compoundtag = new CompoundTag();
      desklock.save(compoundtag);
      DeskLock desklock1 = new DeskLock();
      desklock1.load(compoundtag);
      h.assertTrue(desklock1.isLocked() && player.getUUID().equals(desklock1.owner()), "el bloqueo se guarda");
      desklock.setLocked(false, player);
      h.assertTrue(desklock.canUse(player1), "desbloqueada: todos otra vez");
      h.succeed();
   }
}
