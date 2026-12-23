package com.sammwy.retrocraftcinebloco.client.peraos;

import com.mojang.blaze3d.systems.RenderSystem;
import com.sammwy.retrocraftcinebloco.RetrocraftCineBlocoMod;
import com.sammwy.retrocraftcinebloco.call.CallModels;
import com.sammwy.retrocraftcinebloco.client.call.CallClientManager;
import com.sammwy.retrocraftcinebloco.client.call.CallIcons;
import de.maxhenkel.voicechat.gui.VoiceChatSettingsScreen;
import dev.cinebloco.client.peraos.AppComum;
import dev.cinebloco.client.peraos.Visor;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Native Apple iOS Phone & Live Video Calling Application for PeraOS (CineBloco).
 * Powered directly by Simple Voice Chat for full-duplex audio, 3D speakerphone,
 * multi-user conferences (Add Call), real WAV call recording, and CineBloco Visor/Selfie
 * for real-time live Video Calls.
 */
public class PeraPhoneApp extends AppComum {

    private static final ResourceLocation ICON = new ResourceLocation(RetrocraftCineBlocoMod.MOD_ID, "textures/peraos/app/telefone.png");

    // Apple iOS System Palette
    private static final int SYSTEM_BG = 0xFF000000;
    private static final int GROUP_BG = 0xFF1C1C1E;
    private static final int GROUP_BORDER = 0xFF2C2C2E;
    private static final int SHEET_BG = 0xFF3E3E42;
    private static final int SHEET_GLASS = 0xD82C2C30;
    private static final int ACCENT_GREEN = 0xFF30D158;
    private static final int ACCENT_RED = 0xFFFF3B30;
    private static final int ACCENT_BLUE = 0xFF0A84FF;
    private static final int ACCENT_CYAN = 0xFF2997FF;
    private static final int ACCENT_GOLD = 0xFFFFD60A;
    private static final int TEXT_PRIMARY = 0xFFFFFFFF;
    private static final int TEXT_SECONDARY = 0xFFAEAEB2;
    private static final int TEXT_TERTIARY = 0xFF636366;
    private static final int KEYPAD_BG = 0xFF2C2C2E;

    // Navigation Tabs: 0=Favoritos, 1=Recientes, 2=Contactos, 3=Teclado, 4=Audio
    private int activeTab = 2; // Default to Contacts so players can call/video-call immediately

    // Dialer keypad state
    private String dialedNumber = "";
    private int lastPressedKey = -1;
    private long lastKeyPressedTime = 0L;

    // Scroll state
    private int scrollY = 0;
    private int maxScroll = 0;
    private long lastSyncRequestTime = 0L;

    // Active-call / Incoming-call modal overlays
    private enum CallModal {
        NONE,
        DTMF_KEYPAD,
        ADD_CALL,
        CONTACTS,
        REMINDER,
        QUICK_MESSAGE
    }

    private CallModal activeModal = CallModal.NONE;
    private String dtmfBuffer = "";
    private boolean videoControlsExpanded = false;

    public PeraPhoneApp() {}

    @Override
    public String id() {
        return "telefone";
    }

