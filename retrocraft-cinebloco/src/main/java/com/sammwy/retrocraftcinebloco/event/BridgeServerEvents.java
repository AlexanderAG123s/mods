package com.sammwy.retrocraftcinebloco.event;

import com.sammwy.retrocraft.RetrocraftMod;
import com.sammwy.retrocraft.content.block.entity.TVBlockEntity;
import com.sammwy.retrocraftcinebloco.RetrocraftCineBlocoMod;
import com.sammwy.retrocraftcinebloco.link.CineBlocoLinkManager;
import com.sammwy.retrocraftcinebloco.network.BridgeNetworking;
import com.sammwy.retrocraftcinebloco.network.SyncScreenLinkPacket;
import com.sammwy.retrocraftcinebloco.tournament.EvoAdminRegistry;
import com.sammwy.retrocraftcinebloco.tournament.EvoCommand;
import com.sammwy.retrocraftcinebloco.tournament.TournamentRegistry;
import dev.cinebloco.CBRegistry;
import dev.cinebloco.block.ScreenBlock;
import dev.cinebloco.block.ScreenBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import com.sammwy.retrocraftcinebloco.crypto.CryptoEngine;
import com.sammwy.retrocraftcinebloco.crypto.MiningHardwareBridge;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ChunkWatchEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

