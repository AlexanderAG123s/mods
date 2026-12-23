package com.djnightclub.client.render;

import com.djnightclub.DJNightclub;
import com.djnightclub.block.entity.ClientTrackedBlockEntities;
import com.djnightclub.block.entity.DJTableBlockEntity;
import com.djnightclub.block.entity.VideoScreenBlockEntity;
import com.djnightclub.client.audio.AudioAnalysis;
import com.djnightclub.client.audio.AudioEngine;
import com.djnightclub.client.audio.TableChannel;
import com.djnightclub.client.library.CoverArt;
import com.djnightclub.client.lighting.MusicContext;
import com.djnightclub.client.screen.ScreenImages;
import com.djnightclub.client.screen.ScreenVideos;
import com.djnightclub.dj.AudioUrls;
import com.djnightclub.dj.DeckState;
import com.djnightclub.light.LightColors;
import com.djnightclub.screen.ScreenContent;
import com.djnightclub.screen.ScreenGroups;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Optional;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

public class VideoScreenRenderer implements BlockEntityRenderer<VideoScreenBlockEntity> {
   private static final ResourceLocation WHITE = DJNightclub.id("textures/block/rgb_torch_head.png");
   private static final float DEPTH = 0.125F;
   private static final float MARGIN = 0.0375F;
   private final Font font;

   public VideoScreenRenderer(BlockEntityRendererProvider.Context ctx) {
      this.font = ctx.getFont();
   }

   static ScreenGroups.Group group(VideoScreenBlockEntity be) {
      return be.group();
   }

   public AABB getRenderBoundingBox(VideoScreenBlockEntity be) {
      return be.getRenderBoundingBox();
   }

   public boolean shouldRenderOffScreen(VideoScreenBlockEntity be) {
      return true;
   }

   public int getViewDistance() {
      return 128;
   }

   public void render(VideoScreenBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight, int overlay) {
      if (be.getLevel() != null) {
         ScreenGroups.Group screengroups$group = group(be);
         if (screengroups$group.isOrigin(be.getBlockPos())) {
            ScreenContent screencontent = be.content();
            pose.pushPose();
            ShowLightRenderers.faceFrame(pose, screengroups$group.facing());
            float f = -0.4625F;
            float f1 = -0.4625F;
            float f2 = (float)screengroups$group.width() - 0.5F - 0.0375F;
            float f3 = (float)screengroups$group.height() - 0.5F - 0.0375F;
            float f4 = -0.373F;
            int i = 15728880;
            VertexConsumer vertexconsumer = buffers.getBuffer(RenderType.entityCutoutNoCull(WHITE));
            if (!screencontent.on() || !ScreenRenderTypes.transparent(screencontent)) {
               ShowLightRenderers.face(pose.last(), vertexconsumer, f, f1, f2, f3, f4, 0.02F, 0.02F, 0.03F, 1.0F, screencontent.on() ? i : packedLight);
            }

            if (screencontent.on()) {
               float f5 = (float)screencontent.brightness() / 100.0F;
               long j = be.getLevel().getGameTime();
               double d0 = (double)((float)j + partialTick) / 20.0D;
               float f6 = f4 + 0.002F;
               boolean flag = !screencontent.mode().media() && (screencontent.textFx() == 1 || screencontent.labelFx() == 1 || screencontent.pulse() && screencontent.mode() == ScreenContent.Mode.NOW_PLAYING);
               AudioAnalysis audioanalysis = flag ? musicFor(be.getBlockPos()) : AudioAnalysis.SILENT;
               int k = fxColor(screencontent.textColor(), screencontent.textFx(), audioanalysis, d0);
               int l = fxColor(screencontent.labelColor(), screencontent.labelFx(), audioanalysis, d0);
               switch (screencontent.mode()) {
                  case IMAGES:
                  case FOLDER:
                     this.drawSlides(be, screencontent, pose, buffers, f, f1, f2, f3, f6, f5, j);
                     break;
                  case TEXT:
                     this.drawMarquee(pose, buffers, screencontent.text(), k, screencontent.textSpeed(), f, f1, f2, f3, f6, f5, d0);
                     break;
                  case NOW_PLAYING:
                     this.drawNowPlaying(be, pose, buffers, f, f1, f2, f3, f6, f5, j, partialTick, k, screencontent.pulse() ? audioanalysis : null);
                     break;
                  case COUNTDOWN:
                     this.drawCountdown(screencontent, pose, buffers, f, f1, f2, f3, f6, f5, j, d0, k, l);
                     break;
                  case VIDEO:
                     if (screencontent.video() == null) {
                        this.drawCentered(pose, buffers, I18n.get("dj_nightclub.screen.no_video", new Object[0]), f, f1, f2, f3, f6, 0.16F, -7695450, f5);
                     } else {
                        this.drawVideo(screencontent, screencontent.video(), "v" + screencontent.slideStart(), screencontent.videoPositionMs(j), screencontent.paused(), pose, buffers, f, f1, f2, f3, f6, f5);
                     }
               }
            }

            pose.popPose();
         }
      }
   }

