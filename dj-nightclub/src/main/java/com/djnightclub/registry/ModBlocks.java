package com.djnightclub.registry;

import com.djnightclub.block.AcousticDoorBlock;
import com.djnightclub.block.BarCounterBlock;
import com.djnightclub.block.BarStoolBlock;
import com.djnightclub.block.BeatSensorBlock;
import com.djnightclub.block.CocktailShakerBlock;
import com.djnightclub.block.DJTableBlock;
import com.djnightclub.block.DiscoBallBlock;
import com.djnightclub.block.DiscoSpotlightBlock;
import com.djnightclub.block.FacingDecorBlock;
import com.djnightclub.block.FacingSlabBlock;
import com.djnightclub.block.FloorPadBlock;
import com.djnightclub.block.LaserBlock;
import com.djnightclub.block.LedBarBlock;
import com.djnightclub.block.LedScreenBlock;
import com.djnightclub.block.LightBlockHelper;
import com.djnightclub.block.LightControllerBlock;
import com.djnightclub.block.LightPanelBlock;
import com.djnightclub.block.NeonSignBlock;
import com.djnightclub.block.PyroControllerBlock;
import com.djnightclub.block.PyroMachineBlock;
import com.djnightclub.block.RgbLampBlock;
import com.djnightclub.block.RgbTorchBlock;
import com.djnightclub.block.RgbWallTorchBlock;
import com.djnightclub.block.SpeakerBlock;
import com.djnightclub.block.StrobeBlock;
import com.djnightclub.block.SubwooferBlock;
import com.djnightclub.block.TrussBlock;
import com.djnightclub.block.VentDuctBlock;
import com.djnightclub.block.VideoScreenBlock;
import com.djnightclub.block.VipGateBlock;
import com.djnightclub.block.VipPostBlock;
import com.djnightclub.block.WallFanBlock;
import com.djnightclub.block.WashLightBlock;
import com.djnightclub.platform.Platform;
import com.djnightclub.platform.Services;
import com.djnightclub.pyro.PyroType;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

