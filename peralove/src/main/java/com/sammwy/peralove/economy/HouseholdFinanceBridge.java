package com.sammwy.peralove.economy;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.lang.reflect.Method;

public final class HouseholdFinanceBridge {

    private static Boolean available = null;

    public static boolean isAvailable() {
        if (available == null) {
            try {
                Class.forName("com.sammwy.perapay.bank.BankManager");
                available = true;
            } catch (ClassNotFoundException e) {
                available = false;
            }
        }
        return available;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static boolean depositSpouseAllowance(ServerPlayer player, String spouseName, int amount, String note) {
        if (!isAvailable() || player == null || amount <= 0) return false;
        try {
            Class<?> bmClass = Class.forName("com.sammwy.perapay.bank.BankManager");
            Method getMethod = bmClass.getMethod("get");
            Object bm = getMethod.invoke(null);

            Method getAccMethod = bmClass.getMethod("getOrCreateAccount", ServerPlayer.class);
            Object acc = getAccMethod.invoke(bm, player);
            if (acc == null) return false;

            Class<?> accClass = acc.getClass();
            Class<?> catClass = Class.forName("com.sammwy.perapay.bank.Transaction$Category");
            Object incomeCat = Enum.valueOf((Class<Enum>) catClass.asSubclass(Enum.class), "TRANSFER");

            Method depositMethod = accClass.getMethod("deposit", long.class, String.class, String.class, catClass);
            depositMethod.invoke(acc, (long) amount, "Presupuesto Familiar (" + spouseName + ")", note, incomeCat);

            Method syncMethod = bmClass.getMethod("syncToPlayer", ServerPlayer.class, accClass);
            syncMethod.invoke(bm, player, acc);

            player.displayClientMessage(
                    Component.literal("§6💳 [PeraPay] §a+§e" + amount + " 🟩 §fAporte familiar de tu cónyuge §d" + spouseName + "§f: " + note),
                    false
            );
            return true;
        } catch (Throwable t) {
            return false;
        }
    }
}

