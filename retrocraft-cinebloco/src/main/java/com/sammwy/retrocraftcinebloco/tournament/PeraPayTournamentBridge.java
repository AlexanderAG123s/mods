package com.sammwy.retrocraftcinebloco.tournament;

import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.UUID;

/**
 * Safe, zero-crash reflection bridge to PeraPay (PeraWallet).
 * Links PeraWallet persistently with PeraShop, PeraTrade, HashNet, PeraChat, and EVO Tournaments.
 */
public final class PeraPayTournamentBridge {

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

    public static boolean isPeraPayAvailable() {
        return isAvailable();
    }

    public static double getBalance(ServerPlayer player) {
        if (!isAvailable() || player == null) return 0.0;
        try {
            Class<?> bmClass = Class.forName("com.sammwy.perapay.bank.BankManager");
            Object bm = bmClass.getMethod("get").invoke(null);

            // Preferred unified API on BankManager
            try {
                Method bmBal = bmClass.getMethod("getBalance", ServerPlayer.class);
                Object res = bmBal.invoke(bm, player);
                if (res instanceof Number n) {
                    return n.doubleValue();
                }
            } catch (NoSuchMethodException ignored) {}

            // Fallback: inspect BankAccount directly (method or public field)
            Object acc = bmClass.getMethod("getOrCreateAccount", ServerPlayer.class).invoke(bm, player);
            if (acc == null) return 0.0;

            Class<?> accClass = acc.getClass();
            try {
                Object bal = accClass.getMethod("getBalance").invoke(acc);
                if (bal instanceof Number n) return n.doubleValue();
            } catch (NoSuchMethodException ignored) {
                Field balField = accClass.getField("balance");
                return ((Number) balField.get(acc)).doubleValue();
            }
        } catch (Throwable t) {
            System.err.println("[PeraPayBridge] Error reading PeraWallet balance: " + t.getMessage());
        }
        return 0.0;
    }

    public static boolean withdraw(ServerPlayer player, long amount, String counterparty, String concept, String categoryName) {
        if (!isAvailable() || player == null || amount <= 0L) return false;
        try {
            Class<?> bmClass = Class.forName("com.sammwy.perapay.bank.BankManager");
            Object bm = bmClass.getMethod("get").invoke(null);

            // Preferred atomic + persistent API
            try {
                Method extW = bmClass.getMethod("externalWithdraw", ServerPlayer.class, long.class, String.class, String.class, String.class);
                Object res = extW.invoke(bm, player, amount, counterparty, concept, categoryName);
                return Boolean.TRUE.equals(res);
            } catch (NoSuchMethodException ignored) {}

            // Fallback for older PeraPay versions
            Object acc = bmClass.getMethod("getOrCreateAccount", ServerPlayer.class).invoke(bm, player);
            if (acc == null) return false;
            Class<?> accClass = acc.getClass();
            if (!Boolean.TRUE.equals(accClass.getMethod("canWithdraw", long.class).invoke(acc, amount))) {
                return false;
            }
            Class<?> catClass = Class.forName("com.sammwy.perapay.bank.Transaction$Category");
            Object cat = resolveCategory(catClass, categoryName, "MERCHANT_PURCHASE");
            accClass.getMethod("withdraw", long.class, String.class, String.class, catClass)
                    .invoke(acc, amount, counterparty, concept, cat);
            bmClass.getMethod("syncToPlayer", ServerPlayer.class, accClass).invoke(bm, player, acc);
            invokeMarkDirty(bmClass, bm, player);
            return true;
        } catch (Throwable t) {
            System.err.println("[PeraPayBridge] Error executing withdraw: " + t.getMessage());
            return false;
        }
    }

    public static boolean deposit(ServerPlayer player, long amount, String counterparty, String concept, String categoryName) {
        if (!isAvailable() || player == null || amount <= 0L) return false;
        try {
            Class<?> bmClass = Class.forName("com.sammwy.perapay.bank.BankManager");
            Object bm = bmClass.getMethod("get").invoke(null);

            // Preferred atomic + persistent API
            try {
                Method extD = bmClass.getMethod("externalDeposit", ServerPlayer.class, long.class, String.class, String.class, String.class);
                Object res = extD.invoke(bm, player, amount, counterparty, concept, categoryName);
                return Boolean.TRUE.equals(res);
            } catch (NoSuchMethodException ignored) {}

            // Fallback for older PeraPay versions
            Object acc = bmClass.getMethod("getOrCreateAccount", ServerPlayer.class).invoke(bm, player);
            if (acc == null) return false;
            Class<?> accClass = acc.getClass();
            Class<?> catClass = Class.forName("com.sammwy.perapay.bank.Transaction$Category");
            Object cat = resolveCategory(catClass, categoryName, "TRANSFER");
            accClass.getMethod("deposit", long.class, String.class, String.class, catClass)
                    .invoke(acc, amount, counterparty, concept, cat);
            bmClass.getMethod("syncToPlayer", ServerPlayer.class, accClass).invoke(bm, player, acc);
            invokeMarkDirty(bmClass, bm, player);
            return true;
        } catch (Throwable t) {
            System.err.println("[PeraPayBridge] Error executing deposit: " + t.getMessage());
            return false;
        }
    }

