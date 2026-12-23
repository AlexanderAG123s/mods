package com.djnightclub.registry;

import com.djnightclub.block.entity.BeatSensorBlockEntity;
import com.djnightclub.block.entity.CocktailShakerBlockEntity;
import com.djnightclub.block.entity.ColoredLightBlockEntity;
import com.djnightclub.block.entity.DJTableBlockEntity;
import com.djnightclub.block.entity.DiscoBallBlockEntity;
import com.djnightclub.block.entity.DiscoSpotlightBlockEntity;
import com.djnightclub.block.entity.FloorPadBlockEntity;
import com.djnightclub.block.entity.LaserBlockEntity;
import com.djnightclub.block.entity.LedBarBlockEntity;
import com.djnightclub.block.entity.LedScreenBlockEntity;
import com.djnightclub.block.entity.LightControllerBlockEntity;
import com.djnightclub.block.entity.NeonSignBlockEntity;
import com.djnightclub.block.entity.PyroControllerBlockEntity;
import com.djnightclub.block.entity.PyroMachineBlockEntity;
import com.djnightclub.block.entity.SpeakerBlockEntity;
import com.djnightclub.block.entity.StrobeBlockEntity;
import com.djnightclub.block.entity.VideoScreenBlockEntity;
import com.djnightclub.block.entity.WallFanBlockEntity;
import com.djnightclub.block.entity.WashLightBlockEntity;
import com.djnightclub.platform.Platform;
import com.djnightclub.platform.Services;
import com.mojang.datafixers.types.Type;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityType.Builder;

