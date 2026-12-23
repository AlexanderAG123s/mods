package com.sammwy.retrocraftcinebloco.client.peraos;

import com.mojang.blaze3d.systems.RenderSystem;
import com.sammwy.retrocraftcinebloco.RetrocraftCineBlocoMod;
import com.sammwy.retrocraftcinebloco.client.auraui.AuraCanvas;
import com.sammwy.retrocraftcinebloco.client.crypto.CryptoClientCache;
import com.sammwy.retrocraftcinebloco.client.hud.DynamicIslandHud;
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
 * PeraTradeApp: Dedicated Stock Market & Trading Pro Application.
 * 4 Clean Direct Tabs: Mercado | Spot | Futuros | Licencia (Zero emojis, Obsidian Fintech UI).
 */
public class PeraTradeApp extends AppComum {

    private static final ResourceLocation ICON = new ResourceLocation(RetrocraftCineBlocoMod.MOD_ID, "textures/peraos/app/trade.png");

    // Institutional Dark Palette
    private static final int BG_APP = 0xFF0A0C10;
    private static final int BG_HEADER = 0xF50E1118;
    private static final int BG_CARD = 0xFF12161F;
    private static final int BG_CARD_HOVER = 0xFF181E2B;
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

    // 4 Dedicated Trading Tabs: 0 = Mercado, 1 = Spot, 2 = Futuros, 3 = Licencia
    private int activeTab = 0;
    private final Mola tabThumbMola = new Mola(0.28f, 0.88f, 0f);
    private String selectedSymbol = "PTEC";

    // Real-time Chart & Technical Analysis Controls
    private boolean candlestickMode = true; // true = Velas Japonesas, false = Linea/Area
    private boolean showEma = true;         // EMA 7 (Cyan) & EMA 20 (Amber)
    private boolean showRsi = true;         // RSI(14) Oscillator strip
    private int assetFilter = 0;            // 0 = Todos, 1 = Acciones, 2 = Cripto

    private boolean futuresLong = true;
    private int futuresLeverage = 2;
    private double futuresMargin = 250.0;

    private final Rolagem marketScroll = new Rolagem();
    private final Rolagem spotScroll = new Rolagem();
    private final Rolagem futuresScroll = new Rolagem();
    private final Rolagem licenseScroll = new Rolagem();

    private int syncTicker = 0;

    @Override
    public String id() { return "peratrade"; }

    @Override
    public String nome() { return "PeraTrade"; }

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
        if (syncTicker % 40 == 0) {
            BridgeNetworking.sendToServer(CryptoActionPacket.requestSync());
        }

        AuraCanvas canvas = new AuraCanvas(t);
        canvas.drawRoundedRect(0, Y0, W, H, 0, BG_APP);

        renderHeader(canvas);

        int contentY = Y0 + 30;
        int contentH = H - 30 - 28;

        switch (activeTab) {
            case 0 -> renderMarketTab(canvas, contentY, contentH);
            case 1 -> renderSpotTab(canvas, contentY, contentH);
            case 2 -> renderFuturesTab(canvas, contentY, contentH);
            case 3 -> renderLicenseTab(canvas, contentY, contentH);
        }

