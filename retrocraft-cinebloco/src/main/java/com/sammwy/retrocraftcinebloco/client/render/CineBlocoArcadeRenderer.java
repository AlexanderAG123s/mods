package com.sammwy.retrocraftcinebloco.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.sammwy.retrocraft.client.render.ClientScreenTextures;
import com.sammwy.retrocraft.content.block.entity.ConsoleBlockEntity;
import com.sammwy.retrocraftcinebloco.link.CineBlocoLinkManager;
import dev.cinebloco.block.ScreenBlockEntity;
import dev.cinebloco.client.media.MediaManager;
import dev.cinebloco.client.media.ScreenRuntime;
import dev.cinebloco.client.render.CBRenderTypes;
import dev.cinebloco.client.render.ScreenRenderer;
import dev.cinebloco.client.render.ShaderCompat;
import dev.cinebloco.screen.FitMode;
import dev.cinebloco.screen.ScreenGeometry;
import dev.cinebloco.screen.ScreenSettings;
import dev.cinebloco.screen.ScreenType;
import dev.cinebloco.screen.WallInfo;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.UUID;

@OnlyIn(Dist.CLIENT)
public class CineBlocoArcadeRenderer implements BlockEntityRenderer<ScreenBlockEntity> {

    private static final ResourceLocation WHITE = new ResourceLocation("cinebloco", "textures/misc/white.png");
    private static final float EPS = 0.0015f;

    private final ScreenRenderer delegate;
    private final Font font;

    public CineBlocoArcadeRenderer(BlockEntityRendererProvider.Context context) {
        this.delegate = new ScreenRenderer(context);
        this.font = context.getFont();
    }

    @Override
    public boolean shouldRenderOffScreen(ScreenBlockEntity be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 512;
    }

    @Override
    public boolean shouldRender(ScreenBlockEntity be, Vec3 cameraPos) {
        return delegate.shouldRender(be, cameraPos);
    }

