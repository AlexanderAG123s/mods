package com.sammwy.perapay.loan;

import com.sammwy.perapay.bank.BankAccount;
import com.sammwy.perapay.bank.BankManager;
import com.sammwy.perapay.bank.CardTier;
import com.sammwy.perapay.bank.Transaction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class LoanManager {

    private static final LoanManager INSTANCE = new LoanManager();

    public static LoanManager get() {
        return INSTANCE;
    }

    private final Map<UUID, Loan> activeLoans = new ConcurrentHashMap<>();

    // Client-side active loan
    private static Loan clientLoan = null;

    public static Loan getClientLoan() {
        return clientLoan;
    }

    public static void setClientLoan(Loan loan) {
        clientLoan = loan;
    }

    public Loan getLoan(UUID uuid) {
        if (uuid == null) return null;
        Loan l = activeLoans.get(uuid);
        return (l != null && l.active) ? l : null;
    }

    public int getMaxLoanForTier(CardTier tier) {
        return switch (tier) {
            case STANDARD -> 100;
            case SILVER -> 300;
            case GOLD -> 1000;
            case TITANIUM_BLACK -> 5000;
        };
    }

    public float getInterestRateForTier(CardTier tier) {
        return switch (tier) {
            case STANDARD -> 0.12f;
            case SILVER -> 0.10f;
            case GOLD -> 0.07f;
            case TITANIUM_BLACK -> 0.04f;
        };
    }

    public int getInstallmentCountForTier(CardTier tier) {
        return switch (tier) {
            case STANDARD -> 10;
            case SILVER -> 15;
            case GOLD -> 20;
            case TITANIUM_BLACK -> 30;
        };
    }

    public synchronized boolean requestLoan(ServerPlayer player, int amount) {
        if (player == null || amount <= 0) return false;
        UUID uuid = player.getUUID();
        Loan existing = getLoan(uuid);
        if (existing != null) {
            player.displayClientMessage(Component.literal("§cYa posees un préstamo activo pendiente de pago (#" + existing.id + ", Restante: " + existing.remaining + " 🟩)."), true);
            return false;
        }

        BankManager bm = BankManager.get();
        BankAccount acc = bm.getOrCreateAccount(player);
        if (acc == null) return false;

        int max = getMaxLoanForTier(acc.tier);
        if (amount > max) {
            player.displayClientMessage(Component.literal("§cTu nivel de tarjeta " + acc.tier.name() + " solo permite préstamos de hasta " + max + " 🟩."), true);
            return false;
        }

        float rate = getInterestRateForTier(acc.tier);
        int installments = getInstallmentCountForTier(acc.tier);
        Loan loan = new Loan(null, uuid, player.getGameProfile().getName(), amount, rate, installments);
        activeLoans.put(uuid, loan);

        // Disburse principal directly into player's bank balance
        acc.deposit(amount, "Banco PeraPay", "Desembolso Préstamo #" + loan.id, Transaction.Category.LOAN_DISBURSEMENT);
        bm.syncToPlayer(player, acc);
        bm.markDirty(player);

        player.displayClientMessage(Component.literal("§a✔ ¡Préstamo aprobado! Recibiste §e+" + amount + " 🟩 §aen tu cuenta PeraPay."), false);
        player.displayClientMessage(Component.literal("§7Total a pagar con intereses: §e" + loan.totalDue + " 🟩 §8(" + installments + " cuotas diarias de " + loan.dailyInstallment + " 🟩)"), false);
        return true;
    }

    public synchronized boolean repayLoan(ServerPlayer player, int amount) {
        if (player == null || amount <= 0) return false;
        UUID uuid = player.getUUID();
        Loan loan = getLoan(uuid);
        if (loan == null) {
            player.displayClientMessage(Component.literal("§cNo tienes ningún préstamo bancario activo que liquidar."), true);
            return false;
        }

        BankManager bm = BankManager.get();
        BankAccount acc = bm.getOrCreateAccount(player);
        if (acc == null) return false;

        int toPay = Math.min(amount, loan.remaining);
        if (!acc.canWithdraw(toPay)) {
            player.displayClientMessage(Component.literal("§cSaldo insuficiente para abonar al préstamo (" + toPay + " 🟩)."), true);
            return false;
        }

        acc.withdraw(toPay, "Banco PeraPay", "Abono Préstamo #" + loan.id, Transaction.Category.LOAN_REPAYMENT);
        loan.remaining -= toPay;

        if (loan.remaining <= 0) {
            loan.active = false;
            player.displayClientMessage(Component.literal("§6🎉 [Banco PeraPay] §a¡Felicidades! Has liquidado la totalidad de tu préstamo bancario."), false);
        } else {
            player.displayClientMessage(Component.literal("§a✔ Abonaste §e" + toPay + " 🟩 §aal préstamo. Deuda restante: §e" + loan.remaining + " 🟩"), false);
        }

        bm.syncToPlayer(player, acc);
        bm.markDirty(player);
        return true;
    }

    public synchronized void tickDailyRepayments(MinecraftServer server) {
        if (server == null || server.overworld() == null) return;
        long currentDay = server.overworld().getDayTime() / 24000L;

        BankManager bm = BankManager.get();
        for (Loan loan : activeLoans.values()) {
            if (!loan.active) continue;
            if (loan.lastPaymentDay >= currentDay) continue;

            ServerPlayer player = server.getPlayerList().getPlayer(loan.borrowerUUID);
            if (player != null) {
                BankAccount acc = bm.getOrCreateAccount(player);
                if (acc != null) {
                    int installment = Math.min(loan.dailyInstallment, loan.remaining);
                    if (acc.canWithdraw(installment)) {
                        acc.withdraw(installment, "Banco PeraPay", "Cuota Diaria Préstamo #" + loan.id, Transaction.Category.LOAN_REPAYMENT);
                        loan.remaining -= installment;
                        loan.lastPaymentDay = currentDay;
                        bm.syncToPlayer(player, acc);
                        bm.markDirty(player);

                        if (loan.remaining <= 0) {
                            loan.active = false;
                            player.displayClientMessage(Component.literal("§6🎉 [Banco PeraPay] §a¡Has liquidado tu préstamo bancario con éxito!"), false);
                        } else {
                            player.displayClientMessage(Component.literal("§6🏦 [PeraPay] §7Débito automático de cuota de préstamo: §e-" + installment + " 🟩 §8(Restante: " + loan.remaining + " 🟩)"), false);
                        }
                    } else {
                        player.displayClientMessage(Component.literal("§c⚠️ [Aviso PeraPay] Saldo insuficiente para pagar cuota de préstamo (" + installment + " 🟩)."), true);
                    }
                }
            }
        }
    }

    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Loan l : activeLoans.values()) {
            if (l.active) {
                list.add(l.toTag());
            }
        }
        tag.put("ActiveLoans", list);
        return tag;
    }

    public void load(CompoundTag tag) {
        activeLoans.clear();
        if (tag.contains("ActiveLoans", Tag.TAG_LIST)) {
            ListTag list = tag.getList("ActiveLoans", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                Loan l = Loan.fromTag(list.getCompound(i));
                if (l.borrowerUUID != null && l.active) {
                    activeLoans.put(l.borrowerUUID, l);
                }
            }
        }
    }
}