   private void drawSlides(VideoScreenBlockEntity be, ScreenContent c, PoseStack pose, MultiBufferSource buffers, float x0, float y0, float x1, float y1, float z, float k, long gameTime) {
      int i = MusicContext.forLight(be.getBlockPos()).beatCount();
      int j = c.slideIndex(gameTime, i);
      if (j < 0) {
         String s = c.mode() == ScreenContent.Mode.FOLDER ? "dj_nightclub.screen.folder_empty_screen" : "dj_nightclub.screen.no_images";
         this.drawCentered(pose, buffers, I18n.get(s, new Object[0]), x0, y0, x1, y1, z, 0.16F, -7695450, k);
      } else {
         ScreenContent.Image screencontent$image = c.slides().get(j);
         if (screencontent$image.isVideo()) {
            long i1 = c.slideNumber(gameTime, i);
            long startTick = c.slideStartTick(i1);
            long l = startTick >= 0L ? Math.max(0L, gameTime - startTick) * 50L : -1L;
            this.drawVideo(c, screencontent$image, "s" + c.slideStart() + ":" + i1, l, false, pose, buffers, x0, y0, x1, y1, z, k);
         } else {
            Optional<ScreenImages.Frames> optional = ScreenImages.frames(screencontent$image);
            if (optional.isEmpty()) {
               String s2;
               switch (ScreenImages.state(screencontent$image)) {
                  case UNTRUSTED:
                     s2 = I18n.get("dj_nightclub.screen.untrusted", new Object[]{ScreenImages.untrustedHost(screencontent$image)});
                     break;
                  case DISABLED:
                     s2 = I18n.get("dj_nightclub.screen.hidden", new Object[0]);
                     break;
                  case FAILED:
                     s2 = I18n.get("dj_nightclub.screen.failed", new Object[0]);
                     break;
                  default:
                     s2 = I18n.get("dj_nightclub.screen.loading", new Object[0]);
               }

               String s1 = s2;
               this.drawCentered(pose, buffers, s1, x0, y0, x1, y1, z, 0.14F, -7695450, k);
            } else {
               ScreenImages.Frames screenimages$frames = optional.get();
               drawFitted(pose, buffers, c, screenimages$frames.at(System.currentTimeMillis()), screenimages$frames.width(), screenimages$frames.height(), x0, y0, x1, y1, z, k);
            }
         }
      }
   }

