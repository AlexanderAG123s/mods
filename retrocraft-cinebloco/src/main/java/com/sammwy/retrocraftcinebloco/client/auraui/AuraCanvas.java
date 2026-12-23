package com.sammwy.retrocraftcinebloco.client.auraui;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.cinebloco.client.peraos.Tela;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * AuraCanvas: High-fidelity multi-target rendering engine.
 * Seamlessly targets both vanilla Minecraft screens (GuiGraphics) and PeraPhone
 * canvas (Tela).
 */
public class AuraCanvas {

    public enum Target {
        VANILLA_GUI,
        PERA_TELA
    }

    private final Target target;
    private final GuiGraphics g;
    private final Tela tela;
    private final Font font;

    private int offsetX = 0;
    private int offsetY = 0;
    private final Deque<int[]> clipStack = new ArrayDeque<>();

    public AuraCanvas(GuiGraphics g) {
        this.target = Target.VANILLA_GUI;
        this.g = g;
        this.tela = null;
        this.font = Minecraft.getInstance().font;
    }

    public AuraCanvas(Tela tela) {
        this.target = Target.PERA_TELA;
        this.tela = tela;
        this.g = tela != null ? tela.g() : null;
        this.font = Minecraft.getInstance().font;
    }

    public Target getTarget() {
        return target;
    }

    public GuiGraphics getGuiGraphics() {
        return g;
    }

    public Tela getTela() {
        return tela;
    }

    public Font getFont() {
        return font;
    }

    public void setOffset(int ox, int oy) {
        this.offsetX = ox;
        this.offsetY = oy;
    }

    // =========================================================================
    // 1. ANTIALIASED ROUNDED GEOMETRIES & SHAPES
    // =========================================================================

    public void drawRoundedRect(int x, int y, int w, int h, int radius, int color) {
        if (w <= 0 || h <= 0)
            return;
        x += offsetX;
        y += offsetY;
        int r = Math.min(radius, Math.min(w / 2, h / 2));

        if (target == Target.PERA_TELA && tela != null) {
            tela.arred(x, y, w, h, r, color);
            return;
        }

        if (g == null)
            return;
        if (r <= 0) {
            g.fill(x, y, x + w, y + h, color);
            return;
        }

        // Mathematical antialiased rounded box on GuiGraphics
        g.fill(x + r, y, x + w - r, y + h, color);

        for (int dy = 0; dy < h; dy++) {
            if (dy < r) {
                float dist = r - dy - 0.5f;
                int dx = (int) Math.round(Math.sqrt(Math.max(0, r * r - dist * dist)));
                g.fill(x + r - dx, y + dy, x + r, y + dy + 1, color);
                g.fill(x + w - r, y + dy, x + w - r + dx, y + dy + 1, color);
            } else if (dy >= h - r) {
                float dist = dy - (h - r) + 0.5f;
                int dx = (int) Math.round(Math.sqrt(Math.max(0, r * r - dist * dist)));
                g.fill(x + r - dx, y + dy, x + r, y + dy + 1, color);
                g.fill(x + w - r, y + dy, x + w - r + dx, y + dy + 1, color);
            }
        }
    }

    public void drawRoundedOutline(int x, int y, int w, int h, int radius, int thickness, int color) {
        if (w <= 0 || h <= 0)
            return;
        x += offsetX;
        y += offsetY;
        int r = Math.min(radius, Math.min(w / 2, h / 2));

        if (target == Target.PERA_TELA && tela != null) {
            tela.contorno(x, y, w, h, r, color);
            return;
        }

        if (g == null)
            return;
        // Outline on GuiGraphics
        g.fill(x + r, y, x + w - r, y + thickness, color);
        g.fill(x + r, y + h - thickness, x + w - r, y + h, color);
        g.fill(x, y + r, x + thickness, y + h - r, color);
        g.fill(x + w - thickness, y + r, x + w, y + h - r, color);

        for (int dy = 0; dy < r; dy++) {
            float dist = r - dy - 0.5f;
            int dx = (int) Math.round(Math.sqrt(Math.max(0, r * r - dist * dist)));
            g.fill(x + r - dx, y + dy, x + r - dx + thickness, y + dy + 1, color);
            g.fill(x + w - r + dx - thickness, y + dy, x + w - r + dx, y + dy + 1, color);

            int bottomY = y + h - 1 - dy;
            g.fill(x + r - dx, bottomY, x + r - dx + thickness, bottomY + 1, color);
            g.fill(x + w - r + dx - thickness, bottomY, x + w - r + dx, bottomY + 1, color);
        }
    }

