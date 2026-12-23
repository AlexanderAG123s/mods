package com.sammwy.peraupdater.client;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.sammwy.peraupdater.PeraUpdaterMod;
import com.sammwy.peraupdater.UpdaterConfig;
import com.sammwy.peraupdater.UpdaterEngine;
import com.sammwy.peraupdater.UpdaterModels.UpdatePlan;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Client-side integration: Title Screen auto-check & button, server-push handler,
 * and /modupdate client command.
 */
@Mod.EventBusSubscriber(modid = PeraUpdaterMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class UpdaterClientEvents {

    private static final AtomicBoolean LAUNCH_CHECKED = new AtomicBoolean(false);

    private UpdaterClientEvents() {}

    @SubscribeEvent
    public static void onTitleScreenInit(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof TitleScreen titleScreen)) return;

        UpdatePlan existing = UpdaterEngine.getLatestPlan();
        boolean hasPending = existing != null && existing.hasChanges();
        String label = UpdaterEngine.isStagedReady()
                ? "Aplicar Update"
                : (hasPending ? "Update Disponible (" + existing.changes.size() + ")" : "PeraUpdater");

        int btnW = hasPending ? 124 : 84;
        Button btn = Button.builder(Component.literal(label), b ->
                Minecraft.getInstance().setScreen(new UpdateScreen(titleScreen, UpdaterEngine.getLatestPlan()))
        ).bounds(titleScreen.width - btnW - 8, 8, btnW, 20).build();
        event.addListener(btn);

        // One-shot background check on game launch
        if (LAUNCH_CHECKED.compareAndSet(false, true)) {
            UpdaterConfig cfg = UpdaterConfig.get();
            if (cfg.autoCheckOnLaunch && cfg.manifestUrl != null && !cfg.manifestUrl.isBlank()) {
                checkAsync(cfg.manifestUrl, false);
            }
        }
    }

    @SubscribeEvent
    public static void onRegisterClientCommands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("modupdate")
                .executes(ctx -> {
                    Minecraft mc = Minecraft.getInstance();
                    mc.execute(() -> mc.setScreen(new UpdateScreen(mc.screen, UpdaterEngine.getLatestPlan())));
                    return 1;
                })
                .then(Commands.literal("check")
                        .executes(ctx -> {
                            String url = UpdaterConfig.get().manifestUrl;
                            if (url == null || url.isBlank()) {
                                if (Minecraft.getInstance().player != null) {
                                    Minecraft.getInstance().player.displayClientMessage(
                                            Component.literal("§c[PeraUpdater] Sin URL configurada. Usa /modupdate url <url>."), false);
                                }
                                return 0;
                            }
                            checkAsync(url, true);
                            return 1;
                        })
                )
                .then(Commands.literal("url")
                        .then(Commands.argument("manifestUrl", StringArgumentType.greedyString())
                                .executes(ctx -> {
                                    String url = StringArgumentType.getString(ctx, "manifestUrl").trim();
                                    UpdaterConfig cfg = UpdaterConfig.get();
                                    cfg.manifestUrl = url;
                                    cfg.save();
                                    checkAsync(url, true);
                                    return 1;
                                })
                        )
                )
        );
    }

    public static void handleServerPush(String manifestUrl, boolean forceOpenScreen) {
        if (manifestUrl == null || manifestUrl.isBlank()) return;
        UpdaterConfig cfg = UpdaterConfig.get();
        if (!manifestUrl.equals(cfg.manifestUrl)) {
            cfg.manifestUrl = manifestUrl.trim();
            cfg.save();
        }
        if (forceOpenScreen || cfg.autoCheckOnServerJoin) {
            checkAsync(cfg.manifestUrl, forceOpenScreen);
        }
    }

    private static void checkAsync(String url, boolean openEvenIfUpToDate) {
        Thread t = new Thread(() -> {
            try {
                UpdatePlan plan = UpdaterEngine.fetchAndPlan(url);
                Minecraft mc = Minecraft.getInstance();
                if (plan.hasChanges() || openEvenIfUpToDate) {
                    mc.execute(() -> {
                        if (plan.hasChanges() || openEvenIfUpToDate) {
                            mc.setScreen(new UpdateScreen(mc.screen, plan));
                        }
                    });
                }
            } catch (Exception e) {
                PeraUpdaterMod.LOGGER.warn("[PeraUpdater] Auto-check failed: {}", e.getMessage());
                if (openEvenIfUpToDate) {
                    Minecraft mc = Minecraft.getInstance();
                    mc.execute(() -> {
                        if (mc.player != null) {
                            mc.player.displayClientMessage(
                                    Component.literal("§c[PeraUpdater] Error revisando update: " + e.getMessage()), false);
                        }
                    });
                }
            }
        }, "PeraUpdater-AsyncCheck");
        t.setDaemon(true);
        t.start();
    }
}