   private void drawVideo(ScreenContent c, ScreenContent.Image item, String session, long positionMs, boolean paused, PoseStack pose, MultiBufferSource buffers, float x0, float y0, float x1, float y1, float z, float k) {
      ScreenVideos.Result screenvideos$result = ScreenVideos.frame(item, session, positionMs, paused);
      if (screenvideos$result.frame() == null) {
         String s1;
         switch (screenvideos$result.state()) {
            case NO_WATERMEDIA:
               s1 = I18n.get("dj_nightclub.screen.need_watermedia", new Object[0]);
               break;
            case DISABLED:
               s1 = I18n.get("dj_nightclub.screen.hidden", new Object[0]);
               break;
            case UNTRUSTED:
               s1 = I18n.get("dj_nightclub.screen.untrusted", new Object[]{AudioUrls.host(item.id())});
               break;
            case TOO_MANY:
               s1 = I18n.get("dj_nightclub.screen.too_many_videos", new Object[0]);
               break;
            case FAILED:
               s1 = I18n.get("dj_nightclub.screen.video_failed", new Object[0]);
               break;
            default:
               s1 = I18n.get("dj_nightclub.screen.loading", new Object[0]);
         }

         String s = s1;
         this.drawCentered(pose, buffers, s, x0, y0, x1, y1, z, 0.14F, -7695450, k);
      } else {
         ScreenVideos.Frame screenvideos$frame = screenvideos$result.frame();
         drawFitted(pose, buffers, c, screenvideos$frame.texture(), screenvideos$frame.width(), screenvideos$frame.height(), x0, y0, x1, y1, z, k);
         if (paused) {
            this.drawCentered(pose, buffers, "\u275a\u275a", x0, y0, x1, y1, z + 0.002F, 0.2F, -1056964609, k);
         }

      }
   }

   private static void drawFitted(PoseStack pose, MultiBufferSource buffers, ScreenContent c, ResourceLocation tex, int iw, int ih, float x0, float y0, float x1, float y1, float z, float k) {
      ScreenContent.Fit screencontent$fit = c.fit();
      float f = x1 - x0;
      float f1 = y1 - y0;
      float f2 = 0.0F;
      float f3 = 0.0F;
      float f4 = 1.0F;
      float f5 = 1.0F;
      float f6 = x0;
      float f7 = y0;
      float f8 = x1;
      float f9 = y1;
      float f10 = f / f1;
      float f11 = (float)iw / (float)Math.max(1, ih);
      switch (screencontent$fit) {
         case COVER:
            if (f11 > f10) {
               float f14 = (1.0F - f10 / f11) / 2.0F;
               f2 = f14;
               f4 = 1.0F - f14;
            } else {
               float f15 = (1.0F - f11 / f10) / 2.0F;
               f3 = f15;
               f5 = 1.0F - f15;
            }
            break;
         case CONTAIN:
            if (f11 > f10) {
               float f12 = f / f11;
               f7 = y0 + (f1 - f12) / 2.0F;
               f9 = f7 + f12;
            } else {
               float f13 = f1 * f11;
               f6 = x0 + (f - f13) / 2.0F;
               f8 = f6 + f13;
            }
      }

      quad(pose.last().pose(), buffers.getBuffer(ScreenRenderTypes.of(tex, c)), f6, f7, f8, f9, z, f2, f3, f4, f5, k);
   }

   private static void quad(Matrix4f m, VertexConsumer vc, float x0, float y0, float x1, float y1, float z, float u0, float v0, float u1, float v1, float k) {
      int i = 15728880;
      vc.vertex(m, x0, y1, z).color(k, k, k, 1.0F).uv(u0, v0).uv2(i).endVertex();
      vc.vertex(m, x0, y0, z).color(k, k, k, 1.0F).uv(u0, v1).uv2(i).endVertex();
      vc.vertex(m, x1, y0, z).color(k, k, k, 1.0F).uv(u1, v1).uv2(i).endVertex();
      vc.vertex(m, x1, y1, z).color(k, k, k, 1.0F).uv(u1, v0).uv2(i).endVertex();
   }

   private static int dim(int rgb, float k) {
      int i = (int)((float)(rgb >> 16 & 255) * k);
      int j = (int)((float)(rgb >> 8 & 255) * k);
      int b = (int)((float)(rgb & 255) * k);
      return -16777216 | i << 16 | j << 8 | b;
   }

