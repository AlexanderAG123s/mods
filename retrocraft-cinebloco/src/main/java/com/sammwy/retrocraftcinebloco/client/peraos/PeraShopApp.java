package com.sammwy.retrocraftcinebloco.client.peraos;

import com.mojang.blaze3d.systems.RenderSystem;
import com.sammwy.retrocraftcinebloco.RetrocraftCineBlocoMod;
import com.sammwy.retrocraftcinebloco.client.auraui.AuraCanvas;
import com.sammwy.retrocraftcinebloco.client.auraui.AuraSearchBar;
import com.sammwy.retrocraftcinebloco.client.hud.DynamicIslandHud;
import com.sammwy.retrocraftcinebloco.client.shop.ShopClientCache;
import com.sammwy.retrocraftcinebloco.network.BridgeNetworking;
import com.sammwy.retrocraftcinebloco.network.ShopActionPacket;
import com.sammwy.retrocraftcinebloco.shop.ShopManager;
import com.sammwy.retrocraftcinebloco.shop.ShopModels;
import dev.cinebloco.client.peraos.AppComum;
import dev.cinebloco.client.peraos.Campo;
import dev.cinebloco.client.peraos.Mola;
import dev.cinebloco.client.peraos.Rolagem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * PeraShopApp: Curated Rotating Storefront, Dynamic NPC Wholesale Exports,
 * and P2P Player Marketplace with clean Obsidian UI, vector micro-icons, and zero emojis.
 */
public class PeraShopApp extends AppComum {

    private static final ResourceLocation ICON = new ResourceLocation(RetrocraftCineBlocoMod.MOD_ID, "textures/peraos/app/shop.png");

    // Institutional Obsidian Store Palette (matches PeraTrade)
    private static final int BG_APP = 0xFF0A0C10;
    private static final int BG_HEADER = 0xF50E1118;
    private static final int BG_CARD = 0xFF12161F;
    private static final int BG_CARD_HOVER = 0xFF181E2B;
    private static final int BG_INSET = 0xFF0D1017;
    private static final int BG_CONTROL = 0xFF212838;
    private static final int BORDER = 0xFF202736;
    private static final int BORDER_ACTIVE = 0xFF334155;

    private static final int TXT_PRIMARY = 0xFFF8FAFC;
    private static final int TXT_SECONDARY = 0xFF94A3B8;
    private static final int TXT_MUTED = 0xFF64748B;

    private static final int GREEN = 0xFF22C55E;
    private static final int RED = 0xFFEF4444;
    private static final int AMBER = 0xFFF59E0B;
    private static final int BLUE = 0xFF38BDF8;

    // Navigation Tabs: 0=Tienda Rotativa, 1=Mayorista NPC, 2=Mercado P2P, 3=Publicar
    private int activeTab = 0;
    private final Mola tabThumbMola = new Mola(0.28f, 0.88f, 0f);

    private final Rolagem feedScroll = new Rolagem();
    private final Rolagem wholesaleScroll = new Rolagem();
    private final Rolagem marketScroll = new Rolagem();

    private final AuraSearchBar searchBar = new AuraSearchBar(32);
    private final Campo sellPriceInput = new Campo(8);
    private int selectedInventorySlot = -1;
    private int syncTicker = 0;

    public PeraShopApp() {
        this.sellPriceInput.texto("100");
        this.searchBar.placeholder("Buscar articulos...");
    }

    @Override
    public String id() { return "perashop"; }

    @Override
    public String nome() { return "PeraShop"; }

    @Override
    public ResourceLocation icone() { return ICON; }

    @Override
    public int fundo() { return BG_APP; }

    @Override
    public boolean barraEscura() { return false; }

    @Override
    public void abriu() {
        super.abriu();
        BridgeNetworking.sendToServer(ShopActionPacket.requestSync());
    }

    @Override
    public boolean digitando() {
        return searchBar.isFocused() || sellPriceInput.foco();
    }

