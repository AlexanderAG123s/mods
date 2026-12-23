package com.sammwy.perapay.bank.business;

public enum BusinessRole {
    OWNER("👑 Dueño", 0xFFFFD60A),
    ADMIN("🛡️ Administrador", 0xFF0A84FF),
    CASHIER("💳 Cajero", 0xFF30D158);

    public final String label;
    public final int color;

    BusinessRole(String label, int color) {
        this.label = label;
        this.color = color;
    }

    public static BusinessRole byIndex(int idx) {
        BusinessRole[] values = values();
        return (idx >= 0 && idx < values.length) ? values[idx] : CASHIER;
    }
}