   private void text(PoseStack pose, MultiBufferSource buffers, String s, float cx, float cy, float z, float height, int color, float k) {
      float f = height / 9.0F;
      pose.pushPose();
      pose.translate(cx, cy, z);
      pose.scale(f, -f, f);
      this.font.drawInBatch(s, (float)(-this.font.width(s)) / 2.0F, -4.0F, dim(color, k), false, pose.last().pose(), buffers, DisplayMode.POLYGON_OFFSET, 0, 15728880);
      pose.popPose();
   }

   private void drawCentered(PoseStack pose, MultiBufferSource buffers, String s, float x0, float y0, float x1, float y1, float z, float height, int color, float k) {
      float f = x1 - x0;
      float f1 = Math.min(height * Math.max(1.0F, y1 - y0), (y1 - y0) * 0.6F);
      float f2 = (float)this.font.width(s) * f1 / 9.0F;
      if (f2 > f * 0.92F) {
         f1 *= f * 0.92F / f2;
      }

      this.text(pose, buffers, s, (x0 + x1) / 2.0F, (y0 + y1) / 2.0F, z, f1, color, k);
   }

   private void drawMarquee(PoseStack pose, MultiBufferSource buffers, String s, int color, int speed, float x0, float y0, float x1, float y1, float z, float k, double sec) {
      this.marquee(pose, buffers, s, color, speed, x0, x1, (y0 + y1) / 2.0F, (y1 - y0) * 0.55F, z, k, sec);
   }

   private void marquee(PoseStack pose, MultiBufferSource buffers, String s, int color, int speed, float x0, float x1, float cy, float h, float z, float k, double sec) {
      if (!s.isEmpty()) {
         float f = h / 9.0F;
         float f1 = (float)this.font.width(s) * f;
         float f2 = x1 - x0;
         if (!(f1 <= f2 * 0.95F) && speed != 0) {
            float f3 = f2 * 0.5F;
            float f4 = f1 + f3;
            float f5 = (float)(sec * (double)speed * 0.6D % (double)f4);

            for(int i = 0; i < 2; ++i) {
               float f6 = x1 - f5 + (float)i * f4;
               float f7 = f6;

               for(int j = 0; j < s.length(); ++j) {
                  String ch = String.valueOf(s.charAt(j));
                  float f8 = (float)this.font.width(ch) * f;
                  if (f7 >= x0 && f7 + f8 <= x1) {
                     pose.pushPose();
                     pose.translate(f7, cy, z);
                     pose.scale(f, -f, f);
                     this.font.drawInBatch(ch, 0.0F, -4.0F, dim(color, k), false, pose.last().pose(), buffers, DisplayMode.POLYGON_OFFSET, 0, 15728880);
                     pose.popPose();
                  }

                  f7 += f8;
               }
            }

         } else {
            if (f1 > f2 * 0.95F) {
               f *= f2 * 0.95F / f1;
               h = f * 9.0F;
               f1 = (float)this.font.width(s) * f;
            }

            this.text(pose, buffers, s, (x0 + x1) / 2.0F, cy, z, h, color, k);
         }
      }
   }

   private static DJTableBlockEntity musicTable(BlockPos pos) {
      DJTableBlockEntity djtableblockentity = null;
      int i = 0;
      double d0 = Double.MAX_VALUE;

      for(DJTableBlockEntity djtableblockentity1 : ClientTrackedBlockEntities.tables()) {
         double d1 = djtableblockentity1.getBlockPos().distSqr(pos);
         if (!(d1 > 2304.0D)) {
            DeckState deckstate = djtableblockentity1.deck(0);
            DeckState deckstate1 = djtableblockentity1.deck(1);
            int j = !deckstate.isPlaying() && !deckstate1.isPlaying() ? (!deckstate.hasTrack() && !deckstate1.hasTrack() ? 0 : 1) : 2;
            if (j != 0 && (j > i || j == i && d1 < d0)) {
               djtableblockentity = djtableblockentity1;
               i = j;
               d0 = d1;
            }
         }
      }

      return djtableblockentity;
   }

