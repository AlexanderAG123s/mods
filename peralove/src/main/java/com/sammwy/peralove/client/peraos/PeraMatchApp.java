package com.sammwy.peralove.client.peraos;

import com.mojang.blaze3d.systems.RenderSystem;
import com.sammwy.peralove.ai.LlmConfig;
import com.sammwy.peralove.ai.LlmProvider;
import com.sammwy.peralove.client.PeraLoveClientCache;
import com.sammwy.peralove.network.LlmChatPacket;
import com.sammwy.peralove.network.MatchActionPacket;
import com.sammwy.peralove.network.PeraLoveNetworking;
import com.sammwy.peralove.relationship.NpcProfile;
import com.sammwy.peralove.relationship.RelationshipTier;
import com.sammwy.peralove.social.PlayerSocialStats;
import com.sammwy.peralove.social.StatType;
import dev.cinebloco.client.peraos.AppComum;
import dev.cinebloco.client.peraos.Campo;
import dev.cinebloco.client.peraos.Mola;
import dev.cinebloco.client.peraos.Rolagem;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class PeraMatchApp extends AppComum {

    private static final ResourceLocation ICON = new ResourceLocation("peralove", "textures/peraos/app/match.png");

    // Apple iOS / Tinder Modern Palette
    private static final int BG_COLOR = 0xFF0D0F14;
    private static final int CARD_BG = 0xFF181B22;
    private static final int CARD_BORDER = 0xFF282D3A;
    private static final int ACCENT_FLAME = 0xFFFF385C;
    private static final int ACCENT_GREEN = 0xFF30D158;
    private static final int ACCENT_BLUE = 0xFF0A84FF;
    private static final int ACCENT_GOLD = 0xFFFFD60A;
    private static final int TEXT_WHITE = 0xFFFFFFFF;
    private static final int TEXT_MUTED = 0xFF8E8E93;
    private static final int DIVIDER = 0xFF222632;

    // Feature toggle: display "Próximamente" screen while under maintenance/development
    private static final boolean COMING_SOON = true;

    // Navigation Tabs: 0 = Swipe Deck, 1 = Matches & Chat, 2 = Social Stats, 3 = AI
    // Settings
    private int activeTab = 0;

    // Swipe Card Spring Animation & State
    private final Mola cardOffsetX = new Mola(0f, 260f, 20f);
    private final Mola cardOffsetY = new Mola(0f, 260f, 20f);
    private boolean isDraggingCard = false;
    private float dragStartX = 0;
    private String lastTopCardId = null;

    // Social Stats Scroll
    private final Rolagem statsScroll = new Rolagem();

    // Active Chat with NPC
    private String activeChatNpcId = null;
    private final Campo chatInput = new Campo(200);
    private final Rolagem chatScroll = new Rolagem();
    private final List<ChatMessageEntry> currentChatHistory = new ArrayList<>();

    // AI Settings Fields
    private final Campo apiKeyInput = new Campo(120);

    private static class ChatMessageEntry {
        final boolean isPlayer;
        final String text;
        final int delta;

        ChatMessageEntry(boolean isPlayer, String text, int delta) {
            this.isPlayer = isPlayer;
            this.text = text;
            this.delta = delta;
        }
    }

    public PeraMatchApp() {
        // Register client listener for incoming AI replies
        LlmChatPacket.CLIENT_LISTENERS.add(pkt -> {
            if (activeChatNpcId != null && activeChatNpcId.equals(pkt.getNpcId())) {
                currentChatHistory.add(new ChatMessageEntry(false, pkt.getMessage(), pkt.getAffectionDelta()));
            }
        });
    }

    @Override
    public String id() {
        return "peramatch";
    }

    @Override
    public String nome() {
        return "PeraMatch";
    }

    @Override
    public ResourceLocation icone() {
        return ICON;
    }

    @Override
    public int fundo() {
        return BG_COLOR;
    }

    @Override
    public boolean barraEscura() {
        return false;
    }

    @Override
    public void abriu() {
        super.abriu();
        if (COMING_SOON) return;
        PeraLoveNetworking.sendToServer(MatchActionPacket.requestSync());
        cardOffsetX.ir(0f);
        cardOffsetY.ir(0f);
        this.apiKeyInput.texto(LlmConfig.get().apiKey);
    }

    @Override
    public boolean voltar() {
        if (COMING_SOON) {
            return super.voltar();
        }
        if (activeChatNpcId != null) {
            activeChatNpcId = null;
            return true;
        }
        if (activeTab != 0) {
            activeTab = 0;
            return true;
        }
        return super.voltar();
    }

    @Override
    public boolean digitando() {
        if (COMING_SOON) return false;
        return chatInput.foco() || apiKeyInput.foco();
    }

    @Override
    public boolean tecla(int keyCode, int scanCode, int modifiers) {
        if (COMING_SOON) return super.tecla(keyCode, scanCode, modifiers);
        if (activeChatNpcId != null) {
            if (keyCode == 257) { // Enter key
                doSendAiChat();
                return true;
            }
            if (chatInput.foco())
                return chatInput.tecla(keyCode, scanCode);
        } else if (activeTab == 3) {
            if (apiKeyInput.foco())
                return apiKeyInput.tecla(keyCode, scanCode);
        }
        return super.tecla(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean caractere(char c, int mods) {
        if (COMING_SOON) return super.caractere(c, mods);
        if (activeChatNpcId != null) {
            if (chatInput.foco())
                return chatInput.caractere(c);
        } else if (activeTab == 3) {
            if (apiKeyInput.foco())
                return apiKeyInput.caractere(c);
        }
        return super.caractere(c, mods);
    }

    @Override
    protected void quadro(float partialTick) {
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);

        if (COMING_SOON) {
            renderComingSoon();
            return;
        }

        // Header Navigation Bar (Height 28)
        drawTopTabBar();

        int contentY = Y0 + 28;
        int contentH = H - 28;

        if (activeChatNpcId != null) {
            renderActiveChat(contentY, contentH);
        } else {
            switch (activeTab) {
                case 0 -> renderSwipeDeck(contentY, contentH);
                case 1 -> renderMatchesList(contentY, contentH);
                case 2 -> renderSocialStats(contentY, contentH);
                case 3 -> renderAiSettings(contentY, contentH);
            }
        }
    }

    private void renderComingSoon() {
        // Minimalist Apple Header
        t.ret(0, Y0, W, 28, 0xEE12141C);
        t.linhaH(0, Y0 + 27, W, DIVIDER);
        t.meioDe("🔥 PeraMatch", 0, W, Y0 + 9, TEXT_WHITE, 0.90f, true);

        int contentY = Y0 + 28;
        int contentH = H - 28;

        // Centered Cupertino Card
        int cardW = W - 24;
        int cardH = Math.min(180, contentH - 24);
        int cardX = 12;
        int cardY = contentY + (contentH - cardH) / 2;

        t.arred(cardX, cardY, cardW, cardH, 12, CARD_BG);
        t.contorno(cardX, cardY, cardW, cardH, 12, CARD_BORDER);

        // Flame icon circle
        int circleSize = 40;
        int circleX = (W - circleSize) / 2;
        int circleY = cardY + 18;
        t.arred(circleX, circleY, circleSize, circleSize, circleSize / 2, 0x28FF385C);
        t.contorno(circleX, circleY, circleSize, circleSize, circleSize / 2, 0x66FF385C);
        t.meioDe("🔥", circleX, circleSize, circleY + 10, ACCENT_FLAME, 1.8f, true);

        // Title
        t.meioDe("PeraMatch", 0, W, circleY + circleSize + 10, TEXT_WHITE, 1.05f, true);

        // "PRÓXIMAMENTE" Pill Badge
        int badgeW = 92;
        int badgeX = (W - badgeW) / 2;
        int badgeY = circleY + circleSize + 26;
        t.arred(badgeX, badgeY, badgeW, 16, 8, 0x33FF385C);
        t.contorno(badgeX, badgeY, badgeW, 16, 8, ACCENT_FLAME);
        t.meioDe("PRÓXIMAMENTE", badgeX, badgeW, badgeY + 4, ACCENT_FLAME, 0.68f, true);

        // Subtitle / Description
        String desc = "Estamos mejorando el sistema de citas, perfiles e IA para traerte una mejor experiencia muy pronto.";
        List<String> lines = t.quebrar(desc, (float) (cardW - 24), 0.72f, 4);
        int textY = badgeY + 26;
        for (String line : lines) {
            t.meioDe(line, cardX + 12, cardW - 24, textY, TEXT_MUTED, 0.72f, false);
            textY += 10;
        }
    }

    private void drawTopTabBar() {
        t.ret(0, Y0, W, 28, 0xEE12141C);
        t.linhaH(0, Y0 + 27, W, DIVIDER);

        if (activeChatNpcId != null) {
            NpcProfile npc = PeraLoveClientCache.getProfile(activeChatNpcId);
            t.texto("‹", 6, Y0 + 5, ACCENT_FLAME, 1.3f, true);
            zona(2, Y0 + 2, 16, 24, () -> {
                clique();
                activeChatNpcId = null;
            });

            if (npc != null) {
                drawNpcAvatarFace(npc, 24, Y0 + 4, 20);
                t.texto(npc.name, 48, Y0 + 6, TEXT_WHITE, 0.95f, true);
                String sub = npc.getTier().label;
                if (npc.dereType != null && npc.dereType != com.sammwy.peralove.relationship.DereType.NONE) {
                    sub += " • " + npc.dereType.badge;
                }
                t.texto(sub, 48, Y0 + 17, npc.getTier().color, 0.65f, false);
            } else {
                t.texto("Chat", 26, Y0 + 6, TEXT_WHITE, 0.95f, true);
            }
            return;
        }

        // 4 Segmented Tabs (Apple style)
        float tabW = W / 4.0f;
        String[] titles = { "🔥 Citas", "💬 Matches", "🌟 Stats", "⚙️ IA" };
        int[] colors = { ACCENT_FLAME, ACCENT_BLUE, 0xFFFF9F0A, ACCENT_GOLD };

        for (int i = 0; i < 4; i++) {
            float x = i * tabW;
            boolean sel = (activeTab == i);
            int col = sel ? colors[i] : TEXT_MUTED;
            t.meioDe(titles[i], x, tabW, Y0 + 9, col, 0.70f, sel);

            if (sel) {
                t.arred(Math.round(x + tabW * 0.15f), Y0 + 24, Math.round(tabW * 0.7f), 3, 2, colors[i]);
            }

            int finalI = i;
            zona(Math.round(x), Y0 + 2, Math.round(tabW), 24, () -> {
                if (activeTab != finalI) {
                    clique();
                    activeTab = finalI;
                }
            });
        }
    }

    // =========================================================================
    // 1. SWIPE DECK (TINDER CARDS)
    // =========================================================================

    private void renderSwipeDeck(int y, int h) {
        List<NpcProfile> deck = PeraLoveClientCache.getDeck();

        if (deck.isEmpty()) {
            t.meioDe("🔥", 0, W, y + h / 2.0f - 32, ACCENT_FLAME, 2.2f, true);
            t.meioDe("¡No hay más perfiles cerca!", 0, W, y + h / 2.0f - 4, TEXT_WHITE, 0.95f, true);
            t.meioDe("Explora aldeas o vuelve a revisar anteriores", 0, W, y + h / 2.0f + 10, TEXT_MUTED, 0.70f, false);

            int btnW = 120;
            int btnX = (W - btnW) / 2;
            int btnY = Math.round(y + h / 2.0f + 26);
            t.arred(btnX, btnY, btnW, 22, 11, 0xFF242A36);
            t.contorno(btnX, btnY, btnW, 22, 11, ACCENT_FLAME);
            t.meioDe("🔄 Volver a explorar", btnX, btnW, btnY + 6, TEXT_WHITE, 0.75f, true);
            zona(btnX, btnY, btnW, 22, () -> {
                clique();
                PeraLoveClientCache.resetPassed();
                cardOffsetX.segurar(0f);
                cardOffsetY.segurar(0f);
                lastTopCardId = null;
            });
            return;
        }

        NpcProfile top = deck.get(0);
        if (lastTopCardId == null || !lastTopCardId.equals(top.id)) {
            cardOffsetX.segurar(0f);
            cardOffsetY.segurar(0f);
            lastTopCardId = top.id;
        }

        int cardW = W - 16;
        int cardH = h - 48; // Leave 48px for bottom action buttons
        int cardX = 8 + Math.round(cardOffsetX.get());
        int cardY = y + 6 + Math.round(cardOffsetY.get());

        // Card Container
        t.arred(cardX, cardY, cardW, cardH, 10, CARD_BG);
        t.contorno(cardX, cardY, cardW, cardH, 10, CARD_BORDER);

        // Avatar / Portrait Banner (Minecraft Skin Bust Rendering)
        int photoH = Math.round(cardH * 0.52f);
        drawNpcPortrait(top, cardX + 4, cardY + 4, cardW - 8, photoH);

        // Dere Badge in Top Right
        if (top.dereType != null && top.dereType != com.sammwy.peralove.relationship.DereType.NONE) {
            float badgeW = t.largura(top.dereType.badge, 0.65f) + 10;
            int bX = cardX + cardW - Math.round(badgeW) - 8;
            t.arred(bX, cardY + 8, Math.round(badgeW), 14, 5, top.dereType.color);
            t.texto(top.dereType.badge, bX + 5, cardY + 11, 0xFFFFFFFF, 0.65f, true);
        }

        // Status badge: Location
        t.arred(cardX + 8, cardY + photoH - 18, cardW - 16, 14, 5, 0xAA000000);
        t.texto("📍 " + top.locationName, cardX + 12, cardY + photoH - 15, 0xFFFFFFFF, 0.65f, false);

        // Profile Details Area
        int infoY = cardY + photoH + 8;
        t.texto(top.getFullName() + ", " + top.age, cardX + 8, infoY, TEXT_WHITE, 0.95f, true);
        String sub = top.archetype.label + " • " + top.trait.label;
        if (top.dereType != null && top.dereType != com.sammwy.peralove.relationship.DereType.NONE) {
            sub += " • " + top.dereType.badge;
        }
        t.texto(sub, cardX + 8, infoY + 11, ACCENT_GOLD, 0.70f, false);

        // Tags
        int tagX = cardX + 8;
        int tagY = infoY + 22;
        for (String tag : top.tags) {
            float tw = t.largura(tag, 0.65f) + 8;
            if (tagX + tw < cardX + cardW - 8) {
                t.arred(tagX, tagY, Math.round(tw), 12, 4, 0xFF252A36);
                t.texto(tag, tagX + 4, tagY + 2, 0xFF64D2FF, 0.65f, false);
                tagX += Math.round(tw) + 4;
            }
        }

        // Bio snippet
        int bioY = tagY + 16;
        List<String> bioLines = t.quebrar(top.bio, (float) (cardW - 16), 0.70f, 3);
        for (String line : bioLines) {
            t.texto(line, cardX + 8, bioY, TEXT_MUTED, 0.70f, false);
            bioY += 9;
        }

        // Swipe stamp badge preview when dragging
        float offX = cardOffsetX.get();
        if (offX > 25) {
            // LIKE stamp
            t.arred(cardX + 10, cardY + 14, 50, 20, 6, 0xCC30D158);
            t.contorno(cardX + 10, cardY + 14, 50, 20, 6, 0xFF30D158);
            t.meioDe("LIKE 💚", cardX + 10, 50, cardY + 19, 0xFFFFFFFF, 0.85f, true);
        } else if (offX < -25) {
            // NOPE stamp
            t.arred(cardX + cardW - 60, cardY + 14, 50, 20, 6, 0xCCFF453A);
            t.contorno(cardX + cardW - 60, cardY + 14, 50, 20, 6, 0xFFFF453A);
            t.meioDe("NOPE ❌", cardX + cardW - 60, 50, cardY + 19, 0xFFFFFFFF, 0.85f, true);
        }

        // Bottom Tinder Control Buttons
        int btnBarY = y + h - 38;

        // [ ❌ Nope ] Button
        int nopeX = W / 2 - 48;
        t.arred(nopeX, btnBarY, 26, 26, 13, 0xFF2A1418);
        t.contorno(nopeX, btnBarY, 26, 26, 13, 0xFFFF453A);
        t.meioDe("✕", nopeX, 26, btnBarY + 7, 0xFFFF453A, 1.1f, true);
        zona(nopeX, btnBarY, 26, 26, () -> {
            clique();
            PeraLoveClientCache.markPassedLocally(top.id);
            PeraLoveNetworking.sendToServer(MatchActionPacket.swipeLeft(top.id));
            cardOffsetX.segurar(0f);
            cardOffsetY.segurar(0f);
            lastTopCardId = null;
        });

        // [ ⭐ SuperLike ] Button
        int superX = W / 2 - 12;
        t.arred(superX, btnBarY + 2, 22, 22, 11, 0xFF14243A);
        t.contorno(superX, btnBarY + 2, 22, 22, 11, ACCENT_BLUE);
        t.meioDe("★", superX, 22, btnBarY + 7, ACCENT_BLUE, 0.95f, true);
        zona(superX, btnBarY + 2, 22, 22, () -> {
            clique();
            PeraLoveClientCache.markMatchedLocally(top.id);
            PeraLoveNetworking.sendToServer(MatchActionPacket.superLike(top.id));
            cardOffsetX.segurar(0f);
            cardOffsetY.segurar(0f);
            lastTopCardId = null;
        });

        // [ 💚 Like ] Button
        int likeX = W / 2 + 22;
        t.arred(likeX, btnBarY, 26, 26, 13, 0xFF142E1C);
        t.contorno(likeX, btnBarY, 26, 26, 13, ACCENT_GREEN);
        t.meioDe("♥", likeX, 26, btnBarY + 7, ACCENT_GREEN, 1.1f, true);
        zona(likeX, btnBarY, 26, 26, () -> {
            clique();
            PeraLoveClientCache.markMatchedLocally(top.id);
            PeraLoveNetworking.sendToServer(MatchActionPacket.swipeRight(top.id));
            cardOffsetX.segurar(0f);
            cardOffsetY.segurar(0f);
            lastTopCardId = null;
        });
    }

    // =========================================================================
    // 2. MATCHES LIST & DIRECT CHAT WITH LLM
    // =========================================================================

    private void renderMatchesList(int y, int h) {
        List<NpcProfile> matches = PeraLoveClientCache.getMatches();

        if (matches.isEmpty()) {
            t.meioDe("💬", 0, W, y + h / 2.0f - 16, TEXT_MUTED, 2.0f, true);
            t.meioDe("Aún no tienes matches", 0, W, y + h / 2.0f + 8, TEXT_WHITE, 0.95f, true);
            t.meioDe("Desliza a la derecha en la pestaña Citas para hacer match", 0, W, y + h / 2.0f + 20, TEXT_MUTED,
                    0.70f, false);
            return;
        }

        int rowY = y + 6;
        for (NpcProfile m : matches) {
            if (rowY + 36 > y + h)
                break;

            boolean hover = apertado(6, rowY, W - 12, 34);
            t.arred(6, rowY, W - 12, 34, 8, hover ? 0xFF242A36 : CARD_BG);
            t.contorno(6, rowY, W - 12, 34, 8, CARD_BORDER);

            // Skin Face Avatar
            drawNpcAvatarFace(m, 12, rowY + 5, 24);

            // Name & Tier
            t.texto(m.getFullName(), 42, rowY + 6, TEXT_WHITE, 0.85f, true);
            String sub = m.getTier().label + " (" + m.affection + "❤️)";
            if (m.dereType != null && m.dereType != com.sammwy.peralove.relationship.DereType.NONE) {
                sub += " " + m.dereType.badge;
            }
            t.texto(sub, 42, rowY + 18, m.getTier().color, 0.70f, false);

            // Chat button [ Chatear › ]
            t.texto("Chatear ›", W - 48, rowY + 12, ACCENT_FLAME, 0.75f, true);

            zona(6, rowY, W - 12, 34, () -> {
                clique();
                activeChatNpcId = m.id;
                currentChatHistory.clear();
                // Add initial greeting based on dere persona or tier
                String greeting = (m.dereType != null && !m.dereType.catchphrase.isEmpty())
                        ? m.dereType.catchphrase
                        : "¡Hola! Qué gusto verte por aquí. ¿Qué tal va tu aventura hoy?";
                currentChatHistory.add(new ChatMessageEntry(false, greeting, 0));
            });

            rowY += 38;
        }
    }

    private void renderActiveChat(int y, int h) {
        NpcProfile npc = PeraLoveClientCache.getProfile(activeChatNpcId);
        if (npc == null)
            return;

        // Action Quick Bar under header: [ 💐 Regalar ] [ 💍 Proponer ]
        int actY = y + 2;
        t.ret(0, actY, W, 22, 0xFF141722);
        t.linhaH(0, actY + 21, W, DIVIDER);

        t.arred(8, actY + 2, 60, 16, 5, 0xFF242938);
        t.meioDe("💐 Regalar", 8, 60, actY + 5, 0xFFFF69B4, 0.70f, true);
        zona(8, actY + 2, 60, 16, () -> {
            clique();
            PeraLoveNetworking.sendToServer(MatchActionPacket.requestSync());
            currentChatHistory.add(new ChatMessageEntry(true, "¡Te traje este regalo!", 0));
            currentChatHistory.add(
                    new ChatMessageEntry(false, "¡Muchísimas gracias! Me hace muy feliz este detalle (+12❤️)", 12));
        });

        if (npc.getTier() == com.sammwy.peralove.relationship.RelationshipTier.SPOUSE) {
            t.arred(72, actY + 2, 65, 16, 5, 0xFF183522);
            t.meioDe("👶 Familia", 72, 65, actY + 5, 0xFF30D158, 0.70f, true);
            zona(72, actY + 2, 65, 16, () -> {
                clique();
                String[] sampleNames = { "Kenji", "Akari", "Ren", "Yuna", "Daiki", "Hina" };
                String randomName = sampleNames[(int) (System.currentTimeMillis() % sampleNames.length)];
                PeraLoveNetworking.sendToServer(
                        com.sammwy.peralove.network.FamilyActionPacket.adopt(npc.id, randomName, "Femenino"));
                currentChatHistory.add(new ChatMessageEntry(false, "¡Qué emoción tener a " + randomName
                        + " en nuestra familia! Nos ayudará con las tareas del hogar. 👶🏡", 0));
            });
        } else {
            t.arred(72, actY + 2, 65, 16, 5, 0xFF352B18);
            t.meioDe("💍 Proponer", 72, 65, actY + 5, ACCENT_GOLD, 0.70f, true);
            zona(72, actY + 2, 65, 16, () -> {
                clique();
                PeraLoveNetworking.sendToServer(MatchActionPacket.propose(npc.id));
            });
        }

        // Chat History Viewport
        int chatY = actY + 24;
        int chatH = h - 54;

        float totalH = 6;
        for (ChatMessageEntry msg : currentChatHistory) {
            List<String> lines = t.quebrar(msg.text, (float) (W - 46), 0.75f, 6);
            totalH += 10 + Math.max(1, lines.size()) * 9 + 4;
        }

        area(0, chatY, W, chatH, chatScroll, false);
        float scroll = chatScroll.pos(Math.max(0, totalH - chatH));
        t.recortar(0, chatY, W, chatH);
        float curY = chatY + 6 - scroll;

        for (ChatMessageEntry msg : currentChatHistory) {
            List<String> lines = t.quebrar(msg.text, (float) (W - 46), 0.75f, 6);
            int bubbleH = 10 + Math.max(1, lines.size()) * 9;
            int bubbleW = Math.min(W - 36, Math.max(48, Math.round(t.largura(msg.text, 0.75f) + 20)));
            int bubbleX = msg.isPlayer ? (W - bubbleW - 8) : 8;

            int bg = msg.isPlayer ? 0xFF005C4B : 0xFF202C33;
            t.arred(bubbleX, Math.round(curY), bubbleW, bubbleH, 6, bg);

            int textY = Math.round(curY) + 3;
            for (String l : lines) {
                t.texto(l, bubbleX + 6, textY, TEXT_WHITE, 0.75f, false);
                textY += 9;
            }
            curY += bubbleH + 4;
        }
        t.soltar();

        // Bottom Input Bar
        int inputY = y + h - 28;
        t.ret(0, inputY, W, 28, 0xFF141722);
        t.linhaH(0, inputY, W, DIVIDER);

        int pillW = W - 38;
        t.arred(6, inputY + 3, pillW, 22, 11, 0xFF242A36);
        chatInput.desenhar(t, 12, inputY + 7, pillW - 12, 14, "Escribe un mensaje...", TEXT_WHITE, 0);
        zona(6, inputY + 3, pillW, 22, () -> {
            chatInput.foco(true);
            chatInput.tocar(t, mx);
        });

        // Send Button
        t.arred(W - 26, inputY + 4, 20, 20, 10, ACCENT_FLAME);
        t.meioDe("➤", W - 26, 20, inputY + 7, TEXT_WHITE, 0.85f, true);
        zona(W - 26, inputY + 4, 20, 20, this::doSendAiChat);
    }

    private void doSendAiChat() {
        String txt = chatInput.texto().trim();
        if (txt.isEmpty() || activeChatNpcId == null)
            return;
        clique();
        currentChatHistory.add(new ChatMessageEntry(true, txt, 0));
        PeraLoveNetworking.sendToServer(LlmChatPacket.send(activeChatNpcId, txt));
        chatInput.texto("");
        chatScroll.pular(99999f);
    }

    // =========================================================================
    // 3. SOCIAL STATS & PRESTIGE
    // =========================================================================

    private void renderSocialStats(int y, int h) {
        PlayerSocialStats stats = PeraLoveClientCache.getMyStats();

        // Prestige Card Banner
        int bannerY = y + 4;
        t.arred(8, bannerY, W - 16, 36, 8, 0xFF181D2A);
        t.contorno(8, bannerY, W - 16, 36, 8, 0xFF2A344A);

        t.texto("RANGO SOCIAL:", 14, bannerY + 5, 0xFFFF9F0A, 0.65f, true);
        t.texto(stats.getPrestigeTitle(), 14, bannerY + 15, TEXT_WHITE, 0.85f, true);
        t.texto("Nivel: " + stats.getTotalLevel() + "/50", W - 68, bannerY + 6, TEXT_MUTED, 0.65f, false);

        // Stats Scroll Area
        int listY = bannerY + 40;
        int listH = h - 44;

        StatType[] types = StatType.values();
        float contentHeight = types.length * 44 + 86;

        area(0, listY, W, listH, statsScroll, false);
        float scroll = statsScroll.pos(Math.max(0, contentHeight - listH));
        t.recortar(0, listY, W, listH);
        float curY = listY + 4 - scroll;

        for (StatType type : types) {
            int lvl = stats.getLevel(type);
            int exp = stats.getExp(type);
            int needed = stats.getExpNeeded(lvl);
            float progress = lvl >= PlayerSocialStats.MAX_LEVEL ? 1.0f : Math.min(1.0f, (float) exp / needed);

            t.arred(8, Math.round(curY), W - 16, 40, 6, CARD_BG);
            t.contorno(8, Math.round(curY), W - 16, 40, 6, CARD_BORDER);

            // Icon & Label
            t.texto(type.icon + " " + type.label, 14, curY + 5, TEXT_WHITE, 0.80f, true);
            t.texto("Nvl " + lvl + "/10", W - 54, curY + 5, type.color, 0.75f, true);

            // Progress Bar
            int barW = W - 32;
            int barH = 4;
            int barX = 14;
            int barY = Math.round(curY + 18);
            t.arred(barX, barY, barW, barH, 2, 0xFF101218);
            int fillW = Math.round(barW * progress);
            if (fillW > 0) {
                t.arred(barX, barY, fillW, barH, 2, type.color);
            }

            // Perk hint
            t.texto(type.perkDescription, 14, curY + 26, TEXT_MUTED, 0.65f, false);

            curY += 44;
        }

        // Gameplay tips card
        t.arred(8, Math.round(curY), W - 16, 74, 6, 0xFF141A24);
        t.contorno(8, Math.round(curY), W - 16, 74, 6, 0xFF202A3C);
        t.texto("💡 CÓMO SUBIR TUS STATS:", 14, curY + 5, 0xFFFFD60A, 0.70f, true);
        t.texto("⚔️ Valentía: Caza monstruos hostiles de noche.", 14, curY + 17, TEXT_MUTED, 0.65f, false);
        t.texto("🌸 Empatía: Aparea animales y regala flores.", 14, curY + 28, TEXT_MUTED, 0.65f, false);
        t.texto("📜 Elocuencia: Comercia con aldeanos y lee libros.", 14, curY + 39, TEXT_MUTED, 0.65f, false);
        t.texto("🎩 Estilo: Viste armaduras trim o netherite.", 14, curY + 50, TEXT_MUTED, 0.65f, false);
        t.texto("✨ Carisma: Conversa y ten citas exitosas en Tinder.", 14, curY + 61, TEXT_MUTED, 0.65f, false);

        t.soltar();
    }

    // =========================================================================
    // 4. AI SETTINGS TAB
    // =========================================================================

    private void renderAiSettings(int y, int h) {
        LlmConfig cfg = LlmConfig.get();

        t.texto("PROVEEDOR DE IA:", 10, y + 10, ACCENT_GOLD, 0.75f, true);

        // Providers Radio
        LlmProvider[] providers = LlmProvider.values();
        int optY = y + 24;
        for (LlmProvider p : providers) {
            boolean sel = (cfg.provider == p);
            t.arred(10, optY, W - 20, 18, 5, sel ? 0xFF252D3D : 0xFF181B22);
            t.contorno(10, optY, W - 20, 18, 5, sel ? ACCENT_BLUE : CARD_BORDER);

            t.texto((sel ? "◉ " : "○ ") + p.label, 14, optY + 5, sel ? TEXT_WHITE : TEXT_MUTED, 0.70f, sel);

            zona(10, optY, W - 20, 18, () -> {
                clique();
                cfg.provider = p;
            });
            optY += 21;
        }

        // API Key Field
        optY += 6;
        t.texto("API KEY / CLAVE DE ACCESO:", 10, optY, ACCENT_GOLD, 0.75f, true);
        optY += 12;

        t.arred(10, optY, W - 20, 22, 6, 0xFF242A36);
        apiKeyInput.desenhar(t, 14, optY + 6, W - 28, 14, "Pega tu API Key de Gemini/OpenAI...", TEXT_WHITE, 0);
        zona(10, optY, W - 20, 22, () -> {
            apiKeyInput.foco(true);
            apiKeyInput.tocar(t, mx);
        });

        // Save Button
        optY += 28;
        t.arred(10, optY, W - 20, 22, 6, ACCENT_GREEN);
        t.meioDe("Guardar Configuración de IA", 10, W - 20, optY + 6, TEXT_WHITE, 0.80f, true);
        zona(10, optY, W - 20, 22, () -> {
            clique();
            cfg.apiKey = apiKeyInput.texto().trim();
            if (Minecraft.getInstance().player != null) {
                Minecraft.getInstance().player.displayClientMessage(net.minecraft.network.chat.Component
                        .literal("§a✔ Configuración de IA de PeraLove guardada con éxito."), true);
            }
        });
    }

    private void drawNpcPortrait(NpcProfile npc, float x, float y, float w, float h) {
        int xInt = Math.round(x);
        int yInt = Math.round(y);
        int wInt = Math.round(w);
        int hInt = Math.round(h);

        int bg = (npc.dereType != null && npc.dereType != com.sammwy.peralove.relationship.DereType.NONE)
                ? (0xFF141720 | ((npc.dereType.color & 0x00FFFFFF) / 5))
                : 0xFF141720;
        t.arred(xInt, yInt, wInt, hInt, 8, bg);

        t.recortar(xInt, yInt, wInt, hInt);
        try {
            ResourceLocation skin = npc.getSkinLocation();
            boolean hasTex = Minecraft.getInstance().getResourceManager().getResource(skin).isPresent();

            if (hasTex) {
                float headSize = Math.min(52f, w * 0.38f);
                float torsoW = headSize;
                float torsoH = headSize * 1.5f;
                float armW = headSize * 0.5f;
                float armH = torsoH;

                float centerX = x + w / 2.0f;
                float headX = centerX - headSize / 2.0f;
                float headY = y + 10;
                float torsoX = headX;
                float torsoY = headY + headSize;
                float leftArmX = torsoX - armW;
                float rightArmX = torsoX + torsoW;

                // 1. Torso Base (UV 20, 20, size 8, 12)
                t.imgParte(skin, torsoX, torsoY, torsoW, torsoH, 20f, 20f, 8, 12, 64, 64);
                // 2. Torso Overlay (UV 20, 36, size 8, 12)
                t.imgParte(skin, torsoX, torsoY, torsoW, torsoH, 20f, 36f, 8, 12, 64, 64);

                // 3. Right Arm (UV 44, 20, size 4, 12)
                t.imgParte(skin, leftArmX, torsoY, armW, armH, 44f, 20f, 4, 12, 64, 64);
                // 4. Left Arm (UV 36, 52, size 4, 12)
                t.imgParte(skin, rightArmX, torsoY, armW, armH, 36f, 52f, 4, 12, 64, 64);

                // 5. Head Base (UV 8, 8, size 8, 8)
                t.imgParte(skin, headX, headY, headSize, headSize, 8f, 8f, 8, 8, 64, 64);
                // 6. Head Hat/Hair Overlay (UV 40, 8, size 8, 8)
                t.imgParte(skin, headX, headY, headSize, headSize, 40f, 8f, 8, 8, 64, 64);
            } else {
                t.meioDe(npc.archetype.icon, x, w, y + h / 2.0f - 14, 0xFFFFFFFF, 2.5f, true);
            }
        } catch (Throwable ignored) {
            t.meioDe(npc.archetype.icon, x, w, y + h / 2.0f - 14, 0xFFFFFFFF, 2.5f, true);
        }
        t.soltar();
    }

    private void drawNpcAvatarFace(NpcProfile npc, float x, float y, float size) {
        int xInt = Math.round(x);
        int yInt = Math.round(y);
        int sInt = Math.round(size);

        t.arred(xInt, yInt, sInt, sInt, Math.round(size / 2.0f), 0xFF1C2230);
        t.recortar(xInt, yInt, sInt, sInt);
        try {
            ResourceLocation skin = npc.getSkinLocation();
            boolean hasTex = Minecraft.getInstance().getResourceManager().getResource(skin).isPresent();
            if (hasTex) {
                // Face base (UV 8, 8)
                t.imgParte(skin, x, y, size, size, 8f, 8f, 8, 8, 64, 64);
                // Hair / hat overlay (UV 40, 8)
                t.imgParte(skin, x, y, size, size, 40f, 8f, 8, 8, 64, 64);
            } else {
                t.meioDe(npc.archetype.icon, x, size, y + 4, 0xFFFFFFFF, 0.85f, true);
            }
        } catch (Throwable ignored) {
            t.meioDe(npc.archetype.icon, x, size, y + 4, 0xFFFFFFFF, 0.85f, true);
        }
        t.soltar();
        t.contorno(xInt, yInt, sInt, sInt, Math.round(size / 2.0f), 0xFF2F394D);
    }

    private int getAvatarColor(int seed) {
        int[] palette = {
                0xFF00A884, 0xFF005C4B, 0xFF0A84FF, 0xFF5856D6, 0xFFBF5AF2, 0xFFFF9500, 0xFFFF2D55
        };
        return palette[Math.abs(seed) % palette.length];
    }
}
