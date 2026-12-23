package com.sammwy.retrocraftcinebloco.client.peraos;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.sammwy.retrocraftcinebloco.RetrocraftCineBlocoMod;
import com.sammwy.retrocraftcinebloco.client.hud.DynamicIslandHud;
import com.sammwy.retrocraftcinebloco.link.CineBlocoLinkManager;
import com.sammwy.retrocraftcinebloco.network.BridgeNetworking;
import com.sammwy.retrocraftcinebloco.network.SocialActionPacket;
import com.sammwy.retrocraftcinebloco.social.PeraGramAccount;
import com.sammwy.retrocraftcinebloco.social.PeraGramAccountManager;
import com.sammwy.retrocraftcinebloco.social.SocialModel;
import com.sammwy.retrocraftcinebloco.social.SocialNetworkManager;
import dev.cinebloco.block.ScreenBlockEntity;
import dev.cinebloco.client.peraos.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;

import java.util.*;

/**
 * PeraGram: The Premier Social Super-App for PeraOS, CineBloco & Retrocraft.
 * Incorporates 4 complete modules in a cohesive Apple iOS Cupertino interface:
 * 1. PeraGram: Photo feed, double-tap hearts, and Cast to CineBloco screens.
 * 2. PeraChirp: Microblog timeline, trending hashtags, and Live News Ticker / Social Wall on screens.
 * 3. PeraTok: Vertical Reels feed for gaming highlights and Drive-In CineSync.
 * 4. PeraClub: Live Voice Spaces powered by Simple Voice Chat, wave animations, and Screen Auditorium Stage.
 * 5. Perfil: Personal profile, tournament awards, and user gallery.
 */
public class PeraGramApp extends AppComum {

    private static final ResourceLocation ICON = new ResourceLocation(RetrocraftCineBlocoMod.MOD_ID, "textures/peraos/app/peragram.png");

    // Apple iOS System Palette
    private static final int SYSTEM_BG = 0xFF000000;
    private static final int GROUP_BG = 0xFF1C1C1E;
    private static final int GROUP_BORDER = 0xFF2C2C2E;
    private static final int DIVIDER = 0xFF38383A;
    private static final int ACCENT_BLUE = 0xFF0A84FF;
    private static final int ACCENT_PINK = 0xFFFF2D55;
    private static final int ACCENT_PURPLE = 0xFFBF5AF2;
    private static final int ACCENT_GREEN = 0xFF30D158;
    private static final int ACCENT_GOLD = 0xFFFFD60A;
    private static final int TEXT_PRIMARY = 0xFFFFFFFF;
    private static final int TEXT_SECONDARY = 0xFF8E8E93;
    private static final int TEXT_TERTIARY = 0xFF636366;

    // Navigation Tabs: 0=Feed (Gram), 1=Chirp (Timeline), 2=Clips (Tok), 3=Spaces (Club), 4=Perfil
    private int activeTab = 0;

    // Spring Animations (Mola: period, dampingRatio, initialValue)
    private final Mola tabThumbX = new Mola(0.25f, 0.9f, 0f);
    private final Mola pageSlideX = new Mola(0.25f, 0.9f, 0f);
    private final Mola likeHeartSpring = new Mola(0.3f, 0.7f, 1f);
    private final Mola doubleTapHeartScale = new Mola(0.3f, 0.7f, 0f);
    private String doubleTapPostId = null;

    // Scroll States
    private final Rolagem feedScroll = new Rolagem();
    private final Rolagem chirpScroll = new Rolagem();
    private final Rolagem spacesScroll = new Rolagem();

    // Text Fields (Campo)
    private final Campo composerCaption = new Campo(200);
    private final Campo chirpComposer = new Campo(180);
    private final Campo spaceTitleInput = new Campo(60);

    // Filter & Modal State
    private String selectedHashtag = "#Todos";
    private boolean showCastSheet = false;
    private boolean showComposePostSheet = false;
    private boolean showCreateSpaceSheet = false;
    private boolean showEditProfileSheet = false;
    private boolean showComposeClipSheet = false;
    private final Mola composePostSheetMola = new Mola(0.3f, 1.0f, 0f);
    private final Mola createSpaceSheetMola = new Mola(0.3f, 1.0f, 0f);
    private final Mola editProfileSheetMola = new Mola(0.3f, 1.0f, 0f);
    private final Mola composeClipSheetMola = new Mola(0.3f, 1.0f, 0f);
    private String selectedPhotoForPost = null;

    // Edit Profile Fields
    private final Campo editDisplayName = new Campo(24);
    private final Campo editBio = new Campo(80);
    private boolean editBiometrics = true;

    // Compose Clip / Reel Fields
    private final Campo clipTitleInput = new Campo(40);
    private final Campo clipMusicInput = new Campo(32);
    private final Campo clipVideoUrlInput = new Campo(100);

    // Biometric & Account State
    private final Campo regUsername = new Campo(24);
    private final Campo regBio = new Campo(80);
    private boolean regBiometricsEnabled = true;
    private final Mola touchIdPulse = new Mola(0.3f, 0.8f, 1.0f);
    private boolean touchIdSuccessFlash = false;

    // Active Cast Target
    private CineBlocoLinkManager.SocialMode castTargetMode = CineBlocoLinkManager.SocialMode.NONE;
    private String castTargetTitle = "";
    private String castTargetAuthor = "";
    private String castTargetText = "";
    private String castTargetMediaId = "";

    // PeraTok Vertical Feed State
    private int activeClipIndex = 0;
    private final Mola clipSlideY = new Mola(0.3f, 1.0f, 0f);

    // PeraClub Space Active Inside
    private SocialModel.VoiceSpace activeInsideSpace = null;

    // Flying Emoji Particle Bursts
    private static class ReactionParticle {
        String emoji;
        float x;
        float y;
        float vx;
        float vy;
        float alpha;
        float scale;
    }
    private final List<ReactionParticle> reactionParticles = new ArrayList<>();

    public PeraGramApp() {
    }

    @Override
    public String id() {
        return "peragram";
    }

    @Override
    public String nome() {
        return "PeraGram";
    }

    @Override
    public ResourceLocation icone() {
        return ICON;
    }

    @Override
    public int fundo() {
        return 0xFF121214;
    }

    @Override
    public boolean barraEscura() {
        return false;
    }

    @Override
    public void abriu() {
        super.abriu();
        this.tabThumbX.ir(0f);
        this.pageSlideX.ir(0f);
        this.composePostSheetMola.ir(0f);
        this.createSpaceSheetMola.ir(0f);
        this.editProfileSheetMola.ir(0f);
        this.composeClipSheetMola.ir(0f);
        this.showComposePostSheet = false;
        this.showCreateSpaceSheet = false;
        this.showEditProfileSheet = false;
        this.showComposeClipSheet = false;
        this.showCastSheet = false;
        List<String> photos = Galeria.fotos();
        if (!photos.isEmpty()) {
            selectedPhotoForPost = photos.get(0);
        }
    }