@Mod.EventBusSubscriber(modid = RetrocraftCineBlocoMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BridgeServerEvents {

    private BridgeServerEvents() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        EvoCommand.register(event.getDispatcher());
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.getServer() != null) {
            CryptoEngine.get().tickServer(event.getServer());
            com.sammwy.retrocraftcinebloco.shop.ShopManager.get().tickServer(event.getServer());
            com.sammwy.retrocraftcinebloco.call.CallManager.get().tickServer(event.getServer());
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            TournamentRegistry.get().syncToPlayer(player);
            EvoAdminRegistry.get().syncToPlayer(player);
            com.sammwy.retrocraftcinebloco.chat.ChatManager.get().syncToPlayer(player);
            CryptoEngine.get().syncToPlayer(player);
            com.sammwy.retrocraftcinebloco.shop.ShopManager.get().syncToPlayer(player);
            com.sammwy.retrocraftcinebloco.call.CallManager.get().onPlayerJoin(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            com.sammwy.retrocraftcinebloco.call.CallManager.get().onPlayerDisconnect(player);
        }
    }

    @SubscribeEvent
    public static void onBlockPlaced(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getLevel() instanceof Level level) {
            BlockEntity be = MiningHardwareBridge.resolveMiningBlockEntity(level, event.getPos());
            if (be != null) {
                BlockPos masterPos = be.getBlockPos();
                CryptoEngine.get().registerRack(player.getUUID(), MiningHardwareBridge.dimensionId(level), masterPos);
                player.displayClientMessage(
                        Component.literal("§a[HashNet] §fEquipo de mineria registrado en §bPeraTrade§f. Conectalo a energia FE e instala Servidores/GPUs."),
                        true
                );
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) return;

        if (MiningHardwareBridge.onRightClickMiningBlock(event)) {
            return;
        }

        Level level = event.getLevel();
        BlockPos pos = event.getPos();

        // Enforce Stage Lock on Retrocraft Arcades within 24 blocks of a locked CineBloco Tournament Screen
        if (level.getBlockEntity(pos) instanceof com.sammwy.retrocraft.content.block.entity.ConsoleBlockEntity) {
            ScreenBlockEntity cineScreen = CineBlocoLinkManager.findNearestCineBlocoScreen(level, pos, CineBlocoLinkManager.MAX_BROADCAST_RADIUS);
            if (cineScreen != null && !level.isClientSide()) {
                CineBlocoLinkManager.ScreenLinkConfig cfg = CineBlocoLinkManager.getServerConfig(cineScreen);
                if (cfg.stageLocked && !event.getEntity().hasPermissions(2)) {
                    String pName = event.getEntity().getGameProfile().getName();
                    boolean allowed = pName.equalsIgnoreCase(cfg.matchP1) || pName.equalsIgnoreCase(cfg.matchP2);
                    if (!allowed) {
                        event.getEntity().displayClientMessage(
                                Component.literal("§c🔒 [TORNEO EVO - CINEBLOCO] Escenario bloqueado. Turno actual: §e"
                                        + (cfg.matchP1.isEmpty() ? "1P" : cfg.matchP1) + " §7vs §e" + (cfg.matchP2.isEmpty() ? "2P" : cfg.matchP2)),
                                true
                        );
                        event.setCancellationResult(InteractionResult.FAIL);
                        event.setCanceled(true);
                        return;
                    }
                }
            }
        }

        ScreenBlockEntity master = CineBlocoLinkManager.resolveMasterScreen(level, pos);
        if (master == null || !master.type().hasScreen()) return;

        ItemStack held = event.getItemStack();
        ResourceLocation itemKey = ForgeRegistries.ITEMS.getKey(held.getItem());
        boolean holdingRetrocraftItem = itemKey != null && RetrocraftMod.MOD_ID.equals(itemKey.getNamespace());

        // Avoid interfering when the player is Shift-placing another CineBloco screen block to build a multi-block wall
        if (held.getItem() instanceof net.minecraft.world.item.BlockItem bi && bi.getBlock() instanceof ScreenBlock) {
            return;
        }

        // Shift + Right-Click on any CineBloco screen (or Right-Click with a Retrocraft cartridge/controller)
        // opens the Retrocraft <-> CineBloco Broadcast & EVO Configuration Panel!
        if (event.getEntity().isShiftKeyDown() || holdingRetrocraftItem) {
            if (!level.isClientSide() && event.getEntity() instanceof ServerPlayer serverPlayer) {
                BlockPos masterPos = master.getBlockPos();
                CineBlocoLinkManager.ScreenLinkConfig cfg = CineBlocoLinkManager.getServerConfig(master);
                level.playSound(null, masterPos, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.7f, 1.3f);
                BridgeNetworking.sendToPlayer(new SyncScreenLinkPacket(masterPos, cfg, true), serverPlayer);
            }
            event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide()));
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        if (!event.getEntity().isShiftKeyDown()) return;

        ItemStack stack = event.getItemStack();
        if (stack.isEmpty()) return;

        Item item = stack.getItem();
        boolean isCineBlocoDevice = item == CBRegistry.PERAFONE.get()
                || item == CBRegistry.TABLET.get()
                || item == CBRegistry.REMOTE.get();

        if (!isCineBlocoDevice) return;

        Level level = event.getLevel();
        ScreenBlockEntity nearestScreen = CineBlocoLinkManager.findNearestCineBlocoScreen(
                level, event.getEntity().blockPosition(), 36);

        if (nearestScreen != null) {
            if (!level.isClientSide() && event.getEntity() instanceof ServerPlayer serverPlayer) {
                BlockPos masterPos = nearestScreen.getBlockPos();
                CineBlocoLinkManager.ScreenLinkConfig cfg = CineBlocoLinkManager.getServerConfig(nearestScreen);
                level.playSound(null, event.getEntity().blockPosition(),
                        SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.8f, 1.5f);
                BridgeNetworking.sendToPlayer(new SyncScreenLinkPacket(masterPos, cfg, true), serverPlayer);
            }
            event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide()));
            event.setCanceled(true);
            return;
        }

        // Fallback: if no CineBloco screen is nearby, check if a Retrocraft Tournament Screen is nearby
        TVBlockEntity retroTv = TVBlockEntity.findNearestTournamentScreen(level, event.getEntity().blockPosition(), 64);
        if (retroTv == null && !level.isClientSide()) {
            event.getEntity().displayClientMessage(
                    Component.literal("§e📱 [Perafone / PeraTab] Acércate a una pantalla de CineBloco (≤36 bloques) y haz Shift+Clic Derecho para abrir el Panel de Transmisión & Torneo EVO."),
                    true
            );
        }
    }

    @SubscribeEvent
    public static void onChunkWatch(ChunkWatchEvent.Watch event) {
        for (BlockEntity be : event.getChunk().getBlockEntities().values()) {
            if (be instanceof ScreenBlockEntity sbe && sbe.type().hasScreen()) {
                ScreenBlockEntity master = sbe.controller() != null ? sbe.controller() : sbe;
                if (master == sbe) {
                    CineBlocoLinkManager.ScreenLinkConfig cfg = CineBlocoLinkManager.getServerConfig(master);
                    BridgeNetworking.sendToPlayer(new SyncScreenLinkPacket(master.getBlockPos(), cfg, false), event.getPlayer());
                }
            }
        }
    }
}
