package com.sammwy.retrocraftcinebloco.client.peraos;

import com.mojang.blaze3d.systems.RenderSystem;
import com.sammwy.retrocraftcinebloco.RetrocraftCineBlocoMod;
import com.sammwy.retrocraftcinebloco.client.hud.DynamicIslandHud;
import com.sammwy.retrocraftcinebloco.link.CineBlocoLinkManager;
import com.sammwy.retrocraftcinebloco.network.BridgeNetworking;
import com.sammwy.retrocraftcinebloco.network.ConfigureScreenPacket;
import com.sammwy.retrocraftcinebloco.network.SocialActionPacket;
import com.sammwy.retrocraftcinebloco.tournament.EvoTournament;
import com.sammwy.retrocraftcinebloco.tournament.RequestPlayerStatsPacket;
import com.sammwy.retrocraftcinebloco.tournament.TournamentActionPacket;
import com.sammwy.retrocraftcinebloco.tournament.TournamentPlayerStats;
import com.sammwy.retrocraftcinebloco.tournament.TournamentRegistry;
import com.sammwy.retrocraftcinebloco.tournament.TournamentStatsManager;
import dev.cinebloco.block.ScreenBlockEntity;
import dev.cinebloco.client.peraos.AppComum;
import dev.cinebloco.client.peraos.Glifo;
import dev.cinebloco.client.peraos.Mola;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * EVO Pass: The Official Tournament & Arcade Competitor Application for PeraOS.
 * Designed exclusively for tournament participants to track their matches, ELO,
 * winrates, streaks, tournament titles, and arcade high scores.
 */
public class PeraEvoPlayerApp extends AppComum {

    private static final ResourceLocation ICON = new ResourceLocation(RetrocraftCineBlocoMod.MOD_ID, "textures/peraos/app/evopass.png");

    // Apple iOS System Palette
    private static final int SYSTEM_BG = 0xFF000000;
    private static final int GROUP_BG = 0xFF1C1C1E;
    private static final int GROUP_BORDER = 0xFF2C2C2E;
    private static final int DIVIDER = 0xFF38383A;
    private static final int ACCENT_BLUE = 0xFF0A84FF;
    private static final int ACCENT_GREEN = 0xFF30D158;
    private static final int ACCENT_RED = 0xFFFF453A;
    private static final int ACCENT_GOLD = 0xFFFFD60A;
    private static final int ACCENT_CYAN = 0xFF5AC8FA;
    private static final int ACCENT_PURPLE = 0xFFBF5AF2;
    private static final int TEXT_PRIMARY = 0xFFFFFFFF;
    private static final int TEXT_SECONDARY = 0xFF8E8E93;
    private static final int TEXT_TERTIARY = 0xFF636366;

    // Navigation Tabs: 0=Mi Match, 1=Stats, 2=Arcades, 3=Ranking, 4=Historial
    private int activeTab = 0;
    private int scrollY = 0;
    private int maxScroll = 0;

    // Physical Spring Animations
    private final Mola tabThumbX = new Mola(0.25f, 0.9f, 0f);
    private final Mola pageSlideX = new Mola(0.25f, 0.9f, 0f);
    private final Mola pulseMola = new Mola(0.3f, 0.8f, 1f);

    private BlockPos selectedScreenPos = null;
    private boolean showBracketModal = false;
    private String selectedBracketTourneyId = null;

    public PeraEvoPlayerApp() {
    }

    @Override
    public String id() {
        return "evoplayer";
    }

