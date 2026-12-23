package com.djnightclub.client;

import com.djnightclub.DJNightclub;
import com.djnightclub.block.entity.ClientTrackedBlockEntities;
import com.djnightclub.client.audio.AudioEngine;
import com.djnightclub.client.audio.ClientAudioSync;
import com.djnightclub.client.audio.HeadphonesAudio;
import com.djnightclub.client.audio.RoomAcoustics;
import com.djnightclub.client.audio.SamplerSounds;
import com.djnightclub.client.audio.SessionRecorder;
import com.djnightclub.client.audio.VideoWaves;
import com.djnightclub.client.external.TrustedHosts;
import com.djnightclub.client.library.CoverArt;
import com.djnightclub.client.library.MusicLibrary;
import com.djnightclub.client.lighting.ColoredLightManager;
import com.djnightclub.client.lighting.ColoredLightPass;
import com.djnightclub.client.midi.MidiController;
import com.djnightclub.client.pyro.BubbleParticle;
import com.djnightclub.client.pyro.Co2Particle;
import com.djnightclub.client.pyro.ConfettiParticle;
import com.djnightclub.client.pyro.FoamParticle;
import com.djnightclub.client.pyro.SparkParticle;
import com.djnightclub.client.pyro.StageSmokeParticle;
import com.djnightclub.client.pyro.StreamerParticle;
import com.djnightclub.client.render.BeamRenderer;
import com.djnightclub.client.render.CocktailShakerRenderer;
import com.djnightclub.client.render.DJTableRenderer;
import com.djnightclub.client.render.FlameJetRenderer;
import com.djnightclub.client.render.HeadphonesLayer;
import com.djnightclub.client.render.LightBlockRenderer;
import com.djnightclub.client.render.NewLightRenderers;
import com.djnightclub.client.render.ShowLightRenderers;
import com.djnightclub.client.render.SpotlightRenderer;
import com.djnightclub.client.render.VideoScreenRenderer;
import com.djnightclub.client.render.WallFanRenderer;
import com.djnightclub.client.render.WorldOverlays;
import com.djnightclub.client.screen.ScreenImages;
import com.djnightclub.client.screen.ScreenVideos;
import com.djnightclub.client.share.ShareClient;
import com.djnightclub.compat.ShaderPacks;
import com.djnightclub.registry.ModBlockEntities;
import com.djnightclub.registry.ModEntities;
import com.djnightclub.registry.ModItems;
import com.djnightclub.registry.ModParticles;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.item.ItemColor;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FastColor.ARGB32;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

public final class ClientHooks {
   public static final List<EntityType<? extends LivingEntity>> HEADPHONE_WEARERS = List.of(EntityType.ARMOR_STAND, EntityType.ZOMBIE, EntityType.HUSK, EntityType.DROWNED, EntityType.SKELETON, EntityType.PIGLIN, EntityType.ZOMBIE_VILLAGER);
   private static boolean shaderNoticeShown;

   private ClientHooks() {
   }

   public static void addLayers(Iterable<? extends EntityRenderer<?>> renderers) {
      for(EntityRenderer<?> entityrenderer : renderers) {
         if (entityrenderer != null) {
            HeadphonesLayer.addTo(entityrenderer);
         }
      }

   }

   public static void registerItemColors(BiConsumer<ItemColor, ItemLike> r) {
      r.accept((ItemColor)(stack, layer) -> {
         return layer == 0 ? ModItems.getHeadphonesColor(stack) : -1;
      }, (ItemLike)ModItems.HEADPHONES.get());
      r.accept((ItemColor)(stack, tint) -> {
         return tint < 0 ? -1 : -16777216 | GlowSticks.color(stack, tint);
      }, (ItemLike)ModItems.GLOW_STICK.get());
   }

   public static void onClientSetup() {
      MusicLibrary musiclibrary = MusicLibrary.get();
      if (musiclibrary.ensureDirectory()) {
         DJNightclub.LOGGER.info("Carpeta de m\u00fasica de DJ Nightclub: {}", musiclibrary.directory());
         musiclibrary.refresh();
      }

   }

   public static void registerRenderers(ClientHooks.RendererRegistrar r) {
      r.register((BlockEntityType)ModBlockEntities.DJ_TABLE.get(), DJTableRenderer::new);
      r.registerEntity((EntityType)ModEntities.SEAT.get(), NoopRenderer::new);
      r.register((BlockEntityType)ModBlockEntities.COLORED_LIGHT.get(), LightBlockRenderer::new);
      r.register((BlockEntityType)ModBlockEntities.DISCO_SPOTLIGHT.get(), SpotlightRenderer::new);
      r.register((BlockEntityType)ModBlockEntities.LASER.get(), NewLightRenderers.Laser::new);
      r.register((BlockEntityType)ModBlockEntities.FLOOR_PAD.get(), NewLightRenderers.FloorPad::new);
      r.register((BlockEntityType)ModBlockEntities.DISCO_BALL.get(), NewLightRenderers.DiscoBall::new);
      r.register((BlockEntityType)ModBlockEntities.SPEAKER.get(), NewLightRenderers.Speaker::new);
      r.register((BlockEntityType)ModBlockEntities.COCKTAIL_SHAKER.get(), CocktailShakerRenderer::new);
      r.register((BlockEntityType)ModBlockEntities.PYRO_MACHINE.get(), FlameJetRenderer::new);
      r.register((BlockEntityType)ModBlockEntities.STROBE.get(), ShowLightRenderers.Strobe::new);
      r.register((BlockEntityType)ModBlockEntities.LED_BAR.get(), ShowLightRenderers.LedBar::new);
      r.register((BlockEntityType)ModBlockEntities.LED_SCREEN.get(), ShowLightRenderers.LedScreen::new);
      r.register((BlockEntityType)ModBlockEntities.VIDEO_SCREEN.get(), VideoScreenRenderer::new);
      r.register((BlockEntityType)ModBlockEntities.WALL_FAN.get(), WallFanRenderer::new);
      r.register((BlockEntityType)ModBlockEntities.NEON_SIGN.get(), ShowLightRenderers.NeonSign::new);
      r.register((BlockEntityType)ModBlockEntities.WASH_LIGHT.get(), ShowLightRenderers.Wash::new);
   }