    @Override
    public boolean voltar() {
        if (showComposeClipSheet) {
            showComposeClipSheet = false;
            composeClipSheetMola.ir(0f);
            return true;
        }
        if (showEditProfileSheet) {
            showEditProfileSheet = false;
            editProfileSheetMola.ir(0f);
            return true;
        }
        if (showCastSheet) {
            showCastSheet = false;
            return true;
        }
        if (showComposePostSheet) {
            showComposePostSheet = false;
            composePostSheetMola.ir(0f);
            return true;
        }
        if (showCreateSpaceSheet) {
            showCreateSpaceSheet = false;
            createSpaceSheetMola.ir(0f);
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
        return composerCaption.foco() || chirpComposer.foco() || spaceTitleInput.foco() ||
                regUsername.foco() || regBio.foco() || editDisplayName.foco() || editBio.foco() ||
                clipTitleInput.foco() || clipMusicInput.foco() || clipVideoUrlInput.foco();
    }

    @Override
    public boolean tecla(int keyCode, int scanCode, int modifiers) {
        if (composerCaption.foco()) return composerCaption.tecla(keyCode, modifiers);
        if (chirpComposer.foco()) return chirpComposer.tecla(keyCode, modifiers);
        if (spaceTitleInput.foco()) return spaceTitleInput.tecla(keyCode, modifiers);
        if (regUsername.foco()) return regUsername.tecla(keyCode, modifiers);
        if (regBio.foco()) return regBio.tecla(keyCode, modifiers);
        if (editDisplayName.foco()) return editDisplayName.tecla(keyCode, modifiers);
        if (editBio.foco()) return editBio.tecla(keyCode, modifiers);
        if (clipTitleInput.foco()) return clipTitleInput.tecla(keyCode, modifiers);
        if (clipMusicInput.foco()) return clipMusicInput.tecla(keyCode, modifiers);
        if (clipVideoUrlInput.foco()) return clipVideoUrlInput.tecla(keyCode, modifiers);
        return super.tecla(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean caractere(char c, int modifiers) {
        if (composerCaption.foco()) return composerCaption.caractere(c);
        if (chirpComposer.foco()) return chirpComposer.caractere(c);
        if (spaceTitleInput.foco()) return spaceTitleInput.caractere(c);
        if (regUsername.foco()) return regUsername.caractere(c);
        if (regBio.foco()) return regBio.caractere(c);
        if (editDisplayName.foco()) return editDisplayName.caractere(c);
        if (editBio.foco()) return editBio.caractere(c);
        if (clipTitleInput.foco()) return clipTitleInput.caractere(c);
        if (clipMusicInput.foco()) return clipMusicInput.caractere(c);
        if (clipVideoUrlInput.foco()) return clipVideoUrlInput.caractere(c);
        return super.caractere(c, modifiers);
    }

    @Override
    public void tick() {
        super.tick();
        // Update reaction particles
        Iterator<ReactionParticle> it = reactionParticles.iterator();
        while (it.hasNext()) {
            ReactionParticle p = it.next();
            p.x += p.vx;
            p.y += p.vy;
            p.alpha -= 0.035f;
            p.scale += 0.02f;
            if (p.alpha <= 0.05f) {
                it.remove();
            }
        }
    }

    @Override
    protected void quadro(float partialTick) {
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);

        UUID uuid = getMyUUID();
        String myName = getMyName();
        PeraGramAccountManager accMgr = PeraGramAccountManager.get();
        boolean hasAcc = accMgr.hasAccount(uuid, myName);
        boolean isAuth = accMgr.isAuthenticated(uuid, myName);

        if (!hasAcc) {
            renderAccountCreationScreen();
            return;
        }

        if (!isAuth) {
            renderBiometricAuthScreen(accMgr.getAccount(uuid, myName));
            return;
        }

        // 1. App Top Header
        drawCupertinoHeader();

        // 2. Active Tab Content
        int contentY = Y0 + 26;
        int contentH = H - 26 - 22; // 22px for bottom tab bar

        switch (activeTab) {
            case 0 -> renderGramFeed(contentY, contentH);
            case 1 -> renderChirpTimeline(contentY, contentH);
            case 2 -> renderTokReels(contentY, contentH);
            case 3 -> renderClubSpaces(contentY, contentH);
            case 4 -> renderProfile(contentY, contentH);
        }

        // 3. Floating Emojis Overlay
        renderReactionParticles();

        // 4. Modal Sheets (Bottom Drawer - only render when active)
        if (showCastSheet) {
            renderCastSheet();
        }
        if (showComposePostSheet || composePostSheetMola.get() > 0.01f) {
            renderComposePostSheet();
        }
        if (showCreateSpaceSheet || createSpaceSheetMola.get() > 0.01f) {
            renderCreateSpaceSheet();
        }
        if (showEditProfileSheet || editProfileSheetMola.get() > 0.01f) {
            renderEditProfileSheet();
        }
        if (showComposeClipSheet || composeClipSheetMola.get() > 0.01f) {
            renderComposeClipSheet();
        }

        // 5. iOS Bottom Tab Bar (Pinned)
        drawCupertinoTabBar();
    }

    // =========================================================================
    // 1. TOP HEADER & NAVIGATION
    // =========================================================================

    private void drawCupertinoHeader() {
        // Frosted Glass Header Bar
        t.ret(0, Y0, W, 26, 0xEE121214);
        t.linhaH(0, Y0 + 25, W, GROUP_BORDER);

        String title;
        int titleColor = TEXT_PRIMARY;
        switch (activeTab) {
            case 0 -> {
                title = "PeraGram";
                titleColor = ACCENT_PINK;
            }
            case 1 -> {
                title = "PeraChirp";
                titleColor = ACCENT_BLUE;
            }
            case 2 -> {
                title = "PeraTok";
                titleColor = ACCENT_GOLD;
            }
            case 3 -> {
                title = "PeraClub";
                titleColor = ACCENT_GREEN;
            }
            default -> title = "Mi Perfil";
        }

        t.texto(title, 8, Y0 + 7, titleColor, 1.0f, true);

        // Header Action: (+) Button
        if (activeTab == 0 || activeTab == 1 || activeTab == 2 || activeTab == 3) {
            int plusX = W - 22;
            int plusY = Y0 + 5;
            boolean hover = apertado(plusX, plusY, 16, 16);
            t.arred(plusX, plusY, 16, 16, 8, hover ? 0xFF3A3A3C : GROUP_BG);
            t.texto("+", plusX + 5, plusY + 3, TEXT_PRIMARY, 1.0f, true);

            zona(plusX, plusY, 16, 16, () -> {
                clique();
                if (activeTab == 0) {
                    showComposePostSheet = true;
                    composePostSheetMola.alvo(1.0f);
                } else if (activeTab == 1) chirpComposer.foco(true);
                else if (activeTab == 2) {
                    showComposeClipSheet = true;
                    composeClipSheetMola.alvo(1.0f);
                } else if (activeTab == 3) {
                    showCreateSpaceSheet = true;
                    createSpaceSheetMola.alvo(1.0f);
                }
            });
        }

        // Camera Quick Snap Button (Tab 0)
        if (activeTab == 0) {
            int camX = W - 42;
            int camY = Y0 + 5;
            boolean camHover = apertado(camX, camY, 16, 16);
            t.arred(camX, camY, 16, 16, 8, camHover ? 0xFF3A3A3C : GROUP_BG);
            Glifo.FOTO.desenhar(t, camX + 3, camY + 3, 0.75f, ACCENT_PINK);

            zona(camX, camY, 16, 16, () -> {
                clique();
                Minecraft mc = Minecraft.getInstance();
                mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.2F));
                Visor.fotografar((NativeImage img) -> {
                    Galeria.salvar(img, (String photoId) -> {
                        selectedPhotoForPost = photoId;
                        mc.execute(() -> {
                            showComposePostSheet = true;
                            composePostSheetMola.alvo(1.0f);
                            DynamicIslandHud.toast("📸", "Foto Capturada", "Listo para publicar en PeraGram", 0xFFFF2D55, 80);
                        });
                    });
                });
            });
        }

        // Active Screen Unlink Action
        BlockPos activeCast = findActiveCastScreen();
        if (activeCast != null) {
            int unlinkW = 52;
            int rightOffset = (activeTab == 0) ? 46 : ((activeTab == 1 || activeTab == 3) ? 26 : 6);
            int unlinkX = W - rightOffset - unlinkW;
            int unlinkY = Y0 + 5;
            boolean unlinkHover = apertado(unlinkX, unlinkY, unlinkW, 16);
            t.arred(unlinkX, unlinkY, unlinkW, 16, 6, unlinkHover ? 0xFFFF453A : 0x55FF453A);
            t.contorno(unlinkX, unlinkY, unlinkW, 16, 6, 0xFFFF453A);
            Glifo.TRANSMITIR.desenhar(t, unlinkX + 3, unlinkY + 2, 0.75f, 0xFFFFFFFF);
            t.texto("Desvinc.", unlinkX + 16, unlinkY + 4, 0xFFFFFFFF, 0.65f, true);

            zona(unlinkX, unlinkY, unlinkW, 16, () -> {
                clique();
                stopCasting(activeCast);
            });
        }
    }

    // =========================================================================
    // 2. TAB 0: PERAGRAM (Photo Feed & Screen Cast)
    // =========================================================================