public final class ModBlockEntities {
   public static final Platform.Registrar<BlockEntityType<?>> BLOCK_ENTITIES = Services.platform().registrar(Registries.BLOCK_ENTITY_TYPE);
   public static final Supplier<BlockEntityType<DJTableBlockEntity>> DJ_TABLE = BLOCK_ENTITIES.register("dj_table", () -> {
      return Builder.of(DJTableBlockEntity::new, new Block[]{(Block)ModBlocks.DJ_TABLE.get()}).build((Type)null);
   });
   public static final Supplier<BlockEntityType<ColoredLightBlockEntity>> COLORED_LIGHT = BLOCK_ENTITIES.register("colored_light", () -> {
      return Builder.of(ColoredLightBlockEntity::new, new Block[]{(Block)ModBlocks.RGB_LAMP.get(), (Block)ModBlocks.RGB_TORCH.get(), (Block)ModBlocks.RGB_WALL_TORCH.get(), (Block)ModBlocks.LIGHT_PANEL.get()}).build((Type)null);
   });
   public static final Supplier<BlockEntityType<DiscoSpotlightBlockEntity>> DISCO_SPOTLIGHT = BLOCK_ENTITIES.register("disco_spotlight", () -> {
      return Builder.of(DiscoSpotlightBlockEntity::new, new Block[]{(Block)ModBlocks.DISCO_SPOTLIGHT.get()}).build((Type)null);
   });
   public static final Supplier<BlockEntityType<LaserBlockEntity>> LASER = BLOCK_ENTITIES.register("laser", () -> {
      return Builder.of(LaserBlockEntity::new, new Block[]{(Block)ModBlocks.LASER.get()}).build((Type)null);
   });
   public static final Supplier<BlockEntityType<FloorPadBlockEntity>> FLOOR_PAD = BLOCK_ENTITIES.register("floor_pad", () -> {
      return Builder.of(FloorPadBlockEntity::new, new Block[]{(Block)ModBlocks.FLOOR_PAD.get()}).build((Type)null);
   });
   public static final Supplier<BlockEntityType<DiscoBallBlockEntity>> DISCO_BALL = BLOCK_ENTITIES.register("disco_ball", () -> {
      return Builder.of(DiscoBallBlockEntity::new, new Block[]{(Block)ModBlocks.DISCO_BALL.get()}).build((Type)null);
   });
   public static final Supplier<BlockEntityType<PyroMachineBlockEntity>> PYRO_MACHINE = BLOCK_ENTITIES.register("pyro_machine", () -> {
      return Builder.of(PyroMachineBlockEntity::new, new Block[]{(Block)ModBlocks.SMOKE_MACHINE.get(), (Block)ModBlocks.FLAME_MACHINE.get(), (Block)ModBlocks.CONFETTI_MACHINE.get(), (Block)ModBlocks.SPARK_MACHINE.get(), (Block)ModBlocks.STREAMER_CANNON.get(), (Block)ModBlocks.BUBBLE_MACHINE.get(), (Block)ModBlocks.FOAM_CANNON.get(), (Block)ModBlocks.CO2_JET.get(), (Block)ModBlocks.FIREWORK_LAUNCHER.get()}).build((Type)null);
   });
   public static final Supplier<BlockEntityType<PyroControllerBlockEntity>> PYRO_CONTROLLER = BLOCK_ENTITIES.register("pyro_controller", () -> {
      return Builder.of(PyroControllerBlockEntity::new, new Block[]{(Block)ModBlocks.PYRO_CONTROLLER.get()}).build((Type)null);
   });
   public static final Supplier<BlockEntityType<CocktailShakerBlockEntity>> COCKTAIL_SHAKER = BLOCK_ENTITIES.register("cocktail_shaker", () -> {
      return Builder.of(CocktailShakerBlockEntity::new, new Block[]{(Block)ModBlocks.COCKTAIL_SHAKER.get()}).build((Type)null);
   });
   public static final Supplier<BlockEntityType<SpeakerBlockEntity>> SPEAKER = BLOCK_ENTITIES.register("speaker", () -> {
      return Builder.of(SpeakerBlockEntity::new, new Block[]{(Block)ModBlocks.SPEAKER.get(), (Block)ModBlocks.SUBWOOFER.get()}).build((Type)null);
   });
   public static final Supplier<BlockEntityType<LightControllerBlockEntity>> LIGHT_CONTROLLER = BLOCK_ENTITIES.register("light_controller", () -> {
      return Builder.of(LightControllerBlockEntity::new, new Block[]{(Block)ModBlocks.LIGHT_CONTROLLER.get()}).build((Type)null);
   });
   public static final Supplier<BlockEntityType<StrobeBlockEntity>> STROBE = BLOCK_ENTITIES.register("strobe", () -> {
      return Builder.of(StrobeBlockEntity::new, new Block[]{(Block)ModBlocks.STROBE.get()}).build((Type)null);
   });
   public static final Supplier<BlockEntityType<LedBarBlockEntity>> LED_BAR = BLOCK_ENTITIES.register("led_bar", () -> {
      return Builder.of(LedBarBlockEntity::new, new Block[]{(Block)ModBlocks.LED_BAR.get()}).build((Type)null);
   });
   public static final Supplier<BlockEntityType<LedScreenBlockEntity>> LED_SCREEN = BLOCK_ENTITIES.register("led_screen", () -> {
      return Builder.of(LedScreenBlockEntity::new, new Block[]{(Block)ModBlocks.LED_SCREEN.get()}).build((Type)null);
   });
   public static final Supplier<BlockEntityType<WallFanBlockEntity>> WALL_FAN = BLOCK_ENTITIES.register("wall_fan", () -> {
      return Builder.of(WallFanBlockEntity::new, new Block[]{(Block)ModBlocks.WALL_FAN.get()}).build((Type)null);
   });
   public static final Supplier<BlockEntityType<VideoScreenBlockEntity>> VIDEO_SCREEN = BLOCK_ENTITIES.register("video_screen", () -> {
      return Builder.of(VideoScreenBlockEntity::new, new Block[]{(Block)ModBlocks.VIDEO_SCREEN.get()}).build((Type)null);
   });
   public static final Supplier<BlockEntityType<NeonSignBlockEntity>> NEON_SIGN = BLOCK_ENTITIES.register("neon_sign", () -> {
      return Builder.of(NeonSignBlockEntity::new, new Block[]{(Block)ModBlocks.NEON_SIGN.get()}).build((Type)null);
   });
   public static final Supplier<BlockEntityType<WashLightBlockEntity>> WASH_LIGHT = BLOCK_ENTITIES.register("wash_light", () -> {
      return Builder.of(WashLightBlockEntity::new, new Block[]{(Block)ModBlocks.WASH_LIGHT.get()}).build((Type)null);
   });
   public static final Supplier<BlockEntityType<BeatSensorBlockEntity>> BEAT_SENSOR = BLOCK_ENTITIES.register("beat_sensor", () -> {
      return Builder.of(BeatSensorBlockEntity::new, new Block[]{(Block)ModBlocks.BEAT_SENSOR.get()}).build((Type)null);
   });

   private ModBlockEntities() {
   }
}
