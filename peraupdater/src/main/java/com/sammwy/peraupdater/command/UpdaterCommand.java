package com.sammwy.peraupdater.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.sammwy.peraupdater.UpdaterConfig;
import com.sammwy.peraupdater.UpdaterEngine;
import com.sammwy.peraupdater.network.UpdatePushPacket;
import com.sammwy.peraupdater.network.UpdaterNetworking;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.loading.FMLPaths;

import java.nio.file.Path;

/**
 * Server-side /peraupdate command for pushing updates to players and generating manifests.
 */
public final class UpdaterCommand {

    private UpdaterCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("peraupdate")
                .then(Commands.literal("status")
                        .executes(ctx -> showStatus(ctx.getSource()))
                )
                .then(Commands.literal("seturl")
                        .requires(src -> src.hasPermission(2))
                        .then(Commands.argument("url", StringArgumentType.greedyString())
                                .executes(ctx -> setUrl(ctx.getSource(), StringArgumentType.getString(ctx, "url")))
                        )
                )
                .then(Commands.literal("push")
                        .requires(src -> src.hasPermission(2))
                        .executes(ctx -> pushToAll(ctx.getSource(), UpdaterConfig.get().manifestUrl))
                        .then(Commands.argument("url", StringArgumentType.greedyString())
                                .executes(ctx -> {
                                    String url = StringArgumentType.getString(ctx, "url").trim();
                                    UpdaterConfig cfg = UpdaterConfig.get();
                                    cfg.manifestUrl = url;
                                    cfg.save();
                                    return pushToAll(ctx.getSource(), url);
                                })
                        )
                )
                .then(Commands.literal("generate")
                        .requires(src -> src.hasPermission(2))
                        .then(Commands.argument("packVersion", StringArgumentType.word())
                                .then(Commands.argument("baseUrl", StringArgumentType.greedyString())
                                        .executes(ctx -> generateManifest(
                                                ctx.getSource(),
                                                StringArgumentType.getString(ctx, "packVersion"),
                                                StringArgumentType.getString(ctx, "baseUrl")
                                        ))
                                )
                        )
                )
        );
    }

    private static int showStatus(CommandSourceStack src) {
        UpdaterConfig cfg = UpdaterConfig.get();
        String url = cfg.manifestUrl.isBlank() ? "(no configurada)" : cfg.manifestUrl;
        src.sendSuccess(() -> Component.literal("§b[PeraUpdater] §fManifest URL: §e" + url), false);
        return 1;
    }

    private static int setUrl(CommandSourceStack src, String url) {
        UpdaterConfig cfg = UpdaterConfig.get();
        cfg.manifestUrl = url.trim();
        cfg.save();
        src.sendSuccess(() -> Component.literal("§a[PeraUpdater] §fURL guardada en config/peraupdater.json: §e" + cfg.manifestUrl), true);
        return 1;
    }

    private static int pushToAll(CommandSourceStack src, String url) {
        if (url == null || url.isBlank()) {
            src.sendFailure(Component.literal("§c[PeraUpdater] Primero configura la URL con /peraupdate seturl <url> o usa /peraupdate push <url>."));
            return 0;
        }
        MinecraftServer server = src.getServer();
        int count = 0;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            UpdaterNetworking.sendToPlayer(new UpdatePushPacket(url.trim(), true), player);
            player.displayClientMessage(Component.literal("§b[PeraUpdater] §fEl administrador lanzo una actualizacion de mods. Revisando cambios..."), false);
            count++;
        }
        final int sent = count;
        src.sendSuccess(() -> Component.literal("§a[PeraUpdater] §fActualizacion enviada a §e" + sent + " §fjugadores conectados."), true);
        return 1;
    }

    private static int generateManifest(CommandSourceStack src, String packVersion, String baseUrl) {
        try {
            Path modsDir = UpdaterEngine.getModsDir();
            Path out = FMLPaths.GAMEDIR.get().resolve("peraupdater-manifest.json");
            int total = UpdaterEngine.generateManifestFromMods(modsDir, out, baseUrl, packVersion,
                    "Actualizacion v" + packVersion + " del servidor.");
            src.sendSuccess(() -> Component.literal("§a[PeraUpdater] §fManifest generado con §e" + total
                    + " mods §fen: §b" + out.toAbsolutePath()), true);
            return 1;
        } catch (Exception e) {
            src.sendFailure(Component.literal("§c[PeraUpdater] Error generando manifest: " + e.getMessage()));
            return 0;
        }
    }
}
