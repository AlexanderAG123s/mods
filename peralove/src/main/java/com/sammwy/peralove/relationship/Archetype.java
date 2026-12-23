package com.sammwy.peralove.relationship;

public enum Archetype {
    ALCHEMIST("Alquimista", "🧪", "Pociones, verrugas del Nether y polvos brillantes."),
    WARRIOR("Guerrero/a", "⚔️", "Espadas forjadas, escudos y batallas contra jefes."),
    FARMER("Granjero/a", "🌾", "Trigo dorado, panes recién horneados y campos soleados."),
    MINER("Minero/a", "⛏️", "Diamantes, minerales raros y la emoción de las profundidades."),
    SCHOLAR("Erudito/a", "📖", "Libros de encantamiento, bibliotecas y relatos antiguos."),
    MERCHANT("Comerciante", "💰", "Esmeraldas, comercio de lujo y ferias de pueblo."),
    BARD("Bardo/a", "🎵", "Discos de música, versos románticos y melodías acústicas."),
    BLACKSMITH("Herrero/a", "🔨", "Yunkes, armaduras pesadas y fuego de forja.");

    public final String label;
    public final String icon;
    public final String passion;

    Archetype(String label, String icon, String passion) {
        this.label = label;
        this.icon = icon;
        this.passion = passion;
    }
}

