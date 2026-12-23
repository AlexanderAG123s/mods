package com.sammwy.retrocraftcinebloco.client.peraos;

import com.sammwy.retrocraftcinebloco.tournament.EvoTournament;
import dev.cinebloco.client.peraos.Tela;

import java.util.ArrayList;
import java.util.List;

/**
 * Renders an Apple Cupertino-styled, interactive Double Elimination / Single Elimination bracket tree.
 */
public class EvoBracketRenderer {

    // Palette
    private static final int BG_NODE = 0xFF1C1C1E;
    private static final int BORDER_NODE = 0xFF2C2C2E;
    private static final int BORDER_ACTIVE = 0xFFFFD60A;
    private static final int TEXT_PRIMARY = 0xFFFFFFFF;
    private static final int TEXT_SECONDARY = 0xFF8E8E93;
    private static final int LINE_COLOR = 0xFF38383A;

    public static void renderTree(Tela t, EvoTournament tourney, int x0, int y0, int w, int h) {
        if (tourney == null) return;

        List<String> pool = new ArrayList<>(tourney.participants);
        if (pool.isEmpty()) {
            t.meioDe("Aún no hay participantes en el bracket", x0, w, y0 + h / 2, TEXT_SECONDARY, 0.75f, false);
            return;
        }

        // Header
        t.texto("ÁRBOL DE BRACKETS • " + tourney.title.toUpperCase(), x0 + 10, y0 + 6, 0xFFFFD60A, 0.78f, true);
        t.texto("Formato: " + (tourney.doubleElimination ? "Doble Eliminación" : "Eliminación Directa") + " • " + tourney.game, x0 + 10, y0 + 18, TEXT_SECONDARY, 0.62f, false);

        int nodeW = Math.min(84, (w - 30) / 3);
        int nodeH = 26;
        int col1X = x0 + 8;
        int col2X = col1X + nodeW + 16;
        int col3X = col2X + nodeW + 16;

        // Column Titles
        t.texto("CUARTOS", col1X, y0 + 32, TEXT_SECONDARY, 0.60f, true);
        t.texto("SEMIS", col2X, y0 + 32, TEXT_SECONDARY, 0.60f, true);
        t.texto("FINAL 👑", col3X, y0 + 32, 0xFFFFD60A, 0.60f, true);

        // Round 1 pairs
        int startY = y0 + 46;
        int count = Math.min(8, pool.size());
        for (int i = 0; i < count; i += 2) {
            String p1 = pool.get(i);
            String p2 = (i + 1 < pool.size()) ? pool.get(i + 1) : "BYE";

            int myY = startY + (i / 2) * 36;
            boolean active = tourney.status == EvoTournament.Status.IN_PROGRESS
                    && ((p1.equalsIgnoreCase(tourney.matchP1) && p2.equalsIgnoreCase(tourney.matchP2))
                    || (p2.equalsIgnoreCase(tourney.matchP1) && p1.equalsIgnoreCase(tourney.matchP2)));

            drawMatchNode(t, col1X, myY, nodeW, nodeH, p1, p2, active);

            // Connector lines
            t.linhaH(col1X + nodeW, myY + nodeH / 2, 8, LINE_COLOR);
            if (i % 4 == 0) {
                t.ret(col1X + nodeW + 8, myY + nodeH / 2, 1, 36, LINE_COLOR);
                t.linhaH(col1X + nodeW + 8, myY + nodeH / 2 + 18, 8, LINE_COLOR);
            }
        }

        // Semifinals
        int semiY1 = startY + 18;
        int semiY2 = semiY1 + 54;
        String s1 = tourney.matchP1.isEmpty() ? (pool.size() > 0 ? pool.get(0) : "P1") : tourney.matchP1;
        String s2 = tourney.matchP2.isEmpty() ? (pool.size() > 1 ? pool.get(1) : "P2") : tourney.matchP2;
        drawMatchNode(t, col2X, semiY1, nodeW, nodeH, s1, s2, tourney.roundName.contains("SEMI"));
        t.linhaH(col2X + nodeW, semiY1 + nodeH / 2, 12, LINE_COLOR);

        if (pool.size() > 4) {
            String s3 = pool.size() > 2 ? pool.get(2) : "P3";
            String s4 = pool.size() > 3 ? pool.get(3) : "P4";
            drawMatchNode(t, col2X, semiY2, nodeW, nodeH, s3, s4, false);
            t.linhaH(col2X + nodeW, semiY2 + nodeH / 2, 12, LINE_COLOR);
            t.ret(col2X + nodeW + 12, semiY1 + nodeH / 2, 1, semiY2 - semiY1, LINE_COLOR);
            t.linhaH(col2X + nodeW + 12, (semiY1 + semiY2 + nodeH) / 2, 8, LINE_COLOR);
        }

        // Grand Final
        int finalY = (semiY1 + semiY2) / 2;
        boolean finalActive = tourney.roundName.contains("FINAL");
        String f1 = !tourney.champion.isEmpty() ? tourney.champion : (tourney.matchP1.isEmpty() ? "Finalista 1" : tourney.matchP1);
        String f2 = !tourney.champion.isEmpty() ? "(Subcampeón)" : (tourney.matchP2.isEmpty() ? "Finalista 2" : tourney.matchP2);
        drawMatchNode(t, col3X, finalY, nodeW, nodeH, f1, f2, finalActive);

        if (!tourney.champion.isEmpty()) {
            t.meioDe("👑 " + tourney.champion, col3X, nodeW, finalY + nodeH + 4, 0xFFFFD60A, 0.65f, true);
        }
    }

    private static void drawMatchNode(Tela t, int x, int y, int w, int h, String p1, String p2, boolean active) {
        int borderColor = active ? BORDER_ACTIVE : BORDER_NODE;
        t.arred(x, y, w, h, 4, BG_NODE);
        t.contorno(x, y, w, h, 4, borderColor);
        t.linhaH(x + 2, y + h / 2, w - 4, LINE_COLOR);

        String n1 = p1.length() > 9 ? p1.substring(0, 8) + ".." : p1;
        String n2 = p2.length() > 9 ? p2.substring(0, 8) + ".." : p2;

        t.texto(n1, x + 4, y + 3, active ? TEXT_PRIMARY : TEXT_SECONDARY, 0.60f, active);
        t.texto(n2, x + 4, y + 14, active ? TEXT_PRIMARY : TEXT_SECONDARY, 0.60f, active);

        if (active) {
            t.texto("⚡", x + w - 10, y + 8, BORDER_ACTIVE, 0.55f, true);
        }
    }
}

