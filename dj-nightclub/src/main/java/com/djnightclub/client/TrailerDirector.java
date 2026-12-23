package com.djnightclub.client;

import com.djnightclub.DJNightclub;
import com.djnightclub.block.BarCounterBlock;
import com.djnightclub.block.BarStoolBlock;
import com.djnightclub.block.CocktailShakerBlock;
import com.djnightclub.block.DJTableBlock;
import com.djnightclub.block.DiscoBallBlock;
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
import com.djnightclub.block.WashLightBlock;
import com.djnightclub.block.entity.ClientTrackedBlockEntities;
import com.djnightclub.block.entity.ColoredLightBlockEntity;
import com.djnightclub.block.entity.DJTableBlockEntity;
import com.djnightclub.block.entity.DiscoSpotlightBlockEntity;
import com.djnightclub.block.entity.NeonSignBlockEntity;
import com.djnightclub.block.entity.PyroMachineBlockEntity;
import com.djnightclub.block.entity.SpeakerBlockEntity;
import com.djnightclub.client.audio.AudioEngine;
import com.djnightclub.client.audio.SessionRecorder;
import com.djnightclub.client.audio.TableChannel;
import com.djnightclub.client.gui.DJTableScreen;
import com.djnightclub.client.library.MusicLibrary;
import com.djnightclub.client.library.TrackInfo;
import com.djnightclub.config.DJNightclubConfig;
import com.djnightclub.dj.ChannelSettings;
import com.djnightclub.light.ColorMode;
import com.djnightclub.light.LedBarPattern;
import com.djnightclub.light.LightGroupService;
import com.djnightclub.light.MovePattern;
import com.djnightclub.light.MovementMode;
import com.djnightclub.light.PadPattern;
import com.djnightclub.light.ScreenMode;
import com.djnightclub.light.WashPattern;
import com.djnightclub.registry.ModBlocks;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.function.Consumer;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class TrailerDirector {
   static final boolean ENABLED = Boolean.getBoolean("dj_nightclub.trailer");
   private static final String SONG = System.getProperty("dj_nightclub.trailer.song", "Weird Dream");
   private static final long SONG_START_MS = Long.getLong("dj_nightclub.trailer.startms", 34000L);
   private static final int DROP = 172;
   private static final boolean NOMIX = Boolean.getBoolean("dj_nightclub.trailer.nomix");
   private static final int END = 1180;
   private static final int COCKTAIL = 480;
   private static final int COCKTAIL_END = 600;
   private static final boolean SHOTS = Boolean.getBoolean("dj_nightclub.trailer.shots");
   private static final int T_SETUP = 95;
   private static final int T_BUILD = 120;
   private static final int T_LOAD = 220;
   private static final int T_READY = 300;
   private static final int T_PLAY = 340;
   private static BlockPos T;
   private static int playTick = -1;
   private static final List<int[]> VILLAGERS = new ArrayList<>();
   private static int lastBeat = -1;
   private static int beats;
   private static float lastYaw;

   private TrailerDirector() {
   }

   public static boolean hidesHud() {
      return ENABLED;
   }

   static void tick(Minecraft mc, int t) {
      if (t == 95) {
         setup(mc);
      }

      if (t == 120) {
         serverDo(mc, TrailerDirector::build);
      }

      if (t == 220) {
         load(mc);
      }

      if (t == 300) {
         Optional<Path> optional = SessionRecorder.start(T);
         DJNightclub.LOGGER.info("[trailer] wav start wall={} file={}", System.currentTimeMillis(), optional.map(Object::toString).orElse("-"));
         DJNightclub.LOGGER.info("[trailer] READY");
      }

      if (t == 340) {
         serverDo(mc, (level) -> {
            BlockEntity blockentity = level.getBlockEntity(T);
            if (blockentity instanceof DJTableBlockEntity djtableblockentity) {
               long j = level.getGameTime();
               djtableblockentity.deck(0).seek(SONG_START_MS, j);
               djtableblockentity.deck(0).play(j);
               djtableblockentity.commit();
            }

         });
         playTick = t;
      }

      if (T != null) {
         if (t > 140 && t < 340) {
            camera(mc, 0, -1);
         }

         if (playTick >= 0) {
            int i = t - playTick;
            logSync(mc, i);
            beatEffects(mc, i);
            camera(mc, i, i - 1);
            if (SHOTS && i % 60 == 30) {
               DevAutomation.shot(mc, "trailer_" + i);
            }

            if (!NOMIX) {
               mix(mc, i);
            }

            if (i >= 478 && i <= 600) {
               cocktail(mc, i);
            }

            if (i == 1180) {
               SessionRecorder.stop(T);
               mc.player.connection.sendCommand("gamemode creative");
               DJNightclub.LOGGER.info("[trailer] END");
            }

         }
      }
   }

   private static void setup(Minecraft mc) {
      Options options = mc.options;
      options.hideGui = false;
      options.pauseOnLostFocus = false;
      options.renderDistance().set(16);
      options.simulationDistance().set(8);
      options.fov().set(75);
      options.enableVsync().set(false);
      mc.getWindow().updateVsync(false);
      options.framerateLimit().set(60);
      options.cloudStatus().set(CloudStatus.OFF);
      options.bobView().set(false);
      if (!mc.getWindow().isFullscreen()) {
         mc.getWindow().toggleFullScreen();
      }

      DJNightclubConfig.BEAM_QUALITY.set(3);
      DJNightclubConfig.RGB_MAX_LIGHTS.set(Integer.getInteger("dj_nightclub.trailer.maxlights", 64));
      DJNightclubConfig.REDUCE_FLASHING.set(false);
      DJNightclubConfig.DANCING_VILLAGERS.set(true);
      DJNightclubConfig.PYRO_PARTICLES.set(0.45D);
      BlockPos blockpos = mc.player.blockPosition();
      T = new BlockPos(blockpos.getX() + 160, mc.level.getMinBuildHeight() + 5, blockpos.getZ());

      for(String s : new String[]{"gamerule doDaylightCycle false", "gamerule doWeatherCycle false", "gamerule doMobSpawning false", "weather clear", "time set 18000", "gamemode spectator", "kill @e[type=!player]"}) {
         mc.player.connection.sendCommand(s);
      }

      mc.player.connection.sendCommand(String.format("tp @s %d %d %d", T.getX(), T.getY() + 8, T.getZ() + 30));
      DJNightclub.LOGGER.info("[trailer] Escenario en {}", T);
   }

   private static void load(Minecraft mc) {
      TrackInfo trackinfo = MusicLibrary.get().tracks().stream().filter(TrackInfo::playable).filter((tr) -> {
         return tr.id().contains(SONG);
      }).findFirst().orElse((TrackInfo)null);
      if (trackinfo == null) {
         DJNightclub.LOGGER.error("[trailer] No est\u00e1 la canci\u00f3n '{}' en {}", SONG, MusicLibrary.get().directory());
      } else {
         serverDo(mc, (level) -> {
            for(DJTableBlockEntity djtableblockentity : ClientTrackedBlockEntities.tables()) {
               if (!djtableblockentity.getBlockPos().equals(T)) {
                  BlockEntity blockentity = level.getBlockEntity(djtableblockentity.getBlockPos());
                  if (blockentity instanceof DJTableBlockEntity) {
                     DJTableBlockEntity djtableblockentity1 = (DJTableBlockEntity)blockentity;
                     djtableblockentity1.deck(0).stop();
                     djtableblockentity1.deck(1).stop();
                     djtableblockentity1.commit();
                  }
               }
            }

            BlockEntity blockentity1 = level.getBlockEntity(T);
            if (blockentity1 instanceof DJTableBlockEntity djtableblockentity2) {
               djtableblockentity2.deck(0).loadLocal(trackinfo.id(), Math.max(0L, trackinfo.durationMs()), "");
               djtableblockentity2.deck(0).setVolume(1.0F);
               djtableblockentity2.deck(1).setVolume(0.0F);
               djtableblockentity2.setCrossfader(0.0F);
               djtableblockentity2.setMaster(1.0F);
               djtableblockentity2.commit();
               DJNightclub.LOGGER.info("[trailer] Cargada '{}'", trackinfo.id());
            }

         });
      }
   }

   private static void logSync(Minecraft mc, int s) {
      if (s % 20 == 10) {
         TableChannel tablechannel = AudioEngine.get().getChannel(T);
         if (tablechannel != null) {
            TableChannel.DeckStatus tablechannel$deckstatus = tablechannel.status(0);
            if (tablechannel$deckstatus.playing()) {
               DJNightclub.LOGGER.info("[trailer] sync wall={} pos={} fps={} s={}", new Object[]{System.currentTimeMillis(), tablechannel$deckstatus.positionMs(), mc.getFps(), s});
            }

         }
      }
   }

   private static void build(ServerLevel level) {
      BlockState blockstate = Blocks.AIR.defaultBlockState();
      int i = T.getY() - 1;

      for(BlockPos blockpos : BlockPos.betweenClosed(T.offset(-40, -1, -40), T.offset(40, 22, 40))) {
         level.setBlock(blockpos, blockstate, 2);
      }

      for(BlockPos blockpos3 : BlockPos.betweenClosed(T.offset(-10, -1, -7), T.offset(10, -1, 3))) {
         set(level, blockpos3, ((Block)ModBlocks.STAGE_BLOCK.get()).defaultBlockState());
      }

      for(BlockPos blockpos4 : BlockPos.betweenClosed(T.offset(-11, -1, -8), T.offset(11, 9, -8))) {
         set(level, blockpos4, Blocks.BLACK_CONCRETE.defaultBlockState());
      }

      for(int j1 = -6; j1 <= 6; ++j1) {
         for(int k1 = 2; k1 <= 7; ++k1) {
            BlockPos blockpos1 = T.offset(j1, k1, -7);
            set(level, blockpos1, (BlockState)((LedScreenBlock)ModBlocks.LED_SCREEN.get()).defaultBlockState().setValue(LightPanelBlock.FACING, Direction.SOUTH));
            light(level, blockpos1, 16722120, 100, ColorMode.MUSIC, (l) -> {
               l.setVariant(ScreenMode.SPECTRUM.ordinal());
            });
         }
      }

      String s = "DJ NIGHTCLUB";

      for(int l1 = 0; l1 < s.length(); ++l1) {
         if (s.charAt(l1) != ' ') {
            BlockPos blockpos5 = T.offset(-5 + l1, 8, -7);
            set(level, blockpos5, (BlockState)((NeonSignBlock)ModBlocks.NEON_SIGN.get()).defaultBlockState().setValue(LightPanelBlock.FACING, Direction.SOUTH));
            BlockEntity spotPatterns = level.getBlockEntity(blockpos5);
            if (spotPatterns instanceof NeonSignBlockEntity) {
               NeonSignBlockEntity neonsignblockentity = (NeonSignBlockEntity)spotPatterns;
               neonsignblockentity.setText(String.valueOf(s.charAt(l1)));
               neonsignblockentity.setOn(true);
               neonsignblockentity.setColor(l1 < 2 ? 16769357 : 16722120);
               neonsignblockentity.setIntensity(100);
               neonsignblockentity.commit();
            }
         }
      }

      BlockState blockstate1 = ((TrussBlock)ModBlocks.TRUSS.get()).defaultBlockState();
      EnumProperty<Direction.Axis> enumproperty = RotatedPillarBlock.AXIS;

      for(int j : new int[]{-11, 11}) {
         for(int k : new int[]{-6, 3}) {
            for(int l = 0; l < 10; ++l) {
               set(level, T.offset(j, l, k), (BlockState)blockstate1.setValue(enumproperty, Axis.Y));
            }
         }

         for(int l2 = -6; l2 <= 3; ++l2) {
            set(level, T.offset(j, 10, l2), (BlockState)blockstate1.setValue(enumproperty, Axis.Z));
         }
      }

      for(int i2 = -10; i2 <= 10; ++i2) {
         set(level, T.offset(i2, 10, 3), (BlockState)blockstate1.setValue(enumproperty, Axis.X));
         set(level, T.offset(i2, 10, -6), (BlockState)blockstate1.setValue(enumproperty, Axis.X));
      }

      int[] aint = new int[]{16719904, 58879, 16777215, 58879, 16719904};
      MovePattern[] amovepattern = new MovePattern[]{MovePattern.CIRCLE, MovePattern.FIGURE_EIGHT, MovePattern.WAVE, MovePattern.FIGURE_EIGHT, MovePattern.CIRCLE};

      for(int j2 = 0; j2 < 5; ++j2) {
         final int fj2 = j2;
         BlockPos blockpos6 = T.offset(-8 + j2 * 4, 9, 3);
         set(level, blockpos6, (BlockState)((DiscoSpotlightBlock)ModBlocks.DISCO_SPOTLIGHT.get()).defaultBlockState().setValue(DiscoSpotlightBlock.FACING, Direction.DOWN));
         light(level, blockpos6, aint[j2], 100, ColorMode.MUSIC, (l) -> {
            moving(l, MovementMode.MUSIC, amovepattern[fj2], 40.0F, 7.0F);
         });
      }

      int[][] aint1 = new int[][]{{-10, 2, 11}, {-6, -3, 9}, {6, 3, 9}, {10, -2, 11}};

      for(int[] aint4 : aint1) {
         BlockPos blockpos11 = T.offset(aint4[0], 9, 3);
         set(level, blockpos11, (BlockState)((DiscoSpotlightBlock)ModBlocks.DISCO_SPOTLIGHT.get()).defaultBlockState().setValue(DiscoSpotlightBlock.FACING, Direction.DOWN));
         double d2 = (double)(aint4[1] - aint4[0]);
         double d0 = -10.2D;
         double d1 = (double)(aint4[2] - 3);
         float f = (float)Math.toDegrees(Math.atan2(-d2, d1));
         float f1 = (float)Math.toDegrees(Math.atan2(d0, Math.sqrt(d2 * d2 + d1 * d1)));
         light(level, blockpos11, 16769712, 100, ColorMode.FIXED, (l) -> {
            moving(l, MovementMode.STATIC, MovePattern.SWEEP, f1, 5.0F);
            ((DiscoSpotlightBlockEntity)l).setPan(f);
         });
      }

      for(int k2 = 0; k2 < 4; ++k2) {
         final int fk2 = k2;
         BlockPos blockpos7 = T.offset(-9 + k2 * 6, 9, -6);
         set(level, blockpos7, (BlockState)((WashLightBlock)ModBlocks.WASH_LIGHT.get()).defaultBlockState().setValue(DiscoSpotlightBlock.FACING, Direction.DOWN));
         light(level, blockpos7, k2 % 2 == 0 ? 9055202 : 16722120, 100, ColorMode.MUSIC, (l) -> {
            moving(l, MovementMode.MUSIC, MovePattern.SWEEP, 30.0F, 12.0F);
            l.setVariant((fk2 % 2 == 0 ? WashPattern.RING : WashPattern.FLOWER).ordinal());
         });
      }

      int[] aint2 = new int[]{4259648, 16719904, 16719904, 4259648};
      int[] aint3 = new int[]{-8, -4, 4, 8};

      for(int i3 = 0; i3 < 4; ++i3) {
         BlockPos blockpos9 = T.offset(aint3[i3], 1, -7);
         set(level, blockpos9, (BlockState)((LaserBlock)ModBlocks.LASER.get()).defaultBlockState().setValue(LaserBlock.FACING, Direction.SOUTH));
         light(level, blockpos9, aint2[i3], 100, ColorMode.FIXED, (l) -> {
            moving(l, MovementMode.MUSIC, MovePattern.SCAN, 8.0F, 7.0F);
         });
      }

      for(int l4 : new int[]{-9, 9}) {
         BlockPos blockpos2 = T.offset(l4, 0, 3);
         set(level, blockpos2, (BlockState)((LaserBlock)ModBlocks.LASER.get()).defaultBlockState().setValue(LaserBlock.FACING, Direction.UP));
         light(level, blockpos2, 58879, 100, ColorMode.FIXED, (l) -> {
            moving(l, MovementMode.MUSIC, MovePattern.SWEEP, 35.0F, 7.0F);
         });
      }

      for(int i5 : new int[]{-9, 9}) {
         BlockPos blockpos13 = T.offset(i5, 8, -7);
         set(level, blockpos13, (BlockState)((StrobeBlock)ModBlocks.STROBE.get()).defaultBlockState().setValue(LightPanelBlock.FACING, Direction.SOUTH));
         light(level, blockpos13, 16777215, 100, ColorMode.MUSIC_STROBE, (l) -> {
         });
      }

      for(int j3 = -10; j3 <= 10; ++j3) {
         BlockPos blockpos10 = T.offset(j3, -1, 4);
         set(level, blockpos10, (BlockState)((LedBarBlock)ModBlocks.LED_BAR.get()).defaultBlockState().setValue(LedBarBlock.AXIS, Axis.X));
         light(level, blockpos10, 16722120, 100, ColorMode.MUSIC, (l) -> {
            l.setVariant(LedBarPattern.VU.ordinal());
         });
      }

      for(int k3 = -2; k3 <= 2; ++k3) {
         set(level, T.offset(k3, 0, 1), (BlockState)((FacingDecorBlock)ModBlocks.DJ_BOOTH.get()).defaultBlockState().setValue(FacingDecorBlock.FACING, Direction.SOUTH));
      }

      set(level, T, (BlockState)((DJTableBlock)ModBlocks.DJ_TABLE.get()).defaultBlockState().setValue(DJTableBlock.FACING, Direction.NORTH));
      set(level, T.east(), (BlockState)((LightControllerBlock)ModBlocks.LIGHT_CONTROLLER.get()).defaultBlockState().setValue(LightControllerBlock.FACING, Direction.NORTH));
      set(level, T.west(), (BlockState)((PyroControllerBlock)ModBlocks.PYRO_CONTROLLER.get()).defaultBlockState().setValue(PyroControllerBlock.FACING, Direction.NORTH));
      pyro(level, T.offset(-6, 0, 3), (Block)ModBlocks.FLAME_MACHINE.get(), Direction.UP);
      pyro(level, T.offset(6, 0, 3), (Block)ModBlocks.FLAME_MACHINE.get(), Direction.UP);
      pyro(level, T.offset(-4, 0, 3), (Block)ModBlocks.CO2_JET.get(), Direction.UP);
      pyro(level, T.offset(4, 0, 3), (Block)ModBlocks.CO2_JET.get(), Direction.UP);
      pyro(level, T.offset(-2, 9, 3), (Block)ModBlocks.CONFETTI_MACHINE.get(), Direction.DOWN);
      pyro(level, T.offset(2, 9, 3), (Block)ModBlocks.CONFETTI_MACHINE.get(), Direction.DOWN);
      pyro(level, T.offset(-10, 0, -6), (Block)ModBlocks.SMOKE_MACHINE.get(), Direction.SOUTH);
      pyro(level, T.offset(10, 0, -6), (Block)ModBlocks.SMOKE_MACHINE.get(), Direction.SOUTH);

      for(int j5 : new int[]{-13, 13}) {
         for(int i7 : new int[]{1, 2}) {
            set(level, T.offset(j5, -1, i7), (BlockState)((SubwooferBlock)ModBlocks.SUBWOOFER.get()).defaultBlockState().setValue(SpeakerBlock.FACING, Direction.SOUTH));

            for(int i1 = 0; i1 <= 2; ++i1) {
               set(level, T.offset(j5, i1, i7), (BlockState)((SpeakerBlock)ModBlocks.SPEAKER.get()).defaultBlockState().setValue(SpeakerBlock.FACING, Direction.SOUTH));
            }

            for(int j7 = -1; j7 <= 2; ++j7) {
               BlockEntity blockentity1 = level.getBlockEntity(T.offset(j5, j7, i7));
               if (blockentity1 instanceof SpeakerBlockEntity speakerblockentity) {
                  speakerblockentity.setTable(T);
               }
            }
         }
      }

      for(int l3 = -7; l3 <= 7; ++l3) {
         for(int i4 = 6; i4 <= 15; ++i4) {
            BlockPos blockpos12 = T.offset(l3, -2, i4);
            set(level, blockpos12, ((FloorPadBlock)ModBlocks.FLOOR_PAD.get()).defaultBlockState());
            light(level, blockpos12, 16722120, 90, ColorMode.MUSIC, (l) -> {
               l.setVariant(PadPattern.RIPPLE.ordinal());
            });
         }
      }

      for(int k5 : new int[]{-9, 9}) {
         for(int l5 = 6; l5 <= 15; l5 += 3) {
            BlockPos blockpos14 = T.offset(k5, -1, l5);
            set(level, blockpos14, ((RgbLampBlock)ModBlocks.RGB_LAMP.get()).defaultBlockState());
            light(level, blockpos14, 58879, 90, ColorMode.CYCLE, (l) -> {
               l.setSpeed(0.6F);
            });
         }
      }

      BlockPos blockpos8 = T.offset(0, 11, 10);

      for(int j4 = 12; j4 <= 14; ++j4) {
         set(level, T.offset(0, j4, 10), Blocks.CHAIN.defaultBlockState());
      }

      set(level, blockpos8, ((DiscoBallBlock)ModBlocks.DISCO_BALL.get()).defaultBlockState());
      light(level, blockpos8, 16777215, 100, ColorMode.FIXED, (l) -> {
      });

      for(int k4 = -2; k4 <= 2; ++k4) {
         set(level, T.offset(k4, -1, 18), (BlockState)((BarCounterBlock)ModBlocks.BAR_COUNTER.get()).defaultBlockState().setValue(BarCounterBlock.FACING, Direction.NORTH));
      }

      for(int i6 : new int[]{-2, 0, 2}) {
         set(level, T.offset(i6, -1, 17), ((BarStoolBlock)ModBlocks.BAR_STOOL.get()).defaultBlockState());
      }

      set(level, T.offset(0, 0, 18), (BlockState)((CocktailShakerBlock)ModBlocks.COCKTAIL_SHAKER.get()).defaultBlockState().setValue(CocktailShakerBlock.FACING, Direction.SOUTH));

      for(int j6 : new int[]{-3, 3}) {
         BlockPos blockpos15 = T.offset(j6, -1, 18);
         set(level, blockpos15, ((RgbLampBlock)ModBlocks.RGB_LAMP.get()).defaultBlockState());
         light(level, blockpos15, 16742942, 80, ColorMode.FIXED, (l) -> {
         });
      }

      ServerPlayer serverplayer = (ServerPlayer)level.getServer().getPlayerList().getPlayers().get(0);
      Inventory inventory = serverplayer.getInventory();
      inventory.clearContent();
      Item[] aitem = new Item[]{Items.BLAZE_POWDER, Items.SUGAR_CANE, Items.SUGAR, Items.GLASS_BOTTLE};

      for(int k6 = 0; k6 < aitem.length; ++k6) {
         inventory.setItem(k6, new ItemStack(aitem[k6]));
      }

      inventory.selected = 0;
      VillagerProfession[] avillagerprofession = new VillagerProfession[]{VillagerProfession.FARMER, VillagerProfession.LIBRARIAN, VillagerProfession.CLERIC, VillagerProfession.ARMORER, VillagerProfession.BUTCHER, VillagerProfession.CARTOGRAPHER, VillagerProfession.FISHERMAN, VillagerProfession.FLETCHER, VillagerProfession.SHEPHERD, VillagerProfession.TOOLSMITH};
      Random random = new Random(7L);
      VILLAGERS.clear();

      for(int l6 = 0; l6 < 14; ++l6) {
         Villager villager = (Villager)EntityType.VILLAGER.create(level);
         if (villager != null) {
            double d3 = (double)T.getX() + 0.5D + (double)random.nextInt(13) - 6.0D;
            double d4 = (double)T.getZ() + 0.5D + 7.0D + (double)random.nextInt(8);
            float f2 = 180.0F + (float)random.nextInt(50) - 25.0F;
            villager.moveTo(d3, (double)i, d4, f2, 0.0F);
            villager.setYHeadRot(f2);
            villager.setYBodyRot(f2);
            villager.setNoAi(true);
            villager.setInvulnerable(true);
            villager.setPersistenceRequired();
            villager.setVillagerData(villager.getVillagerData().setProfession(avillagerprofession[l6 % avillagerprofession.length]));
            level.addFreshEntity(villager);
            VILLAGERS.add(new int[]{villager.getId(), l6 % 3});
         }
      }

      LightGroupService.ensureNumbers(level, T.east());
      DJNightclub.LOGGER.info("[trailer] Escenario construido");
   }

   private static void set(ServerLevel level, BlockPos pos, BlockState state) {
      level.setBlock(pos, state, 3);
   }

   private static void pyro(ServerLevel level, BlockPos pos, Block block, Direction facing) {
      set(level, pos, (BlockState)block.defaultBlockState().setValue(PyroMachineBlock.FACING, facing));
   }

   private static void light(ServerLevel level, BlockPos pos, int color, int intensity, ColorMode mode, Consumer<ColoredLightBlockEntity> extra) {
      BlockEntity blockentity = level.getBlockEntity(pos);
      if (blockentity instanceof ColoredLightBlockEntity coloredlightblockentity) {
         coloredlightblockentity.setColor(color);
         coloredlightblockentity.setIntensity(intensity);
         coloredlightblockentity.setColorMode(mode);
         coloredlightblockentity.setOn(true);
         extra.accept(coloredlightblockentity);
         coloredlightblockentity.commit();
      }

   }

   private static void moving(ColoredLightBlockEntity l, MovementMode mode, MovePattern pattern, float tilt, float width) {
      if (l instanceof DiscoSpotlightBlockEntity discospotlightblockentity) {
         discospotlightblockentity.setMovementMode(mode);
         discospotlightblockentity.setPattern(pattern);
         discospotlightblockentity.setTilt(tilt);
         discospotlightblockentity.setBeamWidth(width);
      }

   }

   private static void beatEffects(Minecraft mc, int s) {
      if (s == 172) {
         fire(mc, 30, true);

         for(int[] aint : VILLAGERS) {
            PartyDeform.start(aint[0], aint[1] == 1 ? 0 : 2, 520, 0);
         }
      }

      TableChannel tablechannel = AudioEngine.get().getChannel(T);
      if (tablechannel != null && s >= 192) {
         int i = tablechannel.analysis().beatCount();
         if (i != lastBeat) {
            lastBeat = i;
            if (++beats % 8 == 0) {
               fire(mc, 8, beats % 16 == 0);
            }
         }

      }
   }

   private static void fire(Minecraft mc, int ticks, boolean all) {
      serverDo(mc, (level) -> {
         for(BlockPos blockpos : BlockPos.betweenClosed(T.offset(-10, 0, 3), T.offset(10, 9, 3))) {
            BlockEntity blockentity = level.getBlockEntity(blockpos);
            if (blockentity instanceof PyroMachineBlockEntity pyromachineblockentity) {
               if (all || level.getBlockState(blockpos).is((Block)ModBlocks.FLAME_MACHINE.get())) {
                  pyromachineblockentity.activate(ticks);
               }
            }
         }

      });
   }

   private static void mix(Minecraft mc, int s) {
      ChannelSettings channelsettings = ChannelSettings.DEFAULT;
      float f = 1.0F;
      float f1 = 0.5F;
      if (s < 168) {
         f1 = 0.32F + 0.18F * ease((float)s / 168.0F);
      } else if (s < 212) {
         f1 = 0.6F - 0.1F * ease((float)(s - 172) / 40.0F);
      } else if (s >= 330 && s < 390) {
         f1 = 0.5F - 0.15F * (float)Math.sin(Math.PI * (double)(s - 330) / 60.0D);
      } else if (s >= 400 && s < 470) {
         f1 = 0.5F - 0.18F * (float)Math.sin(Math.PI * (double)(s - 400) / 70.0D);
      }

      if (s >= 690) {
         f = Math.max(0.0F, 1.0F - (float)(s - 690) / 50.0F);
      }

      channelsettings = channelsettings.withLow(f1);
      if (s % 2 == 0 || s == 168) {
         float f2 = f;
         final ChannelSettings fcs = channelsettings;
         serverDo(mc, (level) -> {
            BlockEntity blockentity = level.getBlockEntity(T);
            if (blockentity instanceof DJTableBlockEntity djtableblockentity) {
               if (djtableblockentity.deck(0).channel().equals(fcs) && djtableblockentity.deck(0).volume() == f2) {
                  return;
               }

               djtableblockentity.deck(0).setChannel(fcs);
               djtableblockentity.deck(0).setVolume(f2);
               djtableblockentity.sync();
            }

         });
      }
   }

   private static float ease(float k) {
      k = Mth.clamp(k, 0.0F, 1.0F);
      return k * k * (3.0F - 2.0F * k);
   }

   private static Vec3 r(double x, double y, double z) {
      return new Vec3((double)T.getX() + 0.5D + x, (double)T.getY() + y, (double)T.getZ() + 0.5D + z);
   }

   private static List<TrailerDirector.Shot> shots() {
      return List.of(new TrailerDirector.Shot(0, 172, r(0.0D, 0.4D, 34.0D), r(0.0D, 7.0D, 19.0D), r(0.0D, 3.0D, -2.0D), r(0.0D, 4.0D, -3.0D), false), new TrailerDirector.Shot(172, 300, r(-22.0D, 6.0D, 12.0D), r(10.0D, 5.0D, 20.0D), r(0.0D, 3.0D, -1.0D), r(0.0D, 3.0D, -1.0D), true), new TrailerDirector.Shot(300, 400, r(0.0D, 1.62D, -1.1D), r(0.0D, 1.7D, -1.3D), r(0.0D, 0.9D, 0.3D), r(0.0D, 1.2D, 12.0D), false), new TrailerDirector.Shot(480, 600, r(0.25D, 0.95D, 20.1D), r(0.0D, 0.85D, 19.55D), r(0.0D, 0.2D, 17.6D), r(0.0D, 0.25D, 17.7D), false), new TrailerDirector.Shot(600, 720, r(-13.0D, 0.3D, 10.5D), r(13.0D, 0.3D, 10.5D), r(-4.0D, 3.0D, -4.0D), r(4.0D, 3.0D, -4.0D), false), new TrailerDirector.Shot(720, 840, r(0.0D, 17.0D, 22.0D), r(0.0D, 9.0D, 8.0D), r(0.0D, 0.0D, 6.0D), r(0.0D, 4.0D, -5.0D), false), new TrailerDirector.Shot(840, 980, r(20.0D, 1.5D, 4.0D), r(8.0D, 2.5D, 17.0D), r(0.0D, 3.0D, 0.0D), r(0.0D, 3.0D, 0.0D), true), new TrailerDirector.Shot(980, 1200, r(0.0D, 3.0D, 13.0D), r(0.0D, 15.0D, 42.0D), r(0.0D, 3.0D, -2.0D), r(0.0D, 4.0D, -3.0D), false));
   }

   private static void cocktail(Minecraft mc, int s) {
      if (s == 478) {
         mc.player.connection.sendCommand("gamemode creative");
      }

      if (s == 600) {
         mc.player.connection.sendCommand("gamemode spectator");
      }

      int[] aint = new int[]{488, 502, 516, 530};

      for(int i = 0; i < aint.length; ++i) {
         if (s == aint[i] - 6) {
            mc.player.getInventory().selected = i;
         }

         if (s == aint[i]) {
            BlockPos blockpos = T.offset(0, 0, 18);
            BlockHitResult blockhitresult = new BlockHitResult(Vec3.atCenterOf(blockpos), Direction.UP, blockpos, false);
            mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, blockhitresult);
            mc.player.swing(InteractionHand.MAIN_HAND);
         }
      }

   }

   private static void camera(Minecraft mc, int s, int prev) {
      if (s >= 400 && s < 480) {
         if (s == 400) {
            mc.setScreen(new DJTableScreen(T));
         }

      } else {
         if (s == 480 && mc.screen != null) {
            mc.setScreen((Screen)null);
         }

         for(TrailerDirector.Shot trailerdirector$shot : shots()) {
            if (s >= trailerdirector$shot.start() && s < trailerdirector$shot.end()) {
               double d0 = (double)(s - trailerdirector$shot.start()) / (double)(trailerdirector$shot.end() - trailerdirector$shot.start());
               double d1 = d0 * d0 * (3.0D - 2.0D * d0);
               Vec3 vec3 = trailerdirector$shot.orbit() ? orbit(trailerdirector$shot, d1) : trailerdirector$shot.eyeFrom().lerp(trailerdirector$shot.eyeTo(), d1);
               Vec3 vec31 = trailerdirector$shot.lookFrom().lerp(trailerdirector$shot.lookTo(), d1);
               place(mc, vec3, vec31, s == trailerdirector$shot.start() || prev < 0 && s == 0);
               return;
            }
         }

      }
   }

   private static Vec3 orbit(TrailerDirector.Shot shot, double e) {
      Vec3 vec3 = shot.lookFrom();
      Vec3 vec31 = shot.eyeFrom().subtract(vec3);
      Vec3 vec32 = shot.eyeTo().subtract(vec3);
      double d0 = Math.atan2(vec31.x, vec31.z);
      double d1 = Math.atan2(vec32.x, vec32.z);
      double d2 = Mth.lerp(e, Math.hypot(vec31.x, vec31.z), Math.hypot(vec32.x, vec32.z));
      double d3 = Mth.lerp(e, d0, d1);
      return new Vec3(vec3.x + Math.sin(d3) * d2, vec3.y + Mth.lerp(e, vec31.y, vec32.y), vec3.z + Math.cos(d3) * d2);
   }

   private static void place(Minecraft mc, Vec3 eye, Vec3 look, boolean cut) {
      LocalPlayer localplayer = mc.player;
      double d0 = look.x - eye.x;
      double d1 = look.y - eye.y;
      double d2 = look.z - eye.z;
      float f = (float)Math.toDegrees(Math.atan2(-d0, d2));
      float f1 = (float)(-Math.toDegrees(Math.atan2(d1, Math.sqrt(d0 * d0 + d2 * d2))));
      if (!cut) {
         f = lastYaw + Mth.wrapDegrees(f - lastYaw);
      }

      lastYaw = f;
      localplayer.getAbilities().flying = true;
      localplayer.setDeltaMovement(Vec3.ZERO);
      localplayer.setPos(eye.x, eye.y - (double)localplayer.getEyeHeight(), eye.z);
      localplayer.setYRot(f);
      localplayer.setXRot(f1);
      localplayer.setYHeadRot(f);
      if (cut) {
         localplayer.setOldPosAndRot();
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

   private static record Shot(int start, int end, Vec3 eyeFrom, Vec3 eyeTo, Vec3 lookFrom, Vec3 lookTo, boolean orbit) {
   }
}
