package com.sammwy.retrocraftcinebloco;

import com.mojang.logging.LogUtils;
import com.sammwy.retrocraftcinebloco.chat.ChatManager;
import com.sammwy.retrocraftcinebloco.network.BridgeNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

@Mod(RetrocraftCineBlocoMod.MOD_ID)
public class RetrocraftCineBlocoMod {

    public static final String MOD_ID = "retrocraft_cinebloco";
    public static final Logger LOGGER = LogUtils.getLogger();

    public RetrocraftCineBlocoMod() {
        BridgeNetworking.register();
        MinecraftForge.EVENT_BUS.addListener(this::onServerStarted);
        MinecraftForge.EVENT_BUS.addListener(this::onServerStopped);
        MinecraftForge.EVENT_BUS.addListener(this::onPlayerLogin);
        LOGGER.info("[Retrocraft x CineBloco] Bridge Mod loaded! PeraOS Suite (PeraChat, PeraShop, PeraTrade, HashNet, EVO) initialized.");
    }

    private void onServerStarted(ServerStartedEvent event) {
        if (event.getServer() != null && event.getServer().overworld() != null) {
            ChatManager.get().ensureLoaded(event.getServer().overworld());
        }
    }

    private void onServerStopped(ServerStoppedEvent event) {
        ChatManager.get().clearCache();
        com.sammwy.retrocraftcinebloco.call.CallManager.get().clearAll();
    }

    private void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ChatManager.get().syncToPlayer(player);
        }
    }
}