    private void renderGramFeed(int contentY, int contentH) {
        List<SocialModel.GramPost> posts = SocialNetworkManager.get().getGramPosts();
        if (posts.isEmpty()) {
            int emptyY = contentY + contentH / 2 - 36;
            Glifo.FOTO.desenhar(t, W / 2.0f - 8, emptyY, 1.6f, TEXT_TERTIARY);
            t.meioDe("Aún no hay publicaciones", 0, W, emptyY + 20, TEXT_PRIMARY, 0.78f, true);
            t.meioDe("¡Sé el primero en compartir una foto!", 0, W, emptyY + 32, TEXT_SECONDARY, 0.62f, false);

            int snapBtnY = emptyY + 46;
            boolean snapHover = apertado(W / 2 - 60, snapBtnY, 120, 20);
            t.arred(W / 2 - 60, snapBtnY, 120, 20, 6, snapHover ? 0xFFE0244C : ACCENT_PINK);
            t.meioDe("📸 Tomar Foto Ahora", W / 2 - 60, 120, snapBtnY + 5, TEXT_PRIMARY, 0.72f, true);
            zona(W / 2 - 60, snapBtnY, 120, 20, () -> {
                clique();
                Minecraft mc = Minecraft.getInstance();
                mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.2F));
                Visor.fotografar((NativeImage img) -> {
                    Galeria.salvar(img, (String photoId) -> {
                        selectedPhotoForPost = photoId;
                        mc.execute(() -> {
                            showComposePostSheet = true;
                            composePostSheetMola.alvo(1.0f);
                            DynamicIslandHud.toast("📸", "Foto Capturada", "Listo para publicar en PeraGram", 0xFFFF2D55, 80);
                        });
                    });
                });
            });
            return;
        }
        area(0, contentY, W, contentH, feedScroll, false);

        int postCardH = 148;
        int totalContentH = posts.size() * (postCardH + 10) + 20;
        float scroll = feedScroll.pos(Math.max(0, totalContentH - contentH));

        t.recortar(0, contentY, W, contentH);
        int curY = Math.round(contentY + 6 - scroll);

        for (SocialModel.GramPost post : posts) {
            if (curY + postCardH >= contentY && curY <= contentY + contentH) {
                // Card Background
                t.arred(4, curY, W - 8, postCardH, 6, GROUP_BG);
                t.contorno(4, curY, W - 8, postCardH, 6, GROUP_BORDER);

                // Author Header
                drawAvatar(8, curY + 6, post.author);
                t.texto(post.author, 26, curY + 6, TEXT_PRIMARY, 0.85f, true);
                t.texto(post.location + " • hace " + formatTime(post.timestamp), 26, curY + 15, TEXT_SECONDARY, 0.65f, false);

                // Post Photo (drawn using Galeria or aesthetic placeholder card)
                int photoX = 8;
                int photoY = curY + 26;
                int photoW = W - 16;
                int photoH = 76;

                t.recortar(photoX, photoY, photoW, photoH);
                boolean drawn = Galeria.desenhar(t, post.photoId, photoX, photoY, photoW, photoH, 0xFFFFFFFF);
                if (!drawn) {
                    // Aesthetic photo card fallback
                    t.ret(photoX, photoY, photoW, photoH, 0xFF2C2C2E);
                    Glifo.FOTO.desenhar(t, photoX + photoW / 2.0f - 6, photoY + photoH / 2.0f - 8, 1.2f, 0xFF555555);
                    t.meioDe("CineBloco Photo", photoX, photoW, photoY + photoH / 2.0f + 6, TEXT_SECONDARY, 0.65f, false);
                }

                // Double tap like heart animation overlay
                if (post.id.equals(doubleTapPostId) && doubleTapHeartScale.get() > 0.05f) {
                    float scale = doubleTapHeartScale.get();
                    Glifo.CORACAO.desenhar(t, photoX + photoW / 2.0f - 8 * scale, photoY + photoH / 2.0f - 8 * scale, 2.0f * scale, ACCENT_PINK);
                }
                t.soltar();

                // Touch zone for Photo: Double Tap for Like
                zona(photoX, photoY, photoW, photoH, () -> {
                    clique();
                    doubleTapPostId = post.id;
                    doubleTapHeartScale.ir(1.3f);
                    SocialNetworkManager.get().toggleLikeGram(post.id, getMyName());
                    BridgeNetworking.sendToServer(SocialActionPacket.likeGram(post.id, getMyName()));
                });

                // Post Actions Bar: Like ❤️, Comentarios 💬, Cast to Screen 📺
                int actionY = curY + 106;

                // ❤️ Heart Button
                boolean isLiked = post.isLikedBy(getMyName());
                int heartColor = isLiked ? ACCENT_PINK : TEXT_SECONDARY;
                Glifo.CORACAO.desenhar(t, 10, actionY + 2, 0.9f, heartColor);
                t.texto(String.valueOf(post.likes), 22, actionY + 3, heartColor, 0.75f, true);

                zona(8, actionY, 32, 14, () -> {
                    clique();
                    likeHeartSpring.ir(1.4f);
                    SocialNetworkManager.get().toggleLikeGram(post.id, getMyName());
                    BridgeNetworking.sendToServer(SocialActionPacket.likeGram(post.id, getMyName()));
                });

                // 💬 Comments Counter
                Glifo.TV.desenhar(t, 46, actionY + 2, 0.85f, TEXT_SECONDARY);
                t.texto(post.comments.size() + " com.", 58, actionY + 3, TEXT_SECONDARY, 0.75f, false);

                // 📺 Cast to Screen Button (Proyectar en CineBloco / Desvincular)
                int castBtnX = W - 32;
                String mediaKey = (post.photoId != null && !post.photoId.isEmpty()) ? post.photoId : post.id;
                boolean isThisPostCasted = isPostCurrentlyCasted(mediaKey) || isPostCurrentlyCasted(post.id);
                boolean castHover = apertado(castBtnX, actionY - 2, 24, 16);
                int btnBg = isThisPostCasted ? (castHover ? 0xFFFF453A : 0xAAFF3B30) : (castHover ? 0xFF0A84FF : 0xFF2C2C2E);
                int iconColor = isThisPostCasted ? 0xFFFFFFFF : (castHover ? 0xFFFFFFFF : ACCENT_BLUE);
                t.arred(castBtnX, actionY - 2, 24, 16, 4, btnBg);
                Glifo.TRANSMITIR.desenhar(t, castBtnX + 5, actionY + 1, 0.9f, iconColor);

                zona(castBtnX, actionY - 2, 24, 16, () -> {
                    clique();
                    if (isThisPostCasted) {
                        BlockPos active = findActiveCastScreen();
                        if (active != null) {
                            stopCasting(active);
                            return;
                        }
                    }
                    castTargetMode = CineBlocoLinkManager.SocialMode.PHOTO_CAST;
                    castTargetTitle = "PeraGram de @" + post.author;
                    castTargetAuthor = post.author;
                    castTargetText = post.caption;
                    castTargetMediaId = post.photoId;
                    showCastSheet = true;
                });

                // Caption
                int capY = curY + 120;
                String capText = post.author + ": " + post.caption;
                if (capText.length() > 38) capText = capText.substring(0, 35) + "...";
                t.texto(capText, 10, capY, TEXT_PRIMARY, 0.68f, false);

                // Live Screen Reaction Bar (if post is actively casted)
                if (isThisPostCasted) {
                    int rY = curY + 132;
                    t.texto("Reaccionar:", 10, rY + 2, ACCENT_PINK, 0.55f, true);
                    String[] emotes = {"🔥", "👏", "😱", "🏆", "❤️"};
                    int emX = 64;
                    for (String em : emotes) {
                        boolean emHover = apertado(emX, rY, 15, 12);
                        t.arred(emX, rY, 15, 12, 3, emHover ? 0xFF3A3A3C : 0xFF242426);
                        t.meioDe(em, emX, 15, rY + 2, TEXT_PRIMARY, 0.58f, false);
                        final String theEm = em;
                        zona(emX, rY, 15, 12, () -> {
                            clique();
                            BlockPos active = findActiveCastScreen();
                            if (active != null) {
                                BridgeNetworking.sendToServer(SocialActionPacket.reactToScreen(active, theEm));
                                DynamicIslandHud.toast(theEm, "Reacción en Pantalla", "Proyectada en CineBloco", 0xFFFF2D55, 60);
                            }
                        });
                        emX += 17;
                    }
                }
            }
            curY += postCardH + 10;
        }

        t.soltar();
    }

    // =========================================================================
    // 3. TAB 1: PERACHIRP (Microblog Timeline & Live Ticker)
    // =========================================================================

    private void renderChirpTimeline(int contentY, int contentH) {
        List<SocialModel.ChirpPost> chirps = SocialNetworkManager.get().getChirps();
        area(0, contentY, W, contentH, chirpScroll, false);

        int totalH = 60 + chirps.size() * 58 + 20;
        float scroll = chirpScroll.pos(Math.max(0, totalH - contentH));

        t.recortar(0, contentY, W, contentH);
        int curY = Math.round(contentY + 4 - scroll);

        // Hashtags Bar
        int pillX = 6;
        String[] tags = {"#Todos", "#EVO2026", "#ArcadeKing", "#CineNoche"};
        for (String tag : tags) {
            boolean active = tag.equals(selectedHashtag);
            int tagW = Math.round(t.largura(tag, 0.7f)) + 10;
            t.arred(pillX, curY, tagW, 14, 7, active ? ACCENT_BLUE : GROUP_BG);
            t.texto(tag, pillX + 5, curY + 3, active ? TEXT_PRIMARY : TEXT_SECONDARY, 0.70f, false);

            final String tTag = tag;
            zona(pillX, curY, tagW, 14, () -> {
                clique();
                selectedHashtag = tTag;
            });
            pillX += tagW + 4;
        }
        curY += 20;

        // Quick Chirp Composer Box
        t.arred(6, curY, W - 12, 32, 6, GROUP_BG);
        t.contorno(6, curY, W - 12, 32, 6, GROUP_BORDER);
        chirpComposer.desenhar(t, 10, curY + 4, W - 56, 24, "¿Qué está pasando?", TEXT_PRIMARY, 0);

        zona(10, curY + 4, W - 56, 24, () -> chirpComposer.tocar(t, mx));

        // "Chirp" Post Button
        int btnX = W - 42;
        boolean btnHover = apertado(btnX, curY + 6, 32, 20);
        t.arred(btnX, curY + 6, 32, 20, 5, btnHover ? 0xFF0066CC : ACCENT_BLUE);
        t.meioDe("Chirp", btnX, 32, curY + 11, TEXT_PRIMARY, 0.72f, true);

        zona(btnX, curY + 6, 32, 20, () -> {
            String text = chirpComposer.texto().trim();
            if (!text.isEmpty()) {
                clique();
                String myTag = selectedHashtag.equals("#Todos") ? "#General" : selectedHashtag;
                SocialModel.ChirpPost newChirp = SocialNetworkManager.get().addChirp(getMyName(), getMyUUID(), myTag, text);
                BridgeNetworking.sendToServer(SocialActionPacket.postChirp(getMyName(), getMyUUID(), myTag, text));
                chirpComposer.texto("");
                chirpComposer.foco(false);
            }
        });
        curY += 38;

        // Chirps List
        for (SocialModel.ChirpPost chirp : chirps) {
            if (!selectedHashtag.equals("#Todos") && !chirp.tag.equalsIgnoreCase(selectedHashtag)) {
                continue;
            }

            int cardH = 50;
            if (curY + cardH >= contentY && curY <= contentY + contentH) {
                t.arred(6, curY, W - 12, cardH, 6, GROUP_BG);
                t.contorno(6, curY, W - 12, cardH, 6, GROUP_BORDER);

                drawAvatar(10, curY + 6, chirp.author);
                t.texto(chirp.author, 26, curY + 6, TEXT_PRIMARY, 0.8f, true);
                t.texto(chirp.tag, 26 + t.largura(chirp.author, 0.8f) + 4, curY + 6, ACCENT_BLUE, 0.7f, false);
                t.texto("hace " + formatTime(chirp.timestamp), W - 48, curY + 6, TEXT_TERTIARY, 0.65f, false);

                // Content
                String body = chirp.content;
                if (body.length() > 44) body = body.substring(0, 41) + "...";
                t.texto(body, 10, curY + 20, TEXT_PRIMARY, 0.72f, false);

                // Actions: Like ❤️ & Cast as Live Ticker 📺
                int actY = curY + 34;
                boolean liked = chirp.isLikedBy(getMyName());
                int hColor = liked ? ACCENT_PINK : TEXT_SECONDARY;
                Glifo.CORACAO.desenhar(t, 10, actY, 0.75f, hColor);
                t.texto(String.valueOf(chirp.likes), 20, actY + 1, hColor, 0.7f, false);

                zona(10, actY - 2, 26, 14, () -> {
                    clique();
                    SocialNetworkManager.get().toggleLikeChirp(chirp.id, getMyName());
                    BridgeNetworking.sendToServer(SocialActionPacket.likeChirp(chirp.id, getMyName()));
                });

                // "Proyectar Ticker en Pantalla / Desvincular"
                int castX = W - 30;
                boolean isThisChirpCasted = isPostCurrentlyCasted(chirp.id);
                boolean chirpCastHover = apertado(castX - 2, actY - 2, 20, 14);
                int cBg = isThisChirpCasted ? (chirpCastHover ? 0xFFFF453A : 0xAAFF3B30) : (chirpCastHover ? 0xFF2C2C2E : 0);
                if (cBg != 0) {
                    t.arred(castX - 2, actY - 2, 20, 14, 3, cBg);
                }
                Glifo.TRANSMITIR.desenhar(t, castX, actY - 1, 0.8f, isThisChirpCasted ? 0xFFFFFFFF : ACCENT_BLUE);
                zona(castX - 2, actY - 2, 20, 14, () -> {
                    clique();
                    if (isThisChirpCasted) {
                        BlockPos active = findActiveCastScreen();
                        if (active != null) {
                            stopCasting(active);
                            return;
                        }
                    }
                    castTargetMode = CineBlocoLinkManager.SocialMode.LIVE_TICKER;
                    castTargetTitle = chirp.tag;
                    castTargetAuthor = chirp.author;
                    castTargetText = chirp.content;
                    castTargetMediaId = chirp.id;
                    showCastSheet = true;
                });
            }
            curY += cardH + 6;
        }

        t.soltar();
    }

    // =========================================================================
    // 4. TAB 2: PERATOK (Reels & Highlights)
    // =========================================================================

    private void renderTokReels(int contentY, int contentH) {
        List<SocialModel.TokClip> clips = SocialNetworkManager.get().getClips();
        if (clips.isEmpty()) {
            int emptyY = contentY + contentH / 2 - 32;
            Glifo.PLAY.desenhar(t, W / 2.0f - 8, emptyY, 1.8f, ACCENT_GOLD);
            t.meioDe("Aún no hay Reels en PeraTok", 0, W, emptyY + 24, TEXT_PRIMARY, 0.82f, true);
            t.meioDe("Comparte tus mejores momentos y videos", 0, W, emptyY + 36, TEXT_SECONDARY, 0.65f, false);

            int btnW = 110;
            int btnX = (W - btnW) / 2;
            int btnY = emptyY + 52;
            t.arred(btnX, btnY, btnW, 20, 5, ACCENT_GOLD);
            t.meioDe("📹 Subir Primer Reel", btnX, btnW, btnY + 5, 0xFF000000, 0.72f, true);
            zona(btnX, btnY, btnW, 20, () -> {
                clique();
                showComposeClipSheet = true;
                composeClipSheetMola.alvo(1.0f);
            });
            return;
        }

        if (activeClipIndex >= clips.size()) activeClipIndex = 0;
        SocialModel.TokClip clip = clips.get(activeClipIndex);

        // Vertical Full-Card Display
        int cardX = 4;
        int cardY = contentY + 2;
        int cardW = W - 8;
        int cardH = contentH - 4;

        // Gradient Card Background
        t.arred(cardX, cardY, cardW, cardH, 8, clip.gradientStart);
        t.faixas(cardX, cardY, cardW, cardH, clip.gradientStart, clip.gradientEnd, 1);
        t.contorno(cardX, cardY, cardW, cardH, 8, GROUP_BORDER);

        // Center Arcade / Film Icon
        Glifo.PLAY.desenhar(t, cardX + cardW / 2.0f - 8, cardY + cardH / 2.0f - 16, 2.0f, 0xFFFFFFFF);

        // Game / Reel Tag Pill
        int tagW = Math.round(t.largura(clip.gameOrVideo, 0.75f)) + 12;
        t.arred(cardX + 8, cardY + 10, tagW, 14, 7, 0x88000000);
        t.texto("🎮 " + clip.gameOrVideo, cardX + 12, cardY + 13, TEXT_PRIMARY, 0.70f, true);

        // Right Action Rail (TikTok Style)
        int railX = cardX + cardW - 24;
        int railY = cardY + cardH / 2.0f > 50 ? (int)(cardY + cardH * 0.40f) : cardY + 30;

        // 1. Creator Avatar
        drawAvatar(railX, railY, clip.creator);
        railY += 24;

        // 2. Animated Like Heart
        boolean liked = clip.isLikedBy(getMyName());
        int hColor = liked ? ACCENT_PINK : TEXT_PRIMARY;
        Glifo.CORACAO.desenhar(t, railX + 1, railY, 1.1f, hColor);
        t.meioDe(String.valueOf(clip.likes), railX - 4, 20, railY + 14, hColor, 0.65f, true);

        zona(railX - 2, railY - 2, 18, 24, () -> {
            clique();
            SocialNetworkManager.get().toggleLikeClip(clip.id, getMyName());
            BridgeNetworking.sendToServer(SocialActionPacket.likeClip(clip.id, getMyName()));
        });
        railY += 28;

        // 3. Comments Icon
        Glifo.TV.desenhar(t, railX + 1, railY, 1.0f, TEXT_PRIMARY);
        t.meioDe(String.valueOf(clip.comments), railX - 4, 20, railY + 13, TEXT_PRIMARY, 0.65f, false);
        railY += 26;

        // 4. CineSync / Drive-In Button 📺 (Proyectar Clip en CineBloco)
        boolean syncHover = apertado(railX - 2, railY, 18, 18);
        t.arred(railX - 2, railY, 18, 18, 5, syncHover ? 0xFF0A84FF : 0x99000000);
        Glifo.TRANSMITIR.desenhar(t, railX + 2, railY + 3, 0.95f, syncHover ? 0xFFFFFFFF : ACCENT_GOLD);

        zona(railX - 2, railY, 18, 18, () -> {
            clique();
            castTargetMode = CineBlocoLinkManager.SocialMode.CLIP_REEL;
            castTargetTitle = clip.title;
            castTargetAuthor = clip.creator;
            castTargetText = clip.musicTrack;
            castTargetMediaId = clip.id;
            showCastSheet = true;
        });

        // Bottom Info Bar
        int botY = cardY + cardH - 38;
        t.texto("@" + clip.creator, cardX + 8, botY, TEXT_PRIMARY, 0.85f, true);
        String titleStr = clip.title;
        if (titleStr.length() > 28) titleStr = titleStr.substring(0, 26) + "...";
        t.texto(titleStr, cardX + 8, botY + 11, TEXT_PRIMARY, 0.72f, false);

        // Audio Marquee Bar
        t.texto(clip.musicTrack, cardX + 8, botY + 22, TEXT_SECONDARY, 0.65f, false);

        // Previous / Next Clip Navigation Arrows
        if (activeClipIndex > 0) {
            zona(cardX, cardY, cardW - 30, 40, () -> {
                clique();
                activeClipIndex--;
            });
        }
        if (activeClipIndex < clips.size() - 1) {
            zona(cardX, cardY + cardH - 60, cardW - 30, 40, () -> {
                clique();
                activeClipIndex++;
            });
        }
    }

    // =========================================================================
    // 5. TAB 3: PERACLUB (Voice Spaces & Screen Stage)
    // =========================================================================

    private void renderClubSpaces(int contentY, int contentH) {
        if (activeInsideSpace != null) {
            renderActiveInsideSpace(contentY, contentH);
            return;
        }

        List<SocialModel.VoiceSpace> spaces = SocialNetworkManager.get().getSpaces();
        area(0, contentY, W, contentH, spacesScroll, false);

        int totalH = spaces.size() * 66 + 30;
        float scroll = spacesScroll.pos(Math.max(0, totalH - contentH));

        t.recortar(0, contentY, W, contentH);
        int curY = Math.round(contentY + 6 - scroll);

        for (SocialModel.VoiceSpace space : spaces) {
            if (curY + 58 >= contentY && curY <= contentY + contentH) {
                t.arred(6, curY, W - 12, 58, 6, GROUP_BG);
                t.contorno(6, curY, W - 12, 58, 6, GROUP_BORDER);

                // Live Pulsing Dot
                t.arred(10, curY + 8, 6, 6, 3, ACCENT_GREEN);
                t.texto("EN VIVO", 20, curY + 7, ACCENT_GREEN, 0.65f, true);
                t.texto(space.listenersCount + " oyentes", W - 52, curY + 7, TEXT_TERTIARY, 0.65f, false);

                // Space Title
                String title = space.title;
                if (title.length() > 30) title = title.substring(0, 28) + "...";
                t.texto(title, 10, curY + 18, TEXT_PRIMARY, 0.80f, true);

                // Speakers avatars row
                int spkX = 10;
                for (String spk : space.speakers) {
                    drawAvatar(spkX, curY + 34, spk);
                    spkX += 16;
                }
                t.texto("Host: @" + space.host, spkX + 2, curY + 38, TEXT_SECONDARY, 0.70f, false);

                // Tap to enter space
                zona(6, curY, W - 12, 58, () -> {
                    clique();
                    activeInsideSpace = space;
                });
            }
            curY += 64;
        }

        t.soltar();
    }

    private void renderActiveInsideSpace(int contentY, int contentH) {
        SocialModel.VoiceSpace space = activeInsideSpace;
        if (space == null) return;

        t.arred(4, contentY + 2, W - 8, contentH - 4, 8, GROUP_BG);
        t.contorno(4, contentY + 2, W - 8, contentH - 4, 8, GROUP_BORDER);

        // Header: Back arrow & Title
        int topY = contentY + 6;
        t.texto("← Salir", 8, topY, ACCENT_BLUE, 0.75f, true);
        zona(6, topY - 2, 34, 16, () -> {
            clique();
            activeInsideSpace = null;
        });

        t.meioDe(space.title, 40, W - 80, topY, TEXT_PRIMARY, 0.75f, true);
        t.texto("🎙️", W - 20, topY, ACCENT_GREEN, 0.8f, true);

        // 1. Stage Section: Oradores (Speakers)
        int stageY = contentY + 28;
        t.texto("ESCENARIO (ORADORES)", 10, stageY, TEXT_TERTIARY, 0.65f, true);

        int avatarX = 16;
        int avatarY = stageY + 14;
        for (String speaker : space.speakers) {
            boolean isHost = speaker.equals(space.host);
            boolean isTalking = VoiceChatBridge.isTalking(getMyUUID());

            // Green pulsating ring if talking
            if (isTalking) {
                t.arred(avatarX - 2, avatarY - 2, 22, 22, 11, ACCENT_GREEN);
            }
            drawAvatar(avatarX, avatarY, speaker);

            t.meioDe(speaker, avatarX - 10, 38, avatarY + 20, TEXT_PRIMARY, 0.65f, false);
            if (isHost) {
                t.meioDe("Host", avatarX - 10, 38, avatarY + 28, ACCENT_GOLD, 0.60f, true);
            }

            avatarX += 38;
        }

        // 2. Audience & Raising Hands Section
        int audY = stageY + 62;
        t.texto("OYENTES (" + space.listenersCount + ")", 10, audY, TEXT_TERTIARY, 0.65f, true);

        // 3. Stage Action: "Auditorio en Pantalla CineBloco" (Cast to screen!)
        int castStageY = contentH - 46;
        boolean stageHover = apertado(10, castStageY, W - 20, 20);
        t.arred(10, castStageY, W - 20, 20, 6, stageHover ? 0xFF0066CC : ACCENT_BLUE);
        Glifo.TV.desenhar(t, 16, castStageY + 4, 0.85f, TEXT_PRIMARY);
        t.meioDe("Proyectar Auditorio en CineBloco", 30, W - 50, castStageY + 5, TEXT_PRIMARY, 0.75f, true);

        zona(10, castStageY, W - 20, 20, () -> {
            clique();
            castTargetMode = CineBlocoLinkManager.SocialMode.STAGE_PODIUM;
            castTargetTitle = space.title;
            castTargetAuthor = space.host;
            castTargetText = "Oradores en directo";
            castTargetMediaId = space.id;
            showCastSheet = true;
        });

        // 4. Bottom Controls: Mute, Levantar Mano ✋, Reacciones (🎉, 🔥, 🏆, ❤️)
        int ctrlY = contentH - 22;
        boolean handRaised = space.handsRaised.contains(getMyName());

        // Raise Hand Button
        int handW = 44;
        t.arred(10, ctrlY, handW, 18, 5, handRaised ? ACCENT_GOLD : 0xFF2C2C2E);
        t.meioDe(handRaised ? "✋ Bajada" : "✋ Mano", 10, handW, ctrlY + 4, handRaised ? 0xFF000000 : TEXT_PRIMARY, 0.70f, true);

        zona(10, ctrlY, handW, 18, () -> {
            clique();
            SocialNetworkManager.get().toggleHandRaised(space.id, getMyName());
            BridgeNetworking.sendToServer(SocialActionPacket.raiseHand(space.id, getMyName()));
        });

        // Flying Reaction Emojis
        String[] emojis = {"🎉", "🔥", "🏆", "❤️"};
        int emjX = 60;
        for (String emj : emojis) {
            boolean emjHover = apertado(emjX, ctrlY, 18, 18);
            t.arred(emjX, ctrlY, 18, 18, 4, emjHover ? 0xFF3A3A3C : 0xFF2C2C2E);
            t.meioDe(emj, emjX, 18, ctrlY + 4, TEXT_PRIMARY, 0.70f, false);

            final String fEmj = emj;
            final int fX = emjX;
            zona(emjX, ctrlY, 18, 18, () -> {
                clique();
                spawnReactionParticle(fEmj, fX + 9, ctrlY);
                BridgeNetworking.sendToServer(SocialActionPacket.reaction(space.id, getMyName(), fEmj));
            });
            emjX += 22;
        }
    }

    private void spawnReactionParticle(String emoji, float startX, float startY) {
        ReactionParticle p = new ReactionParticle();
        p.emoji = emoji;
        p.x = startX;
        p.y = startY;
        p.vx = (float) ((Math.random() - 0.5f) * 1.5f);
        p.vy = (float) (-2.0f - Math.random() * 2.0f);
        p.alpha = 1.0f;
        p.scale = 0.8f;
        reactionParticles.add(p);
    }

    private void renderReactionParticles() {
        for (ReactionParticle p : reactionParticles) {
            t.texto(p.emoji, p.x, p.y, TEXT_PRIMARY, p.scale, true);
        }
    }

    // =========================================================================
    // 6. TAB 4: PERFIL (Profile & Stats)
    // =========================================================================

    private void renderProfile(int contentY, int contentH) {
        int cardX = 6;
        int cardY = contentY + 6;
        int cardW = W - 12;

        PeraGramAccount acc = PeraGramAccountManager.get().getAccount(getMyUUID(), getMyName());
        String handle = (acc != null) ? acc.username : getMyName().toLowerCase();
        String bio = (acc != null) ? acc.bio : "Gamer de Retrocraft & CineBloco";

        t.arred(cardX, cardY, cardW, 165, 8, GROUP_BG);
        t.contorno(cardX, cardY, cardW, 165, 8, GROUP_BORDER);

        // Big Avatar
        drawAvatar(cardX + cardW / 2 - 14, cardY + 12, handle);

        // Username & Bio
        t.meioDe("@" + handle, cardX, cardW, cardY + 44, TEXT_PRIMARY, 0.90f, true);
        t.meioDe(bio, cardX, cardW, cardY + 56, TEXT_SECONDARY, 0.65f, false);

        // Stats Row
        int statY = cardY + 76;
        t.linhaH(cardX + 10, statY - 4, cardW - 20, DIVIDER);

        int postCount = 0;
        for (SocialModel.GramPost gp : SocialNetworkManager.get().getGramPosts()) {
            if (getMyUUID().equals(gp.authorUUID) || handle.equalsIgnoreCase(gp.author)) postCount++;
        }

        t.meioDe(String.valueOf(postCount), cardX, cardW / 3, statY, ACCENT_BLUE, 0.85f, true);
        t.meioDe("Posts", cardX, cardW / 3, statY + 11, TEXT_TERTIARY, 0.65f, false);

        t.meioDe("0", cardX + cardW / 3, cardW / 3, statY, ACCENT_PINK, 0.85f, true);
        t.meioDe("Seguidores", cardX + cardW / 3, cardW / 3, statY + 11, TEXT_TERTIARY, 0.65f, false);

        int evoWins = com.sammwy.retrocraftcinebloco.tournament.TournamentStatsManager.get().getOrCreateStats(getMyName()).tournamentsWon;
        t.meioDe("🏆 " + evoWins, cardX + 2 * cardW / 3, cardW / 3, statY, ACCENT_GOLD, 0.85f, true);
        t.meioDe("EVO Wins", cardX + 2 * cardW / 3, cardW / 3, statY + 11, TEXT_TERTIARY, 0.65f, false);

        t.linhaH(cardX + 10, statY + 24, cardW - 20, DIVIDER);

        // Buttons Row: [ ✏️ Editar Perfil ] and [ 🔒 Bloquear ]
        int btnW = (cardW - 24) / 2;
        int editY = cardY + 120;

        boolean editHover = apertado(cardX + 10, editY, btnW, 22);
        t.arred(cardX + 10, editY, btnW, 22, 6, editHover ? 0xFF0066CC : ACCENT_BLUE);
        t.meioDe("✏️ Editar Perfil", cardX + 10, btnW, editY + 6, TEXT_PRIMARY, 0.68f, true);
        zona(cardX + 10, editY, btnW, 22, () -> {
            clique();
            showEditProfileSheet = true;
            editProfileSheetMola.alvo(1.0f);
            if (acc != null) {
                editDisplayName.texto(acc.displayName);
                editBio.texto(acc.bio);
                editBiometrics = acc.useBiometrics;
            }
        });

        int lockX = cardX + 14 + btnW;
        boolean lockHover = apertado(lockX, editY, btnW, 22);
        t.arred(lockX, editY, btnW, 22, 6, lockHover ? 0xFF3A3A3C : 0xFF2C2C2E);
        t.meioDe("🔒 Bloquear", lockX, btnW, editY + 6, TEXT_PRIMARY, 0.68f, false);
        zona(lockX, editY, btnW, 22, () -> {
            clique();
            PeraGramAccountManager.get().logout(getMyUUID(), getMyName());
            DynamicIslandHud.toast("🔒", "Sesión Bloqueada", "PeraGram protegido con Touch ID", 0xFF8E8E93, 80);
        });
    }

    private void renderEditProfileSheet() {
        if (!showEditProfileSheet && editProfileSheetMola.get() <= 0.01f) return;
        int sheetH = 185;
        int sheetY = folha(editProfileSheetMola, W, sheetH, 0xFF1C1C1E, () -> {
            showEditProfileSheet = false;
            editProfileSheetMola.ir(0f);
        });
        if (sheetY == Integer.MIN_VALUE) return;

        t.meioDe("✏️ Editar Perfil", 0, W, sheetY + 8, TEXT_PRIMARY, 0.95f, true);

        // Display Name
        t.texto("Nombre visible:", 10, sheetY + 24, TEXT_SECONDARY, 0.60f, false);
        t.arred(10, sheetY + 34, W - 20, 18, 4, 0xFF2C2C2E);
        editDisplayName.desenhar(t, 14, sheetY + 38, W - 28, 12, "Tu nombre...", TEXT_PRIMARY, 0);
        zona(10, sheetY + 34, W - 20, 18, () -> {
            editDisplayName.foco(true);
            editDisplayName.tocar(t, mx);
        });

        // Bio
        t.texto("Biografía:", 10, sheetY + 56, TEXT_SECONDARY, 0.60f, false);
        t.arred(10, sheetY + 66, W - 20, 20, 4, 0xFF2C2C2E);
        editBio.desenhar(t, 14, sheetY + 70, W - 28, 14, "Tu biografía...", TEXT_PRIMARY, 0);
        zona(10, sheetY + 66, W - 20, 20, () -> {
            editBio.foco(true);
            editBio.tocar(t, mx);
        });

        // Touch ID toggle
        int toggleY = sheetY + 92;
        t.arred(10, toggleY, W - 20, 18, 4, 0xFF2C2C2E);
        t.texto("🔒 Touch ID / Huella:", 14, toggleY + 5, TEXT_PRIMARY, 0.62f, false);
        String toggleText = editBiometrics ? "✔ ACTIVADO" : "DESACTIVADO";
        int toggleCol = editBiometrics ? ACCENT_GREEN : TEXT_TERTIARY;
        t.meioDe(toggleText, W - 74, 60, toggleY + 5, toggleCol, 0.62f, true);
        zona(10, toggleY, W - 20, 18, () -> {
            clique();
            editBiometrics = !editBiometrics;
        });

        // Save button
        int saveY = sheetY + 118;
        boolean saveHover = apertado(10, saveY, W - 20, 22);
        t.arred(10, saveY, W - 20, 22, 6, saveHover ? 0xFF0066CC : ACCENT_BLUE);
        t.meioDe("✔ Guardar Cambios", 10, W - 20, saveY + 6, TEXT_PRIMARY, 0.75f, true);
        zona(10, saveY, W - 20, 22, () -> {
            clique();
            PeraGramAccountManager.get().updateAccount(getMyUUID(), getMyName(), editDisplayName.texto(), editBio.texto(), editBiometrics);
            showEditProfileSheet = false;
            editProfileSheetMola.ir(0f);
            DynamicIslandHud.toast("👤", "Perfil Actualizado", "Tus datos se guardaron con éxito", 0xFF30D158, 80);
        });

        // Cancel
        t.meioDe("Cancelar", 0, W, sheetY + sheetH - 14, TEXT_SECONDARY, 0.70f, false);
        zona(W / 2 - 25, sheetY + sheetH - 17, 50, 14, () -> {
            showEditProfileSheet = false;
            editProfileSheetMola.ir(0f);
        });
    }

    private void renderComposeClipSheet() {
        if (!showComposeClipSheet && composeClipSheetMola.get() <= 0.01f) return;
        int sheetH = 185;
        int sheetY = folha(composeClipSheetMola, W, sheetH, 0xFF1C1C1E, () -> {
            showComposeClipSheet = false;
            composeClipSheetMola.ir(0f);
        });
        if (sheetY == Integer.MIN_VALUE) return;

        t.meioDe("📹 Subir Reel a PeraTok", 0, W, sheetY + 8, ACCENT_GOLD, 0.95f, true);

        // Title
        t.texto("Título / Descripción del Reel:", 10, sheetY + 24, TEXT_SECONDARY, 0.60f, false);
        t.arred(10, sheetY + 34, W - 20, 18, 4, 0xFF2C2C2E);
        clipTitleInput.desenhar(t, 14, sheetY + 38, W - 28, 12, "Mi mejor jugada / Combo...", TEXT_PRIMARY, 0);
        zona(10, sheetY + 34, W - 20, 18, () -> {
            clipTitleInput.foco(true);
            clipTitleInput.tocar(t, mx);
        });

        // Music / Audio track
        t.texto("Audio / Canción / Tag:", 10, sheetY + 56, TEXT_SECONDARY, 0.60f, false);
        t.arred(10, sheetY + 66, W - 20, 18, 4, 0xFF2C2C2E);
        clipMusicInput.desenhar(t, 14, sheetY + 70, W - 28, 12, "Audio Original / #Minecraft", TEXT_PRIMARY, 0);
        zona(10, sheetY + 66, W - 20, 18, () -> {
            clipMusicInput.foco(true);
            clipMusicInput.tocar(t, mx);
        });

        // Video URL / Fuente
        t.texto("Video / URL MP4 (Opcional):", 10, sheetY + 88, TEXT_SECONDARY, 0.60f, false);
        t.arred(10, sheetY + 98, W - 20, 18, 4, 0xFF2C2C2E);
        clipVideoUrlInput.desenhar(t, 14, sheetY + 102, W - 28, 12, "https://... o nombre clip", TEXT_PRIMARY, 0);
        zona(10, sheetY + 98, W - 20, 18, () -> {
            clipVideoUrlInput.foco(true);
            clipVideoUrlInput.tocar(t, mx);
        });

        // Action: Publish
        int pubY = sheetY + 124;
        boolean pubHover = apertado(10, pubY, W - 20, 22);
        t.arred(10, pubY, W - 20, 22, 6, pubHover ? 0xFFE5A100 : ACCENT_GOLD);
        t.meioDe("Publicar Reel en PeraTok 🚀", 10, W - 20, pubY + 6, 0xFF000000, 0.75f, true);
        zona(10, pubY, W - 20, 22, () -> {
            clique();
            String title = clipTitleInput.texto().trim();
            if (title.isEmpty()) title = "Reel de @" + getMyName();
            String music = clipMusicInput.texto().trim();
            if (music.isEmpty()) music = "Audio Original - @" + getMyName();
            String vUrl = clipVideoUrlInput.texto().trim();
            String game = vUrl.isEmpty() ? "Minecraft Reel" : vUrl;

            SocialNetworkManager.get().addClip(title, getMyName(), getMyUUID(), music, game);
            clipTitleInput.texto("");
            clipMusicInput.texto("");
            clipVideoUrlInput.texto("");
            showComposeClipSheet = false;
            composeClipSheetMola.ir(0f);
            DynamicIslandHud.toast("📹", "Reel Publicado", title, 0xFFFFD60A, 100);
        });

        // Cancel
        t.meioDe("Cancelar", 0, W, sheetY + sheetH - 14, TEXT_SECONDARY, 0.70f, false);
        zona(W / 2 - 25, sheetY + sheetH - 17, 50, 14, () -> {
            showComposeClipSheet = false;
            composeClipSheetMola.ir(0f);
        });
    }

    private void renderAccountCreationScreen() {
        t.ret(0, Y0, W, H, SYSTEM_BG);

        int cardW = W - 16;
        int cardH = 175;
        int cardX = 8;
        int cardY = Y0 + (H - cardH) / 2;

        t.arred(cardX, cardY, cardW, cardH, 10, GROUP_BG);
        t.contorno(cardX, cardY, cardW, cardH, 10, GROUP_BORDER);

        Glifo.FOTO.desenhar(t, W / 2.0f - 8, cardY + 10, 1.4f, ACCENT_PINK);
        t.meioDe("CREAR CUENTA PERAGRAM", cardX, cardW, cardY + 30, TEXT_PRIMARY, 0.75f, true);
        t.meioDe("Sin bots • Perfil 100% de jugador", cardX, cardW, cardY + 41, TEXT_SECONDARY, 0.60f, false);

        if (regUsername.texto().isEmpty()) {
            regUsername.texto(getMyName().toLowerCase());
        }
        if (regBio.texto().isEmpty()) {
            regBio.texto("Gamer de Retrocraft y CineBloco");
        }

        // Username Field
        t.texto("Usuario (@):", cardX + 10, cardY + 54, TEXT_SECONDARY, 0.60f, false);
        regUsername.desenhar(t, cardX + 10, cardY + 64, cardW - 20, 18, "usuario", TEXT_PRIMARY, 0);
        zona(cardX + 10, cardY + 64, cardW - 20, 18, () -> {
            regUsername.foco(true);
            regUsername.tocar(t, mx);
        });

        // Bio Field
        t.texto("Biografía:", cardX + 10, cardY + 86, TEXT_SECONDARY, 0.60f, false);
        regBio.desenhar(t, cardX + 10, cardY + 96, cardW - 20, 18, "Escribe tu bio...", TEXT_PRIMARY, 0);
        zona(cardX + 10, cardY + 96, cardW - 20, 18, () -> {
            regBio.foco(true);
            regBio.tocar(t, mx);
        });

        // Biometric toggle
        int bioToggleY = cardY + 120;
        t.arred(cardX + 10, bioToggleY, cardW - 20, 18, 5, 0xFF2C2C2E);
        t.texto("🔒 Touch ID / Huella:", cardX + 16, bioToggleY + 5, TEXT_PRIMARY, 0.62f, false);
        String bioState = regBiometricsEnabled ? "✔ ACTIVADO" : "DESACTIVADO";
        int bioCol = regBiometricsEnabled ? ACCENT_GREEN : TEXT_TERTIARY;
        t.meioDe(bioState, cardX + cardW - 70, 60, bioToggleY + 5, bioCol, 0.62f, true);
        zona(cardX + 10, bioToggleY, cardW - 20, 18, () -> {
            clique();
            regBiometricsEnabled = !regBiometricsEnabled;
        });

        // Action Button: Create Account
        int btnY = cardY + 144;
        boolean hover = apertado(cardX + 10, btnY, cardW - 20, 22);
        t.arred(cardX + 10, btnY, cardW - 20, 22, 6, hover ? 0xFF0066CC : ACCENT_BLUE);
        t.meioDe("Crear Cuenta con Touch ID 👆", cardX + 10, cardW - 20, btnY + 6, TEXT_PRIMARY, 0.72f, true);

        zona(cardX + 10, btnY, cardW - 20, 22, () -> {
            clique();
            String u = regUsername.texto().trim();
            String b = regBio.texto().trim();
            PeraGramAccountManager.get().createAccount(u, getMyName(), b, getMyUUID(), getMyName(), regBiometricsEnabled);
            com.sammwy.retrocraftcinebloco.client.hud.DynamicIslandHud.toast("📸", "PeraGram Activado", "Cuenta @" + u + " lista con Touch ID", 0xFF30D158, 120);
        });
    }

    private void renderBiometricAuthScreen(PeraGramAccount account) {
        t.ret(0, Y0, W, H, SYSTEM_BG);

        int cardW = W - 20;
        int cardH = 160;
        int cardX = 10;
        int cardY = Y0 + (H - cardH) / 2;

        t.arred(cardX, cardY, cardW, cardH, 12, GROUP_BG);
        t.contorno(cardX, cardY, cardW, cardH, 12, touchIdSuccessFlash ? ACCENT_GREEN : GROUP_BORDER);

        int sensorX = W / 2;
        int sensorY = cardY + 52;

        // Animated Touch ID Sensor
        touchIdPulse.ir(touchIdSuccessFlash ? 1.25f : 1.0f);
        float scale = touchIdPulse.get();
        int r = Math.round(22 * scale);
        int ringColor = touchIdSuccessFlash ? ACCENT_GREEN : ACCENT_BLUE;

        // Outer glow
        t.arred(sensorX - r, sensorY - r, r * 2, r * 2, r, touchIdSuccessFlash ? 0x3330D158 : 0x220A84FF);
        t.contorno(sensorX - r, sensorY - r, r * 2, r * 2, r, ringColor);

        // Concentric fingerprint ridges & laser scan bar
        if (!touchIdSuccessFlash) {
            t.contorno(sensorX - r + 5, sensorY - r + 5, (r - 5) * 2, (r - 5) * 2, r - 5, 0x440A84FF);
            t.contorno(sensorX - r + 10, sensorY - r + 10, (r - 10) * 2, (r - 10) * 2, r - 10, 0x330A84FF);

            long time = System.currentTimeMillis();
            float laserPos = ((time % 1400) / 1400f);
            int laserY = Math.round(sensorY - r + 4 + laserPos * ((r - 4) * 2));
            int laserW = Math.round((float) Math.sqrt(Math.max(0, r * r - (laserY - sensorY) * (laserY - sensorY))) * 1.6f);
            if (laserW > 4) {
                t.linhaH(sensorX - laserW / 2, laserY, laserW, 0xFF00E5FF);
            }
        }

        // Center Icon
        Glifo.PESSOA.desenhar(t, sensorX - 6, sensorY - 6, 1.3f, touchIdSuccessFlash ? ACCENT_GREEN : TEXT_PRIMARY);

        t.meioDe("Touch ID para PeraGram", cardX, cardW, cardY + 12, TEXT_PRIMARY, 0.85f, true);
        String sub = touchIdSuccessFlash ? "✔ Identidad Verificada" : ("Inicia sesión como @" + (account != null ? account.username : getMyName()));
        t.meioDe(sub, cardX, cardW, cardY + 86, touchIdSuccessFlash ? ACCENT_GREEN : TEXT_SECONDARY, 0.68f, touchIdSuccessFlash);

        int btnY = cardY + 122;
        boolean hover = apertado(cardX + 12, btnY, cardW - 24, 24);
        int btnBg = touchIdSuccessFlash ? 0xFF145428 : (hover ? 0xFF0066CC : ACCENT_BLUE);
        t.arred(cardX + 12, btnY, cardW - 24, 24, 6, btnBg);
        String btnText = touchIdSuccessFlash ? "✔ Desbloqueado" : "👆 Escanear Huella Digital";
        t.meioDe(btnText, cardX + 12, cardW - 24, btnY + 7, TEXT_PRIMARY, 0.72f, true);

        Runnable doUnlock = () -> {
            clique();
            touchIdSuccessFlash = true;
            touchIdPulse.ir(1.3f);
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) {
                mc.player.level().playSound(mc.player, mc.player.blockPosition(), net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP, net.minecraft.sounds.SoundSource.PLAYERS, 0.9f, 1.4f);
            }
            PeraGramAccountManager.get().setAuthenticated(getMyUUID(), getMyName(), true);
            DynamicIslandHud.toast("🔑", "Touch ID Verificado", "Bienvenido @" + (account != null ? account.username : getMyName()), 0xFF30D158, 100);
        };

        zona(cardX + 12, btnY, cardW - 24, 24, doUnlock);
        zona(sensorX - r, sensorY - r, r * 2, r * 2, doUnlock);
    }

    // =========================================================================
    // 7. SCREEN CAST & UNLINK HELPERS
    // =========================================================================

    private BlockPos findActiveCastScreen() {
        for (Map.Entry<BlockPos, CineBlocoLinkManager.ScreenLinkConfig> entry : CineBlocoLinkManager.getClientCache().entrySet()) {
            if (entry.getValue() != null && entry.getValue().socialMode != CineBlocoLinkManager.SocialMode.NONE) {
                return entry.getKey();
            }
        }
        return null;
    }

    private boolean isPostCurrentlyCasted(String id) {
        if (id == null || id.isEmpty()) return false;
        for (CineBlocoLinkManager.ScreenLinkConfig cfg : CineBlocoLinkManager.getClientCache().values()) {
            if (cfg != null && cfg.socialMode != CineBlocoLinkManager.SocialMode.NONE) {
                if (id.equals(cfg.socialMediaId) || id.equals(cfg.socialTitle)) {
                    return true;
                }
            }
        }
        return false;
    }

    private void stopCasting(BlockPos pos) {
        if (pos == null) return;
        BridgeNetworking.sendToServer(SocialActionPacket.stopCast(pos));
        CineBlocoLinkManager.ScreenLinkConfig cfg = CineBlocoLinkManager.getClientConfig(pos);
        cfg.socialMode = CineBlocoLinkManager.SocialMode.NONE;
        cfg.socialTitle = "";
        cfg.socialAuthor = "";
        cfg.socialText = "";
        cfg.socialMediaId = "";
        cfg.socialLikes = 0;
        CineBlocoLinkManager.setClientConfig(pos, cfg);
        DynamicIslandHud.toast("📺", "Pantalla Desvinculada", "Proyección social detenida", 0xFF8E8E93, 80);
    }

    // =========================================================================
    // 8. MODAL BOTTOM SHEETS (Folhas)
    // =========================================================================

    private void renderCastSheet() {
        // Dim Background
        t.ret(0, Y0, W, H, 0xAA000000);
        zona(0, Y0, W, H, () -> showCastSheet = false);

        BlockPos currentActive = findActiveCastScreen();
        // Sheet Panel
        int sheetH = (currentActive != null) ? 170 : 142;
        int sheetY = Y0 + H - sheetH;
        t.arred(0, sheetY, W, sheetH, 12, GROUP_BG);
        t.contorno(0, sheetY, W, sheetH, 12, GROUP_BORDER);

        // Handle indicator
        t.arred(W / 2 - 14, sheetY + 4, 28, 3, 2, DIVIDER);

        t.texto("TRANSMITIR A CINEBLOCO", 10, sheetY + 12, ACCENT_BLUE, 0.75f, true);

        int itemY = sheetY + 24;

        if (currentActive != null) {
            boolean stopHover = apertado(8, itemY, W - 16, 20);
            t.arred(8, itemY, W - 16, 20, 6, stopHover ? 0xFFFF453A : 0x33FF453A);
            t.contorno(8, itemY, W - 16, 20, 6, 0xFFFF453A);
            Glifo.TRANSMITIR.desenhar(t, 14, itemY + 4, 0.85f, 0xFFFFFFFF);
            t.texto("🛑 Desvincular Pantalla en Vivo", 28, itemY + 5, 0xFFFFD2D2, 0.70f, true);
            zona(8, itemY, W - 16, 20, () -> {
                clique();
                stopCasting(currentActive);
                showCastSheet = false;
            });
            itemY += 24;
        }

        t.texto("Selecciona una pantalla receptora:", 10, itemY, TEXT_SECONDARY, 0.65f, false);
        itemY += 12;

        List<ScreenBlockEntity> screens = new ArrayList<>(Aparelhos.perto());
        Minecraft mc = Minecraft.getInstance();
        if (screens.isEmpty() && mc.level != null && mc.player != null) {
            ScreenBlockEntity nearby = CineBlocoLinkManager.findNearestCineBlocoScreen(mc.level, mc.player.blockPosition(), 36);
            if (nearby != null) {
                screens.add(nearby);
            }
        }

        if (screens.isEmpty()) {
            t.meioDe("No hay pantallas CineBloco a menos de 36m", 0, W, itemY + 14, TEXT_TERTIARY, 0.70f, false);
        } else {
            for (ScreenBlockEntity screen : screens) {
                if (itemY + 22 > sheetY + sheetH - 24) break;

                ScreenBlockEntity master = (mc.level != null) ? CineBlocoLinkManager.resolveMasterScreen(mc.level, screen.getBlockPos()) : screen;
                BlockPos pos = (master != null) ? master.getBlockPos() : screen.getBlockPos();
                boolean isCurrent = currentActive != null && currentActive.equals(pos);
                double dist = (mc.player != null) ? Math.sqrt(mc.player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5)) : 10.0;
                String name = "Pantalla [" + pos.getX() + ", " + pos.getY() + ", " + pos.getZ() + "] (" + String.format(Locale.ROOT, "%.1fm", dist) + ")" + (isCurrent ? " (EN VIVO)" : "");

                boolean hover = apertado(8, itemY, W - 16, 22);
                t.arred(8, itemY, W - 16, 22, 6, isCurrent ? (hover ? 0xFF3A1014 : 0xFF221113) : (hover ? 0xFF2C2C2E : 0xFF141416));
                if (isCurrent) t.contorno(8, itemY, W - 16, 22, 6, 0xFFFF453A);
                Glifo.TV.desenhar(t, 14, itemY + 5, 0.85f, isCurrent ? 0xFFFF453A : ACCENT_BLUE);
                t.texto(name, 28, itemY + 6, isCurrent ? 0xFFFFB3B8 : TEXT_PRIMARY, 0.70f, false);

                zona(8, itemY, W - 16, 22, () -> {
                    clique();
                    if (isCurrent) {
                        stopCasting(pos);
                        showCastSheet = false;
                        return;
                    }
                    showCastSheet = false;
                    BridgeNetworking.sendToServer(SocialActionPacket.castScreen(
                            pos, castTargetMode, castTargetTitle, castTargetAuthor, castTargetText, castTargetMediaId));

                    CineBlocoLinkManager.ScreenLinkConfig cfg = CineBlocoLinkManager.getClientConfig(pos);
                    cfg.socialMode = castTargetMode;
                    cfg.socialTitle = castTargetTitle;
                    cfg.socialAuthor = castTargetAuthor;
                    cfg.socialText = castTargetText;
                    cfg.socialMediaId = castTargetMediaId;
                    cfg.socialLikes = 1;
                    CineBlocoLinkManager.setClientConfig(pos, cfg);

                    DynamicIslandHud.toast("📺", "Transmitiendo a CineBloco", "Publicación proyectada en pantalla", 0xFF0A84FF, 100);
                });
                itemY += 25;
            }
        }

        // Cancel Button
        int cancelY = sheetY + sheetH - 22;
        boolean cancelHover = apertado(10, cancelY, W - 20, 18);
        t.arred(10, cancelY, W - 20, 18, 5, cancelHover ? 0xFF3A3A3C : 0xFF2C2C2E);
        t.meioDe("Cancelar", 10, W - 20, cancelY + 4, TEXT_PRIMARY, 0.72f, false);
        zona(10, cancelY, W - 20, 18, () -> {
            clique();
            showCastSheet = false;
        });
    }

    private void renderComposePostSheet() {
        if (!showComposePostSheet && composePostSheetMola.get() <= 0.01f) return;
        int sheetH = 185;
        int sheetY = folha(composePostSheetMola, W, sheetH, GROUP_BG, () -> {
            showComposePostSheet = false;
            composePostSheetMola.ir(0f);
        });
        if (sheetY == Integer.MIN_VALUE) return;

        t.meioDe("📸 Nueva Publicación", 0, W, sheetY + 8, ACCENT_PINK, 0.95f, true);

        // [ 📸 Tomar Foto con la Cámara ] Action Button
        int camBtnY = sheetY + 22;
        boolean camHover = apertado(10, camBtnY, W - 20, 22);
        t.arred(10, camBtnY, W - 20, 22, 6, camHover ? 0xFFE0244C : ACCENT_PINK);
        t.meioDe("📸 Tomar Foto con la Cámara", 10, W - 20, camBtnY + 6, TEXT_PRIMARY, 0.78f, true);
        zona(10, camBtnY, W - 20, 22, () -> {
            clique();
            Minecraft mc = Minecraft.getInstance();
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.2F));
            Visor.fotografar((NativeImage img) -> {
                Galeria.salvar(img, (String photoId) -> {
                    selectedPhotoForPost = photoId;
                    mc.execute(() -> {
                        mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.2F));
                        DynamicIslandHud.toast("📸", "Foto Capturada", "Seleccionada para publicar", 0xFFFF2D55, 80);
                    });
                });
            });
        });

        // Photo Picker Row
        List<String> photos = Galeria.fotos();
        if (selectedPhotoForPost == null && !photos.isEmpty()) {
            selectedPhotoForPost = photos.get(0);
        }
        int photoPickY = sheetY + 48;
        t.texto("Carrete de Fotos:", 10, photoPickY, TEXT_SECONDARY, 0.60f, false);

        int pX = 10;
        if (!photos.isEmpty()) {
            for (int i = 0; i < Math.min(4, photos.size()); i++) {
                String pId = photos.get(i);
                boolean selected = pId.equals(selectedPhotoForPost);
                int thumbSize = 24;
                t.arred(pX, photoPickY + 10, thumbSize, thumbSize, 4, selected ? ACCENT_PINK : 0xFF2C2C2E);
                t.recortar(pX + 1, photoPickY + 11, thumbSize - 2, thumbSize - 2);
                boolean drawn = Galeria.desenhar(t, pId, pX + 1, photoPickY + 11, thumbSize - 2, thumbSize - 2, 0xFFFFFFFF);
                if (!drawn) {
                    Glifo.FOTO.desenhar(t, pX + 5, photoPickY + 14, 0.7f, TEXT_SECONDARY);
                }
                t.soltar();
                if (selected) {
                    t.contorno(pX, photoPickY + 10, thumbSize, thumbSize, 4, ACCENT_PINK);
                }

                final String curPid = pId;
                zona(pX, photoPickY + 10, thumbSize, thumbSize, () -> {
                    clique();
                    selectedPhotoForPost = curPid;
                });
                pX += thumbSize + 4;
            }
        } else {
            t.texto("(Sin fotos previas, toma una con el botón)", 10, photoPickY + 14, TEXT_TERTIARY, 0.60f, false);
        }

        // Caption Field
        int capY = sheetY + 86;
        t.texto("Pie de Foto:", 10, capY, TEXT_SECONDARY, 0.60f, false);
        composerCaption.desenhar(t, 10, capY + 10, W - 20, 22, "Escribe un pie de foto...", TEXT_PRIMARY, 0);
        zona(10, capY + 10, W - 20, 22, () -> {
            composerCaption.foco(true);
            composerCaption.tocar(t, mx);
        });

        // Submit Button
        int btnY = sheetY + 124;
        boolean hover = apertado(10, btnY, W - 20, 22);
        t.arred(10, btnY, W - 20, 22, 6, hover ? 0xFF0066CC : ACCENT_BLUE);
        t.meioDe("Publicar en PeraGram 🚀", 10, W - 20, btnY + 6, TEXT_PRIMARY, 0.78f, true);

        zona(10, btnY, W - 20, 22, () -> {
            clique();
            String caption = composerCaption.texto().trim();
            if (caption.isEmpty()) caption = "Foto en CineBloco City";

            if (selectedPhotoForPost == null) {
                if (!photos.isEmpty()) {
                    selectedPhotoForPost = photos.get(0);
                } else {
                    Minecraft mc = Minecraft.getInstance();
                    final String finalCap = caption;
                    Visor.fotografar((NativeImage img) -> {
                        Galeria.salvar(img, (String autoPhotoId) -> {
                            selectedPhotoForPost = autoPhotoId;
                            SocialNetworkManager.get().addGramPost(getMyName(), getMyUUID(), autoPhotoId, finalCap, "CineBloco City");
                            BridgeNetworking.sendToServer(SocialActionPacket.postGram(getMyName(), getMyUUID(), autoPhotoId, finalCap, "CineBloco City"));
                            mc.execute(() -> {
                                DynamicIslandHud.toast("📸", "Publicado en PeraGram", finalCap, 0xFFFF2D55, 100);
                            });
                        });
                    });
                    composerCaption.texto("");
                    composerCaption.foco(false);
                    showComposePostSheet = false;
                    composePostSheetMola.ir(0f);
                    activeTab = 0;
                    return;
                }
            }

            SocialNetworkManager.get().addGramPost(getMyName(), getMyUUID(), selectedPhotoForPost, caption, "CineBloco City");
            BridgeNetworking.sendToServer(SocialActionPacket.postGram(getMyName(), getMyUUID(), selectedPhotoForPost, caption, "CineBloco City"));
            composerCaption.texto("");
            composerCaption.foco(false);
            showComposePostSheet = false;
            composePostSheetMola.ir(0f);
            activeTab = 0;
            DynamicIslandHud.toast("📸", "Publicado en PeraGram", caption, 0xFFFF2D55, 100);
        });

        // Cancel
        int cancelY = sheetY + sheetH - 14;
        t.meioDe("Cancelar", 0, W, cancelY, TEXT_SECONDARY, 0.65f, false);
        zona(W / 2 - 25, cancelY - 3, 50, 14, () -> {
            showComposePostSheet = false;
            composePostSheetMola.ir(0f);
        });
    }

    private void renderCreateSpaceSheet() {
        if (!showCreateSpaceSheet && createSpaceSheetMola.get() <= 0.01f) return;
        int sheetH = 140;
        int sheetY = folha(createSpaceSheetMola, W, sheetH, GROUP_BG, () -> {
            showCreateSpaceSheet = false;
            createSpaceSheetMola.ir(0f);
        });
        if (sheetY == Integer.MIN_VALUE) return;

        t.meioDe("🎙️ Iniciar Sala en PeraClub", 0, W, sheetY + 8, ACCENT_GREEN, 0.95f, true);

        int fldY = sheetY + 28;
        t.texto("Título del Espacio:", 10, fldY, TEXT_SECONDARY, 0.60f, false);
        spaceTitleInput.desenhar(t, 10, fldY + 10, W - 20, 22, "Título de la sala de audio...", TEXT_PRIMARY, 0);
        zona(10, fldY + 10, W - 20, 22, () -> {
            spaceTitleInput.foco(true);
            spaceTitleInput.tocar(t, mx);
        });

        int btnY = sheetY + 70;
        boolean hover = apertado(10, btnY, W - 20, 22);
        t.arred(10, btnY, W - 20, 22, 6, hover ? 0xFF28B54C : ACCENT_GREEN);
        t.meioDe("Iniciar Sala Ahora 🎙️", 10, W - 20, btnY + 6, TEXT_PRIMARY, 0.78f, true);

        zona(10, btnY, W - 20, 22, () -> {
            String title = spaceTitleInput.texto().trim();
            if (title.isEmpty()) title = "Sala de @" + getMyName();
            clique();
            SocialModel.VoiceSpace newSp = SocialNetworkManager.get().createSpace(title, getMyName(), getMyUUID());
            activeInsideSpace = newSp;
            spaceTitleInput.texto("");
            spaceTitleInput.foco(false);
            showCreateSpaceSheet = false;
            createSpaceSheetMola.ir(0f);
            DynamicIslandHud.toast("🎙️", "Sala Iniciada", title, 0xFF30D158, 100);
        });

        int cancelY = sheetY + sheetH - 14;
        t.meioDe("Cancelar", 0, W, cancelY, TEXT_SECONDARY, 0.65f, false);
        zona(W / 2 - 25, cancelY - 3, 50, 14, () -> {
            showCreateSpaceSheet = false;
            createSpaceSheetMola.ir(0f);
        });
    }

    // =========================================================================
    // 8. CUPERTINO BOTTOM TAB BAR
    // =========================================================================

    private void drawCupertinoTabBar() {
        int tabH = 22;
        int tabY = Y0 + H - tabH;

        // Frosted Glass Bar
        t.ret(0, tabY, W, tabH, 0xF0121214);
        t.linhaH(0, tabY, W, GROUP_BORDER);

        float tabW = W / 5.0f;

        // Animated Active Pill
        float targetThumbX = activeTab * tabW;
        tabThumbX.ir(targetThumbX);
        float curThumbX = tabThumbX.get();
        t.arred(Math.round(curThumbX + 4), tabY + 2, Math.round(tabW - 8), tabH - 4, 6, 0x33FFFFFF);

        String[] tabLabels = {"Feed", "Chirp", "Clips", "Club", "Perfil"};
        Glifo[] tabIcons = {Glifo.FOTO, Glifo.TV, Glifo.PLAY, Glifo.RADIO, Glifo.PESSOA};

        for (int i = 0; i < 5; i++) {
            float x = i * tabW;
            boolean active = (i == activeTab);
            int color = active ? ACCENT_BLUE : TEXT_SECONDARY;

            tabIcons[i].desenhar(t, x + tabW / 2.0f - 5, tabY + 3, 0.70f, color);
            t.meioDe(tabLabels[i], x, tabW, tabY + 13, color, 0.55f, active);

            final int tabIdx = i;
            zona(Math.round(x), tabY, Math.round(tabW), tabH, () -> {
                if (activeTab != tabIdx) {
                    clique();
                    activeTab = tabIdx;
                }
            });
        }
    }

    // =========================================================================
    // 9. HELPER METHODS
    // =========================================================================

    private void drawAvatar(int x, int y, String name) {
        t.arred(x, y, 14, 14, 7, 0xFF3A3A3C);
        Glifo.PESSOA.desenhar(t, x + 2, y + 2, 0.70f, TEXT_PRIMARY);
    }

    private String getMyName() {
        Minecraft mc = Minecraft.getInstance();
        return (mc.player != null) ? mc.player.getGameProfile().getName() : "Alex";
    }

    private UUID getMyUUID() {
        Minecraft mc = Minecraft.getInstance();
        return (mc.player != null) ? mc.player.getUUID() : UUID.nameUUIDFromBytes(getMyName().getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    private String formatTime(long timestamp) {
        long diff = System.currentTimeMillis() - timestamp;
        if (diff < 1000 * 60) return "ahora";
        if (diff < 1000 * 60 * 60) return (diff / (1000 * 60)) + "m";
        if (diff < 1000 * 60 * 60 * 24) return (diff / (1000 * 60 * 60)) + "h";
        return (diff / (1000 * 60 * 60 * 24)) + "d";
    }
}
