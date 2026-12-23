package com.sammwy.perapay.bank;

public enum CardTier {
    STANDARD("Estándar", "Azul Clásico", 0xFF0A84FF, 0xFF141416, 100),
    SILVER("Plata", "Plata Cepillada", 0xFFE5E5EA, 0xFF2C2C2E, 250),
    GOLD("Oro VIP", "Oro Champagne", 0xFFFFD60A, 0xFF3A2E0F, 500),
    TITANIUM_BLACK("Black Titanium", "Titanio Espacial", 0xFFBF5AF2, 0xFF121214, 1500);

    public final String displayName;
    public final String finishName;
    public final int accentColor;
    public final int cardBgColor;
    public final int dailyLimit;

    CardTier(String displayName, String finishName, int accentColor, int cardBgColor, int dailyLimit) {
        this.displayName = displayName;
        this.finishName = finishName;
        this.accentColor = accentColor;
        this.cardBgColor = cardBgColor;
        this.dailyLimit = dailyLimit;
    }

    public static CardTier byIndex(int idx) {
        CardTier[] v = values();
        return (idx >= 0 && idx < v.length) ? v[idx] : STANDARD;
    }
}

