package com.sammwy.perapay.client.peraos;

import com.mojang.blaze3d.systems.RenderSystem;
import com.sammwy.perapay.PeraPayMod;
import com.sammwy.perapay.bank.BankAccount;
import com.sammwy.perapay.bank.BankManager;
import com.sammwy.perapay.bank.CardTier;
import com.sammwy.perapay.bank.Transaction;
import com.sammwy.perapay.bank.business.BusinessAccount;
import com.sammwy.perapay.bank.business.BusinessRole;
import com.sammwy.perapay.loan.Loan;
import com.sammwy.perapay.loan.LoanManager;
import com.sammwy.perapay.network.BankActionPacket;
import com.sammwy.perapay.network.PeraPayNetworking;
import com.sammwy.perapay.ticket.DigitalTicket;
import com.sammwy.perapay.ticket.TicketManager;
import dev.cinebloco.client.peraos.AppComum;
import dev.cinebloco.client.peraos.Campo;
import dev.cinebloco.client.peraos.Mola;
import dev.cinebloco.client.peraos.Rolagem;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * PeraWalletApp: Modern Next-Gen Banking & Fintech App for PeraPhone.
 * Inspired by Revolut, Apple Wallet and Nubank:
 * - Dynamic Titanium / Apple Card metal rendering with holographic chip & tier gradients.
 * - Hero Balance section with live privacy toggle (hide/show balance).
 * - Tactile 4-button quick action hub (Transfer, Deposit emeralds, Withdraw cash, Freeze card).
 * - Smooth scrollable recent transaction activity feed with category tags.
 * - Corporate & Clan business accounts hub with shared vaults & member management.
 * - Financial credit lines & pre-approved loans with daily auto-debit simulator.
 * - Apple Wallet style event passes & digital tickets with QR codes.
 */
public class PeraWalletApp extends AppComum {

    public enum Tab {
        ACCOUNT("💳", "Cuenta"),
        BUSINESS("🏢", "Empresas"),
        LOANS("🏦", "Créditos"),
        PASSES("🎟️", "Billetera");

        public final String icon;
        public final String title;

        Tab(String icon, String title) {
            this.icon = icon;
            this.title = title;
        }
    }

    private static final ResourceLocation ICON = new ResourceLocation(PeraPayMod.MOD_ID, "textures/peraos/app/wallet.png");

    // Palette: Deep Obsidian, Frosted Glass & Cupertino Accents
    private static final int BG_VOID = 0xFF0A0A0C;
    private static final int BG_SURFACE = 0xFF141418;
    private static final int BG_CARD = 0xFF1C1C22;
    private static final int BG_CARD_HOVER = 0xFF26262E;
    private static final int BG_INPUT = 0xFF16161C;
    private static final int BORDER_SUBTLE = 0xFF2C2C36;
    private static final int BORDER_HIGHLIGHT = 0x44FFFFFF;
    private static final int DIVIDER = 0xFF24242C;

    private static final int ACCENT_BLUE = 0xFF0A84FF;
    private static final int ACCENT_GREEN = 0xFF30D158;
    private static final int ACCENT_GOLD = 0xFFFFD60A;
    private static final int ACCENT_RED = 0xFFFF453A;
    private static final int ACCENT_PURPLE = 0xFFBF5AF2;
    private static final int ACCENT_CYAN = 0xFF5AC8FA;

    private static final int TEXT_PRIMARY = 0xFFFFFFFF;
    private static final int TEXT_SECONDARY = 0xFF8E8E93;
    private static final int TEXT_MUTED = 0xFF636366;

    private Tab currentTab = Tab.ACCOUNT;
    private final Mola tabThumbMola = new Mola(0.25f, 0.90f, 0f);

    // Scrollbars
    private final Rolagem homeScroll = new Rolagem();
    private final Rolagem bizScroll = new Rolagem();
    private final Rolagem loanScroll = new Rolagem();
    private final Rolagem passScroll = new Rolagem();

    // Sheets & Modals
    private boolean showTransferSheet = false;
    private final Campo transferRecipient = new Campo(24);
    private final Campo transferAmount = new Campo(8);
    private final Campo transferConcept = new Campo(32);

    private boolean showDepositSheet = false;
    private final Campo depositAmount = new Campo(8);

    private boolean showWithdrawSheet = false;
    private final Campo withdrawAmount = new Campo(8);

    private boolean showNewBizSheet = false;
    private final Campo newBizName = new Campo(24);

    private boolean showInviteBizSheet = false;
    private String selectedBizId = "";
    private final Campo inviteUsername = new Campo(24);

