package com.sammwy.retrocraftcinebloco.client.peraos;

import com.sammwy.retrocraft.content.block.entity.ConsoleBlockEntity;
import com.sammwy.retrocraftcinebloco.RetrocraftCineBlocoMod;
import com.sammwy.retrocraftcinebloco.link.CineBlocoLinkManager;
import com.sammwy.retrocraftcinebloco.network.BridgeNetworking;
import com.sammwy.retrocraftcinebloco.network.ConfigureScreenPacket;
import com.sammwy.retrocraftcinebloco.tournament.EvoTournament;
import com.sammwy.retrocraftcinebloco.tournament.TournamentActionPacket;
import com.sammwy.retrocraftcinebloco.tournament.TournamentRegistry;
import dev.cinebloco.block.ScreenBlockEntity;
import dev.cinebloco.client.peraos.Aparelhos;
import dev.cinebloco.client.peraos.AppComum;
import dev.cinebloco.client.peraos.Mola;
import dev.cinebloco.screen.WallInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Ultra-polished native iOS-style PeraOS application for the EVO Tournament.
 * Features physical spring animations, Cupertino segmented controls, grouped table views,
 * live betting odds progress, and full double elimination tournament orchestration.
 */
public class PeraEvoApp extends AppComum {

    private static final ResourceLocation ICON = new ResourceLocation(RetrocraftCineBlocoMod.MOD_ID, "textures/peraos/app/evo.png");

    // Apple Dark Mode System Palette
    private static final int SYSTEM_BG = 0xFF000000;
    private static final int GROUP_BG = 0xFF1C1C1E;
    private static final int GROUP_BORDER = 0xFF2C2C2E;
    private static final int DIVIDER = 0xFF38383A;
    private static final int ACCENT_BLUE = 0xFF0A84FF;
    private static final int ACCENT_GREEN = 0xFF30D158;
    private static final int ACCENT_RED = 0xFFFF453A;
    private static final int ACCENT_GOLD = 0xFFFFD60A;
    private static final int ACCENT_PURPLE = 0xFFBF5AF2;
    private static final int TEXT_PRIMARY = 0xFFFFFFFF;
    private static final int TEXT_SECONDARY = 0xFF8E8E93;
    private static final int TEXT_TERTIARY = 0xFF636366;

    // Navigation & State
    private int activeTab = 0; // 0 = EVO, 1 = Apuestas, 2 = Pantallas, 3 = Ajustes
    private int bracketSubTab = 0; // 0 = Winners, 1 = Losers
    private BlockPos selectedScreenPos = null;
    private int scrollY = 0;
    private int maxScroll = 0;

    // Tournament Creation Form State
    private final dev.cinebloco.client.peraos.Campo newTournamentTitle = new dev.cinebloco.client.peraos.Campo(40);
    private int selectedGameIndex = 0;
    private static final String[] GAMES = {"Street Fighter II", "Pac-Man", "Mortal Kombat", "Sonic the Hedgehog", "Super Mario World", "Tekken 3"};
    private boolean newTourneyDoubleElim = true;
    private int newTourneyMaxPlayers = 8;
    private int newTourneyEntryFee = 0;
    private boolean showCreateForm = false;

    // Physical Spring Animations (Mola)
    private final Mola tabThumbX = new Mola(0.25f, 0.9f, 0f);
    private final Mola pageSlideX = new Mola(0.25f, 0.9f, 0f);
    private final Mola oddsSpring = new Mola(0.3f, 0.8f, 1f);
    private final Mola switchDoubleElim = new Mola(0.25f, 1.0f, 1f);
    private final Mola switchStadiumAudio = new Mola(0.25f, 1.0f, 1f);
    private final Mola switchStageLock = new Mola(0.25f, 1.0f, 0f);
    private final Mola switchScoreboard = new Mola(0.25f, 1.0f, 1f);

    public PeraEvoApp() {
    }

    @Override
    public String id() {
        return "evo";
    }

    @Override
    public String nome() {
        return "EVO Admin";
    }

    @Override
    public ResourceLocation icone() {
        return ICON;
    }

    @Override
    public int fundo() {
        return SYSTEM_BG;
    }

    @Override
    public boolean barraEscura() {
        return false;
    }

    public boolean isOrganizer() {
        return com.sammwy.retrocraftcinebloco.tournament.EvoClientPermissions.hasAdminApp();
    }

    @Override
    public void abriu() {
        super.abriu();
        this.scrollY = 0;
        this.tabThumbX.ir(0f);
        this.pageSlideX.ir(0f);
        resolveTargetScreen();
    }

    private void resolveTargetScreen() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;

        BlockPos playerPos = mc.player.blockPosition();
        if (selectedScreenPos != null) {
            ScreenBlockEntity existing = CineBlocoLinkManager.resolveMasterScreen(mc.level, selectedScreenPos);
            if (existing != null && existing.getBlockPos().distSqr(playerPos) <= 48 * 48) {
                selectedScreenPos = existing.getBlockPos();
                return;
            }
        }

