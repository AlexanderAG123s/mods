package com.sammwy.retrocraftcinebloco.client.peraos;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.sammwy.retrocraftcinebloco.RetrocraftCineBlocoMod;
import com.sammwy.retrocraftcinebloco.chat.ChatClientCache;
import com.sammwy.retrocraftcinebloco.chat.ChatConversation;
import com.sammwy.retrocraftcinebloco.chat.ChatMessage;
import com.sammwy.retrocraftcinebloco.chat.NotificationTone;
import com.sammwy.retrocraftcinebloco.client.hud.DynamicIslandHud;
import com.sammwy.retrocraftcinebloco.network.BridgeNetworking;
import com.sammwy.retrocraftcinebloco.network.ChatActionPacket;
import com.sammwy.retrocraftcinebloco.network.SendChatMessagePacket;
import dev.cinebloco.client.peraos.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;

import java.text.SimpleDateFormat;
import java.util.*;

/**
 * PeraChatApp: Real-time Messaging, Group Chats, and Server-Wide Announcements Channel (Avisos)
 * with iOS-style top push notifications via DynamicIslandHud. Zero emojis, clean Obsidian UI.
 */
public class PeraChatApp extends AppComum {

    private static final ResourceLocation ICON = new ResourceLocation(RetrocraftCineBlocoMod.MOD_ID, "textures/peraos/app/chat.png");

    // Obsidian / iOS Dark Theme Palette
    private static final int CHAT_BG = 0xFF0A0E14;
    private static final int HEADER_BG = 0xFF141B24;
    private static final int CARD_BG = 0xFF121822;
    private static final int INPUT_BG = 0xFF1D2633;
    private static final int ACCENT_GREEN = 0xFF00A884;
    private static final int ACCENT_LIGHT_GREEN = 0xFF25D366;
    private static final int ACCENT_BLUE = 0xFF38BDF8;
    private static final int ACCENT_AMBER = 0xFFF59E0B;
    private static final int ACCENT_RED = 0xFFEF4444;
    private static final int BUBBLE_OUTGOING = 0xFF064E3B;
    private static final int BUBBLE_INCOMING = 0xFF1A2330;
    private static final int PERACASH_BG = 0xFF0C2E22;
    private static final int PERACASH_BORDER = 0xFF00E676;
    private static final int TEXT_WHITE = 0xFFF1F5F9;
    private static final int TEXT_SECONDARY = 0xFF94A3B8;
    private static final int TEXT_MUTED = 0xFF64748B;
    private static final int DIVIDER = 0xFF1E293B;

    private static final SimpleDateFormat TIME_FMT = new SimpleDateFormat("HH:mm", Locale.getDefault());

    // Navigation state
    private String activeConvId = null;
    private String activeRecipient = null;
    private int listFilter = 0; // 0 = Todos, 1 = Grupos, 2 = Privados

    // Scrolling
    private final Rolagem listScroll = new Rolagem();
    private final Rolagem chatScroll = new Rolagem();

    // Inputs
    private final Campo messageInput = new Campo(200);
    private final Campo cashAmountInput = new Campo(8);
    private final Campo cashNoteInput = new Campo(64);
    private final Campo newContactInput = new Campo(24);
    private final Campo groupNameInput = new Campo(24);
    private final Campo groupMemberInput = new Campo(24);

    // Group creation selected members
    private final Set<String> draftGroupMembers = new LinkedHashSet<>();

    // Modals
    private boolean showPeraCashSheet = false;
    private boolean showNewChatSheet = false;
    private boolean showPhotoSheet = false;
    private boolean showToneSheet = false;
    private boolean showGroupInfoSheet = false;
    private int newChatSubTab = 0; // 0 = Contactos, 1 = En Linea, 2 = Grupo

    private final Mola cashSheetMola = new Mola(0.3f, 1.0f, 0.0f);
    private final Mola newChatSheetMola = new Mola(0.3f, 1.0f, 0.0f);
    private final Mola photoSheetMola = new Mola(0.3f, 1.0f, 0.0f);
    private final Mola toneSheetMola = new Mola(0.3f, 1.0f, 0.0f);
    private final Mola groupInfoMola = new Mola(0.3f, 1.0f, 0.0f);
    private int selectedCashAmount = 20;
    private int syncTicker = 0;

    public PeraChatApp() {}

    @Override
    public String id() { return "perachat"; }

    @Override
    public String nome() { return "PeraChat"; }

    @Override
    public ResourceLocation icone() { return ICON; }

    @Override
    public int fundo() { return CHAT_BG; }

    @Override
    public boolean barraEscura() { return false; }

    @Override
    public void abriu() {
        super.abriu();
        BridgeNetworking.sendToServer(ChatActionPacket.requestSync());
        closeAllSheets();
    }

    private void closeAllSheets() {
        this.showPeraCashSheet = false;
        this.showNewChatSheet = false;
        this.showPhotoSheet = false;
        this.showToneSheet = false;
        this.showGroupInfoSheet = false;
        this.cashSheetMola.ir(0f);
        this.newChatSheetMola.ir(0f);
        this.photoSheetMola.ir(0f);
        this.toneSheetMola.ir(0f);
        this.groupInfoMola.ir(0f);
    }

    @Override
    public boolean voltar() {
        if (showGroupInfoSheet) {
            showGroupInfoSheet = false;
            groupInfoMola.ir(0f);
            return true;
        }
        if (showPhotoSheet) {
            showPhotoSheet = false;
            photoSheetMola.ir(0f);
            return true;
        }
        if (showToneSheet) {
            showToneSheet = false;
            toneSheetMola.ir(0f);
            return true;
        }
        if (showPeraCashSheet) {
            showPeraCashSheet = false;
            cashSheetMola.ir(0f);
            return true;
        }
        if (showNewChatSheet) {
            showNewChatSheet = false;
            newChatSheetMola.ir(0f);
            return true;
        }
        if (activeConvId != null) {
            activeConvId = null;
            activeRecipient = null;
            return true;
        }
        return super.voltar();
    }

    @Override
    public boolean digitando() {
        return messageInput.foco() || cashAmountInput.foco() || cashNoteInput.foco()
                || newContactInput.foco() || groupNameInput.foco() || groupMemberInput.foco();
    }