    private boolean hideBalance = false;
    private int syncCooldown = 0;
    private static final SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault());

    public PeraWalletApp() {
        this.depositAmount.texto("16");
        this.withdrawAmount.texto("16");
    }

    @Override
    public String id() {
        return "perawallet";
    }

    @Override
    public String nome() {
        return "PeraBank";
    }

    @Override
    public ResourceLocation icone() {
        return ICON;
    }

    @Override
    public int fundo() {
        return BG_VOID;
    }

    @Override
    public boolean barraEscura() {
        return false;
    }

    @Override
    public void abriu() {
        super.abriu();
        PeraPayNetworking.sendToServer(BankActionPacket.requestSync());
    }

    @Override
    public boolean digitando() {
        return (showTransferSheet && (transferRecipient.foco() || transferAmount.foco() || transferConcept.foco())) ||
               (showDepositSheet && depositAmount.foco()) ||
               (showWithdrawSheet && withdrawAmount.foco()) ||
               (showNewBizSheet && newBizName.foco()) ||
               (showInviteBizSheet && inviteUsername.foco());
    }

    @Override
    public boolean tecla(int keyCode, int scanCode, int modifiers) {
        if (showTransferSheet) {
            if (transferRecipient.foco()) return transferRecipient.tecla(keyCode, scanCode);
            if (transferAmount.foco()) return transferAmount.tecla(keyCode, scanCode);
            if (transferConcept.foco()) return transferConcept.tecla(keyCode, scanCode);
        }
        if (showDepositSheet && depositAmount.foco()) return depositAmount.tecla(keyCode, scanCode);
        if (showWithdrawSheet && withdrawAmount.foco()) return withdrawAmount.tecla(keyCode, scanCode);
        if (showNewBizSheet && newBizName.foco()) return newBizName.tecla(keyCode, scanCode);
        if (showInviteBizSheet && inviteUsername.foco()) return inviteUsername.tecla(keyCode, scanCode);
        return super.tecla(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean caractere(char c, int modifiers) {
        if (showTransferSheet) {
            if (transferRecipient.foco()) return transferRecipient.caractere(c);
            if (transferAmount.foco()) return transferAmount.caractere(c);
            if (transferConcept.foco()) return transferConcept.caractere(c);
        }
        if (showDepositSheet && depositAmount.foco()) return depositAmount.caractere(c);
        if (showWithdrawSheet && withdrawAmount.foco()) return withdrawAmount.caractere(c);
        if (showNewBizSheet && newBizName.foco()) return newBizName.caractere(c);
        if (showInviteBizSheet && inviteUsername.foco()) return inviteUsername.caractere(c);
        return super.caractere(c, modifiers);
    }

    @Override
    protected void quadro(float partialTick) {
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);

        syncCooldown++;
        if (syncCooldown % 120 == 0) {
            PeraPayNetworking.sendToServer(BankActionPacket.requestSync());
        }

        BankAccount acc = BankManager.getClientAccount();

        // 1. Top Executive Header Bar (Height: 32)
        renderHeader(acc);

        // 2. Main Content Viewport
        int contentY = Y0 + 33;
        int contentH = H - 33 - 24;

        if (acc == null) {
            t.meioDe("Conectando con Servidor PeraBank...", 0, W, Y0 + H / 2, TEXT_SECONDARY, 0.75f, false);
        } else {
            switch (currentTab) {
                case ACCOUNT -> renderAccountTab(acc, contentY, contentH);
                case BUSINESS -> renderBusinessTab(acc, contentY, contentH);
                case LOANS -> renderLoansTab(acc, contentY, contentH);
                case PASSES -> renderPassesTab(acc, contentY, contentH);
            }
        }

        // 3. Cupertino Bottom Navigation Bar (Height: 24)
        renderBottomTabBar();

        // 4. Modal Bottom Sheets
        if (showTransferSheet) renderTransferSheet();
        if (showDepositSheet) renderDepositSheet();
        if (showWithdrawSheet) renderWithdrawSheet(acc);
        if (showNewBizSheet) renderNewBizSheet();
        if (showInviteBizSheet) renderInviteBizSheet();
    }

    // =========================================================================
    // 1. TOP EXECUTIVE HEADER
    // =========================================================================

    private void renderHeader(BankAccount acc) {
        t.ret(0, Y0, W, 32, 0xF0121216);
        t.linhaH(0, Y0 + 31, W, DIVIDER);

        String username = acc != null ? acc.ownerName : "Usuario";
        String initial = username.isEmpty() ? "P" : username.substring(0, 1).toUpperCase();

        // Left Avatar Circle with Initials
        t.arred(8, Y0 + 6, 20, 20, 10, 0xFF0A84FF);
        t.contorno(8, Y0 + 6, 20, 20, 10, 0x88FFFFFF);
        t.meioDe(initial, 8, 20, Y0 + 10, TEXT_PRIMARY, 0.70f, true);

        // Greeting
        t.texto("Hola, @" + username, 33, Y0 + 6, TEXT_PRIMARY, 0.78f, true);
        t.texto("PeraBank Mobile", 33, Y0 + 17, TEXT_MUTED, 0.54f, false);

        // Right Controls: Privacy Eye & Sync
        int eyeX = W - 44;
        boolean eyeHov = apertado(eyeX, Y0 + 7, 18, 18);
        t.arred(eyeX, Y0 + 7, 18, 18, 5, eyeHov ? 0xFF2C2C34 : BG_CARD);
        t.contorno(eyeX, Y0 + 7, 18, 18, 5, BORDER_SUBTLE);
        t.meioDe(hideBalance ? "🙈" : "👁️", eyeX, 18, Y0 + 10, TEXT_PRIMARY, 0.60f, false);
        zona(eyeX, Y0 + 7, 18, 18, () -> {
            clique();
            hideBalance = !hideBalance;
        });

        int syncX = W - 22;
        boolean syncHov = apertado(syncX, Y0 + 7, 18, 18);
        t.arred(syncX, Y0 + 7, 18, 18, 5, syncHov ? 0xFF2C2C34 : BG_CARD);
        t.contorno(syncX, Y0 + 7, 18, 18, 5, BORDER_SUBTLE);
        t.meioDe("🔄", syncX, 18, Y0 + 10, TEXT_PRIMARY, 0.60f, false);
        zona(syncX, Y0 + 7, 18, 18, () -> {
            clique();
            PeraPayNetworking.sendToServer(BankActionPacket.requestSync());
        });
    }

    // =========================================================================
    // 2. TAB 0: CUENTA, TARJETA TITANIUM & MOVIMIENTOS RECIENTES
    // =========================================================================

    private void renderAccountTab(BankAccount acc, int contentY, int contentH) {
        int cardH = 82;
        int heroH = 46;
        int actionHubH = 44;
        int txRowH = 34;
        int txSpacing = 38;
        int totalH = cardH + heroH + actionHubH + 24 + Math.max(2, acc.transactions.size()) * txSpacing + 16;

        area(0, contentY, W, contentH, homeScroll, false);
        float scroll = homeScroll.pos(Math.max(0, totalH - contentH));
        t.recortar(0, contentY, W, contentH);

        int curY = Math.round(contentY + 5 - scroll);
        int cx = 8;
        int cw = W - 16;

        // --- A. Apple / Titanium Metal Debit Card ---
        renderTitaniumCard(cx, curY, cw, cardH, acc);
        curY += cardH + 7;

        // --- B. Balance Hero Card ---
        t.arred(cx, curY, cw, heroH, 8, BG_SURFACE);
        t.contorno(cx, curY, cw, heroH, 8, BORDER_SUBTLE);

        t.texto("Saldo Disponible en Cuenta", cx + 8, curY + 6, TEXT_MUTED, 0.54f, false);
        String balStr = hideBalance ? "••••••••" : (String.format(Locale.ROOT, "$ %,d", acc.balance));
        t.texto(balStr, cx + 8, curY + 16, ACCENT_GREEN, 1.10f, true);

        // Card Tier Tag on the right
        CardTier tier = acc.tier != null ? acc.tier : CardTier.STANDARD;
        String tierLabel = "★ " + tier.displayName.toUpperCase();
        int tierW = Math.max(48, Math.round(t.largura(tierLabel, 0.56f) + 10));
        int tierX = cx + cw - tierW - 8;
        t.arred(tierX, curY + 8, tierW, 14, 7, (0x33 << 24) | (tier.accentColor & 0x00FFFFFF));
        t.contorno(tierX, curY + 8, tierW, 14, 7, tier.accentColor);
        t.meioDe(tierLabel, tierX, tierW, curY + 11, tier.accentColor, 0.56f, true);

        String limitStr = "Límite: $" + tier.dailyLimit + "/día";
        float limW = t.largura(limitStr, 0.52f);
        t.texto(limitStr, cx + cw - limW - 8, curY + 28, TEXT_MUTED, 0.52f, false);

        curY += heroH + 7;

        // --- C. Quick Action 4-Pill Hub (Revolut / Nubank style) ---
        renderQuickActionHub(cx, curY, cw, acc);
        curY += actionHubH + 8;

        // --- D. Recent Transactions Feed ---
        t.texto("MOVIMIENTOS RECIENTES (" + acc.transactions.size() + ")", cx + 2, curY, TEXT_MUTED, 0.56f, true);
        curY += 12;

        if (acc.transactions.isEmpty()) {
            t.arred(cx, curY, cw, 40, 8, BG_CARD);
            t.contorno(cx, curY, cw, 40, 8, BORDER_SUBTLE);
            t.meioDe("Sin movimientos recientes en tu cuenta.", cx, cw, curY + 14, TEXT_MUTED, 0.60f, false);
        } else {
            for (Transaction tx : acc.transactions) {
                t.arred(cx, curY, cw, txRowH, 7, BG_CARD);
                t.contorno(cx, curY, cw, txRowH, 7, BORDER_SUBTLE);

                // Category Icon Capsule on Left
                int catCol = tx.category != null ? tx.category.color : ACCENT_BLUE;
                t.arred(cx + 6, curY + 6, 22, 22, 6, (0x33 << 24) | (catCol & 0x00FFFFFF));
                t.contorno(cx + 6, curY + 6, 22, 22, 6, (0x88 << 24) | (catCol & 0x00FFFFFF));
                String emoji = getCategoryEmoji(tx.category);
                t.meioDe(emoji, cx + 6, 22, curY + 10, TEXT_PRIMARY, 0.65f, true);

                // Concept & Party
                String title = tx.counterparty != null && !tx.counterparty.isEmpty() ? tx.counterparty : tx.category.label;
                if (title.length() > 18) title = title.substring(0, 17) + "..";
                t.texto(title, cx + 33, curY + 6, TEXT_PRIMARY, 0.70f, true);

                String sub = DATE_FORMAT.format(new Date(tx.timestamp)) + " • " + (tx.concept.length() > 16 ? tx.concept.substring(0, 15) + ".." : tx.concept);
                t.texto(sub, cx + 33, curY + 18, TEXT_MUTED, 0.52f, false);

                // Amount Pill on Right
                boolean isIngress = tx.amount >= 0;
                String amtStr = (isIngress ? "+$" : "-$") + Math.abs(tx.amount);
                int amtCol = isIngress ? ACCENT_GREEN : TEXT_PRIMARY;
                int pillBg = isIngress ? 0x2830D158 : 0x22FFFFFF;

                int pillW = Math.max(34, Math.round(t.largura(amtStr, 0.65f) + 10));
                int pillX = cx + cw - pillW - 6;
                t.arred(pillX, curY + 10, pillW, 14, 7, pillBg);
                t.meioDe(amtStr, pillX, pillW, curY + 13, amtCol, 0.65f, true);

                curY += txSpacing;
            }
        }

        t.soltar();
    }

    private void renderTitaniumCard(int x, int y, int w, int h, BankAccount acc) {
        CardTier tier = acc.tier != null ? acc.tier : CardTier.STANDARD;

        // Card Body with Metallic Finish
        t.arred(x, y, w, h, 10, tier.cardBgColor);
        t.contorno(x, y, w, h, 10, tier.accentColor);

        // Subtle Card Surface Sheen Lines
        t.linhaH(x + 10, y + 1, w - 20, 0x33FFFFFF);

        // Holographic EMV Contact Chip
        t.arred(x + 10, y + 10, 16, 12, 3, 0xFFD4AF37);
        t.contorno(x + 10, y + 10, 16, 12, 3, 0x88FFFFFF);
        t.texto(")))", x + 30, y + 11, 0xAAFFFFFF, 0.62f, true);

        // Brand & Network Badge on Top Right
        t.texto("PeraPay", x + w - 46, y + 8, TEXT_PRIMARY, 0.68f, true);
        t.arred(x + w - 18, y + 9, 8, 8, 4, 0xCCFF3B30);
        t.arred(x + w - 13, y + 9, 8, 8, 4, 0xCCFF9500);

        // Masked PAN (Card Number)
        String cardNum = acc.cardNumber != null ? acc.cardNumber : "4532 •••• •••• 8812";
        t.texto(cardNum, x + 10, y + 36, TEXT_PRIMARY, 0.78f, true);

        // Bottom Details: Cardholder & Expiry
        t.texto("TITULAR", x + 10, y + 55, TEXT_MUTED, 0.48f, false);
        t.texto(acc.ownerName.toUpperCase(), x + 10, y + 64, TEXT_PRIMARY, 0.62f, true);

        t.texto("VENCE", x + w - 46, y + 55, TEXT_MUTED, 0.48f, false);
        t.texto("12/28", x + w - 46, y + 64, TEXT_SECONDARY, 0.62f, true);
    }

    private void renderQuickActionHub(int x, int y, int w, BankAccount acc) {
        int btnW = (w - 18) / 4;
        int btnH = 42;

        String[] icons = {"💸", "📥", "🏧", acc.frozen ? "❄️" : "🔒"};
        String[] labels = {"Transferir", "Ingresar", "Retirar", acc.frozen ? "Activar" : "Bloquear"};

        for (int i = 0; i < 4; i++) {
            int bx = x + i * (btnW + 6);
            boolean hov = apertado(bx, y, btnW, btnH);

            t.arred(bx, y, btnW, btnH, 8, hov ? BG_CARD_HOVER : BG_CARD);
            t.contorno(bx, y, btnW, btnH, 8, BORDER_SUBTLE);

            t.meioDe(icons[i], bx, btnW, y + 8, TEXT_PRIMARY, 0.85f, true);
            t.meioDe(labels[i], bx, btnW, y + 26, hov ? TEXT_PRIMARY : TEXT_SECONDARY, 0.52f, false);

            final int idx = i;
            zona(bx, y, btnW, btnH, () -> {
                clique();
                switch (idx) {
                    case 0 -> showTransferSheet = true;
                    case 1 -> showDepositSheet = true;
                    case 2 -> showWithdrawSheet = true;
                    case 3 -> {
                        acc.frozen = !acc.frozen;
                        PeraPayNetworking.sendToServer(BankActionPacket.changePin(acc.pin));
                    }
                }
            });
        }
    }

    private String getCategoryEmoji(Transaction.Category cat) {
        if (cat == null) return "💸";
        return switch (cat) {
            case TRANSFER -> "🔁";
            case ATM_DEPOSIT -> "📥";
            case ATM_WITHDRAW -> "🏧";
            case MERCHANT_PURCHASE -> "🛍️";
            case TOURNAMENT_PRIZE -> "🏆";
            case TOURNAMENT_BET -> "🎲";
            case BUSINESS_EXPENSE -> "🏢";
            case STOCK_INVESTMENT -> "📈";
            case STOCK_DIVIDEND -> "💵";
            case LOAN_DISBURSEMENT -> "🏦";
            case LOAN_REPAYMENT -> "💳";
            case EVENT_TICKET -> "🎟️";
        };
    }

    // =========================================================================
    // 3. TAB 1: NEGOCIOS & CUENTAS CORPORATIVAS DE CLANES
    // =========================================================================

    private void renderBusinessTab(BankAccount acc, int contentY, int contentH) {
        List<BusinessAccount> bizList = BankManager.getClientBusinessAccounts();
        int cardH = 74;
        int spacing = 80;
        int totalH = 40 + Math.max(1, bizList.size()) * spacing + 16;

        area(0, contentY, W, contentH, bizScroll, false);
        float scroll = bizScroll.pos(Math.max(0, totalH - contentH));
        t.recortar(0, contentY, W, contentH);

        int curY = Math.round(contentY + 5 - scroll);
        int cx = 8;
        int cw = W - 16;

        // Header + New Business Button
        t.texto("CUENTAS DE EMPRESA Y CLAN", cx, curY + 4, TEXT_MUTED, 0.56f, true);

        int newBizW = 76;
        int newBizX = cx + cw - newBizW;
        boolean newHov = apertado(newBizX, curY, newBizW, 16);
        t.arred(newBizX, curY, newBizW, 16, 5, newHov ? 0xFF0066CC : ACCENT_BLUE);
        t.meioDe("+ Crear Empresa", newBizX, newBizW, curY + 4, TEXT_PRIMARY, 0.56f, true);
        zona(newBizX, curY, newBizW, 16, () -> {
            clique();
            showNewBizSheet = true;
        });

        curY += 20;

        if (bizList.isEmpty()) {
            t.arred(cx, curY, cw, 68, 8, BG_CARD);
            t.contorno(cx, curY, cw, 68, 8, BORDER_SUBTLE);
            t.meioDe("🏢 Crea tu primer Clan o Empresa", cx, cw, curY + 16, TEXT_PRIMARY, 0.70f, true);
            t.meioDe("Comparte fondos, cobra con Terminal POS y divide dividendos.", cx, cw, curY + 34, TEXT_MUTED, 0.54f, false);
        } else {
            for (BusinessAccount biz : bizList) {
                t.arred(cx, curY, cw, cardH, 8, BG_CARD);
                t.contorno(cx, curY, cw, cardH, 8, 0xFF353A48);

                // Corporate Name & Role Badge
                t.texto("🏢 " + biz.name, cx + 8, curY + 8, TEXT_PRIMARY, 0.78f, true);

                BusinessRole role = biz.getRole(acc.ownerUUID);
                String roleStr = role != null ? role.label : "Miembro";
                int roleW = Math.max(38, Math.round(t.largura(roleStr, 0.54f) + 8));
                int roleX = cx + cw - roleW - 8;
                t.arred(roleX, curY + 7, roleW, 12, 6, 0x33FFD60A);
                t.meioDe(roleStr, roleX, roleW, curY + 9, ACCENT_GOLD, 0.54f, true);

                t.texto("Balance: $" + biz.balance, cx + 8, curY + 22, ACCENT_GREEN, 0.80f, true);
                t.texto("ID: " + biz.id + " • Dueño: @" + biz.ownerName, cx + 8, curY + 36, TEXT_MUTED, 0.52f, false);

                // Corporate Quick Actions (+25 Aportar, -25 Retirar, Invitar)
                int btnW = (cw - 24) / 3;
                int by = curY + 50;

                // +Aportar 25
                boolean depHov = apertado(cx + 6, by, btnW, 18);
                t.arred(cx + 6, by, btnW, 18, 5, depHov ? 0xFF1B4E2D : 0xFF12341E);
                t.contorno(cx + 6, by, btnW, 18, 5, ACCENT_GREEN);
                t.meioDe("+Aportar $25", cx + 6, btnW, by + 5, ACCENT_GREEN, 0.56f, true);
                zona(cx + 6, by, btnW, 18, () -> {
                    clique();
                    PeraPayNetworking.sendToServer(BankActionPacket.depositBusiness(biz.id, 25));
                });

                // -Retirar 25
                boolean withHov = apertado(cx + 12 + btnW, by, btnW, 18);
                t.arred(cx + 12 + btnW, by, btnW, 18, 5, withHov ? 0xFF4A1F24 : 0xFF281417);
                t.contorno(cx + 12 + btnW, by, btnW, 18, 5, ACCENT_RED);
                t.meioDe("-Retirar $25", cx + 12 + btnW, btnW, by + 5, ACCENT_RED, 0.56f, true);
                zona(cx + 12 + btnW, by, btnW, 18, () -> {
                    clique();
                    PeraPayNetworking.sendToServer(BankActionPacket.withdrawBusiness(biz.id, 25));
                });

                // Invitar Socio
                boolean invHov = apertado(cx + 18 + btnW * 2, by, btnW, 18);
                t.arred(cx + 18 + btnW * 2, by, btnW, 18, 5, invHov ? 0xFF0066CC : ACCENT_BLUE);
                t.meioDe("👤 Invitar", cx + 18 + btnW * 2, btnW, by + 5, TEXT_PRIMARY, 0.56f, true);
                zona(cx + 18 + btnW * 2, by, btnW, 18, () -> {
                    clique();
                    selectedBizId = biz.id;
                    showInviteBizSheet = true;
                });

                curY += spacing;
            }
        }

        t.soltar();
    }

    // =========================================================================
    // 4. TAB 2: CRÉDITOS & PRÉSTAMOS BANCARIOS
    // =========================================================================

    private void renderLoansTab(BankAccount acc, int contentY, int contentH) {
        int totalH = 260;
        area(0, contentY, W, contentH, loanScroll, false);
        float scroll = loanScroll.pos(Math.max(0, totalH - contentH));
        t.recortar(0, contentY, W, contentH);

        int curY = Math.round(contentY + 5 - scroll);
        int cx = 8;
        int cw = W - 16;

        t.texto("LÍNEAS DE CRÉDITO & FINANCIAMIENTO", cx, curY + 4, TEXT_MUTED, 0.56f, true);
        curY += 16;

        Loan loan = LoanManager.getClientLoan();

        if (loan == null || !loan.active) {
            int maxLoan = LoanManager.get().getMaxLoanForTier(acc.tier);
            float rate = LoanManager.get().getInterestRateForTier(acc.tier);

            t.arred(cx, curY, cw, 148, 9, BG_CARD);
            t.contorno(cx, curY, cw, 148, 9, BORDER_SUBTLE);

            t.texto("Línea Pre-Aprobada PeraBank", cx + 10, curY + 10, TEXT_PRIMARY, 0.78f, true);
            String subRate = "Nivel " + acc.tier.name() + " • Tasa " + String.format(Locale.ROOT, "%.0f%%", rate * 100) + " APR";
            t.texto(subRate, cx + 10, curY + 23, ACCENT_GOLD, 0.58f, false);

            t.texto("Crédito Máximo: $" + maxLoan, cx + 10, curY + 42, ACCENT_GREEN, 0.90f, true);
            t.texto("Amortización diaria automática al amanecer.", cx + 10, curY + 56, TEXT_MUTED, 0.52f, false);

            // Quick Request Chips
            int[] chips = {50, 150, maxLoan};
            int chipW = (cw - 32) / 3;
            int chipY = curY + 74;

            for (int i = 0; i < chips.length; i++) {
                int req = Math.min(chips[i], maxLoan);
                int bx = cx + 10 + i * (chipW + 6);
                boolean hov = apertado(bx, chipY, chipW, 20);

                t.arred(bx, chipY, chipW, 20, 5, hov ? 0xFF0066CC : BG_SURFACE);
                t.contorno(bx, chipY, chipW, 20, 5, ACCENT_BLUE);
                t.meioDe("$" + req, bx, chipW, chipY + 6, TEXT_PRIMARY, 0.65f, true);

                zona(bx, chipY, chipW, 20, () -> {
                    clique();
                    PeraPayNetworking.sendToServer(BankActionPacket.requestLoan(req));
                });
            }

            // Big Action Button
            int btnY = curY + 110;
            boolean bHov = apertado(cx + 10, btnY, cw - 20, 26);
            t.arred(cx + 10, btnY, cw - 20, 26, 7, bHov ? 0xFF3CE065 : ACCENT_GREEN);
            t.meioDe("🏦 Solicitar Crédito Máximo ($" + maxLoan + ")", cx + 10, cw - 20, btnY + 8, 0xFF06160B, 0.70f, true);
            zona(cx + 10, btnY, cw - 20, 26, () -> {
                clique();
                PeraPayNetworking.sendToServer(BankActionPacket.requestLoan(maxLoan));
            });
        } else {
            // Active Loan Dashboard
            t.arred(cx, curY, cw, 138, 9, 0xFF1E1416);
            t.contorno(cx, curY, cw, 138, 9, ACCENT_RED);

            t.texto("🔴 PRÉSTAMO ACTIVO #" + loan.id, cx + 10, curY + 10, ACCENT_RED, 0.78f, true);
            t.texto("Deuda Restante: $" + loan.remaining + " / $" + loan.totalDue, cx + 10, curY + 28, TEXT_PRIMARY, 0.88f, true);
            t.texto("Cuota Diaria Automática: $" + loan.dailyInstallment, cx + 10, curY + 46, ACCENT_GOLD, 0.65f, false);
            t.texto("Se cobra directamente de tu saldo cada día.", cx + 10, curY + 60, TEXT_MUTED, 0.52f, false);

            int btnW = (cw - 28) / 2;
            int by = curY + 92;

            // Pagar Cuota
            boolean p1Hov = apertado(cx + 10, by, btnW, 24);
            t.arred(cx + 10, by, btnW, 24, 6, p1Hov ? 0xFF0066CC : ACCENT_BLUE);
            t.meioDe("Pagar Cuota ($" + loan.dailyInstallment + ")", cx + 10, btnW, by + 7, TEXT_PRIMARY, 0.60f, true);
            zona(cx + 10, by, btnW, 24, () -> {
                clique();
                PeraPayNetworking.sendToServer(BankActionPacket.repayLoan(loan.dailyInstallment));
            });

            // Liquidar Todo
            boolean p2Hov = apertado(cx + 18 + btnW, by, btnW, 24);
            t.arred(cx + 18 + btnW, by, btnW, 24, 6, p2Hov ? 0xFF3CE065 : ACCENT_GREEN);
            t.meioDe("⚡ Liquidar Todo", cx + 18 + btnW, btnW, by + 7, 0xFF06160B, 0.60f, true);
            zona(cx + 18 + btnW, by, btnW, 24, () -> {
                clique();
                PeraPayNetworking.sendToServer(BankActionPacket.repayLoan(loan.remaining));
            });
        }

        t.soltar();
    }

    // =========================================================================
    // 5. TAB 3: BILLETERA & PASES DIGITALES
    // =========================================================================

    private void renderPassesTab(BankAccount acc, int contentY, int contentH) {
        List<DigitalTicket> myTickets = TicketManager.getClientTickets();
        List<TicketManager.EventTemplate> catalog = TicketManager.get().getCatalog();

        int totalH = 40 + (catalog.size() * 32) + 20 + Math.max(1, myTickets.size()) * 54 + 20;
        area(0, contentY, W, contentH, passScroll, false);
        float scroll = passScroll.pos(Math.max(0, totalH - contentH));
        t.recortar(0, contentY, W, contentH);

        int curY = Math.round(contentY + 5 - scroll);
        int cx = 8;
        int cw = W - 16;

        t.texto("EVENTOS & ENTRADAS DISPONIBLES", cx, curY + 4, TEXT_MUTED, 0.56f, true);
        curY += 16;

        for (TicketManager.EventTemplate tmpl : catalog) {
            t.arred(cx, curY, cw, 28, 6, BG_CARD);
            t.contorno(cx, curY, cw, 28, 6, BORDER_SUBTLE);

            t.texto("🎟️ " + tmpl.title, cx + 6, curY + 5, TEXT_PRIMARY, 0.68f, true);
            t.texto(tmpl.venue, cx + 6, curY + 16, TEXT_MUTED, 0.50f, false);

            int btnW = 46;
            int bx = cx + cw - btnW - 6;
            boolean hov = apertado(bx, curY + 6, btnW, 16);
            t.arred(bx, curY + 6, btnW, 16, 5, hov ? 0xFF3CE065 : ACCENT_GREEN);
            t.meioDe("$" + tmpl.price, bx, btnW, curY + 9, 0xFF06160B, 0.60f, true);

            zona(bx, curY + 6, btnW, 16, () -> {
                clique();
                PeraPayNetworking.sendToServer(BankActionPacket.buyTicket(tmpl.key));
            });

            curY += 32;
        }

        curY += 10;
        t.texto("MIS PASES GUARDADOS (" + myTickets.size() + ")", cx, curY + 4, TEXT_MUTED, 0.56f, true);
        curY += 16;

        if (myTickets.isEmpty()) {
            t.arred(cx, curY, cw, 40, 8, BG_CARD);
            t.contorno(cx, curY, cw, 40, 8, BORDER_SUBTLE);
            t.meioDe("No tienes boletos guardados en PeraWallet.", cx, cw, curY + 14, TEXT_MUTED, 0.58f, false);
        } else {
            for (DigitalTicket tk : myTickets) {
                t.arred(cx, curY, cw, 48, 8, BG_SURFACE);
                t.contorno(cx, curY, cw, 48, 8, tk.accentColor);

                t.texto("🎟️ " + tk.title, cx + 8, curY + 6, TEXT_PRIMARY, 0.72f, true);
                t.texto(tk.venue + " • Asiento " + tk.seat, cx + 8, curY + 19, TEXT_SECONDARY, 0.54f, false);
                t.texto("ID: " + tk.ticketId, cx + 8, curY + 31, TEXT_MUTED, 0.48f, false);

                String status = tk.valid ? "🟢 ACTIVO" : "⚪ USADO";
                int col = tk.valid ? ACCENT_GREEN : TEXT_MUTED;
                float sw = t.largura(status, 0.56f);
                t.texto(status, cx + cw - sw - 8, curY + 6, col, 0.56f, true);

                t.texto("QR •)))", cx + cw - 36, curY + 28, tk.accentColor, 0.58f, false);

                curY += 54;
            }
        }

        t.soltar();
    }

    // =========================================================================
    // 6. BOTTOM CUPERTINO NAVIGATION BAR
    // =========================================================================

    private void renderBottomTabBar() {
        int barY = Y0 + H - 24;
        t.ret(0, barY, W, 24, 0xF2121216);
        t.linhaH(0, barY, W, DIVIDER);

        Tab[] tabs = Tab.values();
        float tabW = (float) W / tabs.length;

        tabThumbMola.alvo(currentTab.ordinal() * tabW);
        float thumbX = tabThumbMola.get();
        t.arred(Math.round(thumbX + 4), barY + 3, Math.round(tabW - 8), 18, 9, 0x280A84FF);
        t.contorno(Math.round(thumbX + 4), barY + 3, Math.round(tabW - 8), 18, 9, 0x660A84FF);

        for (int i = 0; i < tabs.length; i++) {
            Tab tb = tabs[i];
            float tx = i * tabW;
            boolean sel = (currentTab == tb);
            int color = sel ? ACCENT_BLUE : TEXT_MUTED;

            String label = tb.icon + " " + tb.title;
            t.meioDe(label, Math.round(tx), Math.round(tabW), barY + 8, color, 0.58f, sel);

            final Tab targetTab = tb;
            zona(Math.round(tx), barY, Math.round(tabW), 24, () -> {
                if (currentTab != targetTab) {
                    clique();
                    currentTab = targetTab;
                }
            });
        }
    }

    // =========================================================================
    // 7. MODAL BOTTOM SHEETS
    // =========================================================================

    private void renderTransferSheet() {
        t.ret(0, Y0, W, H, 0xBB000000);
        zona(0, Y0, W, H, () -> showTransferSheet = false);

        int sheetH = 176;
        int sheetY = Y0 + H - sheetH;
        t.arred(0, sheetY, W, sheetH, 12, BG_SURFACE);
        t.contorno(0, sheetY, W, sheetH, 12, BORDER_HIGHLIGHT);

        t.arred(W / 2 - 14, sheetY + 4, 28, 3, 2, DIVIDER);
        t.texto("TRANSFERENCIA BANCARIA", 12, sheetY + 12, ACCENT_BLUE, 0.76f, true);

        t.texto("Destinatario (@usuario):", 12, sheetY + 26, TEXT_MUTED, 0.58f, false);
        transferRecipient.desenhar(t, 12, sheetY + 36, W - 24, 20, "Ej. Alex...", TEXT_PRIMARY, 0);
        zona(12, sheetY + 36, W - 24, 20, () -> transferRecipient.tocar(t, mx));

        t.texto("Monto ($):", 12, sheetY + 60, TEXT_MUTED, 0.58f, false);
        transferAmount.desenhar(t, 12, sheetY + 70, W - 24, 20, "Ej. 50", TEXT_PRIMARY, 0);
        zona(12, sheetY + 70, W - 24, 20, () -> transferAmount.tocar(t, mx));

        t.texto("Concepto / Motivo:", 12, sheetY + 94, TEXT_MUTED, 0.58f, false);
        transferConcept.desenhar(t, 12, sheetY + 104, W - 24, 20, "Ej. Pago...", TEXT_PRIMARY, 0);
        zona(12, sheetY + 104, W - 24, 20, () -> transferConcept.tocar(t, mx));

        int btnY = sheetY + 136;
        boolean hov = apertado(12, btnY, W - 24, 24);
        t.arred(12, btnY, W - 24, 24, 7, hov ? 0xFF0066CC : ACCENT_BLUE);
        t.meioDe("Confirmar Transferencia", 12, W - 24, btnY + 7, TEXT_PRIMARY, 0.72f, true);

        zona(12, btnY, W - 24, 24, () -> {
            String to = transferRecipient.texto().trim().replace("@", "");
            String amtStr = transferAmount.texto().trim();
            String note = transferConcept.texto().trim();

            if (!to.isEmpty() && !amtStr.isEmpty()) {
                try {
                    int amt = Integer.parseInt(amtStr);
                    if (amt > 0) {
                        clique();
                        PeraPayNetworking.sendToServer(BankActionPacket.transfer(to, amt, note));
                        showTransferSheet = false;
                        transferRecipient.texto("");
                        transferAmount.texto("");
                        transferConcept.texto("");
                    }
                } catch (NumberFormatException ignored) {}
            }
        });
    }

    private void renderDepositSheet() {
        t.ret(0, Y0, W, H, 0xBB000000);
        zona(0, Y0, W, H, () -> showDepositSheet = false);

        int sheetH = 148;
        int sheetY = Y0 + H - sheetH;
        t.arred(0, sheetY, W, sheetH, 12, BG_SURFACE);
        t.contorno(0, sheetY, W, sheetH, 12, ACCENT_GREEN);

        t.arred(W / 2 - 14, sheetY + 4, 28, 3, 2, DIVIDER);
        t.texto("DEPOSITAR ESMERALDAS", 12, sheetY + 12, ACCENT_GREEN, 0.76f, true);

        int emeraldsInHand = countPlayerEmeralds();
        t.texto("Esmeraldas en tu inventario: " + emeraldsInHand + " 🟩", 12, sheetY + 28, TEXT_MUTED, 0.58f, false);

        // Quick Preset Chips (+16, +32, +64, Todo)
        int[] presets = {16, 32, 64, emeraldsInHand};
        String[] labels = {"16 🟩", "32 🟩", "64 🟩", "Todo"};
        int chipW = (W - 48) / 4;
        int chipY = sheetY + 44;

        for (int i = 0; i < 4; i++) {
            int cx = 12 + i * (chipW + 8);
            boolean hov = apertado(cx, chipY, chipW, 20);
            t.arred(cx, chipY, chipW, 20, 6, hov ? 0xFF2C2C34 : BG_CARD);
            t.contorno(cx, chipY, chipW, 20, 6, BORDER_SUBTLE);
            t.meioDe(labels[i], cx, chipW, chipY + 6, TEXT_PRIMARY, 0.60f, true);

            final int amt = presets[i];
            zona(cx, chipY, chipW, 20, () -> {
                clique();
                depositAmount.texto(String.valueOf(amt));
            });
        }

        t.texto("Monto a depositar:", 12, sheetY + 72, TEXT_MUTED, 0.58f, false);
        depositAmount.desenhar(t, 12, sheetY + 82, W - 24, 20, "16", TEXT_PRIMARY, 0);
        zona(12, sheetY + 82, W - 24, 20, () -> depositAmount.tocar(t, mx));

        int btnY = sheetY + 112;
        boolean hov = apertado(12, btnY, W - 24, 24);
        t.arred(12, btnY, W - 24, 24, 7, hov ? 0xFF3CE065 : ACCENT_GREEN);
        t.meioDe("Confirmar Depósito al Banco", 12, W - 24, btnY + 7, 0xFF06160B, 0.72f, true);

        zona(12, btnY, W - 24, 24, () -> {
            try {
                int amt = Integer.parseInt(depositAmount.texto().trim());
                if (amt > 0) {
                    clique();
                    PeraPayNetworking.sendToServer(BankActionPacket.deposit(amt));
                    showDepositSheet = false;
                }
            } catch (NumberFormatException ignored) {}
        });
    }

    private void renderWithdrawSheet(BankAccount acc) {
        t.ret(0, Y0, W, H, 0xBB000000);
        zona(0, Y0, W, H, () -> showWithdrawSheet = false);

        int sheetH = 148;
        int sheetY = Y0 + H - sheetH;
        t.arred(0, sheetY, W, sheetH, 12, BG_SURFACE);
        t.contorno(0, sheetY, W, sheetH, 12, ACCENT_GOLD);

        t.arred(W / 2 - 14, sheetY + 4, 28, 3, 2, DIVIDER);
        t.texto("RETIRAR EFECTIVO (CAJERO)", 12, sheetY + 12, ACCENT_GOLD, 0.76f, true);

        t.texto("Saldo disponible en cuenta: $" + acc.balance, 12, sheetY + 28, TEXT_MUTED, 0.58f, false);

        // Quick Preset Chips (16, 32, 64, Todo)
        int maxWithdraw = (int) Math.min(acc.balance, 640);
        int[] presets = {16, 32, 64, maxWithdraw};
        String[] labels = {"$16", "$32", "$64", "Todo"};
        int chipW = (W - 48) / 4;
        int chipY = sheetY + 44;

        for (int i = 0; i < 4; i++) {
            int cx = 12 + i * (chipW + 8);
            boolean hov = apertado(cx, chipY, chipW, 20);
            t.arred(cx, chipY, chipW, 20, 6, hov ? 0xFF2C2C34 : BG_CARD);
            t.contorno(cx, chipY, chipW, 20, 6, BORDER_SUBTLE);
            t.meioDe(labels[i], cx, chipW, chipY + 6, TEXT_PRIMARY, 0.60f, true);

            final int amt = presets[i];
            zona(cx, chipY, chipW, 20, () -> {
                clique();
                withdrawAmount.texto(String.valueOf(amt));
            });
        }

        t.texto("Monto en esmeraldas a retirar:", 12, sheetY + 72, TEXT_MUTED, 0.58f, false);
        withdrawAmount.desenhar(t, 12, sheetY + 82, W - 24, 20, "16", TEXT_PRIMARY, 0);
        zona(12, sheetY + 82, W - 24, 20, () -> withdrawAmount.tocar(t, mx));

        int btnY = sheetY + 112;
        boolean hov = apertado(12, btnY, W - 24, 24);
        t.arred(12, btnY, W - 24, 24, 7, hov ? 0xFFFFE033 : ACCENT_GOLD);
        t.meioDe("Retirar Esmeraldas al Inventario", 12, W - 24, btnY + 7, 0xFF1C1404, 0.72f, true);

        zona(12, btnY, W - 24, 24, () -> {
            try {
                int amt = Integer.parseInt(withdrawAmount.texto().trim());
                if (amt > 0) {
                    clique();
                    PeraPayNetworking.sendToServer(BankActionPacket.withdraw(amt));
                    showWithdrawSheet = false;
                }
            } catch (NumberFormatException ignored) {}
        });
    }

    private void renderNewBizSheet() {
        t.ret(0, Y0, W, H, 0xBB000000);
        zona(0, Y0, W, H, () -> showNewBizSheet = false);

        int sheetH = 120;
        int sheetY = Y0 + H - sheetH;
        t.arred(0, sheetY, W, sheetH, 12, BG_SURFACE);
        t.contorno(0, sheetY, W, sheetH, 12, BORDER_SUBTLE);

        t.arred(W / 2 - 14, sheetY + 4, 28, 3, 2, DIVIDER);
        t.texto("CREAR CUENTA DE EMPRESA O CLAN", 12, sheetY + 12, ACCENT_GOLD, 0.75f, true);

        t.texto("Nombre de la Organización:", 12, sheetY + 28, TEXT_MUTED, 0.58f, false);
        newBizName.desenhar(t, 12, sheetY + 40, W - 24, 22, "Ej. Corporación Minera...", TEXT_PRIMARY, 0);
        zona(12, sheetY + 40, W - 24, 22, () -> newBizName.tocar(t, mx));

        int btnY = sheetY + 78;
        boolean hov = apertado(12, btnY, W - 24, 24);
        t.arred(12, btnY, W - 24, 24, 7, hov ? 0xFF3CE065 : ACCENT_GREEN);
        t.meioDe("Registrar Empresa", 12, W - 24, btnY + 7, 0xFF06160B, 0.72f, true);

        zona(12, btnY, W - 24, 24, () -> {
            String name = newBizName.texto().trim();
            if (!name.isEmpty()) {
                clique();
                PeraPayNetworking.sendToServer(BankActionPacket.createBusiness(name));
                showNewBizSheet = false;
                newBizName.texto("");
            }
        });
    }

    private void renderInviteBizSheet() {
        t.ret(0, Y0, W, H, 0xBB000000);
        zona(0, Y0, W, H, () -> showInviteBizSheet = false);

        int sheetH = 120;
        int sheetY = Y0 + H - sheetH;
        t.arred(0, sheetY, W, sheetH, 12, BG_SURFACE);
        t.contorno(0, sheetY, W, sheetH, 12, BORDER_SUBTLE);

        t.arred(W / 2 - 14, sheetY + 4, 28, 3, 2, DIVIDER);
        t.texto("AGREGAR SOCIO / MIEMBRO", 12, sheetY + 12, ACCENT_BLUE, 0.75f, true);

        t.texto("Usuario a invitar (@nombre):", 12, sheetY + 28, TEXT_MUTED, 0.58f, false);
        inviteUsername.desenhar(t, 12, sheetY + 40, W - 24, 22, "Ej. Steve...", TEXT_PRIMARY, 0);
        zona(12, sheetY + 40, W - 24, 22, () -> inviteUsername.tocar(t, mx));

        int btnY = sheetY + 78;
        boolean hov = apertado(12, btnY, W - 24, 24);
        t.arred(12, btnY, W - 24, 24, 7, hov ? 0xFF0066CC : ACCENT_BLUE);
        t.meioDe("Agregar como Administrador", 12, W - 24, btnY + 7, TEXT_PRIMARY, 0.72f, true);

        zona(12, btnY, W - 24, 24, () -> {
            String u = inviteUsername.texto().trim().replace("@", "");
            if (!u.isEmpty() && !selectedBizId.isEmpty()) {
                clique();
                PeraPayNetworking.sendToServer(BankActionPacket.inviteBusiness(selectedBizId, u, BusinessRole.ADMIN));
                showInviteBizSheet = false;
                inviteUsername.texto("");
            }
        });
    }

    private int countPlayerEmeralds() {
        Minecraft mc = Minecraft.getInstance();
        Player p = mc.player;
        if (p == null) return 0;
        int count = 0;
        for (ItemStack stack : p.getInventory().items) {
            if (stack.is(Items.EMERALD)) {
                count += stack.getCount();
            } else if (stack.is(Items.EMERALD_BLOCK)) {
                count += stack.getCount() * 9;
            }
        }
        return count;
    }
}