    @Override
    public void render(ScreenBlockEntity be, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        // 1. Always call CineBloco's native renderer first so 3D frames/bodies/CRTs/normal videos render
        delegate.render(be, partialTick, poseStack, bufferSource, packedLight, packedOverlay);

        if (be.isRemoved() || ShaderCompat.renderingShadowPass()) return;
        ScreenType type = be.type();
        if (!type.hasScreen()) return;

        ScreenBlockEntity master = be.controller() != null ? be.controller() : be;
        if (be.getLevel() == null) return;

        CineBlocoLinkManager.ScreenLinkConfig cfg = CineBlocoLinkManager.getClientConfig(master.getBlockPos());
        boolean hasSocialBroadcast = (cfg.socialMode != CineBlocoLinkManager.SocialMode.NONE);
        if (cfg.mode == CineBlocoLinkManager.Mode.OFF && !hasSocialBroadcast) return;

        ConsoleBlockEntity arcade = CineBlocoLinkManager.resolveBroadcastConsole(be.getLevel(), master);
        UUID instanceId = (arcade != null) ? arcade.getInstanceId() : null;
        ResourceLocation retroTexture = (instanceId != null) ? ClientScreenTextures.getTexture(instanceId) : null;

        // In AUTO mode without social broadcast, only override the CineBloco screen when an arcade is actively running a game
        if (!hasSocialBroadcast) {
            if (arcade == null) return;
            if (retroTexture == null && cfg.mode == CineBlocoLinkManager.Mode.AUTO) {
                return;
            }
        }

        ScreenRuntime runtime = MediaManager.runtime(be);
        ScreenSettings settings = runtime.settings();
        ScreenSettings look = runtime.lookSettings();
        ScreenType.Rect rect = ScreenGeometry.drawRect(type, settings);
        if (rect == null) return;

        WallInfo wall = be.controller() != null ? be.wall() : null;
        int col = wall != null ? wall.col() : 0;
        int row = wall != null ? wall.row() : 0;
        int cols = wall != null ? wall.cols() : 1;
        int rows = wall != null ? wall.rows() : 1;

        boolean projects = type.projects();
        boolean emissive = ShaderCompat.emissive();

        Vector3f normal = poseStack.last().normal().transform(new Vector3f(0f, 1f, 0f)).normalize();

        poseStack.pushPose();
        orient(poseStack, be.facing());

        float scale = ScreenGeometry.escala(type, settings);
        if (Math.abs(scale - 1.0f) > 1.0E-4f) {
            poseStack.translate(0.5, 0.0, 0.5);
            poseStack.scale(scale, scale, scale);
            poseStack.translate(-0.5, 0.0, -0.5);
        }

        float x0 = rect.x0() / 16.0f;
        float x1 = rect.x1() / 16.0f;
        float y0 = rect.y0() / 16.0f;
        float y1 = rect.y1() / 16.0f;
        float z = (rect.z() / 16.0f) + (projects ? 0.01f : 0.0f);
        float cx = (x0 + x1) / 2.0f;
        float cy = (y0 + y1) / 2.0f;

        if (settings.rotation != 0.0f && wall == null) {
            poseStack.translate(cx, cy, z);
            poseStack.mulPose(Axis.ZP.rotationDegrees(projects ? -settings.rotation : settings.rotation));
            poseStack.translate(-cx, -cy, -z);
        }

        tilt(poseStack, type);

        Matrix4f mat = poseStack.last().pose();
        float dir = projects ? 1.0f : -1.0f;
        int alpha = Math.round(look.opacity * 255.0f);
        int bright = Math.round(look.brightness * 255.0f);

        // Draw opaque black backdrop over any CineBloco "Standby / No Signal" text (which sits at 4.0 * EPS)
        float backdropZ = z + dir * 4.15f * EPS;
        VertexConsumer whiteBuf = bufferSource.getBuffer(CBRenderTypes.screen(WHITE, false, emissive));
        quad(whiteBuf, mat, normal, projects, x0, y0, x1, y1, backdropZ, 0f, 0f, 1f, 1f, 8, 10, 14, 255);

        float fullX0 = viewX(projects, x1, 0);
        float fullX1 = viewX(projects, x0, cols - 1);
        float fullY0 = viewY(y1, 0);
        float fullY1 = viewY(y0, rows - 1);

        float tileX0 = viewX(projects, x1, col);
        float tileX1 = viewX(projects, x0, col);
        float tileY0 = viewY(y1, row);
        float tileY1 = viewY(y0, row);

        if (projects) {
            fullX0 = viewX(true, x0, 0);
            fullX1 = viewX(true, x1, 0);
            tileX0 = fullX0;
            tileX1 = fullX1;
        }

        float totalW = (x1 - x0) * cols;

        if (retroTexture != null) {
            // Render the live 60 FPS Retrocraft emulation texture across single or multi-block CineBloco walls!
            float[] placed = place(look.fit, fullX0, fullY0, fullX1, fullY1, tileX0, tileY0, tileX1, tileY1, 256, 224);
            if (placed != null) {
                float u0 = look.flipX ? (1.0f - placed[4]) : placed[4];
                float u1 = look.flipX ? (1.0f - placed[6]) : placed[6];
                float v0 = look.flipY ? (1.0f - placed[5]) : placed[5];
                float v1 = look.flipY ? (1.0f - placed[7]) : placed[7];

                float mx0 = viewMx(projects, col, placed[0]);
                float mx1 = viewMx(projects, col, placed[2]);
                float my0 = viewMy(row, placed[1]);
                float my1 = viewMy(row, placed[3]);

                float qx0 = projects ? mx0 : mx1;
                float qx1 = projects ? mx1 : mx0;

                float videoZ = z + dir * 4.35f * EPS;
                VertexConsumer videoBuf = bufferSource.getBuffer(CBRenderTypes.screen(retroTexture, look.smooth, emissive));
                quad(videoBuf, mat, normal, projects, qx0, my1, qx1, my0, videoZ, u0, v0, u1, v1, bright, bright, bright, alpha);

                if (look.bothSides) {
                    float backZ = z - dir * 4.35f * EPS;
                    quad(videoBuf, mat, normal, !projects, qx0, my1, qx1, my0, backZ, 1.0f - u1, v0, 1.0f - u0, v1, bright, bright, bright, alpha);
                }
            }
        } else if (arcade != null) {
            // MANUAL mode linked to an idle Arcade: show EVO Standby text on the master block
            boolean isMasterTile = (wall == null) || (col == cols / 2 && row == rows / 2);
            if (isMasterTile && !hasSocialBroadcast) {
                String standbyText = "🕹️ ARCADE CONECTADA [" + arcade.getBlockPos().getX() + "," + arcade.getBlockPos().getY() + "," + arcade.getBlockPos().getZ() + "] — EN ESPERA";
                renderBannerText(poseStack, bufferSource, standbyText, cx, cy, z + dir * 4.6f * EPS, (x1 - x0) * cols, projects);
            }
        }

        // Render 3D EVO Tournament Scoreboard Overlay at the top of the screen if enabled
        boolean isTopCenterTile = (wall == null) || (row == 0 && col == cols / 2);
        if (cfg.showScoreboard && isTopCenterTile && (arcade != null || !cfg.matchP1.isEmpty())) {
            int w1 = cfg.winsP1;
            int w2 = cfg.winsP2;
            String rawGame = (arcade != null) ? CineBlocoLinkManager.getArcadeGameName(arcade) : "TORNEO EVO";
            String game = !rawGame.isEmpty() ? rawGame.toUpperCase() : "ARCADE EVO";
            if (game.length() > 14) game = game.substring(0, 14);

            String p1 = !cfg.matchP1.isEmpty() ? cfg.matchP1 : "1P";
            String p2 = !cfg.matchP2.isEmpty() ? cfg.matchP2 : "2P";
            String o1 = String.format(java.util.Locale.ROOT, "%.2fx", cfg.p1Odds);
            String o2 = String.format(java.util.Locale.ROOT, "%.2fx", cfg.p2Odds);

            String hud = "§6🏆 " + game + " §7| §a" + p1 + " §e[" + o1 + "] §f[" + w1 + "] §e⚡ VS ⚡ §f[" + w2 + "] §e[" + o2 + "] §c" + p2
                    + (arcade != null && arcade.isLanActive() ? " §b[LAN]" : "");

            float topY = y1 - Math.min(0.14f, (y1 - y0) * 0.12f);
            renderBannerText(poseStack, bufferSource, hud, cx, topY, z + dir * 4.75f * EPS, totalW, projects);
        }

        // --- Render Social Broadcast Overlays (PeraGram, PeraChirp, PeraClub, PeraTok) ---
        if (cfg.socialMode != CineBlocoLinkManager.SocialMode.NONE) {
            boolean isCenterTile = (wall == null) || (col == cols / 2 && row == rows / 2);
            boolean isBottomTile = (wall == null) || (row == rows - 1 && col == cols / 2);

            switch (cfg.socialMode) {
                case PHOTO_CAST -> {
                    if (isCenterTile) {
                        String title = "§d📸 PERAGRAM §f| @" + (!cfg.socialAuthor.isEmpty() ? cfg.socialAuthor : "Jugador");
                        float bannerY = y1 - Math.min(0.18f, (y1 - y0) * 0.16f);
                        renderBannerText(poseStack, bufferSource, title, cx, bannerY, z + dir * 4.8f * EPS, totalW, projects);

                        if (!cfg.socialText.isEmpty()) {
                            float capY = y0 + Math.min(0.20f, (y1 - y0) * 0.18f);
                            String cap = "§f\"" + (cfg.socialText.length() > 40 ? cfg.socialText.substring(0, 37) + "..." : cfg.socialText) + "\" §c❤️ " + cfg.socialLikes;
                            renderBannerText(poseStack, bufferSource, cap, cx, capY, z + dir * 4.8f * EPS, totalW, projects);
                        }
                    }
                }
                case LIVE_TICKER -> {
                    if (isBottomTile) {
                        String ticker;
                        if (cfg.socialText.isEmpty() || "CRYPTO".equalsIgnoreCase(cfg.socialTitle)) {
                            ticker = "§aPERATRADE LIVE §7| " + com.sammwy.retrocraftcinebloco.client.crypto.CryptoClientCache.getWallStreetTicker();
                        } else {
                            ticker = "§b💬 PERACHIRP LIVE §7| " + (!cfg.socialTitle.isEmpty() ? "§e" + cfg.socialTitle + " §7" : "")
                                    + "§f@" + cfg.socialAuthor + ": " + cfg.socialText;
                        }
                        float tickY = y0 + Math.min(0.12f, (y1 - y0) * 0.12f);
                        renderBannerText(poseStack, bufferSource, ticker, cx, tickY, z + dir * 4.8f * EPS, totalW, projects);
                    }
                }
                case STAGE_PODIUM -> {
                    if (isCenterTile) {
                        String stageTitle = "§a🎙️ PERACLUB STAGE §7| §f" + (!cfg.socialTitle.isEmpty() ? cfg.socialTitle : "Auditorio en Vivo");
                        float topY = y1 - Math.min(0.18f, (y1 - y0) * 0.16f);
                        renderBannerText(poseStack, bufferSource, stageTitle, cx, topY, z + dir * 4.8f * EPS, totalW, projects);

                        StringBuilder spk = new StringBuilder("§eOradores: ");
                        if (cfg.socialSpeakers.isEmpty()) {
                            spk.append("§f@").append(cfg.socialAuthor);
                        } else {
                            for (int i = 0; i < Math.min(3, cfg.socialSpeakers.size()); i++) {
                                if (i > 0) spk.append(" §7• ");
                                spk.append("§f@").append(cfg.socialSpeakers.get(i));
                            }
                        }
                        renderBannerText(poseStack, bufferSource, spk.toString(), cx, cy, z + dir * 4.8f * EPS, totalW, projects);

                        String tip = "§7[Simple Voice Chat Activo] • Levanta la mano en PeraOS ✋";
                        float btmY = y0 + Math.min(0.14f, (y1 - y0) * 0.14f);
                        renderBannerText(poseStack, bufferSource, tip, cx, btmY, z + dir * 4.8f * EPS, totalW, projects);
                    }
                }
                case CLIP_REEL -> {
                    if (isCenterTile) {
                        String reel = "§c🎬 PERATOK REEL §7| §f" + (!cfg.socialTitle.isEmpty() ? cfg.socialTitle : "Highlight");
                        float bannerY = y1 - Math.min(0.18f, (y1 - y0) * 0.16f);
                        renderBannerText(poseStack, bufferSource, reel, cx, bannerY, z + dir * 4.8f * EPS, totalW, projects);

                        String auth = "§7Creador: §f@" + cfg.socialAuthor + " §7| §c❤️ " + cfg.socialLikes + " likes";
                        float capY = y0 + Math.min(0.18f, (y1 - y0) * 0.18f);
                        renderBannerText(poseStack, bufferSource, auth, cx, capY, z + dir * 4.8f * EPS, totalW, projects);
                    }
                }
                case BRACKET_TREE -> {
                    if (isCenterTile) {
                        String bTitle = "§6🏆 EVO CHAMPIONSHIP BRACKET §f| §e" + (!cfg.socialTitle.isEmpty() ? cfg.socialTitle : "Torneo en Curso");
                        float bannerY = y1 - Math.min(0.18f, (y1 - y0) * 0.16f);
                        renderBannerText(poseStack, bufferSource, bTitle, cx, bannerY, z + dir * 4.8f * EPS, totalW, projects);

                        String matchInfo = "§a⚡ COMBATE ACTIVO: §f" + (!cfg.socialText.isEmpty() ? cfg.socialText : "Esperando jugadores...");
                        renderBannerText(poseStack, bufferSource, matchInfo, cx, cy + 0.08f, z + dir * 4.8f * EPS, totalW, projects);

                        if (!cfg.socialAuthor.isEmpty()) {
                            String champ = "§6👑 Campeón Actual: §f" + cfg.socialAuthor;
                            renderBannerText(poseStack, bufferSource, champ, cx, cy - 0.08f, z + dir * 4.8f * EPS, totalW, projects);
                        }

                        String tip = "§7[Cuadro Sincronizado en Vivo] • Abre EVO Pass en PeraOS 📱";
                        float btmY = y0 + Math.min(0.14f, (y1 - y0) * 0.14f);
                        renderBannerText(poseStack, bufferSource, tip, cx, btmY, z + dir * 4.8f * EPS, totalW, projects);
                    }
                }
                case TOURNAMENT_STAGE -> {
                    if (isCenterTile) {
                        String bTitle = "§6⚡ EVO ARENA: ENFRENTAMIENTO EN VIVO";
                        float bannerY = y1 - Math.min(0.18f, (y1 - y0) * 0.16f);
                        renderBannerText(poseStack, bufferSource, bTitle, cx, bannerY, z + dir * 4.8f * EPS, totalW, projects);

                        String duel = "§a" + cfg.socialAuthor + " §e⚡ VS ⚡ §c" + cfg.socialText;
                        renderBannerText(poseStack, bufferSource, duel, cx, cy, z + dir * 4.8f * EPS, totalW, projects);

                        String odds = "§7Apuestas: " + (!cfg.socialTitle.isEmpty() ? cfg.socialTitle : "1:1");
                        float btmY = y0 + Math.min(0.14f, (y1 - y0) * 0.14f);
                        renderBannerText(poseStack, bufferSource, odds, cx, btmY, z + dir * 4.8f * EPS, totalW, projects);
                    }
                }
            }
        }

        // Render Live Floating Emotes (🔥, 👏, 😱, 🏆, ❤️)
        ScreenEmoteManager.renderEmotes(poseStack, bufferSource, font, master.getBlockPos(), cx, y0, y1, z + dir * 4.9f * EPS, totalW, projects);

        poseStack.popPose();
    }