    // =========================================================================
    // 2. SOFT PENUMBRA DROP SHADOWS
    // =========================================================================

    public void drawSoftShadow(int x, int y, int w, int h, int radius, int shadowColor, int spread) {
        if (spread <= 0)
            return;
        int alphaBase = (shadowColor >>> 24) & 0xFF;
        int rgb = shadowColor & 0x00FFFFFF;

        for (int i = spread; i >= 1; i--) {
            float ratio = (float) (spread - i + 1) / (float) (spread + 1);
            int curAlpha = (int) (alphaBase * ratio * 0.45f);
            if (curAlpha <= 0)
                continue;
            int col = (curAlpha << 24) | rgb;
            drawRoundedRect(x - i, y - i + 1, w + i * 2, h + i * 2, radius + i, col);
        }
    }

    // =========================================================================
    // 3. GRADIENTS & GLOWS
    // =========================================================================

    public void drawGradientRect(int x, int y, int w, int h, int topColor, int bottomColor, int radius) {
        if (radius <= 0) {
            x += offsetX;
            y += offsetY;
            if (g != null) {
                g.fillGradient(x, y, x + w, y + h, topColor, bottomColor);
            } else if (tela != null) {
                tela.faixas(x, y, w, h, topColor, bottomColor, 0);
            }
            return;
        }

        // Clipped rounded gradient
        pushClip(x, y, w, h);
        x += offsetX;
        y += offsetY;
        if (g != null) {
            g.fillGradient(x, y, x + w, y + h, topColor, bottomColor);
        } else if (tela != null) {
            tela.faixas(x, y, w, h, topColor, bottomColor, 0);
        }
        popClip();
    }

    // =========================================================================
    // 4. REAL 3D MINECRAFT ITEM RENDERING
    // =========================================================================

    public void drawItem(ItemStack stack, int x, int y, float scale) {
        if (stack == null || stack.isEmpty())
            return;
        x += offsetX;
        y += offsetY;

        GuiGraphics activeG = g;
        if (activeG == null && tela != null) {
            activeG = tela.g();
        }
        if (activeG == null)
            return;

        RenderSystem.enableDepthTest();
        RenderSystem.enableBlend();

        if (Math.abs(scale - 1.0f) > 0.01f) {
            activeG.pose().pushPose();
            activeG.pose().translate(x, y, 100.0f);
            activeG.pose().scale(scale, scale, 1.0f);
            activeG.renderItem(stack, 0, 0);
            activeG.renderItemDecorations(font, stack, 0, 0);
            activeG.pose().popPose();
        } else {
            activeG.renderItem(stack, x, y);
            activeG.renderItemDecorations(font, stack, x, y);
        }

        RenderSystem.disableBlend();
    }

    // =========================================================================
    // 5. TYPOGRAPHY & TEXT METRICS
    // =========================================================================

    public void drawText(String text, float x, float y, int color, float size, boolean bold, boolean center) {
        if (text == null || text.isEmpty())
            return;
        x += offsetX;
        y += offsetY;

        if (target == Target.PERA_TELA && tela != null) {
            if (center) {
                float textW = tela.largura(text, size);
                tela.texto(text, x - textW / 2.0f, y, color, size, bold);
            } else {
                tela.texto(text, x, y, color, size, bold);
            }
            return;
        }

        if (g == null)
            return;
        float actualScale = size;
        if (Math.abs(actualScale - 1.0f) > 0.05f) {
            g.pose().pushPose();
            g.pose().translate(x, y, 0.0f);
            g.pose().scale(actualScale, actualScale, 1.0f);
            int textW = font.width(text);
            float drawX = center ? (-textW / 2.0f) : 0f;
            g.drawString(font, text, Math.round(drawX), 0, color, false);
            g.pose().popPose();
        } else {
            int textW = font.width(text);
            float drawX = center ? (x - textW / 2.0f) : x;
            g.drawString(font, text, Math.round(drawX), Math.round(y), color, false);
        }
    }