    @Override
    public boolean tecla(int keyCode, int scanCode, int modifiers) {
        if (showGroupInfoSheet) {
            if (keyCode == 257) {
                doAddMemberToActiveGroup();
                return true;
            }
            if (groupMemberInput.foco()) return groupMemberInput.tecla(keyCode, modifiers);
        } else if (showPeraCashSheet) {
            if (keyCode == 257) {
                doSendPeraCash();
                return true;
            }
            if (cashAmountInput.foco()) return cashAmountInput.tecla(keyCode, modifiers);
            if (cashNoteInput.foco()) return cashNoteInput.tecla(keyCode, modifiers);
        } else if (showNewChatSheet) {
            if (newChatSubTab == 2) {
                if (keyCode == 257) {
                    if (groupMemberInput.foco()) {
                        addDraftMemberFromInput();
                    } else {
                        doCreateGroup();
                    }
                    return true;
                }
                if (groupNameInput.foco()) return groupNameInput.tecla(keyCode, modifiers);
                if (groupMemberInput.foco()) return groupMemberInput.tecla(keyCode, modifiers);
            } else {
                if (keyCode == 257) {
                    String u = newContactInput.texto().trim().replace("@", "");
                    if (!u.isEmpty()) {
                        clique();
                        ChatClientCache.addContact(u);
                        newContactInput.texto("");
                        startNewChatWith(u);
                        DynamicIslandHud.toast("CHAT", "@" + u, "Chat iniciado", ACCENT_LIGHT_GREEN, 70);
                        return true;
                    }
                }
                if (newContactInput.foco()) return newContactInput.tecla(keyCode, modifiers);
            }
        } else if (activeConvId != null) {
            if (keyCode == 257) {
                doSendTextMessage();
                return true;
            }
            if (messageInput.foco()) return messageInput.tecla(keyCode, modifiers);
        }
        return super.tecla(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean caractere(char c, int mods) {
        if (showGroupInfoSheet) {
            if (groupMemberInput.foco()) return groupMemberInput.caractere(c);
        } else if (showPeraCashSheet) {
            if (cashAmountInput.foco()) return cashAmountInput.caractere(c);
            if (cashNoteInput.foco()) return cashNoteInput.caractere(c);
        } else if (showNewChatSheet) {
            if (newChatSubTab == 2) {
                if (groupNameInput.foco()) return groupNameInput.caractere(c);
                if (groupMemberInput.foco()) return groupMemberInput.caractere(c);
            } else {
                if (newContactInput.foco()) return newContactInput.caractere(c);
            }
        } else if (activeConvId != null) {
            if (messageInput.foco()) return messageInput.caractere(c);
        }
        return super.caractere(c, mods);
    }

    @Override
    protected void quadro(float partialTick) {
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);

        syncTicker++;
        if (syncTicker % 60 == 0) {
            BridgeNetworking.sendToServer(ChatActionPacket.requestSync());
        }

        if (activeConvId == null) {
            renderChatListView();
        } else {
            renderActiveChatView();
        }

        if (showPeraCashSheet || cashSheetMola.get() > 0.01f) renderPeraCashSheet();
        if (showNewChatSheet || newChatSheetMola.get() > 0.01f) renderNewChatSheet();
        if (showPhotoSheet || photoSheetMola.get() > 0.01f) renderPhotoSheet();
        if (showToneSheet || toneSheetMola.get() > 0.01f) renderToneSheet();
        if (showGroupInfoSheet || groupInfoMola.get() > 0.01f) renderGroupInfoSheet();
    }

    // =========================================================================
    // CHAT LIST VIEW (PINNED AVISOS + GROUPS + DIRECT MESSAGES)
    // =========================================================================

    private void renderChatListView() {
        String myName = getMyName();

        // Top Header (Height 28)
        t.ret(0, Y0, W, 28, HEADER_BG);
        t.linhaH(0, Y0 + 27, W, DIVIDER);
        t.texto("PeraChat", 10, Y0 + 6, ACCENT_LIGHT_GREEN, 1.05f, true);
        t.texto("Grupos, Avisos & PeraPay", 10, Y0 + 18, TEXT_MUTED, 0.58f, false);

        // [ Tono ] button
        int toneW = 26;
        int toneX = W - 22 - toneW - 4;
        int btnY = Y0 + 5;
        t.arred(toneX, btnY, toneW, 18, 6, INPUT_BG);
        t.contorno(toneX, btnY, toneW, 18, 6, DIVIDER);
        t.meioDe("Tono", toneX, toneW, btnY + 5, TEXT_SECONDARY, 0.56f, true);
        zona(toneX, btnY, toneW, 18, () -> {
            clique();
            showToneSheet = true;
            toneSheetMola.alvo(1.0f);
        });

        // [ + ] New Chat / New Group button
        int plusX = W - 22;
        t.arred(plusX, btnY, 18, 18, 6, ACCENT_GREEN);
        t.meioDe("+", plusX, 18, btnY + 4, 0xFFFFFFFF, 1.0f, true);
        zona(plusX, btnY, 18, 18, () -> {
            clique();
            showNewChatSheet = true;
            newChatSheetMola.alvo(1.0f);
        });

        // Category Filter Bar (Todos | Grupos | Privados)
        int filterY = Y0 + 31;
        String[] filterLabels = {"Todos", "Grupos", "Privados"};
        int fW = (W - 20) / 3;
        for (int i = 0; i < 3; i++) {
            int fx = 6 + i * (fW + 4);
            boolean sel = (listFilter == i);
            t.arred(fx, filterY, fW, 14, 5, sel ? 0xFF1F2B3A : CARD_BG);
            t.contorno(fx, filterY, fW, 14, 5, sel ? ACCENT_LIGHT_GREEN : DIVIDER);
            t.meioDe(filterLabels[i], fx, fW, filterY + 4, sel ? TEXT_WHITE : TEXT_MUTED, 0.54f, sel);
            final int fi = i;
            zona(fx, filterY, fW, 14, () -> {
                clique();
                listFilter = fi;
            });
        }

        // Filter conversations
        List<ChatConversation> allConvs = ChatClientCache.getConversations();
        List<ChatConversation> convs = new ArrayList<>();
        for (ChatConversation c : allConvs) {
            if (c.isAnnouncements()) {
                if (listFilter == 0) convs.add(c);
                continue;
            }
            if (listFilter == 1 && !c.isGroup()) continue;
            if (listFilter == 2 && c.isGroup()) continue;
            convs.add(c);
        }

        int listY = Y0 + 49;
        int listH = H - 49;

        if (convs.isEmpty()) {
            int cardY = listY + 14;
            t.arred(10, cardY, W - 20, 74, 8, CARD_BG);
            t.contorno(10, cardY, W - 20, 74, 8, DIVIDER);

            String emptyTitle = listFilter == 1 ? "Sin grupos todavia" : "Sin conversaciones";
            t.meioDe(emptyTitle, 10, W - 20, cardY + 12, TEXT_WHITE, 0.80f, true);
            t.meioDe("Pulsa + para iniciar chat o crear grupo", 10, W - 20, cardY + 25, TEXT_MUTED, 0.60f, false);

            t.arred(18, cardY + 42, W - 36, 20, 6, ACCENT_GREEN);
            String btnLbl = listFilter == 1 ? "+ Crear Nuevo Grupo" : "+ Nuevo Chat o Grupo";
            t.meioDe(btnLbl, 18, W - 36, cardY + 48, 0xFFFFFFFF, 0.68f, true);
            zona(18, cardY + 42, W - 36, 20, () -> {
                clique();
                newChatSubTab = listFilter == 1 ? 2 : 0;
                showNewChatSheet = true;
                newChatSheetMola.alvo(1.0f);
            });
            return;
        }

        int rowH = 38;
        int totalContentH = convs.size() * rowH + 10;
        area(0, listY, W, listH, listScroll, false);
        float scroll = listScroll.pos(Math.max(0, totalContentH - listH));
        t.recortar(0, listY, W, listH);

        float curY = listY - scroll;

        for (ChatConversation c : convs) {
            if (curY + rowH > listY && curY < listY + listH) {
                int yInt = Math.round(curY);
                boolean isAviso = c.isAnnouncements();
                boolean isGroup = c.isGroup();
                String displayName = c.getDisplayName(myName);

                boolean hover = apertado(0, yInt, W, rowH);
                if (isAviso) {
                    t.ret(0, yInt, W, rowH, hover ? 0xFF211C12 : 0xFF17140E);
                    t.ret(0, yInt, 2, rowH, ACCENT_AMBER);
                } else if (hover) {
                    t.ret(0, yInt, W, rowH, 0xFF151E2A);
                }

                zona(0, yInt, W, rowH, () -> {
                    clique();
                    openConversation(c, displayName);
                });

                // Avatar badge
                if (isAviso) {
                    t.arred(8, yInt + 6, 25, 25, 8, 0x33F59E0B);
                    t.contorno(8, yInt + 6, 25, 25, 8, ACCENT_AMBER);
                    t.meioDe("!", 8, 25, yInt + 11, ACCENT_AMBER, 1.05f, true);
                } else if (isGroup) {
                    int gCol = getAvatarColor(displayName);
                    t.arred(8, yInt + 6, 25, 25, 8, gCol);
                    String mon = displayName.length() >= 2 ? displayName.substring(0, 2).toUpperCase(Locale.ROOT) : "GR";
                    t.meioDe(mon, 8, 25, yInt + 13, 0xFFFFFFFF, 0.72f, true);
                } else {
                    int avatarColor = getAvatarColor(displayName);
                    t.arred(8, yInt + 6, 25, 25, 12, avatarColor);
                    String initial = displayName.length() > 0 ? displayName.substring(0, 1).toUpperCase(Locale.ROOT) : "?";
                    t.meioDe(initial, 8, 25, yInt + 11, 0xFFFFFFFF, 0.95f, true);
                }

                // Title & Tag
                String titleDraw = isAviso ? "Avisos Globales" : (isGroup ? displayName : "@" + displayName);
                int titleCol = isAviso ? ACCENT_AMBER : TEXT_WHITE;
                t.texto(fitText(titleDraw, W - 82, 0.80f), 39, yInt + 6, titleCol, 0.80f, true);

                if (isAviso) {
                    t.arred(W - 36, yInt + 6, 30, 10, 4, 0x33F59E0B);
                    t.meioDe("CANAL", W - 36, 30, yInt + 8, ACCENT_AMBER, 0.44f, true);
                } else if (isGroup) {
                    String mCnt = c.participants.size() + "p";
                    t.arred(W - 56, yInt + 6, 20, 10, 4, 0x2838BDF8);
                    t.meioDe(mCnt, W - 56, 20, yInt + 8, ACCENT_BLUE, 0.44f, true);
                }

                // Last message & timestamp
                ChatMessage last = c.getLastMessage();
                if (last != null) {
                    if (!isAviso) {
                        String timeStr = TIME_FMT.format(new Date(last.timestamp));
                        t.texto(timeStr, W - 30, yInt + 7, TEXT_MUTED, 0.58f, false);
                    }

                    if (last.type == ChatMessage.Type.PERACASH) {
                        t.texto("PeraCash: $" + last.peraCashAmount, 39, yInt + 20, ACCENT_LIGHT_GREEN, 0.68f, true);
                    } else if (last.type == ChatMessage.Type.PHOTO) {
                        String pref = isGroup ? (last.sender + ": ") : "";
                        t.texto(fitText(pref + "[Foto]", W - 62, 0.66f), 39, yInt + 20, TEXT_SECONDARY, 0.66f, false);
                    } else if (last.type == ChatMessage.Type.ANNOUNCEMENT) {
                        t.texto(fitText("@" + last.sender + ": " + last.text, W - 62, 0.66f), 39, yInt + 20, TEXT_SECONDARY, 0.66f, false);
                    } else if (last.type == ChatMessage.Type.SYSTEM) {
                        t.texto(fitText(last.text, W - 62, 0.62f), 39, yInt + 20, TEXT_MUTED, 0.62f, false);
                    } else {
                        boolean fromMe = last.sender.equalsIgnoreCase(myName);
                        String prefix = isGroup ? (fromMe ? "Tu: " : last.sender + ": ") : (fromMe ? (last.read ? ">> " : "> ") : "");
                        t.texto(fitText(prefix + last.text, W - 62, 0.66f), 39, yInt + 20, TEXT_MUTED, 0.66f, false);
                    }
                }

                // Unread Badge
                int unread = ChatClientCache.getUnreadCount(c, myName);
                if (unread > 0) {
                    int bCol = isAviso ? ACCENT_AMBER : (isGroup ? ACCENT_BLUE : ACCENT_LIGHT_GREEN);
                    t.arred(W - 18, yInt + 19, 13, 12, 6, bCol);
                    t.meioDe(unread > 9 ? "9+" : String.valueOf(unread), W - 18, 13, yInt + 21, 0xFF041008, 0.56f, true);
                }

                t.linhaH(39, yInt + rowH - 1, W - 39, DIVIDER);
            }
            curY += rowH;
        }

        t.soltar();
    }

    // =========================================================================
    // ACTIVE CHAT VIEW (AVISOS CHANNEL, GROUP CHAT, OR DIRECT MESSAGE)
    // =========================================================================

    private void renderActiveChatView() {
        String myName = getMyName();
        ChatConversation conv = ChatClientCache.getConversation(activeConvId);
        boolean isAviso = ChatConversation.ANNOUNCEMENTS_ID.equals(activeConvId) || (conv != null && conv.isAnnouncements());
        boolean isGroup = conv != null && conv.isGroup();

        if (conv != null) {
            ChatClientCache.markLocallyRead(conv.id);
        }

        String headerTitle = isAviso ? "Avisos Globales"
                : (isGroup ? conv.getDisplayName(myName) : "@" + activeRecipient);

        // Header (Height 28)
        t.ret(0, Y0, W, 28, HEADER_BG);
        t.linhaH(0, Y0 + 27, W, isAviso ? 0x66F59E0B : DIVIDER);

        // Back button [ < ]
        t.texto("<", 6, Y0 + 7, isAviso ? ACCENT_AMBER : ACCENT_LIGHT_GREEN, 1.05f, true);
        zona(2, Y0 + 2, 16, 24, () -> {
            clique();
            activeConvId = null;
            activeRecipient = null;
        });

        // Avatar
        if (isAviso) {
            t.arred(18, Y0 + 5, 18, 18, 6, 0x33F59E0B);
            t.contorno(18, Y0 + 5, 18, 18, 6, ACCENT_AMBER);
            t.meioDe("!", 18, 18, Y0 + 8, ACCENT_AMBER, 0.85f, true);
        } else if (isGroup) {
            int gCol = getAvatarColor(headerTitle);
            t.arred(18, Y0 + 5, 18, 18, 6, gCol);
            String mon = headerTitle.length() >= 2 ? headerTitle.substring(0, 2).toUpperCase(Locale.ROOT) : "GR";
            t.meioDe(mon, 18, 18, Y0 + 9, 0xFFFFFFFF, 0.62f, true);
        } else {
            int avatarColor = getAvatarColor(activeRecipient);
            t.arred(18, Y0 + 5, 18, 18, 9, avatarColor);
            String initial = activeRecipient != null && activeRecipient.length() > 0 ? activeRecipient.substring(0, 1).toUpperCase(Locale.ROOT) : "?";
            t.meioDe(initial, 18, 18, Y0 + 8, 0xFFFFFFFF, 0.80f, true);
        }

        int maxTitleW = isGroup ? (W - 76) : (W - 48);
        t.texto(fitText(headerTitle, maxTitleW, 0.80f), 40, Y0 + 5, isAviso ? ACCENT_AMBER : TEXT_WHITE, 0.80f, true);

        String subLine = isAviso ? "Chat + Notificacion iOS global"
                : (isGroup ? (conv.participants.size() + " miembros") : "en linea");
        int subCol = isAviso ? TEXT_SECONDARY : (isGroup ? ACCENT_BLUE : ACCENT_LIGHT_GREEN);
        t.texto(fitText(subLine, maxTitleW, 0.56f), 40, Y0 + 16, subCol, 0.56f, false);

        // Group Info button [ Info ] on top right
        if (isGroup) {
            int infoW = 28;
            int infoX = W - infoW - 6;
            t.arred(infoX, Y0 + 6, infoW, 16, 5, INPUT_BG);
            t.contorno(infoX, Y0 + 6, infoW, 16, 5, 0x6638BDF8);
            t.meioDe("Info", infoX, infoW, Y0 + 10, ACCENT_BLUE, 0.54f, true);
            zona(infoX, Y0 + 6, infoW, 16, () -> {
                clique();
                showGroupInfoSheet = true;
                groupInfoMola.alvo(1.0f);
            });
        }

        // Messages Viewport
        int viewportY = Y0 + 28;
        int viewportH = H - 28 - 30;

        if (conv != null && !conv.messages.isEmpty()) {
            int totalH = 10;
            for (ChatMessage m : conv.messages) {
                totalH += estimateMessageHeight(m, isGroup, isAviso, myName);
            }

            area(0, viewportY, W, viewportH, chatScroll, false);
            float scroll = chatScroll.pos(Math.max(0, totalH - viewportH));
            t.recortar(0, viewportY, W, viewportH);

            float curY = viewportY + 5 - scroll;

            for (ChatMessage msg : conv.messages) {
                boolean fromMe = msg.sender.equalsIgnoreCase(myName);

                if (msg.type == ChatMessage.Type.SYSTEM) {
                    List<String> lines = t.quebrar(msg.text, (float) (W - 28), 0.58f, 4);
                    int boxH = 8 + Math.max(1, lines.size()) * 8;
                    if (curY + boxH > viewportY && curY < viewportY + viewportH) {
                        int yInt = Math.round(curY);
                        t.arred(10, yInt, W - 20, boxH, 5, 0xFF131B26);
                        int ty = yInt + 4;
                        for (String l : lines) {
                            t.meioDe(l, 12, W - 24, ty, TEXT_MUTED, 0.58f, false);
                            ty += 8;
                        }
                    }
                    curY += boxH + 5;
                } else if (msg.type == ChatMessage.Type.ANNOUNCEMENT || isAviso) {
                    // Full-width iOS Announcement Card
                    int cardW = W - 14;
                    List<String> lines = t.quebrar(msg.text, (float) (cardW - 18), 0.72f, 8);
                    int cardH = 22 + Math.max(1, lines.size()) * 9;
                    if (curY + cardH > viewportY && curY < viewportY + viewportH) {
                        int yInt = Math.round(curY);
                        t.arred(7, yInt, cardW, cardH, 7, 0xFF171510);
                        t.contorno(7, yInt, cardW, cardH, 7, 0x66F59E0B);
                        t.arred(7, yInt + 4, 3, cardH - 8, 1, ACCENT_AMBER);

                        t.arred(14, yInt + 5, 28, 10, 4, 0x33F59E0B);
                        t.meioDe("AVISO", 14, 28, yInt + 7, ACCENT_AMBER, 0.46f, true);
                        t.texto("@" + msg.sender, 46, yInt + 6, TEXT_WHITE, 0.64f, true);
                        String timeStr = TIME_FMT.format(new Date(msg.timestamp));
                        t.texto(timeStr, 7 + cardW - 26, yInt + 6, TEXT_MUTED, 0.54f, false);

                        int ty = yInt + 18;
                        for (String l : lines) {
                            t.texto(l, 14, ty, TEXT_WHITE, 0.72f, false);
                            ty += 9;
                        }
                    }
                    curY += cardH + 6;
                } else if (msg.type == ChatMessage.Type.PERACASH) {
                    int cardW = 112;
                    int cardH = 42;
                    int cardX = fromMe ? (W - cardW - 6) : 6;
                    if (curY + cardH > viewportY && curY < viewportY + viewportH) {
                        int yInt = Math.round(curY);
                        t.arred(cardX, yInt, cardW, cardH, 6, PERACASH_BG);
                        t.contorno(cardX, yInt, cardW, cardH, 6, PERACASH_BORDER);
                        t.texto("PeraCash", cardX + 6, yInt + 4, PERACASH_BORDER, 0.70f, true);
                        String sign = fromMe ? "-" : "+";
                        t.texto(sign + "$" + msg.peraCashAmount, cardX + 6, yInt + 14, 0xFFFFD60A, 0.92f, true);
                        if (msg.text != null && !msg.text.isBlank()) {
                            t.texto(fitText(msg.text, cardW - 14, 0.64f), cardX + 6, yInt + 26, TEXT_WHITE, 0.64f, false);
                        }
                        String timeStr = TIME_FMT.format(new Date(msg.timestamp));
                        t.texto(timeStr, cardX + cardW - 22, yInt + 32, TEXT_MUTED, 0.56f, false);
                    }
                    curY += cardH + 5;
                } else if (msg.type == ChatMessage.Type.WEDDING_INVITE) {
                    int cardW = 118;
                    int cardH = 46;
                    int cardX = fromMe ? (W - cardW - 6) : 6;
                    if (curY + cardH > viewportY && curY < viewportY + viewportH) {
                        int yInt = Math.round(curY);
                        t.arred(cardX, yInt, cardW, cardH, 6, 0xFF2A2210);
                        t.contorno(cardX, yInt, cardW, cardH, 6, 0xFFFFD700);
                        t.texto("Invitacion de Boda", cardX + 6, yInt + 4, 0xFFFFD700, 0.70f, true);
                        String[] parts = (msg.text != null && msg.text.contains("|")) ? msg.text.split("\\|") : new String[]{msg.text, "Catedral"};
                        t.texto(fitText(parts[0], cardW - 12, 0.70f), cardX + 6, yInt + 15, TEXT_WHITE, 0.70f, true);
                        t.texto(fitText(parts.length > 1 ? parts[1] : "Aldea Central", cardW - 12, 0.60f), cardX + 6, yInt + 25, 0xFF64D2FF, 0.60f, false);
                        t.texto("Confirmar Asistencia", cardX + 6, yInt + 35, 0xFF30D158, 0.60f, true);
                    }
                    curY += cardH + 5;
                } else if (msg.type == ChatMessage.Type.PHOTO) {
                    int cardW = Math.min(W - 40, 110);
                    int headerExtra = (isGroup && !fromMe) ? 9 : 0;
                    int cardH = 80 + headerExtra;
                    int cardX = fromMe ? (W - cardW - 6) : 6;
                    if (curY + cardH > viewportY && curY < viewportY + viewportH) {
                        int yInt = Math.round(curY);
                        t.arred(cardX, yInt, cardW, cardH, 6, fromMe ? BUBBLE_OUTGOING : BUBBLE_INCOMING);
                        if (isGroup && !fromMe) {
                            t.texto("@" + msg.sender, cardX + 5, yInt + 3, getAvatarColor(msg.sender), 0.56f, true);
                        }
                        int pX = cardX + 3;
                        int pY = yInt + 3 + headerExtra;
                        int pW = cardW - 6;
                        int pH = 62;
                        t.recortar(pX, pY, pW, pH);
                        boolean drawn = Galeria.desenhar(t, msg.text, pX, pY, pW, pH, 0xFFFFFFFF);
                        if (!drawn) {
                            t.ret(pX, pY, pW, pH, 0xFF182229);
                            Glifo.FOTO.desenhar(t, pX + pW / 2.0f - 6, pY + pH / 2.0f - 6, 1.0f, TEXT_MUTED);
                            t.meioDe("Foto", pX, pW, pY + pH / 2.0f + 6, TEXT_MUTED, 0.60f, false);
                        }
                        t.soltar();
                        String timeStr = TIME_FMT.format(new Date(msg.timestamp));
                        t.texto(timeStr, cardX + cardW - 22, yInt + cardH - 8, TEXT_MUTED, 0.54f, false);
                    }
                    curY += cardH + 5;
                } else {
                    // Regular Text Bubble (with colored author label in groups!)
                    int maxBubbleW = W - 38;
                    List<String> lines = t.quebrar(msg.text, (float) (maxBubbleW - 14), 0.74f, 10);
                    int lineCount = Math.max(1, lines.size());
                    int senderExtra = (isGroup && !fromMe) ? 9 : 0;
                    int bubbleH = 11 + senderExtra + lineCount * 9;
                    float widestLine = t.largura(msg.text, 0.74f);
                    if (isGroup && !fromMe) {
                        widestLine = Math.max(widestLine, t.largura("@" + msg.sender, 0.58f));
                    }
                    int bubbleW = Math.min(maxBubbleW, Math.max(54, Math.round(widestLine + 24)));
                    int bubbleX = fromMe ? (W - bubbleW - 6) : 6;

                    if (curY + bubbleH > viewportY && curY < viewportY + viewportH) {
                        int yInt = Math.round(curY);
                        t.arred(bubbleX, yInt, bubbleW, bubbleH, 6, fromMe ? BUBBLE_OUTGOING : BUBBLE_INCOMING);

                        int textY = yInt + 3;
                        if (isGroup && !fromMe) {
                            t.texto("@" + msg.sender, bubbleX + 5, textY, getAvatarColor(msg.sender), 0.58f, true);
                            textY += 9;
                        }
                        for (String l : lines) {
                            t.texto(l, bubbleX + 5, textY, TEXT_WHITE, 0.74f, false);
                            textY += 9;
                        }

                        String timeStr = TIME_FMT.format(new Date(msg.timestamp));
                        String ticks = (!isGroup && fromMe) ? (msg.read ? " >>" : " >") : "";
                        int tickCol = (!isGroup && fromMe && msg.read) ? ACCENT_BLUE : TEXT_MUTED;
                        t.texto(timeStr + ticks, bubbleX + bubbleW - (ticks.isEmpty() ? 22 : 28), yInt + bubbleH - 7, tickCol, 0.54f, false);
                    }
                    curY += bubbleH + 4;
                }
            }

            t.soltar();
        } else {
            String emptySub = isAviso ? "Publica el primer aviso global del servidor"
                    : (isGroup ? "Envia un mensaje al grupo " + headerTitle : "Inicia la conversacion con @" + activeRecipient);
            t.meioDe(emptySub, 8, W - 16, viewportY + 26, TEXT_MUTED, 0.66f, false);
        }

        // Bottom Input Bar (Height 30)
        int barY = Y0 + H - 30;
        t.ret(0, barY, W, 30, HEADER_BG);
        t.linhaH(0, barY, W, DIVIDER);

        int pillX;
        if (isAviso) {
            pillX = 6;
        } else if (isGroup) {
            // Photo button only in groups (no 1-to-1 PeraCash)
            t.arred(5, barY + 6, 18, 18, 5, INPUT_BG);
            t.meioDe("Img", 5, 18, barY + 11, ACCENT_BLUE, 0.50f, true);
            zona(5, barY + 5, 18, 20, () -> {
                clique();
                showPhotoSheet = true;
                photoSheetMola.alvo(1.0f);
            });
            pillX = 27;
        } else {
            // Direct message: PeraCash [$] + Photo [Img]
            t.arred(4, barY + 6, 16, 18, 5, INPUT_BG);
            t.meioDe("$", 4, 16, barY + 10, ACCENT_LIGHT_GREEN, 0.72f, true);
            zona(4, barY + 5, 16, 20, () -> {
                clique();
                showPeraCashSheet = true;
                cashSheetMola.alvo(1.0f);
            });

            t.arred(22, barY + 6, 18, 18, 5, INPUT_BG);
            t.meioDe("Img", 22, 18, barY + 11, ACCENT_BLUE, 0.48f, true);
            zona(22, barY + 5, 18, 20, () -> {
                clique();
                showPhotoSheet = true;
                photoSheetMola.alvo(1.0f);
            });
            pillX = 43;
        }

        int sendW = isAviso ? 36 : 20;
        int pillW = W - pillX - sendW - 6;
        t.arred(pillX, barY + 5, pillW, 20, 10, INPUT_BG);
        String ph = isAviso ? "Publicar aviso..." : (isGroup ? "Mensaje al grupo..." : "Mensaje...");
        this.messageInput.desenhar(t, pillX + 6, barY + 9, pillW - 10, 12, ph, 0xFFFFFFFF, 0);
        zona(pillX, barY + 5, pillW, 20, () -> {
            messageInput.foco(true);
            messageInput.tocar(t, mx);
        });

        int sendX = W - sendW - 4;
        t.arred(sendX, barY + 5, sendW, 20, 8, isAviso ? ACCENT_AMBER : ACCENT_GREEN);
        t.meioDe(isAviso ? "Enviar" : ">", sendX, sendW, barY + 10, isAviso ? 0xFF1A1200 : 0xFFFFFFFF, isAviso ? 0.56f : 0.85f, true);
        zona(sendX, barY + 5, sendW, 20, this::doSendTextMessage);
    }

    private int estimateMessageHeight(ChatMessage m, boolean isGroup, boolean isAviso, String myName) {
        if (m.type == ChatMessage.Type.SYSTEM) {
            List<String> lines = t.quebrar(m.text, (float) (W - 28), 0.58f, 4);
            return 13 + Math.max(1, lines.size()) * 8;
        }
        if (m.type == ChatMessage.Type.ANNOUNCEMENT || isAviso) {
            List<String> lines = t.quebrar(m.text, (float) (W - 32), 0.72f, 8);
            return 28 + Math.max(1, lines.size()) * 9;
        }
        if (m.type == ChatMessage.Type.PERACASH) return 47;
        if (m.type == ChatMessage.Type.WEDDING_INVITE) return 51;
        if (m.type == ChatMessage.Type.PHOTO) {
            boolean fromMe = m.sender.equalsIgnoreCase(myName);
            return 85 + (isGroup && !fromMe ? 9 : 0);
        }
        int maxBubbleW = W - 38;
        List<String> lines = t.quebrar(m.text, (float) (maxBubbleW - 14), 0.74f, 10);
        boolean fromMe = m.sender.equalsIgnoreCase(myName);
        return 15 + (isGroup && !fromMe ? 9 : 0) + Math.max(1, lines.size()) * 9;
    }

    // =========================================================================
    // MODAL: NEW CHAT / CONTACTS / CREATE GROUP
    // =========================================================================

    private void renderNewChatSheet() {
        if (!showNewChatSheet && newChatSheetMola.get() <= 0.01f) return;
        int sheetH = 196;
        int sheetY = folha(newChatSheetMola, W, sheetH, HEADER_BG, () -> {
            showNewChatSheet = false;
            newChatSheetMola.ir(0f);
        });
        if (sheetY == Integer.MIN_VALUE) return;

        t.meioDe("Nuevo Chat o Grupo", 0, W, sheetY + 7, TEXT_WHITE, 0.86f, true);

        // 3 SubTabs: Contactos | En Linea | Grupo
        String[] subTitles = {"Contactos", "En Linea", "Grupo"};
        int tabW = (W - 22) / 3;
        for (int i = 0; i < 3; i++) {
            int tx = 8 + i * (tabW + 3);
            boolean sel = (newChatSubTab == i);
            int acc = (i == 2) ? ACCENT_BLUE : ACCENT_GREEN;
            t.arred(tx, sheetY + 20, tabW, 15, 4, sel ? acc : INPUT_BG);
            t.meioDe(subTitles[i], tx, tabW, sheetY + 24, sel ? 0xFF041008 : TEXT_SECONDARY, 0.58f, sel);
            final int fi = i;
            zona(tx, sheetY + 20, tabW, 15, () -> {
                clique();
                newChatSubTab = fi;
            });
        }

        if (newChatSubTab == 2) {
            renderCreateGroupSubTab(sheetY, sheetH);
        } else {
            // Direct message / Contact add row
            t.arred(8, sheetY + 40, W - 64, 18, 4, INPUT_BG);
            newContactInput.desenhar(t, 12, sheetY + 44, W - 72, 12, "Escribe @usuario...", TEXT_WHITE, 0);
            zona(8, sheetY + 40, W - 64, 18, () -> {
                newContactInput.foco(true);
                newContactInput.tocar(t, mx);
            });

            t.arred(W - 52, sheetY + 40, 44, 18, 4, ACCENT_GREEN);
            t.meioDe("+ Chat", W - 52, 44, sheetY + 44, 0xFFFFFFFF, 0.60f, true);
            zona(W - 52, sheetY + 40, 44, 18, () -> {
                String u = newContactInput.texto().trim().replace("@", "");
                if (!u.isEmpty()) {
                    clique();
                    ChatClientCache.addContact(u);
                    newContactInput.texto("");
                    startNewChatWith(u);
                    DynamicIslandHud.toast("CHAT", "@" + u, "Chat iniciado", ACCENT_LIGHT_GREEN, 70);
                }
            });

            int listY = sheetY + 63;
            if (newChatSubTab == 0) {
                int rowY = listY;
                t.arred(8, rowY, W - 16, 20, 5, INPUT_BG);
                t.arred(12, rowY + 3, 14, 14, 7, ACCENT_GREEN);
                t.meioDe("B", 12, 14, rowY + 6, 0xFFFFFFFF, 0.64f, true);
                t.texto("@PeraBot (Asistente)", 30, rowY + 6, TEXT_WHITE, 0.72f, true);
                t.texto("Chat >", W - 40, rowY + 6, ACCENT_LIGHT_GREEN, 0.66f, true);
                zona(8, rowY, W - 16, 20, () -> { clique(); startNewChatWith("PeraBot"); });
                rowY += 23;

                for (String cName : ChatClientCache.getContacts()) {
                    if (cName.equalsIgnoreCase("PeraBot")) continue;
                    if (rowY + 22 > sheetY + sheetH - 20) break;
                    t.arred(8, rowY, W - 16, 20, 5, INPUT_BG);
                    t.arred(12, rowY + 3, 14, 14, 7, getAvatarColor(cName));
                    String init = cName.length() > 0 ? cName.substring(0, 1).toUpperCase(Locale.ROOT) : "?";
                    t.meioDe(init, 12, 14, rowY + 6, 0xFFFFFFFF, 0.64f, true);
                    t.texto("@" + cName, 30, rowY + 6, TEXT_WHITE, 0.72f, true);
                    t.texto("Chat >", W - 52, rowY + 6, ACCENT_LIGHT_GREEN, 0.64f, true);
                    zona(8, rowY, W - 36, 20, () -> { clique(); startNewChatWith(cName); });
                    t.texto("X", W - 18, rowY + 6, ACCENT_RED, 0.68f, true);
                    zona(W - 22, rowY, 16, 20, () -> { clique(); ChatClientCache.removeContact(cName); });
                    rowY += 23;
                }
            } else {
                List<String> online = getOnlineOtherPlayers();
                if (online.isEmpty()) {
                    t.meioDe("No hay otros jugadores en linea", 0, W, listY + 24, TEXT_MUTED, 0.70f, false);
                } else {
                    int rowY = listY;
                    for (String pName : online) {
                        if (rowY + 22 > sheetY + sheetH - 20) break;
                        t.arred(8, rowY, W - 16, 20, 5, INPUT_BG);
                        t.arred(12, rowY + 3, 14, 14, 7, getAvatarColor(pName));
                        String init = pName.substring(0, 1).toUpperCase(Locale.ROOT);
                        t.meioDe(init, 12, 14, rowY + 6, 0xFFFFFFFF, 0.64f, true);
                        t.texto("@" + pName, 30, rowY + 6, TEXT_WHITE, 0.72f, true);
                        t.texto("Chat >", W - 40, rowY + 6, ACCENT_LIGHT_GREEN, 0.64f, false);
                        zona(8, rowY, W - 16, 20, () -> { clique(); startNewChatWith(pName); });
                        rowY += 23;
                    }
                }
            }
        }

        // Close
        t.meioDe("Cerrar", 0, W, sheetY + sheetH - 13, TEXT_MUTED, 0.66f, false);
        zona(W / 2 - 35, sheetY + sheetH - 17, 70, 17, () -> {
            clique();
            showNewChatSheet = false;
            newChatSheetMola.ir(0f);
        });
    }

    private void renderCreateGroupSubTab(int sheetY, int sheetH) {
        // Group Name input
        t.texto("Nombre del grupo:", 8, sheetY + 39, TEXT_MUTED, 0.56f, false);
        t.arred(8, sheetY + 48, W - 16, 17, 4, INPUT_BG);
        groupNameInput.desenhar(t, 12, sheetY + 52, W - 24, 11, "Ej: Escuadron Minero...", TEXT_WHITE, 0);
        zona(8, sheetY + 48, W - 16, 17, () -> {
            groupMemberInput.foco(false);
            groupNameInput.foco(true);
            groupNameInput.tocar(t, mx);
        });

        // Add member manually by username
        t.arred(8, sheetY + 69, W - 52, 16, 4, INPUT_BG);
        groupMemberInput.desenhar(t, 12, sheetY + 73, W - 60, 10, "Agregar @usuario...", TEXT_WHITE, 0);
        zona(8, sheetY + 69, W - 52, 16, () -> {
            groupNameInput.foco(false);
            groupMemberInput.foco(true);
            groupMemberInput.tocar(t, mx);
        });

        t.arred(W - 40, sheetY + 69, 32, 16, 4, ACCENT_BLUE);
        t.meioDe("+ Add", W - 40, 32, sheetY + 73, 0xFF04101A, 0.52f, true);
        zona(W - 40, sheetY + 69, 32, 16, this::addDraftMemberFromInput);

        // Candidate list (online players + contacts + already drafted)
        LinkedHashSet<String> candidates = new LinkedHashSet<>(draftGroupMembers);
        candidates.addAll(getOnlineOtherPlayers());
        for (String c : ChatClientCache.getContacts()) {
            if (!c.equalsIgnoreCase("PeraBot")) candidates.add(c);
        }

        int rowY = sheetY + 90;
        int maxRowY = sheetY + sheetH - 44;
        if (candidates.isEmpty()) {
            t.meioDe("Escribe @usuario arriba para agregar", 8, W - 16, rowY + 12, TEXT_MUTED, 0.58f, false);
        } else {
            for (String cand : candidates) {
                if (rowY + 16 > maxRowY) break;
                boolean picked = containsIgnoreCase(draftGroupMembers, cand);
                t.arred(8, rowY, W - 16, 15, 4, picked ? 0xFF15293A : CARD_BG);
                t.contorno(8, rowY, W - 16, 15, 4, picked ? ACCENT_BLUE : DIVIDER);
                t.texto("@" + cand, 14, rowY + 4, picked ? TEXT_WHITE : TEXT_SECONDARY, 0.62f, picked);
                t.texto(picked ? "[OK]" : "[+]", W - 28, rowY + 4, picked ? ACCENT_BLUE : TEXT_MUTED, 0.56f, true);
                final String target = cand;
                zona(8, rowY, W - 16, 15, () -> {
                    clique();
                    toggleDraftMember(target);
                });
                rowY += 17;
            }
        }

        // Create Group Button
        int btnY = sheetY + sheetH - 38;
        String cleanName = groupNameInput.texto().trim();
        boolean valid = cleanName.length() >= 2;
        t.arred(8, btnY, W - 16, 19, 6, valid ? ACCENT_BLUE : INPUT_BG);
        String lbl = "Crear Grupo (" + (draftGroupMembers.size() + 1) + " miembros)";
        t.meioDe(lbl, 8, W - 16, btnY + 6, valid ? 0xFF04101A : TEXT_MUTED, 0.64f, true);
        if (valid) {
            zona(8, btnY, W - 16, 19, this::doCreateGroup);
        }
    }

    // =========================================================================
    // MODAL: GROUP INFO (MEMBERS, INVITE, LEAVE)
    // =========================================================================

    private void renderGroupInfoSheet() {
        if (!showGroupInfoSheet && groupInfoMola.get() <= 0.01f) return;
        ChatConversation conv = ChatClientCache.getConversation(activeConvId);
        if (conv == null || !conv.isGroup()) {
            showGroupInfoSheet = false;
            groupInfoMola.ir(0f);
            return;
        }

        int sheetH = 185;
        int sheetY = folha(groupInfoMola, W, sheetH, HEADER_BG, () -> {
            showGroupInfoSheet = false;
            groupInfoMola.ir(0f);
        });
        if (sheetY == Integer.MIN_VALUE) return;

        t.meioDe(conv.title, 0, W, sheetY + 7, TEXT_WHITE, 0.88f, true);
        t.meioDe(conv.participants.size() + " miembros en el grupo", 0, W, sheetY + 18, ACCENT_BLUE, 0.58f, false);

        // Add member input
        t.arred(8, sheetY + 30, W - 58, 17, 4, INPUT_BG);
        groupMemberInput.desenhar(t, 12, sheetY + 34, W - 66, 11, "Invitar @usuario...", TEXT_WHITE, 0);
        zona(8, sheetY + 30, W - 58, 17, () -> {
            groupMemberInput.foco(true);
            groupMemberInput.tocar(t, mx);
        });

        t.arred(W - 46, sheetY + 30, 38, 17, 4, ACCENT_BLUE);
        t.meioDe("Invitar", W - 46, 38, sheetY + 34, 0xFF04101A, 0.54f, true);
        zona(W - 46, sheetY + 30, 38, 17, this::doAddMemberToActiveGroup);

        // Members list
        int rowY = sheetY + 52;
        int maxY = sheetY + sheetH - 42;
        for (String member : conv.participants) {
            if (rowY + 16 > maxY) break;
            boolean isOwner = member.equalsIgnoreCase(conv.owner);
            t.arred(8, rowY, W - 16, 15, 4, CARD_BG);
            t.texto("@" + member, 14, rowY + 4, TEXT_WHITE, 0.64f, isOwner);
            if (isOwner) {
                t.texto("Admin", W - 36, rowY + 4, ACCENT_AMBER, 0.54f, true);
            }
            rowY += 17;
        }

        // Leave Group Button
        int leaveY = sheetY + sheetH - 38;
        t.arred(8, leaveY, W - 16, 18, 6, 0x33EF4444);
        t.contorno(8, leaveY, W - 16, 18, 6, ACCENT_RED);
        t.meioDe("Salir del Grupo", 8, W - 16, leaveY + 5, ACCENT_RED, 0.64f, true);
        zona(8, leaveY, W - 16, 18, () -> {
            clique();
            BridgeNetworking.sendToServer(ChatActionPacket.leaveGroup(conv.id));
            showGroupInfoSheet = false;
            groupInfoMola.ir(0f);
            activeConvId = null;
            activeRecipient = null;
        });

        t.meioDe("Cerrar", 0, W, sheetY + sheetH - 13, TEXT_MUTED, 0.64f, false);
        zona(W / 2 - 35, sheetY + sheetH - 17, 70, 17, () -> {
            clique();
            showGroupInfoSheet = false;
            groupInfoMola.ir(0f);
        });
    }

    // =========================================================================
    // MODAL: PERACASH, TONE & PHOTO SHEETS (ZERO EMOJIS)
    // =========================================================================

    private void renderPeraCashSheet() {
        if (!showPeraCashSheet && cashSheetMola.get() <= 0.01f) return;
        int sheetH = 135;
        int sheetY = folha(cashSheetMola, W, sheetH, HEADER_BG, () -> {
            showPeraCashSheet = false;
            cashSheetMola.ir(0f);
        });
        if (sheetY == Integer.MIN_VALUE) return;

        t.meioDe("Enviar PeraCash", 0, W, sheetY + 8, ACCENT_LIGHT_GREEN, 0.90f, true);
        t.meioDe("Transferir a @" + activeRecipient, 0, W, sheetY + 18, TEXT_MUTED, 0.66f, false);

        int[] amounts = {5, 20, 50, 100};
        for (int i = 0; i < amounts.length; i++) {
            int btnX = 8 + i * ((W - 16) / 4);
            int btnW = ((W - 16) / 4) - 3;
            int a = amounts[i];
            boolean sel = (selectedCashAmount == a);
            t.arred(btnX, sheetY + 30, btnW, 18, 5, sel ? ACCENT_GREEN : INPUT_BG);
            t.meioDe("$" + a, btnX, btnW, sheetY + 35, 0xFFFFFFFF, 0.74f, true);
            int finalA = a;
            zona(btnX, sheetY + 30, btnW, 18, () -> { clique(); selectedCashAmount = finalA; });
        }

        t.texto("Concepto:", 8, sheetY + 54, TEXT_MUTED, 0.66f, false);
        t.arred(8, sheetY + 64, W - 16, 20, 5, INPUT_BG);
        this.cashNoteInput.desenhar(t, 12, sheetY + 69, W - 24, 12, "Ej: Pago de items...", 0xFFFFFFFF, 0);
        zona(8, sheetY + 64, W - 16, 20, () -> {
            cashNoteInput.foco(true);
            cashNoteInput.tocar(t, mx);
        });

        t.arred(8, sheetY + 90, W - 16, 22, 6, ACCENT_LIGHT_GREEN);
        t.meioDe("Transferir $" + selectedCashAmount, 8, W - 16, sheetY + 96, 0xFF041008, 0.80f, true);
        zona(8, sheetY + 90, W - 16, 22, this::doSendPeraCash);

        t.meioDe("Cancelar", 0, W, sheetY + 118, TEXT_MUTED, 0.68f, false);
        zona(W / 2 - 35, sheetY + 114, 70, 18, () -> {
            clique();
            showPeraCashSheet = false;
            cashSheetMola.ir(0f);
        });
    }

    private void renderToneSheet() {
        if (!showToneSheet && toneSheetMola.get() <= 0.01f) return;
        int sheetH = 165;
        int sheetY = folha(toneSheetMola, W, sheetH, HEADER_BG, () -> {
            showToneSheet = false;
            toneSheetMola.ir(0f);
        });
        if (sheetY == Integer.MIN_VALUE) return;

        t.meioDe("Tono de Notificaciones", 0, W, sheetY + 8, ACCENT_LIGHT_GREEN, 0.88f, true);
        t.meioDe("Sonido para chats, grupos y avisos", 0, W, sheetY + 18, TEXT_MUTED, 0.62f, false);

        int optY = sheetY + 32;
        NotificationTone current = ChatClientCache.getActiveTone();
        for (NotificationTone tone : NotificationTone.values()) {
            boolean sel = (current == tone);
            t.arred(8, optY, W - 16, 20, 5, sel ? INPUT_BG : CARD_BG);
            t.contorno(8, optY, W - 16, 20, 5, sel ? ACCENT_LIGHT_GREEN : DIVIDER);
            t.texto((sel ? "[*] " : "[ ] ") + tone.label, 14, optY + 5, sel ? TEXT_WHITE : TEXT_MUTED, 0.70f, sel);
            t.texto("Probar", W - 38, optY + 6, ACCENT_LIGHT_GREEN, 0.62f, false);
            zona(8, optY, W - 16, 20, () -> {
                clique();
                ChatClientCache.setActiveTone(tone);
                ChatClientCache.playNotificationSound();
                DynamicIslandHud.toast("TONO", tone.label, "Tono actualizado", ACCENT_LIGHT_GREEN, 60);
            });
            optY += 23;
        }

        t.meioDe("Listo", 0, W, sheetY + sheetH - 14, ACCENT_LIGHT_GREEN, 0.72f, true);
        zona(W / 2 - 35, sheetY + sheetH - 18, 70, 18, () -> {
            clique();
            showToneSheet = false;
            toneSheetMola.ir(0f);
        });
    }

    private void renderPhotoSheet() {
        if (!showPhotoSheet && photoSheetMola.get() <= 0.01f) return;
        int sheetH = 175;
        int sheetY = folha(photoSheetMola, W, sheetH, HEADER_BG, () -> {
            showPhotoSheet = false;
            photoSheetMola.ir(0f);
        });
        if (sheetY == Integer.MIN_VALUE) return;

        t.meioDe("Enviar Foto", 0, W, sheetY + 8, ACCENT_LIGHT_GREEN, 0.88f, true);

        t.arred(8, sheetY + 22, W - 16, 22, 6, ACCENT_GREEN);
        t.meioDe("Tomar Foto con la Camara", 8, W - 16, sheetY + 28, 0xFFFFFFFF, 0.74f, true);
        zona(8, sheetY + 22, W - 16, 22, () -> {
            clique();
            showPhotoSheet = false;
            photoSheetMola.ir(0f);
            Minecraft mc = Minecraft.getInstance();
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.2F));
            Visor.fotografar((NativeImage img) -> Galeria.salvar(img, (String photoId) -> dispatchPhoto(photoId)));
        });