   public static void registerParticles(ClientHooks.ParticleRegistrar r) {
      r.register((ParticleType)ModParticles.CONFETTI.get(), ConfettiParticle.Provider::new);
      r.register((ParticleType)ModParticles.STAGE_SMOKE.get(), StageSmokeParticle.Provider::new);
      r.register((ParticleType)ModParticles.SPARK.get(), SparkParticle.Provider::new);
      r.register((ParticleType)ModParticles.STREAMER.get(), StreamerParticle.Provider::new);
      r.register((ParticleType)ModParticles.BUBBLE.get(), BubbleParticle.Provider::new);
      r.register((ParticleType)ModParticles.FOAM.get(), FoamParticle.Provider::new);
      r.register((ParticleType)ModParticles.CO2.get(), Co2Particle.Provider::new);
   }

   public static void onResourcesReloaded() {
      HeadphonesAudio.onSoundReload();
      ColoredLightPass.destroy();
      SamplerSounds.clear();
   }

   public static void registerClientCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
      dispatcher.register((LiteralArgumentBuilder)Commands.literal("dj-nightclub-client").then(Commands.literal("allow").then(Commands.argument("servidor", StringArgumentType.word()).executes((ctx) -> {
         String s = StringArgumentType.getString(ctx, "servidor");
         TrustedHosts.trust(s);
         ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> {
            return Component.translatable("dj_nightclub.chat.url_allowed", new Object[]{s});
         }, false);
         return 1;
      }))));
   }

   public static void onClientTick() {
      ShareClient.tick();

      try {
         ClientAudioSync.tick();
      } catch (RuntimeException runtimeexception) {
         DJNightclub.LOGGER.error("Error sincronizando el audio de DJ Nightclub", runtimeexception);
      }

      AutoMix.tick();
      MidiController.tick();
      ClientQueue.tick();
      ScreenImages.tick();
      ScreenVideos.tick();
      SceneDropWatcher.tick();
      HeadphonesAudio.tick();
      RoomAcoustics.tick();
      VideoWaves.tick();
      SamplerSounds.tick();
      DevAutomation.onTick();
      shaderNotice();
   }

   private static void shaderNotice() {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.player == null) {
         shaderNoticeShown = false;
      } else if (!shaderNoticeShown && minecraft.player.tickCount >= 60 && ShaderPacks.active()) {
         shaderNoticeShown = true;
         minecraft.player.displayClientMessage(Component.translatable("dj_nightclub.message.shaders").withStyle(ChatFormatting.LIGHT_PURPLE), false);
      }
   }

   public static void afterSky(Camera camera, float partialTick) {
      ColoredLightManager.update(camera, partialTick);
   }

   public static void afterBlockEntities(Camera camera) {
      Quaternionf quaternionf = camera.rotation().conjugate(new Quaternionf());
      ColoredLightPass.render((new Matrix4f()).rotation(quaternionf));
   }

   public static void afterParticles(Camera camera, Frustum frustum) {
      BeamRenderer.render(camera, frustum);
      WorldOverlays.render(camera);
   }

   public static void beforeRenderLiving(LivingEntity entity, PoseStack pose) {
      VillagerDance.beforeRender(entity, pose);
      PartyDeform.beforeRender(entity, pose);
   }

   public static void onLogout() {
      VideoWaves.onLogout();
      HeadphonesAudio.reset();
      VillagerDance.clear();
      AutoMix.clear();
      CoverArt.clear();
      ScreenImages.clear();
      ScreenVideos.clear();
      ClientQueue.clear();
      SessionRecorder.stopAll();
      AudioEngine.get().releaseAll();
      ClientTrackedBlockEntities.clear();
      ColoredLightManager.clear();
      WorldOverlays.clear();
      PartyDeform.clear();
      ShareClient.clear();
   }

   public static void onShutdown() {
      VideoWaves.save();
      MidiController.shutdown();
      SessionRecorder.stopAll();
      AudioEngine.get().shutdown();
   }

   public interface ParticleRegistrar {
      <T extends ParticleOptions> void register(ParticleType<T> var1, ParticleEngine.SpriteParticleRegistration<T> var2);
   }

   public interface RendererRegistrar {
      <T extends BlockEntity> void register(BlockEntityType<? extends T> var1, BlockEntityRendererProvider<T> var2);

      <E extends Entity> void registerEntity(EntityType<? extends E> var1, EntityRendererProvider<E> var2);
   }
}
