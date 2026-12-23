package com.sammwy.peralove.relationship;

public enum RelationshipTier {
    STRANGER("Desconocido/a", 0xFF8E8E93, 0, 19, "Apenas se han cruzado un par de palabras."),
    ACQUAINTANCE("Conocido/a", 0xFF30D158, 20, 39, "Sabe quién eres y hay simpatía mutua."),
    FRIEND("Amigo/a", 0xFF0A84FF, 40, 59, "Comparten historias y disfrutan pasar tiempo juntos."),
    CRUSH("Interés Amoroso", 0xFFBF5AF2, 60, 79, "Hay química evidente y nervios al verse."),
    DATING("Pareja", 0xFFFF2D55, 80, 89, "Son pareja oficial. Hay exclusividad y cariño."),
    BETROTHED("Prometido/a", 0xFFFF9500, 90, 99, "Aceptó el anillo de compromiso. Boda pendiente."),
    SPOUSE("Esposo/a (Familia)", 0xFFFFD60A, 100, 100, "Unidos en matrimonio sagrado. Forman un hogar.");

    public final String label;
    public final int color;
    public final int minAffection;
    public final int maxAffection;
    public final String description;

    RelationshipTier(String label, int color, int minAffection, int maxAffection, String description) {
        this.label = label;
        this.color = color;
        this.minAffection = minAffection;
        this.maxAffection = maxAffection;
        this.description = description;
    }

    public static RelationshipTier fromAffection(int affection) {
        int a = Math.max(0, Math.min(100, affection));
        for (RelationshipTier tier : values()) {
            if (a >= tier.minAffection && a <= tier.maxAffection) {
                return tier;
            }
        }
        return STRANGER;
    }
}

