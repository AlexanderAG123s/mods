package com.sammwy.peralove.social;

public enum StatType {
    CHARISMA("Carisma", "✨", 0xFFFFD600, "Aumenta la probabilidad de match inicial y reduce la hostilidad de chicas orgullosas."),
    ELOQUENCE("Elocuencia", "📜", 0xFF64D2FF, "Desbloquea respuestas más dulces y evita penalizaciones al conversar."),
    BRAVERY("Valentía", "⚔️", 0xFFFF453A, "Impresiona a chicas guerreras, cazarrecompensas y arquetipos Yandere."),
    EMPATHY("Empatía", "🌸", 0xFFFF69B4, "Permite acercarse con éxito a chicas tímidas (Dandere) e inocentes."),
    STYLE("Estilo", "🎩", 0xFFBF5AF2, "Requisito para ser aceptado por la realeza y chicas refinadas (Himedere).");

    public final String label;
    public final String icon;
    public final int color;
    public final String perkDescription;

    StatType(String label, String icon, int color, String perkDescription) {
        this.label = label;
        this.icon = icon;
        this.color = color;
        this.perkDescription = perkDescription;
    }
}

