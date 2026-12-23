package com.sammwy.retrocraftcinebloco.client;

import com.sammwy.retrocraftcinebloco.RetrocraftCineBlocoMod;
import com.sammwy.retrocraftcinebloco.client.hud.DynamicIslandHud;
import com.sammwy.retrocraftcinebloco.client.peraos.PeraEvoApp;
import com.sammwy.retrocraftcinebloco.client.render.CineBlocoArcadeRenderer;
import dev.cinebloco.CBRegistry;
import dev.cinebloco.client.peraos.PeraOS;
import dev.cinebloco.client.peraos.Tela;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(modid = RetrocraftCineBlocoMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class BridgeClientEvents {

    private BridgeClientEvents() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        // Register our wrapper BlockEntityRenderer after CineBloco so we render both CineBloco's native
        // 3D models/videos AND Retrocraft's live 60 FPS Arcade streams + EVO Scoreboards!
        event.registerBlockEntityRenderer(CBRegistry.SCREEN_BE.get(), CineBlocoArcadeRenderer::new);
    }

    @SubscribeEvent
    public static void onRegisterGuiOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("dynamic_island", DynamicIslandHud::render);
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            try {
                // Register Dynamic Island & PeraPhone Call client tick, logout cleanup & over-screen iOS banner listeners on Forge bus
                MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent e) -> {
                    if (e.phase == TickEvent.Phase.END) {
                        DynamicIslandHud.tick();
                        com.sammwy.retrocraftcinebloco.client.call.CallClientManager.get().tickClient();
                    }
                });
                MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut e) -> {
                    com.sammwy.retrocraftcinebloco.client.call.CallClientManager.get().resetOnLogout();
                });
                MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.ScreenEvent.Render.Post e) -> {
                    DynamicIslandHud.renderOverScreen(e.getGuiGraphics(), e.getPartialTick(), e.getScreen().width, e.getScreen().height);
                });

                for (Tela.Modelo modelo : new Tela.Modelo[]{Tela.Modelo.CELULAR, Tela.Modelo.TABLET}) {
                    PeraOS os = PeraOS.de(modelo);
                    if (os != null) {
                        if (os.app("evo") == null) {
                            os.registrar(new PeraEvoApp());
                        }
                        Field f = PeraOS.class.getDeclaredField("grade");
                        f.setAccessible(true);
                        @SuppressWarnings("unchecked")
                        List<String> list = (List<String>) f.get(os);
                        if (list != null && !list.contains("evo")) {
                            List<String> updated = new ArrayList<>(list);
                            updated.add("evo");
                            f.set(os, updated);
                        }
                    }
                }
                RetrocraftCineBlocoMod.LOGGER.info("[Retrocraft x CineBloco] Native Torneo EVO App & Dynamic Island HUD registered!");
            } catch (Throwable t) {
                RetrocraftCineBlocoMod.LOGGER.error("Failed to register Torneo EVO App into PeraOS: ", t);
            }
        });
    }
}