public final class ModBlocks {
   public static final Platform.Registrar<Block> BLOCKS = Services.platform().registrar(Registries.BLOCK);
   public static final Supplier<DJTableBlock> DJ_TABLE = BLOCKS.register("dj_table", () -> {
      return new DJTableBlock(Properties.of().mapColor(MapColor.COLOR_BLACK).strength(2.5F, 6.0F).sound(SoundType.METAL).noOcclusion().lightLevel((s) -> {
         return s.getValue(DJTableBlock.PLAYING) ? 2 : 0;
      }));
   });
   public static final Supplier<RgbLampBlock> RGB_LAMP = BLOCKS.register("rgb_lamp", () -> {
      return new RgbLampBlock(lightProps(SoundType.GLASS).strength(0.6F).noOcclusion());
   });
   public static final Supplier<RgbTorchBlock> RGB_TORCH = BLOCKS.register("rgb_torch", () -> {
      return new RgbTorchBlock(lightProps(SoundType.LANTERN).noCollission().instabreak().pushReaction(PushReaction.DESTROY));
   });
   public static final Supplier<RgbWallTorchBlock> RGB_WALL_TORCH = BLOCKS.register("rgb_wall_torch", () -> {
      return new RgbWallTorchBlock(lightProps(SoundType.LANTERN).noCollission().instabreak().pushReaction(PushReaction.DESTROY).lootFrom(RGB_TORCH));
   });
   public static final Supplier<LightPanelBlock> LIGHT_PANEL = BLOCKS.register("light_panel", () -> {
      return new LightPanelBlock(lightProps(SoundType.GLASS).strength(0.6F).noOcclusion());
   });
   public static final Supplier<DiscoSpotlightBlock> DISCO_SPOTLIGHT = BLOCKS.register("disco_spotlight", () -> {
      return new DiscoSpotlightBlock(lightProps(SoundType.METAL).strength(1.5F).noOcclusion());
   });
   public static final Supplier<LightControllerBlock> LIGHT_CONTROLLER = BLOCKS.register("light_controller", () -> {
      return new LightControllerBlock(Properties.of().mapColor(MapColor.COLOR_BLACK).strength(2.0F, 6.0F).sound(SoundType.METAL).noOcclusion().lightLevel((s) -> {
         return 1;
      }));
   });
   public static final Supplier<LaserBlock> LASER = BLOCKS.register("laser", () -> {
      return new LaserBlock(lightProps(SoundType.METAL).strength(1.2F).noOcclusion());
   });
   public static final Supplier<FloorPadBlock> FLOOR_PAD = BLOCKS.register("floor_pad", () -> {
      return new FloorPadBlock(lightProps(SoundType.GLASS).strength(1.0F));
   });
   public static final Supplier<DiscoBallBlock> DISCO_BALL = BLOCKS.register("disco_ball", () -> {
      return new DiscoBallBlock(lightProps(SoundType.GLASS).strength(0.8F).noOcclusion());
   });
   public static final Supplier<PyroMachineBlock> SMOKE_MACHINE = BLOCKS.register("smoke_machine", () -> {
      return new PyroMachineBlock(PyroType.SMOKE, machineProps());
   });
   public static final Supplier<PyroMachineBlock> FLAME_MACHINE = BLOCKS.register("flame_machine", () -> {
      return new PyroMachineBlock(PyroType.FLAME, machineProps());
   });
   public static final Supplier<PyroMachineBlock> CONFETTI_MACHINE = BLOCKS.register("confetti_machine", () -> {
      return new PyroMachineBlock(PyroType.CONFETTI, machineProps());
   });
   public static final Supplier<PyroControllerBlock> PYRO_CONTROLLER = BLOCKS.register("pyro_controller", () -> {
      return new PyroControllerBlock(Properties.of().mapColor(MapColor.COLOR_BLACK).strength(2.0F, 6.0F).sound(SoundType.METAL).noOcclusion().lightLevel((s) -> {
         return 1;
      }));
   });
   public static final Supplier<TrussBlock> TRUSS = BLOCKS.register("truss", () -> {
      return new TrussBlock(Properties.of().mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops());
   });
   public static final Supplier<Block> DISCO_TILE = BLOCKS.register("disco_tile", () -> {
      return new Block(Properties.of().mapColor(MapColor.COLOR_BLACK).strength(1.5F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops());
   });
   public static final Supplier<Block> DISCO_TILE_CHECKER = BLOCKS.register("disco_tile_checker", () -> {
      return new Block(Properties.of().mapColor(MapColor.COLOR_BLACK).strength(1.5F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops());
   });
   public static final Supplier<Block> ACOUSTIC_PANEL = BLOCKS.register("acoustic_panel", () -> {
      return new Block(Properties.of().mapColor(MapColor.COLOR_GRAY).strength(0.8F).sound(SoundType.WOOL));
   });
   public static final Supplier<SlabBlock> ACOUSTIC_PANEL_SLAB = BLOCKS.register("acoustic_panel_slab", () -> {
      return new SlabBlock(Properties.of().mapColor(MapColor.COLOR_GRAY).strength(0.8F).sound(SoundType.WOOL));
   });
   public static final Supplier<StairBlock> ACOUSTIC_PANEL_STAIRS = BLOCKS.register("acoustic_panel_stairs", () -> {
      return new StairBlock(((Block)ACOUSTIC_PANEL.get()).defaultBlockState(), Properties.of().mapColor(MapColor.COLOR_GRAY).strength(0.8F).sound(SoundType.WOOL));
   });
   public static final Supplier<AcousticDoorBlock> ACOUSTIC_DOOR = BLOCKS.register("acoustic_door", () -> {
      return new AcousticDoorBlock(BlockSetType.OAK, Properties.of().mapColor(MapColor.COLOR_GRAY).strength(1.5F).sound(SoundType.WOOL).noOcclusion().pushReaction(PushReaction.DESTROY));
   });
   public static final Supplier<SpeakerBlock> SPEAKER = BLOCKS.register("speaker", () -> {
      return new SpeakerBlock(Properties.of().mapColor(MapColor.COLOR_BLACK).strength(2.0F, 6.0F).sound(SoundType.WOOD));
   });
   public static final Supplier<StrobeBlock> STROBE = BLOCKS.register("strobe", () -> {
      return new StrobeBlock(lightProps(SoundType.METAL).strength(1.2F).noOcclusion());
   });
   public static final Supplier<LedBarBlock> LED_BAR = BLOCKS.register("led_bar", () -> {
      return new LedBarBlock(lightProps(SoundType.GLASS).strength(0.6F).noOcclusion());
   });
   public static final Supplier<LedScreenBlock> LED_SCREEN = BLOCKS.register("led_screen", () -> {
      return new LedScreenBlock(lightProps(SoundType.GLASS).strength(1.0F).noOcclusion());
   });
   public static final Supplier<VideoScreenBlock> VIDEO_SCREEN = BLOCKS.register("video_screen", () -> {
      return new VideoScreenBlock(Properties.of().mapColor(MapColor.COLOR_BLACK).sound(SoundType.GLASS).strength(1.0F).noOcclusion().lightLevel((s) -> {
         return 3;
      }));
   });
   public static final Supplier<NeonSignBlock> NEON_SIGN = BLOCKS.register("neon_sign", () -> {
      return new NeonSignBlock(lightProps(SoundType.GLASS).strength(0.6F).noOcclusion());
   });
   public static final Supplier<WashLightBlock> WASH_LIGHT = BLOCKS.register("wash_light", () -> {
      return new WashLightBlock(lightProps(SoundType.METAL).strength(1.5F).noOcclusion());
   });
   public static final Supplier<BeatSensorBlock> BEAT_SENSOR = BLOCKS.register("beat_sensor", () -> {
      return new BeatSensorBlock(Properties.of().mapColor(MapColor.COLOR_BLACK).strength(1.5F, 6.0F).sound(SoundType.METAL));
   });
   public static final Supplier<PyroMachineBlock> SPARK_MACHINE = BLOCKS.register("spark_machine", () -> {
      return new PyroMachineBlock(PyroType.SPARKS, machineProps());
   });
   public static final Supplier<PyroMachineBlock> STREAMER_CANNON = BLOCKS.register("streamer_cannon", () -> {
      return new PyroMachineBlock(PyroType.STREAMER, machineProps());
   });
   public static final Supplier<PyroMachineBlock> BUBBLE_MACHINE = BLOCKS.register("bubble_machine", () -> {
      return new PyroMachineBlock(PyroType.BUBBLES, machineProps());
   });
   public static final Supplier<PyroMachineBlock> FOAM_CANNON = BLOCKS.register("foam_cannon", () -> {
      return new PyroMachineBlock(PyroType.FOAM, machineProps());
   });
   public static final Supplier<PyroMachineBlock> CO2_JET = BLOCKS.register("co2_jet", () -> {
      return new PyroMachineBlock(PyroType.CO2, machineProps());
   });
   public static final Supplier<PyroMachineBlock> FIREWORK_LAUNCHER = BLOCKS.register("firework_launcher", () -> {
      return new PyroMachineBlock(PyroType.FIREWORKS, machineProps());
   });
   public static final Supplier<BarCounterBlock> BAR_COUNTER = BLOCKS.register("bar_counter", () -> {
      return new BarCounterBlock(Properties.of().mapColor(MapColor.COLOR_BROWN).strength(2.0F, 3.0F).sound(SoundType.WOOD).noOcclusion());
   });
   public static final Supplier<CocktailShakerBlock> COCKTAIL_SHAKER = BLOCKS.register("cocktail_shaker", () -> {
      return new CocktailShakerBlock(Properties.of().mapColor(MapColor.WOOD).strength(1.5F).sound(SoundType.WOOD).noOcclusion());
   });
   public static final Supplier<BarStoolBlock> BAR_STOOL = BLOCKS.register("bar_stool", () -> {
      return new BarStoolBlock(Properties.of().mapColor(MapColor.METAL).strength(1.0F).sound(SoundType.METAL).noOcclusion());
   });
   public static final Supplier<VipPostBlock> VIP_POST = BLOCKS.register("vip_post", () -> {
      return new VipPostBlock(Properties.of().mapColor(MapColor.GOLD).strength(1.5F).sound(SoundType.METAL).noOcclusion());
   });
   public static final Supplier<SlabBlock> STAGE = BLOCKS.register("stage", () -> {
      return new SlabBlock(Properties.of().mapColor(MapColor.COLOR_BLACK).strength(2.0F, 6.0F).sound(SoundType.METAL));
   });
   public static final Supplier<SubwooferBlock> SUBWOOFER = BLOCKS.register("subwoofer", () -> {
      return new SubwooferBlock(Properties.of().mapColor(MapColor.COLOR_BLACK).strength(2.0F, 6.0F).sound(SoundType.WOOD));
   });
   public static final Supplier<FacingDecorBlock> DJ_BOOTH = BLOCKS.register("dj_booth", () -> {
      return new FacingDecorBlock(Properties.of().mapColor(MapColor.COLOR_BLACK).strength(2.0F, 6.0F).sound(SoundType.METAL).lightLevel((s) -> {
         return 4;
      }));
   });
   public static final Supplier<Block> STAGE_BLOCK = BLOCKS.register("stage_block", () -> {
      return new Block(Properties.of().mapColor(MapColor.COLOR_BLACK).strength(2.0F, 6.0F).sound(SoundType.METAL));
   });
   public static final Supplier<VipGateBlock> VIP_GATE = BLOCKS.register("vip_gate", () -> {
      return new VipGateBlock(Properties.of().mapColor(MapColor.GOLD).strength(1.5F).sound(SoundType.METAL).noOcclusion().pushReaction(PushReaction.BLOCK));
   });
   public static final Supplier<Block> POLISHED_NIGHTCLUB = BLOCKS.register("polished_nightclub", () -> {
      return new Block(polishedProps());
   });
   public static final Supplier<StairBlock> POLISHED_NIGHTCLUB_STAIRS = BLOCKS.register("polished_nightclub_stairs", () -> {
      return new StairBlock(((Block)POLISHED_NIGHTCLUB.get()).defaultBlockState(), polishedProps());
   });
   public static final Supplier<SlabBlock> POLISHED_NIGHTCLUB_SLAB = BLOCKS.register("polished_nightclub_slab", () -> {
      return new SlabBlock(polishedProps());
   });
   public static final Supplier<WallBlock> POLISHED_NIGHTCLUB_WALL = BLOCKS.register("polished_nightclub_wall", () -> {
      return new WallBlock(polishedProps().forceSolidOn());
   });
   public static final Supplier<Block> POLISHED_NIGHTCLUB_BRICKS = BLOCKS.register("polished_nightclub_bricks", () -> {
      return new Block(polishedProps());
   });
   public static final Supplier<StairBlock> POLISHED_NIGHTCLUB_BRICK_STAIRS = BLOCKS.register("polished_nightclub_brick_stairs", () -> {
      return new StairBlock(((Block)POLISHED_NIGHTCLUB_BRICKS.get()).defaultBlockState(), polishedProps());
   });
   public static final Supplier<SlabBlock> POLISHED_NIGHTCLUB_BRICK_SLAB = BLOCKS.register("polished_nightclub_brick_slab", () -> {
      return new SlabBlock(polishedProps());
   });
   public static final Supplier<WallBlock> POLISHED_NIGHTCLUB_BRICK_WALL = BLOCKS.register("polished_nightclub_brick_wall", () -> {
      return new WallBlock(polishedProps().forceSolidOn());
   });
   public static final Supplier<FacingSlabBlock> DJ_BOOTH_SLAB = BLOCKS.register("dj_booth_slab", () -> {
      return new FacingSlabBlock(Properties.of().mapColor(MapColor.COLOR_BLACK).strength(2.0F, 6.0F).sound(SoundType.METAL).lightLevel((s) -> {
         return 4;
      }));
   });
   public static final Supplier<VentDuctBlock> VENTILATION_DUCT = BLOCKS.register("ventilation_duct", () -> {
      return new VentDuctBlock(Properties.of().mapColor(MapColor.METAL).strength(2.0F, 6.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops());
   });
   public static final Supplier<VentDuctBlock> VENTILATION_DUCT_GRILLE = BLOCKS.register("ventilation_duct_grille", () -> {
      return new VentDuctBlock(Properties.of().mapColor(MapColor.METAL).strength(2.0F, 6.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops());
   });
   public static final Supplier<WallFanBlock> WALL_FAN = BLOCKS.register("wall_fan", () -> {
      return new WallFanBlock(Properties.of().mapColor(MapColor.METAL).strength(2.0F, 6.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops());
   });

   private ModBlocks() {
   }

   private static BlockBehaviour.Properties polishedProps() {
      return Properties.of().mapColor(MapColor.COLOR_BLACK).strength(1.5F, 6.0F).sound(SoundType.STONE).requiresCorrectToolForDrops();
   }

   private static BlockBehaviour.Properties machineProps() {
      return Properties.of().mapColor(MapColor.METAL).strength(2.5F, 6.0F).sound(SoundType.METAL);
   }

   private static BlockBehaviour.Properties lightProps(SoundType sound) {
      return Properties.of().mapColor(MapColor.METAL).sound(sound).lightLevel(LightBlockHelper::lightEmission);
   }
}