    public static boolean depositOffline(MinecraftServer server, UUID uuid, String ownerName, long amount,
                                         String counterparty, String concept, String categoryName) {
        if (!isAvailable() || server == null || uuid == null || amount <= 0L) return false;
        try {
            Class<?> bmClass = Class.forName("com.sammwy.perapay.bank.BankManager");
            Object bm = bmClass.getMethod("get").invoke(null);
            Method extOff = bmClass.getMethod("externalDepositOffline",
                    MinecraftServer.class, UUID.class, String.class, long.class, String.class, String.class, String.class);
            Object res = extOff.invoke(bm, server, uuid, ownerName, amount, counterparty, concept, categoryName);
            return Boolean.TRUE.equals(res);
        } catch (Throwable t) {
            System.err.println("[PeraPayBridge] Error executing offline deposit: " + t.getMessage());
            return false;
        }
    }

    public static boolean deductBet(ServerPlayer player, int amount, String tournamentTitle, String betOn) {
        if (amount <= 0) return false;
        boolean ok = withdraw(player, amount, "Torneo " + tournamentTitle, "Apuesta por " + betOn, "TOURNAMENT_BET");
        if (ok && player != null) {
            player.displayClientMessage(Component.literal("§6[PeraPay] §fSe debitaron §e-$" + amount + " §fde tu PeraWallet para apostar por §b" + betOn), false);
        }
        return ok;
    }

    public static boolean depositPrize(ServerPlayer player, int payout, String tournamentTitle, double multiplier) {
        if (payout <= 0) return false;
        String concept = "Premio Apuesta " + tournamentTitle + " (x" + String.format(java.util.Locale.ROOT, "%.2f", multiplier) + ")";
        boolean ok = deposit(player, payout, "EVO Tournament", concept, "TOURNAMENT_PRIZE");
        if (ok && player != null) {
            player.displayClientMessage(Component.literal("§6[PeraPay] §a+$" + payout + " §aacreditados a tu PeraWallet por acertar en EVO."), false);
        }
        return ok;
    }

    public static boolean transferCash(ServerPlayer sender, ServerPlayer recipient, int amount, String note) {
        if (!isAvailable() || sender == null || recipient == null || amount <= 0) return false;
        try {
            Class<?> bmClass = Class.forName("com.sammwy.perapay.bank.BankManager");
            Object bm = bmClass.getMethod("get").invoke(null);

            Object senderAcc = bmClass.getMethod("getOrCreateAccount", ServerPlayer.class).invoke(bm, sender);
            Object recipAcc = bmClass.getMethod("getOrCreateAccount", ServerPlayer.class).invoke(bm, recipient);
            if (senderAcc == null || recipAcc == null) return false;

            Class<?> accClass = senderAcc.getClass();
            if (!Boolean.TRUE.equals(accClass.getMethod("canWithdraw", long.class).invoke(senderAcc, (long) amount))) {
                return false;
            }

            Class<?> catClass = Class.forName("com.sammwy.perapay.bank.Transaction$Category");
            Object transferCat = resolveCategory(catClass, "TRANSFER", "TRANSFER");

            accClass.getMethod("withdraw", long.class, String.class, String.class, catClass)
                    .invoke(senderAcc, (long) amount, "@" + recipient.getGameProfile().getName(), note, transferCat);
            accClass.getMethod("deposit", long.class, String.class, String.class, catClass)
                    .invoke(recipAcc, (long) amount, "@" + sender.getGameProfile().getName(), note, transferCat);

            Method syncMethod = bmClass.getMethod("syncToPlayer", ServerPlayer.class, accClass);
            syncMethod.invoke(bm, sender, senderAcc);
            syncMethod.invoke(bm, recipient, recipAcc);
            invokeMarkDirty(bmClass, bm, sender);
            return true;
        } catch (Throwable t) {
            System.err.println("[PeraPayBridge] Error executing transferCash: " + t.getMessage());
            return false;
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Object resolveCategory(Class<?> catClass, String name, String fallback) {
        try {
            return Enum.valueOf((Class<Enum>) catClass.asSubclass(Enum.class), name);
        } catch (Throwable ignored) {
            return Enum.valueOf((Class<Enum>) catClass.asSubclass(Enum.class), fallback);
        }
    }

    private static void invokeMarkDirty(Class<?> bmClass, Object bm, ServerPlayer player) {
        try {
            Method m = bmClass.getDeclaredMethod("markDirty", ServerPlayer.class);
            m.setAccessible(true);
            m.invoke(bm, player);
        } catch (Throwable ignored) {}
    }
}