    @Override
    public String nome() {
        return "EVO Pass";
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

    @Override
    public void abriu() {
        super.abriu();
        this.scrollY = 0;
        this.tabThumbX.ir(0f);
        this.pageSlideX.ir(0f);
        resolveTargetScreen();

        // Request fresh stats from server
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            BridgeNetworking.sendToServer(new RequestPlayerStatsPacket(mc.player.getGameProfile().getName()));
        }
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
    public boolean rolou(int mx, int my, double delta) {
        if (maxScroll > 0) {
            scrollY = Math.max(0, Math.min(maxScroll, scrollY - (int) (delta * 14)));
            return true;
        }
        return super.rolou(mx, my, delta);
    }

    @Override
    protected void quadro(float partialTick) {
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        resolveTargetScreen();

        if (showBracketModal && selectedBracketTourneyId != null) {
            EvoTournament tourney = null;
            for (EvoTournament et : TournamentRegistry.getClientTournaments()) {
                if (selectedBracketTourneyId.equals(et.id)) {
                    tourney = et;
                    break;
                }
            }
            t.ret(0, Y0, W, H, 0xEE0E0E10);
            if (tourney != null) {
                EvoBracketRenderer.renderTree(t, tourney, 0, Y0, W, H);
            }
            int closeX = W - 22;
            int closeY = Y0 + 6;
            boolean cHov = apertado(closeX, closeY, 16, 16);
            t.arred(closeX, closeY, 16, 16, 8, cHov ? 0xFFFF453A : 0xFF2C2C2E);
            t.meioDe("✕", closeX, 16, closeY + 4, TEXT_PRIMARY, 0.70f, true);
            zona(closeX, closeY, 16, 16, () -> {
                clique();
                showBracketModal = false;
            });
            return;
        }

        int pad = tablet() ? 10 : 6;
        int topY = Y0 + 4;

        // 1. Header Profile Banner
        drawHeaderBanner(pad, topY);

        // 2. Cupertino Capsule Tab Bar
        int segY = topY + 44;
        int segBarW = W - pad * 2;
        int segBarH = 18;
        int segCount = 5;
        int segItemW = (segBarW - 4) / segCount;

        t.arred(pad, segY, segBarW, segBarH, 9, GROUP_BG);
        t.contorno(pad, segY, segBarW, segBarH, 9, GROUP_BORDER);

        float targetThumbX = pad + 2 + activeTab * segItemW;
        tabThumbX.ir(targetThumbX);
        int currentThumbX = Math.round(tabThumbX.get());

        t.arred(currentThumbX, segY + 2, segItemW, segBarH - 4, 7, 0xFF3A3A3C);
        t.contorno(currentThumbX, segY + 2, segItemW, segBarH - 4, 7, 0x33FFFFFF);

        String[] segLabels = {"🏆 Match", "📊 Stats", "🕹️ Arcade", "🏅 Ranks", "📜 Hist."};
        for (int i = 0; i < segCount; i++) {
            int bx = pad + 2 + i * segItemW;
            boolean isSel = (activeTab == i);
            int textCol = isSel ? TEXT_PRIMARY : TEXT_SECONDARY;
            t.meioDe(segLabels[i], bx, segItemW, segY + 5, textCol, 0.58f, isSel);

            final int tabIdx = i;
            zona(bx, segY, segItemW, segBarH, () -> {
                if (activeTab != tabIdx) {
                    clique();
                    activeTab = tabIdx;
                    scrollY = 0;
                }
            });
        }

        // 3. Tab Content Area
        int contentY = segY + segBarH + 6 - scrollY;
        int contentTop = segY + segBarH + 6;
        int contentH = H - (contentTop - Y0) - 6;

        t.recortar(0, contentTop, W, contentH);

        switch (activeTab) {
            case 0 -> renderLiveMatchTab(pad, contentY, contentH);
            case 1 -> renderStatsTab(pad, contentY, contentH);
            case 2 -> renderArcadeRecordsTab(pad, contentY, contentH);
            case 3 -> renderLeaderboardTab(pad, contentY, contentH);
            case 4 -> renderHistoryTab(pad, contentY, contentH);
        }

        t.soltar();
    }

    // =========================================================================
    // 1. HEADER PROFILE BANNER
    // =========================================================================

    private void drawHeaderBanner(int pad, int topY) {
        int bannerW = W - pad * 2;
        int bannerH = 38;

        t.arred(pad, topY, bannerW, bannerH, 8, GROUP_BG);
        t.contorno(pad, topY, bannerW, bannerH, 8, GROUP_BORDER);

        String myName = getMyName();
        TournamentPlayerStats stats = TournamentStatsManager.get().getOrCreateStats(myName);

        // Competitor Avatar Circle
        int avX = pad + 8;
        int avY = topY + 7;
        t.arred(avX, avY, 24, 24, 12, 0xFF3A3A3C);
        Glifo.PESSOA.desenhar(t, avX + 4, avY + 4, 1.0f, TEXT_PRIMARY);

        // Name & Competitor Title
        t.texto(myName, avX + 30, avY + 3, TEXT_PRIMARY, 0.85f, true);
        t.texto("COMPETIDOR OFICIAL EVO", avX + 30, avY + 14, TEXT_TERTIARY, 0.60f, true);

        // Tier Badge (Right side)
        int tierCol = stats.getTierColor();
        String tier = stats.getTierName();
        int tierW = Math.round(t.largura(tier, 0.65f)) + 10;
        int tierX = pad + bannerW - tierW - 8;
        t.arred(tierX, avY + 4, tierW, 16, 8, 0x33000000 | (tierCol & 0x00FFFFFF));
        t.contorno(tierX, avY + 4, tierW, 16, 8, tierCol);
        t.texto(tier, tierX + 5, avY + 8, tierCol, 0.65f, true);
    }

    // =========================================================================
    // 2. TAB 0: MI MATCH & TORNEO ACTUAL
    // =========================================================================

    private void renderLiveMatchTab(int pad, int startY, int visibleH) {
        int cardW = W - pad * 2;
        int y = startY;

        Minecraft mc = Minecraft.getInstance();
        String myName = getMyName();
        List<EvoTournament> tourneys = TournamentRegistry.getClientTournaments();

        if (tourneys.isEmpty()) {
            int emptyH = 105;
            t.arred(pad, y, cardW, emptyH, 10, GROUP_BG);
            t.contorno(pad, y, cardW, emptyH, 10, GROUP_BORDER);

            Glifo.TV.desenhar(t, W / 2.0f - 8, y + 14, 1.4f, TEXT_TERTIARY);
            t.meioDe("No hay torneos activos en este momento", pad, cardW, y + 42, TEXT_PRIMARY, 0.78f, true);
            t.meioDe("Los organizadores anunciarán nuevas competencias pronto.", pad, cardW, y + 55, TEXT_SECONDARY, 0.62f, false);

            if (com.sammwy.retrocraftcinebloco.tournament.EvoClientPermissions.hasAdminApp()) {
                int btnY = y + 72;
                boolean hov = apertado(pad + 12, btnY, cardW - 24, 22);
                t.arred(pad + 12, btnY, cardW - 24, 22, 6, hov ? 0xFF0066CC : ACCENT_BLUE);
                t.meioDe("Crear Torneo con EVO Admin 🏆", pad + 12, cardW - 24, btnY + 6, TEXT_PRIMARY, 0.70f, true);
                zona(pad + 12, btnY, cardW - 24, 22, () -> {
                    clique();
                    abrirOutro("evo", null);
                });
            }
            return;
        }

        t.texto("TORNEOS DISPONIBLES (" + tourneys.size() + ")", pad + 4, y, TEXT_SECONDARY, 0.60f, true);
        y += 12;

        for (EvoTournament tourney : tourneys) {
            boolean isRegistered = tourney.isParticipant(myName);
            boolean isMyTurn = tourney.isMyTurn(myName);

            if (isMyTurn) {
                // Active Turn Callout
                pulseMola.ir(1.0f);
                int cardH = 92;
                t.arred(pad, y, cardW, cardH, 8, 0xFF2A1500);
                t.contorno(pad, y, cardW, cardH, 8, ACCENT_GOLD);

                t.texto("⚡ ¡ES TU TURNO EN LA ARCADE!", pad + 10, y + 8, ACCENT_GOLD, 0.85f, true);
                t.texto(tourney.game + " • " + tourney.roundName, pad + 10, y + 20, TEXT_SECONDARY, 0.65f, false);

                String rival = tourney.getRival(myName);
                String scoreText = myName + " [" + (myName.equalsIgnoreCase(tourney.matchP1) ? tourney.winsP1 : tourney.winsP2)
                        + "]  ⚡ VS ⚡  [" + (myName.equalsIgnoreCase(tourney.matchP1) ? tourney.winsP2 : tourney.winsP1) + "] " + rival;
                t.meioDe(scoreText, pad, cardW, y + 36, ACCENT_CYAN, 0.80f, true);

                double myOdds = tourney.getOdds(myName);
                double oppOdds = myName.equalsIgnoreCase(tourney.matchP1) ? tourney.p2Odds : tourney.p1Odds;
                String oddsText = "Tus cuotas: §a" + String.format(Locale.ROOT, "%.2fx", myOdds) + " §7vs §c" + String.format(Locale.ROOT, "%.2fx", oppOdds);
                t.meioDe(oddsText, pad, cardW, y + 54, TEXT_SECONDARY, 0.62f, false);

                t.meioDe("Acércate a la Arcade y toma el mando 🕹️", pad, cardW, y + 72, ACCENT_GOLD, 0.68f, true);
                y += cardH + 8;
            } else if (tourney.status == EvoTournament.Status.REGISTRATION_OPEN) {
                int cardH = isRegistered ? 72 : 82;
                t.arred(pad, y, cardW, cardH, 8, GROUP_BG);
                t.contorno(pad, y, cardW, cardH, 8, isRegistered ? ACCENT_GREEN : GROUP_BORDER);

                t.texto("🏆 " + tourney.title, pad + 10, y + 8, TEXT_PRIMARY, 0.80f, true);
                t.texto("Juego: " + tourney.game + (tourney.doubleElimination ? " (Doble Eliminación)" : " (Eliminación Simple)"), pad + 10, y + 20, TEXT_SECONDARY, 0.65f, false);
                t.texto("Inscritos: §e" + tourney.participants.size() + "/" + tourney.maxParticipants
                        + (tourney.entryFee > 0 ? " §7• Cuota: §a" + tourney.entryFee + " 💎" : " §7• §aGratis")
                        + " §7• Pozo: §6" + tourney.prizePool + " 💎", pad + 10, y + 32, TEXT_PRIMARY, 0.65f, false);

                if (isRegistered) {
                    t.texto("✔ Estás Inscrito • En espera de armado de llaves", pad + 10, y + 48, ACCENT_GREEN, 0.65f, false);
                    int leaveW = 68;
                    int leaveX = pad + cardW - leaveW - 10;
                    boolean lHov = apertado(leaveX, y + 44, leaveW, 18);
                    t.arred(leaveX, y + 44, leaveW, 18, 5, lHov ? 0xFF692222 : 0xFF3A1515);
                    t.meioDe("Retirarme", leaveX, leaveW, y + 49, ACCENT_RED, 0.62f, true);
                    zona(leaveX, y + 44, leaveW, 18, () -> {
                        clique();
                        BridgeNetworking.sendToServer(TournamentActionPacket.leave(tourney.id));
                    });
                } else {
                    int joinBtnY = y + 48;
                    boolean jHov = apertado(pad + 10, joinBtnY, cardW - 20, 24);
                    t.arred(pad + 10, joinBtnY, cardW - 20, 24, 6, jHov ? 0xFF0066CC : ACCENT_BLUE);
                    t.meioDe("✍️ Inscribirme al Torneo", pad + 10, cardW - 20, joinBtnY + 7, TEXT_PRIMARY, 0.75f, true);
                    zona(pad + 10, joinBtnY, cardW - 20, 24, () -> {
                        clique();
                        BridgeNetworking.sendToServer(TournamentActionPacket.join(tourney.id));
                    });
                }
                y += cardH + 8;
            } else if (tourney.status == EvoTournament.Status.IN_PROGRESS) {
                int cardH = 114;
                t.arred(pad, y, cardW, cardH, 8, GROUP_BG);
                t.contorno(pad, y, cardW, cardH, 8, GROUP_BORDER);

                t.texto("⚡ " + tourney.title + " • " + tourney.roundName, pad + 10, y + 8, ACCENT_GOLD, 0.78f, true);
                t.texto("En juego: §a" + tourney.matchP1 + " §f[" + tourney.winsP1 + " - " + tourney.winsP2 + "] §c" + tourney.matchP2, pad + 10, y + 22, TEXT_PRIMARY, 0.72f, false);

                String odds = "Cuotas: §a" + tourney.matchP1 + " (x" + String.format(Locale.ROOT, "%.2f", tourney.p1Odds) + ") §7vs §c" + tourney.matchP2 + " (x" + String.format(Locale.ROOT, "%.2f", tourney.p2Odds) + ") §8• Pozo: " + tourney.getBetPoolTotal() + " 🟩";
                t.texto(odds, pad + 10, y + 36, TEXT_SECONDARY, 0.60f, false);

                // Betting buttons
                int betBtnW = (cardW - 24) / 2;
                int betBtnY = y + 48;
                boolean b1Hover = apertado(pad + 8, betBtnY, betBtnW, 18);
                t.arred(pad + 8, betBtnY, betBtnW, 18, 4, b1Hover ? 0xFF145428 : 0xFF2C2C2E);
                t.meioDe("Apostar 5🟩 " + (tourney.matchP1.length() > 6 ? tourney.matchP1.substring(0, 5) + ".." : tourney.matchP1), pad + 8, betBtnW, betBtnY + 5, ACCENT_GREEN, 0.62f, true);
                zona(pad + 8, betBtnY, betBtnW, 18, () -> {
                    clique();
                    BridgeNetworking.sendToServer(TournamentActionPacket.placeBet(tourney.id, tourney.matchP1, 5));
                });

                boolean b2Hover = apertado(pad + 12 + betBtnW, betBtnY, betBtnW, 18);
                t.arred(pad + 12 + betBtnW, betBtnY, betBtnW, 18, 4, b2Hover ? 0xFF541418 : 0xFF2C2C2E);
                t.meioDe("Apostar 5🟩 " + (tourney.matchP2.length() > 6 ? tourney.matchP2.substring(0, 5) + ".." : tourney.matchP2), pad + 12 + betBtnW, betBtnW, betBtnY + 5, ACCENT_RED, 0.62f, true);
                zona(pad + 12 + betBtnW, betBtnY, betBtnW, 18, () -> {
                    clique();
                    BridgeNetworking.sendToServer(TournamentActionPacket.placeBet(tourney.id, tourney.matchP2, 5));
                });

                // Reactions + Bracket Button Row
                int rY = y + 72;
                t.texto("Reaccionar:", pad + 10, rY + 4, TEXT_SECONDARY, 0.60f, false);
                String[] emotes = {"🔥", "👏", "😱", "🏆", "❤️"};
                int emX = pad + 62;
                for (String em : emotes) {
                    boolean emHover = apertado(emX, rY, 18, 16);
                    t.arred(emX, rY, 18, 16, 4, emHover ? 0xFF3A3A3C : 0xFF242426);
                    t.meioDe(em, emX, 18, rY + 3, TEXT_PRIMARY, 0.70f, false);
                    final String theEm = em;
                    zona(emX, rY, 18, 16, () -> {
                        clique();
                        BlockPos targetScreen = tourney.linkedScreenPos;
                        if (targetScreen == null && Minecraft.getInstance().level != null && Minecraft.getInstance().player != null) {
                            ScreenBlockEntity sc = CineBlocoLinkManager.findNearestCineBlocoScreen(Minecraft.getInstance().level, Minecraft.getInstance().player.blockPosition(), 48);
                            if (sc != null) targetScreen = sc.getBlockPos();
                        }
                        if (targetScreen != null) {
                            BridgeNetworking.sendToServer(SocialActionPacket.reactToScreen(targetScreen, theEm));
                            DynamicIslandHud.toast(theEm, "Reacción Enviada", "Proyectada en la pantalla CineBloco", 0xFFFF9500, 60);
                        }
                    });
                    emX += 20;
                }

                // View Bracket Button
                int brkW = 44;
                int brkX = pad + cardW - brkW - 8;
                boolean brkHover = apertado(brkX, rY, brkW, 16);
                t.arred(brkX, rY, brkW, 16, 4, brkHover ? 0xFF0066CC : 0xFF2C2C2E);
                t.meioDe("Bracket", brkX, brkW, rY + 4, TEXT_PRIMARY, 0.60f, true);
                zona(brkX, rY, brkW, 16, () -> {
                    clique();
                    selectedBracketTourneyId = tourney.id;
                    showBracketModal = true;
                });

                // Status banner
                int statY = y + 94;
                if (isRegistered) {
                    t.texto("✔ Participando en el torneo • Esperando turno", pad + 10, statY, ACCENT_GREEN, 0.58f, false);
                } else {
                    t.texto("👁️ Modo Espectador con Apuestas Activas", pad + 10, statY, TEXT_TERTIARY, 0.58f, false);
                }
                y += cardH + 8;
            } else {
                int cardH = 46;
                t.arred(pad, y, cardW, cardH, 8, GROUP_BG);
                t.contorno(pad, y, cardW, cardH, 8, GROUP_BORDER);
                t.texto("🏁 " + tourney.title + " (FINALIZADO)", pad + 10, y + 8, TEXT_SECONDARY, 0.70f, true);
                t.texto("👑 Campeón: §e" + tourney.champion + " §7• Premio: §6" + tourney.prizePool + " Esmeraldas", pad + 10, y + 22, ACCENT_GOLD, 0.68f, false);
                y += cardH + 8;
            }
        }

        this.maxScroll = Math.max(0, y - startY - visibleH);
    }

    private String resolveNextOpponent(CineBlocoLinkManager.ScreenLinkConfig cfg, String myName) {
        if (!cfg.bracketMatches.isEmpty()) {
            for (String match : cfg.bracketMatches) {
                if (!match.contains("✔") && match.contains(myName)) {
                    String[] parts = match.split(" vs ");
                    if (parts.length == 2) {
                        return parts[0].trim().equalsIgnoreCase(myName) ? parts[1].trim() : parts[0].trim();
                    }
                }
            }
        }
        return "Por determinar";
    }

    // =========================================================================
    // 3. TAB 1: MIS ESTADÍSTICAS (Player Card & Analytics)
    // =========================================================================

    private void renderStatsTab(int pad, int startY, int visibleH) {
        int cardW = W - pad * 2;
        int y = startY;

        String myName = getMyName();
        TournamentPlayerStats s = TournamentStatsManager.get().getOrCreateStats(myName);

        // Grid of Apple Health Style Metric Cards
        int halfW = (cardW - 6) / 2;

        // Card 1: ELO Rating
        drawStatBox(pad, y, halfW, 36, "ELO COMPETITIVO", String.valueOf(s.eloRating), ACCENT_GOLD, s.getTierName());
        // Card 2: Winrate %
        drawStatBox(pad + halfW + 6, y, halfW, 36, "TASA DE VICTORIAS", s.getWinrate() + "%", ACCENT_GREEN, s.matchesWon + "V - " + s.matchesLost + "D");
        y += 42;

        // Card 3: Racha Actual
        drawStatBox(pad, y, halfW, 36, "RACHA ACTUAL", "🔥 " + s.currentStreak, ACCENT_RED, "Mejor: " + s.bestStreak);
        // Card 4: Torneos Ganados
        drawStatBox(pad + halfW + 6, y, halfW, 36, "TÍTULOS EVO", "🏆 " + s.tournamentsWon, ACCENT_GOLD, s.tournamentsEntered + " Jugados");
        y += 42;

        // Card 5: Combates Totales & Esmeraldas
        drawStatBox(pad, y, halfW, 36, "COMBATES TOTALES", String.valueOf(s.matchesPlayed), ACCENT_BLUE, "1v1 Competitivos");
        drawStatBox(pad + halfW + 6, y, halfW, 36, "ESMERALDAS GANADAS", "💰 " + s.totalEmeraldsWon, ACCENT_GREEN, "Premios & Bets");
        y += 42;

        // Favorite Arcade Game Card
        int favH = 34;
        t.arred(pad, y, cardW, favH, 6, GROUP_BG);
        t.contorno(pad, y, cardW, favH, 6, GROUP_BORDER);
        t.texto("JUEGO FAVORITO / ESPECIALIDAD", pad + 8, y + 6, TEXT_TERTIARY, 0.60f, true);
        t.texto("🕹️ " + s.favoriteGame, pad + 8, y + 18, TEXT_PRIMARY, 0.75f, true);
        y += favH + 8;

        this.maxScroll = Math.max(0, y - startY - visibleH);
    }

    private void drawStatBox(int x, int y, int w, int h, String title, String value, int valColor, String sub) {
        t.arred(x, y, w, h, 6, GROUP_BG);
        t.contorno(x, y, w, h, 6, GROUP_BORDER);
        t.texto(title, x + 6, y + 5, TEXT_TERTIARY, 0.55f, true);
        t.texto(value, x + 6, y + 15, valColor, 0.85f, true);
        t.texto(sub, x + 6, y + 26, TEXT_SECONDARY, 0.60f, false);
    }

    // =========================================================================
    // 4. TAB 2: RÉCORDS EN CABINAS ARCADE
    // =========================================================================

    private void renderArcadeRecordsTab(int pad, int startY, int visibleH) {
        int cardW = W - pad * 2;
        int y = startY;

        String myName = getMyName();
        TournamentPlayerStats s = TournamentStatsManager.get().getOrCreateStats(myName);

        t.texto("PUNTUACIONES EN MÁQUINAS ARCADE", pad + 4, y, TEXT_TERTIARY, 0.65f, true);
        y += 12;

        if (s.arcadeScores.isEmpty()) {
            t.arred(pad, y, cardW, 46, 6, GROUP_BG);
            t.meioDe("No tienes puntuaciones registradas en Arcades.", pad, cardW, y + 14, TEXT_SECONDARY, 0.68f, false);
            t.meioDe("Juega en una Arcade para guardar tu High Score 🕹️", pad, cardW, y + 26, TEXT_TERTIARY, 0.62f, false);
            y += 54;
        } else {
            for (Map.Entry<String, Integer> entry : s.arcadeScores.entrySet()) {
                t.arred(pad, y, cardW, 36, 6, GROUP_BG);
                t.contorno(pad, y, cardW, 36, 6, GROUP_BORDER);

                Glifo.PLAY.desenhar(t, pad + 8, y + 10, 1.0f, ACCENT_GOLD);
                t.texto(entry.getKey(), pad + 24, y + 7, TEXT_PRIMARY, 0.78f, true);
                t.texto("Récord personal registrado", pad + 24, y + 19, TEXT_SECONDARY, 0.62f, false);

                String scoreStr = String.format("%,d pts", entry.getValue());
                int scoreW = Math.round(t.largura(scoreStr, 0.75f));
                t.texto(scoreStr, pad + cardW - scoreW - 10, y + 13, ACCENT_GOLD, 0.75f, true);

                y += 42;
            }
        }

        // Tips Card
        int tipH = 40;
        t.arred(pad, y, cardW, tipH, 6, GROUP_BG);
        t.contorno(pad, y, cardW, tipH, 6, GROUP_BORDER);
        t.texto("💡 CONSEJO EVO", pad + 8, y + 6, ACCENT_BLUE, 0.65f, true);
        t.texto("Las máquinas arcade guardan automáticamente los Top 3 récords.", pad + 8, y + 18, TEXT_SECONDARY, 0.62f, false);
        t.texto("¡Supera a tus rivales para ganar prestigio en el ranking!", pad + 8, y + 27, TEXT_SECONDARY, 0.62f, false);
        y += tipH + 8;

        this.maxScroll = Math.max(0, y - startY - visibleH);
    }

    // =========================================================================
    // 5. TAB 3: LEADERBOARD / CLASIFICACIÓN
    // =========================================================================

    private void renderLeaderboardTab(int pad, int startY, int visibleH) {
        int cardW = W - pad * 2;
        int y = startY;

        List<TournamentPlayerStats> leaderboard = TournamentStatsManager.get().getLeaderboard();
        String myName = getMyName();

        t.texto("RANKING GLOBAL DE PELEADORES", pad + 4, y, TEXT_TERTIARY, 0.65f, true);
        y += 12;

        int rank = 1;
        for (TournamentPlayerStats player : leaderboard) {
            boolean isMe = player.playerName.equalsIgnoreCase(myName);
            int itemH = 34;

            t.arred(pad, y, cardW, itemH, 6, isMe ? 0xFF14243B : GROUP_BG);
            t.contorno(pad, y, cardW, itemH, 6, isMe ? ACCENT_BLUE : GROUP_BORDER);

            // Medal / Rank
            String rankStr = (rank == 1) ? "🥇" : (rank == 2) ? "🥈" : (rank == 3) ? "🥉" : "#" + rank;
            t.texto(rankStr, pad + 6, y + 11, TEXT_PRIMARY, 0.75f, true);

            // Avatar & Name
            t.arred(pad + 24, y + 8, 18, 18, 9, 0xFF3A3A3C);
            Glifo.PESSOA.desenhar(t, pad + 27, y + 11, 0.75f, TEXT_PRIMARY);

            t.texto(player.playerName + (isMe ? " (Tú)" : ""), pad + 46, y + 8, isMe ? ACCENT_CYAN : TEXT_PRIMARY, 0.75f, true);
            t.texto(player.getTierName() + " • " + player.matchesWon + "V - " + player.matchesLost + "D", pad + 46, y + 19, TEXT_SECONDARY, 0.60f, false);

            // ELO PTS
            String eloStr = player.eloRating + " PTS";
            int eloW = Math.round(t.largura(eloStr, 0.72f));
            t.texto(eloStr, pad + cardW - eloW - 8, y + 12, ACCENT_GOLD, 0.72f, true);

            y += itemH + 6;
            rank++;
        }

        this.maxScroll = Math.max(0, y - startY - visibleH);
    }

    // =========================================================================
    // 6. TAB 4: HISTORIAL DE COMBATES
    // =========================================================================

    private void renderHistoryTab(int pad, int startY, int visibleH) {
        int cardW = W - pad * 2;
        int y = startY;

        String myName = getMyName();
        TournamentPlayerStats s = TournamentStatsManager.get().getOrCreateStats(myName);

        t.texto("HISTORIAL DE COMBATES 1v1", pad + 4, y, TEXT_TERTIARY, 0.65f, true);
        y += 12;

        if (s.matchHistory.isEmpty()) {
            t.arred(pad, y, cardW, 40, 6, GROUP_BG);
            t.meioDe("Aún no has participado en combates oficiales.", pad, cardW, y + 14, TEXT_SECONDARY, 0.68f, false);
            y += 48;
        } else {
            for (TournamentPlayerStats.MatchRecord m : s.matchHistory) {
                int itemH = 36;
                int borderCol = m.won ? ACCENT_GREEN : ACCENT_RED;

                t.arred(pad, y, cardW, itemH, 6, GROUP_BG);
                t.contorno(pad, y, cardW, itemH, 6, GROUP_BORDER);

                // Indicator Bar on left edge
                t.arred(pad, y, 4, itemH, 2, borderCol);

                // Opponent & Game
                t.texto("vs @" + m.opponent, pad + 10, y + 7, TEXT_PRIMARY, 0.78f, true);
                t.texto(m.game + " • " + formatTime(m.timestamp), pad + 10, y + 19, TEXT_SECONDARY, 0.62f, false);

                // Result Badge
                String resStr = m.won ? "VICTORIA" : "DERROTA";
                int resCol = m.won ? ACCENT_GREEN : ACCENT_RED;
                t.texto(resStr, pad + cardW - 54, y + 7, resCol, 0.68f, true);

                // Score
                String scoreStr = m.myScore + " - " + m.oppScore;
                int scW = Math.round(t.largura(scoreStr, 0.72f));
                t.texto(scoreStr, pad + cardW - scW - 8, y + 19, TEXT_PRIMARY, 0.72f, false);

                y += itemH + 6;
            }
        }

        this.maxScroll = Math.max(0, y - startY - visibleH);
    }

    private String getMyName() {
        Minecraft mc = Minecraft.getInstance();
        return (mc.player != null) ? mc.player.getGameProfile().getName() : "Alex";
    }

    private String formatTime(long timestamp) {
        long diff = System.currentTimeMillis() - timestamp;
        if (diff < 1000 * 60) return "ahora";
        if (diff < 1000 * 60 * 60) return (diff / (1000 * 60)) + "m";
        if (diff < 1000 * 60 * 60 * 24) return (diff / (1000 * 60 * 60)) + "h";
        return (diff / (1000 * 60 * 60 * 24)) + "d";
    }
}

