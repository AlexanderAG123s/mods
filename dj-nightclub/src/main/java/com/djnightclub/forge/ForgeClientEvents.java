package com.djnightclub.forge;

import com.djnightclub.DJNightclub;
import com.djnightclub.client.ClientHooks;
import com.djnightclub.client.ScreenShake;
import com.djnightclub.client.render.ScreenRenderTypes;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.event.GameShuttingDownEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

public final class ForgeClientEvents {
   private ForgeClientEvents() {
   }

   @EventBusSubscriber(
      modid = "dj_nightclub",
      bus = Bus.FORGE,
      value = {Dist.CLIENT}
   )
   public static final class ForgeBus {
      private ForgeBus() {
      }

      @SubscribeEvent
      public static void registerClientCommands(RegisterClientCommandsEvent event) {
         ClientHooks.registerClientCommands(event.getDispatcher());
      }

      @SubscribeEvent
      public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
         float[] afloat = ScreenShake.offset();
         if (afloat[0] != 0.0F || afloat[1] != 0.0F) {
            event.setYaw(event.getYaw() + afloat[0]);
            event.setPitch(event.getPitch() + afloat[1]);
         }
      }

      @SubscribeEvent
      public static void onClientTick(TickEvent.ClientTickEvent event) {
         if (event.phase == TickEvent.Phase.END) {
            ClientHooks.onClientTick();
         }
      }

      @SubscribeEvent
      public static void onRenderStage(RenderLevelStageEvent event) {
         RenderLevelStageEvent.Stage stage = event.getStage();
         if (stage == Stage.AFTER_SKY) {
            ClientHooks.afterSky(event.getCamera(), event.getPartialTick());
         } else if (stage == Stage.AFTER_BLOCK_ENTITIES) {
            ClientHooks.afterBlockEntities(event.getCamera());
         } else if (stage == Stage.AFTER_PARTICLES) {
            ClientHooks.afterParticles(event.getCamera(), event.getFrustum());
         }
      }

      @SubscribeEvent
      public static void onRenderLiving(RenderLivingEvent.Pre<?, ?> event) {
         ClientHooks.beforeRenderLiving(event.getEntity(), event.getPoseStack());
      }

      @SubscribeEvent
      public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
         ClientHooks.onLogout();
      }

      @SubscribeEvent
      public static void onShutdown(GameShuttingDownEvent event) {
         ClientHooks.onShutdown();
      }
   }

   @EventBusSubscriber(
      modid = "dj_nightclub",
      bus = Bus.MOD,
      value = {Dist.CLIENT}
   )
   public static final class ModBus {
      private ModBus() {
      }

      @SubscribeEvent
      public static void onClientSetup(FMLClientSetupEvent event) {
         ClientHooks.onClientSetup();
      }

      @SubscribeEvent
      public static void registerRenderers(final EntityRenderersEvent.RegisterRenderers event) {
         ClientHooks.registerRenderers(new ClientHooks.RendererRegistrar() {
            public <T extends BlockEntity> void register(BlockEntityType<? extends T> type, BlockEntityRendererProvider<T> provider) {
               event.registerBlockEntityRenderer(type, provider);
            }

            public <E extends Entity> void registerEntity(EntityType<? extends E> type, EntityRendererProvider<E> provider) {
               event.registerEntityRenderer(type, provider);
            }
         });
      }

      @SubscribeEvent
      public static void registerShaders(RegisterShadersEvent event) {
         try {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), DJNightclub.id("screen_chroma"), DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP), (s) -> {
               ScreenRenderTypes.chromaShader = s;
            });
         } catch (IOException ioexception) {
            DJNightclub.LOGGER.warn("No se pudo cargar el shader del croma: {}", ioexception.toString());
         }
      }

      @SubscribeEvent
      public static void addLayers(EntityRenderersEvent.AddLayers event) {
         List<EntityRenderer<?>> list = new ArrayList<>();

         for(String skin : event.getSkins()) {
            EntityRenderer<?> renderer = event.getSkin(skin);
            if (renderer != null) {
               list.add(renderer);
            }
         }

         for(EntityType<? extends LivingEntity> entitytype : ClientHooks.HEADPHONE_WEARERS) {
            EntityRenderer<?> renderer = event.getRenderer(entitytype);
            if (renderer != null) {
               list.add(renderer);
            }
         }

         ClientHooks.addLayers(list);
      }

      @SubscribeEvent
      public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
         ClientHooks.registerItemColors((color, item) -> {
            event.register(color, new ItemLike[]{item});
         });
      }

      @SubscribeEvent
      public static void registerParticles(final RegisterParticleProvidersEvent event) {
         ClientHooks.registerParticles(new ClientHooks.ParticleRegistrar() {
            public <T extends ParticleOptions> void register(ParticleType<T> type, ParticleEngine.SpriteParticleRegistration<T> provider) {
               event.registerSpriteSet(type, provider);
            }
         });
      }

      @SubscribeEvent
      public static void registerReloadListeners(RegisterClientReloadListenersEvent event) {
         event.registerReloadListener((ResourceManagerReloadListener)(rm) -> {
            ClientHooks.onResourcesReloaded();
         });
      }
   }
}