    public float getTextWidth(String text, float size) {
        if (text == null || text.isEmpty())
            return 0f;
        if (target == Target.PERA_TELA && tela != null) {
            return tela.largura(text, size);
        }
        return font.width(text) * size;
    }

    // =========================================================================
    // 6. SCISSOR CLIPPING & FROSTED GLASS
    // =========================================================================

    public void pushClip(int x, int y, int w, int h) {
        x += offsetX;
        y += offsetY;
        clipStack.push(new int[] { x, y, w, h });

        if (target == Target.PERA_TELA && tela != null) {
            tela.recortar(x, y, w, h);
        } else if (g != null) {
            g.enableScissor(x, y, x + w, y + h);
        }
    }

    public void popClip() {
        if (!clipStack.isEmpty()) {
            clipStack.pop();
        }
        if (target == Target.PERA_TELA && tela != null) {
            tela.soltar();
        } else if (g != null) {
            if (clipStack.isEmpty()) {
                g.disableScissor();
            } else {
                int[] prev = clipStack.peek();
                g.enableScissor(prev[0], prev[1], prev[0] + prev[2], prev[1] + prev[3]);
            }
        }
    }

    public void drawFrostedGlass(int x, int y, int w, int h, int radius, int tintColor) {
        drawRoundedRect(x, y, w, h, radius, tintColor);
        drawRoundedOutline(x, y, w, h, radius, 1, 0x22FFFFFF);
    }

    // =========================================================================
    // 7. VECTOR FINANCIAL AREA & SPARKLINE CHARTS
    // =========================================================================

    public void drawAreaChart(int x, int y, int w, int h, java.util.List<Double> values, int lineColor) {
        if (values == null || values.size() < 2 || w <= 4 || h <= 4) {
            return;
        }

        double min = Double.MAX_VALUE;
        double max = -Double.MAX_VALUE;
        for (double v : values) {
            if (v < min) min = v;
            if (v > max) max = v;
        }
        double range = max - min;
        if (range < 0.0001) {
            range = Math.max(1.0, max * 0.05);
            min -= range / 2.0;
        }

        int rgb = lineColor & 0x00FFFFFF;
        int fillTop = (0x55 << 24) | rgb;
        int fillMid = (0x22 << 24) | rgb;
        int glowCol = (0x88 << 24) | rgb;

        int n = values.size();
        int padTop = 3;
        int padBtm = 3;
        int chartH = Math.max(2, h - padTop - padBtm);
        int bottomY = y + h - padBtm;

        // Subtle horizontal grid lines
        int gridColor = 0x16FFFFFF;
        drawRoundedRect(x, y + h / 4, w, 1, 0, gridColor);
        drawRoundedRect(x, y + h / 2, w, 1, 0, gridColor);
        drawRoundedRect(x, y + (h * 3) / 4, w, 1, 0, gridColor);

        // Interpolate column-by-column across width w for smooth continuous vector curve
        int prevPy = -1;
        int lastPx = x;
        int lastPy = y + h / 2;

        for (int dx = 0; dx < w; dx++) {
            float t = (float) dx / (float) Math.max(1, w - 1);
            float exactIdx = t * (n - 1);
            int idx0 = Math.min(n - 1, Math.max(0, (int) Math.floor(exactIdx)));
            int idx1 = Math.min(n - 1, idx0 + 1);
            float frac = exactIdx - idx0;

            double v0 = values.get(idx0);
            double v1 = values.get(idx1);
            double val = v0 + (v1 - v0) * frac;

            double norm = (val - min) / range;
            int py = y + padTop + (int) Math.round((1.0 - norm) * chartH);
            py = Math.max(y + 1, Math.min(bottomY, py));

            int px = x + dx;

            // Fill gradient area under the curve
            int colH = bottomY - py;
            if (colH > 0) {
                int halfH = colH / 2;
                if (halfH > 0) {
                    drawRoundedRect(px, py, 1, halfH, 0, fillTop);
                    drawRoundedRect(px, py + halfH, 1, colH - halfH, 0, fillMid);
                } else {
                    drawRoundedRect(px, py, 1, colH, 0, fillTop);
                }
            }

            // Connect vertical steps smoothly so steep jumps have a continuous line
            if (prevPy != -1 && Math.abs(py - prevPy) > 1) {
                int yStart = Math.min(py, prevPy);
                int yEnd = Math.max(py, prevPy);
                drawRoundedRect(px, yStart, 1, yEnd - yStart + 1, 0, lineColor);
            } else {
                drawRoundedRect(px, py, 1, 2, 0, lineColor);
            }
            // Subtle top glow pixel
            if (py > y + 1) {
                drawRoundedRect(px, py - 1, 1, 1, 0, glowCol);
            }

            prevPy = py;
            lastPx = px;
            lastPy = py;
        }

        // Live pulsing indicator dot on the right-most point
        drawRoundedRect(lastPx - 2, lastPy - 2, 4, 4, 2, 0x44FFFFFF);
        drawRoundedRect(lastPx - 1, lastPy - 1, 3, 3, 1, lineColor);
    }