    @Override
    public String nome() {
        return "Teléfono";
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
    public boolean telaCheia() {
        return CallClientManager.get().isInAnyCall();
    }

    @Override
    public void abriu() {
        super.abriu();
        this.scrollY = 0;
        this.activeModal = CallModal.NONE;
        this.dtmfBuffer = "";
        this.videoControlsExpanded = false;
        CallClientManager.get().consumeAutoOpenPhone();
        requestContactsSync(true);
    }

    @Override
    public void fechou() {
        super.fechou();
        // Keep voice call running in background, but safely restore camera if selfie was open
        CallClientManager.get().safeStopSelfie();
    }

    @Override
    public boolean voltar() {
        if (activeModal != CallModal.NONE) {
            activeModal = CallModal.NONE;
            scrollY = 0;
            return true;
        }
        if (videoControlsExpanded) {
            videoControlsExpanded = false;
            return true;
        }
        if (CallClientManager.get().isInAnyCall()) {
            return super.voltar();
        }
        if (activeTab != 2) {
            switchTab(2);
            return true;
        }
        return super.voltar();
    }

    @Override
    public boolean rolou(int mx, int my, double delta) {
        if (maxScroll > 0) {
            scrollY = Math.max(0, Math.min(maxScroll, scrollY - (int) (delta * 16)));
            return true;
        }
        return super.rolou(mx, my, delta);
    }

    private void switchTab(int index) {
        if (this.activeTab != index) {
            clique();
            this.activeTab = index;
            this.scrollY = 0;
        }
    }

    private void requestContactsSync(boolean force) {
        long now = Util.getMillis();
        if (force || now - lastSyncRequestTime > 4000L) {
            lastSyncRequestTime = now;
            CallClientManager.get().requestSync();
        }
    }

    @Override
    protected void quadro(float partialTick) {
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        requestContactsSync(false);

        CallClientManager mgr = CallClientManager.get();

        // 1. Incoming Call Screen (Image 2: Purple-to-Black iOS Glow)
        if (mgr.isIncoming()) {
            drawIncomingCallScreen(mgr);
            return;
        }

        // 2. Active or Outgoing Call Screen (Image 1 Right + Live Video Call Mode)
        if (mgr.isInActiveCall() || mgr.isOutgoing()) {
            CallModels.CallSessionView view = mgr.getView();
            boolean inVideoMode = mgr.isLocalVideoEnabled() || (view != null && view.anyVideoActive());
            if (inVideoMode) {
                drawVideoCallScreen(mgr);
            } else {
                drawActiveAudioCallScreen(mgr);
            }
            return;
        }

        // Reset in-call modals once idle
        if (activeModal != CallModal.NONE) {
            activeModal = CallModal.NONE;
            videoControlsExpanded = false;
            dtmfBuffer = "";
        }

        // 3. Regular iOS Phone App Tabs
        int pad = tablet() ? 12 : 6;
        int topY = Y0 + 2;
        int tabBarH = 28;
        int bottomY = telaH - tabBarH;
        int contentH = bottomY - topY;

        // Show brief ended-call toast pill if a call just ended
        String endedMsg = mgr.getLastEndedBanner();
        if (!endedMsg.isEmpty()) {
            t.arred(pad, topY, W - pad * 2, 16, 8, 0xCC3A1818);
            t.contorno(pad, topY, W - pad * 2, 16, 8, 0x88FF453A);
            t.meioDe(endedMsg, pad, W - pad * 2, topY + 4, 0xFFFF8A80, 0.56f, true);
            topY += 20;
            contentH -= 20;
        }

        switch (activeTab) {
            case 0 -> drawFavoritesTab(pad, topY, contentH);
            case 1 -> drawRecentsTab(pad, topY, contentH);
            case 2 -> drawContactsTab(pad, topY, contentH);
            case 3 -> drawKeypadTab(pad, topY, contentH);
            default -> drawAudioTab(pad, topY, contentH);
        }

        drawTabBar(tabBarH);
    }

    // =========================================================================
    // IMAGE 2: INCOMING CALL SCREEN (iOS Purple-to-Black Gradient)
    // =========================================================================

    private void drawIncomingCallScreen(CallClientManager mgr) {
        CallModels.CallSessionView view = mgr.getView();
        String callerName = (view != null && !view.initiatorName().isEmpty()) ? view.initiatorName() : "Desconocido";
        String callerNum = (view != null && !view.initiatorNumber().isEmpty()) ? view.initiatorNumber() : "";
        boolean isVideoInvite = view != null && view.videoCall();
        boolean silenced = mgr.isRingtoneSilenced();

        // Smooth iOS Purple -> Deep Violet -> Pure Black Gradient (matching Image 2!)
        CallIcons.drawVerticalGradient(t, 0, 0, W, telaH, 0xFF5A189A, 0xFF1F073B, 0xFF000000, 0.42f);

        // Top subtle badge ("Simple VC" / "Videollamada")
        int y = Y0 + (tablet() ? 14 : 22);
        String topBadge = isVideoInvite ? "Videollamada · Simple VC" : "Simple VC · móvil";
        t.meioDe(topBadge, 0, W, y, 0xFFD8C6F2, 0.58f, false);
        y += 14;

        // Large bold white caller name (matching "Adam" in Image 2!)
        String displayCaller = t.cabe(callerName, W - 16, 1.30f);
        t.meioDe(displayCaller, 0, W, y, TEXT_PRIMARY, 1.30f, true);
        y += 22;

        // Caller phone number subtly underneath
        if (!callerNum.isEmpty()) {
            t.meioDe(callerNum, 0, W, y, 0xFFAFA2C8, 0.60f, false);
            y += 14;
        }

        // Subtle status pill (silenced or incoming video indicator)
        if (silenced) {
            int pillW = 84;
            int px = (W - pillW) / 2;
            t.arred(px, y + 4, pillW, 14, 7, 0x55FFFFFF);
            t.meioDe("Timbre silenciado", px, pillW, y + 7, 0xFFFFFFFF, 0.50f, false);
        } else if (isVideoInvite) {
            int pillW = 86;
            int px = (W - pillW) / 2;
            t.arred(px, y + 4, pillW, 14, 7, 0x4430D158);
            t.contorno(px, y + 4, pillW, 14, 7, 0x8830D158);
            t.meioDe("Cámara entrante", px, pillW, y + 7, 0xFF7BFF9E, 0.50f, true);
        }

        // If a modal sheet (Reminder or Quick Message) is open, render it over the lower half
        if (activeModal == CallModal.REMINDER) {
            drawReminderSheet(mgr, view != null ? view.initiatorId() : null, callerName, true);
            return;
        }
        if (activeModal == CallModal.QUICK_MESSAGE) {
            drawQuickMessageSheet(mgr, view != null ? view.initiatorId() : null, callerName);
            return;
        }

        // Middle Action Row (matching Image 2's Remind Me + Message + Video Camera + Silent)
        int actionY = telaH - (tablet() ? 98 : 114);
        int smallD = 24;
        int pad = tablet() ? 38 : 8;
        int span = W - pad * 2;
        int step = span / 4;

        // 1. Remind Me (Recordar)
        int x0 = pad + step * 0 + (step - smallD) / 2;
        drawIncomingMiniBtn(x0, actionY, smallD, "Recordar", false, (cx, cy, col) -> CallIcons.drawReminderIcon(t, cx, cy, col), () -> {
            clique();
            activeModal = CallModal.REMINDER;
        });

        // 2. Video Camera (Contestar con Videollamada!)
        int x1 = pad + step * 1 + (step - smallD) / 2;
        drawIncomingMiniBtn(x1, actionY, smallD, "Cámara", isVideoInvite, (cx, cy, col) -> CallIcons.drawVideoCameraIcon(t, cx, cy, col, isVideoInvite, false), () -> {
            clique();
            mgr.answer(true);
            aviso("Videollamada conectada");
        });

        // 3. Message (Mensaje rápido a PeraChat)
        int x2 = pad + step * 2 + (step - smallD) / 2;
        drawIncomingMiniBtn(x2, actionY, smallD, "Mensaje", false, (cx, cy, col) -> CallIcons.drawMessageIcon(t, cx, cy, col), () -> {
            clique();
            activeModal = CallModal.QUICK_MESSAGE;
        });

        // 4. Silent (Silenciar timbre)
        int x3 = pad + step * 3 + (step - smallD) / 2;
        drawIncomingMiniBtn(x3, actionY, smallD, "Silenciar", silenced, (cx, cy, col) -> CallIcons.drawSilentBellIcon(t, cx, cy, col, true), () -> {
            clique();
            mgr.toggleSilentRingtone();
        });

        // Bottom Large Decline (Red) & Accept (Green) Circular Buttons (matching Image 2 Left!)
        int btnD = tablet() ? 38 : 36;
        int btnY = telaH - (tablet() ? 52 : 62);
        int declineX = tablet() ? (W / 3 - btnD / 2) : 22;
        int acceptX = tablet() ? ((2 * W) / 3 - btnD / 2) : (W - 22 - btnD);

        // Decline Button (Red circle + white hangup handset + "Rechazar")
        t.arred(declineX, btnY, btnD, btnD, btnD / 2, ACCENT_RED);
        CallIcons.drawPhoneHandset(t, declineX + btnD / 2, btnY + btnD / 2, TEXT_PRIMARY, true);
        t.meioDe("Rechazar", declineX - 10, btnD + 20, btnY + btnD + 4, 0xFFDDDDDD, 0.54f, false);
        zona(declineX, btnY, btnD, btnD, () -> {
            clique();
            mgr.decline("Llamada rechazada");
        });

        // Accept Button (Green circle + white handset + "Aceptar")
        t.arred(acceptX, btnY, btnD, btnD, btnD / 2, ACCENT_GREEN);
        CallIcons.drawPhoneHandset(t, acceptX + btnD / 2, btnY + btnD / 2, TEXT_PRIMARY, false);
        t.meioDe("Aceptar", acceptX - 10, btnD + 20, btnY + btnD + 4, 0xFFDDDDDD, 0.54f, false);
        zona(acceptX, btnY, btnD, btnD, () -> {
            clique();
            mgr.answer(isVideoInvite);
        });
    }

    @FunctionalInterface
    private interface IconPainter {
        void draw(int cx, int cy, int color);
    }

    private void drawIncomingMiniBtn(int x, int y, int d, String label, boolean highlighted, IconPainter painter, Runnable onClick) {
        int bg = highlighted ? 0xEEFFFFFF : 0x38FFFFFF;
        int iconCol = highlighted ? 0xFF1A0830 : TEXT_PRIMARY;
        t.arred(x, y, d, d, d / 2, bg);
        t.contorno(x, y, d, d, d / 2, 0x33FFFFFF);
        painter.draw(x + d / 2, y + d / 2, iconCol);
        t.meioDe(label, x - 8, d + 16, y + d + 4, 0xFFDCDCDC, 0.46f, false);
        zona(x - 2, y - 2, d + 4, d + 14, onClick);
    }

    // =========================================================================
    // IMAGE 1 (RIGHT): ACTIVE CALL SCREEN (Audio Mode + 3x3 Dark-Gray Sheet)
    // =========================================================================

    private void drawActiveAudioCallScreen(CallClientManager mgr) {
        CallModels.CallSessionView view = mgr.getView();
        UUID selfId = mgr.getSelfId();
        String displayName = view != null ? view.getDisplayName(selfId) : "Desconocido";
        String displayNumber = view != null ? view.getDisplayNumber(selfId) : "";
        String timerStr = mgr.getFormattedTimer();

        // Deep charcoal gradient backdrop (matching Image 1 Right)
        CallIcons.drawVerticalGradient(t, 0, 0, W, telaH, 0xFF222225, 0xFF18181A, 0xFF101012, 0.45f);

        // Subtle dark silhouette watermark behind the top header (matching Image 1 Right!)
        CallIcons.drawUserSilhouette(t, W / 2, Y0 + (tablet() ? 38 : 54), tablet() ? 30 : 40, 0x45000000);

        // Top Header: Username, Blue Phone Number, HH : MM : SS Duration
        int y = Y0 + (tablet() ? 6 : 16);
        String nameFitted = t.cabe(displayName, W - 16, 1.05f);
        t.meioDe(nameFitted, 0, W, y, TEXT_PRIMARY, 1.05f, true);
        y += 15;

        if (!displayNumber.isEmpty()) {
            t.meioDe(displayNumber, 0, W, y, ACCENT_CYAN, 0.58f, false);
            y += 14;
        }

        // Crisp HH : MM : SS duration timer (matching "00 : 10 : 45" in Image 1 Right!)
        t.meioDe(timerStr, 0, W, y, TEXT_PRIMARY, 1.02f, false);
        y += 16;

        // Live status badge (REC indicator or Simple VC live voice indicator)
        if (mgr.getRecorder().isRecording()) {
            String recDur = formatShortMmSs(mgr.getRecorder().getDurationMs());
            int pillW = 68;
            int px = (W - pillW) / 2;
            t.arred(px, y, pillW, 12, 6, 0x55FF3B30);
            t.arred(px + 6, y + 4, 4, 4, 2, 0xFFFF3B30);
            t.texto("REC " + recDur, px + 14, y + 3, 0xFFFFB4AE, 0.50f);
        } else {
            CallModels.ParticipantInfo peer = view != null ? view.getPrimaryPeer(selfId) : null;
            boolean speaking = peer != null && mgr.isPeerSpeaking(peer.id());
            if (speaking) {
                int pillW = 76;
                int px = (W - pillW) / 2;
                t.arred(px, y, pillW, 12, 6, 0x3330D158);
                t.arred(px + 6, y + 4, 4, 4, 2, ACCENT_GREEN);
                t.texto("Simple VC", px + 14, y + 3, 0xFF8CFFAD, 0.50f);
            }
        }

        // Handle active modal overlays (DTMF Keypad, Add Call, Contacts, Reminder)
        if (activeModal != CallModal.NONE) {
            drawInCallModalOverlay(mgr, displayName);
            return;
        }

        // Lower Dark-Gray Rounded Control Sheet (EXACTLY matching Image 1 Right!)
        int sheetPadX = tablet() ? 42 : 5;
        int sheetY = tablet() ? (Y0 + 62) : (Y0 + 82);
        int sheetW = W - sheetPadX * 2;
        int sheetH = telaH - sheetY - 6;

        drawControlGridSheet(mgr, sheetPadX, sheetY, sheetW, sheetH, SHEET_BG, false);
    }

    /**
     * Renders the iconic Image 1 Right 3x3 control panel:
     * Row 1: Mute | Keypad | Speaker
     * Row 2: Video call | Add call | Contacts
     * Row 3: Record | [Red End Call] | Reminder
     */
    private void drawControlGridSheet(CallClientManager mgr, int sx, int sy, int sw, int sh, int bgCol, boolean showCloseBtn) {
        t.arred(sx, sy, sw, sh, 16, bgCol);
        t.contorno(sx, sy, sw, sh, 16, 0x22FFFFFF);

        int topOffset = 10;
        if (showCloseBtn) {
            // Pull handle / Close pill at top when expanded over Video Call
            int hW = 28;
            t.arred(sx + (sw - hW) / 2, sy + 5, hW, 3, 1, 0x77FFFFFF);
            zona(sx + (sw - 60) / 2, sy, 60, 14, () -> {
                clique();
                videoControlsExpanded = false;
            });
            topOffset = 16;
        }

        int usableH = sh - topOffset - 6;
        int rowH = usableH / 3;
        int colW = sw / 3;

        boolean isMuted = mgr.isLocalMuted();
        boolean isSpeaker = mgr.isLocalSpeaker();
        boolean isVideo = mgr.isLocalVideoEnabled();
        boolean isRecording = mgr.getRecorder().isRecording();

        // --- ROW 1: Mute | Keypad | Speaker ---
        int r1Cy = sy + topOffset + rowH / 2 - 4;
        drawSheetGridAction(sx + 0 * colW, r1Cy, colW, "Silenciar", isMuted, ACCENT_CYAN,
                (cx, cy, col) -> CallIcons.drawMicIcon(t, cx, cy, col, true),
                () -> {
                    clique();
                    mgr.toggleMute();
                });

        drawSheetGridAction(sx + 1 * colW, r1Cy, colW, "Teclado", activeModal == CallModal.DTMF_KEYPAD, ACCENT_CYAN,
                (cx, cy, col) -> CallIcons.drawKeypadIcon(t, cx, cy, col),
                () -> {
                    clique();
                    activeModal = CallModal.DTMF_KEYPAD;
                    scrollY = 0;
                });

        drawSheetGridAction(sx + 2 * colW, r1Cy, colW, "Altavoz", isSpeaker, ACCENT_GREEN,
                (cx, cy, col) -> CallIcons.drawSpeakerIcon(t, cx, cy, col, isSpeaker),
                () -> {
                    clique();
                    mgr.toggleSpeaker();
                });

        // --- ROW 2: Video call | Add call | Contacts ---
        int r2Cy = sy + topOffset + rowH + rowH / 2 - 4;
        drawSheetGridAction(sx + 0 * colW, r2Cy, colW, "Videollamada", isVideo, ACCENT_GREEN,
                (cx, cy, col) -> CallIcons.drawVideoCameraIcon(t, cx, cy, col, isVideo, false),
                () -> {
                    clique();
                    mgr.toggleVideo();
                    if (mgr.isLocalVideoEnabled()) {
                        videoControlsExpanded = false;
                    }
                });

        drawSheetGridAction(sx + 1 * colW, r2Cy, colW, "Añadir", activeModal == CallModal.ADD_CALL, ACCENT_BLUE,
                (cx, cy, col) -> CallIcons.drawAddCallIcon(t, cx, cy, col),
                () -> {
                    clique();
                    activeModal = CallModal.ADD_CALL;
                    scrollY = 0;
                });

        drawSheetGridAction(sx + 2 * colW, r2Cy, colW, "Contactos", activeModal == CallModal.CONTACTS, ACCENT_BLUE,
                (cx, cy, col) -> CallIcons.drawContactsIcon(t, cx, cy, col),
                () -> {
                    clique();
                    activeModal = CallModal.CONTACTS;
                    scrollY = 0;
                });

        // --- ROW 3: Record | [RED END CALL] | Reminder ---
        int r3Cy = sy + topOffset + rowH * 2 + rowH / 2 - 4;
        drawSheetGridAction(sx + 0 * colW, r3Cy, colW, isRecording ? "Grabando" : "Grabar", isRecording, ACCENT_RED,
                (cx, cy, col) -> CallIcons.drawRecordIcon(t, cx, cy, col, isRecording),
                () -> {
                    clique();
                    String res = mgr.toggleRecording();
                    if ("STARTED".equals(res)) {
                        aviso("Grabación iniciada");
                    } else if (res != null) {
                        aviso("Guardado: " + res);
                    } else {
                        avisoErro("Error al grabar audio");
                    }
                });

        // Center: Big Red End Call Button (matching Image 1 Right!)
        int endD = tablet() ? 34 : 32;
        int endCx = sx + colW + colW / 2;
        int endCy = r3Cy + 3;
        t.arred(endCx - endD / 2, endCy - endD / 2, endD, endD, endD / 2, ACCENT_RED);
        CallIcons.drawPhoneHandset(t, endCx, endCy, TEXT_PRIMARY, true);
        zona(endCx - endD / 2, endCy - endD / 2, endD, endD, () -> {
            clique();
            mgr.hangup();
        });

        drawSheetGridAction(sx + 2 * colW, r3Cy, colW, "Recordar", activeModal == CallModal.REMINDER, ACCENT_GOLD,
                (cx, cy, col) -> CallIcons.drawReminderIcon(t, cx, cy, col),
                () -> {
                    clique();
                    activeModal = CallModal.REMINDER;
                    scrollY = 0;
                });
    }

    private void drawSheetGridAction(int colX, int cy, int colW, String label, boolean active, int accentCol, IconPainter icon, Runnable onClick) {
        int cx = colX + colW / 2;
        int hitR = 16;

        if (active) {
            // Clean iOS active glow circle behind icon
            int pillBg = (accentCol & 0x00FFFFFF) | 0x38000000;
            t.arred(cx - 14, cy - 14, 28, 28, 14, pillBg);
            t.contorno(cx - 14, cy - 14, 28, 28, 14, accentCol);
        }

        int iconColor = active ? accentCol : 0xFFEAEAEA;
        icon.draw(cx, cy, iconColor);

        int labelCol = active ? accentCol : 0xFFD0D0D4;
        t.meioDe(label, colX, colW, cy + 14, labelCol, 0.46f, active);

        zona(cx - hitR, cy - hitR, hitR * 2, hitR * 2 + 8, onClick);
    }

    // =========================================================================
    // LIVE VIDEO CALL SCREEN (Full-bleed Remote Video + Local PiP Camera!)
    // =========================================================================

    private void drawVideoCallScreen(CallClientManager mgr) {
        // Tick live CineBloco Visor / Selfie camera capture & JPEG streaming
        mgr.tickVideoRender(W, telaH);

        CallModels.CallSessionView view = mgr.getView();
        UUID selfId = mgr.getSelfId();
        String peerName = view != null ? view.getDisplayName(selfId) : "Usuario";
        String timerStr = mgr.getFormattedTimer();

        CallClientManager.RemoteVideoStream remote = mgr.getPrimaryRemoteVideo();
        boolean localCamOn = mgr.isLocalVideoEnabled() && Visor.pronto();

        // 1. Main Fullscreen Video Canvas
        t.ret(0, 0, W, telaH, 0xFF0A0A0C);

        if (remote != null && remote.textureId != null) {
            // Remote peer's live video fullscreen!
            t.img(remote.textureId, 0, 0, W, telaH, W, telaH);
        } else if (localCamOn) {
            // Peer hasn't turned on camera yet -> show our own live camera fullscreen + peer status badge
            t.imgVirada(Visor.TEXTURA, 0, 0, W, telaH);
            // Subtle dark vignette at center with peer status
            int cardW = Math.min(W - 20, 126);
            int cardH = 34;
            int cx = (W - cardW) / 2;
            int cy = (telaH / 2) - 24;
            t.arred(cx, cy, cardW, cardH, 10, 0xAA101014);
            t.contorno(cx, cy, cardW, cardH, 10, 0x33FFFFFF);
            t.meioDe(t.cabe(peerName, cardW - 10, 0.70f), cx, cardW, cy + 6, TEXT_PRIMARY, 0.70f, true);
            String waitMsg = mgr.isOutgoing() ? "Esperando respuesta..." : "Cámara del contacto apagada";
            t.meioDe(waitMsg, cx, cardW, cy + 19, 0xFFCCCCCC, 0.48f, false);
        } else {
            // Remote video toggled on, waiting for first decoded JPEG frame
            CallIcons.drawVerticalGradient(t, 0, 0, W, telaH, 0xFF1F1F24, 0xFF121216, 0xFF08080A, 0.5f);
            CallIcons.drawUserSilhouette(t, W / 2, telaH / 2 - 20, 36, 0x44FFFFFF);
            t.meioDe("Conectando video de " + peerName + "...", 0, W, telaH / 2 + 24, TEXT_SECONDARY, 0.54f, false);
        }

        // 2. Top Translucent Header Overlay (Name, Duration HH : MM : SS, LIVE/REC Badge)
        t.ret(0, 0, W, Y0 + 34, 0x99000000);
        int topY = Y0 + 3;
        t.meioDe(t.cabe(peerName, W - 24, 0.85f), 0, W, topY, TEXT_PRIMARY, 0.85f, true);
        t.meioDe(timerStr, 0, W, topY + 13, 0xFFD8E8FF, 0.65f, false);

        // Live / Recording indicator pill on top-left
        if (mgr.getRecorder().isRecording()) {
            t.arred(6, topY + 2, 34, 11, 5, 0xCCFF3B30);
            t.meioDe("● REC", 6, 34, topY + 4, TEXT_PRIMARY, 0.44f, true);
        } else {
            t.arred(6, topY + 2, 32, 11, 5, 0x8830D158);
            t.meioDe("● VC", 6, 32, topY + 4, TEXT_PRIMARY, 0.44f, true);
        }

        // 3. Picture-in-Picture (PiP) Local Camera Preview in Top-Right (when remote video is fullscreen & local cam ON)
        if (remote != null && localCamOn) {
            int pipW = tablet() ? 66 : 44;
            int pipH = tablet() ? 52 : 62;
            int pipX = W - pipW - 6;
            int pipY = Y0 + 38;

            t.arred(pipX - 1, pipY - 1, pipW + 2, pipH + 2, 7, 0xAA000000);
            t.recortar(pipX, pipY, pipW, pipH);
            t.imgVirada(Visor.TEXTURA, pipX, pipY, pipW, pipH);
            t.soltar();
            t.contorno(pipX, pipY, pipW, pipH, 6, 0x88FFFFFF);

            // Mini camera mode tag ("Frontal" / "Trasera") - tap PiP to flip camera!
            t.arred(pipX + 3, pipY + pipH - 11, pipW - 6, 9, 4, 0xAA000000);
            t.meioDe(mgr.isFrontCamera() ? "Selfie" : "Mundo", pipX + 3, pipW - 6, pipY + pipH - 9, TEXT_PRIMARY, 0.40f, false);

            zona(pipX, pipY, pipW, pipH, () -> {
                clique();
                mgr.flipCamera();
                aviso(mgr.isFrontCamera() ? "Cámara frontal" : "Cámara trasera");
            });
        }

        // 4. Active Modal Overlay (DTMF / Add Call / Contacts / Reminder) over video
        if (activeModal != CallModal.NONE) {
            drawInCallModalOverlay(mgr, peerName);
            return;
        }

        // 5. Expanded Image-1 3x3 Control Sheet OR Compact Video Glass Dock
        if (videoControlsExpanded) {
            int sheetPadX = tablet() ? 42 : 5;
            int sheetY = tablet() ? (Y0 + 50) : (Y0 + 96);
            int sheetW = W - sheetPadX * 2;
            int sheetH = telaH - sheetY - 6;
            drawControlGridSheet(mgr, sheetPadX, sheetY, sheetW, sheetH, SHEET_GLASS, true);
            return;
        }

        // Compact Translucent Bottom Video Call Dock (5 buttons: Mute, Cam, Flip, More, End Call)
        int dockH = 44;
        int dockPad = tablet() ? 36 : 6;
        int dockW = W - dockPad * 2;
        int dockY = telaH - dockH - 8;

        t.arred(dockPad, dockY, dockW, dockH, 16, 0xCC18181C);
        t.contorno(dockPad, dockY, dockW, dockH, 16, 0x33FFFFFF);

        int btnD = 24;
        int colW = dockW / 5;
        int cy = dockY + dockH / 2 - 2;

        // 1. Mute
        boolean muted = mgr.isLocalMuted();
        drawVideoDockBtn(dockPad + 0 * colW, cy, colW, btnD, muted ? 0xFFFFFFFF : 0xFF3A3A3E, muted ? 0xFF000000 : TEXT_PRIMARY, "Voz",
                (x, y, c) -> CallIcons.drawMicIcon(t, x, y, c, muted),
                () -> { clique(); mgr.toggleMute(); });

        // 2. Camera Toggle
        boolean camOn = mgr.isLocalVideoEnabled();
        drawVideoDockBtn(dockPad + 1 * colW, cy, colW, btnD, camOn ? 0xFFFFFFFF : 0xFF3A3A3E, camOn ? 0xFF000000 : TEXT_PRIMARY, "Cámara",
                (x, y, c) -> CallIcons.drawVideoCameraIcon(t, x, y, c, camOn, !camOn),
                () -> { clique(); mgr.toggleVideo(); });

        // 3. Flip Camera (Selfie <-> Rear)
        drawVideoDockBtn(dockPad + 2 * colW, cy, colW, btnD, 0xFF3A3A3E, TEXT_PRIMARY, "Girar",
                (x, y, c) -> CallIcons.drawFlipCameraIcon(t, x, y, c),
                () -> {
                    clique();
                    mgr.flipCamera();
                    aviso(mgr.isFrontCamera() ? "Cámara frontal" : "Cámara trasera");
                });

        // 4. More (Expand full 3x3 sheet: Keypad, Speaker, Add call, Contacts, Record, Reminder)
        drawVideoDockBtn(dockPad + 3 * colW, cy, colW, btnD, 0xFF3A3A3E, TEXT_PRIMARY, "Más",
                (x, y, c) -> CallIcons.drawMoreDotsIcon(t, x, y, c),
                () -> {
                    clique();
                    videoControlsExpanded = true;
                });

        // 5. End Call (Red)
        drawVideoDockBtn(dockPad + 4 * colW, cy, colW, btnD, ACCENT_RED, TEXT_PRIMARY, "Colgar",
                (x, y, c) -> CallIcons.drawPhoneHandset(t, x, y, c, true),
                () -> { clique(); mgr.hangup(); });
    }

    private void drawVideoDockBtn(int colX, int cy, int colW, int d, int bg, int iconCol, String label, IconPainter icon, Runnable onClick) {
        int cx = colX + colW / 2;
        t.arred(cx - d / 2, cy - d / 2, d, d, d / 2, bg);
        icon.draw(cx, cy, iconCol);
        t.meioDe(label, colX, colW, cy + d / 2 + 2, 0xFFD8D8DC, 0.42f, false);
        zona(cx - d / 2 - 2, cy - d / 2 - 2, d + 4, d + 10, onClick);
    }

    // =========================================================================
    // IN-CALL MODALS (DTMF Keypad, Add Call, Contacts, Reminder, Quick Message)
    // =========================================================================

    private void drawInCallModalOverlay(CallClientManager mgr, String peerName) {
        int pad = tablet() ? 30 : 6;
        int sy = Y0 + (tablet() ? 40 : 64);
        int sw = W - pad * 2;
        int sh = telaH - sy - 6;

        switch (activeModal) {
            case DTMF_KEYPAD -> drawInCallDtmfSheet(mgr, pad, sy, sw, sh);
            case ADD_CALL -> drawInCallAddParticipantSheet(mgr, pad, sy, sw, sh);
            case CONTACTS -> drawInCallContactsSheet(mgr, pad, sy, sw, sh);
            case REMINDER -> {
                CallModels.ParticipantInfo peer = mgr.getView() != null ? mgr.getView().getPrimaryPeer(mgr.getSelfId()) : null;
                drawReminderSheet(mgr, peer != null ? peer.id() : null, peerName, false);
            }
            default -> activeModal = CallModal.NONE;
        }
    }

    private void drawInCallDtmfSheet(CallClientManager mgr, int sx, int sy, int sw, int sh) {
        t.arred(sx, sy, sw, sh, 16, 0xEE2C2C30);
        t.contorno(sx, sy, sw, sh, 16, 0x33FFFFFF);

        // Header + Back
        t.texto("Teclado DTMF", sx + 10, sy + 7, TEXT_SECONDARY, 0.56f);
        t.arred(sx + sw - 38, sy + 5, 32, 13, 6, 0xFF48484C);
        t.meioDe("Cerrar", sx + sw - 38, 32, sy + 8, TEXT_PRIMARY, 0.48f, true);
        zona(sx + sw - 40, sy + 3, 36, 17, () -> {
            clique();
            activeModal = CallModal.NONE;
        });

        // Typed DTMF digits bar
        int dispY = sy + 22;
        t.arred(sx + 8, dispY, sw - 16, 18, 6, 0xFF1C1C1E);
        String shown = dtmfBuffer.isEmpty() ? "Pulsa un dígito..." : dtmfBuffer;
        t.meioDe(t.cabe(shown, sw - 28, 0.78f), sx + 8, sw - 16, dispY + 5, dtmfBuffer.isEmpty() ? TEXT_TERTIARY : TEXT_PRIMARY, 0.78f, !dtmfBuffer.isEmpty());

        String[][] keys = {{"1", "2", "3"}, {"4", "5", "6"}, {"7", "8", "9"}, {"*", "0", "#"}};
        int gridY = dispY + 24;
        int colW = (sw - 16) / 3;
        int btnD = tablet() ? 24 : 24;
        int rowH = tablet() ? 26 : 29;
        long now = Util.getMillis();

        for (int r = 0; r < 4; r++) {
            for (int c = 0; c < 3; c++) {
                int idx = r * 3 + c;
                int kx = sx + 8 + c * colW + (colW - btnD) / 2;
                int ky = gridY + r * rowH;
                boolean pressed = (lastPressedKey == idx && now - lastKeyPressedTime < 150L);
                t.arred(kx, ky, btnD, btnD, btnD / 2, pressed ? 0xFF68686E : 0xFF444448);
                t.meioDe(keys[r][c], kx, btnD, ky + (btnD / 2) - 4, TEXT_PRIMARY, 0.80f, true);
                final String d = keys[r][c];
                final int keyIdx = idx;
                zona(kx, ky, btnD, btnD, () -> {
                    mgr.pressDtmf(d);
                    dtmfBuffer = dtmfBuffer.length() >= 18 ? (dtmfBuffer.substring(1) + d) : (dtmfBuffer + d);
                    lastPressedKey = keyIdx;
                    lastKeyPressedTime = Util.getMillis();
                });
            }
        }

        // Red End Call button at bottom
        int endD = 28;
        int endX = sx + (sw - endD) / 2;
        int endY = sy + sh - endD - 8;
        t.arred(endX, endY, endD, endD, endD / 2, ACCENT_RED);
        CallIcons.drawPhoneHandset(t, endX + endD / 2, endY + endD / 2, TEXT_PRIMARY, true);
        zona(endX, endY, endD, endD, () -> {
            clique();
            mgr.hangup();
        });
    }

    private void drawInCallAddParticipantSheet(CallClientManager mgr, int sx, int sy, int sw, int sh) {
        t.arred(sx, sy, sw, sh, 16, 0xEE2C2C30);
        t.contorno(sx, sy, sw, sh, 16, 0x33FFFFFF);

        t.texto("Añadir a la llamada", sx + 10, sy + 8, TEXT_PRIMARY, 0.62f);
        t.arred(sx + sw - 38, sy + 6, 32, 13, 6, 0xFF48484C);
        t.meioDe("Volver", sx + sw - 38, 32, sy + 9, TEXT_PRIMARY, 0.48f, true);
        zona(sx + sw - 40, sy + 4, 36, 17, () -> {
            clique();
            activeModal = CallModal.NONE;
            scrollY = 0;
        });

        CallModels.CallSessionView view = mgr.getView();
        int listTop = sy + 24;
        int listH = sh - 30;
        int y = listTop - scrollY;

        t.recortar(sx + 4, listTop, sw - 8, listH);
        cortarZonas(sx + 4, listTop, sw - 8, listH);

        // Current participants section
        if (view != null && !view.participants().isEmpty()) {
            t.texto("EN ESTA LLAMADA (" + view.participants().size() + ")", sx + 8, y, TEXT_SECONDARY, 0.48f);
            y += 10;
            for (CallModels.ParticipantInfo p : view.participants()) {
                t.arred(sx + 6, y, sw - 12, 20, 6, 0xFF1F1F23);
                String status = !p.accepted() ? "Llamando..." : (p.videoEnabled() ? "Video" : (p.muted() ? "Silenciado" : "En voz"));
                int stCol = !p.accepted() ? ACCENT_GOLD : (p.videoEnabled() ? ACCENT_GREEN : TEXT_SECONDARY);
                t.texto(t.cabe(p.name(), sw - 64, 0.58f), sx + 12, y + 6, TEXT_PRIMARY, 0.58f);
                t.meioDe(status, sx + sw - 54, 46, y + 6, stCol, 0.46f, true);
                y += 23;
            }
            y += 4;
        }

        // Available online players to invite
        t.texto("INVITAR PARTICIPANTE", sx + 8, y, TEXT_SECONDARY, 0.48f);
        y += 10;

        UUID selfId = mgr.getSelfId();
        List<CallModels.ContactEntry> candidates = new ArrayList<>();
        for (CallModels.ContactEntry c : mgr.getContacts()) {
            if (c.id().equals(selfId)) continue;
            boolean alreadyIn = view != null && view.findSelf(c.id()) != null;
            if (!alreadyIn) candidates.add(c);
        }

        if (candidates.isEmpty()) {
            t.arred(sx + 6, y, sw - 12, 28, 6, 0xFF1F1F23);
            t.meioDe("No hay otros jugadores disponibles.", sx + 6, sw - 12, y + 10, TEXT_TERTIARY, 0.50f, false);
            y += 32;
        } else {
            for (CallModels.ContactEntry c : candidates) {
                t.arred(sx + 6, y, sw - 12, 24, 6, 0xFF1F1F23);
                t.texto(t.cabe(c.name(), sw - 62, 0.60f), sx + 12, y + 4, TEXT_PRIMARY, 0.60f);
                t.texto(c.phoneNumber(), sx + 12, y + 14, ACCENT_CYAN, 0.46f);

                if (c.busy()) {
                    t.meioDe("Ocupado", sx + sw - 48, 38, y + 8, TEXT_TERTIARY, 0.46f, false);
                } else {
                    int bx = sx + sw - 46;
                    t.arred(bx, y + 4, 36, 16, 8, ACCENT_GREEN);
                    t.meioDe("Añadir", bx, 36, y + 8, TEXT_PRIMARY, 0.48f, true);
                    zona(bx, y + 4, 36, 16, () -> {
                        clique();
                        mgr.addParticipant(c.id());
                        aviso("Invitando a " + c.name() + "...");
                    });
                }
                y += 27;
            }
        }

        soltarZonas();
        t.soltar();
        maxScroll = Math.max(0, (y + scrollY) - listTop - listH);
    }

    private void drawInCallContactsSheet(CallClientManager mgr, int sx, int sy, int sw, int sh) {
        t.arred(sx, sy, sw, sh, 16, 0xEE2C2C30);
        t.contorno(sx, sy, sw, sh, 16, 0x33FFFFFF);

        t.texto("Contactos en línea", sx + 10, sy + 8, TEXT_PRIMARY, 0.62f);
        t.arred(sx + sw - 38, sy + 6, 32, 13, 6, 0xFF48484C);
        t.meioDe("Volver", sx + sw - 38, 32, sy + 9, TEXT_PRIMARY, 0.48f, true);
        zona(sx + sw - 40, sy + 4, 36, 17, () -> {
            clique();
            activeModal = CallModal.NONE;
            scrollY = 0;
        });

        int listTop = sy + 24;
        int listH = sh - 30;
        int y = listTop - scrollY;

        t.recortar(sx + 4, listTop, sw - 8, listH);
        cortarZonas(sx + 4, listTop, sw - 8, listH);

        UUID selfId = mgr.getSelfId();
        List<CallModels.ContactEntry> list = mgr.getContacts();
        if (list.isEmpty()) {
            t.meioDe("Sin contactos conectados.", sx + 6, sw - 12, y + 12, TEXT_TERTIARY, 0.54f, false);
            y += 28;
        } else {
            for (CallModels.ContactEntry c : list) {
                if (c.id().equals(selfId)) continue;
                t.arred(sx + 6, y, sw - 12, 26, 6, 0xFF1F1F23);
                t.arred(sx + 10, y + 5, 16, 16, 8, 0xFF3A3A3E);
                String init = !c.name().isEmpty() ? c.name().substring(0, 1).toUpperCase() : "?";
                t.meioDe(init, sx + 10, 16, y + 9, TEXT_PRIMARY, 0.56f, true);

                t.texto(t.cabe(c.name(), sw - 70, 0.60f), sx + 30, y + 4, TEXT_PRIMARY, 0.60f);
                t.texto(c.phoneNumber(), sx + 30, y + 15, ACCENT_CYAN, 0.48f);

                boolean isFav = mgr.getFavoriteIds().contains(c.id());
                int starX = sx + sw - 26;
                t.meioDe(isFav ? "★" : "☆", starX, 16, y + 7, isFav ? ACCENT_GOLD : TEXT_TERTIARY, 0.68f, isFav);
                zona(starX - 2, y + 2, 20, 22, () -> {
                    clique();
                    if (isFav) mgr.getFavoriteIds().remove(c.id());
                    else mgr.getFavoriteIds().add(c.id());
                });
                y += 29;
            }
        }

        soltarZonas();
        t.soltar();
        maxScroll = Math.max(0, (y + scrollY) - listTop - listH);
    }

    private void drawReminderSheet(CallClientManager mgr, UUID targetId, String targetName, boolean declineOnSelect) {
        int pad = tablet() ? 42 : 8;
        int sw = W - pad * 2;
        int sh = 128;
        int sy = telaH - sh - 10;

        t.arred(pad, sy, sw, sh, 16, 0xF0242428);
        t.contorno(pad, sy, sw, sh, 16, 0x33FFFFFF);

        t.meioDe("Recordarme llamar a " + t.cabe(targetName, sw - 60, 0.56f), pad, sw, sy + 8, TEXT_PRIMARY, 0.56f, true);

        int[] delays = {60, 300, 600};
        String[] labels = {"En 1 minuto", "En 5 minutos", "En 10 minutos"};

        int rowY = sy + 24;
        for (int i = 0; i < delays.length; i++) {
            t.arred(pad + 8, rowY, sw - 16, 22, 8, 0xFF34343A);
            t.meioDe(labels[i], pad + 8, sw - 16, rowY + 7, ACCENT_GOLD, 0.60f, true);
            final int sec = delays[i];
            zona(pad + 8, rowY, sw - 16, 22, () -> {
                clique();
                mgr.scheduleReminder(targetId, targetName, sec);
                activeModal = CallModal.NONE;
                if (declineOnSelect) {
                    mgr.decline("Recordatorio programado");
                }
                aviso("Recordatorio activado");
            });
            rowY += 26;
        }

        // Cancel button
        t.arred(pad + 8, rowY + 2, sw - 16, 20, 8, 0xFF1C1C1E);
        t.meioDe("Cancelar", pad + 8, sw - 16, rowY + 8, TEXT_SECONDARY, 0.58f, false);
        zona(pad + 8, rowY + 2, sw - 16, 20, () -> {
            clique();
            activeModal = CallModal.NONE;
        });
    }

    private void drawQuickMessageSheet(CallClientManager mgr, UUID targetId, String targetName) {
        int pad = tablet() ? 42 : 8;
        int sw = W - pad * 2;
        int sh = 148;
        int sy = telaH - sh - 10;

        t.arred(pad, sy, sw, sh, 16, 0xF0242428);
        t.contorno(pad, sy, sw, sh, 16, 0x33FFFFFF);

        t.meioDe("Responder por PeraChat", pad, sw, sy + 8, TEXT_PRIMARY, 0.58f, true);

        String[] presets = {
                "Te llamo en un momento",
                "Ahora estoy ocupado",
                "¿Qué pasa? Escríbeme"
        };

        int rowY = sy + 24;
        for (String msg : presets) {
            t.arred(pad + 8, rowY, sw - 16, 22, 8, 0xFF34343A);
            t.meioDe(msg, pad + 8, sw - 16, rowY + 7, ACCENT_CYAN, 0.54f, false);
            zona(pad + 8, rowY, sw - 16, 22, () -> {
                clique();
                mgr.sendQuickMessage(targetId, msg, true);
                activeModal = CallModal.NONE;
                aviso("Mensaje enviado a " + targetName);
            });
            rowY += 25;
        }

        // Open PeraChat directly
        t.arred(pad + 8, rowY, sw - 16, 20, 8, 0xFF0A84FF);
        t.meioDe("Abrir PeraChat", pad + 8, sw - 16, rowY + 6, TEXT_PRIMARY, 0.56f, true);
        zona(pad + 8, rowY, sw - 16, 20, () -> {
            clique();
            mgr.decline("Abrió PeraChat");
            activeModal = CallModal.NONE;
            abrirOutro("perachat", app -> {});
        });
        rowY += 24;

        t.arred(pad + 8, rowY, sw - 16, 18, 8, 0xFF1C1C1E);
        t.meioDe("Cancelar", pad + 8, sw - 16, rowY + 5, TEXT_SECONDARY, 0.54f, false);
        zona(pad + 8, rowY, sw - 16, 18, () -> {
            clique();
            activeModal = CallModal.NONE;
        });
    }

    // =========================================================================
    // BOTTOM TAB BAR (Idle Phone App - 5 iOS Tabs)
    // =========================================================================

    private void drawTabBar(int barH) {
        int y = telaH - barH;
        t.ret(0, y, W, barH, 0xEE161618);
        t.ret(0, y, W, 1, 0xFF2C2C2E);

        String[] titles = {"Favs", "Recientes", "Contactos", "Teclado", "Audio"};
        int tabCount = 5;
        float tabW = (float) W / tabCount;

        for (int i = 0; i < tabCount; i++) {
            int tx = Math.round(i * tabW);
            int tw = Math.round((i + 1) * tabW) - tx;
            boolean isSel = (activeTab == i);
            int col = isSel ? ACCENT_BLUE : TEXT_SECONDARY;
            int icx = tx + tw / 2;
            int icy = y + 9;

            switch (i) {
                case 0 -> t.meioDe(isSel ? "★" : "☆", tx, tw, y + 4, col, 0.72f, isSel);
                case 1 -> CallIcons.drawReminderIcon(t, icx, icy, col);
                case 2 -> CallIcons.drawContactsIcon(t, icx, icy, col);
                case 3 -> CallIcons.drawKeypadIcon(t, icx, icy, col);
                default -> CallIcons.drawSpeakerIcon(t, icx, icy, col, isSel);
            }
            t.meioDe(titles[i], tx, tw, y + 18, col, 0.44f, isSel);

            final int idx = i;
            zona(tx, y, tw, barH, () -> switchTab(idx));
        }
    }

    // =========================================================================
    // TAB 3: TECLADO (Voice Call + Direct Video Call!)
    // =========================================================================

    private void drawKeypadTab(int pad, int topY, int contentH) {
        int y = topY;

        int displayH = tablet() ? 28 : 22;
        t.arred(pad, y, W - pad * 2, displayH, 8, GROUP_BG);
        t.contorno(pad, y, W - pad * 2, displayH, 8, GROUP_BORDER);

        String display = dialedNumber.isEmpty() ? "Número o usuario..." : dialedNumber;
        int dispCol = dialedNumber.isEmpty() ? TEXT_TERTIARY : TEXT_PRIMARY;
        t.meioDe(display, pad, W - pad * 2, y + (displayH / 2) - 4, dispCol, 0.78f, !dialedNumber.isEmpty());

        if (!dialedNumber.isEmpty()) {
            int bkW = 18;
            int bkX = W - pad - bkW - 4;
            t.meioDe("←", bkX, bkW, y + (displayH / 2) - 4, ACCENT_BLUE, 0.78f, true);
            zona(bkX, y + 2, bkW + 4, displayH - 4, () -> {
                clique();
                dialedNumber = dialedNumber.substring(0, dialedNumber.length() - 1);
            });
        }
        y += displayH + 6;

        String[][] keys = {{"1", "2", "3"}, {"4", "5", "6"}, {"7", "8", "9"}, {"*", "0", "#"}};
        String[][] subkeys = {{"", "ABC", "DEF"}, {"GHI", "JKL", "MNO"}, {"PQRS", "TUV", "WXYZ"}, {"", "+", ""}};

        int gridW = W - pad * 2;
        int colW = gridW / 3;
        int btnD = tablet() ? 28 : 26;
        int rowH = tablet() ? 31 : 29;
        long now = Util.getMillis();

        for (int r = 0; r < 4; r++) {
            for (int c = 0; c < 3; c++) {
                int keyIdx = r * 3 + c;
                int kx = pad + c * colW + (colW - btnD) / 2;
                int ky = y + r * rowH;

                boolean pressed = (lastPressedKey == keyIdx && now - lastKeyPressedTime < 160L);
                t.arred(kx, ky, btnD, btnD, btnD / 2, pressed ? 0xFF48484A : KEYPAD_BG);
                t.contorno(kx, ky, btnD, btnD, btnD / 2, 0x22FFFFFF);

                String digit = keys[r][c];
                String sub = subkeys[r][c];
                if (sub.isEmpty()) {
                    t.meioDe(digit, kx, btnD, ky + (btnD / 2) - 4, TEXT_PRIMARY, 0.85f, true);
                } else {
                    t.meioDe(digit, kx, btnD, ky + 3, TEXT_PRIMARY, 0.78f, true);
                    t.meioDe(sub, kx, btnD, ky + 15, TEXT_SECONDARY, 0.42f, false);
                }

                final String d = digit;
                final int idx = keyIdx;
                zona(kx, ky, btnD, btnD, () -> {
                    CallClientManager.playDtmfTone(d);
                    if (dialedNumber.length() < 16) dialedNumber += d;
                    lastPressedKey = idx;
                    lastKeyPressedTime = Util.getMillis();
                });
            }
        }
        y += 4 * rowH + 6;

        // Dual Action Row: Green Voice Call + Blue Video Call!
        int callBtnD = tablet() ? 32 : 28;
        int voiceX = W / 2 - callBtnD - 8;
        int videoX = W / 2 + 8;

        // Voice Call
        t.arred(voiceX, y, callBtnD, callBtnD, callBtnD / 2, ACCENT_GREEN);
        CallIcons.drawPhoneHandset(t, voiceX + callBtnD / 2, y + callBtnD / 2, TEXT_PRIMARY, false);
        zona(voiceX, y, callBtnD, callBtnD, () -> dialFromInput(false));

        // Video Call (Camera)
        t.arred(videoX, y, callBtnD, callBtnD, callBtnD / 2, ACCENT_BLUE);
        CallIcons.drawVideoCameraIcon(t, videoX + callBtnD / 2, y + callBtnD / 2, TEXT_PRIMARY, true, false);
        zona(videoX, y, callBtnD, callBtnD, () -> dialFromInput(true));
    }

    private void dialFromInput(boolean withVideo) {
        String clean = dialedNumber.replace(" ", "").trim();
        if (clean.isEmpty()) {
            avisoErro("Escribe un número");
            return;
        }
        clique();
        CallClientManager mgr = CallClientManager.get();
        for (CallModels.ContactEntry c : mgr.getContacts()) {
            String cNum = c.phoneNumber().replace(" ", "");
            if (cNum.equalsIgnoreCase(clean) || c.name().equalsIgnoreCase(clean)) {
                mgr.dial(c.id(), withVideo);
                aviso((withVideo ? "Videollamando a " : "Llamando a ") + c.name() + "...");
                return;
            }
        }
        avisoErro("Número no encontrado");
    }

    // =========================================================================
    // TAB 2: CONTACTOS (Online Players with Voice & Video Call Buttons!)
    // =========================================================================

    private void drawContactsTab(int pad, int topY, int contentH) {
        CallClientManager mgr = CallClientManager.get();
        int cardW = W - pad * 2;
        int y = topY - scrollY;

        t.recortar(0, topY, W, contentH);
        cortarZonas(0, topY, W, contentH);

        // Own Phone Number Card
        int myNumH = 26;
        t.arred(pad, y, cardW, myNumH, 8, GROUP_BG);
        t.contorno(pad, y, cardW, myNumH, 8, GROUP_BORDER);
        t.texto("Mi número (Simple VC):", pad + 8, y + 4, TEXT_SECONDARY, 0.50f);
        t.texto(mgr.getOwnPhoneNumber(), pad + 8, y + 14, ACCENT_CYAN, 0.68f);
        y += myNumH + 8;

        UUID selfId = mgr.getSelfId();
        List<CallModels.ContactEntry> peers = new ArrayList<>();
        for (CallModels.ContactEntry c : mgr.getContacts()) {
            if (!c.id().equals(selfId)) peers.add(c);
        }

        t.texto("EN LÍNEA (" + peers.size() + ")", pad + 4, y, TEXT_SECONDARY, 0.54f);
        y += 11;

        if (peers.isEmpty()) {
            t.arred(pad, y, cardW, 40, 8, GROUP_BG);
            t.meioDe("No hay otros jugadores conectados.", pad, cardW, y + 15, TEXT_TERTIARY, 0.56f, false);
            y += 46;
        } else {
            for (CallModels.ContactEntry c : peers) {
                int cellH = 30;
                t.arred(pad, y, cardW, cellH, 8, GROUP_BG);
                t.contorno(pad, y, cardW, cellH, 8, GROUP_BORDER);

                // Avatar + Online dot
                int avD = 18;
                int avX = pad + 5;
                int avY = y + (cellH - avD) / 2;
                t.arred(avX, avY, avD, avD, avD / 2, 0xFF3A3A3C);
                String init = !c.name().isEmpty() ? c.name().substring(0, 1).toUpperCase() : "?";
                t.meioDe(init, avX, avD, avY + 5, TEXT_PRIMARY, 0.62f, true);
                t.arred(avX + avD - 4, avY + avD - 4, 5, 5, 2, c.busy() ? ACCENT_RED : ACCENT_GREEN);

                // Name & Number
                t.texto(t.cabe(c.name(), cardW - 88, 0.64f), pad + 27, y + 5, TEXT_PRIMARY, 0.64f);
                t.texto(c.busy() ? "En llamada" : c.phoneNumber(), pad + 27, y + 16, c.busy() ? ACCENT_GOLD : TEXT_SECONDARY, 0.48f);

                // Favorite Star
                boolean isFav = mgr.getFavoriteIds().contains(c.id());
                int starX = W - pad - 58;
                t.meioDe(isFav ? "★" : "☆", starX, 14, y + 8, isFav ? ACCENT_GOLD : TEXT_TERTIARY, 0.68f, isFav);
                zona(starX - 2, y + 2, 16, cellH - 4, () -> {
                    clique();
                    if (isFav) mgr.getFavoriteIds().remove(c.id());
                    else mgr.getFavoriteIds().add(c.id());
                });

                // Video Call Button (Blue Camcorder)
                int vidX = W - pad - 42;
                t.arred(vidX, y + 6, 18, 18, 9, ACCENT_BLUE);
                CallIcons.drawVideoCameraIcon(t, vidX + 9, y + 15, TEXT_PRIMARY, true, false);
                zona(vidX, y + 6, 18, 18, () -> {
                    clique();
                    mgr.dial(c.id(), true);
                    aviso("Videollamando a " + c.name() + "...");
                });

                // Voice Call Button (Green Phone)
                int callX = W - pad - 21;
                t.arred(callX, y + 6, 18, 18, 9, ACCENT_GREEN);
                CallIcons.drawPhoneHandset(t, callX + 9, y + 15, TEXT_PRIMARY, false);
                zona(callX, y + 6, 18, 18, () -> {
                    clique();
                    mgr.dial(c.id(), false);
                    aviso("Llamando a " + c.name() + "...");
                });

                y += cellH + 4;
            }
        }

        soltarZonas();
        t.soltar();
        maxScroll = Math.max(0, (y + scrollY) - topY - contentH);
    }

    // =========================================================================
    // TAB 1: RECIENTES (Call History with Voice & Video Callback)
    // =========================================================================

    private void drawRecentsTab(int pad, int topY, int contentH) {
        CallClientManager mgr = CallClientManager.get();
        int cardW = W - pad * 2;
        int y = topY - scrollY;

        t.recortar(0, topY, W, contentH);
        cortarZonas(0, topY, W, contentH);

        t.texto("LLAMADAS RECIENTES", pad + 4, y, TEXT_SECONDARY, 0.54f);
        y += 11;

        List<CallClientManager.CallRecord> recents = mgr.getRecentCalls();
        if (recents.isEmpty()) {
            t.arred(pad, y, cardW, 40, 8, GROUP_BG);
            t.meioDe("No tienes llamadas recientes.", pad, cardW, y + 15, TEXT_TERTIARY, 0.56f, false);
            y += 46;
        } else {
            for (CallClientManager.CallRecord rec : recents) {
                int cellH = 28;
                t.arred(pad, y, cardW, cellH, 8, GROUP_BG);
                t.contorno(pad, y, cardW, cellH, 8, GROUP_BORDER);

                String prefix = rec.missed ? "Perdida · " : (rec.incoming ? "Entrante · " : "Saliente · ");
                String dur = rec.durationMs > 0 ? formatShortMmSs(rec.durationMs) : (rec.wasVideo ? "Video" : "Voz");
                int nameCol = rec.missed ? ACCENT_RED : TEXT_PRIMARY;

                t.texto(t.cabe(rec.name, cardW - 52, 0.62f), pad + 8, y + 4, nameCol, 0.62f);
                t.texto(prefix + dur, pad + 8, y + 15, TEXT_SECONDARY, 0.46f);

                // Callback button (Video if last was video, else Voice)
                int callX = W - pad - 22;
                t.arred(callX, y + 5, 18, 18, 9, rec.wasVideo ? ACCENT_BLUE : ACCENT_GREEN);
                if (rec.wasVideo) {
                    CallIcons.drawVideoCameraIcon(t, callX + 9, y + 14, TEXT_PRIMARY, true, false);
                } else {
                    CallIcons.drawPhoneHandset(t, callX + 9, y + 14, TEXT_PRIMARY, false);
                }
                zona(callX, y + 5, 18, 18, () -> {
                    clique();
                    if (rec.peerId != null) {
                        mgr.dial(rec.peerId, rec.wasVideo);
                    }
                });

                y += cellH + 4;
            }
        }

        soltarZonas();
        t.soltar();
        maxScroll = Math.max(0, (y + scrollY) - topY - contentH);
    }

    // =========================================================================
    // TAB 0: FAVORITOS (Pinned Contacts with Voice & Video Call)
    // =========================================================================

    private void drawFavoritesTab(int pad, int topY, int contentH) {
        CallClientManager mgr = CallClientManager.get();
        int cardW = W - pad * 2;
        int y = topY - scrollY;

        t.recortar(0, topY, W, contentH);
        cortarZonas(0, topY, W, contentH);

        t.texto("CONTACTOS FAVORITOS", pad + 4, y, TEXT_SECONDARY, 0.54f);
        y += 11;

        List<CallModels.ContactEntry> favs = new ArrayList<>();
        for (CallModels.ContactEntry c : mgr.getContacts()) {
            if (mgr.getFavoriteIds().contains(c.id())) favs.add(c);
        }

        if (favs.isEmpty()) {
            t.arred(pad, y, cardW, 44, 8, GROUP_BG);
            t.meioDe("Marca ★ en Contactos para añadir favoritos.", pad, cardW, y + 16, TEXT_TERTIARY, 0.52f, false);
            y += 50;
        } else {
            for (CallModels.ContactEntry c : favs) {
                int cellH = 30;
                t.arred(pad, y, cardW, cellH, 8, GROUP_BG);
                t.contorno(pad, y, cardW, cellH, 8, GROUP_BORDER);

                t.meioDe("★", pad + 6, 12, y + 9, ACCENT_GOLD, 0.72f, true);
                t.texto(t.cabe(c.name(), cardW - 70, 0.64f), pad + 22, y + 5, TEXT_PRIMARY, 0.64f);
                t.texto(c.phoneNumber(), pad + 22, y + 16, ACCENT_CYAN, 0.48f);

                int vidX = W - pad - 42;
                t.arred(vidX, y + 6, 18, 18, 9, ACCENT_BLUE);
                CallIcons.drawVideoCameraIcon(t, vidX + 9, y + 15, TEXT_PRIMARY, true, false);
                zona(vidX, y + 6, 18, 18, () -> {
                    clique();
                    mgr.dial(c.id(), true);
                });

                int callX = W - pad - 21;
                t.arred(callX, y + 6, 18, 18, 9, ACCENT_GREEN);
                CallIcons.drawPhoneHandset(t, callX + 9, y + 15, TEXT_PRIMARY, false);
                zona(callX, y + 6, 18, 18, () -> {
                    clique();
                    mgr.dial(c.id(), false);
                });

                y += cellH + 4;
            }
        }

        soltarZonas();
        t.soltar();
        maxScroll = Math.max(0, (y + scrollY) - topY - contentH);
    }

    // =========================================================================
    // TAB 4: AUDIO, SIMPLE VOICE CHAT, RECORDINGS & REMINDERS
    // =========================================================================

    private void drawAudioTab(int pad, int topY, int contentH) {
        CallClientManager mgr = CallClientManager.get();
        int cardW = W - pad * 2;
        int y = topY - scrollY;

        t.recortar(0, topY, W, contentH);
        cortarZonas(0, topY, W, contentH);

        // Card 1: Simple Voice Chat Engine
        int vcH = 54;
        t.arred(pad, y, cardW, vcH, 10, GROUP_BG);
        t.contorno(pad, y, cardW, vcH, 10, GROUP_BORDER);

        boolean vcMuted = VoiceChatBridge.isMuted();
        t.texto("Simple Voice Chat", pad + 8, y + 6, ACCENT_CYAN, 0.64f);
        t.texto("Micrófono SVC: " + (vcMuted ? "Silenciado" : "Activo"), pad + 8, y + 18, vcMuted ? ACCENT_RED : ACCENT_GREEN, 0.52f);

        t.arred(pad + 8, y + 31, cardW - 16, 16, 8, 0xFF2C2C2E);
        t.meioDe("Ajustes de Simple Voice Chat", pad + 8, cardW - 16, y + 35, TEXT_PRIMARY, 0.54f, true);
        zona(pad + 8, y + 31, cardW - 16, 16, () -> {
            clique();
            Minecraft mc = Minecraft.getInstance();
            mc.setScreen(new VoiceChatSettingsScreen(mc.screen));
        });
        y += vcH + 8;

        // Card 2: Saved WAV Recordings
        int recH = 38;
        t.arred(pad, y, cardW, recH, 10, GROUP_BG);
        t.contorno(pad, y, cardW, recH, 10, GROUP_BORDER);
        t.texto("Grabaciones (.wav)", pad + 8, y + 6, ACCENT_RED, 0.60f);
        int recCount = mgr.getRecorder().getSavedRecordingsCount();
        String lastRec = mgr.getRecorder().getLastSavedFileName();
        t.texto(recCount > 0 ? ("Guardadas: " + recCount + " · " + t.cabe(lastRec, cardW - 60, 0.48f)) : "Sin grabaciones en esta sesión",
                pad + 8, y + 19, TEXT_SECONDARY, 0.48f);
        y += recH + 8;

        // Card 3: Scheduled Reminders
        List<CallClientManager.ScheduledReminder> rems = mgr.getReminders();
        t.texto("RECORDATORIOS (" + rems.size() + ")", pad + 4, y, TEXT_SECONDARY, 0.52f);
        y += 11;

        if (rems.isEmpty()) {
            t.arred(pad, y, cardW, 28, 8, GROUP_BG);
            t.meioDe("Sin recordatorios pendientes.", pad, cardW, y + 10, TEXT_TERTIARY, 0.52f, false);
            y += 34;
        } else {
            long now = System.currentTimeMillis();
            for (CallClientManager.ScheduledReminder r : new ArrayList<>(rems)) {
                long remSec = Math.max(0L, (r.triggerAtMs - now) / 1000L);
                t.arred(pad, y, cardW, 26, 8, GROUP_BG);
                t.contorno(pad, y, cardW, 26, 8, GROUP_BORDER);
                t.texto(t.cabe(r.targetName, cardW - 60, 0.60f), pad + 8, y + 4, TEXT_PRIMARY, 0.60f);
                t.texto("En " + formatShortMmSs(remSec * 1000L), pad + 8, y + 15, ACCENT_GOLD, 0.48f);

                int delX = W - pad - 22;
                t.arred(delX, y + 5, 16, 16, 8, 0xFF3A2020);
                CallIcons.drawCrossIcon(t, delX + 8, y + 13, 6, ACCENT_RED);
                zona(delX, y + 5, 16, 16, () -> {
                    clique();
                    mgr.removeReminder(r.id);
                });
                y += 30;
            }
        }

        soltarZonas();
        t.soltar();
        maxScroll = Math.max(0, (y + scrollY) - topY - contentH);
    }

    private static String formatShortMmSs(long ms) {
        long s = Math.max(0L, ms / 1000L);
        return String.format("%02d:%02d", s / 60L, s % 60L);
    }
}
