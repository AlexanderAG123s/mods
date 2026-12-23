package com.djnightclub.client;

import com.djnightclub.DJNightclub;
import com.djnightclub.block.AcousticDoorBlock;
import com.djnightclub.block.BarCounterBlock;
import com.djnightclub.block.BarStoolBlock;
import com.djnightclub.block.BeatSensorBlock;
import com.djnightclub.block.CocktailShakerBlock;
import com.djnightclub.block.DJTableBlock;
import com.djnightclub.block.DiscoSpotlightBlock;
import com.djnightclub.block.FacingDecorBlock;
import com.djnightclub.block.FloorPadBlock;
import com.djnightclub.block.LaserBlock;
import com.djnightclub.block.LedBarBlock;
import com.djnightclub.block.LedScreenBlock;
import com.djnightclub.block.LightControllerBlock;
import com.djnightclub.block.LightPanelBlock;
import com.djnightclub.block.NeonSignBlock;
import com.djnightclub.block.PyroControllerBlock;
import com.djnightclub.block.PyroMachineBlock;
import com.djnightclub.block.RgbLampBlock;
import com.djnightclub.block.SpeakerBlock;
import com.djnightclub.block.StrobeBlock;
import com.djnightclub.block.SubwooferBlock;
import com.djnightclub.block.TrussBlock;
import com.djnightclub.block.VentDuctBlock;
import com.djnightclub.block.VipGateBlock;
import com.djnightclub.block.VipPostBlock;
import com.djnightclub.block.WallFanBlock;
import com.djnightclub.block.WashLightBlock;
import com.djnightclub.block.entity.ClientTrackedBlockEntities;
import com.djnightclub.block.entity.CocktailShakerBlockEntity;
import com.djnightclub.block.entity.ColoredLightBlockEntity;
import com.djnightclub.block.entity.DJTableBlockEntity;
import com.djnightclub.block.entity.DeskLock;
import com.djnightclub.block.entity.DiscoSpotlightBlockEntity;
import com.djnightclub.block.entity.LaserBlockEntity;
import com.djnightclub.block.entity.LedScreenBlockEntity;
import com.djnightclub.block.entity.LightControllerBlockEntity;
import com.djnightclub.block.entity.LockableDesk;
import com.djnightclub.block.entity.NeonSignBlockEntity;
import com.djnightclub.block.entity.PyroControllerBlockEntity;
import com.djnightclub.block.entity.PyroMachineBlockEntity;
import com.djnightclub.block.entity.SpeakerBlockEntity;
import com.djnightclub.block.entity.StrobeBlockEntity;
import com.djnightclub.block.entity.VideoScreenBlockEntity;
import com.djnightclub.block.entity.WashLightBlockEntity;
import com.djnightclub.client.audio.AudioAnalysis;
import com.djnightclub.client.audio.AudioEngine;
import com.djnightclub.client.audio.ClientAudioSync;
import com.djnightclub.client.audio.HeadphonesAudio;
import com.djnightclub.client.audio.SamplerSounds;
import com.djnightclub.client.audio.SessionRecorder;
import com.djnightclub.client.audio.TableChannel;
import com.djnightclub.client.audio.VideoWaves;
import com.djnightclub.client.audio.WaveformCache;
import com.djnightclub.client.external.TrustedHosts;
import com.djnightclub.client.gui.DJTableScreen;
import com.djnightclub.client.gui.GlowStickScreen;
import com.djnightclub.client.gui.GuideScreen;
import com.djnightclub.client.gui.LightConfigScreen;
import com.djnightclub.client.gui.LightControllerScreen;
import com.djnightclub.client.gui.MidiScreen;
import com.djnightclub.client.gui.ModConfigScreen;
import com.djnightclub.client.gui.PyroControllerScreen;
import com.djnightclub.client.gui.widget.Dropdown;
import com.djnightclub.client.gui.widget.SwitchDeskTab;
import com.djnightclub.client.library.MusicLibrary;
import com.djnightclub.client.library.Playlists;
import com.djnightclub.client.library.TrackInfo;
import com.djnightclub.client.lighting.ColoredLightManager;
import com.djnightclub.client.lighting.ColoredLightPass;
import com.djnightclub.client.lighting.MusicContext;
import com.djnightclub.client.midi.MidiAction;
import com.djnightclub.client.midi.MidiController;
import com.djnightclub.client.midi.MidiDevices;
import com.djnightclub.client.midi.MidiMapping;
import com.djnightclub.client.render.BeamRenderer;
import com.djnightclub.client.render.WorldOverlays;
import com.djnightclub.client.share.ShareClient;
import com.djnightclub.cocktail.Cocktail;
import com.djnightclub.compat.ShaderPacks;
import com.djnightclub.compat.SubLevels;
import com.djnightclub.compat.jei.DJNightclubJeiPlugin;
import com.djnightclub.config.DJNightclubConfig;
import com.djnightclub.dj.AudioUrls;
import com.djnightclub.dj.ChannelSettings;
import com.djnightclub.dj.CueMemory;
import com.djnightclub.dj.DeckAction;
import com.djnightclub.dj.DeckFx;
import com.djnightclub.dj.DeckState;
import com.djnightclub.dj.QueueEntry;
import com.djnightclub.dj.QueueMode;
import com.djnightclub.dj.SamplerPad;
import com.djnightclub.dj.SourceType;
import com.djnightclub.dj.VideoWave;
import com.djnightclub.entity.SeatEntity;
import com.djnightclub.item.AudioCableItem;
import com.djnightclub.light.AmbientMode;
import com.djnightclub.light.ColorMode;
import com.djnightclub.light.LightConfig;
import com.djnightclub.light.LightGroupService;
import com.djnightclub.light.LightShow;
import com.djnightclub.light.LightType;
import com.djnightclub.light.MovePattern;
import com.djnightclub.light.MovementMode;
import com.djnightclub.light.SceneAdvance;
import com.djnightclub.light.ScreenMode;
import com.djnightclub.light.WashPattern;
import com.djnightclub.network.ChannelPacket;
import com.djnightclub.network.ControllerPackets;
import com.djnightclub.network.DeckActionPacket;
import com.djnightclub.network.DeskLockPacket;
import com.djnightclub.network.LightGroupPacket;
import com.djnightclub.network.MixerPacket;
import com.djnightclub.network.ModNetwork;
import com.djnightclub.network.ModPacket;
import com.djnightclub.network.QueuePacket;
import com.djnightclub.network.SamplerPackets;
import com.djnightclub.network.ShowPacket;
import com.djnightclub.network.VideoScreenPacket;
import com.djnightclub.platform.Platform;
import com.djnightclub.platform.Services;
import com.djnightclub.pyro.PyroType;
import com.djnightclub.registry.ModBlocks;
import com.djnightclub.registry.ModItems;
import com.djnightclub.screen.ScreenContent;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.advancements.Advancement;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

public final class DevAutomation {
   private static final boolean AUTOPLAY = Boolean.getBoolean("dj_nightclub.autoplay");
   private static final String AUTOSCREEN = System.getProperty("dj_nightclub.autoscreen", "");
   private static final boolean AUDIOLOG = Boolean.getBoolean("dj_nightclub.audiolog");
   private static final boolean XFADE_TEST = Boolean.getBoolean("dj_nightclub.crossfadetest");
   private static final int AUTOQUIT = Integer.getInteger("dj_nightclub.autoquit", 0);
   private static final boolean AUTOSHOTS = Boolean.getBoolean("dj_nightclub.autoshots");
   private static final int LAN_PORT = Integer.getInteger("dj_nightclub.lanport", 0);
   private static final boolean TRANSPORT_TEST = Boolean.getBoolean("dj_nightclub.transporttest");
   private static final String URL_TEST = System.getProperty("dj_nightclub.urltest", "");
   private static final boolean URL_GUEST = Boolean.getBoolean("dj_nightclub.urlguest");
   private static final boolean LIBRARY_TEST = Boolean.getBoolean("dj_nightclub.librarytest");
   private static final boolean V10_TEST = Boolean.getBoolean("dj_nightclub.v10test");
   private static final boolean V10_BLOCKS = Boolean.getBoolean("dj_nightclub.v10blocks");
   private static final boolean V10_R2 = Boolean.getBoolean("dj_nightclub.v10r2");
   private static final boolean PERF_TEST = Boolean.getBoolean("dj_nightclub.perftest");
   private static final boolean SABLE_TEST = Boolean.getBoolean("dj_nightclub.sabletest");
   private static final boolean ROOM_TEST = Boolean.getBoolean("dj_nightclub.roomtest");
   private static final boolean GUIDE_TEST = Boolean.getBoolean("dj_nightclub.guidetest");
   private static final boolean IRIS_TEST = Boolean.getBoolean("dj_nightclub.iristest");
   private static final boolean VIEWER_TEST = Boolean.getBoolean("dj_nightclub.viewertest");
   private static final boolean PARTY_TEST = Boolean.getBoolean("dj_nightclub.partytest");
   private static final boolean BAR_TEST = Boolean.getBoolean("dj_nightclub.bartest");
   private static final boolean HAND_TEST = Boolean.getBoolean("dj_nightclub.handtest");
   private static List<Object[]> guideSpreads;
   private static final List<Integer> perfSamples = new ArrayList<>();
   private static boolean published;
   private static int ticksInWorld;
   private static int ticksOutsideWorld;
   private static boolean played;
   private static boolean screenOpened;
   private static BlockPos handBase;
   private static BlockPos roomTable;
   private static BlockPos sableOrigin;
   private static BlockPos screenBase;
   private static int repDeck;
   private static DJTableBlockEntity v10Table;
   private static BlockPos lightBase;
   private static float maxSquash;
   private static boolean squashShot;
   private static final String LIB_FOLDER = "Prueba carpetas";
   private static DJTableScreen confirmTarget;
   private static final String LIB_TRACK = "dj_nightclub_test_128bpm_48k.wav";

   private DevAutomation() {
   }

   public static void onTick() {
      if (AUTOPLAY || !AUTOSCREEN.isEmpty() || AUDIOLOG || AUTOQUIT > 0 || XFADE_TEST || AUTOSHOTS || LAN_PORT > 0 || TRANSPORT_TEST || !URL_TEST.isEmpty() || URL_GUEST || LIBRARY_TEST || V10_TEST || TrailerDirector.ENABLED) {
         Minecraft minecraft = Minecraft.getInstance();
         if (minecraft.level != null && minecraft.player != null) {
            ++ticksInWorld;
            if (ticksInWorld == 5 && !TrailerDirector.ENABLED && minecraft.player.isSpectator()) {
               minecraft.player.connection.sendCommand("gamemode creative");
            }

            if (ticksInWorld == 3 && minecraft.getSingleplayerServer() != null) {
               minecraft.player.connection.sendCommand("gamerule doMobLoot false");
            }

            if (TrailerDirector.ENABLED) {
               TrailerDirector.tick(minecraft, ticksInWorld);
            }

            DJTableBlockEntity djtableblockentity = nearestTable(minecraft);
            if (AUTOPLAY && !played && ticksInWorld > 60 && djtableblockentity != null && !MusicLibrary.get().isScanning()) {
               List<TrackInfo> list = MusicLibrary.get().tracks().stream().filter(TrackInfo::playable).toList();
               if (list.size() >= 1) {
                  played = true;

                  for(int i = 0; i < 2; ++i) {
                     TrackInfo trackinfo = list.get(Math.min(i, list.size() - 1));
                     ShareClient.loadLocal(djtableblockentity.getBlockPos(), i, trackinfo, true);
                  }

                  ModNetwork.sendToServer(new MixerPacket(djtableblockentity.getBlockPos(), 0.9F, 0.9F, 0.5F, 0.8F));
                  DJNightclub.LOGGER.info("[autotest] Reproduciendo '{}' en A y '{}' en B", list.get(0).id(), list.get(Math.min(1, list.size() - 1)).id());
               } else {
                  DJNightclub.LOGGER.warn("[autotest] No hay pistas v\u00e1lidas en {}", MusicLibrary.get().directory());
                  played = true;
               }
            }

            if (XFADE_TEST && (played || !AUTOPLAY) && djtableblockentity != null && ticksInWorld % 100 == 0) {
               float[] afloat = new float[]{0.0F, 1.0F, 0.5F};
               float f1 = afloat[ticksInWorld / 100 % 3];
               ModNetwork.sendToServer(new MixerPacket(djtableblockentity.getBlockPos(), 0.9F, 0.9F, f1, 0.8F));
               DJNightclub.LOGGER.info("[autotest] crossfader -> {}", f1);
            }

            if ("dj".equals(AUTOSCREEN) && !screenOpened && ticksInWorld > 200 && djtableblockentity != null) {
               screenOpened = true;
               minecraft.setScreen(new DJTableScreen(djtableblockentity.getBlockPos()));
            }

            if (AUDIOLOG && ticksInWorld % 40 == 0 && djtableblockentity != null) {
               TableChannel tablechannel = AudioEngine.get().getChannel(djtableblockentity.getBlockPos());
               if (tablechannel != null) {
                  AudioAnalysis audioanalysis = tablechannel.analysis();
                  TableChannel.DeckStatus tablechannel$deckstatus1 = tablechannel.status(0);
                  TableChannel.DeckStatus tablechannel$deckstatus = tablechannel.status(1);
                  StringBuilder stringbuilder = new StringBuilder();

                  for(float f : audioanalysis.bands()) {
                     stringbuilder.append(String.format("%.2f ", f));
                  }

                  DJNightclub.LOGGER.info("[audiolog] t={} A[{} {} {}ms/{}ms err='{}'] B[{} {} {}ms/{}ms err='{}'] xf={} level={} peakL={} peakR={} beats={} bpm={} bands=[{}] device='{}' fps={} rgbLights={}", new Object[]{minecraft.level.getGameTime(), tablechannel$deckstatus1.track(), tablechannel$deckstatus1.playing() ? "PLAY" : "STOP", tablechannel$deckstatus1.positionMs(), tablechannel$deckstatus1.lengthMs(), tablechannel$deckstatus1.error(), tablechannel$deckstatus.track(), tablechannel$deckstatus.playing() ? "PLAY" : "STOP", tablechannel$deckstatus.positionMs(), tablechannel$deckstatus.lengthMs(), tablechannel$deckstatus.error(), String.format("%.2f", djtableblockentity.getCrossfader()), String.format("%.3f", audioanalysis.level()), String.format("%.3f", audioanalysis.peakL()), String.format("%.3f", audioanalysis.peakR()), audioanalysis.beatCount(), String.format("%.1f", audioanalysis.bpm()), stringbuilder.toString().trim(), AudioEngine.get().deviceError(), minecraft.getFps(), ColoredLightManager.count()});
               }
            }

            if (LAN_PORT > 0 && !published && ticksInWorld > 40 && minecraft.getSingleplayerServer() != null) {
               published = true;
               minecraft.getSingleplayerServer().setUsesAuthentication(false);
               boolean flag = minecraft.getSingleplayerServer().publishServer(GameType.CREATIVE, false, LAN_PORT);
               DJNightclub.LOGGER.info("[autotest] Mundo abierto a LAN en el puerto {}: {}", LAN_PORT, flag);
            }

            if (TRANSPORT_TEST && played && djtableblockentity != null) {
               transportSequence(minecraft, djtableblockentity);
            }

            if (AUTOSHOTS && djtableblockentity != null) {
               screenshotSequence(minecraft, djtableblockentity);
            }

            if (LIBRARY_TEST && played && djtableblockentity != null) {
               librarySequence(minecraft, djtableblockentity);
            }

            if (V10_TEST && djtableblockentity != null) {
               v10Table = djtableblockentity;
            }

            if (V10_TEST && djtableblockentity == null && ticksInWorld > 1300 && v10Table != null && !v10Table.isRemoved()) {
               djtableblockentity = v10Table;
            }

            if (V10_TEST && played && djtableblockentity != null) {
               if (HAND_TEST) {
                  handSequence(minecraft, djtableblockentity);
               } else if (BAR_TEST) {
                  barSequence(minecraft, djtableblockentity);
               } else if (PARTY_TEST) {
                  partySequence(minecraft, djtableblockentity);
               } else if (VIEWER_TEST) {
                  viewerSequence(minecraft);
               } else if (IRIS_TEST) {
                  irisSequence(minecraft, djtableblockentity);
               } else if (GUIDE_TEST) {
                  guideSequence(minecraft);
               } else if (ROOM_TEST) {
                  roomSequence(minecraft, djtableblockentity);
               } else if (SABLE_TEST) {
                  sableSequence(minecraft, djtableblockentity);
               } else if (PERF_TEST) {
                  perfSequence(minecraft, djtableblockentity);
               } else if (V10_R2) {
                  v10Round2Sequence(minecraft, djtableblockentity);
               } else if (V10_BLOCKS) {
                  v10BlocksSequence(minecraft, djtableblockentity);
               } else {
                  v10Sequence(minecraft, djtableblockentity);
               }
            }

            if (!URL_TEST.isEmpty() && djtableblockentity != null) {
               urlSequence(minecraft, djtableblockentity);
            }

            if (URL_GUEST && djtableblockentity != null) {
               if (ticksInWorld == 120) {
                  shot(minecraft, "14_invitado_aviso");

                  for(int j = 0; j < 2; ++j) {
                     DeckState deckstate = djtableblockentity.deck(j);
                     DJNightclub.LOGGER.info("[urlguest] Deck {}: fuente={} confiable={} error='{}'", new Object[]{j, deckstate.source(), TrustedHosts.isTrusted(AudioUrls.host(deckstate.trackId())), AudioEngine.get().getChannel(djtableblockentity.getBlockPos()) == null ? "-" : AudioEngine.get().getChannel(djtableblockentity.getBlockPos()).status(j).error()});
                  }
               }

               if (ticksInWorld == 200) {
                  Set<String> set = new TreeSet<>();

                  for(int k = 0; k < 2; ++k) {
                     if (djtableblockentity.deck(k).source() == SourceType.URL) {
                        set.add(AudioUrls.host(djtableblockentity.deck(k).trackId()));
                     }
                  }

                  for(String s : set) {
                     DJNightclub.LOGGER.info("[urlguest] Ejecutando /{} allow {}", "dj-nightclub-client", s);
                     minecraft.player.connection.sendCommand("dj-nightclub-client allow " + s);
                  }
               }
            }

            if (AUTOQUIT > 0 && ticksInWorld == AUTOQUIT * 20) {
               DJNightclub.LOGGER.info("[autotest] Cierre autom\u00e1tico tras {} s", AUTOQUIT);
               minecraft.stop();
            }

         } else {
            ticksInWorld = 0;
            if (AUTOQUIT > 0 && ++ticksOutsideWorld > (AUTOQUIT + 120) * 20) {
               DJNightclub.LOGGER.warn("[autotest] No se entr\u00f3 al mundo a tiempo; cierre autom\u00e1tico");
               minecraft.stop();
            }

         }
      }
   }

   private static void serverDo(Minecraft mc, Consumer<ServerLevel> action) {
      IntegratedServer integratedserver = mc.getSingleplayerServer();
      if (integratedserver != null) {
         ResourceKey<Level> resourcekey = mc.level.dimension();
         integratedserver.execute(() -> {
            action.accept(integratedserver.getLevel(resourcekey));
         });
      }
   }

   private static void v10BlocksSequence(Minecraft mc, DJTableBlockEntity table) {
      BlockPos blockpos = table.getBlockPos().offset(0, 0, 4);
      switch (ticksInWorld) {
         case 100:
            serverDo(mc, (level) -> {
               Direction direction = Direction.SOUTH;
               Direction direction1 = Direction.UP;
               DirectionProperty directionproperty = HorizontalDirectionalBlock.FACING;
               level.getEntities(EntityType.VILLAGER, (new AABB(blockpos)).inflate(10.0D), (e) -> {
                  return true;
               }).forEach(Entity::discard);

               for(int i = -5; i <= -4; ++i) {
                  level.setBlock(blockpos.offset(i, 0, 1), (BlockState)((BarCounterBlock)ModBlocks.BAR_COUNTER.get()).defaultBlockState().setValue(directionproperty, direction), 3);
                  level.setBlock(blockpos.offset(i, 0, 2), ((BarStoolBlock)ModBlocks.BAR_STOOL.get()).defaultBlockState(), 3);
               }

               level.setBlock(blockpos.offset(-2, 0, 1), (BlockState)((SubwooferBlock)ModBlocks.SUBWOOFER.get()).defaultBlockState().setValue(SpeakerBlock.FACING, direction), 3);
               level.setBlock(blockpos.offset(-1, 0, 1), (BlockState)((FacingDecorBlock)ModBlocks.DJ_BOOTH.get()).defaultBlockState().setValue(directionproperty, direction), 3);
               level.setBlock(blockpos.offset(0, 0, 1), (BlockState)((FacingDecorBlock)ModBlocks.DJ_BOOTH.get()).defaultBlockState().setValue(directionproperty, direction), 3);
               level.setBlock(blockpos.offset(1, 0, 1), ((BeatSensorBlock)ModBlocks.BEAT_SENSOR.get()).defaultBlockState(), 3);
               level.setBlock(blockpos.offset(1, 0, 2), Blocks.REDSTONE_LAMP.defaultBlockState(), 3);
               level.setBlock(blockpos.offset(2, 0, 1), ((SlabBlock)ModBlocks.STAGE.get()).defaultBlockState(), 3);
               level.setBlock(blockpos.offset(2, 0, 2), (BlockState)((SlabBlock)ModBlocks.STAGE.get()).defaultBlockState().setValue(SlabBlock.TYPE, SlabType.DOUBLE), 3);
               BlockState blockstate = ((VipPostBlock)ModBlocks.VIP_POST.get()).defaultBlockState();
               level.setBlock(blockpos.offset(3, 0, 3), (BlockState)blockstate.setValue(VipPostBlock.EAST, true), 3);
               level.setBlock(blockpos.offset(4, 0, 3), (BlockState)((BlockState)blockstate.setValue(VipPostBlock.WEST, true)).setValue(VipPostBlock.EAST, true), 3);
               level.setBlock(blockpos.offset(5, 0, 3), (BlockState)blockstate.setValue(VipPostBlock.WEST, true), 3);
               DirectionProperty directionproperty1 = LightPanelBlock.FACING;
               level.setBlock(blockpos.offset(-1, 1, 1), (BlockState)((LedScreenBlock)ModBlocks.LED_SCREEN.get()).defaultBlockState().setValue(directionproperty1, direction), 3);
               level.setBlock(blockpos.offset(0, 1, 1), (BlockState)((LedScreenBlock)ModBlocks.LED_SCREEN.get()).defaultBlockState().setValue(directionproperty1, direction), 3);
               level.setBlock(blockpos.offset(-1, 3, 1), (BlockState)((NeonSignBlock)ModBlocks.NEON_SIGN.get()).defaultBlockState().setValue(directionproperty1, direction), 3);
               level.setBlock(blockpos.offset(0, 3, 1), (BlockState)((NeonSignBlock)ModBlocks.NEON_SIGN.get()).defaultBlockState().setValue(directionproperty1, direction), 3);
               level.setBlock(blockpos.offset(3, 2, 1), (BlockState)((StrobeBlock)ModBlocks.STROBE.get()).defaultBlockState().setValue(directionproperty1, direction), 3);
               level.setBlock(blockpos.offset(-4, 2, 1), (BlockState)((StrobeBlock)ModBlocks.STROBE.get()).defaultBlockState().setValue(directionproperty1, direction), 3);
               level.setBlock(blockpos.offset(4, 0, 1), (BlockState)((WashLightBlock)ModBlocks.WASH_LIGHT.get()).defaultBlockState().setValue(DiscoSpotlightBlock.FACING, direction1), 3);
               level.setBlock(blockpos.offset(5, 0, 1), (BlockState)((WashLightBlock)ModBlocks.WASH_LIGHT.get()).defaultBlockState().setValue(DiscoSpotlightBlock.FACING, direction1), 3);

               for(int j = -5; j <= 5; ++j) {
                  level.setBlock(blockpos.offset(j, 4, 1), (BlockState)((LedBarBlock)ModBlocks.LED_BAR.get()).defaultBlockState().setValue(LedBarBlock.AXIS, Axis.X), 3);
               }

               for(int j1 = 0; j1 < 3; ++j1) {
                  level.setBlock(blockpos.offset(-6, j1, 1), (BlockState)((LedBarBlock)ModBlocks.LED_BAR.get()).defaultBlockState().setValue(LedBarBlock.AXIS, Axis.Y), 3);
               }

               int[] aint = new int[]{16722120, 58879, 11550975, 8191824, 16769357};
               int k = 0;

               for(int l = -6; l <= 6; ++l) {
                  for(int i1 = 0; i1 <= 4; ++i1) {
                     BlockEntity blockentity1 = level.getBlockEntity(blockpos.offset(l, i1, -6));
                     if (blockentity1 instanceof ColoredLightBlockEntity coloredlightblockentity) {
                        coloredlightblockentity.setColor(aint[k++ % aint.length]);
                        coloredlightblockentity.setIntensity(100);
                        coloredlightblockentity.setColorMode(coloredlightblockentity instanceof StrobeBlockEntity ? ColorMode.STROBE : ColorMode.FIXED);
                        coloredlightblockentity.setOn(true);
                        if (coloredlightblockentity instanceof NeonSignBlockEntity neonsign) {
                           neonsign.setText(l < 0 ? "DJ" : "CLUB");
                        }

                        coloredlightblockentity.commit();
                     }
                  }
               }

               List<Supplier<PyroMachineBlock>> list = List.of(ModBlocks.SPARK_MACHINE, ModBlocks.STREAMER_CANNON, ModBlocks.BUBBLE_MACHINE, ModBlocks.FOAM_CANNON, ModBlocks.CO2_JET, ModBlocks.FIREWORK_LAUNCHER);

               for(int k1 = 0; k1 < list.size(); ++k1) {
                  level.setBlock(blockpos.offset(-5 + k1 * 2, 0, -2), (BlockState)((PyroMachineBlock)list.get(k1).get()).defaultBlockState().setValue(PyroMachineBlock.FACING, direction1), 3);
               }

            });
            break;
         case 120:
            look(mc, (double)blockpos.getX() + 0.5D, (double)blockpos.getY() + 2.4D, (double)blockpos.getZ() + 6.4D, (double)blockpos.getX() + 0.5D, (double)blockpos.getY() + 1.4D, (double)blockpos.getZ() + 0.5D);
            break;
         case 150:
            shot(mc, "v10b_sala");
            break;
         case 155:
            pyroOn(mc, blockpos, true);
            break;
         case 165:
            look(mc, (double)blockpos.getX() - 3.5D, (double)blockpos.getY() + 3.0D, (double)blockpos.getZ() + 2.5D, (double)blockpos.getX() + 1.0D, (double)blockpos.getY() + 2.0D, (double)blockpos.getZ() - 2.0D);
            break;
         case 175:
         case 180:
         case 185:
         case 190:
         case 195:
            shot(mc, "v10b_sala_piro_" + ticksInWorld);
            break;
         case 200:
            DJNightclub.LOGGER.info("[v10test] Sensor de ritmo: {}", mc.level.getBlockState(blockpos.offset(1, 0, 1)));
            break;
         case 205:
            shot(mc, "v10b_sala_piro2");
            break;
         case 210:
            pyroOn(mc, blockpos, false);
            break;
         case 245:
            look(mc, (double)blockpos.getX() + 0.5D, (double)blockpos.getY() + 2.0D, (double)blockpos.getZ() + 3.6D, (double)blockpos.getX() - 0.5D, (double)blockpos.getY() + 2.0D, (double)blockpos.getZ() + 1.5D);
            break;
         case 265:
            shot(mc, "v10b_pantalla_neon");
            break;
         case 270:
            look(mc, (double)blockpos.getX() - 3.0D, (double)blockpos.getY() + 1.6D, (double)blockpos.getZ() + 4.5D, (double)blockpos.getX() - 4.5D, (double)blockpos.getY() + 0.6D, (double)blockpos.getZ() + 1.5D);
            break;
         case 290:
            shot(mc, "v10b_barra");
            break;
         case 295:
            look(mc, (double)blockpos.getX() + 3.0D, (double)blockpos.getY() + 1.8D, (double)blockpos.getZ() + 5.5D, (double)blockpos.getX() + 4.0D, (double)blockpos.getY() + 0.7D, (double)blockpos.getZ() + 2.0D);
            break;
         case 315:
            shot(mc, "v10b_vip_wash");
            break;
         case 320:
            ClientScreens.openPyroController(table.getBlockPos().west(3));
            break;
         case 340:
            shot(mc, "v10b_mesa_piro");
            break;
         case 345:
            ClientScreens.openLightConfig(blockpos.offset(-1, 3, 1));
            break;
         case 365:
            shot(mc, "v10b_neon_config");
            break;
         case 370:
            ClientScreens.openLightController(table.getBlockPos().east(2));
            break;
         case 380:
            Screen screen = mc.screen;
            if (screen instanceof LightControllerScreen lightcontrollerscreen) {
               lightcontrollerscreen.configureSequencerForTest(new int[]{0, 1, 2, 4, -1, 3, -1, -1}, SceneAdvance.BEATS_8, true);
            }
            break;
         case 400:
            shot(mc, "v10b_secuenciador");
            BlockEntity blockentity = mc.level.getBlockEntity(table.getBlockPos().east(2));
            if (blockentity instanceof LightControllerBlockEntity lightcontrollerblockentity) {
               DJNightclub.LOGGER.info("[v10test] Secuenciador: en marcha={} paso={} modo={}", new Object[]{lightcontrollerblockentity.isRunning(), lightcontrollerblockentity.currentStep(), lightcontrollerblockentity.advance()});
            }
            break;
         case 405:
            mc.setScreen((Screen)null);
      }

   }