    @Override
    public boolean tecla(int keyCode, int scanCode, int modifiers) {
        if (searchBar.isFocused()) return searchBar.keyPressed(keyCode, modifiers);
        if (sellPriceInput.foco()) return sellPriceInput.tecla(keyCode, modifiers);
        return super.tecla(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean caractere(char c, int modifiers) {
        if (searchBar.isFocused()) return searchBar.charTyped(c);
        if (sellPriceInput.foco()) return sellPriceInput.caractere(c);
        return super.caractere(c, modifiers);
    }

    @Override
    protected void quadro(float partialTick) {
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);

        syncTicker++;
        if (syncTicker % 120 == 0) {
            BridgeNetworking.sendToServer(ShopActionPacket.requestSync());
        }

        AuraCanvas canvas = new AuraCanvas(t);
        canvas.drawRoundedRect(0, Y0, W, H, 0, BG_APP);

        boolean showSearch = (activeTab != 3);
        int headerH = showSearch ? 46 : 30;
        renderHeader(canvas, headerH, showSearch);

        int contentY = Y0 + headerH;
        int contentH = H - headerH - 28;

        switch (activeTab) {
            case 0 -> renderRotatingStoreTab(canvas, contentY, contentH);
            case 1 -> renderWholesaleTab(canvas, contentY, contentH);
            case 2 -> renderMarketplaceTab(canvas, contentY, contentH);
            case 3 -> renderSellTab(canvas, contentY, contentH);
        }

        renderBottomTabBar(canvas);
    }

    // =========================================================================
    // 1. HEADER & LIVE SEARCH
    // =========================================================================

    private void renderHeader(AuraCanvas canvas, int headerH, boolean showSearch) {
        canvas.drawRoundedRect(0, Y0, W, headerH, 0, BG_HEADER);
        canvas.drawRoundedRect(0, Y0 + headerH - 1, W, 1, 0, BORDER);

        drawStoreBrandMark(canvas, 8, Y0 + 7);
        canvas.drawText("PeraShop", 28, Y0 + 6, TXT_PRIMARY, 0.80f, true, false);
        String sub = switch (activeTab) {
            case 1 -> "Exportacion Mayorista";
            case 2 -> "Mercado entre Jugadores";
            case 3 -> "Publicar Articulo";
            default -> "Catalogo Rotativo";
        };
        canvas.drawText(sub, 28, Y0 + 17, TXT_MUTED, 0.50f, false, false);

        // Real Bank Balance Pill (synced from EconomyEngine)
        double bank = ShopClientCache.get().getBankBalance();
        String balStr = formatUsdCompact(bank);
        int pillW = Math.max(38, Math.round(canvas.getTextWidth(balStr, 0.62f) + 12));
        int pillX = W - pillW - 8;
        canvas.drawRoundedRect(pillX, Y0 + 8, pillW, 14, 7, 0xFF14241C);
        canvas.drawRoundedOutline(pillX, Y0 + 8, pillW, 14, 7, 1, 0x5522C55E);
        canvas.drawText(balStr, pillX + pillW / 2.0f, Y0 + 11, GREEN, 0.62f, true, true);

        if (showSearch) {
            searchBar.setBounds(8, Y0 + 28, W - 16, 14);
            searchBar.updateHover(mx, my);
            searchBar.render(canvas, 0f);
            zona(8, Y0 + 28, W - 16, 14, () -> {
                clique();
                sellPriceInput.foco(false);
                searchBar.setFocused(true);
            });
        }
    }

    // =========================================================================
    // 2. TAB 0: ROTATING STOREFRONT (LIMITED STOCK + FLASH DEALS + TIMER)
    // =========================================================================

    private void renderRotatingStoreTab(AuraCanvas canvas, int contentY, int contentH) {
        String query = normalizedQuery();
        List<ShopModels.OfficialStoreItem> allOffers = ShopClientCache.get().getOfficialCatalog();

        ShopModels.OfficialStoreItem featured = null;
        List<ShopModels.OfficialStoreItem> regular = new ArrayList<>();
        for (ShopModels.OfficialStoreItem item : allOffers) {
            if (!matchesQuery(query, item.name, item.category, item.rarity.label)) continue;
            if (item.featured && featured == null) {
                featured = item;
            } else {
                regular.add(item);
            }
        }

        int cycleCardH = 34;
        int heroH = featured != null ? 68 : 0;
        int rowH = 52;
        int rowGap = 58;
        int totalH = cycleCardH + 10 + (heroH > 0 ? heroH + 10 : 0) + 14 + Math.max(1, regular.size()) * rowGap + 12;

        area(0, contentY, W, contentH, feedScroll, false);
        float scroll = feedScroll.pos(Math.max(0, totalH - contentH));
        canvas.pushClip(0, contentY, W, contentH);

        int curY = Math.round(contentY + 6 - scroll);
        int cx = 8;
        int cw = W - 16;

        // A. Live Rotation Countdown Banner
        long remSec = ShopClientCache.get().getRemainingRotationSeconds();
        float cycleElapsed = 1.0f - Math.min(1.0f, (float) remSec / (float) (ShopManager.ROTATION_INTERVAL_MS / 1000L));
        int cycleNum = ShopClientCache.get().getRotationCycle();

        canvas.drawRoundedRect(cx, curY, cw, cycleCardH, 9, BG_CARD);
        canvas.drawRoundedOutline(cx, curY, cw, cycleCardH, 9, 1, BORDER);

        canvas.drawText("CICLO #" + cycleNum + "  |  ROTA EN " + formatTimer(remSec), cx + 9, curY + 7, BLUE, 0.50f, true, false);

        // Quick link to Wholesale high demand on right
        String demLink = "Demanda ->";
        float dlW = canvas.getTextWidth(demLink, 0.48f);
        int dlX = cx + cw - Math.round(dlW) - 9;
        canvas.drawText(demLink, dlX, curY + 7, AMBER, 0.48f, true, false);
        zona(dlX - 4, curY + 4, Math.round(dlW) + 8, 12, () -> {
            clique();
            activeTab = 1;
        });

        drawProgressBar(canvas, cx + 9, curY + 19, cw - 18, 4, cycleElapsed, BLUE);
        canvas.drawText("Stock limitado por ciclo. Ofertas renovadas cada 20m.", cx + 9, curY + 25, TXT_MUTED, 0.43f, false, false);
        curY += cycleCardH + 8;

        // B. Featured Flash Deal Hero Card
        if (featured != null) {
            boolean soldOut = featured.stock <= 0;
            canvas.drawRoundedRect(cx, curY, cw, heroH, 10, 0xFF17161B);
            canvas.drawRoundedOutline(cx, curY, cw, heroH, 10, 1, soldOut ? BORDER : withAlpha(AMBER, 0x77));

            // Top badge row
            String fBadge = featured.discountPct > 0 ? "OFERTA DESTACADA  -" + featured.discountPct + "%" : "DESTACADO DEL CICLO";
            canvas.drawText(fBadge, cx + 9, curY + 7, AMBER, 0.48f, true, false);
            String stockTxt = soldOut ? "AGOTADO" : "Quedan " + featured.stock + "/" + featured.maxStock;
            float sw = canvas.getTextWidth(stockTxt, 0.48f);
            canvas.drawText(stockTxt, cx + cw - sw - 9, curY + 7, soldOut ? RED : TXT_SECONDARY, 0.48f, true, false);

            // Item showcase box
            canvas.drawRoundedRect(cx + 8, curY + 18, 30, 30, 7, BG_INSET);
            canvas.drawRoundedOutline(cx + 8, curY + 18, 30, 30, 7, 1, withAlpha(featured.rarity.color, 0x44));
            canvas.drawItem(featured.itemStack, cx + 14, curY + 24, 1.15f);

            int tx = cx + 44;
            canvas.drawText(fit(canvas, featured.name, cw - 52, 0.64f), tx, curY + 19, TXT_PRIMARY, 0.64f, true, false);
            canvas.drawText("x" + featured.itemStack.getCount() + "  |  " + featured.category + "  |  " + featured.rarity.label,
                    tx, curY + 30, TXT_MUTED, 0.46f, false, false);

            // Price & Buy button row
            String finalP = String.format(Locale.ROOT, "$%.0f", featured.price);
            canvas.drawText(finalP, tx, curY + 46, GREEN, 0.72f, true, false);
            if (featured.discountPct > 0) {
                float fpW = canvas.getTextWidth(finalP, 0.72f);
                String origP = String.format(Locale.ROOT, "$%.0f", featured.originalPrice);
                canvas.drawText(origP, tx + fpW + 6, curY + 48, TXT_MUTED, 0.48f, false, false);
                int strikeW = Math.round(canvas.getTextWidth(origP, 0.48f));
                canvas.drawRoundedRect(Math.round(tx + fpW + 6), curY + 51, strikeW, 1, 0, TXT_MUTED);
            }

            int btnW = 50;
            int btnX = cx + cw - btnW - 8;
            int btnY = curY + 44;
            boolean hBuy = !soldOut && inside(btnX, btnY, btnW, 17);
            canvas.drawRoundedRect(btnX, btnY, btnW, 17, 6, soldOut ? BG_INSET : (hBuy ? 0xFF2ED56E : GREEN));
            canvas.drawText(soldOut ? "Agotado" : "Comprar", btnX + btnW / 2.0f, btnY + 5, soldOut ? TXT_MUTED : 0xFF04140A, 0.52f, true, true);

            if (!soldOut) {
                ShopModels.OfficialStoreItem toBuy = featured;
                zona(btnX, btnY, btnW, 17, () -> {
                    clique();
                    playSuccessSound();
                    BridgeNetworking.sendToServer(ShopActionPacket.buyFromNpc(toBuy.id));
                    DynamicIslandHud.toast("+", "PeraShop", "Comprando " + toBuy.name, GREEN, 60);
                });
            }

            curY += heroH + 10;
        }

        // C. Rotating Selection List
        canvas.drawText("SELECCION DE ESTE CICLO (" + regular.size() + ")", cx + 2, curY, TXT_MUTED, 0.48f, true, false);
        curY += 11;

        if (regular.isEmpty() && featured == null) {
            canvas.drawRoundedRect(cx, curY, cw, 38, 8, BG_CARD);
            canvas.drawText("Sin resultados para \"" + query + "\"", cx + cw / 2.0f, curY + 15, TXT_MUTED, 0.54f, false, true);
        } else {
            for (ShopModels.OfficialStoreItem item : regular) {
                if (curY + rowH >= contentY - 10 && curY <= contentY + contentH + 10) {
                    boolean soldOut = item.stock <= 0;
                    boolean hover = inside(cx, curY, cw, rowH);
                    int rarCol = item.rarity.color;

                    canvas.drawRoundedRect(cx, curY, cw, rowH, 8, hover ? BG_CARD_HOVER : BG_CARD);
                    canvas.drawRoundedOutline(cx, curY, cw, rowH, 8, 1, BORDER);

                    // Left Item Box
                    canvas.drawRoundedRect(cx + 7, curY + 11, 28, 28, 6, BG_INSET);
                    canvas.drawRoundedOutline(cx + 7, curY + 11, 28, 28, 6, 1, withAlpha(rarCol, 0x3A));
                    canvas.drawItem(item.itemStack, cx + 13, curY + 17, 1.05f);

                    int tx = cx + 41;
                    // Rarity / Discount badge top right
                    String rightTag = item.discountPct > 0 ? "-" + item.discountPct + "%" : item.rarity.label;
                    int tagCol = item.discountPct > 0 ? AMBER : rarCol;
                    int tagW = Math.max(26, Math.round(canvas.getTextWidth(rightTag, 0.44f) + 8));
                    int tagX = cx + cw - tagW - 7;
                    canvas.drawRoundedRect(tagX, curY + 7, tagW, 10, 4, withAlpha(tagCol, 0x22));
                    canvas.drawText(rightTag, tagX + tagW / 2.0f, curY + 9, tagCol, 0.44f, true, true);

                    canvas.drawText(fit(canvas, item.name, cw - 52 - tagW, 0.60f), tx, curY + 7, TXT_PRIMARY, 0.60f, true, false);
                    String meta = "x" + item.itemStack.getCount() + "  |  " + item.category + "  |  " + (soldOut ? "Agotado" : "Stock " + item.stock + "/" + item.maxStock);
                    canvas.drawText(fit(canvas, meta, cw - 50, 0.46f), tx, curY + 19, soldOut ? RED : TXT_MUTED, 0.46f, false, false);

                    // Bottom price + Buy button
                    canvas.drawText(String.format(Locale.ROOT, "$%.0f", item.price), tx, curY + 34, soldOut ? TXT_MUTED : GREEN, 0.66f, true, false);

                    int btnW = 48;
                    int btnX = cx + cw - btnW - 7;
                    int btnY = curY + 31;
                    boolean hBuy = !soldOut && inside(btnX, btnY, btnW, 15);
                    canvas.drawRoundedRect(btnX, btnY, btnW, 15, 5, soldOut ? BG_INSET : (hBuy ? GREEN : withAlpha(GREEN, 0x22)));
                    canvas.drawRoundedOutline(btnX, btnY, btnW, 15, 5, 1, soldOut ? BORDER : withAlpha(GREEN, 0x66));
                    canvas.drawText(soldOut ? "Agotado" : "Comprar", btnX + btnW / 2.0f, btnY + 4, soldOut ? TXT_MUTED : (hBuy ? 0xFF04140A : GREEN), 0.50f, true, true);

                    if (!soldOut) {
                        ShopModels.OfficialStoreItem toBuy = item;
                        zona(btnX, btnY, btnW, 15, () -> {
                            clique();
                            playSuccessSound();
                            BridgeNetworking.sendToServer(ShopActionPacket.buyFromNpc(toBuy.id));
                        });
                    }
                }
                curY += rowGap;
            }
        }

        canvas.popClip();
    }

    // =========================================================================
    // 3. TAB 1: WHOLESALE NPC EXPORTS (SORTED BY HIGH DEMAND FIRST)
    // =========================================================================

    private void renderWholesaleTab(AuraCanvas canvas, int contentY, int contentH) {
        String query = normalizedQuery();
        List<ShopModels.WholesaleItem> raw = ShopClientCache.get().getWholesaleCatalog();
        List<ShopModels.WholesaleItem> items = new ArrayList<>();
        for (ShopModels.WholesaleItem w : raw) {
            if (matchesQuery(query, w.name, w.category, "")) items.add(w);
        }

        int rowH = 50;
        int rowGap = 56;
        int totalH = 18 + Math.max(1, items.size()) * rowGap + 10;
        area(0, contentY, W, contentH, wholesaleScroll, false);
        float scroll = wholesaleScroll.pos(Math.max(0, totalH - contentH));
        canvas.pushClip(0, contentY, W, contentH);

        int curY = Math.round(contentY + 6 - scroll);
        int cx = 8;
        int cw = W - 16;

        canvas.drawText("DEMANDA CORPORATIVA (ROTA CADA 20m)", cx + 2, curY, TXT_MUTED, 0.48f, true, false);
        curY += 11;

        Player player = Minecraft.getInstance().player;

        for (ShopModels.WholesaleItem item : items) {
            if (curY + rowH >= contentY - 10 && curY <= contentY + contentH + 10) {
                int owned = countInPlayerInv(player, item.sampleStack);
                boolean canSell = owned >= item.requiredCount;
                boolean hi = item.isHighDemand();
                boolean lo = item.isLowDemand();

                canvas.drawRoundedRect(cx, curY, cw, rowH, 8, inside(cx, curY, cw, rowH) ? BG_CARD_HOVER : BG_CARD);
                canvas.drawRoundedOutline(cx, curY, cw, rowH, 8, 1, hi ? withAlpha(AMBER, 0x66) : BORDER);

                canvas.drawRoundedRect(cx + 7, curY + 11, 28, 28, 6, BG_INSET);
                canvas.drawItem(item.sampleStack, cx + 13, curY + 17, 1.05f);

                int tx = cx + 41;
                int rightPad = (hi || lo) ? 40 : 6;
                canvas.drawText(fit(canvas, item.name, cw - 48 - rightPad, 0.60f), tx, curY + 7, TXT_PRIMARY, 0.60f, true, false);

                if (hi || lo) {
                    int pct = (int) Math.round((item.currentMultiplier - 1.0) * 100);
                    String dTag = (pct >= 0 ? "+" : "") + pct + "%";
                    int dCol = hi ? AMBER : RED;
                    int dW = 34;
                    int dX = cx + cw - dW - 7;
                    canvas.drawRoundedRect(dX, curY + 7, dW, 10, 4, withAlpha(dCol, 0x24));
                    canvas.drawText(dTag, dX + dW / 2.0f, curY + 9, dCol, 0.46f, true, true);
                }

                String sub = "Lote " + item.requiredCount + "  |  Tienes " + owned;
                canvas.drawText(fit(canvas, sub, cw - 50, 0.46f), tx, curY + 19, canSell ? BLUE : TXT_MUTED, 0.46f, false, false);

                String payStr = String.format(Locale.ROOT, "+$%.0f", item.getFinalPayout());
                canvas.drawText(payStr, tx, curY + 33, GREEN, 0.66f, true, false);

                int btnW = 48;
                int btnX = cx + cw - btnW - 7;
                int btnY = curY + 30;
                boolean hSell = canSell && inside(btnX, btnY, btnW, 15);
                canvas.drawRoundedRect(btnX, btnY, btnW, 15, 5, canSell ? (hSell ? GREEN : withAlpha(GREEN, 0x22)) : BG_INSET);
                canvas.drawRoundedOutline(btnX, btnY, btnW, 15, 5, 1, canSell ? withAlpha(GREEN, 0x66) : BORDER);
                canvas.drawText("Vender", btnX + btnW / 2.0f, btnY + 4, canSell ? (hSell ? 0xFF04140A : GREEN) : TXT_MUTED, 0.50f, true, true);

                if (canSell) {
                    String wid = item.id;
                    zona(btnX, btnY, btnW, 15, () -> {
                        clique();
                        playCashSound();
                        BridgeNetworking.sendToServer(ShopActionPacket.sellToNpc(wid));
                    });
                }
            }
            curY += rowGap;
        }

        canvas.popClip();
    }

    // =========================================================================
    // 4. TAB 2: P2P PLAYER MARKETPLACE (WITH CANCEL FOR OWN LISTINGS)
    // =========================================================================

    private void renderMarketplaceTab(AuraCanvas canvas, int contentY, int contentH) {
        String query = normalizedQuery();
        List<ShopModels.PlayerListing> raw = ShopClientCache.get().getListings();
        List<ShopModels.PlayerListing> listings = new ArrayList<>();
        for (ShopModels.PlayerListing l : raw) {
            if (matchesQuery(query, l.itemStack.getHoverName().getString(), l.sellerName, "")) {
                listings.add(l);
            }
        }

        int cx = 8;
        int cw = W - 16;

        if (listings.isEmpty()) {
            int ey = contentY + contentH / 2 - 26;
            canvas.drawRoundedRect(cx, ey, cw, 58, 10, BG_CARD);
            canvas.drawRoundedOutline(cx, ey, cw, 58, 10, 1, BORDER);
            canvas.drawText("Sin publicaciones activas", cx + cw / 2.0f, ey + 11, TXT_PRIMARY, 0.62f, true, true);
            canvas.drawText("Publica tus items y vende a otros jugadores.", cx + cw / 2.0f, ey + 23, TXT_MUTED, 0.46f, false, true);

            int bW = 86;
            int bX = cx + (cw - bW) / 2;
            int bY = ey + 36;
            boolean h = inside(bX, bY, bW, 16);
            canvas.drawRoundedRect(bX, bY, bW, 16, 6, h ? 0xFF2ED56E : GREEN);
            canvas.drawText("Publicar Item", bX + bW / 2.0f, bY + 4, 0xFF04140A, 0.52f, true, true);
            zona(bX, bY, bW, 16, () -> { clique(); activeTab = 3; });
            return;
        }

        int rowH = 50;
        int rowGap = 56;
        int totalH = 12 + listings.size() * rowGap;
        area(0, contentY, W, contentH, marketScroll, false);
        float scroll = marketScroll.pos(Math.max(0, totalH - contentH));
        canvas.pushClip(0, contentY, W, contentH);

        int curY = Math.round(contentY + 6 - scroll);
        Player me = Minecraft.getInstance().player;
        UUID myUuid = me != null ? me.getUUID() : null;

        for (ShopModels.PlayerListing listing : listings) {
            if (curY + rowH >= contentY - 10 && curY <= contentY + contentH + 10) {
                boolean isMine = myUuid != null && myUuid.equals(listing.sellerUuid);

                canvas.drawRoundedRect(cx, curY, cw, rowH, 8, inside(cx, curY, cw, rowH) ? BG_CARD_HOVER : BG_CARD);
                canvas.drawRoundedOutline(cx, curY, cw, rowH, 8, 1, isMine ? withAlpha(BLUE, 0x55) : BORDER);

                canvas.drawRoundedRect(cx + 7, curY + 11, 28, 28, 6, BG_INSET);
                canvas.drawItem(listing.itemStack, cx + 13, curY + 17, 1.05f);

                int tx = cx + 41;
                String rawName = listing.itemStack.getHoverName().getString();
                canvas.drawText(fit(canvas, rawName, cw - 50, 0.60f), tx, curY + 7, TXT_PRIMARY, 0.60f, true, false);
                canvas.drawText("x" + listing.itemStack.getCount() + "  |  @" + listing.sellerName, tx, curY + 19, TXT_MUTED, 0.46f, false, false);
                canvas.drawText(String.format(Locale.ROOT, "$%.0f", listing.price), tx, curY + 33, GREEN, 0.66f, true, false);

                int btnW = 48;
                int btnX = cx + cw - btnW - 7;
                int btnY = curY + 30;
                if (isMine) {
                    boolean hc = inside(btnX, btnY, btnW, 15);
                    canvas.drawRoundedRect(btnX, btnY, btnW, 15, 5, hc ? RED : withAlpha(RED, 0x22));
                    canvas.drawRoundedOutline(btnX, btnY, btnW, 15, 5, 1, withAlpha(RED, 0x66));
                    canvas.drawText("Cancelar", btnX + btnW / 2.0f, btnY + 4, hc ? 0xFFFFFFFF : RED, 0.50f, true, true);
                    String lid = listing.listingId;
                    zona(btnX, btnY, btnW, 15, () -> {
                        clique();
                        BridgeNetworking.sendToServer(ShopActionPacket.cancelListing(lid));
                    });
                } else {
                    boolean hb = inside(btnX, btnY, btnW, 15);
                    canvas.drawRoundedRect(btnX, btnY, btnW, 15, 5, hb ? GREEN : withAlpha(GREEN, 0x22));
                    canvas.drawRoundedOutline(btnX, btnY, btnW, 15, 5, 1, withAlpha(GREEN, 0x66));
                    canvas.drawText("Comprar", btnX + btnW / 2.0f, btnY + 4, hb ? 0xFF04140A : GREEN, 0.50f, true, true);
                    String lid = listing.listingId;
                    zona(btnX, btnY, btnW, 15, () -> {
                        clique();
                        playSuccessSound();
                        BridgeNetworking.sendToServer(ShopActionPacket.buyListing(lid));
                    });
                }
            }
            curY += rowGap;
        }

        canvas.popClip();
    }

    // =========================================================================
    // 5. TAB 3: PUBLISH ITEM (CLEAN CENTERED GRID + PRICE PRESETS)
    // =========================================================================

    private void renderSellTab(AuraCanvas canvas, int contentY, int contentH) {
        Player player = Minecraft.getInstance().player;
        if (player == null) return;

        int cx = 8;
        int cw = W - 16;

        canvas.drawText("SELECCIONA UN ITEM DE TU INVENTARIO", cx + 2, contentY + 6, TXT_MUTED, 0.48f, true, false);

        int cols = 6;
        int gap = 3;
        int slotSize = Math.min(24, (cw - (cols - 1) * gap) / cols);
        int gridW = cols * slotSize + (cols - 1) * gap;
        int gridX = (W - gridW) / 2;
        int gridY = contentY + 18;

        for (int i = 0; i < 24; i++) {
            int col = i % cols;
            int row = i / cols;
            int sx = gridX + col * (slotSize + gap);
            int sy = gridY + row * (slotSize + gap);

            ItemStack stack = player.getInventory().getItem(i);
            boolean sel = (selectedInventorySlot == i);
            boolean hov = inside(sx, sy, slotSize, slotSize);

            canvas.drawRoundedRect(sx, sy, slotSize, slotSize, 5, sel ? withAlpha(BLUE, 0x33) : (hov ? BG_CARD_HOVER : BG_CARD));
            canvas.drawRoundedOutline(sx, sy, slotSize, slotSize, 5, 1, sel ? BLUE : BORDER);

            if (!stack.isEmpty()) {
                int pad = (slotSize - 16) / 2;
                canvas.drawItem(stack, sx + pad, sy + pad, 1.0f);
            }

            final int slotIdx = i;
            zona(sx, sy, slotSize, slotSize, () -> {
                if (!stack.isEmpty()) {
                    clique();
                    selectedInventorySlot = slotIdx;
                }
            });
        }

        int formY = gridY + 4 * (slotSize + gap) + 8;
        int formH = 74;

        canvas.drawRoundedRect(cx, formY, cw, formH, 10, BG_CARD);
        canvas.drawRoundedOutline(cx, formY, cw, formH, 10, 1, selectedInventorySlot >= 0 ? withAlpha(BLUE, 0x66) : BORDER);

        if (selectedInventorySlot >= 0 && selectedInventorySlot < player.getInventory().getContainerSize()) {
            ItemStack selected = player.getInventory().getItem(selectedInventorySlot);
            if (!selected.isEmpty()) {
                canvas.drawRoundedRect(cx + 8, formY + 8, 26, 26, 6, BG_INSET);
                canvas.drawItem(selected, cx + 13, formY + 13, 1.0f);

                canvas.drawText(fit(canvas, selected.getHoverName().getString(), cw - 44, 0.60f), cx + 40, formY + 9, TXT_PRIMARY, 0.60f, true, false);
                canvas.drawText("Cantidad: x" + selected.getCount() + "  |  Comision 5%", cx + 40, formY + 21, TXT_MUTED, 0.46f, false, false);

                // Quick Price Presets
                String[] presets = {"50", "250", "1000"};
                int pX = cx + 8;
                int pY = formY + 39;
                int pW = 30;
                for (int i = 0; i < presets.length; i++) {
                    int bx = pX + i * (pW + 3);
                    boolean hp = inside(bx, pY, pW, 13);
                    canvas.drawRoundedRect(bx, pY, pW, 13, 4, hp ? BG_CONTROL : BG_INSET);
                    canvas.drawRoundedOutline(bx, pY, pW, 13, 4, 1, BORDER);
                    canvas.drawText("$" + presets[i], bx + pW / 2.0f, pY + 3, TXT_SECONDARY, 0.44f, true, true);
                    String val = presets[i];
                    zona(bx, pY, pW, 13, () -> {
                        clique();
                        sellPriceInput.texto(val);
                    });
                }

                // Price Input + Publish Button
                int inputW = cw - 72;
                int inputY = formY + 55;
                canvas.drawRoundedRect(cx + 8, inputY, inputW, 14, 5, BG_INSET);
                canvas.drawRoundedOutline(cx + 8, inputY, inputW, 14, 5, 1, sellPriceInput.foco() ? BLUE : BORDER);
                this.sellPriceInput.desenhar(t, cx + 12, inputY + 3, inputW - 8, 9, "Precio", TXT_PRIMARY, 0);
                zona(cx + 8, inputY, inputW, 14, () -> {
                    searchBar.setFocused(false);
                    sellPriceInput.foco(true);
                    sellPriceInput.tocar(t, mx);
                });

                int pubW = 50;
                int pubX = cx + cw - pubW - 8;
                boolean hPub = inside(pubX, inputY, pubW, 14);
                canvas.drawRoundedRect(pubX, inputY, pubW, 14, 5, hPub ? 0xFF2ED56E : GREEN);
                canvas.drawText("Publicar", pubX + pubW / 2.0f, inputY + 4, 0xFF04140A, 0.50f, true, true);
                zona(pubX, inputY, pubW, 14, () -> {
                    clique();
                    try {
                        double price = Double.parseDouble(sellPriceInput.texto().trim());
                        if (price > 0) {
                            BridgeNetworking.sendToServer(ShopActionPacket.createListing(selectedInventorySlot, price));
                            selectedInventorySlot = -1;
                            activeTab = 2;
                        }
                    } catch (NumberFormatException ignored) {}
                });
                return;
            }
        }

        canvas.drawText("Toca un item arriba para fijar precio.", cx + cw / 2.0f, formY + 32, TXT_MUTED, 0.52f, false, true);
    }

    // =========================================================================
    // 6. BOTTOM NAVIGATION BAR (4 CLEAN TABS WITH VECTOR MICRO-ICONS)
    // =========================================================================

    private void renderBottomTabBar(AuraCanvas canvas) {
        int barH = 28;
        int barY = Y0 + H - barH;
        canvas.drawRoundedRect(0, barY, W, barH, 0, BG_HEADER);
        canvas.drawRoundedRect(0, barY, W, 1, 0, BORDER);

        String[] labels = {"Tienda", "Mayorista", "Mercado", "Publicar"};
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
            canvas.drawText(labels[i], cx, barY + 17, txtCol, 0.48f, sel, true);

            final int tabIdx = i;
            zona(Math.round(tx), barY, Math.round(tabW), barH, () -> {
                if (activeTab != tabIdx) {
                    clique();
                    activeTab = tabIdx;
                    searchBar.setFocused(false);
                    sellPriceInput.foco(false);
                    BridgeNetworking.sendToServer(ShopActionPacket.requestSync());
                }
            });
        }
    }

