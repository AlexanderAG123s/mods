package com.sammwy.retrocraftcinebloco.client.peraos;

import com.mojang.blaze3d.systems.RenderSystem;
import com.sammwy.retrocraftcinebloco.RetrocraftCineBlocoMod;
import com.sammwy.retrocraftcinebloco.client.auraui.AuraCanvas;
import com.sammwy.retrocraftcinebloco.client.crypto.CryptoClientCache;
import com.sammwy.retrocraftcinebloco.crypto.CryptoModels.*;
import com.sammwy.retrocraftcinebloco.network.BridgeNetworking;
import com.sammwy.retrocraftcinebloco.network.CryptoActionPacket;
import dev.cinebloco.client.peraos.AppComum;
import dev.cinebloco.client.peraos.Mola;
import dev.cinebloco.client.peraos.Rolagem;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.Locale;

/**
 * HashNetApp: Dedicated Cryptocurrency Mining Data Center, R&D Tech Tree,
 * Blockchain PoW / Halving Monitor, Validator Staking, and Crypto-Exclusive VIP Vault.
 * Clean Institutional Obsidian UI with vector micro-icons and zero emojis.
 */
public class HashNetApp extends AppComum {

    private static final ResourceLocation ICON = new ResourceLocation(RetrocraftCineBlocoMod.MOD_ID, "textures/peraos/app/hashnet.png");

    // Institutional Obsidian Palette
    private static final int BG_APP = 0xFF0A0C10;
    private static final int BG_HEADER = 0xF50E1118;
    private static final int BG_CARD = 0xFF12161F;
    private static final int BG_INSET = 0xFF0D1017;
    private static final int BG_SEGMENT = 0xFF0E121A;
    private static final int BG_SEGMENT_ACTIVE = 0xFF212838;
    private static final int BORDER = 0xFF202736;
    private static final int BORDER_ACTIVE = 0xFF334155;

    private static final int TXT_PRIMARY = 0xFFF8FAFC;
    private static final int TXT_SECONDARY = 0xFF94A3B8;
    private static final int TXT_MUTED = 0xFF64748B;

    private static final int GREEN = 0xFF22C55E;
    private static final int RED = 0xFFEF4444;
    private static final int AMBER = 0xFFF59E0B;
    private static final int BLUE = 0xFF38BDF8;
    private static final int INDIGO = 0xFF818CF8;

    // 4 Dedicated Primary Tabs: 0 = Rigs, 1 = I+D, 2 = Red, 3 = Boveda
    private int activeTab = 0;
    private int vaultSubTab = 0; // 0 = Staking, 1 = Mercado VIP

    private final Mola tabThumbMola = new Mola(0.28f, 0.88f, 0f);
    private final Rolagem rigsScroll = new Rolagem();
    private final Rolagem researchScroll = new Rolagem();
    private final Rolagem chainScroll = new Rolagem();
    private final Rolagem vaultScroll = new Rolagem();

    private int syncTicker = 0;

    @Override
    public String id() { return "hashnet"; }

    @Override
    public String nome() { return "HashNet"; }

    @Override
    public ResourceLocation icone() { return ICON; }

    @Override
    public int fundo() { return BG_APP; }

    @Override
    public boolean barraEscura() { return false; }

    @Override
    public void abriu() {
        super.abriu();
        BridgeNetworking.sendToServer(CryptoActionPacket.requestSync());
    }

    @Override
    protected void quadro(float partialTick) {
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);

        syncTicker++;
        if (syncTicker % 80 == 0) {
            BridgeNetworking.sendToServer(CryptoActionPacket.requestSync());
        }

        AuraCanvas canvas = new AuraCanvas(t);
        canvas.drawRoundedRect(0, Y0, W, H, 0, BG_APP);

        renderHeader(canvas);

        int contentY = Y0 + 30;
        int contentH = H - 30 - 28;

        switch (activeTab) {
            case 0 -> renderRigsTab(canvas, contentY, contentH);
            case 1 -> renderResearchTab(canvas, contentY, contentH);
            case 2 -> renderChainTab(canvas, contentY, contentH);
            case 3 -> renderVaultTab(canvas, contentY, contentH);
        }