        ScreenBlockEntity nearest = CineBlocoLinkManager.findNearestCineBlocoScreen(mc.level, playerPos, 36);
        if (nearest != null) {
            selectedScreenPos = nearest.getBlockPos();
        }
    }

    @Override
    public boolean voltar() {
        if (activeTab != 0) {
            switchTab(0);
            return true;
        }
        return super.voltar();
    }

    @Override
    public boolean digitando() {
        return newTournamentTitle.foco();
    }

    @Override
    public boolean tecla(int keyCode, int scanCode, int modifiers) {
        if (newTournamentTitle.foco()) return newTournamentTitle.tecla(keyCode, modifiers);
        return super.tecla(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean caractere(char c, int modifiers) {
        if (newTournamentTitle.foco()) return newTournamentTitle.caractere(c);
        return super.caractere(c, modifiers);
    }

    @Override
    public boolean rolou(int mx, int my, double delta) {
        if (maxScroll > 0) {
            scrollY = Math.max(0, Math.min(maxScroll, scrollY - (int) (delta * 14)));
            return true;
        }
        return super.rolou(mx, my, delta);
    }

    private void switchTab(int index) {
        if (this.activeTab != index) {
            clique();
            this.activeTab = index;
            this.scrollY = 0;
            this.pageSlideX.ir((float) (index * 4)); // Subtly animate page slide
        }
    }

    @Override
    protected void quadro(float partialTick) {
        resolveTargetScreen();
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;

        int pad = tablet() ? 10 : 6;
        int topY = Y0 + 4;

        // 1. iOS Top Segmented Control (Capsule Bar)
        int segBarW = W - pad * 2;
        int segBarH = 18;
        int segCount = 4;
        int segItemW = (segBarW - 4) / segCount;

        t.arred(pad, topY, segBarW, segBarH, 9, GROUP_BG);
        t.contorno(pad, topY, segBarW, segBarH, 9, GROUP_BORDER);

        // Animated Sliding Thumb Pill
        float targetThumbX = (float) (pad + 2 + activeTab * segItemW);
        tabThumbX.ir(targetThumbX);
        int currentThumbX = Math.round(tabThumbX.get());

        t.arred(currentThumbX, topY + 2, segItemW, segBarH - 4, 7, 0xFF3A3A3C);
        t.contorno(currentThumbX, topY + 2, segItemW, segBarH - 4, 7, 0x33FFFFFF);

        String[] segLabels = new String[]{"🏆 EVO", "🎲 Bet", "📺 TV", "⚙️ Ajustes"};
        for (int i = 0; i < segCount; i++) {
            int bx = pad + 2 + i * segItemW;
            boolean isSel = (activeTab == i);
            int textCol = isSel ? TEXT_PRIMARY : TEXT_SECONDARY;
            t.meioDe(segLabels[i], bx, segItemW, topY + 5, textCol, 0.60f, isSel);

            final int tabIdx = i;
            zona(bx, topY, segItemW, segBarH, () -> switchTab(tabIdx));
        }

        int contentY = topY + segBarH + 6 - scrollY;
        ScreenBlockEntity master = (selectedScreenPos != null)
                ? CineBlocoLinkManager.resolveMasterScreen(mc.level, selectedScreenPos)
                : null;
        CineBlocoLinkManager.ScreenLinkConfig cfg = (selectedScreenPos != null)
                ? CineBlocoLinkManager.getClientConfig(selectedScreenPos)
                : new CineBlocoLinkManager.ScreenLinkConfig();

        // Non-Organizer Security Callout
        if (!isOrganizer()) {
            int lockH = 32;
            t.arred(pad, contentY, segBarW, lockH, 6, 0xFF2A1500);
            t.contorno(pad, contentY, segBarW, lockH, 6, ACCENT_GOLD);
            t.texto("🔒 MODO ÁRBITRO • Eres Competidor", pad + 8, contentY + 5, ACCENT_GOLD, 0.65f, true);
            t.texto("Toca aquí para abrir tu app 'EVO Pass' 🏆", pad + 8, contentY + 18, TEXT_PRIMARY, 0.62f, false);

            zona(pad, contentY, segBarW, lockH, () -> {
                clique();
                abrirOutro("evoplayer", null);
            });
            contentY += lockH + 6;
        }

        int endY;
        switch (activeTab) {
            case 0 -> endY = drawEvoTab(mc, master, cfg, pad, contentY);
            case 1 -> endY = drawBettingTab(mc, master, cfg, pad, contentY);
            case 2 -> endY = drawScreensTab(mc, master, cfg, pad, contentY);
            default -> endY = drawSettingsTab(mc, master, cfg, pad, contentY);
        }

        int visibleH = telaH - (topY + segBarH + 10);
        int totalContentH = (endY + scrollY) - (topY + segBarH + 6);
        maxScroll = Math.max(0, totalContentH - visibleH);
    }

    // =========================================================================
    // TAB 0: 🏆 EVO (Combate en vivo & Llaves)
    // =========================================================================

    private int drawEvoTab(Minecraft mc, ScreenBlockEntity master, CineBlocoLinkManager.ScreenLinkConfig cfg, int pad, int startY) {
        int y = startY;
        int cardW = W - pad * 2;

        List<EvoTournament> tourneys = TournamentRegistry.getClientTournaments();

        // 1. If form is opened OR no tournaments exist, render Tournament Creation UI
        if (showCreateForm || tourneys.isEmpty()) {
            t.arred(pad, y, cardW, 175, 10, GROUP_BG);
            t.contorno(pad, y, cardW, 175, 10, GROUP_BORDER);

            t.texto("🏆 CREAR NUEVO TORNEO EVO", pad + 10, y + 8, ACCENT_GOLD, 0.78f, true);
            t.texto("Configura la competencia oficial del servidor:", pad + 10, y + 19, TEXT_SECONDARY, 0.60f, false);

            if (newTournamentTitle.texto().isEmpty()) {
                newTournamentTitle.texto("EVO 2026 - Street Fighter II");
            }

            // Title Field
            t.texto("Título del Torneo:", pad + 10, y + 33, TEXT_SECONDARY, 0.60f, false);
            newTournamentTitle.desenhar(t, pad + 10, y + 43, cardW - 20, 18, "Nombre del Torneo...", TEXT_PRIMARY, 0);
            zona(pad + 10, y + 43, cardW - 20, 18, () -> newTournamentTitle.tocar(t, mx));

            // Game Selector Pill
            int gameY = y + 66;
            t.texto("Juego Arcade:", pad + 10, gameY, TEXT_SECONDARY, 0.60f, false);
            String gameLabel = "🕹️ < " + GAMES[selectedGameIndex] + " >";
            drawButton(pad + 10, gameY + 10, cardW - 20, 18, gameLabel, 0xFF2C2C2E, 0xFF3A3A3C, ACCENT_BLUE, 0.65f, () -> {
                selectedGameIndex = (selectedGameIndex + 1) % GAMES.length;
            });

            // Format & Participants Row
            int rowY = gameY + 34;
            int halfW = (cardW - 26) / 2;
            String elimLabel = newTourneyDoubleElim ? "✔ Doble Elim." : "Simple Elim.";
            drawButton(pad + 10, rowY, halfW, 18, elimLabel, 0xFF2C2C2E, 0xFF3A3A3C, TEXT_PRIMARY, 0.60f, () -> {
                newTourneyDoubleElim = !newTourneyDoubleElim;
            });

            String maxLabel = "👥 " + newTourneyMaxPlayers + " Jugadores";
            drawButton(pad + 16 + halfW, rowY, halfW, 18, maxLabel, 0xFF2C2C2E, 0xFF3A3A3C, ACCENT_GOLD, 0.60f, () -> {
                if (newTourneyMaxPlayers == 4) newTourneyMaxPlayers = 8;
                else if (newTourneyMaxPlayers == 8) newTourneyMaxPlayers = 16;
                else newTourneyMaxPlayers = 4;
            });

            // Create Button
            int btnY = rowY + 24;
            drawButton(pad + 10, btnY, cardW - 20, 22, "🚀 CREAR Y ABRIR INSCRIPCIONES", 0xFF0066CC, 0xFF0A84FF, TEXT_PRIMARY, 0.72f, () -> {
                String title = newTournamentTitle.texto().trim();
                if (title.isEmpty()) title = "Torneo EVO";
                String game = GAMES[selectedGameIndex];
                BridgeNetworking.sendToServer(TournamentActionPacket.create(
                        title, game, newTourneyDoubleElim, newTourneyEntryFee, newTourneyMaxPlayers, selectedScreenPos
                ));
                showCreateForm = false;
                aviso("¡Torneo creado exitosamente!");
            });

            if (!tourneys.isEmpty()) {
                drawButton(pad + 10, btnY + 26, cardW - 20, 16, "Volver al Torneo Activo", 0xFF2C2C2E, 0xFF3A3A3C, TEXT_SECONDARY, 0.60f, () -> {
                    showCreateForm = false;
                });
                return y + 230;
            }
            return y + 190;
        }

        // 2. Active Tournament Management View
        EvoTournament active = tourneys.get(0);

        // Header controls: New Tournament (+) & Delete (x)
        int topBarY = y;
        drawButton(pad, topBarY, (cardW - 6) / 2, 16, "+ Nuevo Torneo", 0xFF144522, 0xFF1E6332, ACCENT_GREEN, 0.60f, () -> {
            showCreateForm = true;
        });
        drawButton(pad + (cardW - 6) / 2 + 6, topBarY, (cardW - 6) / 2, 16, "🗑️ Borrar Torneo", 0xFF4A1818, 0xFF692222, ACCENT_RED, 0.60f, () -> {
            BridgeNetworking.sendToServer(TournamentActionPacket.delete(active.id));
            aviso("Torneo eliminado");
        });
        y += 22;

        // Section 1: Live Matchup Hero Card
        int matchCardH = 54;
        t.arred(pad, y, cardW, matchCardH, 10, GROUP_BG);
        t.contorno(pad, y, cardW, matchCardH, 10, GROUP_BORDER);

        String roundStr = active.roundName.isEmpty() ? "INSCRIPCIONES ABIERTAS" : active.roundName;
        t.meioDe("● " + active.title.toUpperCase() + " (" + roundStr + ")", pad, cardW, y + 4, ACCENT_GOLD, 0.60f, true);

        String p1 = active.matchP1.isEmpty() ? "1P" : active.matchP1;
        String p2 = active.matchP2.isEmpty() ? "2P" : active.matchP2;
        String score = active.winsP1 + " - " + active.winsP2;

        t.meioDe("§a" + p1 + " §f[" + score + "] §c" + p2, pad, cardW, y + 16, TEXT_PRIMARY, 0.72f, true);

        // Tactile Win Buttons (FT2 / FT3)
        int btnW = (cardW - 12) / 2;
        drawButton(pad + 4, y + 30, btnW, 18, "🥊 +1 Win 1P", 0xFF144522, 0xFF1E6332, 0xFF85FF9E, 0.65f, () -> {
            BridgeNetworking.sendToServer(TournamentActionPacket.recordWinP1(active.id));
            aviso("Punto para 1P (" + (active.winsP1 + 1) + ")");
        });

        drawButton(pad + 8 + btnW, y + 30, btnW, 18, "🥊 +1 Win 2P", 0xFF4A1818, 0xFF692222, 0xFFFF8585, 0.65f, () -> {
            BridgeNetworking.sendToServer(TournamentActionPacket.recordWinP2(active.id));
            aviso("Punto para 2P (" + (active.winsP2 + 1) + ")");
        });
        y += matchCardH + 6;

        // Section 2: Registration & Quick Testing Controls
        int regH = (active.status == EvoTournament.Status.REGISTRATION_OPEN) ? 58 : 48;
        t.arred(pad, y, cardW, regH, 10, GROUP_BG);
        t.contorno(pad, y, cardW, regH, 10, GROUP_BORDER);

        t.texto("👥 Inscritos (" + active.participants.size() + "/" + active.maxParticipants + "): " + String.join(", ", active.participants), pad + 8, y + 5, TEXT_SECONDARY, 0.58f);

        if (active.status == EvoTournament.Status.REGISTRATION_OPEN) {
            int halfRegW = (cardW - 16) / 2;
            // Quick Bot Rival Button so the player can test instantly!
            drawButton(pad + 6, y + 18, halfRegW, 18, "🤖 Añadir Rival Bot", 0xFF2C2C2E, 0xFF3A3A3C, ACCENT_BLUE, 0.60f, () -> {
                BridgeNetworking.sendToServer(TournamentActionPacket.addTestRival(active.id));
                aviso("¡Rival de prueba añadido!");
            });

            // Start tournament / generate bracket
            drawButton(pad + 10 + halfRegW, y + 18, halfRegW, 18, "🎲 Sortear e Iniciar", 0xFF5C4312, 0xFF7F5D1A, ACCENT_GOLD, 0.60f, () -> {
                BridgeNetworking.sendToServer(TournamentActionPacket.generateBracket(active.id));
                aviso("¡Torneo iniciado!");
            });

            t.texto("💡 Añade un rival bot si estás solo para probar el combate de inmediato", pad + 8, y + 42, TEXT_TERTIARY, 0.55f);
        } else {
            t.texto("Estado: " + active.status + " • Juego: " + active.game, pad + 8, y + 16, ACCENT_GREEN, 0.58f);
            int halfW = (cardW - 16) / 2;
            drawButton(pad + 6, y + 27, halfW, 16, "📺 Proyectar Bracket", 0xFF144522, 0xFF1E6332, ACCENT_GOLD, 0.55f, () -> {
                BlockPos target = selectedScreenPos != null ? selectedScreenPos : active.linkedScreenPos;
                if (target == null && Minecraft.getInstance().level != null && Minecraft.getInstance().player != null) {
                    ScreenBlockEntity sc = CineBlocoLinkManager.findNearestCineBlocoScreen(Minecraft.getInstance().level, Minecraft.getInstance().player.blockPosition(), 48);
                    if (sc != null) target = sc.getBlockPos();
                }
                if (target != null) {
                    String matchStr = active.matchP1 + " vs " + active.matchP2;
                    BridgeNetworking.sendToServer(com.sammwy.retrocraftcinebloco.network.SocialActionPacket.castScreen(target, CineBlocoLinkManager.SocialMode.BRACKET_TREE, active.title, active.champion, matchStr, active.id));
                    aviso("Bracket proyectado en CineBloco");
                } else {
                    aviso("No hay pantalla CineBloco cerca");
                }
            });

            drawButton(pad + 10 + halfW, y + 27, halfW, 16, "🛑 Desvincular", 0xFF4A1818, 0xFF692222, 0xFFFF8585, 0.55f, () -> {
                BlockPos target = selectedScreenPos != null ? selectedScreenPos : active.linkedScreenPos;
                if (target == null && Minecraft.getInstance().level != null && Minecraft.getInstance().player != null) {
                    ScreenBlockEntity sc = CineBlocoLinkManager.findNearestCineBlocoScreen(Minecraft.getInstance().level, Minecraft.getInstance().player.blockPosition(), 48);
                    if (sc != null) target = sc.getBlockPos();
                }
                if (target != null) {
                    BridgeNetworking.sendToServer(com.sammwy.retrocraftcinebloco.network.SocialActionPacket.stopCast(target));
                    aviso("Pantalla desvinculada");
                }
            });
        }
        y += regH + 6;

        // Section 3: Bracket Matches
        if (!active.bracketMatches.isEmpty()) {
            int listH = Math.min(65, active.bracketMatches.size() * 14 + 6);
            t.arred(pad, y, cardW, listH, 10, GROUP_BG);
            t.contorno(pad, y, cardW, listH, 10, GROUP_BORDER);

            int by = y + 4;
            for (int i = 0; i < Math.min(4, active.bracketMatches.size()); i++) {
                String m = active.bracketMatches.get(i);
                t.meioDe(m, pad, cardW, by, 0xFFE0E0E0, 0.58f, false);
                by += 13;
            }
            y += listH + 4;
        } else if (!active.champion.isEmpty()) {
            t.arred(pad, y, cardW, 20, 10, 0xFF1C1A0E);
            t.contorno(pad, y, cardW, 20, 10, 0xFF4A3B16);
            t.meioDe("👑 Campeón EVO: §e" + active.champion, pad, cardW, y + 6, ACCENT_GOLD, 0.65f, true);
            y += 24;
        }

        return y;
    }

    // =========================================================================
    // TAB 1: 🎲 APUESTAS (Predicciones del público)
    // =========================================================================

    private int drawBettingTab(Minecraft mc, ScreenBlockEntity master, CineBlocoLinkManager.ScreenLinkConfig cfg, int pad, int startY) {
        int y = startY;
        int cardW = W - pad * 2;

        // Header Title
        t.texto("PREDICCIONES DEL PÚBLICO", pad + 4, y, TEXT_SECONDARY, 0.55f);
        y += 9;

        // Odds & Probability Card
        int betCardH = 68;
        t.arred(pad, y, cardW, betCardH, 10, GROUP_BG);
        t.contorno(pad, y, cardW, betCardH, 10, GROUP_BORDER);

        String p1 = cfg.matchP1.isEmpty() ? "1P" : cfg.matchP1;
        String p2 = cfg.matchP2.isEmpty() ? "2P" : cfg.matchP2;

        int totalPool = cfg.totalBetsP1 + cfg.totalBetsP2;
        float p1Ratio = (totalPool > 0) ? (float) cfg.totalBetsP1 / (float) totalPool : 0.50f;
        oddsSpring.ir(p1Ratio);
        float currentP1Ratio = oddsSpring.get();
        int pctP1 = Math.round(currentP1Ratio * 100);
        int pctP2 = 100 - pctP1;

        String p1Label = "§a" + p1 + " [" + String.format(Locale.ROOT, "%.2fx", cfg.p1Odds) + "] (" + pctP1 + "%)";
        t.texto(p1Label, pad + 8, y + 6, TEXT_PRIMARY, 0.62f);
        String rightLabel = "(" + pctP2 + "%) [" + String.format(Locale.ROOT, "%.2fx", cfg.p2Odds) + "] §c" + p2;
        float rightW = t.largura(rightLabel, 0.62f);
        t.texto(rightLabel, pad + cardW - rightW - 8, y + 6, TEXT_PRIMARY, 0.62f);

        // Animated iOS Ratio Bar
        int barX = pad + 8;
        int barY = y + 18;
        int barW = cardW - 16;
        int barH = 8;
        t.arred(barX, barY, barW, barH, 4, 0xFF3A1818);
        int fillW = Math.max(4, Math.min(barW - 4, Math.round(barW * currentP1Ratio)));
        t.arred(barX, barY, fillW, barH, 4, 0xFF1B6334);
        t.contorno(barX, barY, barW, barH, 4, 0x44FFFFFF);

        t.meioDe("💎 Pozo de Apuestas: §a" + totalPool + " Esmeraldas", pad, cardW, y + 30, ACCENT_GOLD, 0.60f, true);

        // Your active bet
        String myName = mc.player.getGameProfile().getName();
        int myBetP1 = cfg.betsP1.getOrDefault(myName, 0);
        int myBetP2 = cfg.betsP2.getOrDefault(myName, 0);
        String myBetDesc = (myBetP1 > 0 || myBetP2 > 0)
                ? ("Tu apuesta: §a" + myBetP1 + " 💎 §7(1P) / §c" + myBetP2 + " 💎 §7(2P)")
                : "§8No has apostado en este combate";
        t.meioDe(myBetDesc, pad, cardW, y + 43, 0xFFCCCCCC, 0.55f, false);
        t.meioDe("§8Cuotas dinámicas ELO • Reparto proporcional justo", pad, cardW, y + 54, TEXT_TERTIARY, 0.50f, false);
        y += betCardH + 6;

        // Quick Bet Chips for 1P
        t.texto("Apostar por §a" + p1 + " §8[" + String.format(Locale.ROOT, "%.2fx", cfg.p1Odds) + "]§7:", pad + 4, y, TEXT_SECONDARY, 0.58f);
        y += 10;
        int chipW = (cardW - 8) / 3;
        drawBetChip(pad, y, chipW, 18, "+1 💎", 0xFF144522, 0xFF85FF9E, () -> placeBet(1, true));
        drawBetChip(pad + chipW + 4, y, chipW, 18, "+2 💎", 0xFF144522, 0xFF85FF9E, () -> placeBet(2, true));
        drawBetChip(pad + (chipW + 4) * 2, y, chipW, 18, "+5 💎", 0xFF144522, 0xFF85FF9E, () -> placeBet(5, true));
        y += 24;

        // Quick Bet Chips for 2P
        t.texto("Apostar por §c" + p2 + " §8[" + String.format(Locale.ROOT, "%.2fx", cfg.p2Odds) + "]§7:", pad + 4, y, TEXT_SECONDARY, 0.58f);
        y += 10;
        drawBetChip(pad, y, chipW, 18, "+1 💎", 0xFF4A1818, 0xFFFF8585, () -> placeBet(1, false));
        drawBetChip(pad + chipW + 4, y, chipW, 18, "+2 💎", 0xFF4A1818, 0xFFFF8585, () -> placeBet(2, false));
        drawBetChip(pad + (chipW + 4) * 2, y, chipW, 18, "+5 💎", 0xFF4A1818, 0xFFFF8585, () -> placeBet(5, false));
        y += 24;

        return y;
    }

    private void placeBet(int amount, boolean forP1) {
        if (selectedScreenPos == null) {
            avisoErro("Sin pantalla");
            return;
        }
        ConfigureScreenPacket.Action action = forP1
                ? ConfigureScreenPacket.Action.EVO_PLACE_BET_P1
                : ConfigureScreenPacket.Action.EVO_PLACE_BET_P2;
        BridgeNetworking.sendToServer(new ConfigureScreenPacket(selectedScreenPos, action, amount));
        aviso("Apuesta realizada (" + amount + " 💎)");
    }

    private void drawBetChip(int x, int y, int w, int h, String text, int bg, int textCol, Runnable onClick) {
        boolean pressed = apertado(x, y, w, h);
        int color = pressed ? (bg | 0x333333) : bg;
        t.arred(x, y, w, h, 6, color);
        t.contorno(x, y, w, h, 6, 0x33FFFFFF);
        t.meioDe(text, x, w, y + 4, textCol, 0.65f, true);
        zona(x, y, w, h, () -> {
            clique();
            onClick.run();
        });
    }

    // =========================================================================
    // TAB 2: 📺 PANTALLAS & ARCADES (≤24m)
    // =========================================================================

    private int drawScreensTab(Minecraft mc, ScreenBlockEntity master, CineBlocoLinkManager.ScreenLinkConfig cfg, int pad, int startY) {
        int y = startY;
        int cardW = W - pad * 2;

        t.texto("PANTALLA CONECTADA", pad + 4, y, TEXT_SECONDARY, 0.55f);
        y += 9;

        // Screen Details Card
        int scrCardH = 68;
        t.arred(pad, y, cardW, scrCardH, 10, GROUP_BG);
        t.contorno(pad, y, cardW, scrCardH, 10, GROUP_BORDER);

        String screenDesc = "Ninguna (Acércate a una)";
        if (master != null) {
            WallInfo wall = master.wall();
            String wallStr = (wall != null) ? (" " + wall.cols() + "x" + wall.rows()) : "";
            screenDesc = master.displayName().getString() + wallStr + " [" + master.getBlockPos().getX() + "," + master.getBlockPos().getY() + "," + master.getBlockPos().getZ() + "]";
        }
        t.texto(t.cabe(screenDesc, cardW - 14, 0.65f), pad + 8, y + 6, TEXT_PRIMARY, 0.65f);

        String modeBadge = switch (cfg.mode) {
            case AUTO -> "§b📡 AUTO-SINTONIZAR (≤24m)";
            case MANUAL -> "§a🎯 MANUAL (Arcade fija)";
            case OFF -> "§7🔌 DESVINCULADA (Modo CineBloco)";
        };
        t.texto(modeBadge, pad + 8, y + 17, TEXT_SECONDARY, 0.58f);

        // ❌ Desvincular Pantalla Button (Destructive iOS Red)
        int subBtnW = (cardW - 16) / 2;
        drawButton(pad + 6, y + 29, subBtnW, 16, "❌ Desvincular", 0xFF611C1C, 0xFF852626, 0xFFFF9494, 0.60f, () -> {
            if (selectedScreenPos != null) {
                cfg.mode = CineBlocoLinkManager.Mode.OFF;
                cfg.targetArcadePos = null;
                CineBlocoLinkManager.setClientConfig(selectedScreenPos, cfg);
                BridgeNetworking.sendToServer(new ConfigureScreenPacket(selectedScreenPos, ConfigureScreenPacket.Action.SET_MODE_OFF));
                aviso("Pantalla Desvinculada");
            } else {
                avisoErro("No hay pantalla");
            }
        });

        // 📡 Modo Auto Button
        drawButton(pad + 10 + subBtnW, y + 29, subBtnW, 16, "📡 Modo Auto", 0xFF163E5C, 0xFF215680, 0xFF8AE1FF, 0.60f, () -> {
            if (selectedScreenPos != null) {
                cfg.mode = CineBlocoLinkManager.Mode.AUTO;
                cfg.targetArcadePos = null;
                CineBlocoLinkManager.setClientConfig(selectedScreenPos, cfg);
                BridgeNetworking.sendToServer(new ConfigureScreenPacket(selectedScreenPos, ConfigureScreenPacket.Action.SET_MODE_AUTO));
                aviso("Modo Auto activado");
            }
        });

        // Scoreboard switch row
        t.texto("🏆 Marcador 3D en telón:", pad + 8, y + 51, TEXT_PRIMARY, 0.58f);
        drawSwitch(pad + cardW - 30, y + 49, cfg.showScoreboard, switchScoreboard, () -> {
            if (selectedScreenPos != null) {
                cfg.showScoreboard = !cfg.showScoreboard;
                BridgeNetworking.sendToServer(new ConfigureScreenPacket(selectedScreenPos, ConfigureScreenPacket.Action.TOGGLE_SCOREBOARD));
            }
        });
        y += scrCardH + 6;

        // Section: Nearby Arcades
        t.texto("ARCADES RETROCRAFT (≤24M)", pad + 4, y, TEXT_SECONDARY, 0.55f);
        y += 9;

        List<ConsoleBlockEntity> arcades = (mc.player != null)
                ? CineBlocoLinkManager.findNearbyArcades(mc.level, mc.player.blockPosition(), 24)
                : Collections.emptyList();

        if (arcades.isEmpty()) {
            t.arred(pad, y, cardW, 22, 10, GROUP_BG);
            t.meioDe("§8No hay Arcades activas a ≤24m", pad, cardW, y + 6, TEXT_TERTIARY, 0.58f, false);
            y += 26;
        } else {
            for (int i = 0; i < Math.min(3, arcades.size()); i++) {
                ConsoleBlockEntity arcade = arcades.get(i);
                BlockPos aPos = arcade.getBlockPos();
                boolean isCurrent = (cfg.mode == CineBlocoLinkManager.Mode.MANUAL && aPos.equals(cfg.targetArcadePos));

                int rowH = 26;
                int rowBg = isCurrent ? 0xFF143B27 : GROUP_BG;
                t.arred(pad, y, cardW, rowH, 8, rowBg);
                t.contorno(pad, y, cardW, rowH, 8, isCurrent ? 0xFF227540 : GROUP_BORDER);

                String gName = CineBlocoLinkManager.getArcadeGameName(arcade);
                if (gName.isEmpty()) gName = "Arcade";
                gName = t.cabe(gName, cardW - 74, 0.65f);

                double dist = Math.sqrt(arcade.getBlockPos().distSqr(mc.player.blockPosition()));
                String statusStr = (arcade.getInstanceId() != null) ? (arcade.isLanActive() ? "§6⚡ LAN" : "§a🟢 VIVO") : "§7⚪ ESPERA";

                t.texto(gName, pad + 8, y + 4, TEXT_PRIMARY, 0.65f);
                t.texto(statusStr + String.format(" §7(%.1fm)", dist), pad + 8, y + 14, TEXT_SECONDARY, 0.55f);

                int vBtnW = 58;
                int vBtnX = pad + cardW - vBtnW - 4;
                if (!isCurrent) {
                    drawButton(vBtnX, y + 5, vBtnW, 16, "🎯 Vincular", 0xFF18532D, 0xFF237841, 0xFF85FF9E, 0.58f, () -> {
                        if (selectedScreenPos != null) {
                            cfg.mode = CineBlocoLinkManager.Mode.MANUAL;
                            cfg.targetArcadePos = aPos;
                            CineBlocoLinkManager.setClientConfig(selectedScreenPos, cfg);
                            BridgeNetworking.sendToServer(new ConfigureScreenPacket(selectedScreenPos, ConfigureScreenPacket.Action.SELECT_ARCADE, aPos));
                            aviso("Vinculada a arcade");
                        } else {
                            avisoErro("Sin pantalla");
                        }
                    });
                } else {
                    t.arred(vBtnX, y + 5, vBtnW, 16, 5, 0xFF1B592B);
                    t.meioDe("✔ Activa", vBtnX, vBtnW, y + 9, 0xFF85FF9E, 0.58f, false);
                }

                y += rowH + 4;
            }
        }

        return y;
    }

    // =========================================================================
    // TAB 3: ⚙️ AJUSTES & REGLAS DEL TORNEO
    // =========================================================================

    private int drawSettingsTab(Minecraft mc, ScreenBlockEntity master, CineBlocoLinkManager.ScreenLinkConfig cfg, int pad, int startY) {
        int y = startY;
        int cardW = W - pad * 2;

        t.texto("REGLAS Y MODALIDAD", pad + 4, y, TEXT_SECONDARY, 0.55f);
        y += 9;

        // Group 1: Tournament Rules
        int g1H = 52;
        t.arred(pad, y, cardW, g1H, 10, GROUP_BG);
        t.contorno(pad, y, cardW, g1H, 10, GROUP_BORDER);

        // Row 1: Double Elimination
        t.texto("Doble Eliminación EVO", pad + 8, y + 7, TEXT_PRIMARY, 0.60f);
        drawSwitch(pad + cardW - 30, y + 5, cfg.doubleElimination, switchDoubleElim, () -> {
            if (selectedScreenPos != null) {
                BridgeNetworking.sendToServer(new ConfigureScreenPacket(selectedScreenPos, ConfigureScreenPacket.Action.EVO_TOGGLE_DOUBLE_ELIM));
            }
        });
        t.linhaH(pad + 8, y + 25, cardW - 16, DIVIDER);

        // Row 2: Stadium Audio
        t.texto("Audio de Estadio & Hype", pad + 8, y + 33, TEXT_PRIMARY, 0.60f);
        drawSwitch(pad + cardW - 30, y + 31, cfg.stadiumAudio, switchStadiumAudio, () -> {
            if (selectedScreenPos != null) {
                BridgeNetworking.sendToServer(new ConfigureScreenPacket(selectedScreenPos, ConfigureScreenPacket.Action.EVO_TOGGLE_STADIUM_AUDIO));
            }
        });
        y += g1H + 6;

        // Group 2: Stage Lock & Character Select
        t.texto("ESCENARIO Y PELEAS", pad + 4, y, TEXT_SECONDARY, 0.55f);
        y += 9;

        int g2H = 58;
        t.arred(pad, y, cardW, g2H, 10, GROUP_BG);
        t.contorno(pad, y, cardW, g2H, 10, GROUP_BORDER);

        t.texto("Bloquear Arcades en combate", pad + 8, y + 7, TEXT_PRIMARY, 0.60f);
        drawSwitch(pad + cardW - 30, y + 5, cfg.stageLocked, switchStageLock, () -> {
            if (selectedScreenPos != null) {
                BridgeNetworking.sendToServer(new ConfigureScreenPacket(selectedScreenPos, ConfigureScreenPacket.Action.EVO_TOGGLE_STAGE_LOCK));
            }
        });
        t.linhaH(pad + 8, y + 25, cardW - 16, DIVIDER);

        int halfBtnW = (cardW - 18) / 2;
        drawButton(pad + 6, y + 31, halfBtnW, 18, "💾 Guardar Char", 0xFF163E5C, 0xFF215680, 0xFF8AE1FF, 0.58f, () -> {
            if (selectedScreenPos != null) {
                BridgeNetworking.sendToServer(new ConfigureScreenPacket(selectedScreenPos, ConfigureScreenPacket.Action.EVO_SAVE_CHAR_SELECT));
                aviso("Punto guardado");
            }
        });

        drawButton(pad + 10 + halfBtnW, y + 31, halfBtnW, 18, "🔄 Reiniciar Pelea", 0xFF5C4312, 0xFF7F5D1A, ACCENT_GOLD, 0.58f, () -> {
            if (selectedScreenPos != null) {
                BridgeNetworking.sendToServer(new ConfigureScreenPacket(selectedScreenPos, ConfigureScreenPacket.Action.EVO_RESTART_CHAR_SELECT));
                aviso("¡Pelea lista!");
            }
        });
        y += g2H + 6;

        // Group 3: Prize Pool & Reset
        t.texto("PREMIOS Y REINICIO", pad + 4, y, TEXT_SECONDARY, 0.55f);
        y += 9;

        int g3H = 50;
        t.arred(pad, y, cardW, g3H, 10, GROUP_BG);
        t.contorno(pad, y, cardW, g3H, 10, GROUP_BORDER);

        t.texto("Pozo: §a" + cfg.prizePool + " Esmeraldas", pad + 8, y + 6, TEXT_PRIMARY, 0.60f);
        drawButton(pad + cardW - 84, y + 5, 76, 14, "💎 +10 Esm.", 0xFF155431, 0xFF1F7846, TEXT_PRIMARY, 0.55f, () -> {
            if (selectedScreenPos != null) {
                BridgeNetworking.sendToServer(new ConfigureScreenPacket(selectedScreenPos, ConfigureScreenPacket.Action.EVO_DEPOSIT_PRIZE));
                aviso("+10 Esmeraldas");
            }
        });
        t.linhaH(pad + 8, y + 23, cardW - 16, DIVIDER);

        drawButton(pad + 6, y + 28, cardW - 12, 16, "🧹 Reiniciar Torneo & Marcadores", 0xFF4A1818, 0xFF692222, 0xFFFF8585, 0.58f, () -> {
            if (selectedScreenPos != null) {
                cfg.winsP1 = 0;
                cfg.winsP2 = 0;
                cfg.bracketMatches.clear();
                cfg.losersBracketMatches.clear();
                BridgeNetworking.sendToServer(new ConfigureScreenPacket(selectedScreenPos, ConfigureScreenPacket.Action.EVO_RESET_SCORE));
                aviso("Torneo reiniciado");
            }
        });
        y += g3H + 6;

        return y;
    }

    // =========================================================================
    // REUSABLE IOS UI COMPONENTS
    // =========================================================================

    private void drawButton(int x, int y, int w, int h, String text, int bgColor, int hoverColor, int textColor, float textScale, Runnable onClick) {
        boolean pressed = apertado(x, y, w, h);
        int color = pressed ? hoverColor : bgColor;
        t.arred(x, y, w, h, 6, color);
        t.contorno(x, y, w, h, 6, 0x22FFFFFF);
        t.meioDe(text, x, w, y + (h - (int) (9 * textScale)) / 2, textColor, textScale, false);
        zona(x, y, w, h, () -> {
            clique();
            onClick.run();
        });
    }

    private void drawPillTab(int x, int y, int w, int h, String text, boolean selected, Runnable onClick) {
        int bg = selected ? 0xFF3A3A3C : 0xFF1C1C1E;
        int tc = selected ? TEXT_PRIMARY : TEXT_SECONDARY;
        t.arred(x, y, w, h, 7, bg);
        t.contorno(x, y, w, h, 7, selected ? 0x44FFFFFF : GROUP_BORDER);
        t.meioDe(text, x, w, y + 3, tc, 0.55f, selected);
        zona(x, y, w, h, () -> {
            clique();
            onClick.run();
        });
    }

    private void drawSwitch(int x, int y, boolean active, Mola spring, Runnable onToggle) {
        int trackW = 22;
        int trackH = 12;
        spring.ir(active ? 1.0f : 0.0f);
        float progress = spring.get();

        int trackCol = active ? ACCENT_GREEN : 0xFF39393D;
        t.arred(x, y, trackW, trackH, 6, trackCol);

        // Animate white thumb circle
        float thumbX = (float) (x + 1) + progress * 10.0f;
        t.arred(Math.round(thumbX), y + 1, 10, 10, 5, 0xFFFFFFFF);

        zona(x - 2, y - 2, trackW + 4, trackH + 4, () -> {
            clique();
            onToggle.run();
        });
    }
}
