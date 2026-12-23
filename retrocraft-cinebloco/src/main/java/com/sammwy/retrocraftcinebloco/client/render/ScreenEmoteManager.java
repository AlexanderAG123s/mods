package com.sammwy.retrocraftcinebloco.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Manages live floating emote particles (🔥, 👏, 😱, 🏆, ❤️) projected across CineBloco screens in 3D Minecraft space.
 */
public class ScreenEmoteManager {

    public static class EmoteParticle {
        public final String emoji;
        public float x;      // relative X (-0.45 to +0.45)
        public float y;      // vertical progress (0.0 at bottom -> 1.0 at top)
        public float speedY; // vertical float speed
        public float sway;   // horizontal sine phase
        public float swaySpeed;
        public float alpha;  // 1.0 -> 0.0
        public float scale;  // size multiplier

        public EmoteParticle(String emoji, float startX) {
            this.emoji = emoji;
            this.x = startX;
            this.y = 0.05f;
            this.speedY = 0.012f + (float) (Math.random() * 0.008f);
            this.sway = (float) (Math.random() * Math.PI * 2);
            this.swaySpeed = 0.04f + (float) (Math.random() * 0.04f);
            this.alpha = 1.0f;
            this.scale = 0.9f + (float) (Math.random() * 0.4f);
        }

        public boolean update() {
            this.y += this.speedY;
            this.sway += this.swaySpeed;
            this.x += (float) Math.sin(this.sway) * 0.002f;
            this.alpha -= 0.014f;
            return this.alpha > 0.0f && this.y < 1.0f;
        }
    }

    private static final Map<BlockPos, List<EmoteParticle>> activeEmotes = new ConcurrentHashMap<>();

    public static void addEmote(BlockPos screenPos, String emoji) {
        if (screenPos == null || emoji == null || emoji.isEmpty()) return;
        float startX = (float) ((Math.random() * 0.8) - 0.4);
        activeEmotes.computeIfAbsent(screenPos.immutable(), k -> new CopyOnWriteArrayList<>())
                .add(new EmoteParticle(emoji, startX));
    }

    public static void renderEmotes(PoseStack poseStack, MultiBufferSource bufferSource, Font font,
                                    BlockPos screenPos, float cx, float y0, float y1, float zPos, float totalW, boolean projects) {
        List<EmoteParticle> list = activeEmotes.get(screenPos);
        if (list == null || list.isEmpty()) return;

        float screenH = Math.abs(y1 - y0);

        for (EmoteParticle p : list) {
            if (!p.update()) {
                list.remove(p);
                continue;
            }

            float px = cx + p.x * totalW;
            float py = y0 + p.y * screenH;
            int a = Math.round(Math.max(0, Math.min(1, p.alpha)) * 255);
            int color = (a << 24) | 0xFFFFFF;

            poseStack.pushPose();
            poseStack.translate(px, py, zPos + 0.003f);
            float s = (totalW / 256.0f) * 1.8f * p.scale;
            if (projects) s = -s;
            poseStack.scale(s, -s, s);

            int w = font.width(p.emoji);
            font.drawInBatch(p.emoji, -w / 2.0f, -4.0f, color, false,
                    poseStack.last().pose(), bufferSource, Font.DisplayMode.SEE_THROUGH, 0, 0xF000F0);
            poseStack.popPose();
        }
    }
}

