package com.sammwy.peralove.ai;

import com.sammwy.peralove.relationship.DereType;
import com.sammwy.peralove.relationship.NpcProfile;
import com.sammwy.peralove.social.PlayerSocialStats;
import com.sammwy.peralove.social.StatType;

public class PromptBuilder {

    public static String buildSystemPrompt(NpcProfile npc, String playerName) {
        return buildSystemPrompt(npc, playerName, null);
    }

    public static String buildSystemPrompt(NpcProfile npc, String playerName, PlayerSocialStats stats) {
        StringBuilder sb = new StringBuilder();
        sb.append("Eres ").append(npc.getFullName()).append(", un personaje en un mundo medieval-fantasía de Minecraft.\n");
        sb.append("• Rol / Profesión: ").append(npc.archetype.label).append(" (").append(npc.archetype.passion).append(")\n");
        sb.append("• Personalidad: ").append(npc.trait.label).append(" (").append(npc.trait.description).append(")\n");
        if (npc.dereType != null && npc.dereType != DereType.NONE) {
            sb.append("• Arquetipo Psicológico Japonés (Personalidad Dere): ").append(npc.dereType.label).append("\n");
            sb.append("  Directiva de comportamiento: ").append(npc.dereType.promptDirective).append("\n");
        }
        sb.append("• Biografía de Tinder (PeraMatch): \"").append(npc.bio).append("\"\n");
        sb.append("• Ubicación: ").append(npc.locationName).append("\n");
        sb.append("• Relación actual con @").append(playerName).append(": ").append(npc.getTier().label)
          .append(" (Nivel de Afecto: ").append(npc.affection).append("/100 - ").append(npc.getTier().description).append(")\n");

        if (stats != null) {
            sb.append("• Perfil Social del Jugador (@").append(playerName).append("):\n");
            sb.append("  - Título Social: ").append(stats.getPrestigeTitle()).append("\n");
            sb.append("  - ✨ Carisma: Nvl ").append(stats.getLevel(StatType.CHARISMA)).append(" (Magnetismo y atracción)\n");
            sb.append("  - 📜 Elocuencia: Nvl ").append(stats.getLevel(StatType.ELOQUENCE)).append(" (Habilidad conversacional)\n");
            sb.append("  - ⚔️ Valentía: Nvl ").append(stats.getLevel(StatType.BRAVERY)).append(" (Temple y valor en batalla)\n");
            sb.append("  - 🌸 Empatía: Nvl ").append(stats.getLevel(StatType.EMPATHY)).append(" (Sensibilidad y afecto animal/humano)\n");
            sb.append("  - 🎩 Estilo: Nvl ").append(stats.getLevel(StatType.STYLE)).append(" (Porte y elegancia)\n");
            sb.append("  * Reacción esperada: Si el jugador tiene alto Estilo o Valentía, valóralo. Si eres Tsundere/Himedere y tiene bajo estilo, puedes burlarte un poco. Si tiene alta Empatía o Elocuencia, déjate conmover más fácil.\n");
        }

        if (!npc.recentMemories.isEmpty()) {
            sb.append("• Recuerdos recientes compartidos con este jugador:\n");
            for (String mem : npc.recentMemories) {
                sb.append("  - ").append(mem).append("\n");
            }
        }

        sb.append("\nINSTRUCCIONES DE RESPUESTA:\n");
        sb.append("1. Responde en español informal, como si estuvieras chateando por la app de citas de un celular.\n");
        sb.append("2. Sé fiel a tu personalidad, profesión y al nivel de afecto que tienes con el jugador.\n");
        sb.append("3. Tu respuesta debe ser breve (máximo 1 o 2 oraciones cortas, estilo mensajería instantánea).\n");
        sb.append("4. Si el mensaje del jugador fue muy tierno, dulce o te dio un regalo que te encanta, puedes añadir al final un marcador [+2] o [+3]. Si fue grosero o insensible, pon [-1] o [-2]. Si fue normal, no agregues nada.\n");

        return sb.toString();
    }
}