        List<String> photos = Galeria.fotos();
        int gridY = sheetY + 48;
        if (photos.isEmpty()) {
            t.meioDe("No hay fotos previas en tu carrete", 0, W, gridY + 20, TEXT_MUTED, 0.66f, false);
        } else {
            int thumbW = (W - 24) / 3;
            int thumbH = 42;
            for (int i = 0; i < Math.min(3, photos.size()); i++) {
                String photoId = photos.get(i);
                int pX = 8 + i * (thumbW + 4);
                t.arred(pX, gridY, thumbW, thumbH, 4, CARD_BG);
                t.recortar(pX, gridY, thumbW, thumbH);
                boolean drawn = Galeria.desenhar(t, photoId, pX, gridY, thumbW, thumbH, 0xFFFFFFFF);
                if (!drawn) {
                    Glifo.FOTO.desenhar(t, pX + thumbW / 2.0f - 5, gridY + thumbH / 2.0f - 5, 0.8f, TEXT_MUTED);
                }
                t.soltar();
                t.contorno(pX, gridY, thumbW, thumbH, 4, DIVIDER);
                zona(pX, gridY, thumbW, thumbH, () -> {
                    clique();
                    showPhotoSheet = false;
                    photoSheetMola.ir(0f);
                    dispatchPhoto(photoId);
                });
            }
        }