    // =========================================================================
    // 8. INSTITUTIONAL REAL-TIME CANDLESTICK, EMA, RSI & CROSSHAIR CHARTS
    // =========================================================================

    public void drawDottedHLine(int x, int y, int w, int color) {
        for (int dx = 0; dx < w; dx += 4) {
            int seg = Math.min(2, w - dx);
            drawRoundedRect(x + dx, y, seg, 1, 0, color);
        }
    }

    public void drawDottedVLine(int x, int y, int h, int color) {
        for (int dy = 0; dy < h; dy += 4) {
            int seg = Math.min(2, h - dy);
            drawRoundedRect(x, y + dy, 1, seg, 0, color);
        }
    }

    public void drawLineOverlay(int x, int y, int w, int h, double[] series, double minVal, double maxVal, int color) {
        if (series == null || series.length < 2 || w <= 4 || h <= 4) return;
        double range = Math.max(0.0001, maxVal - minVal);
        int n = series.length;
        int prevY = -1;
        for (int dx = 0; dx < w; dx++) {
            float pos = (float) dx / (float) Math.max(1, w - 1) * (n - 1);
            int i0 = Math.min(n - 1, Math.max(0, (int) Math.floor(pos)));
            int i1 = Math.min(n - 1, i0 + 1);
            float f = pos - i0;
            double v = series[i0] + (series[i1] - series[i0]) * f;
            double norm = (v - minVal) / range;
            int py = y + (int) Math.round((1.0 - norm) * h);
            py = Math.max(y, Math.min(y + h, py));
            if (prevY != -1 && Math.abs(py - prevY) > 1) {
                drawRoundedRect(x + dx, Math.min(py, prevY), 1, Math.abs(py - prevY) + 1, 0, color);
            } else {
                drawRoundedRect(x + dx, py, 1, 1, 0, color);
            }
            prevY = py;
        }
    }