    private void renderBannerText(PoseStack poseStack, MultiBufferSource bufferSource, String text,
                                  float centerX, float centerY, float zPos, float screenWidthBlocks, boolean projects) {
        int textWidth = font.width(text);
        if (textWidth <= 0) return;

        float maxTextWorldWidth = Math.max(0.6f, screenWidthBlocks * 0.85f);
        float textScale = Math.min(0.014f, maxTextWorldWidth / (float) textWidth);

        poseStack.pushPose();
        poseStack.translate(centerX, centerY, zPos);
        if (!projects) {
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0f));
        }
        poseStack.scale(textScale, -textScale, textScale);

        Matrix4f textMat = poseStack.last().pose();
        float xOffset = -textWidth / 2.0f;
        font.drawInBatch(text, xOffset, -4.0f, 0xFFFFFF, true, textMat, bufferSource,
                Font.DisplayMode.NORMAL, 0x99000000, LightTexture.FULL_BRIGHT);
        poseStack.popPose();
    }

    private static void orient(PoseStack poseStack, Direction facing) {
        poseStack.translate(0.5, 0.5, 0.5);
        switch (facing) {
            case SOUTH -> poseStack.mulPose(Axis.YP.rotationDegrees(180.0f));
            case EAST -> poseStack.mulPose(Axis.YP.rotationDegrees(-90.0f));
            case WEST -> poseStack.mulPose(Axis.YP.rotationDegrees(90.0f));
            case UP -> poseStack.mulPose(Axis.XP.rotationDegrees(90.0f));
            case DOWN -> poseStack.mulPose(Axis.XP.rotationDegrees(-90.0f));
            default -> {}
        }
        poseStack.translate(-0.5, -0.5, -0.5);
    }

    private static void tilt(PoseStack poseStack, ScreenType type) {
        if (type.tilt == 0.0f) return;
        poseStack.translate(0.0f, type.tiltY / 16.0f, type.tiltZ / 16.0f);
        poseStack.mulPose(Axis.XP.rotationDegrees(type.tilt));
        poseStack.translate(0.0f, -type.tiltY / 16.0f, -type.tiltZ / 16.0f);
    }

    private static float viewX(boolean fromBack, float v, int col) {
        return fromBack ? v : (col + 1) - v;
    }

    private static float viewY(float v, int row) {
        return (row + 1) - v;
    }

    private static float viewMx(boolean fromBack, int col, float v) {
        return fromBack ? v : (col + 1) - v;
    }

    private static float viewMy(int row, float v) {
        return (row + 1) - v;
    }

    private static float[] place(FitMode fit, float fullX0, float fullY0, float fullX1, float fullY1,
                                 float tileX0, float tileY0, float tileX1, float tileY1, int w, int h) {
        float x0 = fullX0;
        float y0 = fullY0;
        float x1 = fullX1;
        float y1 = fullY1;
        float u0 = 0.0f;
        float v0 = 0.0f;
        float u1 = 1.0f;
        float v1 = 1.0f;

        if (w > 0 && h > 0 && fit != FitMode.ESTICAR) {
            float sw = fullX1 - fullX0;
            float sh = fullY1 - fullY0;
            float contentAspect = (float) w / (float) h;
            float screenAspect = sw / sh;

            if (fit == FitMode.AJUSTAR) {
                if (contentAspect > screenAspect) {
                    float nh = sw / contentAspect;
                    float midY = (fullY0 + fullY1) / 2.0f;
                    y0 = midY - nh / 2.0f;
                    y1 = midY + nh / 2.0f;
                } else {
                    float nw = sh * contentAspect;
                    float midX = (fullX0 + fullX1) / 2.0f;
                    x0 = midX - nw / 2.0f;
                    x1 = midX + nw / 2.0f;
                }
            } else {
                if (contentAspect > screenAspect) {
                    float r = screenAspect / contentAspect;
                    u0 = (1.0f - r) / 2.0f;
                    u1 = 1.0f - u0;
                } else {
                    float r = contentAspect / screenAspect;
                    v0 = (1.0f - r) / 2.0f;
                    v1 = 1.0f - v0;
                }
            }
        }

        float cx0 = Math.max(tileX0, x0);
        float cx1 = Math.min(tileX1, x1);
        float cy0 = Math.max(tileY0, y0);
        float cy1 = Math.min(tileY1, y1);
        if (cx1 <= cx0 || cy1 <= cy0) return null;

        float du = (u1 - u0) / (x1 - x0);
        float dv = (v1 - v0) / (y1 - y0);
        return new float[]{
                cx0, cy0, cx1, cy1,
                u0 + (cx0 - x0) * du,
                v0 + (cy0 - y0) * dv,
                u0 + (cx1 - x0) * du,
                v0 + (cy1 - y0) * dv
        };
    }

    private static void quad(VertexConsumer vc, Matrix4f mat, Vector3f normal, boolean flipOrder,
                             float x0, float y0, float x1, float y1, float z,
                             float u0, float v0, float u1, float v1,
                             int r, int g, int b, int a) {
        float lx = flipOrder ? x0 : x1;
        float rx = flipOrder ? x1 : x0;
        vertex(vc, mat, normal, lx, y1, z, u0, v0, r, g, b, a);
        vertex(vc, mat, normal, lx, y0, z, u0, v1, r, g, b, a);
        vertex(vc, mat, normal, rx, y0, z, u1, v1, r, g, b, a);
        vertex(vc, mat, normal, rx, y1, z, u1, v0, r, g, b, a);
    }

    private static void vertex(VertexConsumer vc, Matrix4f mat, Vector3f normal,
                               float x, float y, float z, float u, float v,
                               int r, int g, int b, int a) {
        vc.vertex(mat, x, y, z)
                .color(r, g, b, a)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT)
                .normal(normal.x(), normal.y(), normal.z())
                .endVertex();
    }
}
