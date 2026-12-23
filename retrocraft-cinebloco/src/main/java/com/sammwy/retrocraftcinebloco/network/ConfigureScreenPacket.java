package com.sammwy.retrocraftcinebloco.network;

import com.sammwy.retrocraft.content.block.entity.ConsoleBlockEntity;
import com.sammwy.retrocraft.server.InstanceManager;
import com.sammwy.retrocraft.server.event.ServerEvents;
import com.sammwy.retrocraftcinebloco.link.CineBlocoLinkManager;
import dev.cinebloco.block.ScreenBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class ConfigureScreenPacket {

    public enum Action {
        SET_MODE_AUTO,
        SET_MODE_OFF,
        SELECT_ARCADE,
        TOGGLE_SCOREBOARD,
        EVO_REGISTER,
        EVO_UNREGISTER,
        EVO_GENERATE_BRACKET,
        EVO_SAVE_CHAR_SELECT,
        EVO_RESTART_CHAR_SELECT,
        EVO_TOGGLE_STAGE_LOCK,
        EVO_WIN_P1,
        EVO_WIN_P2,
        EVO_RESET_SCORE,
        EVO_DEPOSIT_PRIZE,
        EVO_PLACE_BET_P1,
        EVO_PLACE_BET_P2,
        EVO_TOGGLE_DOUBLE_ELIM,
        EVO_TOGGLE_STADIUM_AUDIO
    }

    private final BlockPos screenPos;
    private final Action action;
    private final BlockPos targetArcadePos;
    private final int extraValue;

    public ConfigureScreenPacket(BlockPos screenPos, Action action, BlockPos targetArcadePos, int extraValue) {
        this.screenPos = screenPos;
        this.action = action;
        this.targetArcadePos = targetArcadePos;
        this.extraValue = extraValue;
    }

    public ConfigureScreenPacket(BlockPos screenPos, Action action, BlockPos targetArcadePos) {
        this(screenPos, action, targetArcadePos, 0);
    }

    public ConfigureScreenPacket(BlockPos screenPos, Action action, int extraValue) {
        this(screenPos, action, null, extraValue);
    }

    public ConfigureScreenPacket(BlockPos screenPos, Action action) {
        this(screenPos, action, null, 0);
    }

    public static void encode(ConfigureScreenPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.screenPos);
        buf.writeEnum(msg.action);
        buf.writeBoolean(msg.targetArcadePos != null);
        if (msg.targetArcadePos != null) {
            buf.writeBlockPos(msg.targetArcadePos);
        }
        buf.writeVarInt(msg.extraValue);
    }

    public static ConfigureScreenPacket decode(FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        Action action = buf.readEnum(Action.class);
        BlockPos arcadePos = buf.readBoolean() ? buf.readBlockPos() : null;
        int extra = buf.readVarInt();
        return new ConfigureScreenPacket(pos, action, arcadePos, extra);
    }

    public static void handle(ConfigureScreenPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null) return;
            ServerLevel level = player.serverLevel();
            if (player.blockPosition().distSqr(msg.screenPos) > 64.0 * 64.0) return;

            ScreenBlockEntity master = CineBlocoLinkManager.resolveMasterScreen(level, msg.screenPos);
            if (master == null && level.getBlockEntity(msg.screenPos) instanceof ScreenBlockEntity sbe) {
                master = sbe.controller() != null ? sbe.controller() : sbe;
            }
            if (master == null) return;

            BlockPos masterPos = master.getBlockPos();
            CineBlocoLinkManager.ScreenLinkConfig cfg = CineBlocoLinkManager.getServerConfig(master);
            InstanceManager manager = ServerEvents.getInstanceManager();

            switch (msg.action) {
                case SET_MODE_AUTO -> {
                    cfg.mode = CineBlocoLinkManager.Mode.AUTO;
                    cfg.targetArcadePos = null;
                    player.displayClientMessage(Component.literal("§b📡 [CineBloco ↔ Retrocraft] Pantalla en modo AUTO (transmitiendo arcade activa a ≤24 bloques)."), true);
                }
                case SET_MODE_OFF -> {
                    cfg.mode = CineBlocoLinkManager.Mode.OFF;
                    cfg.targetArcadePos = null;
                    player.displayClientMessage(Component.literal("§a✔ [CineBloco] Pantalla desvinculada. Regresando a modo estándar de CineBloco."), true);
                }
                case SELECT_ARCADE -> {
                    if (msg.targetArcadePos != null && msg.targetArcadePos.distSqr(masterPos) <= CineBlocoLinkManager.MAX_BROADCAST_DIST_SQR) {
                        cfg.mode = CineBlocoLinkManager.Mode.MANUAL;
                        cfg.targetArcadePos = msg.targetArcadePos;
                        player.displayClientMessage(Component.literal("§a🎯 [CineBloco ↔ Retrocraft] Pantalla vinculada a la Arcade en ["
                                + msg.targetArcadePos.getX() + ", " + msg.targetArcadePos.getY() + ", " + msg.targetArcadePos.getZ() + "]."), true);
                    } else {
                        player.displayClientMessage(Component.literal("§c⚠️ Esa Arcade está a más de 24 bloques de la pantalla CineBloco."), true);
                    }
                }
                case TOGGLE_SCOREBOARD -> {
                    cfg.showScoreboard = !cfg.showScoreboard;
                    player.displayClientMessage(Component.literal(cfg.showScoreboard
                            ? "§e🏆 [CineBloco] Marcador de Torneo EVO ACTIVADO en esta pantalla."
                            : "§7🏆 [CineBloco] Marcador de Torneo EVO OCULTO en esta pantalla."), true);
                }
                case EVO_REGISTER -> {
                    String name = player.getGameProfile().getName();
                    if (CineBlocoLinkManager.registerParticipant(cfg, name)) {
                        level.playSound(null, masterPos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 0.9f, 1.3f);
                        broadcastArena(level, masterPos, "§a✍️ [TORNEO EVO - CINEBLOCO] §f" + name + " §7se ha inscrito al torneo (§e" + cfg.participants.size() + " jugadores§7)!");
                    } else {
                        player.displayClientMessage(Component.literal("§e⚠️ Ya estás inscrito en este Torneo EVO."), true);
                    }
                }
                case EVO_UNREGISTER -> {
                    String name = player.getGameProfile().getName();
                    if (CineBlocoLinkManager.unregisterParticipant(cfg, name)) {
                        player.displayClientMessage(Component.literal("§cHas salido de la lista de inscritos del Torneo EVO."), true);
                    }
                }
                case EVO_GENERATE_BRACKET -> {
                    if (cfg.participants.size() < 2) {
                        CineBlocoLinkManager.registerParticipant(cfg, player.getGameProfile().getName());
                        if (cfg.participants.size() < 2) {
                            CineBlocoLinkManager.registerParticipant(cfg, "Rival 2P");
                        }
                    }
                    CineBlocoLinkManager.generateBracket(cfg);
                    level.playSound(null, masterPos, SoundEvents.RAID_HORN.value(), SoundSource.BLOCKS, 1.2f, 1.2f);
                    broadcastArena(level, masterPos, "§6🏆 [TORNEO EVO - CINEBLOCO] §e¡" + cfg.tournamentRound + " INICIADA! §fSiguiente pelea: §a" + cfg.matchP1 + " §7vs §c" + cfg.matchP2);
                }
                case EVO_SAVE_CHAR_SELECT -> {
                    ConsoleBlockEntity console = CineBlocoLinkManager.resolveBroadcastConsole(level, master);
                    if (console != null && console.getInstanceId() != null && manager != null) {
                        if (manager.saveTournamentState(console.getInstanceId())) {
                            player.displayClientMessage(Component.literal("§a💾 ¡Punto de Character Select guardado para el Torneo EVO!"), true);
                        }
                    } else {
                        player.displayClientMessage(Component.literal("§c⚠️ Inicia el juego en la Arcade vinculada y abre Character Select antes de guardar."), true);
                    }
                }
                case EVO_RESTART_CHAR_SELECT -> {
                    ConsoleBlockEntity console = CineBlocoLinkManager.resolveBroadcastConsole(level, master);
                    if (console != null) {
                        console.restartFromTournamentState(player);
                        level.playSound(null, masterPos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 1.0f, 1.2f);
                        broadcastArena(level, masterPos, "§6⚡ [TORNEO EVO] §e¡Siguiente pelea lista en Character Select!");
                    } else {
                        player.displayClientMessage(Component.literal("§c⚠️ No hay una Arcade activa transmitiendo en esta pantalla."), true);
                    }
                }
                case EVO_TOGGLE_STAGE_LOCK -> {
                    cfg.stageLocked = !cfg.stageLocked;
                    level.playSound(null, masterPos, cfg.stageLocked ? SoundEvents.IRON_DOOR_CLOSE : SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 0.9f, 1.1f);
                    broadcastArena(level, masterPos, cfg.stageLocked
                            ? "§c🔒 [TORNEO EVO] Escenario BLOQUEADO: Solo los competidores del turno actual pueden controlar las Arcades."
                            : "§a🔓 [TORNEO EVO] Escenario LIBRE (Free Play): Cualquier jugador puede usar las Arcades.");
                }
                case EVO_WIN_P1 -> {
                    ConsoleBlockEntity console = CineBlocoLinkManager.resolveBroadcastConsole(level, master);
                    CineBlocoLinkManager.advanceWinner(level, masterPos, cfg, console, true);
                    broadcastArena(level, masterPos, "§a🥊 [TORNEO EVO] ¡Punto para 1P! Marcador: §f[" + cfg.winsP1 + " - " + cfg.winsP2 + "] §7| §e" + cfg.tournamentRound);
                }
                case EVO_WIN_P2 -> {
                    ConsoleBlockEntity console = CineBlocoLinkManager.resolveBroadcastConsole(level, master);
                    CineBlocoLinkManager.advanceWinner(level, masterPos, cfg, console, false);
                    broadcastArena(level, masterPos, "§c🥊 [TORNEO EVO] ¡Punto para 2P! Marcador: §f[" + cfg.winsP1 + " - " + cfg.winsP2 + "] §7| §e" + cfg.tournamentRound);
                }
                case EVO_RESET_SCORE -> {
                    cfg.winsP1 = 0;
                    cfg.winsP2 = 0;
                    cfg.tournamentRound = "INSCRIPCIONES ABIERTAS";
                    cfg.bracketMatches.clear();
                    cfg.losersBracketMatches.clear();
                    cfg.matchP1 = "";
                    cfg.matchP2 = "";
                    cfg.betsP1.clear();
                    cfg.betsP2.clear();
                    cfg.totalBetsP1 = 0;
                    cfg.totalBetsP2 = 0;
                    player.displayClientMessage(Component.literal("§e🧹 Marcador, Llaves y Apuestas del Torneo EVO reiniciados."), true);
                }
                case EVO_DEPOSIT_PRIZE -> {
                    int taken = takeEmeralds(player, 10);
                    if (taken > 0) {
                        cfg.prizePool += taken;
                        level.playSound(null, masterPos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0f, 1.4f);
                        broadcastArena(level, masterPos, "§a💎 [TORNEO EVO] §f" + player.getGameProfile().getName()
                                + " §7aportó §a+" + taken + " Esmeraldas§7! Pozo total: §a" + cfg.prizePool + " Esmeraldas §7(70% 1º / 30% 2º)!");
                    } else {
                        player.displayClientMessage(Component.literal("§c⚠️ Necesitas Esmeraldas en tu inventario para aportar al Pozo del Torneo."), true);
                    }
                }
                case EVO_PLACE_BET_P1 -> {
                    int amount = Math.max(1, msg.extraValue);
                    int taken = takeEmeralds(player, amount);
                    if (taken > 0) {
                        String name = player.getGameProfile().getName();
                        cfg.betsP1.put(name, cfg.betsP1.getOrDefault(name, 0) + taken);
                        cfg.totalBetsP1 += taken;
                        level.playSound(null, masterPos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 0.9f, 1.5f);
                        broadcastArena(level, masterPos, "§a🎲 [APUESTAS EVO] §f" + name + " §7apostó §a" + taken + " 💎 §7por §a" + (cfg.matchP1.isEmpty() ? "1P" : cfg.matchP1));
                    } else {
                        player.displayClientMessage(Component.literal("§c⚠️ No tienes suficientes Esmeraldas para apostar."), true);
                    }
                }
                case EVO_PLACE_BET_P2 -> {
                    int amount = Math.max(1, msg.extraValue);
                    int taken = takeEmeralds(player, amount);
                    if (taken > 0) {
                        String name = player.getGameProfile().getName();
                        cfg.betsP2.put(name, cfg.betsP2.getOrDefault(name, 0) + taken);
                        cfg.totalBetsP2 += taken;
                        level.playSound(null, masterPos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 0.9f, 1.5f);
                        broadcastArena(level, masterPos, "§c🎲 [APUESTAS EVO] §f" + name + " §7apostó §a" + taken + " 💎 §7por §c" + (cfg.matchP2.isEmpty() ? "2P" : cfg.matchP2));
                    } else {
                        player.displayClientMessage(Component.literal("§c⚠️ No tienes suficientes Esmeraldas para apostar."), true);
                    }
                }
                case EVO_TOGGLE_DOUBLE_ELIM -> {
                    cfg.doubleElimination = !cfg.doubleElimination;
                    player.displayClientMessage(Component.literal(cfg.doubleElimination
                            ? "§6🥊 Formato configurado: DOBLE ELIMINACIÓN EVO (Winners & Losers)."
                            : "§b🥊 Formato configurado: ELIMINACIÓN DIRECTA SIMPLE."), true);
                }
                case EVO_TOGGLE_STADIUM_AUDIO -> {
                    cfg.stadiumAudio = !cfg.stadiumAudio;
                    player.displayClientMessage(Component.literal(cfg.stadiumAudio
                            ? "§a📢 Efectos de Estadio, Público & Presentador: ACTIVADOS."
                            : "§7📢 Efectos de Estadio, Público & Presentador: SILENCIADOS."), true);
                }
            }

            CineBlocoLinkManager.saveServerConfig(master, cfg);
            BridgeNetworking.sendToTracking(new SyncScreenLinkPacket(masterPos, cfg, false), level, masterPos);
            BridgeNetworking.sendToPlayer(new SyncScreenLinkPacket(masterPos, cfg, false), player);
        });
        ctx.setPacketHandled(true);
    }

    private static int takeEmeralds(ServerPlayer player, int count) {
        if (player.isCreative()) return count;
        int taken = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(Items.EMERALD)) {
                int take = Math.min(count - taken, stack.getCount());
                stack.shrink(take);
                taken += take;
                if (taken >= count) break;
            }
        }
        return taken;
    }

    private static void broadcastArena(ServerLevel level, BlockPos pos, String msg) {
        Component comp = Component.literal(msg);
        for (ServerPlayer sp : level.players()) {
            if (sp.blockPosition().distSqr(pos) <= 48.0 * 48.0) {
                sp.sendSystemMessage(comp);
            }
        }
    }
}
