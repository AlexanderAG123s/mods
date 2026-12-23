package com.sammwy.peralove.relationship;

public enum PersonalityTrait {
    ADVENTUROUS("Aventurero/a", "Le fascina explorar mazmorras y biomas desconocidos."),
    ROMANTIC("Romántico/a", "Valora los detalles dulces, flores y cartas emotivas."),
    SHY("Tímido/a", "Le cuesta abrirse al principio, pero es muy leal y tierno/a."),
    WITTY("Ingenioso/a", "Hace bromas rápidas y respuestas creativas."),
    SARCASM("Sarcástico/a", "Tiene un humor irónico pero cariñoso en el fondo."),
    NURTURING("Protector/a", "Se preocupa por la salud, comida y bienestar de su familia."),
    SERIOUS("Formal", "Estructurado/a, responsable y enfocado/a en metas."),
    AMBITIOUS("Ambicioso/a", "Busca siempre mejorar equipo, construcciones y riqueza.");

    public final String label;
    public final String description;

    PersonalityTrait(String label, String description) {
        this.label = label;
        this.description = description;
    }
}

