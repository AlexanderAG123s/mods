package com.sammwy.peraupdater;

import com.mojang.logging.LogUtils;
import com.sammwy.peraupdater.command.UpdaterCommand;
import com.sammwy.peraupdater.network.UpdatePushPacket;
import com.sammwy.peraupdater.network.UpdaterNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

@Mod(PeraUpdaterMod.MOD_ID)
public class PeraUpdaterMod {

    public static final String MOD_ID = "peraupdater";
    public static final Logger LOGGER = LogUtils.getLogger();

    public PeraUpdaterMod() {
        UpdaterConfig.load();
        UpdaterNetworking.register();
        MinecraftForge.EVENT_BUS.addListener(this::onRegisterCommands);
        MinecraftForge.EVENT_BUS.addListener(this::onPlayerLogin);
        LOGGER.info("[PeraUpdater] Mod initialized. Ready for automatic mod updates and safe JAR replacement.");
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        UpdaterCommand.register(event.getDispatcher());
    }

    private void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            UpdaterConfig cfg = UpdaterConfig.get();
            if (cfg.manifestUrl != null && !cfg.manifestUrl.isBlank()) {
                UpdaterNetworking.sendToPlayer(new UpdatePushPacket(cfg.manifestUrl, false), player);
            }
        }
    }
}