   private static Optional<DeckState> nowPlaying(BlockPos pos) {
      DJTableBlockEntity djtableblockentity = musicTable(pos);
      if (djtableblockentity == null) {
         return Optional.empty();
      } else {
         DeckState deckstate = djtableblockentity.deck(0);
         DeckState deckstate1 = djtableblockentity.deck(1);
         DeckState deckstate2 = !deckstate.isPlaying() || !(djtableblockentity.getCrossfader() <= 0.5F) && deckstate1.isPlaying() ? (deckstate1.isPlaying() ? deckstate1 : null) : deckstate;
         if (deckstate2 == null) {
            deckstate2 = deckstate.hasTrack() ? deckstate : deckstate1;
         }

         return Optional.of(deckstate2);
      }
   }

   private static AudioAnalysis musicFor(BlockPos pos) {
      DJTableBlockEntity djtableblockentity = musicTable(pos);
      TableChannel tablechannel = djtableblockentity == null ? null : AudioEngine.get().getChannel(djtableblockentity.getBlockPos());
      return tablechannel == null ? AudioAnalysis.SILENT : tablechannel.analysis();
   }

   static int fxColor(int rgb, int fx, AudioAnalysis an, double sec) {
      if (fx == 2) {
         return LightColors.hsvToRgb((float)(sec * 0.08D % 1.0D), 1.0F, 1.0F);
      } else if (fx == 1 && (!an.isSilent() || an.beatCount() != 0)) {
         float[] afloat = LightColors.rgbToHsv(rgb);
         float f = (afloat[0] + (float)an.beatCount() * 0.618034F) % 1.0F;
         float f1 = Math.min(1.0F, 0.55F + 0.45F * Math.max(an.beatPulse(), Math.min(1.0F, an.level() * 1.5F)));
         return LightColors.hsvToRgb(f, Math.max(0.6F, afloat[1]), f1);
      } else {
         return rgb & 16777215;
      }
   }

   private void drawNowPlaying(VideoScreenBlockEntity be, PoseStack pose, MultiBufferSource buffers, float x0, float y0, float x1, float y1, float z, float k, long gameTime, float partialTick, int color, @Nullable AudioAnalysis pulse) {
      Optional<DeckState> optional = nowPlaying(be.getBlockPos());
      if (optional.isEmpty()) {
         this.drawCentered(pose, buffers, I18n.get("dj_nightclub.screen.nothing_playing", new Object[0]), x0, y0, x1, y1, z, 0.16F, -7695450, k);
      } else {
         DeckState deckstate = optional.get();
         float f = y1 - y0;
         float f1 = x1 - x0;
         float f2 = Math.min(f, f1) * 0.08F;
         float f3 = Math.min(f - 2.0F * f2, (f1 - 2.0F * f2) * 0.34F);
         float f4 = (y0 + y1) / 2.0F;
         float f5 = f3;
         if (pulse != null) {
            float f6 = Math.min(1.0F, pulse.beatPulse() * Math.min(1.0F, 0.35F + pulse.bass() * 1.6F));
            f3 *= 0.84F + 0.16F * f6;
         }

         float f14 = x0 + f2 + (f5 - f3) / 2.0F;
         float f7 = f4 - f3 / 2.0F;
         Optional<ResourceLocation> optional1 = CoverArt.forDeck(deckstate);
         if (optional1.isPresent()) {
            quad(pose.last().pose(), buffers.getBuffer(RenderType.text((ResourceLocation)optional1.get())), f14, f7, f14 + f3, f7 + f3, z, 0.0F, 0.0F, 1.0F, 1.0F, k);
         } else {
            VertexConsumer vertexconsumer = buffers.getBuffer(RenderType.entityCutoutNoCull(WHITE));
            float f8 = (float)(color >> 16 & 255) / 255.0F;
            float f9 = (float)(color >> 8 & 255) / 255.0F;
            float f10 = (float)(color & 255) / 255.0F;
            ShowLightRenderers.face(pose.last(), vertexconsumer, f14, f7, f14 + f3, f7 + f3, z, 0.65F * f8 * k, 0.65F * f9 * k, 0.65F * f10 * k, 1.0F, 15728880);
            this.text(pose, buffers, "\u266b", f14 + f3 / 2.0F, f7 + f3 / 2.0F, z + 0.001F, f3 * 0.5F, -1, k);
         }

         float f15 = x0 + f2 + f5 + f2;
         float f16 = x1 - f2 - f15;
         if (!(f16 < 0.2F)) {
            float f17 = Math.min(f5 * 0.24F, f * 0.2F);
            String s = I18n.get("dj_nightclub.screen.now_playing_label", new Object[0]);
            this.leftText(pose, buffers, s, f15, f4 + f17 * 1.15F, z, f17 * 0.6F, -16777216 | color, k, f16);
            this.marquee(pose, buffers, deckstate.displayName(), 16777215, 3, f15, x1 - f2, f4, f17, z, k, (double)((float)gameTime + partialTick) / 20.0D);
            long i = deckstate.durationMs();
            long j = deckstate.positionMs(gameTime);
            float f11 = f4 - f17 * 1.2F;
            VertexConsumer vertexconsumer1 = buffers.getBuffer(RenderType.entityCutoutNoCull(WHITE));
            float f12 = Math.max(0.02F, f17 * 0.18F);
            ShowLightRenderers.face(pose.last(), vertexconsumer1, f15, f11, f15 + f16, f11 + f12, z, 0.15F * k, 0.15F * k, 0.2F * k, 1.0F, 15728880);
            if (i > 0L) {
               float f13 = Math.min(1.0F, (float)j / (float)i);
               ShowLightRenderers.face(pose.last(), vertexconsumer1, f15, f11, f15 + f16 * f13, f11 + f12, z + 0.001F, 0.0F, 0.9F * k, 1.0F * k, 1.0F, 15728880);
            }

         }
      }
   }