        renderBottomTabBar(canvas);
    }

    // =========================================================================
    // HEADER BAR
    // =========================================================================

    private void renderHeader(AuraCanvas canvas) {
        canvas.drawRoundedRect(0, Y0, W, 30, 0, BG_HEADER);
        canvas.drawRoundedRect(0, Y0 + 29, W, 1, 0, BORDER);

        drawHashBrandMark(canvas, 8, Y0 + 7);
        canvas.drawText("HashNet", 28, Y0 + 6, TXT_PRIMARY, 0.80f, true, false);
        String sub = switch (activeTab) {
            case 1 -> "Investigacion & I+D";
            case 2 -> "Blockchain & Halving";
            case 3 -> "Boveda & Validadores";
            default -> "Data Center Fisico";
        };
        canvas.drawText(sub, 28, Y0 + 17, TXT_MUTED, 0.50f, false, false);

        // Live Hashrate Pill on Top Right
        double mh = CryptoClientCache.getMyTotalHashRate();
        String mhStr = String.format(Locale.ROOT, "%.0f MH/s", mh);
        int pillW = Math.max(40, Math.round(canvas.getTextWidth(mhStr, 0.58f) + 12));
        int pillX = W - pillW - 8;
        canvas.drawRoundedRect(pillX, Y0 + 8, pillW, 14, 7, 0xFF0E1D2B);
        canvas.drawRoundedOutline(pillX, Y0 + 8, pillW, 14, 7, 1, 0x6638BDF8);
        canvas.drawText(mhStr, pillX + pillW / 2.0f, Y0 + 11, BLUE, 0.58f, true, true);
    }

    // =========================================================================
    // TAB 0: RIGS & DATA CENTER CONTROL
    // =========================================================================

    private void renderRigsTab(AuraCanvas canvas, int contentY, int contentH) {
        List<RigInfo> rigs = CryptoClientCache.getRigs();
        double myHash = CryptoClientCache.getMyTotalHashRate();
        int myFe = CryptoClientCache.getMyTotalFeDraw();
        double avgTemp = CryptoClientCache.getMyAverageTemp();

        double uPera = CryptoClientCache.getUnclaimedPera();
        double uNeth = CryptoClientCache.getUnclaimedNeth();
        double uQbit = CryptoClientCache.getUnclaimedQbit();

        int dashH = 92;
        int rigCardH = 66;
        int rigGap = 72;
        int totalH = dashH + 22 + Math.max(1, rigs.size()) * rigGap + (rigs.isEmpty() ? 40 : 12);

        area(0, contentY, W, contentH, rigsScroll, false);
        float scroll = rigsScroll.pos(Math.max(0, totalH - contentH));
        canvas.pushClip(0, contentY, W, contentH);

        int curY = Math.round(contentY + 6 - scroll);
        int cx = 8;
        int cw = W - 16;

        // A. Farm Overview Card
        canvas.drawRoundedRect(cx, curY, cw, dashH, 10, BG_CARD);
        canvas.drawRoundedOutline(cx, curY, cw, dashH, 10, 1, BORDER);

        int kpiW = (cw - 24) / 3;
        int kpiY = curY + 7;
        drawKpiBox(canvas, cx + 8, kpiY, kpiW, 26, "HASHRATE", String.format(Locale.ROOT, "%.0f MH/s", myHash), GREEN);
        drawKpiBox(canvas, cx + 12 + kpiW, kpiY, kpiW, 26, "ENERGIA", myFe + " FE/t", BLUE);
        int tCol = avgTemp >= 85 ? RED : (avgTemp >= 60 ? AMBER : GREEN);
        drawKpiBox(canvas, cx + 16 + kpiW * 2, kpiY, kpiW, 26, "TEMP MED", String.format(Locale.ROOT, "%.0f C", avgTemp), tCol);

        canvas.drawRoundedRect(cx + 8, curY + 38, cw - 16, 22, 6, BG_INSET);
        canvas.drawText("PENDIENTE POR RETIRAR", cx + 13, curY + 41, TXT_MUTED, 0.44f, true, false);
        String minedLine = String.format(Locale.ROOT, "%.4f PERA  |  %.4f NETH  |  %.4f QBIT", uPera, uNeth, uQbit);
        canvas.drawText(fit(canvas, minedLine, cw - 26, 0.48f), cx + 13, curY + 50, TXT_PRIMARY, 0.48f, true, false);

        int btnW = (cw - 20) / 2;
        int btnY = curY + 66;
        boolean h1 = inside(cx + 8, btnY, btnW, 18);
        canvas.drawRoundedRect(cx + 8, btnY, btnW, 18, 6, h1 ? 0xFF283347 : BG_SEGMENT_ACTIVE);
        canvas.drawRoundedOutline(cx + 8, btnY, btnW, 18, 6, 1, BORDER_ACTIVE);
        canvas.drawText("A Cartera", cx + 8 + btnW / 2.0f, btnY + 5, TXT_PRIMARY, 0.54f, true, true);
        zona(cx + 8, btnY, btnW, 18, () -> {
            clique();
            BridgeNetworking.sendToServer(CryptoActionPacket.claimMined(false));
        });

        int b2x = cx + 12 + btnW;
        boolean h2 = inside(b2x, btnY, btnW, 18);
        canvas.drawRoundedRect(b2x, btnY, btnW, 18, 6, h2 ? 0xFF2ED56E : GREEN);
        canvas.drawText("Liquidar a Banco", b2x + btnW / 2.0f, btnY + 5, 0xFF04140A, 0.54f, true, true);
        zona(b2x, btnY, btnW, 18, () -> {
            clique();
            BridgeNetworking.sendToServer(CryptoActionPacket.claimMined(true));
        });

        curY += dashH + 10;

        // B. Physical Racks List
        canvas.drawText("RACKS VINCULADOS (" + rigs.size() + ")", cx + 2, curY, TXT_MUTED, 0.50f, true, false);
        curY += 11;

        if (rigs.isEmpty()) {
            canvas.drawRoundedRect(cx, curY, cw, 74, 9, BG_CARD);
            canvas.drawRoundedOutline(cx, curY, cw, 74, 9, 1, BORDER);
            canvas.drawText("Guia de Data Center", cx + 9, curY + 8, TXT_PRIMARY, 0.62f, true, false);
            canvas.drawText("1. Coloca un Server Rack y conectalo a FE.", cx + 9, curY + 21, TXT_SECONDARY, 0.50f, false, false);
            canvas.drawText("2. Inserta Blades y GPUs/CPUs (clic derecho).", cx + 9, curY + 32, TXT_SECONDARY, 0.50f, false, false);
            canvas.drawText("3. Rodealo con hielo o ventiladores para enfriar.", cx + 9, curY + 43, BLUE, 0.50f, false, false);
            canvas.drawText("4. Repara desgaste con Cobre/Redstone o aqui.", cx + 9, curY + 54, TXT_MUTED, 0.48f, false, false);
        } else {
            int idx = 1;
            for (RigInfo rig : rigs) {
                canvas.drawRoundedRect(cx, curY, cw, rigCardH, 9, BG_CARD);
                int statusCol = colorForRigStatus(rig.statusLabel, rig.online);
                canvas.drawRoundedOutline(cx, curY, cw, rigCardH, 9, 1, BORDER);

                drawStatusDot(canvas, cx + 8, curY + 9, statusCol);
                String title = "Rack #" + idx + "  |  " + rig.shortDimension();
                canvas.drawText(fit(canvas, title, cw - 76, 0.58f), cx + 16, curY + 7, TXT_PRIMARY, 0.58f, true, false);

                int stW = Math.max(38, Math.round(canvas.getTextWidth(rig.statusLabel, 0.46f) + 10));
                int stX = cx + cw - stW - 8;
                canvas.drawRoundedRect(stX, curY + 6, stW, 11, 5, withAlpha(statusCol, 0x22));
                canvas.drawText(rig.statusLabel, stX + stW / 2.0f, curY + 8, statusCol, 0.46f, true, true);

                String specs = rig.serverBlades + "B / " + rig.gpuCount + " GPU / " + rig.cpuCount + " CPU"
                        + (rig.asicCount > 0 ? " / " + rig.asicCount + " ASIC" : "");
                canvas.drawText(fit(canvas, specs, cw - 86, 0.46f), cx + 8, curY + 19, TXT_MUTED, 0.46f, false, false);

                String perfStr = String.format(Locale.ROOT, "%.0f MH/s  %d FE", rig.hashRateMhs, rig.powerDrawFe);
                float pfW = canvas.getTextWidth(perfStr, 0.48f);
                canvas.drawText(perfStr, cx + cw - pfW - 8, curY + 19, rig.online ? GREEN : TXT_MUTED, 0.48f, true, false);

                int halfW = (cw - 22) / 2;
                int barY = curY + 30;
                int tempCol = rig.temperatureC >= 85 ? RED : (rig.temperatureC >= 60 ? AMBER : BLUE);
                String tLabel = String.format(Locale.ROOT, "%.0f C (%s)", rig.temperatureC, rig.coolingLabel);
                canvas.drawText(fit(canvas, tLabel, halfW, 0.44f), cx + 8, barY, tempCol, 0.44f, false, false);
                drawProgressBar(canvas, cx + 8, barY + 8, halfW, 4, (float) Math.min(1.0, rig.temperatureC / 110.0), tempCol);

                int rightX = cx + 14 + halfW;
                int hpCol = rig.healthPct <= 25 ? RED : (rig.healthPct <= 60 ? AMBER : GREEN);
                canvas.drawText(String.format(Locale.ROOT, "Integridad %.0f%%", rig.healthPct), rightX, barY, hpCol, 0.44f, false, false);
                drawProgressBar(canvas, rightX, barY + 8, halfW, 4, (float) (rig.healthPct / 100.0), hpCol);

                int actY = curY + 46;
                String rigKeyStr = new RigKey(rig.dimension, rig.pos).serialize();

                boolean hOc = inside(cx + 8, actY, halfW, 14);
                int ocBg = rig.overclock ? (hOc ? 0xFFEA8F08 : withAlpha(AMBER, 0x33)) : (hOc ? 0xFF263044 : BG_INSET);
                canvas.drawRoundedRect(cx + 8, actY, halfW, 14, 5, ocBg);
                canvas.drawRoundedOutline(cx + 8, actY, halfW, 14, 5, 1, rig.overclock ? AMBER : BORDER);
                canvas.drawText(rig.overclock ? "Overclock: ON" : "Overclock: OFF", cx + 8 + halfW / 2.0f, actY + 4,
                        rig.overclock ? AMBER : TXT_SECONDARY, 0.48f, true, true);
                zona(cx + 8, actY, halfW, 14, () -> {
                    clique();
                    BridgeNetworking.sendToServer(CryptoActionPacket.toggleOverclock(rigKeyStr));
                });

                boolean needsRepair = rig.healthPct < 99.0;
                boolean hRep = needsRepair && inside(rightX, actY, halfW, 14);
                double repCost = Math.max(250.0, Math.round((100.0 - rig.healthPct) * 28.0));
                String repLbl = needsRepair ? String.format(Locale.ROOT, "Reparar ($%.0f)", repCost) : "Optimo 100%";
                canvas.drawRoundedRect(rightX, actY, halfW, 14, 5, hRep ? withAlpha(GREEN, 0x33) : BG_INSET);
                canvas.drawRoundedOutline(rightX, actY, halfW, 14, 5, 1, needsRepair ? withAlpha(GREEN, 0x66) : BORDER);
                canvas.drawText(repLbl, rightX + halfW / 2.0f, actY + 4, needsRepair ? GREEN : TXT_MUTED, 0.48f, true, true);
                if (needsRepair) {
                    zona(rightX, actY, halfW, 14, () -> {
                        clique();
                        BridgeNetworking.sendToServer(CryptoActionPacket.repairRack(rigKeyStr));
                    });
                }

                idx++;
                curY += rigGap;
            }
        }

        canvas.popClip();
    }

    // =========================================================================
    // TAB 1: R&D RESEARCH TREE
    // =========================================================================

    private void renderResearchTab(AuraCanvas canvas, int contentY, int contentH) {
        PlayerResearch research = CryptoClientCache.getResearch();
        ResearchBranch[] branches = ResearchBranch.values();

        int activeH = research.isResearching() ? 42 : 0;
        int cardH = 58;
        int cardGap = 64;
        int totalH = activeH + (activeH > 0 ? 8 : 0) + branches.length * cardGap + 14;

        area(0, contentY, W, contentH, researchScroll, false);
        float scroll = researchScroll.pos(Math.max(0, totalH - contentH));
        canvas.pushClip(0, contentY, W, contentH);

        int curY = Math.round(contentY + 6 - scroll);
        int cx = 8;
        int cw = W - 16;

        if (research.isResearching()) {
            ResearchBranch activeB = ResearchBranch.byName(research.activeBranch);
            long remMs = Math.max(0L, research.researchEndMs - System.currentTimeMillis());
            float pct = research.researchDurationMs > 0L
                    ? Math.max(0f, Math.min(1f, 1.0f - ((float) remMs / (float) research.researchDurationMs)))
                    : 0.5f;

            canvas.drawRoundedRect(cx, curY, cw, activeH, 9, 0xFF101C28);
            canvas.drawRoundedOutline(cx, curY, cw, activeH, 9, 1, withAlpha(BLUE, 0x77));
            String bName = activeB != null ? activeB.title : research.activeBranch;
            canvas.drawText("EN INVESTIGACION: " + bName, cx + 9, curY + 7, BLUE, 0.52f, true, false);
            String timeStr = formatTimer(remMs / 1000L);
            float tw = canvas.getTextWidth(timeStr, 0.56f);
            canvas.drawText(timeStr, cx + cw - tw - 9, curY + 7, TXT_PRIMARY, 0.56f, true, false);
            drawProgressBar(canvas, cx + 9, curY + 22, cw - 18, 6, pct, BLUE);
            canvas.drawText(String.format(Locale.ROOT, "%.0f%% completado", pct * 100.0f), cx + 9, curY + 31, TXT_MUTED, 0.44f, false, false);
            curY += activeH + 8;
        }

        double bank = CryptoClientCache.getBankBalance();
        double myPera = holdingQty("PERA");

        for (ResearchBranch b : branches) {
            int curLvl = research.level(b);
            boolean maxed = curLvl >= b.maxLevel;
            int nextLvl = Math.min(b.maxLevel, curLvl + 1);

            canvas.drawRoundedRect(cx, curY, cw, cardH, 9, BG_CARD);
            canvas.drawRoundedOutline(cx, curY, cw, cardH, 9, 1, BORDER);

            canvas.drawText(b.title, cx + 9, curY + 7, TXT_PRIMARY, 0.62f, true, false);
            String lvlStr = "Nv. " + curLvl + "/" + b.maxLevel;
            float lw = canvas.getTextWidth(lvlStr, 0.52f);
            canvas.drawText(lvlStr, cx + cw - lw - 9, curY + 7, maxed ? GREEN : BLUE, 0.52f, true, false);

            int pipW = (cw - 18 - (b.maxLevel - 1) * 3) / b.maxLevel;
            for (int p = 0; p < b.maxLevel; p++) {
                int px = cx + 9 + p * (pipW + 3);
                canvas.drawRoundedRect(px, curY + 19, pipW, 4, 2, p < curLvl ? BLUE : 0xFF1F2736);
            }

            String detail = maxed ? "Nivel maximo alcanzado." : b.levelDetail(nextLvl);
            canvas.drawText(fit(canvas, detail, cw - 18, 0.48f), cx + 9, curY + 27, TXT_SECONDARY, 0.48f, false, false);

            if (!maxed) {
                double usdCost = b.usdCost(nextLvl);
                double peraCost = b.peraCost(nextLvl);
                long mins = b.durationSeconds(nextLvl) / 60L;
                String costStr = String.format(Locale.ROOT, "$%.0f + %.1f PERA (%dm)", usdCost, peraCost, mins);
                boolean canAfford = !research.isResearching() && bank >= usdCost && myPera + 0.0001 >= peraCost;
                canvas.drawText(fit(canvas, costStr, cw - 72, 0.46f), cx + 9, curY + 42, canAfford ? TXT_PRIMARY : TXT_MUTED, 0.46f, false, false);

                int btnW = 54;
                int btnX = cx + cw - btnW - 8;
                int btnY = curY + 38;
                boolean h = canAfford && inside(btnX, btnY, btnW, 14);
                canvas.drawRoundedRect(btnX, btnY, btnW, 14, 5, canAfford ? (h ? 0xFF56CCF2 : BLUE) : BG_INSET);
                canvas.drawText("Investigar", btnX + btnW / 2.0f, btnY + 4, canAfford ? 0xFF04141F : TXT_MUTED, 0.48f, true, true);
                if (canAfford) {
                    String bKey = b.name();
                    zona(btnX, btnY, btnW, 14, () -> {
                        clique();
                        BridgeNetworking.sendToServer(CryptoActionPacket.startResearch(bKey));
                    });
                }
            } else {
                canvas.drawText("Mejora permanente activa en tu granja.", cx + 9, curY + 42, GREEN, 0.46f, true, false);
            }

            curY += cardGap;
        }

        canvas.popClip();
    }

    // =========================================================================
    // TAB 2: BLOCKCHAIN POW & HALVING
    // =========================================================================

    private void renderChainTab(AuraCanvas canvas, int contentY, int contentH) {
        NetworkChainInfo chain = CryptoClientCache.getChainInfo();
        int totalH = 195;

        area(0, contentY, W, contentH, chainScroll, false);
        float scroll = chainScroll.pos(Math.max(0, totalH - contentH));
        canvas.pushClip(0, contentY, W, contentH);

        int curY = Math.round(contentY + 6 - scroll);
        int cx = 8;
        int cw = W - 16;

        canvas.drawRoundedRect(cx, curY, cw, 78, 10, BG_CARD);
        canvas.drawRoundedOutline(cx, curY, cw, 78, 10, 1, BORDER);

        canvas.drawText("BLOQUE EN MINADO", cx + 9, curY + 8, TXT_MUTED, 0.48f, true, false);
        canvas.drawText("#" + chain.blockHeight, cx + 9, curY + 18, TXT_PRIMARY, 0.92f, true, false);

        String pctStr = String.format(Locale.ROOT, "%.1f%%", chain.blockProgress * 100.0);
        float pw = canvas.getTextWidth(pctStr, 0.72f);
        canvas.drawText(pctStr, cx + cw - pw - 9, curY + 20, GREEN, 0.72f, true, false);

        drawProgressBar(canvas, cx + 9, curY + 37, cw - 18, 7, (float) chain.blockProgress, GREEN);

        canvas.drawText(String.format(Locale.ROOT, "Recompensa: %.3f $PERA", chain.blockReward), cx + 9, curY + 50, TXT_PRIMARY, 0.52f, true, false);
        canvas.drawText(String.format(Locale.ROOT, "Tu cuota en este bloque: %.1f%%", chain.myBlockSharePct), cx + 9, curY + 62, BLUE, 0.50f, false, false);

        curY += 86;

        canvas.drawRoundedRect(cx, curY, cw, 92, 10, BG_CARD);
        canvas.drawRoundedOutline(cx, curY, cw, 92, 10, 1, BORDER);

        canvas.drawText("TELEMETRIA DE LA RED", cx + 9, curY + 8, TXT_MUTED, 0.48f, true, false);
        drawStatRow(canvas, cx + 9, curY + 22, cw - 18, "Proximo Halving", chain.blocksToHalving + " bloques", AMBER);
        drawStatRow(canvas, cx + 9, curY + 36, cw - 18, "Hashrate Global", String.format(Locale.ROOT, "%.0f MH/s", CryptoClientCache.getGlobalHashRateMhs()), TXT_PRIMARY);
        drawStatRow(canvas, cx + 9, curY + 50, cw - 18, "Dificultad PoW", String.format(Locale.ROOT, "%.2fx", CryptoClientCache.getNetworkDifficulty()), BLUE);
        drawStatRow(canvas, cx + 9, curY + 64, cw - 18, "Ultimo Minero", fit(canvas, chain.lastMiner, cw / 2, 0.52f), GREEN);
        canvas.drawText("Cada 100 bloques la recompensa baja a la mitad.", cx + 9, curY + 79, TXT_MUTED, 0.44f, false, false);

        canvas.popClip();
    }

    // =========================================================================
    // TAB 3: BOVEDA (STAKING VALIDADOR + MERCADO VIP EXCLUSIVO CRIPTO)
    // =========================================================================

    private void renderVaultTab(AuraCanvas canvas, int contentY, int contentH) {
        int segY = contentY + 4;
        renderSegmentedControl(canvas, 8, segY, W - 16, new String[]{"Staking", "Mercado VIP"}, vaultSubTab, (idx) -> {
            vaultSubTab = idx;
            vaultScroll.ir(0);
        });

        int bodyY = segY + 22;
        int bodyH = contentH - 26;

        if (vaultSubTab == 0) {
            renderStakingSubTab(canvas, bodyY, bodyH);
        } else {
            renderVipCatalogSubTab(canvas, bodyY, bodyH);
        }
    }

    private void renderStakingSubTab(AuraCanvas canvas, int bodyY, int bodyH) {
        StakingInfo st = CryptoClientCache.getStakingInfo();
        double availPera = holdingQty("PERA");

        int totalH = 216;
        area(0, bodyY, W, bodyH, vaultScroll, false);
        float scroll = vaultScroll.pos(Math.max(0, totalH - bodyH));
        canvas.pushClip(0, bodyY, W, bodyH);

        int curY = Math.round(bodyY + 2 - scroll);
        int cx = 8;
        int cw = W - 16;

        canvas.drawRoundedRect(cx, curY, cw, 92, 10, BG_CARD);
        canvas.drawRoundedOutline(cx, curY, cw, 92, 10, 1, st.validatorActive ? withAlpha(GREEN, 0x66) : BORDER);

        drawStatusDot(canvas, cx + 9, curY + 10, st.validatorActive ? GREEN : AMBER);
        String nodeTitle = st.validatorActive ? "NODO VALIDADOR ACTIVO" : "NODO INACTIVO (Min. 5 PERA)";
        canvas.drawText(fit(canvas, nodeTitle, cw - 24, 0.52f), cx + 17, curY + 8, st.validatorActive ? GREEN : AMBER, 0.52f, true, false);

        int halfW = (cw - 22) / 2;
        drawKpiBox(canvas, cx + 8, curY + 21, halfW, 28, "TU STAKING", String.format(Locale.ROOT, "%.2f PERA", st.myStakedPera), TXT_PRIMARY);
        double myShare = st.totalServerStakedPera > 0.01 ? (st.myStakedPera / st.totalServerStakedPera) * 100.0 : 0.0;
        drawKpiBox(canvas, cx + 14 + halfW, curY + 21, halfW, 28, "CUOTA DE RED", String.format(Locale.ROOT, "%.1f%%", myShare), BLUE);

        canvas.drawRoundedRect(cx + 8, curY + 54, cw - 16, 16, 5, BG_INSET);
        String divStr = String.format(Locale.ROOT, "Dividendos: $%.1f + %.4f PERA", st.unclaimedStakeUsd, st.unclaimedStakePera);
        canvas.drawText(fit(canvas, divStr, cw - 24, 0.48f), cx + 13, curY + 59, GREEN, 0.48f, true, false);

        boolean hClaim = inside(cx + 8, curY + 73, cw - 16, 14);
        canvas.drawRoundedRect(cx + 8, curY + 73, cw - 16, 14, 5, hClaim ? 0xFF2ED56E : GREEN);
        canvas.drawText("Reclamar Dividendos", cx + cw / 2.0f, curY + 77, 0xFF04140A, 0.52f, true, true);
        zona(cx + 8, curY + 73, cw - 16, 14, () -> {
            clique();
            BridgeNetworking.sendToServer(CryptoActionPacket.claimStakeRewards());
        });

        curY += 100;

        canvas.drawRoundedRect(cx, curY, cw, 100, 10, BG_CARD);
        canvas.drawRoundedOutline(cx, curY, cw, 100, 10, 1, BORDER);

        canvas.drawText("GESTION DE STAKING", cx + 9, curY + 8, TXT_MUTED, 0.48f, true, false);
        canvas.drawText(String.format(Locale.ROOT, "Disponible en cartera: %.3f PERA", availPera), cx + 9, curY + 19, TXT_SECONDARY, 0.50f, false, false);

        int btnW = (cw - 24) / 3;
        canvas.drawText("Bloquear PERA:", cx + 9, curY + 32, GREEN, 0.48f, true, false);
        double[] depAmts = {1.0, 5.0, Math.max(1.0, availPera)};
        String[] depLbls = {"+1 PERA", "+5 PERA", "MAX"};
        for (int i = 0; i < 3; i++) {
            int bx = cx + 8 + i * (btnW + 4);
            int by = curY + 41;
            boolean h = inside(bx, by, btnW, 15);
            canvas.drawRoundedRect(bx, by, btnW, 15, 5, h ? GREEN : withAlpha(GREEN, 0x22));
            canvas.drawRoundedOutline(bx, by, btnW, 15, 5, 1, withAlpha(GREEN, 0x66));
            canvas.drawText(depLbls[i], bx + btnW / 2.0f, by + 4, h ? 0xFF04140A : GREEN, 0.48f, true, true);
            double amt = depAmts[i];
            zona(bx, by, btnW, 15, () -> {
                clique();
                BridgeNetworking.sendToServer(CryptoActionPacket.stakePera(amt));
            });
        }

        canvas.drawText("Retirar a Cartera:", cx + 9, curY + 62, AMBER, 0.48f, true, false);
        double[] wAmts = {1.0, 5.0, Math.max(1.0, st.myStakedPera)};
        String[] wLbls = {"-1 PERA", "-5 PERA", "TODO"};
        for (int i = 0; i < 3; i++) {
            int bx = cx + 8 + i * (btnW + 4);
            int by = curY + 71;
            boolean h = inside(bx, by, btnW, 15);
            canvas.drawRoundedRect(bx, by, btnW, 15, 5, h ? AMBER : withAlpha(AMBER, 0x20));
            canvas.drawRoundedOutline(bx, by, btnW, 15, 5, 1, withAlpha(AMBER, 0x55));
            canvas.drawText(wLbls[i], bx + btnW / 2.0f, by + 4, h ? 0xFF1A1002 : AMBER, 0.48f, true, true);
            double amt = wAmts[i];
            zona(bx, by, btnW, 15, () -> {
                clique();
                BridgeNetworking.sendToServer(CryptoActionPacket.unstakePera(amt));
            });
        }

        canvas.drawText("Los validadores cobran el 60% de comisiones de PeraTrade.", cx + 9, curY + 90, TXT_MUTED, 0.43f, false, false);

        canvas.popClip();
    }

    private void renderVipCatalogSubTab(AuraCanvas canvas, int bodyY, int bodyH) {
        VipOffer[] offers = VipOffer.values();
        double pPera = holdingQty("PERA");
        double pNeth = holdingQty("NETH");
        double pQbit = holdingQty("QBIT");

        int cardH = 44;
        int cardGap = 50;
        int totalH = 26 + offers.length * cardGap + 12;

        area(0, bodyY, W, bodyH, vaultScroll, false);
        float scroll = vaultScroll.pos(Math.max(0, totalH - bodyH));
        canvas.pushClip(0, bodyY, W, bodyH);

        int curY = Math.round(bodyY + 2 - scroll);
        int cx = 8;
        int cw = W - 16;

        canvas.drawRoundedRect(cx, curY, cw, 18, 6, BG_INSET);
        canvas.drawRoundedOutline(cx, curY, cw, 18, 6, 1, BORDER);
        String balStrip = String.format(Locale.ROOT, "PERA %.2f   |   NETH %.2f   |   QBIT %.2f", pPera, pNeth, pQbit);
        canvas.drawText(fit(canvas, balStrip, cw - 12, 0.48f), cx + cw / 2.0f, curY + 5, TXT_SECONDARY, 0.48f, true, true);
        curY += 24;

        for (VipOffer offer : offers) {
            double myBal = holdingQty(offer.currency);
            boolean canBuy = myBal + 0.0001 >= offer.price;
            int curCol = switch (offer.currency) {
                case "NETH" -> AMBER;
                case "QBIT" -> INDIGO;
                default -> GREEN;
            };

            canvas.drawRoundedRect(cx, curY, cw, cardH, 8, BG_CARD);
            canvas.drawRoundedOutline(cx, curY, cw, cardH, 8, 1, canBuy ? withAlpha(curCol, 0x55) : BORDER);

            canvas.drawText(fit(canvas, offer.title, cw - 68, 0.58f), cx + 9, curY + 7, TXT_PRIMARY, 0.58f, true, false);
            canvas.drawText(fit(canvas, offer.subtitle, cw - 68, 0.46f), cx + 9, curY + 19, TXT_MUTED, 0.46f, false, false);

            String priceTag = String.format(Locale.ROOT, "%.1f $%s", offer.price, offer.currency);
            canvas.drawText(priceTag, cx + 9, curY + 31, curCol, 0.50f, true, false);

            int btnW = 50;
            int btnX = cx + cw - btnW - 8;
            int btnY = curY + 14;
            boolean h = canBuy && inside(btnX, btnY, btnW, 16);
            canvas.drawRoundedRect(btnX, btnY, btnW, 16, 6, canBuy ? (h ? 0xFF2ED56E : curCol) : BG_INSET);
            canvas.drawText("Canjear", btnX + btnW / 2.0f, btnY + 4, canBuy ? 0xFF061018 : TXT_MUTED, 0.50f, true, true);

            if (canBuy) {
                String offerId = offer.id;
                zona(btnX, btnY, btnW, 16, () -> {
                    clique();
                    BridgeNetworking.sendToServer(CryptoActionPacket.buyVipOffer(offerId));
                });
            }

            curY += cardGap;
        }

        canvas.popClip();
    }

    // =========================================================================
    // BOTTOM NAVIGATION BAR (4 TABS: RIGS | I+D | RED | BOVEDA)
    // =========================================================================

    private void renderBottomTabBar(AuraCanvas canvas) {
        int barH = 28;
        int barY = Y0 + H - barH;
        canvas.drawRoundedRect(0, barY, W, barH, 0, BG_HEADER);
        canvas.drawRoundedRect(0, barY, W, 1, 0, BORDER);

        String[] labels = {"Rigs", "I+D", "Red", "Boveda"};
        float tabW = W / 4.0f;

        tabThumbMola.alvo(activeTab * tabW);
        float thumbX = tabThumbMola.get();
        canvas.drawRoundedRect(Math.round(thumbX + 10), barY, Math.round(tabW - 20), 2, 1, BLUE);

        for (int i = 0; i < 4; i++) {
            float tx = i * tabW;
            boolean sel = (activeTab == i);
            int txtCol = sel ? TXT_PRIMARY : TXT_MUTED;
            int iconCol = sel ? BLUE : TXT_MUTED;

            int cx = Math.round(tx + tabW / 2.0f);
            drawTabIcon(canvas, i, cx, barY + 6, iconCol);
            canvas.drawText(labels[i], cx, barY + 17, txtCol, 0.50f, sel, true);

            final int tabIdx = i;
            zona(Math.round(tx), barY, Math.round(tabW), barH, () -> {
                if (activeTab != tabIdx) {
                    clique();
                    activeTab = tabIdx;
                    BridgeNetworking.sendToServer(CryptoActionPacket.requestSync());
                }
            });
        }
    }

    // =========================================================================
    // VECTOR MICRO-ICONS & UTILITIES
    // =========================================================================

    private void drawHashBrandMark(AuraCanvas canvas, int x, int y) {
        canvas.drawRoundedRect(x, y, 15, 15, 4, 0xFF0E1D2B);
        canvas.drawRoundedOutline(x, y, 15, 15, 4, 1, 0x7738BDF8);
        canvas.drawRoundedOutline(x + 3, y + 3, 9, 4, 1, 1, BLUE);
        canvas.drawRoundedOutline(x + 3, y + 8, 9, 4, 1, 1, BLUE);
        canvas.drawRoundedRect(x + 10, y + 4, 1, 2, 0, GREEN);
        canvas.drawRoundedRect(x + 10, y + 9, 1, 2, 0, GREEN);
    }

    private void drawTabIcon(AuraCanvas canvas, int idx, int cx, int y, int col) {
        switch (idx) {
            case 0 -> { // Rigs: server blades
                canvas.drawRoundedOutline(cx - 6, y, 12, 4, 1, 1, col);
                canvas.drawRoundedOutline(cx - 6, y + 5, 12, 4, 1, 1, col);
                canvas.drawRoundedRect(cx + 3, y + 1, 1, 2, 0, col);
                canvas.drawRoundedRect(cx + 3, y + 6, 1, 2, 0, col);
            }
            case 1 -> { // I+D: ascending nodes
                canvas.drawRoundedOutline(cx - 5, y + 5, 3, 3, 1, 1, col);
                canvas.drawRoundedOutline(cx - 1, y + 2, 3, 3, 1, 1, col);
                canvas.drawRoundedOutline(cx + 3, y, 3, 3, 1, 1, col);
            }
            case 2 -> { // Red: linked chain blocks
                canvas.drawRoundedOutline(cx - 6, y + 2, 5, 5, 1, 1, col);
                canvas.drawRoundedRect(cx - 1, y + 4, 3, 1, 0, col);
                canvas.drawRoundedOutline(cx + 2, y + 2, 5, 5, 1, 1, col);
            }
            case 3 -> { // Boveda: vault frame + core
                canvas.drawRoundedOutline(cx - 5, y, 10, 8, 2, 1, col);
                canvas.drawRoundedRect(cx - 2, y + 3, 4, 2, 1, col);
            }
        }
    }

    private void drawStatusDot(AuraCanvas canvas, int x, int y, int color) {
        canvas.drawRoundedRect(x - 1, y - 1, 6, 6, 3, withAlpha(color, 0x33));
        canvas.drawRoundedRect(x, y, 4, 4, 2, color);
    }

    private void drawProgressBar(AuraCanvas canvas, int x, int y, int w, int h, float frac, int color) {
        float clamped = Math.max(0f, Math.min(1f, frac));
        canvas.drawRoundedRect(x, y, w, h, h / 2, 0xFF1C2332);
        int fillW = Math.round(w * clamped);
        if (fillW > 0) {
            canvas.drawRoundedRect(x, y, Math.max(h, fillW), h, h / 2, color);
        }
    }

    private void drawKpiBox(AuraCanvas canvas, int x, int y, int w, int h, String label, String val, int valCol) {
        canvas.drawRoundedRect(x, y, w, h, 6, BG_INSET);
        canvas.drawText(fit(canvas, label, w - 6, 0.42f), x + 5, y + 4, TXT_MUTED, 0.42f, true, false);
        canvas.drawText(fit(canvas, val, w - 6, 0.56f), x + 5, y + 13, valCol, 0.56f, true, false);
    }

    private void drawStatRow(AuraCanvas canvas, int x, int y, int w, String label, String value, int valCol) {
        canvas.drawText(label, x, y, TXT_SECONDARY, 0.50f, false, false);
        float vw = canvas.getTextWidth(value, 0.52f);
        canvas.drawText(value, x + w - vw, y, valCol, 0.52f, true, false);
    }

    private void renderSegmentedControl(AuraCanvas canvas, int x, int y, int w, String[] labels, int activeIdx, java.util.function.IntConsumer onSelect) {
        int h = 18;
        canvas.drawRoundedRect(x, y, w, h, 7, BG_SEGMENT);
        canvas.drawRoundedOutline(x, y, w, h, 7, 1, BORDER);

        int count = labels.length;
        int segW = (w - 4) / count;
        for (int i = 0; i < count; i++) {
            int sx = x + 2 + i * segW;
            boolean sel = (i == activeIdx);
            if (sel) {
                canvas.drawRoundedRect(sx, y + 2, segW, h - 4, 5, BG_SEGMENT_ACTIVE);
            }
            canvas.drawText(labels[i], sx + segW / 2.0f, y + 5, sel ? TXT_PRIMARY : TXT_MUTED, 0.52f, sel, true);
            final int idx = i;
            zona(sx, y, segW, h, () -> {
                if (activeIdx != idx) {
                    clique();
                    onSelect.accept(idx);
                }
            });
        }
    }

    private double holdingQty(String sym) {
        HoldingEntry h = CryptoClientCache.getHolding(sym);
        return h != null ? h.quantity : 0.0;
    }

    private boolean inside(int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static int withAlpha(int rgb, int alpha) {
        return ((alpha & 0xFF) << 24) | (rgb & 0x00FFFFFF);
    }

    private static int colorForRigStatus(String st, boolean online) {
        if ("OVERCLOCK".equals(st) || "THROTTLE".equals(st) || "BLOQ. I+D".equals(st)) return AMBER;
        if ("SOBRECALOR".equals(st) || "DANADO".equals(st) || "SIN FE".equals(st)) return RED;
        return online ? GREEN : TXT_MUTED;
    }

    private static String fit(AuraCanvas canvas, String text, int maxW, float scale) {
        if (text == null) return "";
        if (canvas.getTextWidth(text, scale) <= maxW) return text;
        String t = text;
        while (t.length() > 3 && canvas.getTextWidth(t + "..", scale) > maxW) {
            t = t.substring(0, t.length() - 1);
        }
        return t + "..";
    }

    private static String formatTimer(long totalSec) {
        long m = totalSec / 60L;
        long s = totalSec % 60L;
        return String.format(Locale.ROOT, "%02d:%02d", m, s);
    }
}