   private static void v10Round2Sequence(Minecraft mc, DJTableBlockEntity table) {
      BlockPos blockpos = table.getBlockPos().offset(-22, 0, 4);
      Direction direction = Direction.SOUTH;
      switch (ticksInWorld) {
         case 95:
            mc.player.connection.sendCommand("gamerule doDaylightCycle false");
            mc.player.connection.sendCommand("time set noon");
            break;
         case 100:
            serverDo(mc, (level) -> {
               for(int i = -8; i <= 8; ++i) {
                  for(int j = -6; j <= 6; ++j) {
                     level.setBlock(blockpos.offset(i, -1, j), Blocks.SMOOTH_STONE.defaultBlockState(), 2);

                     for(int k = 0; k < 7; ++k) {
                        level.setBlock(blockpos.offset(i, k, j), Blocks.AIR.defaultBlockState(), 2);
                     }
                  }
               }

               BlockState blockstate1 = ((TrussBlock)ModBlocks.TRUSS.get()).defaultBlockState();
               EnumProperty<Direction.Axis> enumproperty = RotatedPillarBlock.AXIS;

               for(int i1 = 0; i1 < 4; ++i1) {
                  level.setBlock(blockpos.offset(-5, i1, 0), blockstate1, 3);
               }

               for(int j1 = -8; j1 <= -6; ++j1) {
                  level.setBlock(blockpos.offset(j1, 3, 0), (BlockState)blockstate1.setValue(enumproperty, Axis.X), 3);
               }

               for(int k1 = -4; k1 <= -2; ++k1) {
                  level.setBlock(blockpos.offset(k1, 3, 0), (BlockState)blockstate1.setValue(enumproperty, Axis.X), 3);
               }

               for(int l1 = 1; l1 <= 2; ++l1) {
                  level.setBlock(blockpos.offset(-5, 3, l1), (BlockState)blockstate1.setValue(enumproperty, Axis.Z), 3);
               }

               for(int i2 = -2; i2 <= -1; ++i2) {
                  level.setBlock(blockpos.offset(-5, 3, i2), (BlockState)blockstate1.setValue(enumproperty, Axis.Z), 3);
               }

               level.setBlock(blockpos.offset(-5, 4, 0), blockstate1, 3);

               for(int j2 = -1; j2 <= 1; ++j2) {
                  level.setBlock(blockpos.offset(j2, 0, 0), (BlockState)((BarCounterBlock)ModBlocks.BAR_COUNTER.get()).defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, direction), 3);
                  level.setBlock(blockpos.offset(j2, 0, 2), ((BarStoolBlock)ModBlocks.BAR_STOOL.get()).defaultBlockState(), 3);
               }

               level.setBlock(blockpos.offset(3, 0, 0), ((Block)ModBlocks.STAGE_BLOCK.get()).defaultBlockState(), 3);
               level.setBlock(blockpos.offset(4, 0, 0), (BlockState)((SlabBlock)ModBlocks.STAGE.get()).defaultBlockState().setValue(SlabBlock.TYPE, SlabType.DOUBLE), 3);
               level.setBlock(blockpos.offset(5, 0, 0), ((SlabBlock)ModBlocks.STAGE.get()).defaultBlockState(), 3);
               BlockState blockstate2 = (BlockState)((VipGateBlock)ModBlocks.VIP_GATE.get()).defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH);
               BooleanProperty booleanproperty = VipGateBlock.SECOND;
               level.setBlock(blockpos.offset(1, 0, 4), ((VipPostBlock)ModBlocks.VIP_POST.get()).defaultBlockState(), 3);
               level.setBlock(blockpos.offset(2, 0, 4), blockstate2, 3);
               level.setBlock(blockpos.offset(3, 0, 4), (BlockState)blockstate2.setValue(booleanproperty, true), 3);
               level.setBlock(blockpos.offset(4, 0, 4), ((VipPostBlock)ModBlocks.VIP_POST.get()).defaultBlockState(), 3);
               level.setBlock(blockpos.offset(5, 0, 4), (BlockState)blockstate2.setValue(VipGateBlock.OPEN, true), 3);
               level.setBlock(blockpos.offset(6, 0, 4), (BlockState)((BlockState)blockstate2.setValue(VipGateBlock.OPEN, true)).setValue(booleanproperty, true), 3);
               level.setBlock(blockpos.offset(7, 0, 4), ((VipPostBlock)ModBlocks.VIP_POST.get()).defaultBlockState(), 3);

               for(int l = 1; l <= 7; ++l) {
                  BlockPos blockpos1 = blockpos.offset(l, 0, 4);
                  BlockState blockstate = level.getBlockState(blockpos1);
                  level.setBlock(blockpos1, Block.updateFromNeighbourShapes(blockstate, level, blockpos1), 3);
               }

               level.setBlock(blockpos.offset(-3, 0, 4), ((RgbLampBlock)ModBlocks.RGB_LAMP.get()).defaultBlockState(), 3);
               level.setBlock(blockpos.offset(-2, 0, 4), ((LightPanelBlock)ModBlocks.LIGHT_PANEL.get()).defaultBlockState(), 3);
               level.setBlock(blockpos.offset(-1, 0, 4), ((FloorPadBlock)ModBlocks.FLOOR_PAD.get()).defaultBlockState(), 3);
               BlockState blockstate3 = (BlockState)((AcousticDoorBlock)ModBlocks.ACOUSTIC_DOOR.get()).defaultBlockState().setValue(DoorBlock.FACING, direction);
               level.setBlock(blockpos.offset(0, 0, 4), blockstate3, 3);
               level.setBlock(blockpos.offset(0, 1, 4), (BlockState)blockstate3.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), 3);
               level.setBlock(blockpos.offset(-5, 0, 4), ((StrobeBlock)ModBlocks.STROBE.get()).defaultBlockState(), 3);
               DirectionProperty directionproperty = DiscoSpotlightBlock.FACING;
               level.setBlock(blockpos.offset(-7, 5, 3), (BlockState)((DiscoSpotlightBlock)ModBlocks.DISCO_SPOTLIGHT.get()).defaultBlockState().setValue(directionproperty, Direction.DOWN), 3);
               level.setBlock(blockpos.offset(-8, 2, 3), (BlockState)((DiscoSpotlightBlock)ModBlocks.DISCO_SPOTLIGHT.get()).defaultBlockState().setValue(directionproperty, Direction.EAST), 3);
               level.setBlock(blockpos.offset(-8, 3, 5), (BlockState)((LaserBlock)ModBlocks.LASER.get()).defaultBlockState().setValue(LaserBlock.FACING, Direction.EAST), 3);
               level.setBlock(blockpos.offset(-6, 0, 5), (BlockState)((DiscoSpotlightBlock)ModBlocks.DISCO_SPOTLIGHT.get()).defaultBlockState().setValue(directionproperty, Direction.UP), 3);
               Object[][] aobject1 = new Object[][]{{blockpos.offset(-7, 5, 3), 0.0F, -90.0F}, {blockpos.offset(-8, 2, 3), 270.0F, -45.0F}, {blockpos.offset(-8, 3, 5), 270.0F, 0.0F}, {blockpos.offset(-6, 0, 5), 90.0F, 30.0F}};

               for(Object[] aobject : aobject1) {
                  BlockEntity blockentity1 = level.getBlockEntity((BlockPos)aobject[0]);
                  if (blockentity1 instanceof DiscoSpotlightBlockEntity discospotlightblockentity) {
                     discospotlightblockentity.setColor(16769357);
                     discospotlightblockentity.setIntensity(100);
                     discospotlightblockentity.setOn(true);
                     discospotlightblockentity.setMovementMode(MovementMode.STATIC);
                     discospotlightblockentity.setPan((Float)aobject[1]);
                     discospotlightblockentity.setTilt((Float)aobject[2]);
                     discospotlightblockentity.commit();
                  }
               }

               level.setBlock(blockpos.offset(1, 3, -4), (BlockState)((WashLightBlock)ModBlocks.WASH_LIGHT.get()).defaultBlockState().setValue(DiscoSpotlightBlock.FACING, Direction.DOWN), 3);

               for(BlockPos blockpos2 : new BlockPos[]{blockpos.offset(-3, 0, 4), blockpos.offset(-2, 0, 4), blockpos.offset(-1, 0, 4), blockpos.offset(-5, 0, 4), blockpos.offset(1, 3, -4)}) {
                  BlockEntity blockentity2 = level.getBlockEntity(blockpos2);
                  if (blockentity2 instanceof ColoredLightBlockEntity coloredlightblockentity) {
                     coloredlightblockentity.setColor(58879);
                     coloredlightblockentity.setIntensity(100);
                     coloredlightblockentity.setColorMode(coloredlightblockentity instanceof StrobeBlockEntity ? ColorMode.STROBE : ColorMode.FIXED);
                     coloredlightblockentity.setOn(true);
                     if (coloredlightblockentity instanceof WashLightBlockEntity wash) {
                        wash.setVariant(WashPattern.RING.ordinal());
                     }

                     coloredlightblockentity.commit();
                  }
               }

            });
            break;
         case 120:
            look(mc, (double)blockpos.getX() - 2.0D, (double)blockpos.getY() + 3.2D, (double)blockpos.getZ() + 4.5D, (double)blockpos.getX() - 5.5D, (double)blockpos.getY() + 3.3D, (double)blockpos.getZ() + 0.5D);
            break;
         case 140:
            shot(mc, "v10r2_vigas");
            break;
         case 145:
            look(mc, (double)blockpos.getX() - 6.5D, (double)blockpos.getY() + 5.0D, (double)blockpos.getZ() + 3.5D, (double)blockpos.getX() - 5.5D, (double)blockpos.getY() + 3.5D, (double)blockpos.getZ() + 0.5D);
            break;
         case 160:
            shot(mc, "v10r2_vigas_arriba");
            break;
         case 165:
            look(mc, (double)blockpos.getX() + 2.5D, (double)blockpos.getY() + 2.0D, (double)blockpos.getZ() + 4.0D, (double)blockpos.getX() + 0.5D, (double)blockpos.getY() + 0.6D, (double)blockpos.getZ() + 0.5D);
            break;
         case 180:
            shot(mc, "v10r2_barra");
            break;
         case 185:
            look(mc, (double)blockpos.getX() + 2.5D, (double)blockpos.getY() + 1.8D, (double)blockpos.getZ() - 2.5D, (double)blockpos.getX() + 0.5D, (double)blockpos.getY() + 0.7D, (double)blockpos.getZ() + 0.5D);
            break;
         case 200:
            shot(mc, "v10r2_barra_detras");
            break;
         case 205:
            look(mc, (double)blockpos.getX() + 4.5D, (double)blockpos.getY() + 2.0D, (double)blockpos.getZ() + 7.5D, (double)blockpos.getX() + 4.5D, (double)blockpos.getY() + 0.5D, (double)blockpos.getZ() + 3.0D);
            break;
         case 220:
            shot(mc, "v10r2_vip_escenario");
            break;
         case 225:
            look(mc, (double)blockpos.getX() - 1.5D, (double)blockpos.getY() + 1.7D, (double)blockpos.getZ() + 7.0D, (double)blockpos.getX() - 2.5D, (double)blockpos.getY() + 0.6D, (double)blockpos.getZ() + 4.5D);
            break;
         case 240:
            shot(mc, "v10r2_lampara_puerta");
            break;
         case 245:
            mc.player.connection.sendCommand("time set midnight");
            look(mc, (double)blockpos.getX() + 4.0D, (double)blockpos.getY() + 2.5D, (double)blockpos.getZ() + 1.0D, (double)blockpos.getX() + 1.5D, (double)blockpos.getY() + 1.0D, (double)blockpos.getZ() - 4.0D);
            break;
         case 270:
            shot(mc, "v10r2_wash_anillo");
            break;
         case 275:
            serverDo(mc, (level) -> {
               BlockEntity blockentity1 = level.getBlockEntity(blockpos.offset(1, 3, -4));
               if (blockentity1 instanceof WashLightBlockEntity washlightblockentity) {
                  washlightblockentity.setVariant(WashPattern.FLOWER.ordinal());
                  washlightblockentity.commit();
               }

            });
            break;
         case 290:
            shot(mc, "v10r2_wash_flor");
            break;
         case 291:
            look(mc, (double)blockpos.getX() - 2.0D, (double)blockpos.getY() + 3.5D, (double)blockpos.getZ() + 9.0D, (double)blockpos.getX() - 6.5D, (double)blockpos.getY() + 2.0D, (double)blockpos.getZ() + 4.0D);
            break;
         case 294:
            shot(mc, "v10r2_focos_quietos");
            break;
         case 295:
            look(mc, (double)blockpos.getX() - 4.0D, (double)blockpos.getY() + 1.5D, (double)blockpos.getZ() + 6.0D, (double)blockpos.getX() - 5.0D, (double)blockpos.getY() + 0.3D, (double)blockpos.getZ() + 4.5D);
            break;
         case 300:
         case 303:
         case 306:
            shot(mc, "v10r2_estrobo_" + ticksInWorld);
            break;
         case 310:
            mc.player.connection.sendCommand("time set noon");
            IntegratedServer integratedserver = mc.getSingleplayerServer();
            UUID uuid = mc.player.getUUID();
            integratedserver.execute(() -> {
               ServerPlayer serverplayer = integratedserver.getPlayerList().getPlayer(uuid);
               if (serverplayer != null) {
                  serverplayer.getAbilities().flying = false;
                  serverplayer.onUpdateAbilities();
                  serverplayer.teleportTo(serverplayer.serverLevel(), (double)blockpos.getX() + 0.5D, (double)blockpos.getY(), (double)blockpos.getZ() + 3.5D, 0.0F, 10.0F);
                  boolean flag = SeatEntity.sit(serverplayer.serverLevel(), blockpos.offset(0, 0, 2), serverplayer);
                  DJNightclub.LOGGER.info("[v10test] Sentado en el taburete: {} (montado en {})", flag, serverplayer.getVehicle());
                  ItemStack itemstack = new ItemStack((ItemLike)ModItems.HEADPHONES.get());
                  serverplayer.setItemSlot(EquipmentSlot.HEAD, itemstack);
                  ItemStack itemstack1 = new ItemStack((ItemLike)ModItems.HEADPHONES.get());
                  ModItems.setHeadphonesColor(itemstack1, 16724048);
                  ArmorStand armorstand = (ArmorStand)EntityType.ARMOR_STAND.create(serverplayer.serverLevel());
                  if (armorstand != null) {
                     armorstand.moveTo((double)blockpos.getX() + 1.6D, (double)blockpos.getY(), (double)blockpos.getZ() + 3.2D, 180.0F, 0.0F);
                     armorstand.setItemSlot(EquipmentSlot.HEAD, itemstack1);
                     serverplayer.serverLevel().addFreshEntity(armorstand);
                  }

                  ItemStack itemstack2 = new ItemStack((ItemLike)ModItems.HEADPHONES.get());
                  ModItems.setHeadphonesColor(itemstack2, 51424);
                  serverplayer.setItemInHand(InteractionHand.MAIN_HAND, itemstack2);
               }
            });
            break;
         case 315:
         case 320:
         case 325:
            DJNightclub.LOGGER.info("[v10test] t={} veh\u00edculo={} pos={}", new Object[]{ticksInWorld, mc.player.getVehicle(), mc.player.position()});
            break;
         case 330:
            DJNightclub.LOGGER.info("[v10test] Cascos puestos: {} | veh\u00edculo={} y={}", new Object[]{HeadphonesAudio.isWearing(), mc.player.getVehicle(), String.format("%.3f", mc.player.getY())});
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            break;
         case 350:
            shot(mc, "v10r2_sentado_cascos");
            break;
         case 355:
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            break;
         case 370:
            shot(mc, "v10r2_cascos_mano");
            break;
         case 375:
            serverDo(mc, (level) -> {
               ServerPlayer serverplayer = level.getServer().getPlayerList().getPlayer(mc.player.getUUID());
               if (serverplayer != null) {
                  serverplayer.stopRiding();
               }

            });
            MusicLibrary.sampler().refresh();
            break;
         case 380:
            look(mc, (double)table.getBlockPos().getX() + 0.5D, (double)table.getBlockPos().getY() + 1.6D, (double)table.getBlockPos().getZ() + 2.5D, (double)table.getBlockPos().getX() + 0.5D, (double)table.getBlockPos().getY() + 0.8D, (double)table.getBlockPos().getZ() + 0.5D);
            break;
         case 390:
            ClientScreens.openDJTable(table.getBlockPos());
            break;
         case 400:
            Screen screen11 = mc.screen;
            if (screen11 instanceof DJTableScreen djtablescreen1) {
               djtablescreen1.openPadsForTest();
            }

            DJNightclub.LOGGER.info("[v10test] Sonidos del sampler: {}", MusicLibrary.sampler().tracks().stream().map(TrackInfo::id).toList());
            break;
         case 405:
            Screen screen10 = mc.screen;
            if (screen10 instanceof DJTableScreen djtablescreen) {
               djtablescreen.assignPadForTest(0, "air horn.mp3");
            }
            break;
         case 425:
            send("pad 1 en bucle", new SamplerPackets.Options(table.getBlockPos(), 0, 60, true));
            break;
         case 430:
            SamplerPad.Slot samplerpad$slot1 = table.pad(0);
            DJNightclub.LOGGER.info("[v10test] Pad 1: nombre='{}' huella={} listo={}", new Object[]{samplerpad$slot1.name(), samplerpad$slot1.hash(), SamplerSounds.isReady(samplerpad$slot1.hash())});
            DJNightclub.LOGGER.info("[v10test] Pad 1: volumen={} mantener={}", samplerpad$slot1.volume(), samplerpad$slot1.hold());
            shot(mc, "v10r2_pestana_pads");
            break;
         case 470:
            SamplerPad.Slot samplerpad$slot = table.pad(0);
            DJNightclub.LOGGER.info("[v10test] Pad 1 listo={}", SamplerSounds.isReady(samplerpad$slot.hash()));
            send("pad 1", new SamplerPackets.Press(table.getBlockPos(), 0, true));
            Screen screen12 = mc.screen;
            if (screen12 instanceof DJTableScreen djtablescreen2) {
               djtablescreen2.openMixForTest();
            }
            break;
         case 474:
            TableChannel tablechannel2 = AudioEngine.get().getChannel(table.getBlockPos());
            DJNightclub.LOGGER.info("[v10test] Canal de la mesa tras el pad: {}", tablechannel2 == null ? "-" : tablechannel2.analysis().level());
            break;
         case 482:
            TableChannel tablechannel1 = AudioEngine.get().getChannel(table.getBlockPos());
            DJNightclub.LOGGER.info("[v10test] Pad en bucle a los 12 ticks: suena={}", tablechannel1 != null && tablechannel1.hasPads());
            send("soltar pad 1", new SamplerPackets.Press(table.getBlockPos(), 0, false));
            break;
         case 486:
            shot(mc, "v10r2_mezcla_pads");
            break;
         case 488:
            TableChannel tablechannel = AudioEngine.get().getChannel(table.getBlockPos());
            DJNightclub.LOGGER.info("[v10test] Pad soltado: suena={}", tablechannel != null && tablechannel.hasPads());
            break;
         case 490:
            ClientScreens.openGuide();
            break;
         case 492:
            Screen screen9 = mc.screen;
            if (screen9 instanceof GuideScreen guidescreen4) {
               guidescreen4.openForTest((String)null, (String)null, 0);
            }

            List<String> list = GuideScreen.allKeys().stream().filter((k) -> {
               return !I18n.exists(k);
            }).toList();
            DJNightclub.LOGGER.info("[v10test] Libro: {} textos, sin traducir: {}", GuideScreen.allKeys().size(), list);
            break;
         case 500:
            shot(mc, "v10r2_libro_portada");
            break;
         case 502:
            Screen screen8 = mc.screen;
            if (screen8 instanceof GuideScreen guidescreen3) {
               guidescreen3.openForTest("dj_table", (String)null, 0);
            }
            break;
         case 510:
            shot(mc, "v10r2_libro_categoria");
            break;
         case 512:
            Screen screen7 = mc.screen;
            if (screen7 instanceof GuideScreen guidescreen2) {
               guidescreen2.openForTest("lighting_desk", "presets", 0);
            }
            break;
         case 520:
            shot(mc, "v10r2_libro_tema");
            break;
         case 521:
            Screen screen6 = mc.screen;
            if (screen6 instanceof GuideScreen guidescreen1) {
               guidescreen1.openForTest("lights", (String)null, 0);
            }

            RecipeManager recipemanager = mc.level.getRecipeManager();
            DJNightclub.LOGGER.info("[v10test] Recetas del libro que faltan: {}", GuideScreen.allRecipes().stream().filter((r) -> {
               return recipemanager.byKey(DJNightclub.id(r)).isEmpty();
            }).toList());
            break;
         case 522:
            shot(mc, "v10r2_libro_luces");
            break;
         case 523:
            Screen screen5 = mc.screen;
            if (screen5 instanceof GuideScreen guidescreen) {
               guidescreen.openForTest("decor", "vip", 0);
            }
            break;
         case 526:
            shot(mc, "v10r2_libro_receta");
            break;
         case 528:
            ClientScreens.openPyroController(table.getBlockPos().west(3));
            break;
         case 532:
            Screen screen4 = mc.screen;
            if (screen4 instanceof PyroControllerScreen pyrocontrollerscreen) {
               pyrocontrollerscreen.savePresetForTest("Confeti + fuego", PyroType.CONFETTI, PyroType.FLAME);
            }
            break;
         case 545:
            shot(mc, "v10r2_piro_preset");
            break;
         case 550:
            ClientScreens.openLightController(table.getBlockPos().east(2));
            break;
         case 555:
            Screen screen3 = mc.screen;
            if (screen3 instanceof LightControllerScreen lightcontrollerscreen3) {
               for(String s : new String[]{"Rave rojo", "Chill azul", "Boda", "Cierre", "Prueba"}) {
                  lightcontrollerscreen3.savePresetForTest(s);
               }

               lightcontrollerscreen3.setGridForTest(true);
            }
            break;
         case 565:
            shot(mc, "v10r2_luces_cuadricula");
            break;
         case 570:
            Screen screen2 = mc.screen;
            if (screen2 instanceof LightControllerScreen lightcontrollerscreen2) {
               lightcontrollerscreen2.editPresetForTest("Prueba");
            }
            break;
         case 585:
            shot(mc, "v10r2_luces_editando");
            Screen screen1 = mc.screen;
            if (screen1 instanceof LightControllerScreen lightcontrollerscreen1) {
               lightcontrollerscreen1.updatePresetForTest();
               lightcontrollerscreen1.savePresetEditForTest();
               lightcontrollerscreen1.setGridForTest(false);
            }
            break;
         case 595:
            shot(mc, "v10r2_luces_lista");
            break;
         case 598:
            Screen screen = mc.screen;
            if (screen instanceof LightControllerScreen lightcontrollerscreen) {
               lightcontrollerscreen.configureSequencerForTest(new int[]{0, 1, -1, -1, -1, -1, -1, -1}, SceneAdvance.BEATS_8, false);
               lightcontrollerscreen.cycleStepPresetForTest(2);
               lightcontrollerscreen.cycleStepPresetForTest(2);
            }
            break;
         case 625:
            BlockEntity s = mc.level.getBlockEntity(table.getBlockPos().east(2));
            if (s instanceof LightControllerBlockEntity lightcontrollerblockentity) {
               DJNightclub.LOGGER.info("[v10test] Secuenciador: pasos={} predeterminado del paso 3='{}'", Arrays.toString(lightcontrollerblockentity.steps()), lightcontrollerblockentity.stepPresetName(2));
            }

            shot(mc, "v10r2_secuenciador_pred");
            break;
         case 630:
            mc.setScreen((Screen)null);
      }

   }

   private static void barRing(ServerLevel level, BlockPos center, boolean out) {
      BlockState blockstate = ((BarCounterBlock)ModBlocks.BAR_COUNTER.get()).defaultBlockState();
      List<BlockPos> list = new ArrayList();

      for(int i = -1; i <= 1; ++i) {
         for(int j = -1; j <= 1; ++j) {
            if (i != 0 || j != 0) {
               Direction direction = j != 0 ? (j < 0 ? Direction.NORTH : Direction.SOUTH) : (i < 0 ? Direction.WEST : Direction.EAST);
               if (!out) {
                  direction = direction.getOpposite();
               }

               BlockPos blockpos = center.offset(i, 0, j);
               level.setBlock(blockpos, (BlockState)blockstate.setValue(BarCounterBlock.FACING, direction), 2);
               list.add(blockpos);
            }
         }
      }

      for(BlockPos blockpos1 : list) {
         BlockState blockstate1 = level.getBlockState(blockpos1);
         level.setBlock(blockpos1, (BlockState)blockstate1.setValue(BarCounterBlock.SHAPE, BarCounterBlock.shapeAt(blockstate1, level, blockpos1)), 2);
      }

      DJNightclub.LOGGER.info("[barra] anillo {}: {}", out ? "hacia fuera" : "hacia dentro", list.stream().map((px) -> {
         return ((StairsShape)level.getBlockState(px).getValue(BarCounterBlock.SHAPE)).getSerializedName();
      }).toList());
   }

   private static void handSequence(Minecraft mc, DJTableBlockEntity table) {
      switch (ticksInWorld) {
         case 95:
            mc.player.connection.sendCommand("gamerule doDaylightCycle false");
            mc.player.connection.sendCommand("time set noon");
            handBase = mc.player.blockPosition().above(30);
         case 96:
         case 97:
         case 98:
         case 99:
         case 101:
         case 102:
         case 103:
         case 104:
         case 106:
         case 107:
         case 108:
         case 109:
         case 110:
         case 111:
         case 112:
         case 113:
         case 114:
         case 115:
         case 116:
         case 117:
         case 118:
         case 119:
         case 121:
         case 122:
         case 123:
         case 124:
         case 126:
         case 128:
         case 129:
         case 130:
         case 131:
         case 132:
         case 133:
         case 134:
         case 136:
         case 138:
         case 140:
         case 141:
         case 143:
         case 146:
         case 147:
         case 148:
         case 149:
         case 151:
         case 153:
         case 154:
         case 155:
         case 157:
         case 159:
         case 160:
         case 161:
         case 163:
         case 166:
         case 167:
         case 170:
         case 171:
         case 173:
         case 174:
         case 175:
         case 177:
         case 179:
         case 181:
         case 183:
         case 184:
         case 185:
         case 187:
         case 189:
         case 190:
         case 191:
         case 193:
         case 196:
         case 197:
         case 198:
         case 200:
         case 202:
         case 203:
         case 204:
         case 206:
         case 208:
         case 209:
         case 210:
         case 212:
         case 214:
         case 217:
         case 219:
         case 220:
         case 221:
         case 223:
         case 225:
         case 227:
         case 229:
         case 230:
         case 231:
         case 233:
         case 234:
         case 235:
         case 237:
         case 239:
         case 240:
         case 241:
         case 242:
         case 243:
         case 244:
         case 245:
         case 246:
         case 247:
         case 248:
         case 249:
         case 251:
         case 253:
         case 254:
         case 257:
         case 258:
         case 259:
         case 261:
         default:
            break;
         case 100:
            BlockPos blockpos5 = handBase;
            serverDo(mc, (level) -> {
               for(BlockPos blockpos6 : BlockPos.betweenClosed(blockpos5.offset(-4, -1, -4), blockpos5.offset(4, -1, 9))) {
                  level.setBlock(blockpos6, Blocks.GRASS_BLOCK.defaultBlockState(), 2);
               }

               Direction[] adirection = new Direction[]{Direction.NORTH, Direction.SOUTH};

               for(int j = 0; j < 2; ++j) {
                  level.setBlock(blockpos5.offset(-1 + j * 2, 0, 5), (BlockState)((PyroControllerBlock)ModBlocks.PYRO_CONTROLLER.get()).defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, adirection[j]), 3);
                  level.setBlock(blockpos5.offset(-1 + j * 2, 0, 7), (BlockState)((LightControllerBlock)ModBlocks.LIGHT_CONTROLLER.get()).defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, adirection[j]), 3);
               }

            });
            break;
         case 105:
            mc.player.connection.sendCommand(String.format(Locale.ROOT, "tp @s %.1f %d %.1f 0 40", (double)handBase.getX() + 0.5D, handBase.getY(), (double)handBase.getZ() + 0.5D));
            mc.player.connection.sendCommand("item replace entity @s weapon.mainhand with dj_nightclub:vip_gate");
            mc.player.connection.sendCommand("item replace entity @s weapon.offhand with minecraft:air");
            break;
         case 120:
            mc.gui.getChat().clearMessages(false);
            break;
         case 125:
            shot(mc, "mano_valla");
            break;
         case 127:
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            break;
         case 135:
            shot(mc, "mano_valla_tercera");
            break;
         case 137:
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.player.connection.sendCommand("item replace entity @s weapon.mainhand with minecraft:air");
            mc.player.connection.sendCommand(String.format(Locale.ROOT, "tp @s %.1f %d %.1f 0 50", (double)handBase.getX() + 0.5D, handBase.getY(), (double)handBase.getZ() + 3.5D));
            break;
         case 139:
            mc.setScreen(new ModConfigScreen((Screen)null));
            break;
         case 142:
            shot(mc, "v13_ajustes_cache");
            break;
         case 144:
            mc.setScreen((Screen)null);
            break;
         case 145:
            mc.gui.getChat().clearMessages(false);
            break;
         case 150:
            shot(mc, "mesas_tablero");
            break;
         case 152:
            BlockPos blockpos4 = handBase.offset(-1, 0, 7);
            BlockEntity blockentity3 = mc.level.getBlockEntity(blockpos4);
            if (blockentity3 instanceof LightControllerBlockEntity lightcontrollerblockentity2) {
               mc.setScreen(new LightControllerScreen(blockpos4, lightcontrollerblockentity2));
            }
            break;
         case 156:
            shot(mc, "v13_luces_general2");
            break;
         case 158:
            Screen screen2 = mc.screen;
            if (screen2 instanceof LightControllerScreen lightcontrollerscreen2) {
               lightcontrollerscreen2.openAreaPopupForTest(true);
            }
            break;
         case 162:
            shot(mc, "v13_area_popup");
            break;
         case 164:
            Screen screen1 = mc.screen;
            if (screen1 instanceof LightControllerScreen lightcontrollerscreen1) {
               lightcontrollerscreen1.openAreaPopupForTest(false);
               mc.options.guiScale().set(1);
               mc.resizeDisplay();
               lightcontrollerscreen1.openShowForTest();
               lightcontrollerscreen1.showHowForTest("color");
            }
            break;
         case 165:
            serverDo(mc, (level) -> {
               BlockPos blockpos6 = handBase.offset(3, 0, 7);
               level.setBlock(blockpos6, ((DJTableBlock)ModBlocks.DJ_TABLE.get()).defaultBlockState(), 3);
               BlockEntity blockentity4 = level.getBlockEntity(blockpos6);
               if (blockentity4 instanceof DJTableBlockEntity djtableblockentity) {
                  blockentity4 = level.getBlockEntity(handBase.offset(-1, 0, 7));
                  if (blockentity4 instanceof LightControllerBlockEntity lightcontrollerblockentity3) {
                     djtableblockentity.deck(0).loadLocal("barra.mp3", 180000L, "");
                     djtableblockentity.deck(0).setVolume(1.0F);
                     djtableblockentity.deck(0).play(level.getGameTime());
                     djtableblockentity.sync();
                     String s = CueMemory.key(djtableblockentity.deck(0));

                     for(int j = 0; j < 10; ++j) {
                        lightcontrollerblockentity3.show().add(s, "Barra", new LightShow.Cue((long)j * 1000L, LightShow.Kind.LIGHTS_ON, 0));
                     }

                     lightcontrollerblockentity3.sync();
                  }
               }

            });
            break;
         case 168:
            shot(mc, "v13_show_paso");
            break;
         case 169:
            serverDo(mc, (level) -> {
               for(int j = 0; j < 20; ++j) {
                  level.setBlock(handBase.offset(-10 + j, 0, 11), ((RgbLampBlock)ModBlocks.RGB_LAMP.get()).defaultBlockState(), 3);
               }

            });
            break;
         case 172:
            Screen screen = mc.screen;
            if (screen instanceof LightControllerScreen lightcontrollerscreen) {
               lightcontrollerscreen.selectTabForTest(LightType.LAMP);
            }
            break;
         case 176:
            shot(mc, "v13_lista_luces");
            break;
         case 178:
            mc.setScreen((Screen)null);
            mc.options.guiScale().set(0);
            mc.resizeDisplay();
            break;
         case 180:
            mc.getWindow().setWindowed(1600, 900);
            break;
         case 182:
            mc.options.guiScale().set(1);
            mc.resizeDisplay();
            DJNightclubConfig.DJ_TABLE_UI_SCALE.set(1.0D);
            mc.setScreen(new DJTableScreen(handBase.offset(3, 0, 7)));
            break;
         case 186:
            shot(mc, "v13_mesa_1x");
            break;
         case 188:
            DJNightclubConfig.DJ_TABLE_UI_SCALE.set(DJTableScreen.maxScale());
            mc.setScreen(new DJTableScreen(handBase.offset(3, 0, 7)));
            break;
         case 192:
            shot(mc, "v13_mesa_max");
            break;
         case 194:
            DJNightclubConfig.DJ_TABLE_UI_SCALE.set(0.0D);
            mc.setScreen((Screen)null);
            break;
         case 195:
            BlockPos blockpos3 = handBase.offset(-1, 0, 7);
            DJNightclubConfig.LIGHT_DESK_UI_SCALE.set(1.0D);
            BlockEntity blockentity2 = mc.level.getBlockEntity(blockpos3);
            if (blockentity2 instanceof LightControllerBlockEntity lightcontrollerblockentity1) {
               mc.setScreen(new LightControllerScreen(blockpos3, lightcontrollerblockentity1));
            }
            break;
         case 199:
            shot(mc, "v13_luces_1x");
            break;
         case 201:
            BlockPos blockpos2 = handBase.offset(-1, 0, 7);
            DJNightclubConfig.LIGHT_DESK_UI_SCALE.set(8.0D);
            BlockEntity blockentity1 = mc.level.getBlockEntity(blockpos2);
            if (blockentity1 instanceof LightControllerBlockEntity lightcontrollerblockentity) {
               mc.setScreen(new LightControllerScreen(blockpos2, lightcontrollerblockentity));
            }
            break;
         case 205:
            shot(mc, "v13_luces_max");
            break;
         case 207:
            DJNightclubConfig.LIGHT_DESK_UI_SCALE.set(0.0D);
            DJNightclubConfig.PYRO_DESK_UI_SCALE.set(8.0D);
            BlockPos blockpos1 = handBase.offset(-1, 0, 5);
            BlockEntity blockentity = mc.level.getBlockEntity(blockpos1);
            if (blockentity instanceof PyroControllerBlockEntity pyrocontrollerblockentity) {
               mc.setScreen(new PyroControllerScreen(blockpos1));
            }
            break;
         case 211:
            shot(mc, "v13_piro_max");
            break;
         case 213:
            DJNightclubConfig.PYRO_DESK_UI_SCALE.set(0.0D);
            mc.setScreen((Screen)null);
            break;
         case 215:
            serverDo(mc, (level) -> {
               BlockEntity blockentity4 = level.getBlockEntity(handBase.offset(3, 0, 7));
               if (blockentity4 instanceof DJTableBlockEntity djtableblockentity) {
                  DeckState deckstate = djtableblockentity.deck(1);
                  long j = level.getGameTime();
                  deckstate.loadYouTube("dQw4w9WgXcQ", "V\u00eddeo de prueba");
                  deckstate.setDuration(200000L);
                  deckstate.seek(30000L, j);
                  deckstate.setCue(0, j);
                  deckstate.seek(80000L, j);
                  deckstate.setCue(1, j);
                  deckstate.seek(100000L, j);
                  deckstate.setLoop(140000L, 8000L, j);
                  djtableblockentity.sync();
               }

            });
            break;
         case 216:
            VideoWave videowave = new VideoWave();

            for(int i = 0; i < 300; ++i) {
               videowave.record(i, 0.3F + 0.6F * (float)Math.abs(Math.sin((double)i * 0.21D)));
            }

            VideoWaves.received("dQw4w9WgXcQ", videowave);
            break;
         case 218:
            mc.setScreen(new DJTableScreen(handBase.offset(3, 0, 7)));
            break;
         case 222:
            shot(mc, "v13_youtube_puntos");
            break;
         case 224:
            mc.setScreen((Screen)null);
            break;
         case 226:
            serverDo(mc, (level) -> {
               BlockPos blockpos6 = handBase.offset(-7, 0, 14);

               for(BlockPos blockpos7 : BlockPos.betweenClosed(blockpos6.offset(-1, -1, -2), blockpos6.offset(16, 4, 3))) {
                  level.setBlock(blockpos7, blockpos7.getY() == blockpos6.getY() - 1 ? Blocks.SMOOTH_STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
               }

               Block[] ablock = new Block[]{(Block)ModBlocks.POLISHED_NIGHTCLUB.get(), (Block)ModBlocks.POLISHED_NIGHTCLUB_STAIRS.get(), (Block)ModBlocks.POLISHED_NIGHTCLUB_SLAB.get(), (Block)ModBlocks.POLISHED_NIGHTCLUB_WALL.get(), (Block)ModBlocks.POLISHED_NIGHTCLUB_BRICKS.get(), (Block)ModBlocks.POLISHED_NIGHTCLUB_BRICK_STAIRS.get(), (Block)ModBlocks.POLISHED_NIGHTCLUB_BRICK_SLAB.get(), (Block)ModBlocks.POLISHED_NIGHTCLUB_BRICK_WALL.get(), (Block)ModBlocks.DJ_BOOTH_SLAB.get(), (Block)ModBlocks.DISCO_TILE.get()};

               for(int k = 0; k < ablock.length; ++k) {
                  BlockState blockstate = ablock[k].defaultBlockState();
                  if (blockstate.hasProperty(HorizontalDirectionalBlock.FACING)) {
                     blockstate = (BlockState)blockstate.setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH);
                  }

                  if (blockstate.hasProperty(StairBlock.FACING)) {
                     blockstate = (BlockState)blockstate.setValue(StairBlock.FACING, Direction.SOUTH);
                  }

                  level.setBlock(blockpos6.east(k + k / 4), blockstate, 3);
                  level.setBlock(blockpos6.east(k + k / 4).south(), ablock[k] instanceof WallBlock ? blockstate : ablock[k].defaultBlockState(), 3);
               }

               BlockState blockstate1 = ((VentDuctBlock)ModBlocks.VENTILATION_DUCT.get()).defaultBlockState();
               BlockState blockstate2 = ((VentDuctBlock)ModBlocks.VENTILATION_DUCT_GRILLE.get()).defaultBlockState();
               BlockPos blockpos8 = blockpos6.offset(0, 3, 1);
               List<BlockPos> list = new ArrayList();

               for(int j = 0; j < 9; ++j) {
                  list.add(blockpos8.east(j));
               }

               list.add(blockpos8.east(4).north());
               list.add(blockpos8.east(4).north(2));
               list.add(blockpos8.east(8).below());
               list.add(blockpos8.east(8).below(2));

               for(BlockPos blockpos9 : list) {
                  level.setBlock(blockpos9, (blockpos9.getX() - blockpos8.getX()) % 3 == 1 && blockpos9.getZ() == blockpos8.getZ() && blockpos9.getY() == blockpos8.getY() ? blockstate2 : blockstate1, 3);
               }

               level.setBlock(blockpos8.west(), (BlockState)((WallFanBlock)ModBlocks.WALL_FAN.get()).defaultBlockState().setValue(WallFanBlock.FACING, Direction.WEST), 3);
               level.setBlock(blockpos6.offset(12, 1, 0), (BlockState)((WallFanBlock)ModBlocks.WALL_FAN.get()).defaultBlockState().setValue(WallFanBlock.FACING, Direction.NORTH), 3);

               for(BlockPos blockpos10 : list) {
                  level.setBlock(blockpos10, Block.updateFromNeighbourShapes(level.getBlockState(blockpos10), level, blockpos10), 3);
               }

            });
            break;
         case 228:
            BlockPos blockpos = handBase.offset(-7, 0, 14);
            mc.player.connection.sendCommand(String.format(Locale.ROOT, "tp @s %.1f %d %.1f 0 15", (double)blockpos.getX() + 6.5D, blockpos.getY() + 2, (double)blockpos.getZ() - 8.5D));
            mc.player.connection.sendCommand("time set noon");
            break;
         case 232:
            mc.player.connection.sendCommand(String.format(Locale.ROOT, "tp @s %.1f %d %.1f 0 10", (double)(handBase.getX() - 7) + 4.5D, handBase.getY() + 3, (double)(handBase.getZ() + 14) - 2.5D));
            break;
         case 236:
            shot(mc, "v14_bloques");
            break;
         case 238:
            mc.player.connection.sendCommand("time set midnight");
            mc.player.connection.sendCommand("item replace entity @s weapon.mainhand with dj_nightclub:glow_stick[custom_data={GlowStick:{Colors:[I;16711680,65280],Mode:1}}]");
            mc.player.connection.sendCommand("item replace entity @s weapon.offhand with dj_nightclub:glow_stick[custom_data={GlowStick:{Colors:[I;255],Mode:0}}]");
            mc.player.connection.sendCommand(String.format(Locale.ROOT, "tp @s %.1f %d %.1f 0 30", (double)handBase.getX() + 0.5D, handBase.getY(), (double)handBase.getZ() + 0.5D));
            break;
         case 250:
            shot(mc, "v14_palo_mano");
            break;
         case 252:
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            break;
         case 255:
            shot(mc, "v14_palo_tercera");
            break;
         case 256:
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.setScreen(new GlowStickScreen(InteractionHand.MAIN_HAND));
            break;
         case 260:
            shot(mc, "v14_palo_menu");
            break;
         case 262:
            mc.setScreen((Screen)null);
      }

   }

   private static void barSequence(Minecraft mc, DJTableBlockEntity table) {
      BlockPos blockpos = table.getBlockPos().offset(-22, 0, 4);
      switch (ticksInWorld) {
         case 95:
            mc.player.connection.sendCommand("gamerule doDaylightCycle false");
            mc.player.connection.sendCommand("time set noon");
            break;
         case 105:
            serverDo(mc, (level) -> {
               for(BlockPos blockpos1 : BlockPos.betweenClosed(blockpos.offset(-8, 0, -6), blockpos.offset(8, 6, 8))) {
                  level.setBlock(blockpos1, Blocks.AIR.defaultBlockState(), 2);
               }

               for(BlockPos blockpos5 : BlockPos.betweenClosed(blockpos.offset(-8, -1, -6), blockpos.offset(8, -1, 8))) {
                  level.setBlock(blockpos5, Blocks.GRASS_BLOCK.defaultBlockState(), 2);
               }

               BlockState blockstate1 = ((BarCounterBlock)ModBlocks.BAR_COUNTER.get()).defaultBlockState();
               Direction direction1 = Direction.NORTH;
               Direction direction = Direction.EAST;
               BlockPos blockpos2 = blockpos.offset(-4, 0, -2);

               for(BlockPos blockpos3 : new BlockPos[]{blockpos2, blockpos2.east(), blockpos2.east(2)}) {
                  level.setBlock(blockpos3, (BlockState)blockstate1.setValue(BarCounterBlock.FACING, direction1), 3);
               }

               for(BlockPos blockpos8 : new BlockPos[]{blockpos2.east(2).south(), blockpos2.east(2).south(2)}) {
                  level.setBlock(blockpos8, (BlockState)blockstate1.setValue(BarCounterBlock.FACING, direction), 3);
               }

               BlockPos blockpos6 = blockpos.offset(2, 0, -2);

               for(BlockPos blockpos4 : new BlockPos[]{blockpos6, blockpos6.east(), blockpos6.east(2)}) {
                  level.setBlock(blockpos4, (BlockState)blockstate1.setValue(BarCounterBlock.FACING, direction1), 3);
               }

               for(BlockPos blockpos9 : new BlockPos[]{blockpos6.north(), blockpos6.north(2)}) {
                  level.setBlock(blockpos9, (BlockState)blockstate1.setValue(BarCounterBlock.FACING, direction), 3);
               }

               for(BlockPos blockpos10 : new BlockPos[]{blockpos2, blockpos2.east(), blockpos2.east(2), blockpos2.east(2).south(), blockpos2.east(2).south(2), blockpos6, blockpos6.east(), blockpos6.east(2), blockpos6.north(), blockpos6.north(2)}) {
                  BlockState blockstate = level.getBlockState(blockpos10);
                  level.setBlock(blockpos10, (BlockState)blockstate.setValue(BarCounterBlock.SHAPE, BarCounterBlock.shapeAt(blockstate, level, blockpos10)), 2);
               }

               for(BlockPos blockpos7 : BlockPos.betweenClosed(blockpos.offset(-4, 0, 6), blockpos.offset(4, 4, 6))) {
                  level.setBlock(blockpos7, Blocks.BLACK_CONCRETE.defaultBlockState(), 2);
               }

               String[] astring = new String[]{"DJ", "PANCHO", "iiii"};
               int[] aint = new int[]{16769357, 16722120, 58879};

               for(int j = 0; j < astring.length; ++j) {
                  BlockPos blockpos11 = blockpos.offset(-2 + j * 2, 2, 5);
                  level.setBlock(blockpos11, (BlockState)((NeonSignBlock)ModBlocks.NEON_SIGN.get()).defaultBlockState().setValue(LightPanelBlock.FACING, Direction.NORTH), 3);
                  BlockEntity blockentity = level.getBlockEntity(blockpos11);
                  if (blockentity instanceof NeonSignBlockEntity neonsignblockentity) {
                     neonsignblockentity.setText(astring[j]);
                     neonsignblockentity.setOn(true);
                     neonsignblockentity.setColor(aint[j]);
                     neonsignblockentity.commit();
                  }
               }

               Direction direction2 = Direction.NORTH;

               for(int k = -1; k <= 1; ++k) {
                  level.setBlock(blockpos.offset(k, 0, 4), (BlockState)((FacingDecorBlock)ModBlocks.DJ_BOOTH.get()).defaultBlockState().setValue(FacingDecorBlock.FACING, direction2), 3);
               }

               level.setBlock(blockpos.offset(-3, 0, 4), (BlockState)((SpeakerBlock)ModBlocks.SPEAKER.get()).defaultBlockState().setValue(SpeakerBlock.FACING, direction2), 3);
               level.setBlock(blockpos.offset(3, 0, 4), (BlockState)((SubwooferBlock)ModBlocks.SUBWOOFER.get()).defaultBlockState().setValue(SpeakerBlock.FACING, direction2), 3);
               level.setBlock(blockpos.offset(-2, 1, 4), ((PyroMachineBlock)ModBlocks.FLAME_MACHINE.get()).defaultBlockState(), 3);
               level.setBlock(blockpos.offset(2, 1, 4), ((PyroMachineBlock)ModBlocks.SMOKE_MACHINE.get()).defaultBlockState(), 3);
               BlockState blockstate2 = ((StairBlock)ModBlocks.ACOUSTIC_PANEL_STAIRS.get()).defaultBlockState();

               for(int l = 0; l < 3; ++l) {
                  level.setBlock(blockpos.offset(-6 + l, 0, 1), (BlockState)blockstate2.setValue(StairBlock.FACING, Direction.SOUTH), 3);
               }

               level.setBlock(blockpos.offset(-6, 0, 2), ((Block)ModBlocks.ACOUSTIC_PANEL.get()).defaultBlockState(), 3);
               level.setBlock(blockpos.offset(-5, 0, 2), ((SlabBlock)ModBlocks.ACOUSTIC_PANEL_SLAB.get()).defaultBlockState(), 3);
               level.setBlock(blockpos.offset(-4, 0, 2), (BlockState)((SlabBlock)ModBlocks.ACOUSTIC_PANEL_SLAB.get()).defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP), 3);
               DJNightclub.LOGGER.info("[barra] L exterior: {} | L interior: {}", level.getBlockState(blockpos2.east(2)).getValue(BarCounterBlock.SHAPE), level.getBlockState(blockpos6).getValue(BarCounterBlock.SHAPE));
               level.setBlock(blockpos.offset(-3, 1, 1), (BlockState)((CocktailShakerBlock)ModBlocks.COCKTAIL_SHAKER.get()).defaultBlockState().setValue(CocktailShakerBlock.FACING, Direction.SOUTH), 3);
               ServerPlayer serverplayer = level.getServer().getPlayerList().getPlayer(mc.player.getUUID());
               Item[] aitem = new Item[]{(Item)ModItems.BLAZE_RUM.get(), (Item)ModItems.ENDER_MOJITO.get(), (Item)ModItems.SLIME_SHOT.get(), (Item)ModItems.AUDIO_CABLE.get(), (Item)ModItems.DJ_MANUAL.get(), (Item)ModItems.COCKTAIL_SHAKER.get(), (Item)ModItems.SPEAKER.get(), (Item)ModItems.BAR_COUNTER.get(), Items.BOOK};

               for(int i = 0; i < aitem.length; ++i) {
                  serverplayer.getInventory().setItem(i, new ItemStack(aitem[i]));
               }

            });
            break;
         case 120:
            look(mc, (double)blockpos.getX() - 0.5D, (double)blockpos.getY() + 2.4D, (double)blockpos.getZ() - 4.5D, (double)blockpos.getX() - 1.5D, (double)blockpos.getY() + 0.8D, (double)blockpos.getZ() - 1.5D);
            break;
         case 150:
            shot(mc, "bar_L_ext_frente");
            break;
         case 152:
            look(mc, (double)blockpos.getX() - 3.5D, (double)blockpos.getY() + 2.4D, (double)blockpos.getZ() + 1.5D, (double)blockpos.getX() - 1.5D, (double)blockpos.getY() + 0.8D, (double)blockpos.getZ() - 1.5D);
            break;
         case 170:
            shot(mc, "bar_L_ext_detras");
            break;
         case 172:
            look(mc, (double)blockpos.getX() + 6.5D, (double)blockpos.getY() + 2.4D, (double)blockpos.getZ() - 5.5D, (double)blockpos.getX() + 2.5D, (double)blockpos.getY() + 0.8D, (double)blockpos.getZ() - 1.5D);
            break;
         case 190:
            shot(mc, "bar_L_int_frente");
            break;
         case 192:
            look(mc, (double)blockpos.getX() + 1.5D, (double)blockpos.getY() + 2.4D, (double)blockpos.getZ() + 0.5D, (double)blockpos.getX() + 2.5D, (double)blockpos.getY() + 0.8D, (double)blockpos.getZ() - 2.5D);
            break;
         case 200:
            shot(mc, "bar_L_int_detras");
            break;
         case 202:
            look(mc, (double)blockpos.getX() + 0.5D, (double)blockpos.getY() + 2.6D, (double)blockpos.getZ() + 1.5D, (double)blockpos.getX() + 0.5D, (double)blockpos.getY() + 2.5D, (double)blockpos.getZ() + 5.5D);
            break;
         case 212:
            shot(mc, "bar_letreros");
            break;
         case 214:
            look(mc, (double)blockpos.getX() + 0.5D, (double)blockpos.getY() + 1.4D, (double)blockpos.getZ() + 1.0D, (double)blockpos.getX() + 0.5D, (double)blockpos.getY() + 0.6D, (double)blockpos.getZ() + 4.5D);
            break;
         case 224:
            shot(mc, "bar_cabina_a");
            break;
         case 226:
            shot(mc, "bar_cabina_b");
            break;
         case 228:
            look(mc, (double)blockpos.getX() - 4.5D, (double)blockpos.getY() + 2.2D, (double)blockpos.getZ() + 5.0D, (double)blockpos.getX() - 4.5D, (double)blockpos.getY() + 0.4D, (double)blockpos.getZ() + 1.5D);
            break;
         case 240:
            shot(mc, "bar_acustico");
            break;
         case 242:
            look(mc, (double)blockpos.getX() - 2.5D, (double)blockpos.getY() + 2.1D, (double)blockpos.getZ() + 2.9D, (double)blockpos.getX() - 2.5D, (double)blockpos.getY() + 1.15D, (double)blockpos.getZ() + 1.4D);
            break;
         case 254:
            shot(mc, "fix_coctelera");
            break;
         case 256:
            serverDo(mc, (level) -> {
               BlockPos blockpos1 = table.getBlockPos();

               for(BlockPos blockpos2 : new BlockPos[]{blockpos.offset(-3, 0, 4), blockpos.offset(3, 0, 4)}) {
                  BlockEntity blockentity = level.getBlockEntity(blockpos2);
                  if (blockentity instanceof SpeakerBlockEntity speakerblockentity) {
                     speakerblockentity.setTable(blockpos1);
                  }
               }

               ServerPlayer serverplayer = level.getServer().getPlayerList().getPlayer(mc.player.getUUID());
               ItemStack itemstack = new ItemStack((ItemLike)ModItems.AUDIO_CABLE.get());
               AudioCableItem.setLink(itemstack, blockpos1, level.dimension().location());
               serverplayer.getInventory().setItem(serverplayer.getInventory().selected, itemstack);
            });
            break;
         case 258:
            look(mc, (double)blockpos.getX() + 0.5D, (double)blockpos.getY() + 3.5D, (double)blockpos.getZ() - 3.5D, (double)blockpos.getX() + 1.5D, (double)blockpos.getY() + 0.5D, (double)(blockpos.getZ() + 4));
            break;
         case 272:
            shot(mc, "fix_cable_dos");
            break;
         case 274:
            serverDo(mc, (level) -> {
               BlockEntity blockentity = level.getBlockEntity(blockpos.offset(-3, 0, 4));
               if (blockentity instanceof SpeakerBlockEntity speakerblockentity) {
                  speakerblockentity.setTable((BlockPos)null);
               }

            });
            break;
         case 288:
            shot(mc, "fix_cable_uno");
            break;
         case 290:
            serverDo(mc, (level) -> {
               ServerPlayer serverplayer = level.getServer().getPlayerList().getPlayer(mc.player.getUUID());
               serverplayer.getInventory().setItem(serverplayer.getInventory().selected, new ItemStack((ItemLike)ModItems.AUDIO_CABLE.get()));
            });
            break;
         case 304:
            shot(mc, "fix_cable_sin_mesa");
            break;
         case 306:
            mc.setScreen(new ModConfigScreen((Screen)null));
            Screen screen1 = mc.screen;
            if (screen1 instanceof ModConfigScreen modconfigscreen) {
               modconfigscreen.showTabForTest("WORLD");
            }
            break;
         case 316:
            shot(mc, "fix_ajustes_mundo");
            break;
         case 318:
            mc.setScreen((Screen)null);
            break;
         case 320:
            serverDo(mc, (level) -> {
               ServerPlayer serverplayer = level.getServer().getPlayerList().getPlayer(mc.player.getUUID());
               serverplayer.setItemSlot(EquipmentSlot.HEAD, new ItemStack((ItemLike)ModItems.HEADPHONES.get()));
               BlockPos blockpos1 = blockpos.offset(-7, 0, -4);
               level.setBlock(blockpos1, ((PyroControllerBlock)ModBlocks.PYRO_CONTROLLER.get()).defaultBlockState(), 3);
               Block[] ablock = new Block[]{(Block)ModBlocks.SMOKE_MACHINE.get(), (Block)ModBlocks.FLAME_MACHINE.get(), (Block)ModBlocks.CONFETTI_MACHINE.get(), (Block)ModBlocks.SPARK_MACHINE.get(), (Block)ModBlocks.STREAMER_CANNON.get(), (Block)ModBlocks.BUBBLE_MACHINE.get(), (Block)ModBlocks.FOAM_CANNON.get(), (Block)ModBlocks.CO2_JET.get(), (Block)ModBlocks.FIREWORK_LAUNCHER.get()};

               for(int i = 0; i < ablock.length; ++i) {
                  level.setBlock(blockpos1.offset(-1 - i % 3, 0, -2 - i / 3), ablock[i].defaultBlockState(), 3);
               }

            });
            break;
         case 322:
            look(mc, (double)blockpos.getX() - 6.5D, (double)blockpos.getY() + 1.6D, (double)blockpos.getZ() - 1.5D, (double)(blockpos.getX() - 8), (double)blockpos.getY() + 0.5D, (double)(blockpos.getZ() - 6));
            break;
         case 330:
            ModNetwork.sendToServer(new ControllerPackets.Pyro(blockpos.offset(-7, 0, -4), (PyroType)null, 0, 20));
            break;
         case 350:
            serverDo(mc, (level) -> {
               ServerPlayer serverplayer = level.getServer().getPlayerList().getPlayer(mc.player.getUUID());

               for(String s : new String[]{"headphones", "all_pyro"}) {
                  Advancement advancementholder = level.getServer().getAdvancements().getAdvancement(DJNightclub.id(s));
                  DJNightclub.LOGGER.info("[barra] logro {}: {}", s, advancementholder != null && serverplayer.getAdvancements().getOrStartProgress(advancementholder).isDone());
               }

            });
            break;
         case 352:
            serverDo(mc, (level) -> {
               Block[] ablock = new Block[]{(Block)ModBlocks.SMOKE_MACHINE.get(), (Block)ModBlocks.FLAME_MACHINE.get(), (Block)ModBlocks.CONFETTI_MACHINE.get(), (Block)ModBlocks.SPARK_MACHINE.get(), (Block)ModBlocks.STREAMER_CANNON.get(), (Block)ModBlocks.BUBBLE_MACHINE.get(), (Block)ModBlocks.FOAM_CANNON.get(), (Block)ModBlocks.CO2_JET.get(), (Block)ModBlocks.FIREWORK_LAUNCHER.get()};
               BlockPos blockpos1 = blockpos.offset(-4, 0, -12);

               for(BlockPos blockpos2 : BlockPos.betweenClosed(blockpos1.offset(-1, 0, -2), blockpos1.offset(9, 3, 2))) {
                  level.setBlock(blockpos2, Blocks.AIR.defaultBlockState(), 2);
               }

               for(int i = 0; i < ablock.length; ++i) {
                  level.setBlock(blockpos1.offset(i, 0, 0), (BlockState)ablock[i].defaultBlockState().setValue(PyroMachineBlock.FACING, Direction.NORTH), 3);
               }

               Block[] ablock1 = new Block[]{(Block)ModBlocks.BEAT_SENSOR.get(), (Block)ModBlocks.LASER.get(), (Block)ModBlocks.WASH_LIGHT.get(), (Block)ModBlocks.STROBE.get(), (Block)ModBlocks.LIGHT_PANEL.get(), (Block)ModBlocks.DISCO_SPOTLIGHT.get(), (Block)ModBlocks.BAR_STOOL.get()};

               for(int j = 0; j < ablock1.length; ++j) {
                  level.setBlock(blockpos1.offset(j * 2, 1, 1), ablock1[j].defaultBlockState(), 3);
               }

            });
            break;
         case 354:
            look(mc, (double)blockpos.getX() + 0.5D, (double)blockpos.getY() + 2.6D, (double)blockpos.getZ() - 16.5D, (double)blockpos.getX() + 0.5D, (double)blockpos.getY() + 0.6D, (double)(blockpos.getZ() - 12));
            break;
         case 368:
            shot(mc, "fix_maquinas");
            break;
         case 369:
            look(mc, (double)blockpos.getX() + 7.5D, (double)blockpos.getY() + 2.4D, (double)blockpos.getZ() - 14.2D, (double)blockpos.getX() + 7.5D, (double)blockpos.getY() + 1.0D, (double)(blockpos.getZ() - 11));
            break;
         case 380:
            shot(mc, "fix_foco_taburete");
            break;
         case 384:
            serverDo(mc, (level) -> {
               BlockPos blockpos1 = blockpos.offset(-5, 0, -15);

               for(BlockPos blockpos2 : BlockPos.betweenClosed(blockpos1.offset(-1, 0, -2), blockpos1.offset(10, 3, 1))) {
                  level.setBlock(blockpos2, Blocks.AIR.defaultBlockState(), 2);
               }

               BlockState blockstate = (BlockState)((VipGateBlock)ModBlocks.VIP_GATE.get()).defaultBlockState().setValue(VipGateBlock.FACING, Direction.NORTH);
               level.setBlock(blockpos1, ((VipPostBlock)ModBlocks.VIP_POST.get()).defaultBlockState(), 3);
               level.setBlock(blockpos1.east(), blockstate, 3);
               level.setBlock(blockpos1.east(2), (BlockState)blockstate.setValue(VipGateBlock.SECOND, true), 3);
               level.setBlock(blockpos1.east(3), ((VipPostBlock)ModBlocks.VIP_POST.get()).defaultBlockState(), 3);
               level.setBlock(blockpos1.east(4), ((VipPostBlock)ModBlocks.VIP_POST.get()).defaultBlockState(), 3);

               for(BlockPos blockpos3 : new BlockPos[]{blockpos1, blockpos1.east(3), blockpos1.east(4)}) {
                  level.setBlock(blockpos3, Block.updateFromNeighbourShapes(level.getBlockState(blockpos3), level, blockpos3), 3);
               }

               BlockState blockstate1 = (BlockState)((AcousticDoorBlock)ModBlocks.ACOUSTIC_DOOR.get()).defaultBlockState().setValue(DoorBlock.FACING, Direction.SOUTH);
               level.setBlock(blockpos1.east(7), blockstate1, 3);
               level.setBlock(blockpos1.east(7).above(), (BlockState)blockstate1.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), 3);
               level.setBlock(blockpos1.east(8), (BlockState)((LightPanelBlock)ModBlocks.LIGHT_PANEL.get()).defaultBlockState().setValue(LightPanelBlock.FACING, Direction.NORTH), 3);
            });
            break;
         case 386:
            look(mc, (double)blockpos.getX() - 2.5D, (double)blockpos.getY() + 1.4D, (double)blockpos.getZ() - 18.2D, (double)blockpos.getX() - 2.5D, (double)blockpos.getY() + 0.7D, (double)blockpos.getZ() - 14.5D);
            break;
         case 398:
            shot(mc, "fix_vip");
            break;
         case 400:
            look(mc, (double)blockpos.getX() - 2.5D, (double)blockpos.getY() + 4.5D, (double)blockpos.getZ() - 16.5D, (double)blockpos.getX() - 2.5D, (double)blockpos.getY() + 0.6D, (double)blockpos.getZ() - 14.6D);
            break;
         case 412:
            shot(mc, "fix_vip_arriba");
            break;
         case 413:
            look(mc, (double)blockpos.getX() + 5.5D, (double)blockpos.getY() + 1.5D, (double)blockpos.getZ() - 14.6D, (double)blockpos.getX() + 2.5D, (double)blockpos.getY() + 1.2D, (double)blockpos.getZ() - 14.6D);
            break;
         case 423:
            shot(mc, "fix_puerta");
            break;
         case 424:
            look(mc, (double)blockpos.getX() + 3.0D, (double)blockpos.getY() + 2.0D, (double)blockpos.getZ() + 2.3D, (double)blockpos.getX() + 0.5D, (double)blockpos.getY() + 0.5D, (double)blockpos.getZ() + 4.5D);
            break;
         case 436:
            shot(mc, "fix_cabina_lado");
            break;
         case 440:
            look(mc, (double)table.getBlockPos().getX() + 0.5D, (double)table.getBlockPos().getY() + 1.6D, (double)table.getBlockPos().getZ() + 2.5D, (double)table.getBlockPos().getX() + 0.5D, (double)table.getBlockPos().getY() + 0.5D, (double)table.getBlockPos().getZ() + 0.5D);
            break;
         case 446:
            mc.setScreen(new DJTableScreen(table.getBlockPos()));
            Screen screen = mc.screen;
            if (screen instanceof DJTableScreen djtablescreen) {
               djtablescreen.showLinkForTest("https://archive.org/download/ejemplo/cancion.mp3");
            }
            break;
         case 456:
            shot(mc, "fix_enlaces");
            mc.setScreen((Screen)null);
      }

   }

   private static void partySequence(Minecraft mc, DJTableBlockEntity table) {
      BlockPos blockpos = table.getBlockPos();
      BlockPos blockpos1 = blockpos.offset(-22, 0, 4);
      InteractionHand interactionhand = InteractionHand.MAIN_HAND;
      Function<ServerLevel, ServerPlayer> function = (level) -> {
         return level.getServer().getPlayerList().getPlayer(mc.player.getUUID());
      };
      switch (ticksInWorld) {
         case 95:
            mc.player.connection.sendCommand("gamerule doDaylightCycle false");
            mc.player.connection.sendCommand("time set 18000");
            break;
         case 105:
            serverDo(mc, (level) -> {
               for(BlockPos blockpos3 : BlockPos.betweenClosed(blockpos1.offset(-7, 0, -4), blockpos1.offset(7, 6, 8))) {
                  level.setBlock(blockpos3, Blocks.AIR.defaultBlockState(), 2);
               }

               for(BlockPos blockpos5 : BlockPos.betweenClosed(blockpos1.offset(-7, -1, -4), blockpos1.offset(7, -1, 8))) {
                  level.setBlock(blockpos5, ((Block)ModBlocks.DISCO_TILE.get()).defaultBlockState(), 2);
               }

               for(BlockPos blockpos6 : BlockPos.betweenClosed(blockpos1.offset(-4, 0, -3), blockpos1.offset(4, 4, -3))) {
                  level.setBlock(blockpos6, Blocks.SMOOTH_STONE.defaultBlockState(), 2);
               }

               Direction direction = Direction.SOUTH;
               level.setBlock(blockpos1, (BlockState)((BarCounterBlock)ModBlocks.BAR_COUNTER.get()).defaultBlockState().setValue(BarCounterBlock.FACING, direction), 3);
               level.setBlock(blockpos1.east(), (BlockState)((BarCounterBlock)ModBlocks.BAR_COUNTER.get()).defaultBlockState().setValue(BarCounterBlock.FACING, direction), 3);
               level.setBlock(blockpos1.west(), (BlockState)((BarCounterBlock)ModBlocks.BAR_COUNTER.get()).defaultBlockState().setValue(BarCounterBlock.FACING, direction), 3);
               level.setBlock(blockpos1.above(), (BlockState)((CocktailShakerBlock)ModBlocks.COCKTAIL_SHAKER.get()).defaultBlockState().setValue(CocktailShakerBlock.FACING, direction), 3);
               level.setBlock(blockpos1.south(2), ((BarStoolBlock)ModBlocks.BAR_STOOL.get()).defaultBlockState(), 3);
               level.setBlock(blockpos1.south(2).east(2), ((BarStoolBlock)ModBlocks.BAR_STOOL.get()).defaultBlockState(), 3);
               String[] astring = new String[]{"iiii", "WWWW", "HOLA"};

               for(int i = 0; i < astring.length; ++i) {
                  BlockPos blockpos4 = blockpos1.offset(-2 + i * 2, 3, -2);
                  level.setBlock(blockpos4, (BlockState)((NeonSignBlock)ModBlocks.NEON_SIGN.get()).defaultBlockState().setValue(LightPanelBlock.FACING, direction), 3);
                  BlockEntity blockentity1 = level.getBlockEntity(blockpos4);
                  if (blockentity1 instanceof NeonSignBlockEntity neonsignblockentity) {
                     neonsignblockentity.setText(astring[i]);
                     neonsignblockentity.setOn(true);
                     neonsignblockentity.setColor(i == 0 ? 16722120 : (i == 1 ? '\ue5ff' : 8191824));
                     neonsignblockentity.commit();
                  }
               }

               level.setBlock(blockpos1.offset(4, 0, -2), (BlockState)((SpeakerBlock)ModBlocks.SPEAKER.get()).defaultBlockState().setValue(SpeakerBlock.FACING, direction), 3);
               BlockEntity blockentity2 = level.getBlockEntity(blockpos1.offset(4, 0, -2));
               if (blockentity2 instanceof SpeakerBlockEntity speakerblockentity1) {
                  speakerblockentity1.setTable(blockpos);
               }

            });
            break;
         case 115:
            serverDo(mc, (level) -> {
               BlockEntity blockentity1 = level.getBlockEntity(blockpos1.above());
               if (blockentity1 instanceof CocktailShakerBlockEntity cocktailshakerblockentity) {
                  for(Item item : new Item[]{Items.CHORUS_FRUIT, Items.ICE, Items.SUGAR}) {
                     cocktailshakerblockentity.use((Player)function.apply(level), interactionhand, new ItemStack(item, 2));
                  }
               }

            });
            break;
         case 125:
            look(mc, (double)blockpos1.getX() + 0.5D, (double)blockpos1.getY() + 2.1D, (double)blockpos1.getZ() + 4.2D, (double)blockpos1.getX() + 0.5D, (double)blockpos1.getY() + 1.2D, (double)blockpos1.getZ() + 0.5D);
            break;
         case 150:
            shot(mc, "party_barra");
            break;
         case 152:
            look(mc, (double)blockpos1.getX() + 0.5D, (double)blockpos1.getY() + 1.9D, (double)blockpos1.getZ() + 2.2D, (double)blockpos1.getX() + 0.5D, (double)blockpos1.getY() + 1.15D, (double)blockpos1.getZ() + 0.5D);
            break;
         case 158:
            shot(mc, "party_coctelera");
            break;
         case 160:
            serverDo(mc, (level) -> {
               BlockEntity blockentity1 = level.getBlockEntity(blockpos1.above());
               if (blockentity1 instanceof CocktailShakerBlockEntity cocktailshakerblockentity) {
                  cocktailshakerblockentity.use((Player)function.apply(level), interactionhand, new ItemStack(Items.GLASS_BOTTLE));
               }

            });
            break;
         case 172:
            shot(mc, "party_agitando");
            break;
         case 195:
            DJNightclub.LOGGER.info("[fiesta] Mojito servido: {}", mc.player.getInventory().contains(new ItemStack((ItemLike)ModItems.ENDER_MOJITO.get())));
            serverDo(mc, (level) -> {
               ServerPlayer serverplayer = (ServerPlayer)function.apply(level);

               for(int i = 0; i < 3; ++i) {
                  Cocktail.SLIME_SHOT.drink(serverplayer);
               }

            });
            look(mc, (double)blockpos1.getX() + 3.5D, (double)blockpos1.getY() + 1.6D, (double)blockpos1.getZ() + 5.5D, (double)blockpos1.getX() - 2.5D, (double)blockpos1.getY() + 1.6D, (double)blockpos1.getZ() + 5.5D);
            break;
         case 200:
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            break;
         case 224:
            shot(mc, "party_baile_a");
            break;
         case 232:
            shot(mc, "party_baile_b");
            break;
         case 236:
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            serverDo(mc, (level) -> {
               ((ServerPlayer)function.apply(level)).setItemInHand(interactionhand, new ItemStack((ItemLike)ModItems.AUDIO_CABLE.get()));
            });
            look(mc, (double)blockpos1.getX() + 6.5D, (double)blockpos1.getY() + 3.5D, (double)blockpos1.getZ() + 6.5D, (double)blockpos.getX() + 0.5D, (double)blockpos.getY() + 0.5D, (double)blockpos.getZ() + 0.5D);
            break;
         case 256:
            Logger logger = DJNightclub.LOGGER;
            List list = mc.player.getActiveEffects().stream().map((e) -> {
               return BuiltInRegistries.MOB_EFFECT.getKey(e.getEffect()) + " " + e.getAmplifier();
            }).toList();
            BlockEntity blockentity = mc.level.getBlockEntity(blockpos1.offset(4, 0, -2));
            BlockPos blockpos2;
            if (blockentity instanceof SpeakerBlockEntity speakerblockentity) {
               blockpos2 = speakerblockentity.table();
            } else {
               blockpos2 = null;
            }

            logger.info("[fiesta] efectos: {} | altavoz conectado: {}", list, blockpos2);
            shot(mc, "party_cable");
            break;
         case 260:
            mc.setScreen(new ModConfigScreen((Screen)null));
            break;
         case 266:
            shot(mc, "party_ajustes_rendimiento");
            break;
         case 268:
            Screen screen1 = mc.screen;
            if (screen1 instanceof ModConfigScreen modconfigscreen1) {
               modconfigscreen1.showTabForTest("EXTRAS");
            }
            break;
         case 274:
            shot(mc, "party_ajustes_extras");
            break;
         case 276:
            Screen screen = mc.screen;
            if (screen instanceof ModConfigScreen modconfigscreen) {
               modconfigscreen.showTabForTest("AUDIO");
            }
            break;
         case 282:
            shot(mc, "party_ajustes_audio");
            break;
         case 284:
            mc.setScreen((Screen)null);
      }

   }

   private static void viewerSequence(Minecraft mc) {
      Platform platform = Services.platform();
      switch (ticksInWorld) {
         case 150:
            Map<Item, String> map = GuideScreen.itemInfoKeys();
            DJNightclub.LOGGER.info("[visor] JEI={} EMI={} | objetos con informaci\u00f3n: {} de {} | sin informaci\u00f3n: {}", new Object[]{platform.isModLoaded("jei"), platform.isModLoaded("emi"), map.size(), modItems().size(), modItems().stream().filter((i) -> {
               return !map.containsKey(i);
            }).map((i) -> {
               return BuiltInRegistries.ITEM.getKey(i).getPath();
            }).toList()});
            mc.setScreen(new InventoryScreen(mc.player));
            break;
         case 180:
            shot(mc, "visor_inventario");
            break;
         case 190:
            try {
               if (platform.isModLoaded("emi")) {
                  Class.forName("com.djnightclub.neoforge.compat.DJNightclubEmiPlugin").getMethod("showInfoForTest", ItemStack.class).invoke((Object)null, new ItemStack((ItemLike)ModItems.DJ_TABLE.get()));
               } else if (platform.isModLoaded("jei")) {
                  DJNightclub.LOGGER.info("[visor] JEI abierto: {}", DJNightclubJeiPlugin.showInfoForTest());
               }
            } catch (ReflectiveOperationException reflectiveoperationexception) {
               DJNightclub.LOGGER.warn("[visor] {}", reflectiveoperationexception.toString());
            }
            break;
         case 220:
            DJNightclub.LOGGER.info("[visor] pantalla: {}", mc.screen == null ? "-" : mc.screen.getClass().getName());
            shot(mc, "visor_informacion");
      }

   }

   private static List<Item> modItems() {
      return BuiltInRegistries.ITEM.stream().filter((i) -> {
         return "dj_nightclub".equals(BuiltInRegistries.ITEM.getKey(i).getNamespace());
      }).toList();
   }

   private static void irisSequence(Minecraft mc, DJTableBlockEntity table) {
      BlockPos blockpos = table.getBlockPos();
      String s = ShaderPacks.active() ? "con_shaders" : "sin_shaders";
      switch (ticksInWorld) {
         case 200:
         case 300:
            DJNightclub.LOGGER.info("[iris] t={} instalado={} shaders={} luz de colores={} luces recogidas={}", new Object[]{ticksInWorld, ShaderPacks.installed(), ShaderPacks.active(), ColoredLightPass.isAvailable(), ColoredLightManager.count()});
            break;
         case 210:
            look(mc, (double)blockpos.getX() + 0.5D, (double)blockpos.getY() + 1.7D, (double)blockpos.getZ() + 7.5D, (double)blockpos.getX() + 0.5D, (double)blockpos.getY() + 1.2D, (double)blockpos.getZ() + 0.5D);
            break;
         case 240:
            shot(mc, "iris_" + s + "_mesa");
            break;
         case 250:
            look(mc, (double)blockpos.getX() + 0.5D, (double)blockpos.getY() + 1.2D, (double)blockpos.getZ() + 7.5D, (double)blockpos.getX() + 0.5D, (double)blockpos.getY() + 5.5D, (double)blockpos.getZ() + 3.5D);
            break;
         case 280:
            shot(mc, "iris_" + s + "_techo");
      }

   }

   private static void guideSequence(Minecraft mc) {
      int i = ticksInWorld - 100;
      if (i == 0) {
         mc.options.hideGui = false;
         ClientScreens.openGuide();
      }

      if (i == 3) {
         Screen phase = mc.screen;
         if (phase instanceof GuideScreen) {
            GuideScreen guidescreen = (GuideScreen)phase;
            guideSpreads = guidescreen.allSpreadsForTest();
            List<String> list = guidescreen.layoutProblemsForTest();
            DJNightclub.LOGGER.info("[libro] {} pliegos; textos que no caben: {}", guideSpreads.size(), list.isEmpty() ? "ninguno" : "");

            for(String s : list) {
               DJNightclub.LOGGER.info("[libro]   {}", s);
            }
         }
      }

      if (guideSpreads != null && i >= 6) {
         int j = (i - 6) / 4;
         int k = (i - 6) % 4;
         if (j < guideSpreads.size()) {
            Object[] aobject = guideSpreads.get(j);
            if (k == 0) {
               Screen screen1 = mc.screen;
               if (screen1 instanceof GuideScreen) {
                  GuideScreen guidescreen1 = (GuideScreen)screen1;
                  guidescreen1.openForTest((String)aobject[0], (String)aobject[1], (Integer)aobject[2]);
               }
            }

            if (k == 3) {
               shot(mc, String.format("guide_%03d_%s_%s_%d", j, aobject[0], aobject[1], (Integer)aobject[2]));
            }

         }
      }
   }

   private static void roomSequence(Minecraft mc, DJTableBlockEntity table) {
      int i = 7;
      if (roomTable == null) {
         roomTable = table.getBlockPos();
      }

      BlockPos blockpos = roomTable.offset(0, 0, 4);
      TableChannel tablechannel = AudioEngine.get().getChannel(roomTable);
      switch (ticksInWorld) {
         case 150:
            serverDo(mc, (level) -> {
               int j = 0;

               for(BlockPos blockpos1 : BlockPos.betweenClosed(blockpos.offset(-i, -1, -i), blockpos.offset(i, 7, i))) {
                  if (level.getBlockState(blockpos1).is(Blocks.WHITE_CONCRETE)) {
                     level.setBlock(blockpos1, ((Block)ModBlocks.ACOUSTIC_PANEL.get()).defaultBlockState(), 2);
                     ++j;
                  }
               }

               DJNightclub.LOGGER.info("[sala] {} bloques de pared pasados a Paneles ac\u00fasticos", j);
            });
            break;
         case 200:
         case 250:
         case 300:
         case 350:
            DJNightclub.LOGGER.info("[sala] t={} jugador en {} | oclusi\u00f3n={} ganancia={} sonando={}", new Object[]{ticksInWorld, mc.player.blockPosition(), tablechannel == null ? "-" : String.format("%.2f", tablechannel.occlusion()), String.format("%.2f", ClientAudioSync.distanceGainTo(roomTable)), table.isAnyDeckPlaying()});
            break;
         case 205:
            mc.player.connection.sendCommand(String.format("tp @s %d %d %d", blockpos.getX() + i + 4, blockpos.getY(), blockpos.getZ()));
            break;
         case 255:
            serverDo(mc, (level) -> {
               level.setBlock(blockpos.offset(i, 0, 0), Blocks.AIR.defaultBlockState(), 2);
               level.setBlock(blockpos.offset(i, 1, 0), Blocks.AIR.defaultBlockState(), 2);
            });
            break;
         case 305:
            mc.player.connection.sendCommand(String.format("tp @s %d %d %d", blockpos.getX() - 3, blockpos.getY(), blockpos.getZ() + 2));
      }

   }

   private static void sableSequence(Minecraft mc, DJTableBlockEntity table) {
      switch (ticksInWorld) {
         case 150:
            sableOrigin = table.getBlockPos();
            BlockPos blockpos1 = sableOrigin.offset(-3, 0, -3);
            BlockPos blockpos2 = sableOrigin.offset(3, 3, 3);
            DJNightclub.LOGGER.info("[sable] compatibilidad activa={} mesa en {} sonando={} ganancia={}", new Object[]{SubLevels.active(), sableOrigin, table.isAnyDeckPlaying(), ClientAudioSync.distanceGainTo(sableOrigin)});
            mc.player.connection.sendCommand(String.format("sable assemble area %d %d %d %d %d %d", blockpos1.getX(), blockpos1.getY(), blockpos1.getZ(), blockpos2.getX(), blockpos2.getY(), blockpos2.getZ()));
            break;
         case 230:
         case 330:
            BlockPos blockpos = table.getBlockPos();
            Vec3 vec31 = SubLevels.toWorld(mc.level, blockpos);
            TableChannel tablechannel = AudioEngine.get().getChannel(blockpos);
            int i = 0;
            int j = 0;

            for(ColoredLightBlockEntity coloredlightblockentity : ClientTrackedBlockEntities.lights()) {
               if (!(SubLevels.toWorld(mc.level, coloredlightblockentity.getBlockPos()).distanceTo(vec31) > 12.0D)) {
                  ++j;
                  if (coloredlightblockentity.clientShip != null) {
                     ++i;
                  }
               }
            }

            AudioAnalysis audioanalysis = MusicContext.near(blockpos);
            DJNightclub.LOGGER.info("[sable] t={} mesa en {} (se ve en {}) movida={} | ganancia={} canal={} nivel={} | luces cerca={} en la nave={} | m\u00fasica para las luces={} | \u00e1rea desde la mesa: {} luces", new Object[]{ticksInWorld, blockpos, String.format("%.1f %.1f %.1f", vec31.x, vec31.y, vec31.z), !blockpos.equals(sableOrigin), ClientAudioSync.distanceGainTo(blockpos), tablechannel != null, tablechannel == null ? "-" : String.format("%.2f", tablechannel.analysis().level()), j, i, !audioanalysis.isSilent(), LightGroupService.findLights(mc.level, blockpos, 12).size()});
            break;
         case 240:
            Vec3 vec3 = SubLevels.toWorld(mc.level, table.getBlockPos());
            look(mc, vec3.x + 7.0D, vec3.y + 3.0D, vec3.z + 7.0D, vec3.x, vec3.y, vec3.z);
            break;
         case 260:
            shot(mc, "sable_nave");
      }

   }

   private static void perfSequence(Minecraft mc, DJTableBlockEntity table) {
      BlockPos blockpos = table.getBlockPos().offset(0, 0, 40);
      int i = ticksInWorld;
      if (i == 95) {
         mc.options.framerateLimit().set(260);
         mc.options.enableVsync().set(false);
         mc.getWindow().updateVsync(false);
         mc.player.connection.sendCommand("gamerule doDaylightCycle false");
         mc.player.connection.sendCommand("time set midnight");
         look(mc, (double)blockpos.getX() + 0.5D, (double)(blockpos.getY() + 6), (double)(blockpos.getZ() - 14), (double)blockpos.getX() + 0.5D, (double)(blockpos.getY() + 2), (double)(blockpos.getZ() + 4));
      }

      if (i >= 140 && i < 200) {
         perfSamples.add(mc.getFps());
      }

      if (i == 200) {
         DJNightclub.LOGGER.info("[perftest] Sin luces: {} FPS de media", perfSamples.stream().mapToInt(Integer::intValue).average().orElse(0.0D));
         perfSamples.clear();
         serverDo(mc, (level) -> {
            int j = 0;

            for(int k = -10; k < 10; ++k) {
               for(int l = 0; l < 12; ++l) {
                  BlockPos blockpos1 = blockpos.offset(k * 2, 0, l * 2);
                  level.setBlock(blockpos1.below(), Blocks.BLACK_CONCRETE.defaultBlockState(), 3);
                  boolean flag = (k + l) % 3 != 0;
                  if (flag) {
                     level.setBlock(blockpos1, ((LaserBlock)ModBlocks.LASER.get()).defaultBlockState(), 3);
                  } else {
                     level.setBlock(blockpos1, ((WashLightBlock)ModBlocks.WASH_LIGHT.get()).defaultBlockState(), 3);
                  }

                  BlockEntity blockentity = level.getBlockEntity(blockpos1);
                  if (blockentity instanceof DiscoSpotlightBlockEntity discospotlightblockentity) {
                     discospotlightblockentity.setColor(flag ? 8191824 : '\ue5ff');
                     discospotlightblockentity.setIntensity(100);
                     discospotlightblockentity.setOn(true);
                     discospotlightblockentity.setColorMode(ColorMode.MUSIC);
                     discospotlightblockentity.setMovementMode(MovementMode.MUSIC);
                     discospotlightblockentity.setPattern(MovePattern.RANDOM);
                     if (discospotlightblockentity instanceof WashLightBlockEntity wash) {
                        wash.setVariant(WashPattern.RING.ordinal());
                     }

                     discospotlightblockentity.commit();
                     ++j;
                  }
               }
            }

            DJNightclub.LOGGER.info("[perftest] {} luces colocadas", j);
         });
      }

      if (i >= 300 && i < 420) {
         perfSamples.add(mc.getFps());
      }

      if (i == 360) {
         shot(mc, "perf_240_luces");
      }

      if (i == 420) {
         DJNightclub.LOGGER.info("[perftest] Con 240 luces: {} FPS de media (m\u00edn {})", perfSamples.stream().mapToInt(Integer::intValue).average().orElse(0.0D), perfSamples.stream().mapToInt(Integer::intValue).min().orElse(0));
         perfSamples.clear();
         BeamRenderer.optimize = false;
      }

      if (i >= 460 && i < 580) {
         perfSamples.add(mc.getFps());
      }

      if (i == 520) {
         shot(mc, "perf_240_luces_sin_optimizar");
      }

      if (i == 580) {
         DJNightclub.LOGGER.info("[perftest] Con 240 luces SIN optimizar: {} FPS de media (m\u00edn {})", perfSamples.stream().mapToInt(Integer::intValue).average().orElse(0.0D), perfSamples.stream().mapToInt(Integer::intValue).min().orElse(0));
         BeamRenderer.optimize = true;
         perfSamples.clear();
         DJNightclubConfig.BEAMS.set(false);
      }

      if (i >= 600 && i < 680) {
         perfSamples.add(mc.getFps());
      }

      if (i == 680) {
         DJNightclub.LOGGER.info("[perftest] Sin haces: {} FPS", perfSamples.stream().mapToInt(Integer::intValue).average().orElse(0.0D));
         perfSamples.clear();
         DJNightclubConfig.BEAMS.set(true);
         DJNightclubConfig.RGB_LIGHTING.set(false);
      }

      if (i >= 700 && i < 780) {
         perfSamples.add(mc.getFps());
      }

      if (i == 780) {
         DJNightclub.LOGGER.info("[perftest] Sin luz de color: {} FPS", perfSamples.stream().mapToInt(Integer::intValue).average().orElse(0.0D));
         perfSamples.clear();
         DJNightclubConfig.RGB_LIGHTING.set(true);
      }

   }

   private static void pyroOn(Minecraft mc, BlockPos c, boolean on) {
      serverDo(mc, (level) -> {
         for(int i = 0; i < 6; ++i) {
            BlockEntity blockentity = level.getBlockEntity(c.offset(-5 + i * 2, 0, -2));
            if (blockentity instanceof PyroMachineBlockEntity pyromachineblockentity) {
               pyromachineblockentity.setContinuous(on);
            }
         }

      });
   }

   private static void v10Sequence(Minecraft mc, DJTableBlockEntity table) {
      BlockPos blockpos = table.getBlockPos();
      BlockPos blockpos1 = blockpos.offset(0, 0, 4);
      BlockPos blockpos2 = blockpos.east(2);
      switch (ticksInWorld) {
         case 100:
            serverDo(mc, (level) -> {
               for(int i1 = -1; i1 <= 1; ++i1) {
                  Villager villager = (Villager)EntityType.VILLAGER.create(level);
                  if (villager != null) {
                     villager.moveTo((double)blockpos1.getX() + 0.5D + (double)i1 * 1.4D, (double)blockpos1.getY(), (double)blockpos1.getZ() + 0.5D, 180.0F, 0.0F);
                     villager.setNoAi(true);
                     level.addFreshEntity(villager);
                  }
               }

               BlockState blockstate = (BlockState)((AcousticDoorBlock)ModBlocks.ACOUSTIC_DOOR.get()).defaultBlockState().setValue(DoorBlock.FACING, Direction.WEST);
               BlockPos blockpos16 = blockpos1.offset(7, 0, 2);
               level.setBlock(blockpos16, blockstate, 3);
               level.setBlock(blockpos16.above(), (BlockState)blockstate.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), 3);
               level.setBlock(blockpos2.east(), (BlockState)((PyroControllerBlock)ModBlocks.PYRO_CONTROLLER.get()).defaultBlockState().setValue(PyroControllerBlock.FACING, Direction.SOUTH), 3);
            });
            break;
         case 120:
            look(mc, (double)blockpos1.getX() + 0.5D, (double)blockpos1.getY() + 1.7D, (double)blockpos1.getZ() + 4.0D, (double)blockpos1.getX() + 0.5D, (double)blockpos1.getY() + 0.9D, (double)blockpos1.getZ() + 0.5D);
            break;
         case 140:
         case 141:
         case 142:
         case 143:
         case 144:
         case 145:
         case 146:
         case 147:
         case 148:
         case 149:
         case 150:
         case 151:
         case 152:
         case 153:
         case 154:
         case 155:
         case 156:
         case 157:
         case 158:
         case 159:
         case 160:
            float f = VillagerDance.squash(blockpos1);
            if (f > maxSquash) {
               maxSquash = f;
            }

            if (f > 0.22F && !squashShot) {
               squashShot = true;
               shot(mc, "v10_aldeanos_aplastados");
               DJNightclub.LOGGER.info("[v10test] Aldeanos aplastados {} en el golpe", String.format("%.2f", f));
            }

            if (ticksInWorld == 160) {
               DJNightclub.LOGGER.info("[v10test] Aplastamiento m\u00e1ximo en 1 s: {}", String.format("%.2f", maxSquash));
               VillagerDance.forceForTest = 0.0F;
            }
            break;
         case 163:
            shot(mc, "v10_aldeanos_normales");
            break;
         case 164:
            VillagerDance.forceForTest = 0.28F;
            break;
         case 167:
            shot(mc, "v10_aldeanos_aplastados_max");
            break;
         case 168:
            VillagerDance.forceForTest = -1.0F;
            break;
         case 170:
            look(mc, (double)blockpos.getX() + 0.5D, (double)blockpos.getY() + 1.75D, (double)blockpos.getZ() + 1.9D, (double)blockpos.getX() + 0.5D, (double)blockpos.getY() + 0.8D, (double)blockpos.getZ() + 0.5D);
            break;
         case 185:
            shot(mc, "v10_mesa_dj_cerca");
            break;
         case 190:
            look(mc, (double)blockpos1.getX() + 3.5D, (double)blockpos1.getY() + 1.6D, (double)blockpos1.getZ() + 2.5D, (double)blockpos1.getX() + 7.5D, (double)blockpos1.getY() + 1.0D, (double)blockpos1.getZ() + 2.5D);
            break;
         case 205:
            shot(mc, "v10_puerta");
            break;
         case 210:
            look(mc, (double)blockpos.getX() + 0.5D, (double)blockpos.getY() + 1.6D, (double)blockpos.getZ() + 3.0D, (double)blockpos.getX() - 2.0D, (double)blockpos.getY() + 0.5D, (double)blockpos.getZ() + 0.5D);
            break;
         case 225:
            shot(mc, "v10_luces_antiguas");
            break;
         case 230:
            ClientScreens.openLightController(blockpos2);
            break;
         case 250:
            shot(mc, "v10_mesa_luces_flecha");
            break;
         case 255:
            if (mc.screen != null) {
               for(GuiEventListener guieventlistener2 : mc.screen.children()) {
                  if (guieventlistener2 instanceof SwitchDeskTab) {
                     SwitchDeskTab switchdesktab = (SwitchDeskTab)guieventlistener2;
                     switchdesktab.onPress();
                     break;
                  }
               }
            }

            DJNightclub.LOGGER.info("[v10test] Tras la flecha: {}", mc.screen == null ? "-" : mc.screen.getClass().getSimpleName());
            break;
         case 275:
            shot(mc, "v10_mesa_piro_flecha");
            break;
         case 280:
            send("CANDADO mesa de luces", new DeskLockPacket(blockpos2, true));
            mc.setScreen(new DJTableScreen(blockpos));
            break;
         case 300:
            BlockEntity blockentity4 = mc.level.getBlockEntity(blockpos2);
            DeskLock desklock3;
            if (blockentity4 instanceof LockableDesk lockabledesk1) {
               desklock3 = lockabledesk1.lock();
            } else {
               desklock3 = null;
            }

            DeskLock desklock1 = desklock3;
            DJNightclub.LOGGER.info("[v10test] Mesa de luces bloqueada={} due\u00f1o={}", desklock1 != null && desklock1.isLocked(), desklock1 == null ? "-" : desklock1.ownerName());
            shot(mc, "v10_mesa_dj_candado");
            send("CANDADO quitar", new DeskLockPacket(blockpos2, false));
            break;
         case 320:
            BlockEntity blockentity3 = mc.level.getBlockEntity(blockpos2);
            DeskLock desklock2;
            if (blockentity3 instanceof LockableDesk lockabledesk) {
               desklock2 = lockabledesk.lock();
            } else {
               desklock2 = null;
            }

            DeskLock desklock = desklock2;
            DJNightclub.LOGGER.info("[v10test] Tras quitar el candado: bloqueada={}", desklock != null && desklock.isLocked());
            mc.setScreen(new ModConfigScreen((Screen)null));
            break;
         case 335:
            shot(mc, "v10_config_cliente");
            break;
         case 340:
            boolean flag1;
            boolean flag4;
            label489: {
               flag1 = DJNightclubConfig.REDUCE_FLASHING.get();
               Screen screen29 = mc.screen;
               if (screen29 instanceof ModConfigScreen modconfigscreen1) {
                  if (modconfigscreen1.pressForTest("lighting.reduceFlashing")) {
                     flag4 = true;
                     break label489;
                  }
               }

               flag4 = false;
            }

            boolean flag2 = flag4;
            DJNightclub.LOGGER.info("[v10test] Bot\u00f3n encontrado: {}", flag2);
            DJNightclub.LOGGER.info("[v10test] Reducir destellos: {} -> {}", flag1, DJNightclubConfig.REDUCE_FLASHING.get());
            break;
         case 350:
            shot(mc, "v10_config_destellos");
            break;
         case 355:
            DJNightclubConfig.REDUCE_FLASHING.set(false);
            DJNightclubConfig.REDUCE_FLASHING.save();
            Screen screen25 = mc.screen;
            if (screen25 instanceof ModConfigScreen modconfigscreen) {
               modconfigscreen.showTabForTest(true);
            }
            break;
         case 365:
            shot(mc, "v10_config_mundo");
            mc.setScreen(new DJTableScreen(blockpos));
            break;
         case 400:
            for(int k = 0; k < 2; ++k) {
               Optional<WaveformCache.Waveform> optional = WaveformCache.get(DJTableScreen.waveKeyForTest(table.deck(k)), (Path)null);
               DJNightclub.LOGGER.info("[v10test] Deck {}: {} BPM={}", new Object[]{k == 0 ? "A" : "B", table.deck(k).trackId(), optional.map((w) -> {
                  return String.valueOf(w.beat().bpm());
               }).orElse("a\u00fan no")});
            }

            Screen screen24 = mc.screen;
            if (screen24 instanceof DJTableScreen djtablescreen21) {
               djtablescreen21.pressSyncForTest(1);
            }
            break;
         case 420:
            Logger logger = DJNightclub.LOGGER;
            String s1 = String.format("%.4f", table.deck(1).tempo());
            Screen screen23 = mc.screen;
            String s2;
            if (screen23 instanceof DJTableScreen djtablescreen19) {
               s2 = djtablescreen19.statusForTest();
            } else {
               s2 = "-";
            }

            logger.info("[v10test] Tras SYNC en B: tempo B={} | {}", s1, s2);
            screen23 = mc.screen;
            if (screen23 instanceof DJTableScreen djtablescreen20) {
               djtablescreen20.toggleLoopForTest(0, 4);
               djtablescreen20.pressCueForTest(0, 0);
               djtablescreen20.pressPadForTest(0);
            }
            break;
         case 430:
            DeckState deckstate1 = table.deck(0);
            TableChannel tablechannel = AudioEngine.get().getChannel(blockpos);
            DJNightclub.LOGGER.info("[v10test] Bucle A={} ({} ms) cue1={} pads sonando={}", new Object[]{deckstate1.hasLoop(), deckstate1.loopEndMs() - deckstate1.loopStartMs(), deckstate1.cue(0), tablechannel != null && tablechannel.hasPads()});
            break;
         case 440:
            shot(mc, "v10_mezcla_sync_bucle");
            break;
         case 500:
            DeckState deckstate = table.deck(0);
            long l = deckstate.positionMs(mc.level.getGameTime());
            DJNightclub.LOGGER.info("[v10test] Tras 3 s dentro del bucle: posici\u00f3n {} entre {} y {} -> {}", new Object[]{l, deckstate.loopStartMs(), deckstate.loopEndMs(), l >= deckstate.loopStartMs() && l < deckstate.loopEndMs()});
            Screen screen = mc.screen;
            if (screen instanceof DJTableScreen djtablescreen25) {
               djtablescreen25.toggleLoopForTest(0, 4);
               djtablescreen25.showLibraryForTest();
               djtablescreen25.searchForTest("124");
            }
            break;
         case 515:
            DJNightclub.LOGGER.info("[v10test] Bucle quitado: {}", !table.deck(0).hasLoop());
            shot(mc, "v10_biblioteca_buscar");
            Screen screen22 = mc.screen;
            if (screen22 instanceof DJTableScreen djtablescreen18) {
               djtablescreen18.searchForTest("");
               djtablescreen18.openFolderForTest("");
            }
            break;
         case 525:
            boolean flag3;
            label434: {
               Screen screen26 = mc.screen;
               if (screen26 instanceof DJTableScreen djtablescreen22) {
                  if (djtablescreen22.clickLoadForTest("dj_nightclub_test_128bpm_48k.wav", 1)) {
                     flag3 = true;
                     break label434;
                  }
               }

               flag3 = false;
            }

            boolean flag = flag3;
            Screen screen27 = mc.screen;
            if (screen27 instanceof DJTableScreen djtablescreen23) {
               djtablescreen23.confirmForTest();
            }

            DJNightclub.LOGGER.info("[v10test] Bot\u00f3n B de la fila: {}", flag);
            break;
         case 545:
            DJNightclub.LOGGER.info("[v10test] Deck B tras el bot\u00f3n B: {}", table.deck(1).trackId());
            shot(mc, "v10_biblioteca_bpm");
            send("STOP A", DeckActionPacket.simple(blockpos, 0, DeckAction.STOP));
            send("STOP B", DeckActionPacket.simple(blockpos, 1, DeckAction.STOP));
            AutoMix.State automix$state = AutoMix.get(blockpos);
            send("Vaciar cola", QueuePacket.simple(blockpos, QueuePacket.Op.CLEAR, 0, 0));
            List<QueueEntry> list = new ArrayList<>();

            for(String s : List.of("dj_nightclub_test_124bpm.mp3", "dj_nightclub_test_120bpm.ogg", "dj_nightclub_test_128bpm_48k.wav", "dj_nightclub_test_124bpm.mp3")) {
               MusicLibrary.get().find(s).ifPresent((tr) -> {
                  list.add(ClientQueue.fromTrack(tr));
               });
            }

            QueueEntry.of(SourceType.URL, "https://example.com/musica/set-de-ejemplo.mp3", "", 185000L, "Set de ejemplo (enlace)").ifPresent(list::add);
            ClientQueue.add(blockpos, list);
            Playlists.save("Set de prueba", list);
            Playlists.save("Fiesta del viernes", list.subList(0, 2));
            automix$state.fadeSeconds = 4;
            Screen screen28 = mc.screen;
            if (screen28 instanceof DJTableScreen djtablescreen24) {
               djtablescreen24.showSessionForTest();
               djtablescreen24.toggleRecordingForTest();
            }
            break;
         case 553:
            DJNightclub.LOGGER.info("[v10test] Cola de la mesa: {}", table.queue().stream().map(QueueEntry::id).toList());
            shot(mc, "v10_sesion_cola");
            Screen screen21 = mc.screen;
            if (screen21 instanceof DJTableScreen djtablescreen17) {
               djtablescreen17.showLinkForTest("https://example.com/musica/cancion.mp3");
            }
            break;
         case 554:
            shot(mc, "v10_enlace");
            break;
         case 555:
            AutoMix.get(blockpos).enabled = true;
            Screen screen20 = mc.screen;
            if (screen20 instanceof DJTableScreen djtablescreen16) {
               djtablescreen16.showSessionForTest();
            }
            break;
         case 556:
            Screen screen19 = mc.screen;
            if (screen19 instanceof DJTableScreen djtablescreen15) {
               DJNightclub.LOGGER.info("[v10test] Playlist editada: {}", djtablescreen15.editPlaylistForTest("Set de prueba"));
            }
            break;
         case 558:
            shot(mc, "v10_playlist_editar");
            break;
         case 559:
            Screen screen18 = mc.screen;
            if (screen18 instanceof DJTableScreen djtablescreen14) {
               djtablescreen14.closePlaylistEditorForTest();
            }
            break;
         case 600:
            DJNightclub.LOGGER.info("[v10test] Automix arranc\u00f3: A={} sonando={} xf={} | {}", new Object[]{table.deck(0).trackId(), table.deck(0).isPlaying(), table.getCrossfader(), AutoMix.get(blockpos).status.getString()});
            send("SEEK A al final", new DeckActionPacket(blockpos, 0, DeckAction.SEEK, "", "", Math.max(0L, table.deck(0).durationMs() - 9000L)));
            break;
         case 640:
            shot(mc, "v10_sesion_automix");
            break;
         case 650:
         case 690:
         case 712:
         case 722:
         case 725:
         case 770:
         case 800:
         case 830:
         case 850:
         case 880:
         case 900:
            DJNightclub.LOGGER.info("[v10test] t={} A={} ({}) B={} ({}) xf={} | {}", new Object[]{ticksInWorld, table.deck(0).trackId(), table.deck(0).isPlaying(), table.deck(1).trackId(), table.deck(1).isPlaying(), String.format("%.2f", table.getCrossfader()), AutoMix.get(blockpos).status.getString()});
            break;
         case 720:
            send("SEEK A atr\u00e1s durante el fundido", new DeckActionPacket(blockpos, 0, DeckAction.SEEK, "", "", 2000L));
            break;
         case 740:
            Screen screen17 = mc.screen;
            if (screen17 instanceof DJTableScreen djtablescreen13) {
               djtablescreen13.openMixForTest();
               djtablescreen13.skipForTest(0);
               DJNightclub.LOGGER.info("[v10test] \u25b6| con automix: {}", djtablescreen13.statusForTest());
            }
            break;
         case 760:
            shot(mc, "v10_automix_cartel");
            break;
         case 805:
            Screen screen16 = mc.screen;
            if (screen16 instanceof DJTableScreen djtablescreen12) {
               djtablescreen12.skipForTest(1);
            }
            break;
         case 910:
            for(int j = 0; j < 2; ++j) {
               send("STOP", DeckActionPacket.simple(blockpos, j, DeckAction.STOP));
            }
            break;
         case 950:
         case 1000:
            DJNightclub.LOGGER.info("[v10test] t={} A={} ({}) B={} ({}) cola={} | {}", new Object[]{ticksInWorld, table.deck(0).trackId(), table.deck(0).isPlaying(), table.deck(1).trackId(), table.deck(1).isPlaying(), table.queue().size(), AutoMix.get(blockpos).status.getString()});
            break;
         case 960:
            Screen screen15 = mc.screen;
            if (screen15 instanceof DJTableScreen djtablescreen11) {
               djtablescreen11.skipForTest(0);
            }
            break;
         case 975:
            repDeck = table.deck(0).isPlaying() ? 0 : 1;
            send("REP en el deck que suena", new DeckActionPacket(blockpos, repDeck, DeckAction.SET_REPEAT, "", "", 1L));
            break;
         case 977:
            DJNightclub.LOGGER.info("[v10test] REP+automix: deck={} rep={} pista={} | {}", new Object[]{repDeck, table.deck(repDeck).repeat(), table.deck(repDeck).trackId(), AutoMix.get(blockpos).status.getString()});
            send("SEEK casi al final con REP", new DeckActionPacket(blockpos, repDeck, DeckAction.SEEK, "", "", Math.max(0L, table.deck(repDeck).durationMs() - 800L)));
            break;
         case 1007:
            DJNightclub.LOGGER.info("[v10test] REP+automix tras el final: rep={} pista={} sonando={} pos={} ms otro={} ({}) | {}", new Object[]{table.deck(repDeck).repeat(), table.deck(repDeck).trackId(), table.deck(repDeck).isPlaying(), table.deck(repDeck).positionMs(mc.level.getGameTime()), table.deck(1 - repDeck).trackId(), table.deck(1 - repDeck).isPlaying(), AutoMix.get(blockpos).status.getString()});
            send("REP fuera", new DeckActionPacket(blockpos, repDeck, DeckAction.SET_REPEAT, "", "", 0L));
            break;
         case 1010:
            send("SEEK A casi al final", new DeckActionPacket(blockpos, 0, DeckAction.SEEK, "", "", Math.max(0L, table.deck(0).durationMs() - 2000L)));
            break;
         case 1070:
            logVolume(blockpos, table, "tras acabar la cola");
            AutoMix.get(blockpos).enabled = false;
            Screen screen14 = mc.screen;
            if (screen14 instanceof DJTableScreen djtablescreen10) {
               djtablescreen10.showLibraryForTest();
               djtablescreen10.clickLoadForTest("dj_nightclub_test_124bpm.mp3", 0);
            }
            break;
         case 1085:
            Screen screen13 = mc.screen;
            if (screen13 instanceof DJTableScreen djtablescreen9) {
               djtablescreen9.playPauseForTest(0);
            }
            break;
         case 1100:
            shot(mc, "v10_biblioteca_sonando");
            DJNightclubConfig.SCREEN_SHAKE_DB.set(-35);
            break;
         case 1105:
            logVolume(blockpos, table, "misma canci\u00f3n otra vez en A con \u25b6");
            break;
         case 1108:
            Screen screen12 = mc.screen;
            if (screen12 instanceof DJTableScreen djtablescreen8) {
               djtablescreen8.clickLoadForTest("dj_nightclub_test_120bpm.ogg", 1);
            }
            break;
         case 1111:
            shot(mc, "v10_confirmar_cambio");
            break;
         case 1113:
            Screen screen11 = mc.screen;
            if (screen11 instanceof DJTableScreen djtablescreen7) {
               DJNightclub.LOGGER.info("[v10test] Pregunta al cambiar lo que suena: {}", djtablescreen7.confirmForTest());
            }
            break;
         case 1118:
            Screen screen10 = mc.screen;
            if (screen10 instanceof DJTableScreen djtablescreen6) {
               djtablescreen6.showMixForTest();
               djtablescreen6.fadeForTest();
               DJNightclub.LOGGER.info("[v10test] FADE: {}", djtablescreen6.statusForTest());
            }
            break;
         case 1120:
         case 1121:
         case 1122:
         case 1123:
         case 1124:
         case 1125:
         case 1126:
         case 1127:
         case 1128:
         case 1129:
         case 1130:
         case 1131:
         case 1132:
            float[] afloat = ScreenShake.offset();
            DJNightclub.LOGGER.info("[v10test] Golpe t={} golpes={} cabeceo={}\u00b0", new Object[]{ticksInWorld, MusicContext.near(mc.player.blockPosition()).beatCount(), String.format("%.4f", afloat[1])});
            break;
         case 1150:
            logVolume(blockpos, table, "FADE a medias");
            shot(mc, "v10_fade");
            break;
         case 1152:
            if (mc.screen != null) {
               for(GuiEventListener guieventlistener1 : mc.screen.children()) {
                  if (guieventlistener1 instanceof Dropdown) {
                     Dropdown dropdown1 = (Dropdown)guieventlistener1;
                     dropdown1.onClick(0.0D, 0.0D);
                     break;
                  }
               }
            }
            break;
         case 1156:
            shot(mc, "v10_fx_desplegable");
            Dropdown.close();
            break;
         case 1158:
            MidiController.learn(MidiAction.HOTCUE_2, 0);
            MidiDevices.inject(new MidiMapping.Message(true, 0, 36, 127, false));
            break;
         case 1160:
            MidiMapping.Binding midimapping$binding = MidiController.mapping().find(MidiAction.HOTCUE_2, 0);
            DJNightclub.LOGGER.info("[v13test] MIDI aprendido: punto 2 de A = {}", midimapping$binding == null ? "nada" : midimapping$binding.describe());
            MidiDevices.inject(new MidiMapping.Message(true, 0, 36, 127, false));
            MidiDevices.inject(new MidiMapping.Message(true, 0, 36, 0, true));
            break;
         case 1166:
            DJNightclub.LOGGER.info("[v13test] MIDI nota 36 \u2192 punto 2 de A en {} ms", table.deck(0).cue(1));
            MidiController.learn(MidiAction.HIGH, 0);
            MidiDevices.inject(new MidiMapping.Message(false, 0, 21, 64, false));
            break;
         case 1168:
            MidiDevices.inject(new MidiMapping.Message(false, 0, 21, 0, false));
            break;
         case 1169:
         case 1170:
         case 1171:
         case 1174:
            Logger logger1;
            Object[] aobject;
            Object object;
            label445: {
               logger1 = DJNightclub.LOGGER;
               aobject = new Object[]{table.deck(0).channel().high(), null, null, null, null};
               if (mc.getSingleplayerServer() != null) {
                  BlockEntity blockentity1 = mc.getSingleplayerServer().overworld().getBlockEntity(table.getBlockPos());
                  if (blockentity1 instanceof DJTableBlockEntity) {
                     DJTableBlockEntity djtableblockentity = (DJTableBlockEntity)blockentity1;
                     object = djtableblockentity.deck(0).channel().high();
                     break label445;
                  }
               }

               object = -1;
            }

            aobject[1] = object;
            aobject[2] = ticksInWorld;
            aobject[3] = mc.screen == null ? "ninguna" : mc.screen.getClass().getSimpleName();
            aobject[4] = MidiController.mapping().find(MidiAction.HIGH, 0);
            logger1.info("[v13test] MIDI CC 21 = 0 \u2192 agudos de A = {} servidor={} (t={}, pantalla={}, asignado={})", aobject);
            break;
         case 1176:
            Screen screen9 = mc.screen;
            if (screen9 instanceof DJTableScreen djtablescreen5) {
               mc.setScreen(new MidiScreen(djtablescreen5));
            }
            break;
         case 1182:
            shot(mc, "v13_midi");
            break;
         case 1184:
            Screen screen8 = mc.screen;
            if (screen8 instanceof MidiScreen midiscreen) {
               midiscreen.onClose();
            }
            break;
         case 1186:
            MidiDevices.inject(new MidiMapping.Message(false, 0, 21, 64, false));
            break;
         case 1215:
            logVolume(blockpos, table, "FADE terminado");
            DJNightclubConfig.SCREEN_SHAKE_DB.set(-14);
            break;
         case 1220:
            Screen screen7 = mc.screen;
            if (screen7 instanceof DJTableScreen djtablescreen4) {
               djtablescreen4.showLibraryForTest();
               djtablescreen4.openPickerForTest("dj_nightclub_test_128bpm_48k.wav");
            }
            break;
         case 1225:
            shot(mc, "v10_playlist_popup");
            break;
         case 1230:
            Screen screen6 = mc.screen;
            if (screen6 instanceof DJTableScreen djtablescreen3) {
               DJNightclub.LOGGER.info("[v10test] A\u00f1adida a playlist: ahora {} canciones \u00b7 {}", djtablescreen3.pickFirstPlaylistForTest(), djtablescreen3.statusForTest());
            }
            break;
         case 1235:
            send("Cola aleatoria", new QueuePacket(blockpos, QueuePacket.Op.SET_MODE, 0, QueueMode.SHUFFLE.ordinal(), false, List.of()));
            Screen screen5 = mc.screen;
            if (screen5 instanceof DJTableScreen djtablescreen2) {
               djtablescreen2.showSessionForTest();
            }
            break;
         case 1245:
            DJNightclub.LOGGER.info("[v10test] Cola: modo={} actual={} siguiente={} sonadas={}", new Object[]{table.queueMode(), table.queueCurrent(), table.queueNextIndex(), IntStream.range(0, table.queue().size()).filter(table::queuePlayed).boxed().toList()});
            shot(mc, "v10_cola_modos");
            break;
         case 1246:
            Screen screen4 = mc.screen;
            if (screen4 instanceof DJTableScreen djtablescreen1) {
               DJNightclub.LOGGER.info("[v10test] Reemplazar cola: {}", djtablescreen1.replaceQueueForTest("Fiesta del viernes"));
            }
            break;
         case 1250:
            Screen screen3 = mc.screen;
            if (screen3 instanceof DJTableScreen djtablescreen) {
               djtablescreen.toggleRecordingForTest();
            }

            Path path = SessionRecorder.directory();

            try (Stream<Path> stream = Files.list(path)) {
               Optional<Path> optional1 = stream.max(Comparator.comparingLong((p) -> {
                  return p.toFile().lastModified();
               }));
               if (optional1.isPresent()) {
                  long i = Files.size(optional1.get());
                  DJNightclub.LOGGER.info("[v10test] Grabaci\u00f3n {}: {} bytes = {} s de audio", new Object[]{optional1.get().getFileName(), i, (i - 44L) / 4L / 44100L});
               }
            } catch (IOException ioexception) {
               DJNightclub.LOGGER.warn("[v10test] {}", ioexception.toString());
            }

            AutoMix.get(blockpos).enabled = false;
            mc.setScreen((Screen)null);
            break;
         case 1258:
            DJNightclub.LOGGER.info("[v10test] Cola tras reemplazar: {} canciones", table.queue().size());
            break;
         case 1260:
            BlockPos blockpos9 = lightTestBase(mc);
            mc.player.connection.sendCommand(String.format("setblock %d %d %d dj_nightclub:led_screen", blockpos9.getX(), blockpos9.getY(), blockpos9.getZ()));
            mc.player.connection.sendCommand(String.format("setblock %d %d %d dj_nightclub:floor_pad", blockpos9.getX() + 2, blockpos9.getY(), blockpos9.getZ()));
            mc.player.connection.sendCommand(String.format("setblock %d %d %d dj_nightclub:wash_light", blockpos9.getX() + 4, blockpos9.getY(), blockpos9.getZ()));
            mc.player.connection.sendCommand(String.format("setblock %d %d %d dj_nightclub:neon_sign", blockpos9.getX() + 6, blockpos9.getY(), blockpos9.getZ()));
            mc.player.connection.sendCommand(String.format("setblock %d %d %d dj_nightclub:light_controller", blockpos9.getX() + 8, blockpos9.getY(), blockpos9.getZ()));
            break;
         case 1268:
            openLightScreen(mc, lightTestBase(mc));
            break;
         case 1274:
            shot(mc, "v10_luz_pantalla");
            break;
         case 1276:
            openLightScreen(mc, lightTestBase(mc).east(2));
            break;
         case 1282:
            shot(mc, "v10_luz_suelo");
            break;
         case 1284:
            openLightScreen(mc, lightTestBase(mc).east(4));
            if (mc.screen != null) {
               for(GuiEventListener guieventlistener : mc.screen.children()) {
                  if (guieventlistener instanceof Dropdown) {
                     Dropdown dropdown = (Dropdown)guieventlistener;
                     dropdown.onClick(0.0D, 0.0D);
                     break;
                  }
               }
            }
            break;
         case 1290:
            shot(mc, "v10_luz_desplegable");
            break;
         case 1292:
            Dropdown.close();
            BlockPos blockpos8 = lightTestBase(mc).east(8);
            BlockEntity blockentity2 = mc.level.getBlockEntity(blockpos8);
            if (blockentity2 instanceof LightControllerBlockEntity lightcontrollerblockentity) {
               LightControllerScreen lightcontrollerscreen2 = new LightControllerScreen(blockpos8, lightcontrollerblockentity);
               mc.setScreen(lightcontrollerscreen2);
               lightcontrollerscreen2.selectTabForTest(LightType.NEON);
               lightcontrollerscreen2.selectLightForTest(lightTestBase(mc).east(6));
            }
            break;
         case 1298:
            shot(mc, "v10_mesa_neon");
            BlockPos blockpos7 = lightTestBase(mc);
            DJNightclub.LOGGER.info("[v10test] Mesa de luces de las luces de prueba: pantalla={} pad={} ne\u00f3n={} (mesa en {})", new Object[]{MusicContext.deskFor(blockpos7).orElse(null), MusicContext.deskFor(blockpos7.east(2)).orElse(null), MusicContext.deskFor(blockpos7.east(6)).orElse(null), blockpos7.east(8)});
            break;
         case 1299:
            Screen screen2 = mc.screen;
            if (screen2 instanceof LightControllerScreen lightcontrollerscreen1) {
               lightcontrollerscreen1.selectTabForTest((LightType)null);
            }
            break;
         case 1300:
            shot(mc, "v13_luces_general");
            break;
         case 1301:
            Screen screen1 = mc.screen;
            if (screen1 instanceof LightControllerScreen lightcontrollerscreen) {
               lightcontrollerscreen.openShowForTest();
               BlockPos blockpos10 = lightTestBase(mc).east(8);
               send("SHOW: Rave aqu\u00ed", new ShowPacket(blockpos10, ShowPacket.Op.ADD, LightShow.Kind.SCENE.ordinal(), AmbientMode.RAVE.ordinal(), -1, 0));
            }
            break;
         case 1302:
            BlockPos blockpos6 = mc.player.blockPosition().above(40);
            mc.player.connection.sendCommand(String.format("fill %d %d %d %d %d %d minecraft:glass", blockpos6.getX() - 2, blockpos6.getY() - 1, blockpos6.getZ() - 2, blockpos6.getX() + 2, blockpos6.getY() - 1, blockpos6.getZ() + 5));
            mc.player.connection.sendCommand(String.format("tp @s %d %d %d 0 0", blockpos6.getX(), blockpos6.getY(), blockpos6.getZ()));
            mc.player.connection.sendCommand(String.format("fill %d %d %d %d %d %d dj_nightclub:video_screen[facing=north]", blockpos6.getX() - 1, blockpos6.getY(), blockpos6.getZ() + 4, blockpos6.getX() + 1, blockpos6.getY() + 1, blockpos6.getZ() + 4));
            mc.player.connection.sendCommand("time set midnight");
            screenBase = new BlockPos(blockpos6.getX() - 1, blockpos6.getY(), blockpos6.getZ() + 4);
            break;
         case 1303:
            shot(mc, "v13_show");
            break;
         case 1304:
            mc.setScreen((Screen)null);
            break;
         case 1306:
            mc.gui.getChat().clearMessages(false);
            break;
         case 1308:
            screenContent(ScreenContent.Mode.IMAGES, "prueba.png", -1);
            break;
         case 1316:
            shot(mc, "v12_pantalla_imagen");
            break;
         case 1318:
            screenContent(ScreenContent.Mode.IMAGES, "prueba.gif", -1);
            break;
         case 1326:
            shot(mc, "v12_pantalla_gif");
            break;
         case 1328:
            screenContent(ScreenContent.Mode.TEXT, "", -1);
            break;
         case 1334:
            shot(mc, "v12_pantalla_texto");
            break;
         case 1336:
            screenContent(ScreenContent.Mode.COUNTDOWN, "", 95);
            break;
         case 1342:
            shot(mc, "v12_pantalla_cuenta");
            break;
         case 1344:
            screenContent(ScreenContent.Mode.NOW_PLAYING, "", -1);
            break;
         case 1350:
            shot(mc, "v12_pantalla_suena");
            break;
         case 1352:
            screenContent(ScreenContent.Mode.IMAGES, "prueba.png", -1);
            break;
         case 1355:
            if (screenBase != null) {
               ClientScreens.openVideoScreen(screenBase);
            }
            break;
         case 1358:
            shot(mc, "v12_pantalla_menu");
            break;
         case 1360:
            mc.setScreen((Screen)null);
            break;
         case 1362:
            screenContent(ScreenContent.Mode.VIDEO, "", -1);
            break;
         case 1368:
            shot(mc, "v12_pantalla_video");
            break;
         case 1370:
            if (screenBase != null) {
               ClientScreens.openVideoScreen(screenBase);
            }
            break;
         case 1374:
            shot(mc, "v12_pantalla_video_menu");
            break;
         case 1376:
            mc.setScreen((Screen)null);
            break;
         case 1378:
            screenContent(ScreenContent.Mode.IMAGES, "prueba.png", -1);
            break;
         case 1384:
            if (screenBase != null) {
               BlockPos blockpos5 = screenBase;
               mc.player.connection.sendCommand(String.format("setblock %d %d %d air", blockpos5.getX(), blockpos5.getY(), blockpos5.getZ()));
            }
            break;
         case 1386:
            shot(mc, "v12_pantalla_partida");
            break;
         case 1388:
            if (screenBase != null) {
               BlockPos blockpos4 = screenBase;
               mc.player.connection.sendCommand(String.format("setblock %d %d %d dj_nightclub:video_screen[facing=north]", blockpos4.getX(), blockpos4.getY(), blockpos4.getZ()));
            }
            break;
         case 1390:
            screenContent(ScreenContent.Mode.COUNTDOWN, "", 95);
            break;
         case 1392:
            if (screenBase != null) {
               ClientScreens.openVideoScreen(screenBase);
            }
            break;
         case 1396:
            shot(mc, "v13_cuenta_menu");
            break;
         case 1398:
            mc.setScreen((Screen)null);
            break;
         case 1400:
            screenContent(ScreenContent.Mode.NOW_PLAYING, "", -1);
            break;
         case 1402:
            if (screenBase != null) {
               ClientScreens.openVideoScreen(screenBase);
            }
            break;
         case 1406:
            shot(mc, "v13_suena_menu");
            break;
         case 1408:
            mc.setScreen(new ModConfigScreen((Screen)null));
            break;
         case 1412:
            shot(mc, "v13_ajustes_midi");
            break;
         case 1414:
            mc.setScreen((Screen)null);
            break;
         case 1480:
            mc.player.connection.sendCommand("time set midnight");
            IntegratedServer integratedserver4 = mc.getSingleplayerServer();
            if (integratedserver4 != null) {
               Direction direction4 = mc.player.getDirection();
               BlockPos blockpos15 = mc.player.blockPosition();
               integratedserver4.execute(() -> {
                  ledWall(integratedserver4.overworld(), blockpos15, direction4, ScreenMode.RAIN);
               });
            }
            break;
         case 1500:
            shot(mc, "v12_led_juntas_lluvia");
            break;
         case 1502:
            IntegratedServer integratedserver3 = mc.getSingleplayerServer();
            if (integratedserver3 != null) {
               Direction direction3 = mc.player.getDirection();
               BlockPos blockpos14 = mc.player.blockPosition();
               integratedserver3.execute(() -> {
                  ledWall(integratedserver3.overworld(), blockpos14, direction3, ScreenMode.RAINBOW);
               });
            }
            break;
         case 1510:
            shot(mc, "v12_led_juntas_arcoiris");
            break;
         case 1512:
            IntegratedServer integratedserver2 = mc.getSingleplayerServer();
            if (integratedserver2 != null) {
               Direction direction2 = mc.player.getDirection();
               BlockPos blockpos13 = mc.player.blockPosition();
               integratedserver2.execute(() -> {
                  ledWall(integratedserver2.overworld(), blockpos13, direction2, ScreenMode.RINGS);
               });
            }
            break;
         case 1520:
            shot(mc, "v12_led_juntas_circulos");
            break;
         case 1522:
            IntegratedServer integratedserver1 = mc.getSingleplayerServer();
            if (integratedserver1 != null) {
               Direction direction1 = mc.player.getDirection();
               BlockPos blockpos12 = mc.player.blockPosition();
               integratedserver1.execute(() -> {
                  ledWall(integratedserver1.overworld(), blockpos12, direction1, ScreenMode.SPECTRUM);
               });
            }
            break;
         case 1530:
            shot(mc, "v12_led_juntas_ecualizador");
            break;
         case 1532:
            IntegratedServer integratedserver = mc.getSingleplayerServer();
            if (integratedserver != null) {
               Direction direction = mc.player.getDirection();
               BlockPos blockpos11 = mc.player.blockPosition();
               integratedserver.execute(() -> {
                  ServerLevel serverlevel = integratedserver.overworld();
                  ledWall(serverlevel, blockpos11, direction, ScreenMode.RAINBOW);

                  for(int i1 = 1; i1 <= 2; ++i1) {
                     BlockPos blockpos16 = blockpos11.relative(direction, 4).relative(direction.getClockWise(), 1).above(i1 + 3);
                     BlockEntity blockentity5 = serverlevel.getBlockEntity(blockpos16);
                     if (blockentity5 instanceof LedScreenBlockEntity ledscreenblockentity1) {
                        ledscreenblockentity1.setGroup(1);
                        ledscreenblockentity1.commit();
                     }
                  }

               });
            }
            break;
         case 1545:
            shot(mc, "v12_led_grupo_b");
            break;
         case 1547:
            BlockPos blockpos3 = mc.player.blockPosition().relative(mc.player.getDirection(), 4).above(4);
            BlockEntity me = mc.level.getBlockEntity(blockpos3);
            if (me instanceof LedScreenBlockEntity ledscreenblockentity) {
               mc.setScreen(new LightConfigScreen(blockpos3, ledscreenblockentity));
            }
            break;
         case 1552:
            shot(mc, "v12_led_menu_grupo");
            break;
         case 1554:
            mc.setScreen((Screen)null);
            break;
         case 1556:
            screenContent(ScreenContent.Mode.IMAGES, "croma.png", -1);
            break;
         case 1566:
            shot(mc, "v12_pantalla_croma");
      }

   }

   private static void ledWall(ServerLevel level, BlockPos me, Direction dir, ScreenMode mode) {
      BlockState blockstate = (BlockState)((LedScreenBlock)ModBlocks.LED_SCREEN.get()).defaultBlockState().setValue(LightPanelBlock.FACING, dir.getOpposite());
      Direction direction = dir.getClockWise();

      for(int i = -1; i <= 1; ++i) {
         for(int j = 1; j <= 2; ++j) {
            BlockPos blockpos = me.relative(dir, 4).relative(direction, i).above(j + 3);
            if (!(level.getBlockState(blockpos).getBlock() instanceof LedScreenBlock)) {
               level.setBlock(blockpos, blockstate, 3);
            }

            BlockEntity blockentity = level.getBlockEntity(blockpos);
            if (blockentity instanceof LedScreenBlockEntity ledscreenblockentity) {
               ledscreenblockentity.setVariant(mode.ordinal());
               ledscreenblockentity.setOn(true);
               ledscreenblockentity.commit();
            }
         }
      }

   }

   private static void screenContent(ScreenContent.Mode mode, String image, int countdown) {
      if (screenBase != null) {
         ScreenContent screencontent = ScreenContent.DEFAULT;
         List<ScreenContent.Image> list = image.isEmpty() ? List.of() : ScreenContent.Image.of(false, image, "").map(List::of).orElse(List.of());
         ScreenContent screencontent1 = screencontent.edit().on(true).mode(mode).images(list).brightness(100).text("DJ NIGHTCLUB \u00b7 \u00a1QUE EMPIECE LA FIESTA!").textColor(16722120).textSpeed(4).countdownLabel(mode == ScreenContent.Mode.COUNTDOWN ? "DROP" : "").video(mode == ScreenContent.Mode.VIDEO ? ScreenContent.Image.of(true, "https://example.com/fiesta.mp4", "").orElse((ScreenContent.Image)null) : null).chroma(image.equals("croma.png") ? 1 : 0).chromaColor(16720072).build();
         BlockPos blockpos = Minecraft.getInstance().level != null && !(Minecraft.getInstance().level.getBlockEntity(screenBase) instanceof VideoScreenBlockEntity) ? screenBase.above() : screenBase;
         ModNetwork.sendToServer(new VideoScreenPacket(blockpos, screencontent1.save(), countdown, true));
         DJNightclub.LOGGER.info("[v12test] Pantalla: {}", mode);
      }
   }

   private static BlockPos lightTestBase(Minecraft mc) {
      if (lightBase == null) {
         lightBase = mc.player.blockPosition().above(5).north(2);
      }

      return lightBase;
   }

   private static void openLightScreen(Minecraft mc, BlockPos p) {
      BlockEntity blockentity = mc.level.getBlockEntity(p);
      if (blockentity instanceof ColoredLightBlockEntity coloredlightblockentity) {
         mc.setScreen(new LightConfigScreen(p, coloredlightblockentity));
      } else {
         DJNightclub.LOGGER.warn("[v10test] No hay luz en {}", p);
      }

   }

   private static void logVolume(BlockPos t, DJTableBlockEntity table, String when) {
      TableChannel tablechannel = AudioEngine.get().getChannel(t);
      DJNightclub.LOGGER.info("[v10test] Volumen ({}): xf={} A={} {} vol={} pico={} | B={} {} vol={} pico={} | automix={}", new Object[]{when, String.format("%.2f", table.getCrossfader()), table.deck(0).trackId(), table.deck(0).isPlaying(), table.deck(0).volume(), tablechannel == null ? -1.0F : tablechannel.status(0).peak(), table.deck(1).trackId(), table.deck(1).isPlaying(), table.deck(1).volume(), tablechannel == null ? -1.0F : tablechannel.status(1).peak(), AutoMix.get(t).status.getString()});
      float[] afloat = ScreenShake.offset();
      DJNightclub.LOGGER.info("[v10test] Salida: {} dB \u00b7 temblor {}\u00b0 / {}\u00b0", new Object[]{String.format("%.1f", AudioEngine.get().outputDb()), String.format("%.4f", afloat[0]), String.format("%.4f", afloat[1])});
   }

   private static void librarySequence(Minecraft mc, DJTableBlockEntity table) {
      DJTableScreen djtablescreen = mc.screen instanceof DJTableScreen d ? d : null;
      Path path = MusicLibrary.get().directory();
      switch (ticksInWorld) {
         case 120:
            mc.setScreen(new DJTableScreen(table.getBlockPos()));
            Screen screen = mc.screen;
            if (screen instanceof DJTableScreen djtablescreen2) {
               djtablescreen2.showLibraryForTest();
            }
            break;
         case 140:
            shot(mc, "lib_01_raiz");
            break;
         case 150:
            if (djtablescreen != null) {
               djtablescreen.createFolderForTest("Prueba carpetas");
            }
            break;
         case 170:
            DJNightclub.LOGGER.info("[librarytest] Carpeta creada: {} | estado: {}", Files.isDirectory(path.resolve("Prueba carpetas")), djtablescreen == null ? "-" : djtablescreen.statusForTest());
            if (djtablescreen != null) {
               djtablescreen.openFolderForTest("");
            }
            break;
         case 180:
            boolean flag = djtablescreen != null && djtablescreen.dragRowForTest("dj_nightclub_test_128bpm_48k.wav", "Prueba carpetas", false);
            DJNightclub.LOGGER.info("[librarytest] Arrastrando {} sobre la carpeta: {}", "dj_nightclub_test_128bpm_48k.wav", flag);
            break;
         case 185:
            shot(mc, "lib_02_arrastre");
            break;
         case 190:
            if (djtablescreen != null) {
               djtablescreen.releaseAtRowForTest("Prueba carpetas");
            }
            break;
         case 210:
            DJNightclub.LOGGER.info("[librarytest] Tras soltar: en la carpeta={} en la ra\u00edz={} | estado: {}", new Object[]{Files.isRegularFile(path.resolve("Prueba carpetas").resolve("dj_nightclub_test_128bpm_48k.wav")), Files.exists(path.resolve("dj_nightclub_test_128bpm_48k.wav")), djtablescreen == null ? "-" : djtablescreen.statusForTest()});
            if (djtablescreen != null) {
               djtablescreen.typeRenameForTest("Prueba carpetas/dj_nightclub_test_128bpm_48k.wav", "Mi tema renombrado");
            }
            break;
         case 225:
            shot(mc, "lib_03_renombrar");
            break;
         case 230:
            if (djtablescreen != null) {
               djtablescreen.confirmPromptForTest();
            }
            break;
         case 250:
            DJNightclub.LOGGER.info("[librarytest] Renombrado: {} | estado: {}", Files.isRegularFile(path.resolve("Prueba carpetas").resolve("Mi tema renombrado.wav")), djtablescreen == null ? "-" : djtablescreen.statusForTest());
            if (djtablescreen != null) {
               djtablescreen.typeRenameForTest(table.deck(0).trackId(), "no deberia");
            }

            DJNightclub.LOGGER.info("[librarytest] Renombrar lo del deck A ({}): {}", table.deck(0).trackId(), djtablescreen == null ? "-" : djtablescreen.statusForTest());
            if (djtablescreen != null) {
               djtablescreen.openFolderForTest("Prueba carpetas");
            }
            break;
         case 260:
            if (djtablescreen != null) {
               djtablescreen.openFolderForTest("Prueba carpetas");
            }

            shot(mc, "lib_04_dentro_carpeta");
            break;
         case 270:
            if (djtablescreen != null) {
               djtablescreen.openFolderForTest("Prueba carpetas");
            }

            DJNightclub.LOGGER.info("[librarytest] Arrastrar a \u00ab..\u00bb: {}", djtablescreen != null && djtablescreen.dragRowForTest("Prueba carpetas/Mi tema renombrado.wav", "..", true));
            break;
         case 290:
            if (djtablescreen != null) {
               djtablescreen.openFolderForTest("");
            }

            if (djtablescreen != null) {
               djtablescreen.typeRenameForTest("Mi tema renombrado.wav", "dj_nightclub_test_128bpm_48k.wav".replace(".wav", ""));
            }

            if (djtablescreen != null) {
               djtablescreen.confirmPromptForTest();
            }
            break;
         case 310:
            if (djtablescreen != null) {
               djtablescreen.deleteForTest("Prueba carpetas");
            }

            DJNightclub.LOGGER.info("[librarytest] Borrar carpeta vac\u00eda, \u00bfpregunta?: {}", !(mc.screen instanceof DJTableScreen));
            break;
         case 315:
         case 320:
         case 325:
            DJNightclub.LOGGER.info("[v10test] t={} veh\u00edculo={} pos={}", new Object[]{ticksInWorld, mc.player.getVehicle(), mc.player.position()});
            break;
         case 330:
            DJNightclub.LOGGER.info("[librarytest] Limpieza: {} de vuelta en la ra\u00edz={} carpeta borrada={} | estado: {}", new Object[]{"dj_nightclub_test_128bpm_48k.wav", Files.isRegularFile(path.resolve("dj_nightclub_test_128bpm_48k.wav")), !Files.exists(path.resolve("Prueba carpetas")), djtablescreen == null ? "-" : djtablescreen.statusForTest()});

            try {
               Files.createDirectories(path.resolve("Borrar/Sub"));
               Files.copy(path.resolve("dj_nightclub_test_mono_22k_8bit.wav"), path.resolve("Borrar/Sub/copia.wav"));
            } catch (IOException ioexception) {
               DJNightclub.LOGGER.warn("[librarytest] {}", ioexception.toString());
            }

            MusicLibrary.get().refresh();
            break;
         case 350:
            if (djtablescreen != null) {
               djtablescreen.openFolderForTest("");
            }

            confirmTarget = djtablescreen;
            if (djtablescreen != null) {
               djtablescreen.deleteForTest("Borrar");
            }

            DJNightclub.LOGGER.info("[librarytest] Borrar carpeta con contenido, \u00bfpregunta?: {}", mc.screen instanceof ConfirmScreen);
            break;
         case 365:
            shot(mc, "lib_05_confirmar_borrado");
      }

      if (ticksInWorld == 380 && confirmTarget != null) {
         boolean flag1 = confirmTarget.confirmDeleteForTest();
         DJNightclub.LOGGER.info("[librarytest] Confirmado: {}", flag1);
      }

      if (ticksInWorld == 400) {
         DJNightclub.LOGGER.info("[librarytest] Tras confirmar: carpeta borrada={} | original intacto={}", !Files.exists(path.resolve("Borrar")), Files.isRegularFile(path.resolve("dj_nightclub_test_mono_22k_8bit.wav")));
      }

   }

   private static void screenshotSequence(Minecraft mc, DJTableBlockEntity table) {
      BlockPos blockpos = table.getBlockPos().east(2);
      BlockPos blockpos1 = table.getBlockPos().west(3);
      switch (ticksInWorld) {
         case 240:
            shot(mc, "01_sala");
            break;
         case 260:
            mc.setScreen(new DJTableScreen(table.getBlockPos()));
            break;
         case 300:
            shot(mc, "02_mesa_dj_mezclador");
            break;
         case 320:
            ClientScreens.openLightController(blockpos);
            break;
         case 350:
            shot(mc, "03_mesa_luces_general");
            break;
         case 360:
            Screen screen1 = mc.screen;
            if (screen1 instanceof LightControllerScreen lightcontrollerscreen1) {
               lightcontrollerscreen1.selectTabForTest(LightType.LASER);
            }
            break;
         case 385:
            shot(mc, "04_mesa_luces_laseres");
            break;
         case 390:
            Screen screen = mc.screen;
            if (screen instanceof LightControllerScreen lightcontrollerscreen) {
               lightcontrollerscreen.selectTabForTest(LightType.FLOOR_PAD);
            }
            break;
         case 410:
            shot(mc, "05_mesa_luces_pads");
            break;
         case 415:
            ClientScreens.openPyroController(blockpos1);
            break;
         case 440:
            shot(mc, "06_mesa_pirotecnia");
            break;
         case 450:
            mc.setScreen((Screen)null);
            mc.player.getInventory().selected = 1;
            break;
         case 475:
            shot(mc, "07_mando_numeros");
            break;
         case 480:
            mc.player.getInventory().selected = 0;
            send("PIROTECNIA fuego 5 s", new ControllerPackets.Pyro(blockpos1, PyroType.FLAME, 0, 100));
            send("PIROTECNIA humo 5 s", new ControllerPackets.Pyro(blockpos1, PyroType.SMOKE, 0, 100));
            break;
         case 490:
            send("PIROTECNIA confeti 3 s", new ControllerPackets.Pyro(blockpos1, PyroType.CONFETTI, 0, 60));
            break;
         case 515:
            shot(mc, "08_pirotecnia");
            break;
         case 530:
            WorldOverlays.toggleArea(blockpos, 3211104);
            mc.player.setYRot(160.0F);
            mc.player.setXRot(-20.0F);
            break;
         case 555:
            shot(mc, "09_borde_area");
            break;
         case 560:
            WorldOverlays.toggleArea(blockpos, 0);
            mc.player.setYRot(180.0F);
            mc.player.setXRot(5.0F);
      }

   }

   private static void transportSequence(Minecraft mc, DJTableBlockEntity table) {
      BlockPos blockpos = table.getBlockPos();
      BlockPos blockpos1 = blockpos.east(2);
      switch (ticksInWorld) {
         case 600:
            send("PAUSE A", DeckActionPacket.simple(blockpos, 0, DeckAction.PAUSE));
            break;
         case 640:
            send("PLAY A", DeckActionPacket.simple(blockpos, 0, DeckAction.PLAY));
            break;
         case 660:
            send("EQ A: graves cortados + eco", new ChannelPacket(blockpos, 0, ChannelSettings.DEFAULT.withLow(0.0F).withFx(DeckFx.ECHO).withFxMix(0.6F)));
            break;
         case 700:
            send("SEEK A 25000 ms", new DeckActionPacket(blockpos, 0, DeckAction.SEEK, "", "", 25000L));
            break;
         case 720:
            send("AMBIENTE DISCO", new LightGroupPacket(blockpos1, LightGroupPacket.Operation.APPLY, AmbientMode.DISCO, LightConfig.of(firstLight())));
            break;
         case 745:
            shot(mc, "10_ambiente_disco");
            break;
         case 760:
            send("AMBIENTE RAVE", new LightGroupPacket(blockpos1, LightGroupPacket.Operation.APPLY, AmbientMode.RAVE, LightConfig.of(firstLight())));
            break;
         case 780:
            int j1 = 0;
            int k1 = 0;

            for(ColoredLightBlockEntity coloredlightblockentity : ClientTrackedBlockEntities.lights()) {
               ++k1;
               if (coloredlightblockentity.getColorMode() == ColorMode.STROBE) {
                  ++j1;
               }
            }

            DJNightclub.LOGGER.info("[autotest] Tras RAVE: {}/{} luces en modo estrobo (estado recibido del servidor)", j1, k1);
            ChannelSettings channelsettings = table.deck(0).channel();
            DJNightclub.LOGGER.info("[autotest] Canal A sincronizado: low={} fx={} mix={}", new Object[]{channelsettings.low(), channelsettings.fx(), channelsettings.fxMix()});
            break;
         case 800:
            send("AMBIENTE DISCO", new LightGroupPacket(blockpos1, LightGroupPacket.Operation.APPLY, AmbientMode.DISCO, LightConfig.of(firstLight())));
            send("PIROTECNIA humo 6 s", new ControllerPackets.Pyro(blockpos.west(3), PyroType.SMOKE, 0, 120));
            break;
         case 940:
            shot(mc, "15_humo_suelo");
            break;
         case 950:
            WorldOverlays.toggleArea(blockpos1, 3211104);
            mc.player.setYRot(0.0F);
            mc.player.setXRot(35.0F);
            break;
         case 970:
            shot(mc, "16_borde_suelo");
            break;
         case 975:
            mc.player.setYRot(90.0F);
            mc.player.setXRot(10.0F);
            break;
         case 990:
            shot(mc, "16b_borde_lado");
            break;
         case 995:
            WorldOverlays.toggleArea(blockpos1, 0);
            mc.player.setYRot(180.0F);
            mc.player.setXRot(5.0F);
            mc.setScreen(new DJTableScreen(blockpos));
            break;
         case 1010:
            Screen screen13 = mc.screen;
            if (screen13 instanceof DJTableScreen djtablescreen10) {
               djtablescreen10.dragKnobForTest("LOW", 0, 18);
            }
            break;
         case 1015:
            shot(mc, "17_barra_perilla");
            break;
         case 1020:
            Screen screen12 = mc.screen;
            if (screen12 instanceof DJTableScreen djtablescreen9) {
               djtablescreen9.releaseMouseForTest();
            }

            send("STOP A (para probar los cascos)", DeckActionPacket.simple(blockpos, 0, DeckAction.STOP));
            break;
         case 1040:
            Screen screen11 = mc.screen;
            if (screen11 instanceof DJTableScreen djtablescreen8) {
               djtablescreen8.toggleCueForTest(0);
            }

            DJNightclub.LOGGER.info("[cuetest] Cascos puestos en A");
            break;
         case 1100:
            TableChannel tablechannel = AudioEngine.get().getChannel(blockpos);
            DJNightclub.LOGGER.info("[cuetest] Servidor A={} pos={} ms | local A sonando={} pos={} ms", new Object[]{table.deck(0).state(), table.deck(0).positionMs(mc.level.getGameTime()), tablechannel != null && tablechannel.status(0).playing(), tablechannel == null ? -1L : tablechannel.status(0).positionMs()});
            shot(mc, "18_cascos");
            break;
         case 1120:
            Screen screen10 = mc.screen;
            if (screen10 instanceof DJTableScreen djtablescreen7) {
               djtablescreen7.toggleCueForTest(0);
            }

            DJNightclub.LOGGER.info("[cuetest] Cascos quitados en A");
            break;
         case 1150:
            TableChannel.DeckStatus tablechannel$deckstatus3 = AudioEngine.get().channel(blockpos).status(0);
            DJNightclub.LOGGER.info("[cuetest] Tras quitar los cascos: servidor A={} pos={} ms | local sonando={}", new Object[]{table.deck(0).state(), table.deck(0).positionMs(mc.level.getGameTime()), tablechannel$deckstatus3.playing()});
            break;
         case 1160:
            mc.setScreen((Screen)null);
            ClientScreens.openLightController(blockpos1);
            break;
         case 1180:
            Screen screen9 = mc.screen;
            if (screen9 instanceof LightControllerScreen lightcontrollerscreen1) {
               lightcontrollerscreen1.savePresetForTest("Prueba automatica");
            }

            DJNightclub.LOGGER.info("[presettest] Guardado: {} luces con modo {}", ClientTrackedBlockEntities.lights().size(), firstLight().getColorMode());
            break;
         case 1190:
            shot(mc, "19_predeterminados");
            break;
         case 1195:
            send("AMBIENTE RAVE", new LightGroupPacket(blockpos1, LightGroupPacket.Operation.APPLY, AmbientMode.RAVE, LightConfig.of(firstLight())));
            break;
         case 1215:
            long i1 = ClientTrackedBlockEntities.lights().stream().filter((lx) -> {
               return lx.getColorMode() == ColorMode.STROBE;
            }).count();
            DJNightclub.LOGGER.info("[presettest] Tras RAVE: {} luces en estrobo", i1);
            Screen scr1215 = mc.screen;
            if (scr1215 instanceof LightControllerScreen lightcontrollerscreen2) {
               lightcontrollerscreen2.applyPresetForTest("Prueba automatica");
            }
            break;
         case 1240:
            long l = ClientTrackedBlockEntities.lights().stream().filter((lx) -> {
               return lx.getColorMode() == ColorMode.STROBE;
            }).count();
            DJNightclub.LOGGER.info("[presettest] Tras aplicar el predeterminado: {} luces en estrobo (deber\u00edan volver a su modo)", l);
            mc.setScreen((Screen)null);
            send("PIROTECNIA todas 5 s", new ControllerPackets.Pyro(blockpos.west(3), (PyroType)null, 0, 100));
            break;
         case 1250:
            Vec3 vec3 = Vec3.atCenterOf(blockpos.offset(-6, 0, 1)).add(0.0D, 1.6D, 0.0D);
            Vec3 vec31 = vec3.subtract(mc.player.getEyePosition());
            mc.player.setYRot((float)Math.toDegrees(Math.atan2(-vec31.x, vec31.z)));
            mc.player.setXRot((float)(-Math.toDegrees(Math.atan2(vec31.y, Math.sqrt(vec31.x * vec31.x + vec31.z * vec31.z)))));
            break;
         case 1262:
            shot(mc, "20_llamarada");
            break;
         case 1270:
            mc.player.setYRot(180.0F);
            mc.player.setXRot(5.0F);
            mc.setScreen(new DJTableScreen(blockpos));
            break;
         case 1290:
            shot(mc, "21_onda_completa");
            break;
         case 1295:
            send("PLAY A (para el scratch)", DeckActionPacket.simple(blockpos, 0, DeckAction.PLAY));
            break;
         case 1340:
            Screen screen8 = mc.screen;
            if (screen8 instanceof DJTableScreen djtablescreen6) {
               djtablescreen6.grabVinylForTest(0);
            }

            DJNightclub.LOGGER.info("[scratchtest] Disco cogido en {} ms", AudioEngine.get().channel(blockpos).status(0).positionMs());
            break;
         case 1341:
         case 1342:
         case 1343:
         case 1344:
         case 1345:
         case 1346:
         case 1347:
         case 1348:
         case 1349:
         case 1350:
         case 1351:
         case 1352:
         case 1353:
         case 1354:
         case 1355:
         case 1356:
         case 1357:
         case 1358:
         case 1359:
         case 1360:
            Screen screen7 = mc.screen;
            if (screen7 instanceof DJTableScreen djtablescreen5) {
               djtablescreen5.turnVinylForTest(0, -18.0D);
            }

            if (ticksInWorld == 1350) {
               shot(mc, "22_scratch");
            }
            break;
         case 1361:
            DJNightclub.LOGGER.info("[scratchtest] Tras una vuelta hacia atr\u00e1s: local {} ms", AudioEngine.get().channel(blockpos).status(0).positionMs());
            Screen screen6 = mc.screen;
            if (screen6 instanceof DJTableScreen djtablescreen4) {
               djtablescreen4.releaseMouseForTest();
            }
            break;
         case 1390:
            TableChannel.DeckStatus tablechannel$deckstatus2 = AudioEngine.get().channel(blockpos).status(0);
            DJNightclub.LOGGER.info("[scratchtest] Tras soltar: servidor A={} {} ms | local sonando={} {} ms", new Object[]{table.deck(0).state(), table.deck(0).positionMs(mc.level.getGameTime()), tablechannel$deckstatus2.playing(), tablechannel$deckstatus2.positionMs()});
            Screen screen14 = mc.screen;
            if (screen14 instanceof DJTableScreen djtablescreen11) {
               djtablescreen11.dragTimelineForTest(1, 0.5D);
            }
            break;
         case 1392:
            shot(mc, "23_arrastre_linea");
            break;
         case 1395:
            Screen screen5 = mc.screen;
            if (screen5 instanceof DJTableScreen djtablescreen3) {
               djtablescreen3.releaseMouseForTest();
            }
            break;
         case 1420:
            DJNightclub.LOGGER.info("[scratchtest] L\u00ednea de tiempo B al 50 %: servidor B={} ms de {} ms", table.deck(1).positionMs(mc.level.getGameTime()), table.deck(1).durationMs());
            break;
         case 1430:
            mc.setScreen((Screen)null);
            LightConfig lightconfig1 = new LightConfig(true, 2162496, 90, ColorMode.FIXED, 1.5F, MovementMode.AUTO, MovePattern.SCAN, 0.0F, 45.0F, 8.0F, 3);
            send("L\u00c1SERES: barrido r\u00e1pido", new ControllerPackets.SetType(blockpos1, LightType.LASER, 0, lightconfig1));
            mc.player.setYRot(180.0F);
            mc.player.setXRot(-8.0F);
            break;
         case 1434:
         case 1438:
            LightConfig lightconfig = new LightConfig(true, 16720072, 90, ColorMode.BLINK, ColorMode.speedForBlinkInterval(500), MovementMode.STATIC, MovePattern.SWEEP, 0.0F, 30.0F, 8.0F, 0);
            LightType lighttype = ticksInWorld == 1434 ? LightType.SPOTLIGHT : LightType.PANEL;
            send(String.valueOf((Object)lighttype) + ": parpadeo 500 ms", new ControllerPackets.SetType(blockpos1, lighttype, 0, lightconfig));
            break;
         case 1450:
            shot(mc, "24_laseres_barrido");
            break;
         case 1457:
            shot(mc, "24b_laseres_barrido");
            break;
         case 1462:
            long k = ClientTrackedBlockEntities.lights().stream().filter((lx) -> {
               if (lx instanceof LaserBlockEntity laserblockentity) {
                  if (laserblockentity.getPattern() == MovePattern.SCAN) {
                     return true;
                  }
               }

               return false;
            }).count();
            long i = ClientTrackedBlockEntities.lights().stream().filter((lx) -> {
               return lx.getColorMode() == ColorMode.BLINK;
            }).count();
            DJNightclub.LOGGER.info("[v07test] L\u00e1seres en barrido r\u00e1pido: {} | luces en parpadeo: {}", k, i);
            ClientScreens.openLightController(blockpos1);
            break;
         case 1475:
            Screen screen4 = mc.screen;
            if (screen4 instanceof LightControllerScreen lightcontrollerscreen) {
               lightcontrollerscreen.selectTabForTest(LightType.SPOTLIGHT);
            }
            break;
         case 1490:
            shot(mc, "25_parpadeo_intervalo");
            break;
         case 1495:
            ClientScreens.openPyroController(blockpos.west(3));
            break;
         case 1510:
            shot(mc, "26_pirotecnia_iconos");
            break;
         case 1520:
            mc.setScreen((Screen)null);
            mc.player.setYRot(180.0F);
            mc.player.setXRot(-8.0F);
            send("AMBIENTE RAVE + M\u00daSICA", new LightGroupPacket(blockpos1, LightGroupPacket.Operation.APPLY, AmbientMode.RAVE_MUSIC, LightConfig.of(firstLight())));
            break;
         case 1540:
            long j = ClientTrackedBlockEntities.lights().stream().filter((lx) -> {
               return lx.getColorMode() == ColorMode.MUSIC_STROBE;
            }).count();
            DJNightclub.LOGGER.info("[v08test] Luces en estrobo musical: {} de {}", j, ClientTrackedBlockEntities.lights().size());
            shot(mc, "27_rave_musica");
            break;
         case 1546:
            shot(mc, "27b_rave_musica");
            break;
         case 1560:
            send("TEMPO A +10 %", new DeckActionPacket(blockpos, 0, DeckAction.SET_TEMPO, "", "", 11000L));
            break;
         case 1565:
            DJNightclub.LOGGER.info("[v09test] Tempo A={} servidor {} ms", table.deck(0).tempo(), table.deck(0).positionMs(mc.level.getGameTime()));
            break;
         case 1605:
            TableChannel.DeckStatus tablechannel$deckstatus1 = AudioEngine.get().channel(blockpos).status(0);
            DJNightclub.LOGGER.info("[v09test] 2 s despu\u00e9s: servidor {} ms | local {} ms (con +10 % debe avanzar ~2,2 s)", table.deck(0).positionMs(mc.level.getGameTime()), tablechannel$deckstatus1.positionMs());
            mc.setScreen(new DJTableScreen(blockpos));
            break;
         case 1615:
            Screen screen3 = mc.screen;
            if (screen3 instanceof DJTableScreen djtablescreen2) {
               djtablescreen2.grabVinylForTest(0);
               DJNightclub.LOGGER.info("[v09test] Disco cogido en {} ms", AudioEngine.get().channel(blockpos).status(0).positionMs());
               djtablescreen2.flingVinylForTest(0, 160.0D);
               DJNightclub.LOGGER.info("[v09test] Disco lanzado: girando suelto = {}", djtablescreen2.isFlingingForTest());
            }
            break;
         case 1625:
            Screen screen2 = mc.screen;
            if (screen2 instanceof DJTableScreen djtablescreen1) {
               DJNightclub.LOGGER.info("[v09test] 0,5 s despu\u00e9s: girando suelto = {} local {} ms", djtablescreen1.isFlingingForTest(), AudioEngine.get().channel(blockpos).status(0).positionMs());
            }
            break;
         case 1670:
            Screen screen1 = mc.screen;
            if (screen1 instanceof DJTableScreen djtablescreen) {
               DJNightclub.LOGGER.info("[v09test] 2,7 s despu\u00e9s: girando suelto = {} servidor {} {} ms", new Object[]{djtablescreen.isFlingingForTest(), table.deck(0).state(), table.deck(0).positionMs(mc.level.getGameTime())});
            }

            send("TEMPO A normal", new DeckActionPacket(blockpos, 0, DeckAction.SET_TEMPO, "", "", 10000L));
            mc.setScreen((Screen)null);
            look(mc, (double)blockpos.getX() + 0.5D, (double)blockpos.getY() + 1.9D, (double)blockpos.getZ() + 2.4D, (double)blockpos.getX() + 0.5D, (double)blockpos.getY() + 0.8D, (double)blockpos.getZ() + 0.5D);
            break;
         case 1690:
            shot(mc, "28_mesa_dj_modelo");
            TableChannel.DeckStatus tablechannel$deckstatus = AudioEngine.get().channel(blockpos).status(0);
            DJNightclub.LOGGER.info("[v09test] 1 s despu\u00e9s de soltar: servidor {} ms | local {} ms", table.deck(0).positionMs(mc.level.getGameTime()), tablechannel$deckstatus.positionMs());
            break;
         case 1692:
            look(mc, (double)blockpos.getX() + 2.5D, (double)blockpos.getY() + 1.9D, (double)blockpos.getZ() + 2.1D, (double)blockpos.getX() + 2.5D, (double)blockpos.getY() + 0.4D, (double)blockpos.getZ() + 0.5D);
            break;
         case 1710:
            shot(mc, "29_mesa_luces_modelo");
            break;
         case 1712:
            look(mc, (double)blockpos.getX() - 2.5D, (double)blockpos.getY() + 1.9D, (double)blockpos.getZ() + 2.1D, (double)blockpos.getX() - 2.5D, (double)blockpos.getY() + 0.4D, (double)blockpos.getZ() + 0.5D);
            break;
         case 1730:
            shot(mc, "30_pirotecnia_modelo");
            break;
         case 1732:
            look(mc, (double)blockpos.getX() + 0.5D, (double)blockpos.getY() + 1.62D, (double)blockpos.getZ() + 3.5D, (double)blockpos.getX() + 2.5D, (double)blockpos.getY() + 6.5D, (double)blockpos.getZ() + 1.5D);
            break;
         case 1750:
            shot(mc, "31_viga");
            break;
         case 1755:
            IntegratedServer integratedserver = mc.getSingleplayerServer();
            BlockPos blockpos2 = blockpos.offset(0, 0, 17);
            if (integratedserver != null) {
               integratedserver.execute(() -> {
                  ServerLevel serverlevel = integratedserver.overworld();
                  serverlevel.setDayTime(6000L);

                  for(int l1 = -4; l1 <= 4; ++l1) {
                     for(int i2 = -4; i2 <= 3; ++i2) {
                        serverlevel.setBlock(blockpos2.offset(l1, -1, i2), Blocks.GRASS_BLOCK.defaultBlockState(), 3);

                        for(int j2 = 0; j2 < 4; ++j2) {
                           serverlevel.setBlock(blockpos2.offset(l1, j2, i2), Blocks.AIR.defaultBlockState(), 3);
                        }
                     }
                  }

                  Direction direction = Direction.NORTH;
                  serverlevel.setBlock(blockpos2.offset(-2, 0, 0), (BlockState)((LightControllerBlock)ModBlocks.LIGHT_CONTROLLER.get()).defaultBlockState().setValue(LightControllerBlock.FACING, direction), 3);
                  serverlevel.setBlock(blockpos2, (BlockState)((DJTableBlock)ModBlocks.DJ_TABLE.get()).defaultBlockState().setValue(DJTableBlock.FACING, direction), 3);
                  serverlevel.setBlock(blockpos2.offset(2, 0, 0), (BlockState)((PyroControllerBlock)ModBlocks.PYRO_CONTROLLER.get()).defaultBlockState().setValue(PyroControllerBlock.FACING, direction), 3);

                  for(int k2 = 0; k2 < 3; ++k2) {
                     serverlevel.setBlock(blockpos2.offset(-4, k2, 2), ((TrussBlock)ModBlocks.TRUSS.get()).defaultBlockState(), 3);
                     serverlevel.setBlock(blockpos2.offset(4, k2, 2), ((TrussBlock)ModBlocks.TRUSS.get()).defaultBlockState(), 3);
                  }

                  for(int l2 = -3; l2 <= 3; ++l2) {
                     serverlevel.setBlock(blockpos2.offset(l2, 3, 2), (BlockState)((TrussBlock)ModBlocks.TRUSS.get()).defaultBlockState().setValue(RotatedPillarBlock.AXIS, Axis.X), 3);
                  }

                  serverlevel.setBlock(blockpos2.offset(-1, -1, 1), ((Block)ModBlocks.DISCO_TILE_CHECKER.get()).defaultBlockState(), 3);
                  serverlevel.setBlock(blockpos2.offset(1, 0, 2), ((Block)ModBlocks.ACOUSTIC_PANEL.get()).defaultBlockState(), 3);
               });
            }
            break;
         case 1765:
            look(mc, (double)blockpos.getX() + 0.5D, (double)blockpos.getY() + 2.4D, (double)(blockpos.getZ() + 17) - 4.2D, (double)blockpos.getX() + 0.5D, (double)blockpos.getY() + 1.0D, (double)blockpos.getZ() + 17.8D);
            break;
         case 1785:
            shot(mc, "32_bloques_dia");
            break;
         case 1787:
            look(mc, (double)blockpos.getX() + 0.5D, (double)blockpos.getY() + 2.3D, (double)(blockpos.getZ() + 17) - 2.4D, (double)blockpos.getX() + 0.5D, (double)blockpos.getY() + 0.8D, (double)blockpos.getZ() + 17.5D);
            break;
         case 1805:
            shot(mc, "33_mesa_dj_dia");
      }

   }

   private static void urlSequence(Minecraft mc, DJTableBlockEntity table) {
      String[] astring = URL_TEST.split("\\|");
      BlockPos blockpos = table.getBlockPos();
      switch (ticksInWorld) {
         case 100:
            mc.setScreen(new DJTableScreen(blockpos));
            Screen screen2 = mc.screen;
            if (screen2 instanceof DJTableScreen djtablescreen2) {
               djtablescreen2.loadLinkForTest(astring[0], 0);
            }

            DJNightclub.LOGGER.info("[urltest] Cargando archivo en A: {}", astring[0]);
            break;
         case 130:
            shot(mc, "11_enlace_descargando");
            break;
         case 400:
            DJNightclub.LOGGER.info("[urltest] Deck A: fuente={} titulo='{}' duracion={} ms", new Object[]{table.deck(0).source(), table.deck(0).displayName(), table.deck(0).durationMs()});
            send("PLAY A (enlace)", DeckActionPacket.simple(blockpos, 0, DeckAction.PLAY));
            ModNetwork.sendToServer(new MixerPacket(blockpos, 0.9F, 0.9F, 0.0F, 0.8F));
            break;
         case 560:
            send("SEEK A 60000 ms", new DeckActionPacket(blockpos, 0, DeckAction.SEEK, "", "", 60000L));
            break;
         case 640:
            if (astring.length > 1) {
               Screen screen1 = mc.screen;
               if (screen1 instanceof DJTableScreen) {
                  DJTableScreen djtablescreen1 = (DJTableScreen)screen1;
                  djtablescreen1.loadLinkForTest(astring[1], 1);
               }
            }

            DJNightclub.LOGGER.info("[urltest] Cargando radio en B: {}", astring.length > 1 ? astring[1] : "-");
            break;
         case 760:
            DJNightclub.LOGGER.info("[urltest] Deck B: fuente={} directo={} titulo='{}'", new Object[]{table.deck(1).source(), table.deck(1).isLive(), table.deck(1).displayName()});
            send("PLAY B (radio)", DeckActionPacket.simple(blockpos, 1, DeckAction.PLAY));
            ModNetwork.sendToServer(new MixerPacket(blockpos, 0.9F, 0.9F, 0.5F, 0.8F));
            break;
         case 900:
            shot(mc, "12_enlace_radio");
            break;
         case 910:
            Screen screen = mc.screen;
            if (screen instanceof DJTableScreen djtablescreen) {
               djtablescreen.showMixForTest();
            }
            break;
         case 940:
            shot(mc, "13_mezcla_enlace_radio");
            break;
         case 980:
            send("PAUSE B (radio)", DeckActionPacket.simple(blockpos, 1, DeckAction.PAUSE));
            break;
         case 1100:
            send("PLAY B (vuelve al directo)", DeckActionPacket.simple(blockpos, 1, DeckAction.PLAY));
            break;
         case 1200:
            send("EQ B: agudos cortados + reverb", new ChannelPacket(blockpos, 1, ChannelSettings.DEFAULT.withHigh(0.0F).withFx(DeckFx.REVERB).withFxMix(0.5F)));
      }

   }

   private static void look(Minecraft mc, double x, double y, double z, double tx, double ty, double tz) {
      double d0 = tx - x;
      double d1 = ty - y;
      double d2 = tz - z;
      float f = (float)Math.toDegrees(Math.atan2(-d0, d2));
      float f1 = (float)(-Math.toDegrees(Math.atan2(d1, Math.sqrt(d0 * d0 + d2 * d2))));
      IntegratedServer integratedserver = mc.getSingleplayerServer();
      if (integratedserver != null) {
         UUID uuid = mc.player.getUUID();
         integratedserver.execute(() -> {
            ServerPlayer serverplayer = integratedserver.getPlayerList().getPlayer(uuid);
            if (serverplayer != null) {
               serverplayer.getAbilities().flying = true;
               serverplayer.onUpdateAbilities();
               serverplayer.teleportTo(serverplayer.serverLevel(), x, y - 1.62D, z, f, f1);
            }

         });
      }
   }

   private static ColoredLightBlockEntity firstLight() {
      return (ColoredLightBlockEntity)ClientTrackedBlockEntities.lights().iterator().next();
   }

   private static void send(String what, ModPacket packet) {
      ModNetwork.sendToServer(packet);
      DJNightclub.LOGGER.info("[autotest] orden: {}", what);
   }

   static void shot(Minecraft mc, String name) {
      Screenshot.grab(mc.gameDirectory, "dj_nightclub_" + mc.getUser().getName() + "_" + name + ".png", mc.getMainRenderTarget(), (msg) -> {
         DJNightclub.LOGGER.info("[autotest] captura: {}", msg.getString());
      });
   }

   private static DJTableBlockEntity nearestTable(Minecraft mc) {
      DJTableBlockEntity djtableblockentity = null;
      double d0 = 1024.0D;

      for(DJTableBlockEntity djtableblockentity1 : ClientTrackedBlockEntities.tables()) {
         double d1 = SubLevels.toWorld(mc.level, djtableblockentity1.getBlockPos()).distanceToSqr(mc.player.position());
         if (d1 < d0) {
            d0 = d1;
            djtableblockentity = djtableblockentity1;
         }
      }

      return djtableblockentity;
   }
}