        t.meioDe("Cancelar", 0, W, sheetY + sheetH - 14, TEXT_MUTED, 0.68f, false);
        zona(W / 2 - 35, sheetY + sheetH - 18, 70, 18, () -> {
            clique();
            showPhotoSheet = false;
            photoSheetMola.ir(0f);
        });
    }

    // =========================================================================
    // ACTIONS & HELPERS
    // =========================================================================

    private void openConversation(ChatConversation c, String displayName) {
        this.activeConvId = c.id;
        this.activeRecipient = displayName;
        this.messageInput.foco(true);
        ChatClientCache.markLocallyRead(c.id);
        if (!c.isGroup() && !c.isAnnouncements()) {
            BridgeNetworking.sendToServer(ChatActionPacket.markRead(c.id));
        }
    }

    private void startNewChatWith(String username) {
        String myName = getMyName();
        this.activeConvId = ChatConversation.buildDirectId(myName, username);
        this.activeRecipient = username;
        ChatClientCache.getOrCreateLocalConversation(this.activeConvId, myName, username);
        this.showNewChatSheet = false;
        this.newChatSheetMola.ir(0f);
        this.messageInput.foco(true);
    }

    private void addDraftMemberFromInput() {
        String u = groupMemberInput.texto().trim().replace("@", "");
        if (!u.isEmpty() && !u.equalsIgnoreCase(getMyName()) && !u.equalsIgnoreCase("PeraBot")) {
            clique();
            if (!containsIgnoreCase(draftGroupMembers, u)) {
                draftGroupMembers.add(u);
            }
            groupMemberInput.texto("");
        }
    }

    private void doCreateGroup() {
        String name = groupNameInput.texto().trim();
        if (name.length() < 2) return;
        clique();
        List<String> members = new ArrayList<>(draftGroupMembers);
        BridgeNetworking.sendToServer(ChatActionPacket.createGroup(name, members));
        groupNameInput.texto("");
        groupMemberInput.texto("");
        draftGroupMembers.clear();
        showNewChatSheet = false;
        newChatSheetMola.ir(0f);
        listFilter = 0;
        DynamicIslandHud.toast("GRUPO", name, "Grupo creado", ACCENT_BLUE, 80);
    }

    private void doAddMemberToActiveGroup() {
        if (activeConvId == null) return;
        String u = groupMemberInput.texto().trim().replace("@", "");
        if (u.isEmpty()) return;
        clique();
        BridgeNetworking.sendToServer(ChatActionPacket.addMember(activeConvId, u));
        groupMemberInput.texto("");
    }

    private void doSendTextMessage() {
        String txt = messageInput.texto().trim();
        if (txt.isEmpty() || activeConvId == null) return;
        clique();
        String myName = getMyName();
        ChatConversation conv = ChatClientCache.getConversation(activeConvId);

        if (ChatConversation.ANNOUNCEMENTS_ID.equals(activeConvId) || (conv != null && conv.isAnnouncements())) {
            BridgeNetworking.sendToServer(SendChatMessagePacket.announcement(txt));
        } else if (conv != null && conv.isGroup()) {
            ChatMessage localMsg = new ChatMessage(null, myName, conv.id, txt, ChatMessage.Type.TEXT, 0, System.currentTimeMillis(), false);
            ChatClientCache.addLocalMessage(activeConvId, localMsg);
            BridgeNetworking.sendToServer(SendChatMessagePacket.text(conv.id, txt));
        } else if (activeRecipient != null) {
            ChatMessage localMsg = new ChatMessage(null, myName, activeRecipient, txt, ChatMessage.Type.TEXT, 0, System.currentTimeMillis(), false);
            ChatClientCache.addLocalMessage(activeConvId, localMsg);
            BridgeNetworking.sendToServer(SendChatMessagePacket.text(activeRecipient, txt));
        }
        messageInput.texto("");
        messageInput.foco(true);
    }

    private void dispatchPhoto(String photoId) {
        if (activeConvId == null) return;
        Minecraft mc = Minecraft.getInstance();
        String myName = getMyName();
        ChatConversation conv = ChatClientCache.getConversation(activeConvId);
        String target = (conv != null && conv.isGroup()) ? conv.id : activeRecipient;
        if (target == null) return;

        ChatMessage localMsg = new ChatMessage(null, myName, target, photoId, ChatMessage.Type.PHOTO, 0, System.currentTimeMillis(), false);
        ChatClientCache.addLocalMessage(activeConvId, localMsg);
        BridgeNetworking.sendToServer(SendChatMessagePacket.photo(target, photoId));
        mc.execute(() -> {
            ChatClientCache.playNotificationSound();
            DynamicIslandHud.toast("FOTO", "Foto Enviada", "Compartida en " + activeRecipient, ACCENT_LIGHT_GREEN, 75);
        });
    }

    private void doSendPeraCash() {
        if (activeRecipient == null || selectedCashAmount <= 0) return;
        clique();
        String myName = getMyName();
        String note = cashNoteInput.texto().trim();
        if (note.isEmpty()) note = "Transferencia PeraCash";

        ChatMessage localMsg = new ChatMessage(null, myName, activeRecipient, note, ChatMessage.Type.PERACASH, selectedCashAmount, System.currentTimeMillis(), false);
        ChatClientCache.addLocalMessage(activeConvId, localMsg);

        BridgeNetworking.sendToServer(SendChatMessagePacket.peraCash(activeRecipient, selectedCashAmount, note));
        cashNoteInput.texto("");
        showPeraCashSheet = false;
        cashSheetMola.ir(0f);
        messageInput.foco(true);
    }

    private String getMyName() {
        return Minecraft.getInstance().player != null ? Minecraft.getInstance().player.getGameProfile().getName() : "Yo";
    }

    private List<String> getOnlineOtherPlayers() {
        List<String> online = new ArrayList<>();
        String me = getMyName();
        if (Minecraft.getInstance().getConnection() != null) {
            for (PlayerInfo p : Minecraft.getInstance().getConnection().getOnlinePlayers()) {
                String pName = p.getProfile().getName();
                if (!pName.equalsIgnoreCase(me)) {
                    online.add(pName);
                }
            }
        }
        return online;
    }

    private boolean containsIgnoreCase(Set<String> set, String val) {
        for (String s : set) {
            if (s.equalsIgnoreCase(val)) return true;
        }
        return false;
    }

    private void toggleDraftMember(String name) {
        String found = null;
        for (String s : draftGroupMembers) {
            if (s.equalsIgnoreCase(name)) { found = s; break; }
        }
        if (found != null) draftGroupMembers.remove(found);
        else draftGroupMembers.add(name);
    }

    private String fitText(String text, int maxW, float scale) {
        if (text == null) return "";
        if (t.largura(text, scale) <= maxW) return text;
        String s = text;
        while (s.length() > 3 && t.largura(s + "..", scale) > maxW) {
            s = s.substring(0, s.length() - 1);
        }
        return s + "..";
    }

    private int getAvatarColor(String name) {
        if (name == null) return 0xFF00A884;
        int h = Math.abs(name.hashCode());
        int[] palette = {
                0xFF00A884,
                0xFF0A84FF,
                0xFF6366F1,
                0xFFA855F7,
                0xFFF59E0B,
                0xFFEC4899,
                0xFF14B8A6
        };
        return palette[h % palette.length];
    }
}