   private void leftText(PoseStack pose, MultiBufferSource buffers, String s, float x, float cy, float z, float height, int color, float k, float maxW) {
      float f = height / 9.0F;
      String sub = this.font.plainSubstrByWidth(s, (int)(maxW / f));
      pose.pushPose();
      pose.translate(x, cy, z);
      pose.scale(f, -f, f);
      this.font.drawInBatch(sub, 0.0F, -4.0F, dim(color, k), false, pose.last().pose(), buffers, DisplayMode.POLYGON_OFFSET, 0, 15728880);
      pose.popPose();
   }

   private void drawCountdown(ScreenContent c, PoseStack pose, MultiBufferSource buffers, float x0, float y0, float x1, float y1, float z, float k, long gameTime, double sec, int timeColor, int labelColor) {
      long i = Math.max(0L, c.countdownEnd() - gameTime) / 20L;
      String s = i >= 3600L ? String.format("%d:%02d:%02d", i / 3600L, i / 60L % 60L, i % 60L) : String.format("%02d:%02d", i / 60L, i % 60L);
      boolean flag = c.countdownEnd() > 0L && i == 0L;
      float f = y1 - y0;
      boolean flag1 = !c.countdownLabel().isEmpty();
      float f1 = flag1 ? y0 + f * 0.42F : (y0 + y1) / 2.0F;
      if (!flag || (int)(sec * 2.0D) % 2 == 0) {
         float f2 = f * (flag1 ? 0.5F : 0.62F);
         float f3 = (float)this.font.width(s) * f2 / 9.0F;
         if (f3 > (x1 - x0) * 0.92F) {
            f2 *= (x1 - x0) * 0.92F / f3;
         }

         this.text(pose, buffers, s, (x0 + x1) / 2.0F, f1, z, f2, timeColor | -16777216, k);
      }

      if (flag1) {
         this.drawCentered(pose, buffers, c.countdownLabel(), x0, y0 + f * 0.68F, x1, y1, z, 0.2F, labelColor | -16777216, k);
      }

   }
}