        renderBottomTabBar(canvas);
    }

    // =========================================================================
    // HEADER BAR
    // =========================================================================

    private void renderHeader(AuraCanvas canvas) {
        canvas.drawRoundedRect(0, Y0, W, 30, 0, BG_HEADER);
        canvas.drawRoundedRect(0, Y0 + 29, W, 1, 0, BORDER);

        drawBrandMark(canvas, 8, Y0 + 7);
        canvas.drawText("PeraTrade", 28, Y0 + 6, TXT_PRIMARY, 0.80f, true, false);

        // Live streaming pulse dot next to subtitle
        boolean pulseOn = ((System.currentTimeMillis() / 700L) % 2L) == 0L;
        canvas.drawRoundedRect(28, Y0 + 18, 4, 4, 2, pulseOn ? GREEN : withAlpha(GREEN, 0x55));
        String sub = switch (activeTab) {
            case 1 -> "Spot en Vivo";
            case 2 -> "Futuros en Vivo";
            case 3 -> "Licencia de Trader";
            default -> "Graficas en Vivo";
        };
        canvas.drawText(sub, 35, Y0 + 17, TXT_MUTED, 0.50f, false, false);

        double bank = CryptoClientCache.getBankBalance();
        String balStr = formatUsdCompact(bank);
        int pillW = Math.max(38, Math.round(canvas.getTextWidth(balStr, 0.62f) + 12));
        int pillX = W - pillW - 8;
        canvas.drawRoundedRect(pillX, Y0 + 8, pillW, 14, 7, 0xFF14241C);
        canvas.drawRoundedOutline(pillX, Y0 + 8, pillW, 14, 7, 1, 0x5522C55E);
        canvas.drawText(balStr, pillX + pillW / 2.0f, Y0 + 11, GREEN, 0.62f, true, true);
    }

    // =========================================================================
    // TAB 0: MERCADO & TERMINAL GRAFICO EN TIEMPO REAL
    // =========================================================================

    private void renderMarketTab(AuraCanvas canvas, int contentY, int contentH) {
        List<MarketAsset> allAssets = CryptoClientCache.getAssets();
        List<MarketAsset> filtered = new java.util.ArrayList<>();
        for (MarketAsset a : allAssets) {
            if (assetFilter == 1 && a.type != AssetType.STOCK) continue;
            if (assetFilter == 2 && a.type != AssetType.CRYPTO) continue;
            filtered.add(a);
        }

        MarketAsset selected = CryptoClientCache.getAsset(selectedSymbol);
        if (selected == null && !allAssets.isEmpty()) {
            selected = allAssets.get(0);
            selectedSymbol = selected.symbol;
        }

        int newsH = 22;
        int chartCardH = showRsi ? 208 : 184;
        int filterH = 18;
        int rowH = 38;
        int rowGap = 44;
        int totalH = newsH + 6 + chartCardH + 10 + filterH + 14 + (filtered.size() * rowGap) + 12;

        area(0, contentY, W, contentH, marketScroll, false);
        float scroll = marketScroll.pos(Math.max(0, totalH - contentH));
        canvas.pushClip(0, contentY, W, contentH);

        int curY = Math.round(contentY + 6 - scroll);
        int cx = 8;
        int cw = W - 16;

        // Macro Market Bulletin
        canvas.drawRoundedRect(cx, curY, cw, newsH, 7, 0xFF101722);
        canvas.drawRoundedOutline(cx, curY, cw, newsH, 7, 1, withAlpha(BLUE, 0x44));
        canvas.drawText("BOLETIN MACRO", cx + 7, curY + 3, BLUE, 0.42f, true, false);
        canvas.drawText(fit(canvas, CryptoClientCache.getMarketNews(), cw - 14, 0.46f), cx + 7, curY + 12, TXT_SECONDARY, 0.46f, false, false);
        curY += newsH + 6;

        // Featured Real-Time Technical Chart Terminal
        if (selected != null) {
            selected.ensureCandlesSynthesized();
            List<Candle> candles = selected.candles;
            boolean isUp = selected.getChange24hPercent() >= 0;
            int trendCol = isUp ? GREEN : RED;

            double[] ema7 = computeEma(candles, 7);
            double[] ema20 = computeEma(candles, 20);
            double[] rsiSeries = computeRsiSeries(candles, 14);
            double curRsi = rsiSeries.length > 0 ? rsiSeries[rsiSeries.length - 1] : 50.0;
            double support = computeSupport(candles);
            double resistance = computeResistance(candles);
            double entryLine = getOpenEntryLine(selected.symbol);
            double liqLine = getOpenLiqLine(selected.symbol);

            canvas.drawRoundedRect(cx, curY, cw, chartCardH, 10, BG_CARD);
            canvas.drawRoundedOutline(cx, curY, cw, chartCardH, 10, 1, BORDER);

            // Row 1: Symbol + Regime + Live Price
            canvas.drawText(selected.symbol, cx + 8, curY + 6, TXT_PRIMARY, 0.80f, true, false);
            float symW = canvas.getTextWidth(selected.symbol, 0.80f);

            String regText = selected.regime.label;
            int regW = Math.round(canvas.getTextWidth(regText, 0.46f) + 8);
            int regX = cx + 12 + Math.round(symW);
            int regCol = selected.regime.badgeColor;
            canvas.drawRoundedRect(regX, curY + 6, regW, 10, 5, withAlpha(regCol, 0x26));
            canvas.drawText(regText, regX + regW / 2.0f, curY + 8, regCol, 0.46f, true, true);

            canvas.drawText(fit(canvas, selected.name, cw / 2, 0.48f), cx + 8, curY + 17, TXT_MUTED, 0.48f, false, false);

            String priceStr = selected.formatPrice();
            float pW = canvas.getTextWidth(priceStr, 0.80f);
            canvas.drawText(priceStr, cx + cw - pW - 8, curY + 6, TXT_PRIMARY, 0.80f, true, false);

            String chgStr = (isUp ? "+" : "") + String.format(Locale.ROOT, "%.1f%%", selected.getChange24hPercent());
            float cW = canvas.getTextWidth(chgStr, 0.54f);
            canvas.drawText(chgStr, cx + cw - cW - 8, curY + 17, trendCol, 0.54f, true, false);

            // Row 2: Chart Controls (Velas | Linea | EMA | RSI + LIVE badge)
            int ctrlY = curY + 28;
            int bx = cx + 8;
            bx = drawMiniToggle(canvas, bx, ctrlY, "Velas", candlestickMode, GREEN, () -> candlestickMode = true) + 3;
            bx = drawMiniToggle(canvas, bx, ctrlY, "Linea", !candlestickMode, GREEN, () -> candlestickMode = false) + 5;
            bx = drawMiniToggle(canvas, bx, ctrlY, "EMA", showEma, BLUE, () -> showEma = !showEma) + 3;
            drawMiniToggle(canvas, bx, ctrlY, "RSI", showRsi, INDIGO, () -> showRsi = !showRsi);

            boolean liveBeat = ((System.currentTimeMillis() / 650L) % 2L) == 0L;
            String liveTxt = "LIVE 2s";
            float lw = canvas.getTextWidth(liveTxt, 0.42f);
            canvas.drawRoundedRect(cx + cw - Math.round(lw) - 16, ctrlY + 4, 4, 4, 2, liveBeat ? GREEN : withAlpha(GREEN, 0x44));
            canvas.drawText(liveTxt, cx + cw - lw - 9, ctrlY + 3, TXT_SECONDARY, 0.42f, true, false);

            // Main Interactive Pro Chart
            int plotX = cx + 6;
            int plotY = curY + 53;
            int plotW = cw - 12;
            int plotH = 82;
            canvas.drawRoundedRect(plotX, plotY, plotW, plotH, 7, BG_INSET);
            canvas.drawRoundedOutline(plotX, plotY, plotW, plotH, 7, 1, 0xFF1A202E);

            int hoveredIdx = canvas.drawProChart(
                    plotX + 3, plotY + 2, plotW - 6, plotH - 4,
                    candles, candlestickMode, showEma, ema7, ema20,
                    support, resistance, entryLine, liqLine,
                    mx, my, true
            );

            // Row 3 (OHLC / EMA Telemetry strip directly above chart)
            Candle refCandle = (hoveredIdx >= 0 && hoveredIdx < candles.size())
                    ? candles.get(hoveredIdx)
                    : (candles.isEmpty() ? null : candles.get(candles.size() - 1));
            if (refCandle != null) {
                boolean refUp = refCandle.close >= refCandle.open;
                String ohlc = String.format(Locale.ROOT, "O:%s  H:%s  L:%s  C:%s",
                        formatShortPrice(refCandle.open),
                        formatShortPrice(refCandle.high),
                        formatShortPrice(refCandle.low),
                        formatShortPrice(refCandle.close));
                canvas.drawText(fit(canvas, ohlc, cw - 16, 0.42f), cx + 8, curY + 43,
                        hoveredIdx >= 0 ? TXT_PRIMARY : (refUp ? GREEN : RED), 0.42f, hoveredIdx >= 0, false);
            }

            // Optional RSI(14) Oscillator Strip
            int nextY = plotY + plotH + 4;
            if (showRsi) {
                canvas.drawRsiStrip(plotX, nextY, plotW, 20, rsiSeries, curRsi);
                nextY += 24;
            }

            // Prediction Telemetry 3-Pill Bar (Soporte | Resistencia | Senal Tecnica)
            int pBoxW = (cw - 20) / 3;
            double lastEma7 = ema7.length > 0 ? ema7[ema7.length - 1] : selected.currentPrice;
            double lastEma20 = ema20.length > 0 ? ema20[ema20.length - 1] : selected.currentPrice;
            String signalTxt = computeSignalLabel(lastEma7, lastEma20, curRsi);
            int signalCol = computeSignalColor(signalTxt);

            drawCompactMetric(canvas, cx + 6, nextY, pBoxW, 20, "SOPORTE", formatShortPrice(support), GREEN);
            drawCompactMetric(canvas, cx + 10 + pBoxW, nextY, pBoxW, 20, "RESIST.", formatShortPrice(resistance), RED);
            drawCompactMetric(canvas, cx + 14 + pBoxW * 2, nextY, pBoxW, 20, "SENAL", signalTxt, signalCol);

            // Footer: 24h Range + Quick Trade Buttons
            int btmY = nextY + 24;
            String range = String.format(Locale.ROOT, "24h %s-%s", formatShortPrice(selected.low24h), formatShortPrice(selected.high24h));
            canvas.drawText(fit(canvas, range, cw - 102, 0.46f), cx + 8, btmY + 5, TXT_MUTED, 0.46f, false, false);

            int btnFutW = 46;
            int btnSpotW = 42;
            int btnFutX = cx + cw - btnFutW - 7;
            int btnSpotX = btnFutX - btnSpotW - 4;

            boolean hSpot = inside(btnSpotX, btmY, btnSpotW, 16);
            canvas.drawRoundedRect(btnSpotX, btmY, btnSpotW, 16, 6, hSpot ? 0xFF2ED56E : GREEN);
            canvas.drawText("Spot", btnSpotX + btnSpotW / 2.0f, btmY + 4, 0xFF04140A, 0.54f, true, true);
            zona(btnSpotX, btmY, btnSpotW, 16, () -> { clique(); activeTab = 1; });

            boolean hFut = inside(btnFutX, btmY, btnFutW, 16);
            canvas.drawRoundedRect(btnFutX, btmY, btnFutW, 16, 6, hFut ? 0xFF263044 : BG_SEGMENT_ACTIVE);
            canvas.drawRoundedOutline(btnFutX, btmY, btnFutW, 16, 6, 1, BORDER_ACTIVE);
            canvas.drawText("Futuros", btnFutX + btnFutW / 2.0f, btmY + 4, TXT_PRIMARY, 0.54f, true, true);
            zona(btnFutX, btmY, btnFutW, 16, () -> { clique(); activeTab = 2; });

            curY += chartCardH + 10;
        }

        // Category Filter Strip (Todos | Acciones | Cripto)
        String[] filterLabels = {"Todos", "Acciones", "Cripto"};
        int fW = (cw - 8) / 3;
        for (int i = 0; i < 3; i++) {
            int fx = cx + i * (fW + 4);
            boolean active = (assetFilter == i);
            canvas.drawRoundedRect(fx, curY, fW, 15, 5, active ? BG_SEGMENT_ACTIVE : BG_SEGMENT);
            canvas.drawRoundedOutline(fx, curY, fW, 15, 5, 1, active ? BLUE : BORDER);
            canvas.drawText(filterLabels[i], fx + fW / 2.0f, curY + 4, active ? TXT_PRIMARY : TXT_MUTED, 0.48f, active, true);
            final int fi = i;
            zona(fx, curY, fW, 15, () -> { clique(); assetFilter = fi; });
        }
        curY += filterH + 3;

        // Asset List
        canvas.drawText("ACTIVOS COTIZADOS (" + filtered.size() + ")", cx + 2, curY, TXT_MUTED, 0.48f, true, false);
        curY += 11;

        for (MarketAsset asset : filtered) {
            if (curY + rowH >= contentY - 10 && curY <= contentY + contentH + 10) {
                boolean isSel = asset.symbol.equalsIgnoreCase(selectedSymbol);
                boolean isHover = inside(cx, curY, cw, rowH);
                boolean up = asset.getChange24hPercent() >= 0;
                int lineCol = up ? GREEN : RED;

                canvas.drawRoundedRect(cx, curY, cw, rowH, 8, isSel ? 0xFF171E2C : (isHover ? BG_CARD_HOVER : BG_CARD));
                canvas.drawRoundedOutline(cx, curY, cw, rowH, 8, 1, isSel ? withAlpha(BLUE, 0x99) : BORDER);

                boolean isCrypto = asset.type == AssetType.CRYPTO;
                int monoCol = isCrypto ? BLUE : INDIGO;
                canvas.drawRoundedRect(cx + 6, curY + 7, 24, 24, 6, withAlpha(monoCol, 0x1E));
                canvas.drawRoundedOutline(cx + 6, curY + 7, 24, 24, 6, 1, withAlpha(monoCol, 0x44));
                String shortSym = asset.symbol.length() > 4 ? asset.symbol.substring(0, 4) : asset.symbol;
                canvas.drawText(shortSym, cx + 18, curY + 15, monoCol, 0.50f, true, true);

                canvas.drawText(asset.symbol, cx + 35, curY + 8, TXT_PRIMARY, 0.68f, true, false);
                canvas.drawText(fit(canvas, asset.name, cw - 122, 0.50f), cx + 35, curY + 21, TXT_MUTED, 0.50f, false, false);

                int sparkW = 30;
                int sparkX = cx + cw - 82;
                if (sparkX > cx + 78) {
                    canvas.drawAreaChart(sparkX, curY + 10, sparkW, 18, asset.priceHistory, lineCol);
                }

                String pStr = asset.formatPrice();
                float pw = canvas.getTextWidth(pStr, 0.66f);
                canvas.drawText(pStr, cx + cw - pw - 7, curY + 7, TXT_PRIMARY, 0.66f, true, false);

                String cStr = asset.formatChange();
                int cPillW = Math.max(32, Math.round(canvas.getTextWidth(cStr, 0.50f) + 8));
                int cPillX = cx + cw - cPillW - 7;
                canvas.drawRoundedRect(cPillX, curY + 20, cPillW, 11, 5, withAlpha(lineCol, 0x22));
                canvas.drawText(cStr, cPillX + cPillW / 2.0f, curY + 22, lineCol, 0.50f, true, true);

                String clickSym = asset.symbol;
                zona(cx, curY, cw, rowH, () -> {
                    clique();
                    selectedSymbol = clickSym;
                    marketScroll.ir(0);
                });
            }
            curY += rowGap;
        }

        canvas.popClip();
    }

    // =========================================================================
    // TAB 1: SPOT (PORTFOLIO + EXECUTION TERMINAL)
    // =========================================================================

    private void renderSpotTab(AuraCanvas canvas, int contentY, int contentH) {
        List<MarketAsset> assets = CryptoClientCache.getAssets();
        List<HoldingEntry> holdings = CryptoClientCache.getHoldings();
        TraderProfile prof = CryptoClientCache.getTraderProfile();
        MarketAsset selected = CryptoClientCache.getAsset(selectedSymbol);
        if (selected == null && !assets.isEmpty()) {
            selected = assets.get(0);
            selectedSymbol = selected.symbol;
        }

        int summaryH = 48;
        int terminalH = 132;
        int rowH = 44;
        int rowGap = 50;
        int totalH = summaryH + terminalH + 34 + Math.max(1, holdings.size()) * rowGap + 14;

        area(0, contentY, W, contentH, spotScroll, false);
        float scroll = spotScroll.pos(Math.max(0, totalH - contentH));
        canvas.pushClip(0, contentY, W, contentH);

        int curY = Math.round(contentY + 6 - scroll);
        int cx = 8;
        int cw = W - 16;

        // Portfolio Summary Card
        double bankBal = CryptoClientCache.getBankBalance();
        double portfolioVal = CryptoClientCache.getTotalPortfolioMarketValue();
        double totalPnl = CryptoClientCache.getTotalUnrealizedPnL();
        boolean pnlUp = totalPnl >= 0;

        canvas.drawRoundedRect(cx, curY, cw, summaryH, 10, BG_CARD);
        canvas.drawRoundedOutline(cx, curY, cw, summaryH, 10, 1, BORDER);

        canvas.drawText("PATRIMONIO EN ACTIVOS", cx + 9, curY + 7, TXT_MUTED, 0.48f, true, false);
        canvas.drawText(String.format(Locale.ROOT, "$%.1f", portfolioVal), cx + 9, curY + 17, TXT_PRIMARY, 0.88f, true, false);
        canvas.drawText(String.format(Locale.ROOT, "Banco disponible: $%.1f", bankBal), cx + 9, curY + 33, TXT_SECONDARY, 0.50f, false, false);

        String pnlText = String.format(Locale.ROOT, "%s$%.1f", pnlUp ? "+" : "-", Math.abs(totalPnl));
        int pnlCol = pnlUp ? GREEN : RED;
        int pnlW = Math.max(42, Math.round(canvas.getTextWidth(pnlText, 0.58f) + 12));
        int pnlX = cx + cw - pnlW - 9;
        canvas.drawText("PnL Abierto", pnlX + pnlW / 2.0f, curY + 8, TXT_MUTED, 0.48f, false, true);
        canvas.drawRoundedRect(pnlX, curY + 19, pnlW, 16, 7, withAlpha(pnlCol, 0x22));
        canvas.drawRoundedOutline(pnlX, curY + 19, pnlW, 16, 7, 1, withAlpha(pnlCol, 0x66));
        canvas.drawText(pnlText, pnlX + pnlW / 2.0f, curY + 23, pnlCol, 0.58f, true, true);

        curY += summaryH + 8;

        // Spot Execution Terminal
        if (selected != null) {
            canvas.drawRoundedRect(cx, curY, cw, terminalH, 10, BG_CARD);
            canvas.drawRoundedOutline(cx, curY, cw, terminalH, 10, 1, BORDER);

            canvas.drawRoundedRect(cx + 8, curY + 7, 18, 14, 5, BG_SEGMENT_ACTIVE);
            canvas.drawText("<", cx + 17, curY + 10, TXT_PRIMARY, 0.62f, true, true);
            zona(cx + 8, curY + 7, 18, 14, () -> { clique(); cycleSelectedAsset(-1); });

            canvas.drawRoundedRect(cx + cw - 26, curY + 7, 18, 14, 5, BG_SEGMENT_ACTIVE);
            canvas.drawText(">", cx + cw - 17, curY + 10, TXT_PRIMARY, 0.62f, true, true);
            zona(cx + cw - 26, curY + 7, 18, 14, () -> { clique(); cycleSelectedAsset(1); });

            canvas.drawText(selected.symbol + "  |  " + selected.formatPrice(), cx + cw / 2.0f, curY + 10, TXT_PRIMARY, 0.68f, true, true);

            HoldingEntry myHold = CryptoClientCache.getHolding(selected.symbol);
            double heldQty = myHold != null ? myHold.quantity : 0.0;
            String posLine = String.format(Locale.ROOT, "Posicion: %.3f %s ($%.1f)", heldQty, selected.symbol, heldQty * selected.currentPrice);
            canvas.drawText(posLine, cx + cw / 2.0f, curY + 24, TXT_SECONDARY, 0.50f, false, true);

            // Live Mini Candlestick Chart inside Spot Terminal (with Avg Buy line)
            selected.ensureCandlesSynthesized();
            double avgLine = (myHold != null && myHold.quantity > 0.0001) ? myHold.avgBuyPrice : -1.0;
            canvas.drawRoundedRect(cx + 8, curY + 35, cw - 16, 36, 6, BG_INSET);
            canvas.drawProChart(cx + 10, curY + 37, cw - 20, 32, selected.candles,
                    candlestickMode, showEma, computeEma(selected.candles, 7), computeEma(selected.candles, 20),
                    -1, -1, avgLine, -1, -1, -1, true);

            int lblW = 40;
            int btnAreaX = cx + 8 + lblW;
            int btnAreaW = cw - 16 - lblW;
            int bW = (btnAreaW - 9) / 4;
            String sym = selected.symbol;

            canvas.drawText("Comprar", cx + 8, curY + 81, GREEN, 0.52f, true, false);
            double[] buyAmts = {50.0, 250.0, 1000.0, -1.0};
            String[] buyLabels = {"$50", "$250", "$1K", "MAX"};
            long availBank = (long) Math.floor(bankBal);
            for (int i = 0; i < 4; i++) {
                int bx = btnAreaX + i * (bW + 3);
                int by = curY + 77;
                double amt = buyAmts[i];
                long spend = amt < 0 ? availBank : Math.round(amt);
                boolean canAfford = (spend >= 1L && availBank >= spend);
                boolean h = canAfford && inside(bx, by, bW, 16);

                canvas.drawRoundedRect(bx, by, bW, 16, 5,
                        canAfford ? (h ? GREEN : withAlpha(GREEN, 0x22)) : BG_INSET);
                canvas.drawRoundedOutline(bx, by, bW, 16, 5, 1,
                        canAfford ? withAlpha(GREEN, 0x66) : BORDER);
                canvas.drawText(buyLabels[i], bx + bW / 2.0f, by + 4,
                        canAfford ? (h ? 0xFF04140A : GREEN) : TXT_MUTED, 0.52f, canAfford, true);

                if (canAfford) {
                    final long exactSpend = spend;
                    zona(bx, by, bW, 16, () -> {
                        clique();
                        BridgeNetworking.sendToServer(CryptoActionPacket.buy(sym, (double) exactSpend));
                    });
                }
            }

            canvas.drawText("Vender", cx + 8, curY + 104, RED, 0.52f, true, false);
            double[] sellFracs = {0.25, 0.50, 1.00};
            String[] sellLabels = {"25%", "50%", "100%"};
            int sW = (btnAreaW - 6) / 3;
            boolean hasHold = heldQty > 0.0001;
            for (int i = 0; i < 3; i++) {
                int bx = btnAreaX + i * (sW + 3);
                int by = curY + 100;
                boolean h = hasHold && inside(bx, by, sW, 16);
                canvas.drawRoundedRect(bx, by, sW, 16, 5,
                        hasHold ? (h ? RED : withAlpha(RED, 0x22)) : BG_INSET);
                canvas.drawRoundedOutline(bx, by, sW, 16, 5, 1,
                        hasHold ? withAlpha(RED, 0x66) : BORDER);
                canvas.drawText(sellLabels[i], bx + sW / 2.0f, by + 4,
                        hasHold ? (h ? 0xFFFFFFFF : RED) : TXT_MUTED, 0.52f, hasHold, true);

                if (hasHold) {
                    double frac = sellFracs[i];
                    zona(bx, by, sW, 16, () -> {
                        clique();
                        BridgeNetworking.sendToServer(CryptoActionPacket.sell(sym, frac));
                    });
                }
            }

            String feeInfo = String.format(Locale.ROOT, "Comision %.1f%% (%s)  |  Ganancias dan XP",
                    prof.rank().feeRate * 100.0, prof.rank().title);
            canvas.drawText(fit(canvas, feeInfo, cw - 12, 0.44f), cx + cw / 2.0f, curY + 120, TXT_MUTED, 0.44f, false, true);
            curY += terminalH + 10;
        }

        // Open Spot Holdings
        canvas.drawText("POSICIONES SPOT ABIERTAS", cx + 2, curY, TXT_MUTED, 0.50f, true, false);
        curY += 11;

        if (holdings.isEmpty()) {
            canvas.drawRoundedRect(cx, curY, cw, 38, 8, BG_CARD);
            canvas.drawRoundedOutline(cx, curY, cw, 38, 8, 1, BORDER);
            canvas.drawText("Sin inversiones activas", cx + cw / 2.0f, curY + 10, TXT_SECONDARY, 0.58f, true, true);
            canvas.drawText("Opera con ganancia para subir tu Licencia", cx + cw / 2.0f, curY + 22, TXT_MUTED, 0.46f, false, true);
        } else {
            for (HoldingEntry h : holdings) {
                MarketAsset a = CryptoClientCache.getAsset(h.symbol);
                double curPrice = a != null ? a.currentPrice : h.avgBuyPrice;
                double mktVal = h.quantity * curPrice;
                double pnl = h.quantity * (curPrice - h.avgBuyPrice);
                boolean up = pnl >= 0;

                canvas.drawRoundedRect(cx, curY, cw, rowH, 8, BG_CARD);
                canvas.drawRoundedOutline(cx, curY, cw, rowH, 8, 1, BORDER);

                canvas.drawText(h.symbol, cx + 8, curY + 7, TXT_PRIMARY, 0.70f, true, false);
                canvas.drawText(String.format(Locale.ROOT, "%.3f uds  |  Prom $%.1f", h.quantity, h.avgBuyPrice),
                        cx + 8, curY + 19, TXT_MUTED, 0.48f, false, false);
                canvas.drawText(String.format(Locale.ROOT, "PnL %s$%.1f", up ? "+" : "-", Math.abs(pnl)),
                        cx + 8, curY + 30, up ? GREEN : RED, 0.50f, true, false);

                String valStr = String.format(Locale.ROOT, "$%.1f", mktVal);
                float vw = canvas.getTextWidth(valStr, 0.66f);
                canvas.drawText(valStr, cx + cw - vw - 8, curY + 7, TXT_PRIMARY, 0.66f, true, false);

                int sellW = 46;
                int sellX = cx + cw - sellW - 7;
                int sellY = curY + 21;
                boolean hs = inside(sellX, sellY, sellW, 15);
                canvas.drawRoundedRect(sellX, sellY, sellW, 15, 5, hs ? RED : withAlpha(RED, 0x26));
                canvas.drawText("Vender", sellX + sellW / 2.0f, sellY + 4, hs ? 0xFFFFFFFF : RED, 0.52f, true, true);
                String hSym = h.symbol;
                zona(sellX, sellY, sellW, 15, () -> {
                    clique();
                    selectedSymbol = hSym;
                    BridgeNetworking.sendToServer(CryptoActionPacket.sell(hSym, 1.0));
                });

                curY += rowGap;
            }
        }

        canvas.popClip();
    }

    // =========================================================================
    // TAB 2: FUTUROS APALANCADOS (LONG / SHORT + LIQUIDACION REAL)
    // =========================================================================

    private void renderFuturesTab(AuraCanvas canvas, int contentY, int contentH) {
        TraderProfile prof = CryptoClientCache.getTraderProfile();
        TraderRank rank = prof.rank();
        List<FuturesPosition> openPos = CryptoClientCache.getFutures();
        MarketAsset selected = CryptoClientCache.getAsset(selectedSymbol);
        if (selected == null) {
            List<MarketAsset> all = CryptoClientCache.getAssets();
            if (!all.isEmpty()) {
                selected = all.get(0);
                selectedSymbol = selected.symbol;
            }
        }

        int termH = 164;
        int posCardH = 48;
        int posGap = 54;
        int totalH = termH + 26 + Math.max(1, openPos.size()) * posGap + 12;

        area(0, contentY, W, contentH, futuresScroll, false);
        float scroll = futuresScroll.pos(Math.max(0, totalH - contentH));
        canvas.pushClip(0, contentY, W, contentH);

        int curY = Math.round(contentY + 6 - scroll);
        int cx = 8;
        int cw = W - 16;

        // Order Ticket Card
        canvas.drawRoundedRect(cx, curY, cw, termH, 10, BG_CARD);
        canvas.drawRoundedOutline(cx, curY, cw, termH, 10, 1, BORDER);

        if (selected != null) {
            canvas.drawRoundedRect(cx + 8, curY + 6, 18, 14, 5, BG_SEGMENT_ACTIVE);
            canvas.drawText("<", cx + 17, curY + 9, TXT_PRIMARY, 0.60f, true, true);
            zona(cx + 8, curY + 6, 18, 14, () -> { clique(); cycleSelectedAsset(-1); });

            canvas.drawRoundedRect(cx + cw - 26, curY + 6, 18, 14, 5, BG_SEGMENT_ACTIVE);
            canvas.drawText(">", cx + cw - 17, curY + 9, TXT_PRIMARY, 0.60f, true, true);
            zona(cx + cw - 26, curY + 6, 18, 14, () -> { clique(); cycleSelectedAsset(1); });

            canvas.drawText(selected.symbol + "  |  " + selected.formatPrice(), cx + cw / 2.0f, curY + 9, TXT_PRIMARY, 0.66f, true, true);

            // Live Mini Candlestick Chart inside Futures Terminal (shows Entry & Estimated/Active Liq lines)
            selected.ensureCandlesSynthesized();
            double liqMovePreview = 0.90 / (double) Math.max(2, futuresLeverage);
            double estLiqPreview = futuresLong ? selected.currentPrice * (1.0 - liqMovePreview) : selected.currentPrice * (1.0 + liqMovePreview);
            double openEntry = getOpenEntryLine(selected.symbol);
            double openLiq = getOpenLiqLine(selected.symbol);
            double chartLiq = openLiq > 0 ? openLiq : estLiqPreview;
            canvas.drawRoundedRect(cx + 8, curY + 24, cw - 16, 38, 6, BG_INSET);
            canvas.drawProChart(cx + 10, curY + 26, cw - 20, 34, selected.candles,
                    candlestickMode, showEma, computeEma(selected.candles, 7), computeEma(selected.candles, 20),
                    -1, -1, openEntry, chartLiq, -1, -1, true);

            // LONG / SHORT toggle
            int dirW = (cw - 20) / 2;
            int dirY = curY + 66;
            canvas.drawRoundedRect(cx + 8, dirY, dirW, 15, 5, futuresLong ? withAlpha(GREEN, 0x33) : BG_INSET);
            canvas.drawRoundedOutline(cx + 8, dirY, dirW, 15, 5, 1, futuresLong ? GREEN : BORDER);
            canvas.drawText("LONG (Alza)", cx + 8 + dirW / 2.0f, dirY + 4, futuresLong ? GREEN : TXT_MUTED, 0.50f, true, true);
            zona(cx + 8, dirY, dirW, 15, () -> { clique(); futuresLong = true; });

            int sX = cx + 12 + dirW;
            canvas.drawRoundedRect(sX, dirY, dirW, 15, 5, !futuresLong ? withAlpha(RED, 0x33) : BG_INSET);
            canvas.drawRoundedOutline(sX, dirY, dirW, 15, 5, 1, !futuresLong ? RED : BORDER);
            canvas.drawText("SHORT (Baja)", sX + dirW / 2.0f, dirY + 4, !futuresLong ? RED : TXT_MUTED, 0.50f, true, true);
            zona(sX, dirY, dirW, 15, () -> { clique(); futuresLong = false; });

            // Leverage selector
            int[] levs = {2, 5, 10, 20};
            int levW = (cw - 25) / 4;
            int levY = curY + 86;
            for (int i = 0; i < 4; i++) {
                int lv = levs[i];
                boolean unlocked = rank.maxLeverage >= lv;
                boolean sel = (futuresLeverage == lv);
                int lx = cx + 8 + i * (levW + 3);
                int bg = !unlocked ? BG_INSET : (sel ? withAlpha(AMBER, 0x30) : BG_SEGMENT);
                int bd = !unlocked ? BORDER : (sel ? AMBER : BORDER_ACTIVE);
                canvas.drawRoundedRect(lx, levY, levW, 14, 4, bg);
                canvas.drawRoundedOutline(lx, levY, levW, 14, 4, 1, bd);
                String lbl = unlocked ? (lv + "x") : (lv + "x*");
                canvas.drawText(lbl, lx + levW / 2.0f, levY + 4, !unlocked ? TXT_MUTED : (sel ? AMBER : TXT_SECONDARY), 0.48f, sel, true);
                if (unlocked) {
                    zona(lx, levY, levW, 14, () -> { clique(); futuresLeverage = lv; });
                }
            }

            // Margin selector
            double[] margins = {250.0, 1000.0, 2500.0, 5000.0};
            String[] mLbls = {"$250", "$1K", "$2.5K", "$5K"};
            int mY = curY + 105;
            for (int i = 0; i < 4; i++) {
                double mg = margins[i];
                boolean sel = Math.abs(futuresMargin - mg) < 1.0;
                int mxBtn = cx + 8 + i * (levW + 3);
                canvas.drawRoundedRect(mxBtn, mY, levW, 14, 4, sel ? withAlpha(BLUE, 0x2E) : BG_INSET);
                canvas.drawRoundedOutline(mxBtn, mY, levW, 14, 4, 1, sel ? BLUE : BORDER);
                canvas.drawText(mLbls[i], mxBtn + levW / 2.0f, mY + 4, sel ? BLUE : TXT_SECONDARY, 0.48f, sel, true);
                zona(mxBtn, mY, levW, 14, () -> { clique(); futuresMargin = mg; });
            }

            // Liquidation preview + Open button
            String estStr = String.format(Locale.ROOT, "Exposicion: $%.0f  |  Liq est: %s",
                    futuresMargin * futuresLeverage, formatShortPrice(estLiqPreview));
            canvas.drawText(fit(canvas, estStr, cw - 16, 0.46f), cx + cw / 2.0f, curY + 125, AMBER, 0.46f, false, true);

            boolean rankOk = rank.maxLeverage >= futuresLeverage;
            long reqDebit = Math.max(1L, Math.round(futuresMargin * (1.0 + rank.feeRate)));
            long availBal = (long) Math.floor(CryptoClientCache.getBankBalance());
            boolean hasFunds = availBal >= reqDebit;
            boolean canOpen = rankOk && hasFunds;

            int btnY = curY + 139;
            int btnCol = futuresLong ? GREEN : RED;
            boolean hOpen = canOpen && inside(cx + 8, btnY, cw - 16, 18);
            canvas.drawRoundedRect(cx + 8, btnY, cw - 16, 18, 6, canOpen ? (hOpen ? 0xFF2ED56E : btnCol) : BG_INSET);
            canvas.drawRoundedOutline(cx + 8, btnY, cw - 16, 18, 6, 1, canOpen ? btnCol : BORDER);
            String openLbl;
            if (!rankOk) {
                openLbl = "Requiere Licencia Operador (Nv. 2)";
            } else if (!hasFunds) {
                openLbl = String.format(Locale.ROOT, "Saldo insuficiente (Requiere $%d)", reqDebit);
            } else {
                openLbl = String.format(Locale.ROOT, "Abrir %s %dx ($%.0f)", futuresLong ? "LONG" : "SHORT", futuresLeverage, futuresMargin);
            }
            canvas.drawText(fit(canvas, openLbl, cw - 24, 0.52f), cx + cw / 2.0f, btnY + 5,
                    canOpen ? (futuresLong ? 0xFF04140A : 0xFFFFFFFF) : TXT_MUTED, 0.52f, true, true);

            if (canOpen) {
                String sym = selected.symbol;
                boolean isL = futuresLong;
                int lv = futuresLeverage;
                double mg = futuresMargin;
                zona(cx + 8, btnY, cw - 16, 18, () -> {
                    clique();
                    BridgeNetworking.sendToServer(CryptoActionPacket.openFutures(sym, isL, lv, mg));
                });
            }
        }

        curY += termH + 10;

        // Open Leveraged Contracts
        canvas.drawText("CONTRATOS ABIERTOS (" + openPos.size() + "/4)", cx + 2, curY, TXT_MUTED, 0.48f, true, false);
        curY += 11;

        if (openPos.isEmpty()) {
            canvas.drawRoundedRect(cx, curY, cw, 38, 8, BG_CARD);
            canvas.drawRoundedOutline(cx, curY, cw, 38, 8, 1, BORDER);
            canvas.drawText("Sin contratos de Futuros abiertos", cx + cw / 2.0f, curY + 10, TXT_SECONDARY, 0.54f, true, true);
            canvas.drawText("Si el precio toca Liq pierdes todo el margen.", cx + cw / 2.0f, curY + 22, TXT_MUTED, 0.44f, false, true);
        } else {
            for (FuturesPosition fp : openPos) {
                MarketAsset a = CryptoClientCache.getAsset(fp.symbol);
                double curP = a != null ? a.currentPrice : fp.entryPrice;
                double pnl = fp.computeUnrealizedPnl(curP);
                double roe = fp.computeRoePercent(curP);
                boolean up = pnl >= 0;

                canvas.drawRoundedRect(cx, curY, cw, posCardH, 8, BG_CARD);
                canvas.drawRoundedOutline(cx, curY, cw, posCardH, 8, 1, up ? withAlpha(GREEN, 0x44) : withAlpha(RED, 0x44));

                int dirCol = fp.isLong ? GREEN : RED;
                String tag = (fp.isLong ? "LONG " : "SHORT ") + fp.leverage + "x " + fp.symbol;
                canvas.drawText(tag, cx + 8, curY + 7, dirCol, 0.58f, true, false);

                String pnlStr = String.format(Locale.ROOT, "%s$%.0f (%s%.0f%%)", up ? "+" : "-", Math.abs(pnl), up ? "+" : "", roe);
                float pw = canvas.getTextWidth(pnlStr, 0.56f);
                canvas.drawText(pnlStr, cx + cw - pw - 8, curY + 7, up ? GREEN : RED, 0.56f, true, false);

                String infoLine = String.format(Locale.ROOT, "Ent %s  |  Liq %s", formatShortPrice(fp.entryPrice), formatShortPrice(fp.liquidationPrice));
                canvas.drawText(fit(canvas, infoLine, cw - 68, 0.46f), cx + 8, curY + 20, TXT_SECONDARY, 0.46f, false, false);
                canvas.drawText(String.format(Locale.ROOT, "Margen: $%.0f", fp.marginUsd), cx + 8, curY + 32, TXT_MUTED, 0.46f, false, false);

                int closeW = 48;
                int closeX = cx + cw - closeW - 8;
                int closeY = curY + 26;
                boolean hc = inside(closeX, closeY, closeW, 15);
                canvas.drawRoundedRect(closeX, closeY, closeW, 15, 5, hc ? BG_SEGMENT_ACTIVE : BG_INSET);
                canvas.drawRoundedOutline(closeX, closeY, closeW, 15, 5, 1, BORDER_ACTIVE);
                canvas.drawText("Cerrar", closeX + closeW / 2.0f, closeY + 4, TXT_PRIMARY, 0.50f, true, true);
                String pid = fp.positionId;
                zona(closeX, closeY, closeW, 15, () -> {
                    clique();
                    BridgeNetworking.sendToServer(CryptoActionPacket.closeFutures(pid));
                });

                curY += posGap;
            }
        }

        canvas.popClip();
    }

    // =========================================================================
    // TAB 3: LICENCIA DE TRADER (PROGRESION DIFICIL)
    // =========================================================================

    private void renderLicenseTab(AuraCanvas canvas, int contentY, int contentH) {
        TraderProfile prof = CryptoClientCache.getTraderProfile();
        TraderRank rank = prof.rank();
        TraderRank next = rank.next();

        TraderRank[] allRanks = TraderRank.values();
        int totalH = 116 + 16 + allRanks.length * 32 + 14;
        area(0, contentY, W, contentH, licenseScroll, false);
        float scroll = licenseScroll.pos(Math.max(0, totalH - contentH));
        canvas.pushClip(0, contentY, W, contentH);

        int curY = Math.round(contentY + 6 - scroll);
        int cx = 8;
        int cw = W - 16;

        canvas.drawRoundedRect(cx, curY, cw, 102, 10, BG_CARD);
        canvas.drawRoundedOutline(cx, curY, cw, 102, 10, 1, withAlpha(rank.color, 0x66));

        canvas.drawText("LICENCIA DE TRADER", cx + 9, curY + 7, TXT_MUTED, 0.46f, true, false);
        canvas.drawText("Nv." + rank.tier + "  " + rank.title, cx + 9, curY + 17, rank.color, 0.80f, true, false);

        String xpTxt = next != null
                ? String.format(Locale.ROOT, "%.0f / %.0f XP", prof.xp, next.requiredXp)
                : String.format(Locale.ROOT, "%.0f XP (MAX)", prof.xp);
        float xw = canvas.getTextWidth(xpTxt, 0.48f);
        canvas.drawText(xpTxt, cx + cw - xw - 9, curY + 20, TXT_SECONDARY, 0.48f, true, false);

        drawProgressBar(canvas, cx + 9, curY + 33, cw - 18, 6, prof.progressToNext(), rank.color);

        int kpiW = (cw - 24) / 3;
        int kpiY = curY + 45;
        boolean pnlPos = prof.realizedPnlUsd >= 0;
        drawKpiBox(canvas, cx + 8, kpiY, kpiW, 25, "PNL REAL", String.format(Locale.ROOT, "%s$%.0f", pnlPos ? "+" : "-", Math.abs(prof.realizedPnlUsd)), pnlPos ? GREEN : RED);
        drawKpiBox(canvas, cx + 12 + kpiW, kpiY, kpiW, 25, "GAN / PER", prof.tradesWon + " / " + prof.tradesLost, TXT_PRIMARY);
        drawKpiBox(canvas, cx + 16 + kpiW * 2, kpiY, kpiW, 25, "LIQUID.", String.valueOf(prof.liquidations), prof.liquidations > 0 ? RED : TXT_SECONDARY);

        canvas.drawText("Sube de nivel cerrando operaciones con ganancia real.", cx + 9, curY + 77, TXT_MUTED, 0.44f, false, false);
        canvas.drawText("Las liquidaciones restan progreso de licencia.", cx + 9, curY + 87, AMBER, 0.44f, false, false);

        curY += 110;

        canvas.drawText("ESCALERA DE LICENCIAS", cx + 2, curY, TXT_MUTED, 0.48f, true, false);
        curY += 11;

        for (TraderRank r : allRanks) {
            boolean unlocked = prof.xp >= r.requiredXp;
            canvas.drawRoundedRect(cx, curY, cw, 28, 7, unlocked ? 0xFF151B26 : BG_CARD);
            canvas.drawRoundedOutline(cx, curY, cw, 28, 7, 1, r == rank ? r.color : BORDER);

            drawStatusDot(canvas, cx + 8, curY + 12, unlocked ? r.color : 0xFF334155);
            canvas.drawText("Nv." + r.tier + " " + r.title, cx + 16, curY + 6, unlocked ? r.color : TXT_MUTED, 0.54f, true, false);
            String reqStr = r.requiredXp <= 0 ? "Inicio" : String.format(Locale.ROOT, "%.0f XP", r.requiredXp);
            float rw = canvas.getTextWidth(reqStr, 0.46f);
            canvas.drawText(reqStr, cx + cw - rw - 8, curY + 6, TXT_MUTED, 0.46f, false, false);

            String perks = String.format(Locale.ROOT, "Fee %.1f%%  |  %s",
                    r.feeRate * 100.0, r.maxLeverage <= 1 ? "Solo Spot" : "Futuros hasta " + r.maxLeverage + "x");
            canvas.drawText(perks, cx + 16, curY + 17, TXT_SECONDARY, 0.46f, false, false);

            curY += 32;
        }

        canvas.popClip();
    }

    // =========================================================================
    // BOTTOM NAVIGATION BAR (4 TABS: MERCADO | SPOT | FUTUROS | LICENCIA)
    // =========================================================================

    private void renderBottomTabBar(AuraCanvas canvas) {
        int barH = 28;
        int barY = Y0 + H - barH;
        canvas.drawRoundedRect(0, barY, W, barH, 0, BG_HEADER);
        canvas.drawRoundedRect(0, barY, W, 1, 0, BORDER);

        String[] labels = {"Mercado", "Spot", "Futuros", "Licencia"};
        float tabW = W / 4.0f;

        tabThumbMola.alvo(activeTab * tabW);
        float thumbX = tabThumbMola.get();
        canvas.drawRoundedRect(Math.round(thumbX + 10), barY, Math.round(tabW - 20), 2, 1, GREEN);

        for (int i = 0; i < 4; i++) {
            float tx = i * tabW;
            boolean sel = (activeTab == i);
            int txtCol = sel ? TXT_PRIMARY : TXT_MUTED;
            int iconCol = sel ? GREEN : TXT_MUTED;

            int cx = Math.round(tx + tabW / 2.0f);
            drawTabIcon(canvas, i, cx, barY + 6, iconCol);
            canvas.drawText(labels[i], cx, barY + 17, txtCol, 0.48f, sel, true);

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

    private void drawBrandMark(AuraCanvas canvas, int x, int y) {
        canvas.drawRoundedRect(x, y, 15, 15, 4, 0xFF14241C);
        canvas.drawRoundedOutline(x, y, 15, 15, 4, 1, 0x6622C55E);
        canvas.drawRoundedRect(x + 3, y + 8, 2, 4, 1, GREEN);
        canvas.drawRoundedRect(x + 6, y + 5, 2, 7, 1, GREEN);
        canvas.drawRoundedRect(x + 9, y + 3, 2, 9, 1, 0xFF86EFAC);
    }

    private void drawTabIcon(AuraCanvas canvas, int idx, int cx, int y, int col) {
        switch (idx) {
            case 0 -> { // Mercado: 3 bars chart
                canvas.drawRoundedRect(cx - 5, y + 4, 2, 4, 0, col);
                canvas.drawRoundedRect(cx - 1, y + 2, 2, 6, 0, col);
                canvas.drawRoundedRect(cx + 3, y, 2, 8, 0, col);
            }
            case 1 -> { // Spot: card silhouette
                canvas.drawRoundedOutline(cx - 6, y + 1, 12, 7, 2, 1, col);
                canvas.drawRoundedRect(cx - 5, y + 3, 10, 1, 0, col);
            }
            case 2 -> { // Futuros: opposing arrows (long/short)
                canvas.drawRoundedRect(cx - 4, y + 2, 2, 6, 0, col);
                canvas.drawRoundedRect(cx - 5, y + 1, 4, 1, 0, col);
                canvas.drawRoundedRect(cx + 2, y, 2, 6, 0, col);
                canvas.drawRoundedRect(cx + 1, y + 6, 4, 1, 0, col);
            }
            case 3 -> { // Licencia: badge / credential
                canvas.drawRoundedOutline(cx - 5, y, 10, 8, 2, 1, col);
                canvas.drawRoundedRect(cx - 3, y + 3, 6, 1, 0, col);
                canvas.drawRoundedRect(cx - 3, y + 5, 4, 1, 0, col);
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

    private void drawCompactMetric(AuraCanvas canvas, int x, int y, int w, int h, String label, String val, int valCol) {
        canvas.drawRoundedRect(x, y, w, h, 5, BG_INSET);
        canvas.drawText(fit(canvas, label, w - 4, 0.38f), x + w / 2.0f, y + 3, TXT_MUTED, 0.38f, true, true);
        canvas.drawText(fit(canvas, val, w - 4, 0.48f), x + w / 2.0f, y + 11, valCol, 0.48f, true, true);
    }

    private int drawMiniToggle(AuraCanvas canvas, int x, int y, String label, boolean active, int accent, Runnable action) {
        int w = Math.max(20, Math.round(canvas.getTextWidth(label, 0.44f) + 8));
        boolean h = inside(x, y, w, 12);
        canvas.drawRoundedRect(x, y, w, 12, 4, active ? withAlpha(accent, 0x2E) : (h ? BG_SEGMENT_ACTIVE : BG_INSET));
        canvas.drawRoundedOutline(x, y, w, 12, 4, 1, active ? accent : BORDER);
        canvas.drawText(label, x + w / 2.0f, y + 3, active ? accent : TXT_MUTED, 0.44f, active, true);
        zona(x, y, w, 12, () -> { clique(); action.run(); });
        return x + w;
    }

    // =========================================================================
    // REAL-TIME TECHNICAL INDICATORS (EMA, RSI-14, SUPPORT/RESISTANCE, SIGNAL)
    // =========================================================================

    private double[] computeEma(List<Candle> candles, int period) {
        int n = candles.size();
        if (n == 0) return new double[0];
        double[] ema = new double[n];
        double k = 2.0 / (period + 1.0);
        ema[0] = candles.get(0).close;
        for (int i = 1; i < n; i++) {
            ema[i] = candles.get(i).close * k + ema[i - 1] * (1.0 - k);
        }
        return ema;
    }

    private double[] computeRsiSeries(List<Candle> candles, int period) {
        int n = candles.size();
        if (n < 2) return new double[]{50.0};
        double[] rsi = new double[n];
        rsi[0] = 50.0;
        double avgGain = 0.0;
        double avgLoss = 0.0;
        for (int i = 1; i < n; i++) {
            double change = candles.get(i).close - candles.get(i - 1).close;
            double gain = Math.max(0.0, change);
            double loss = Math.max(0.0, -change);
            if (i <= period) {
                avgGain = ((avgGain * (i - 1)) + gain) / i;
                avgLoss = ((avgLoss * (i - 1)) + loss) / i;
            } else {
                avgGain = ((avgGain * (period - 1)) + gain) / period;
                avgLoss = ((avgLoss * (period - 1)) + loss) / period;
            }
            if (avgLoss <= 0.0000001) {
                rsi[i] = avgGain <= 0.0000001 ? 50.0 : 95.0;
            } else {
                double rs = avgGain / avgLoss;
                rsi[i] = 100.0 - (100.0 / (1.0 + rs));
            }
        }
        return rsi;
    }

    private double computeSupport(List<Candle> candles) {
        if (candles.isEmpty()) return 0.0;
        int start = Math.max(0, candles.size() - 18);
        double lo = Double.MAX_VALUE;
        for (int i = start; i < candles.size(); i++) {
            if (candles.get(i).low < lo) lo = candles.get(i).low;
        }
        return lo == Double.MAX_VALUE ? 0.0 : lo;
    }

    private double computeResistance(List<Candle> candles) {
        if (candles.isEmpty()) return 0.0;
        int start = Math.max(0, candles.size() - 18);
        double hi = -Double.MAX_VALUE;
        for (int i = start; i < candles.size(); i++) {
            if (candles.get(i).high > hi) hi = candles.get(i).high;
        }
        return hi == -Double.MAX_VALUE ? 0.0 : hi;
    }

    private String computeSignalLabel(double ema7, double ema20, double rsi) {
        if (rsi <= 28.0) return "REBOTE";
        if (rsi >= 72.0) return "TECHO";
        double diffPct = (ema7 - ema20) / Math.max(0.0001, ema20);
        if (diffPct > 0.006 && rsi < 68.0) return "COMPRA";
        if (diffPct < -0.006 && rsi > 32.0) return "VENTA";
        return "NEUTRO";
    }

    private int computeSignalColor(String signal) {
        return switch (signal) {
            case "COMPRA", "REBOTE" -> GREEN;
            case "VENTA", "TECHO" -> RED;
            default -> BLUE;
        };
    }

    private double getOpenEntryLine(String symbol) {
        for (FuturesPosition fp : CryptoClientCache.getFutures()) {
            if (fp.symbol.equalsIgnoreCase(symbol)) return fp.entryPrice;
        }
        HoldingEntry h = CryptoClientCache.getHolding(symbol);
        if (h != null && h.quantity > 0.0001) return h.avgBuyPrice;
        return -1.0;
    }

    private double getOpenLiqLine(String symbol) {
        for (FuturesPosition fp : CryptoClientCache.getFutures()) {
            if (fp.symbol.equalsIgnoreCase(symbol)) return fp.liquidationPrice;
        }
        return -1.0;
    }

    private void cycleSelectedAsset(int dir) {
        List<MarketAsset> list = CryptoClientCache.getAssets();
        if (list.isEmpty()) return;
        int idx = 0;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).symbol.equalsIgnoreCase(selectedSymbol)) {
                idx = i;
                break;
            }
        }
        selectedSymbol = list.get((idx + dir + list.size()) % list.size()).symbol;
    }

    private boolean inside(int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static int withAlpha(int rgb, int alpha) {
        return ((alpha & 0xFF) << 24) | (rgb & 0x00FFFFFF);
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

    private static String formatUsdCompact(double v) {
        if (v >= 1_000_000) return String.format(Locale.ROOT, "$%.1fM", v / 1_000_000.0);
        if (v >= 10_000) return String.format(Locale.ROOT, "$%.1fK", v / 1_000.0);
        return String.format(Locale.ROOT, "$%.0f", v);
    }

    private static String formatShortPrice(double v) {
        if (v < 1.0) return String.format(Locale.ROOT, "$%.3f", v);
        if (v < 10.0) return String.format(Locale.ROOT, "$%.2f", v);
        return String.format(Locale.ROOT, "$%.1f", v);
    }
}