    // =========================================================================
    // VECTOR MICRO-ICONS & UTILITIES (ZERO EMOJIS)
    // =========================================================================

    private void drawStoreBrandMark(AuraCanvas canvas, int x, int y) {
        canvas.drawRoundedRect(x, y, 15, 15, 4, 0xFF102030);
        canvas.drawRoundedOutline(x, y, 15, 15, 4, 1, withAlpha(BLUE, 0x66));
        canvas.drawRoundedOutline(x + 4, y + 6, 7, 6, 1, 1, BLUE);
        canvas.drawRoundedOutline(x + 5, y + 3, 5, 4, 2, 1, 0xFF7DD3FC);
    }

    private void drawTabIcon(AuraCanvas canvas, int idx, int cx, int y, int col) {
        switch (idx) {
            case 0 -> { // Tienda: shopping bag
                canvas.drawRoundedOutline(cx - 5, y + 2, 10, 6, 1, 1, col);
                canvas.drawRoundedOutline(cx - 3, y, 6, 3, 2, 1, col);
            }
            case 1 -> { // Mayorista: stacked crates
                canvas.drawRoundedOutline(cx - 5, y, 10, 4, 1, 1, col);
                canvas.drawRoundedOutline(cx - 5, y + 5, 10, 3, 1, 1, col);
            }
            case 2 -> { // Mercado P2P: exchange arrows
                canvas.drawRoundedRect(cx - 5, y + 2, 10, 1, 0, col);
                canvas.drawRoundedRect(cx + 3, y + 1, 2, 3, 0, col);
                canvas.drawRoundedRect(cx - 5, y + 6, 10, 1, 0, col);
                canvas.drawRoundedRect(cx - 5, y + 5, 2, 3, 0, col);
            }
            case 3 -> { // Publicar: crisp plus icon
                canvas.drawRoundedRect(cx - 4, y + 3, 9, 2, 1, col);
                canvas.drawRoundedRect(cx - 1, y, 2, 8, 1, col);
            }
        }
    }