    /**
     * Renders an institutional real-time chart (Japanese Candlesticks or Area Line) with:
     * - Volume histogram bars
     * - Optional EMA 7 (cyan) & EMA 20 (amber) overlays
     * - Optional Support / Resistance dotted reference levels
     * - Optional Position Entry / Liquidation horizontal markers
     * - Live pulsing current price line & right-side price scale
     * - Interactive hover crosshair returning the hovered candle index (-1 if none)
     */
    public int drawProChart(
            int x, int y, int w, int h,
            java.util.List<com.sammwy.retrocraftcinebloco.crypto.CryptoModels.Candle> candles,
            boolean candlestickMode,
            boolean showEma,
            double[] emaFast,
            double[] emaSlow,
            double supportLevel,
            double resistanceLevel,
            double entryLinePrice,
            double liqLinePrice,
            int hoverX, int hoverY,
            boolean showAxisLabels
    ) {
        if (candles == null || candles.isEmpty() || w < 24 || h < 20) return -1;

        int axisW = showAxisLabels ? 28 : 0;
        int plotW = Math.max(12, w - axisW - 2);
        int padTop = 4;
        int padBtm = 3;
        int volH = Math.max(6, (int) (h * 0.16f));
        int priceH = Math.max(10, h - padTop - padBtm - (candlestickMode ? volH : 2));
        int priceY = y + padTop;
        int volBaseY = y + h - padBtm;

        // Compute min/max across candles (+ entry/liq lines if nearby)
        double min = Double.MAX_VALUE;
        double max = -Double.MAX_VALUE;
        double maxVol = 1.0;
        for (var c : candles) {
            if (c.low < min) min = c.low;
            if (c.high > max) max = c.high;
            if (c.volume > maxVol) maxVol = c.volume;
        }
        double rawRange = Math.max(max - min, Math.max(0.001, max * 0.02));
        min -= rawRange * 0.08;
        max += rawRange * 0.08;
        double range = Math.max(0.0001, max - min);

        // Subtle horizontal price grid
        int gridCol = 0x15FFFFFF;
        drawRoundedRect(x, priceY, plotW, 1, 0, gridCol);
        drawRoundedRect(x, priceY + priceH / 2, plotW, 1, 0, gridCol);
        drawRoundedRect(x, priceY + priceH, plotW, 1, 0, gridCol);

        // Support & Resistance subtle reference levels
        if (showAxisLabels && supportLevel > min && supportLevel < max) {
            int sy = priceY + (int) Math.round((1.0 - (supportLevel - min) / range) * priceH);
            drawDottedHLine(x, sy, plotW, 0x3822C55E);
        }
        if (showAxisLabels && resistanceLevel > min && resistanceLevel < max) {
            int ry = priceY + (int) Math.round((1.0 - (resistanceLevel - min) / range) * priceH);
            drawDottedHLine(x, ry, plotW, 0x38EF4444);
        }

        int n = candles.size();
        int hoveredIdx = -1;
        boolean isHovering = (hoverX >= x && hoverX < x + plotW && hoverY >= y && hoverY < y + h);
        if (isHovering && n > 0) {
            float ratio = (float) (hoverX - x) / (float) Math.max(1, plotW);
            hoveredIdx = Math.max(0, Math.min(n - 1, (int) (ratio * n)));
        }

        int green = 0xFF22C55E;
        int red = 0xFFEF4444;
        var lastCandle = candles.get(n - 1);
        double livePrice = lastCandle.close;
        boolean overallUp = livePrice >= candles.get(0).open;

        if (candlestickMode) {
            float step = (float) plotW / (float) Math.max(1, n);
            int bodyW = Math.max(1, Math.min(5, (int) Math.floor(step) - 1));
            for (int i = 0; i < n; i++) {
                var c = candles.get(i);
                boolean bull = c.close >= c.open;
                int col = bull ? green : red;
                int cxCenter = x + (int) Math.floor((i + 0.5f) * step);
                int bx = cxCenter - bodyW / 2;

                // Subtle column highlight when hovered
                if (i == hoveredIdx) {
                    drawRoundedRect(Math.max(x, bx - 1), y + 1, bodyW + 2, h - 2, 0, 0x16FFFFFF);
                }

                // Volume histogram bar at bottom
                int vh = Math.max(1, (int) Math.round((c.volume / maxVol) * (volH - 1)));
                int vCol = bull ? 0x2E22C55E : 0x2EEF4444;
                drawRoundedRect(bx, volBaseY - vh, bodyW, vh, 0, vCol);

                // High-Low wick
                int yHigh = priceY + (int) Math.round((1.0 - (c.high - min) / range) * priceH);
                int yLow = priceY + (int) Math.round((1.0 - (c.low - min) / range) * priceH);
                int yOpen = priceY + (int) Math.round((1.0 - (c.open - min) / range) * priceH);
                int yClose = priceY + (int) Math.round((1.0 - (c.close - min) / range) * priceH);

                yHigh = Math.max(priceY, Math.min(priceY + priceH, yHigh));
                yLow = Math.max(priceY, Math.min(priceY + priceH, yLow));
                yOpen = Math.max(priceY, Math.min(priceY + priceH, yOpen));
                yClose = Math.max(priceY, Math.min(priceY + priceH, yClose));

                drawRoundedRect(cxCenter, yHigh, 1, Math.max(1, yLow - yHigh + 1), 0, col);

                // Candle body
                int topB = Math.min(yOpen, yClose);
                int botB = Math.max(yOpen, yClose);
                int bH = Math.max(1, botB - topB);
                drawRoundedRect(bx, topB, bodyW, bH, 0, col);

                // Live pulsing outer aura on active (rightmost) candle
                if (i == n - 1) {
                    long phase = (System.currentTimeMillis() / 450L) % 2L;
                    int pulseCol = phase == 0 ? (bull ? 0x4422C55E : 0x44EF4444) : 0x22FFFFFF;
                    drawRoundedRect(bx - 1, Math.max(priceY, topB - 1), bodyW + 2, bH + 2, 0, pulseCol);
                    drawRoundedRect(bx, topB, bodyW, bH, 0, col);
                }
            }
        } else {
            // Smooth area / line chart mode
            int lineCol = overallUp ? green : red;
            int rgb = lineCol & 0x00FFFFFF;
            int fillTop = (0x48 << 24) | rgb;
            int fillMid = (0x18 << 24) | rgb;
            int prevPy = -1;
            int lastPx = x;
            int lastPy = priceY + priceH / 2;

            for (int dx = 0; dx < plotW; dx++) {
                float pos = (float) dx / (float) Math.max(1, plotW - 1) * (n - 1);
                int i0 = Math.min(n - 1, Math.max(0, (int) Math.floor(pos)));
                int i1 = Math.min(n - 1, i0 + 1);
                float frac = pos - i0;
                double v = candles.get(i0).close + (candles.get(i1).close - candles.get(i0).close) * frac;
                int py = priceY + (int) Math.round((1.0 - (v - min) / range) * priceH);
                py = Math.max(priceY, Math.min(priceY + priceH, py));
                int px = x + dx;

                int colH = (priceY + priceH) - py;
                if (colH > 0) {
                    int halfH = colH / 2;
                    if (halfH > 0) {
                        drawRoundedRect(px, py, 1, halfH, 0, fillTop);
                        drawRoundedRect(px, py + halfH, 1, colH - halfH, 0, fillMid);
                    } else {
                        drawRoundedRect(px, py, 1, colH, 0, fillTop);
                    }
                }
                if (prevPy != -1 && Math.abs(py - prevPy) > 1) {
                    drawRoundedRect(px, Math.min(py, prevPy), 1, Math.abs(py - prevPy) + 1, 0, lineCol);
                } else {
                    drawRoundedRect(px, py, 1, 2, 0, lineCol);
                }
                prevPy = py;
                lastPx = px;
                lastPy = py;
            }
            drawRoundedRect(lastPx - 2, lastPy - 2, 4, 4, 2, 0x44FFFFFF);
            drawRoundedRect(lastPx - 1, lastPy - 1, 3, 3, 1, lineCol);
        }

        // EMA 7 (Cyan) & EMA 20 (Amber) Overlays
        if (showEma) {
            if (emaSlow != null && emaSlow.length >= 2) {
                drawLineOverlay(x, priceY, plotW, priceH, emaSlow, min, max, 0xCCF59E0B);
            }
            if (emaFast != null && emaFast.length >= 2) {
                drawLineOverlay(x, priceY, plotW, priceH, emaFast, min, max, 0xEE38BDF8);
            }
        }

        // Open Position Markers (Entry & Liquidation)
        if (entryLinePrice > min && entryLinePrice < max) {
            int ey = priceY + (int) Math.round((1.0 - (entryLinePrice - min) / range) * priceH);
            drawDottedHLine(x, ey, plotW, 0xCC38BDF8);
        }
        if (liqLinePrice > min && liqLinePrice < max) {
            int ly = priceY + (int) Math.round((1.0 - (liqLinePrice - min) / range) * priceH);
            drawDottedHLine(x, ly, plotW, 0xEEEF4444);
        }

        // Live Current Price Dotted Line + Right Axis Price Scale
        int liveY = priceY + (int) Math.round((1.0 - (livePrice - min) / range) * priceH);
        liveY = Math.max(priceY, Math.min(priceY + priceH, liveY));
        int liveCol = lastCandle.close >= lastCandle.open ? green : red;
        drawDottedHLine(x, liveY, plotW, (0x88 << 24) | (liveCol & 0x00FFFFFF));

        if (showAxisLabels) {
            int axisX = x + plotW + 2;
            drawText(formatCompactAxis(max), axisX, priceY - 1, 0xFF64748B, 0.38f, false, false);
            drawText(formatCompactAxis(min), axisX, priceY + priceH - 4, 0xFF64748B, 0.38f, false, false);

            int tagY = Math.max(y + 1, Math.min(y + h - 9, liveY - 4));
            drawRoundedRect(axisX - 1, tagY, axisW, 8, 2, liveCol);
            drawText(formatCompactAxis(livePrice), axisX + axisW / 2.0f - 1, tagY + 1, 0xFF04140A, 0.38f, true, true);
        }

        // Interactive Hover Crosshair
        if (isHovering && hoveredIdx >= 0) {
            float step = (float) plotW / (float) Math.max(1, n);
            int cxLine = x + (int) Math.floor((hoveredIdx + 0.5f) * step);
            drawDottedVLine(cxLine, y + 1, h - 2, 0x66CBD5E1);
            int clampedHY = Math.max(priceY, Math.min(priceY + priceH, hoverY));
            drawDottedHLine(x, clampedHY, plotW, 0x44CBD5E1);
        }

        return hoveredIdx;
    }

