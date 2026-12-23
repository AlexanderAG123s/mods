package com.sammwy.retrocraftcinebloco.client.gui;

import com.sammwy.retrocraft.content.block.entity.ConsoleBlockEntity;
import com.sammwy.retrocraftcinebloco.link.CineBlocoLinkManager;
import com.sammwy.retrocraftcinebloco.network.BridgeNetworking;
import com.sammwy.retrocraftcinebloco.network.ConfigureScreenPacket;
import dev.cinebloco.block.ScreenBlockEntity;
import dev.cinebloco.screen.WallInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.Collections;
import java.util.List;

@OnlyIn(Dist.CLIENT)
public class CineBlocoScreenConfigGui extends Screen {

    private final BlockPos screenPos;
    private int activeTab = 0; // 0 = Broadcast & Arcades (<=24m), 1 = Torneo EVO & Bracket
    private List<ConsoleBlockEntity> cachedArcades = Collections.emptyList();

    public CineBlocoScreenConfigGui(BlockPos clickedPos) {
        super(Component.literal("CineBloco ↔ Retrocraft Panel"));
        Minecraft mc = Minecraft.getInstance();
        ScreenBlockEntity master = (mc.level != null) ? CineBlocoLinkManager.resolveMasterScreen(mc.level, clickedPos) : null;
        this.screenPos = (master != null) ? master.getBlockPos() : clickedPos;
    }

    public static void openOnClient(BlockPos masterPos) {
        Minecraft.getInstance().setScreen(new CineBlocoScreenConfigGui(masterPos));
    }

    @Override
    protected void init() {
        super.init();
        rebuildTabWidgets();
    }

    private void rebuildTabWidgets() {
        this.clearWidgets();
        int cx = this.width / 2;
        int cy = this.height / 2;

        // Top Tab Switchers
        this.addRenderableWidget(Button.builder(
                        Component.literal(activeTab == 0 ? "§b§l[ 📺 PANTALLA & ARCADES (≤24m) ]" : "§7📺 Pantalla & Arcades (≤24m)"),
                        btn -> {
                            this.activeTab = 0;
                            rebuildTabWidgets();
                        })
                .bounds(cx - 162, cy - 108, 160, 18)
                .build());

        this.addRenderableWidget(Button.builder(
                        Component.literal(activeTab == 1 ? "§6§l[ 🏆 TORNEO EVO & BRACKET ]" : "§7🏆 Torneo EVO & Bracket"),
                        btn -> {
                            this.activeTab = 1;
                            rebuildTabWidgets();
                        })
                .bounds(cx + 2, cy - 108, 160, 18)
                .build());

        if (activeTab == 0) {
            initBroadcastTab(cx, cy);
        } else {
            initEvoTab(cx, cy);
        }

        // Bottom Close Button
        this.addRenderableWidget(Button.builder(
                        Component.literal("§7✖ Cerrar Panel"),
                        btn -> this.onClose())
                .bounds(cx + 72, cy + 92, 90, 18)
                .build());
    }

    private void initBroadcastTab(int cx, int cy) {
        // Mode buttons: AUTO | ❌ DESVINCULAR | Scoreboard Toggle
        this.addRenderableWidget(Button.builder(
                        Component.literal("§b📡 Modo AUTO (≤24m)"),
                        btn -> {
                            CineBlocoLinkManager.ScreenLinkConfig cfg = CineBlocoLinkManager.getClientConfig(screenPos);
                            cfg.mode = CineBlocoLinkManager.Mode.AUTO;
                            cfg.targetArcadePos = null;
                            CineBlocoLinkManager.setClientConfig(screenPos, cfg);
                            BridgeNetworking.sendToServer(new ConfigureScreenPacket(screenPos, ConfigureScreenPacket.Action.SET_MODE_AUTO));
                        })
                .bounds(cx - 162, cy - 68, 102, 18)
                .build());

        this.addRenderableWidget(Button.builder(
                        Component.literal("§c❌ Desvincular"),
                        btn -> {
                            CineBlocoLinkManager.ScreenLinkConfig cfg = CineBlocoLinkManager.getClientConfig(screenPos);
                            cfg.mode = CineBlocoLinkManager.Mode.OFF;
                            cfg.targetArcadePos = null;
                            CineBlocoLinkManager.setClientConfig(screenPos, cfg);
                            BridgeNetworking.sendToServer(new ConfigureScreenPacket(screenPos, ConfigureScreenPacket.Action.SET_MODE_OFF));
                        })
                .bounds(cx - 56, cy - 68, 106, 18)
                .build());

        this.addRenderableWidget(Button.builder(
                        Component.literal("§e🏆 Marcador 3D"),
                        btn -> {
                            CineBlocoLinkManager.ScreenLinkConfig cfg = CineBlocoLinkManager.getClientConfig(screenPos);
                            cfg.showScoreboard = !cfg.showScoreboard;
                            CineBlocoLinkManager.setClientConfig(screenPos, cfg);
                            BridgeNetworking.sendToServer(new ConfigureScreenPacket(screenPos, ConfigureScreenPacket.Action.TOGGLE_SCOREBOARD));
                        })
                .bounds(cx + 54, cy - 68, 108, 18)
                .build());

        // Scan nearby arcades within 24 blocks and create selection buttons for up to 5 nearest arcades
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            cachedArcades = CineBlocoLinkManager.findNearbyArcades(mc.level, screenPos, CineBlocoLinkManager.MAX_BROADCAST_RADIUS);
        } else {
            cachedArcades = Collections.emptyList();
        }