    private void drawProgressBar(AuraCanvas canvas, int x, int y, int w, int h, float frac, int color) {
        float clamped = Math.max(0f, Math.min(1f, frac));
        canvas.drawRoundedRect(x, y, w, h, h / 2, 0xFF1C2332);
        int fillW = Math.round(w * clamped);
        if (fillW > 0) {
            canvas.drawRoundedRect(x, y, Math.max(h, fillW), h, h / 2, color);
        }
    }

    private String normalizedQuery() {
        String q = searchBar.getText();
        return q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
    }

    private static boolean matchesQuery(String query, String a, String b, String c) {
        if (query.isEmpty()) return true;
        return (a != null && a.toLowerCase(Locale.ROOT).contains(query))
                || (b != null && b.toLowerCase(Locale.ROOT).contains(query))
                || (c != null && c.toLowerCase(Locale.ROOT).contains(query));
    }

    private static int countInPlayerInv(Player player, ItemStack sample) {
        if (player == null || sample == null || sample.isEmpty()) return 0;
        int total = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack st = player.getInventory().getItem(i);
            if (ItemStack.isSameItem(st, sample)) total += st.getCount();
        }
        return total;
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

    private static String formatTimer(long totalSec) {
        long m = totalSec / 60L;
        long s = totalSec % 60L;
        return String.format(Locale.ROOT, "%02d:%02d", m, s);
    }

    private void playSuccessSound() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.2F));
        }
    }

    private void playCashSound() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.4F));
        }
    }
}