    public void drawRsiStrip(int x, int y, int w, int h, double[] rsiValues, double currentRsi) {
        if (w < 24 || h < 12) return;
        drawRoundedRect(x, y, w, h, 5, 0xFF0D1017);

        int labelW = 36;
        int plotW = Math.max(10, w - labelW - 6);
        int plotX = x + 3;
        int plotY = y + 3;
        int plotH = Math.max(6, h - 6);

        // Overbought (70) & Oversold (30) zones
        int y70 = plotY + (int) Math.round(0.30 * plotH);
        int y30 = plotY + (int) Math.round(0.70 * plotH);
        drawDottedHLine(plotX, y70, plotW, 0x44EF4444);
        drawDottedHLine(plotX, y30, plotW, 0x4422C55E);

        if (rsiValues != null && rsiValues.length >= 2) {
            int rsiCol = currentRsi >= 70.0 ? 0xFFEF4444 : (currentRsi <= 30.0 ? 0xFF22C55E : 0xFFA855F7);
            drawLineOverlay(plotX, plotY, plotW, plotH, rsiValues, 0.0, 100.0, rsiCol);
        }

        int badgeCol = currentRsi >= 70.0 ? 0xFFEF4444 : (currentRsi <= 30.0 ? 0xFF22C55E : 0xFF94A3B8);
        String rsiTxt = String.format(java.util.Locale.ROOT, "RSI %.0f", currentRsi);
        drawText(rsiTxt, x + w - labelW / 2.0f - 1, y + h / 2.0f - 3, badgeCol, 0.44f, true, true);
    }

    private String formatCompactAxis(double v) {
        if (v >= 1000.0) return String.format(java.util.Locale.ROOT, "%.0f", v);
        if (v >= 10.0) return String.format(java.util.Locale.ROOT, "%.1f", v);
        if (v >= 1.0) return String.format(java.util.Locale.ROOT, "%.2f", v);
        return String.format(java.util.Locale.ROOT, "%.3f", v);
    }
}