        int maxRows = Math.min(5, cachedArcades.size());
        for (int i = 0; i < maxRows; i++) {
            ConsoleBlockEntity arcade = cachedArcades.get(i);
            BlockPos aPos = arcade.getBlockPos();
            int rowY = cy - 28 + (i * 22);

            this.addRenderableWidget(Button.builder(
                            Component.literal("§a🎯 Transmitir"),
                            btn -> {
                                CineBlocoLinkManager.ScreenLinkConfig cfg = CineBlocoLinkManager.getClientConfig(screenPos);
                                cfg.mode = CineBlocoLinkManager.Mode.MANUAL;
                                cfg.targetArcadePos = aPos;
                                CineBlocoLinkManager.setClientConfig(screenPos, cfg);
                                BridgeNetworking.sendToServer(new ConfigureScreenPacket(screenPos, ConfigureScreenPacket.Action.SELECT_ARCADE, aPos));
                            })
                    .bounds(cx + 82, rowY, 80, 18)
                    .build());
        }

        // Shortcut to EVO tournament tab
        this.addRenderableWidget(Button.builder(
                        Component.literal("§6🏆 Ir a Pestaña de Torneo EVO ➔"),
                        btn -> {
                            this.activeTab = 1;
                            rebuildTabWidgets();
                        })
                .bounds(cx - 162, cy + 92, 228, 18)
                .build());
    }

    private void initEvoTab(int cx, int cy) {
        // Row 1: Player Registration & Prize Pool
        this.addRenderableWidget(Button.builder(
                        Component.literal("§a✍️ Inscribirme al EVO"),
                        btn -> BridgeNetworking.sendToServer(new ConfigureScreenPacket(screenPos, ConfigureScreenPacket.Action.EVO_REGISTER)))
                .bounds(cx - 162, cy + 20, 114, 18)
                .build());

        this.addRenderableWidget(Button.builder(
                        Component.literal("§7🚪 Salir"),
                        btn -> BridgeNetworking.sendToServer(new ConfigureScreenPacket(screenPos, ConfigureScreenPacket.Action.EVO_UNREGISTER)))
                .bounds(cx - 44, cy + 20, 62, 18)
                .build());

        this.addRenderableWidget(Button.builder(
                        Component.literal("§a💎 +10 Esmeraldas (Pozo)"),
                        btn -> BridgeNetworking.sendToServer(new ConfigureScreenPacket(screenPos, ConfigureScreenPacket.Action.EVO_DEPOSIT_PRIZE)))
                .bounds(cx + 22, cy + 20, 140, 18)
                .build());

        // Row 2: Bracket & Character Select
        this.addRenderableWidget(Button.builder(
                        Component.literal("§e🎲 Armar Bracket"),
                        btn -> BridgeNetworking.sendToServer(new ConfigureScreenPacket(screenPos, ConfigureScreenPacket.Action.EVO_GENERATE_BRACKET)))
                .bounds(cx - 162, cy + 42, 104, 18)
                .build());

        this.addRenderableWidget(Button.builder(
                        Component.literal("§b💾 Guardar Char."),
                        btn -> BridgeNetworking.sendToServer(new ConfigureScreenPacket(screenPos, ConfigureScreenPacket.Action.EVO_SAVE_CHAR_SELECT)))
                .bounds(cx - 54, cy + 42, 106, 18)
                .build());

        this.addRenderableWidget(Button.builder(
                        Component.literal("§6🔄 Reiniciar Pelea"),
                        btn -> BridgeNetworking.sendToServer(new ConfigureScreenPacket(screenPos, ConfigureScreenPacket.Action.EVO_RESTART_CHAR_SELECT)))
                .bounds(cx + 56, cy + 42, 106, 18)
                .build());

        // Row 3: Stage Lock & Match Winner Controls
        this.addRenderableWidget(Button.builder(
                        Component.literal("§d🔒 Bloq. / Libre"),
                        btn -> BridgeNetworking.sendToServer(new ConfigureScreenPacket(screenPos, ConfigureScreenPacket.Action.EVO_TOGGLE_STAGE_LOCK)))
                .bounds(cx - 162, cy + 64, 96, 18)
                .build());

        this.addRenderableWidget(Button.builder(
                        Component.literal("§a🥊 +1 Win 1P"),
                        btn -> BridgeNetworking.sendToServer(new ConfigureScreenPacket(screenPos, ConfigureScreenPacket.Action.EVO_WIN_P1)))
                .bounds(cx - 62, cy + 64, 78, 18)
                .build());

        this.addRenderableWidget(Button.builder(
                        Component.literal("§c🥊 +1 Win 2P"),
                        btn -> BridgeNetworking.sendToServer(new ConfigureScreenPacket(screenPos, ConfigureScreenPacket.Action.EVO_WIN_P2)))
                .bounds(cx + 20, cy + 64, 78, 18)
                .build());

        this.addRenderableWidget(Button.builder(
                        Component.literal("§7🧹 Reset"),
                        btn -> BridgeNetworking.sendToServer(new ConfigureScreenPacket(screenPos, ConfigureScreenPacket.Action.EVO_RESET_SCORE)))
                .bounds(cx + 102, cy + 64, 60, 18)
                .build());

        // Back to broadcast selection
        this.addRenderableWidget(Button.builder(
                        Component.literal("§b📺 Volver a Selección de Arcades (≤24m)"),
                        btn -> {
                            this.activeTab = 0;
                            rebuildTabWidgets();
                        })
                .bounds(cx - 162, cy + 92, 228, 18)
                .build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);

        int cx = this.width / 2;
        int cy = this.height / 2;
        int left = cx - 172;
        int top = cy - 116;
        int right = cx + 172;
        int bottom = cy + 116;

        // Outer Frame & Dark Glass Panel
        g.fill(left - 2, top - 2, right + 2, bottom + 2, 0xFF00AAFF);
        g.fill(left, top, right, bottom, 0xF20C101C);
        g.fill(left, top + 28, right, top + 30, 0xFF1E2D4A);

        Minecraft mc = Minecraft.getInstance();
        ScreenBlockEntity master = null;
        if (mc.level != null) {
            master = CineBlocoLinkManager.resolveMasterScreen(mc.level, screenPos);
            if (master == null && mc.level.getBlockEntity(screenPos) instanceof ScreenBlockEntity sbe) {
                master = sbe.controller() != null ? sbe.controller() : sbe;
            }
        }

        CineBlocoLinkManager.ScreenLinkConfig cfg = CineBlocoLinkManager.getClientConfig(screenPos);
        String screenTypeDesc = "Pantalla CineBloco";
        if (master != null) {
            WallInfo wall = master.wall();
            String wallStr = (wall != null) ? (" (" + wall.cols() + "x" + wall.rows() + " bloques)") : "";
            screenTypeDesc = master.displayName().getString() + wallStr;
        }

        // Info Bar below tabs
        g.drawCenteredString(this.font,
                "§b🎬 " + screenTypeDesc + " §8[" + screenPos.getX() + ", " + screenPos.getY() + ", " + screenPos.getZ() + "] §7| Marcador 3D: "
                        + (cfg.showScoreboard ? "§aVISIBLE" : "§7OCULTO"),
                cx, cy - 83, 0xFFFFFF);

        if (activeTab == 0) {
            renderBroadcastTab(g, mc, master, cfg, cx, cy);
        } else {
            renderEvoTab(g, mc, master, cfg, cx, cy);
        }

        super.render(g, mouseX, mouseY, partialTick);
    }

    private void renderBroadcastTab(GuiGraphics g, Minecraft mc, ScreenBlockEntity master, CineBlocoLinkManager.ScreenLinkConfig cfg, int cx, int cy) {
        String modeLabel = switch (cfg.mode) {
            case AUTO -> "§b📡 AUTO-SINTONIZAR (Arcade activa más cercana a ≤24 bloques)";
            case MANUAL -> "§a🎯 MANUAL (Arcade fija en " + (cfg.targetArcadePos != null
                    ? ("[" + cfg.targetArcadePos.getX() + ", " + cfg.targetArcadePos.getY() + ", " + cfg.targetArcadePos.getZ() + "]")
                    : "ninguna") + ")";
            case OFF -> "§7🔌 DESVINCULADA (Reproductor multimedia normal de CineBloco)";
        };
        g.drawCenteredString(this.font, "§7Modo actual: " + modeLabel, cx, cy - 44, 0xFFFFFF);

        // List box for Arcades within 24 blocks
        g.fill(cx - 162, cy - 32, cx + 162, cy + 84, 0xCC060911);

        if (cachedArcades.isEmpty()) {
            g.drawCenteredString(this.font, "§e⚠️ No se detectaron Arcades de Retrocraft a ≤24 bloques.", cx, cy + 12, 0xFFFFFF);
            g.drawCenteredString(this.font, "§7Coloca una Arcade o Consola a menos de 24 bloques de esta pantalla.", cx, cy + 26, 0xAAAAAA);
            return;
        }

        int maxRows = Math.min(5, cachedArcades.size());
        for (int i = 0; i < maxRows; i++) {
            ConsoleBlockEntity arcade = cachedArcades.get(i);
            BlockPos aPos = arcade.getBlockPos();
            int rowY = cy - 28 + (i * 22);

            boolean isSelected = (cfg.mode == CineBlocoLinkManager.Mode.MANUAL && aPos.equals(cfg.targetArcadePos))
                    || (cfg.mode == CineBlocoLinkManager.Mode.AUTO && i == 0 && arcade.getInstanceId() != null);

            int rowBg = isSelected ? 0x88143B27 : 0x66121A2B;
            g.fill(cx - 158, rowY, cx + 78, rowY + 18, rowBg);

            double dist = Math.sqrt(aPos.distSqr(screenPos));
            String gameName = CineBlocoLinkManager.getArcadeGameName(arcade);
            String game = !gameName.isEmpty() ? gameName : "Arcade";
            if (game.length() > 16) game = game.substring(0, 16) + "..";

            String statusBadge;
            if (arcade.getInstanceId() != null && arcade.isLanActive()) {
                statusBadge = "§6⚡ 1P vs 2P LAN";
            } else if (arcade.getInstanceId() != null) {
                statusBadge = "§a🟢 EN VIVO";
            } else {
                statusBadge = "§7⚪ ESPERA";
            }

            String line = (isSelected ? "§a▶ " : "§7• ") + "§f" + game + " §8| " + statusBadge
                    + String.format(" §7(%.1fm)", dist);
            g.drawString(this.font, line, cx - 153, rowY + 5, 0xFFFFFF);
        }
    }

    private void renderEvoTab(GuiGraphics g, Minecraft mc, ScreenBlockEntity master, CineBlocoLinkManager.ScreenLinkConfig cfg, int cx, int cy) {
        ConsoleBlockEntity activeConsole = (mc.level != null && master != null)
                ? CineBlocoLinkManager.resolveBroadcastConsole(mc.level, master)
                : null;

        int winsP1 = cfg.winsP1;
        int winsP2 = cfg.winsP2;
        String activeGame = CineBlocoLinkManager.getArcadeGameName(activeConsole);
        String gameName = !activeGame.isEmpty() ? activeGame.toUpperCase() : "SIN PARTIDA ACTIVA";

        g.fill(cx - 162, cy - 68, cx + 162, cy + 14, 0xCC060911);

        String lockBadge = cfg.stageLocked ? "§c🔒 ESCENARIO BLOQUEADO" : "§a🔓 ESCENARIO LIBRE";
        g.drawCenteredString(this.font,
                "§e" + cfg.tournamentRound + " §8| §a💎 Pozo: " + cfg.prizePool + " Esm. §8| " + lockBadge,
                cx, cy - 62, 0xFFFFFF);

        String p1Label = !cfg.matchP1.isEmpty() ? cfg.matchP1 : "1P";
        String p2Label = !cfg.matchP2.isEmpty() ? cfg.matchP2 : "2P";
        g.drawCenteredString(this.font,
                "§b🕹️ " + gameName + " §8— §a" + p1Label + " §f[" + winsP1 + "] §6⚡ VS ⚡ §f[" + winsP2 + "] §c" + p2Label,
                cx, cy - 48, 0xFFFFFF);

        String enrolledStr = cfg.participants.isEmpty()
                ? "§7Ninguno (¡Pulsa 'Inscribirme al EVO' abajo!)"
                : "§f" + String.join("§7, §f", cfg.participants);
        if (enrolledStr.length() > 62) enrolledStr = enrolledStr.substring(0, 62) + "...";
        g.drawCenteredString(this.font, "§b👥 Inscritos (" + cfg.participants.size() + "): " + enrolledStr, cx, cy - 34, 0xFFFFFF);

        if (!cfg.bracketMatches.isEmpty()) {
            int by = cy - 20;
            for (int i = 0; i < Math.min(3, cfg.bracketMatches.size()); i++) {
                g.drawCenteredString(this.font, "§7• §f" + cfg.bracketMatches.get(i), cx, by + (i * 10), 0xFFFFFF);
            }
        } else if (!cfg.lastChampion.isEmpty()) {
            g.drawCenteredString(this.font, "§6👑 ÚLTIMO CAMPEÓN EVO: §e§l" + cfg.lastChampion, cx, cy - 14, 0xFFFFFF);
        } else {
            g.drawCenteredString(this.font, "§8Inscribe a 2+ jugadores y pulsa 'Armar Bracket' para sortear llaves.", cx, cy - 14, 0xFFFFFF);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
