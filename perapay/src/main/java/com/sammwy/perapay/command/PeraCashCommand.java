package com.sammwy.perapay.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.sammwy.perapay.bank.BankAccount;
import com.sammwy.perapay.bank.BankManager;
import com.sammwy.perapay.bank.Transaction;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

public class PeraCashCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("peracash")
                .then(Commands.literal("send")
                        .then(Commands.argument("recipient", EntityArgument.player())
                                .then(Commands.argument("amount", IntegerArgumentType.integer(1))
                                        .executes(ctx -> sendCash(ctx.getSource(), EntityArgument.getPlayer(ctx, "recipient"), IntegerArgumentType.getInteger(ctx, "amount"), "Envío PeraCash"))
                                        .then(Commands.argument("concept", StringArgumentType.greedyString())
                                                .executes(ctx -> sendCash(ctx.getSource(), EntityArgument.getPlayer(ctx, "recipient"), IntegerArgumentType.getInteger(ctx, "amount"), StringArgumentType.getString(ctx, "concept")))
                                        )
                                )
                        )
                )
                .then(Commands.literal("balance")
                        .executes(ctx -> checkBalance(ctx.getSource()))
                )
                .then(Commands.literal("give")
                        .requires(src -> src.hasPermission(2))
                        .then(Commands.argument("target", EntityArgument.player())
                                .then(Commands.argument("amount", IntegerArgumentType.integer(1))
                                        .executes(ctx -> giveCash(ctx.getSource(), EntityArgument.getPlayer(ctx, "target"), IntegerArgumentType.getInteger(ctx, "amount")))
                                )
                        )
                )
                .then(Commands.literal("set")
                        .requires(src -> src.hasPermission(2))
                        .then(Commands.argument("target", EntityArgument.player())
                                .then(Commands.argument("amount", IntegerArgumentType.integer(0))
                                        .executes(ctx -> setCash(ctx.getSource(), EntityArgument.getPlayer(ctx, "target"), IntegerArgumentType.getInteger(ctx, "amount")))
                                )
                        )
                )
        );
    }

    private static int giveCash(CommandSourceStack source, ServerPlayer target, int amount) {
        BankManager bm = BankManager.get();
        bm.externalDeposit(target, amount, "Banco Central", "Abono administrativo", "ATM_DEPOSIT");
        long bal = bm.getBalance(target);
        source.sendSuccess(() -> Component.literal("§a[PeraPay] §fSe acreditaron §e+$" + amount + " §fa §b" + target.getGameProfile().getName() + " §7(Saldo: $" + bal + ")"), true);
        target.displayClientMessage(Component.literal("§a[PeraWallet] §fRecibiste §e+$" + amount + " §7(Saldo actual: $" + bal + ")"), false);
        return 1;
    }

    private static int setCash(CommandSourceStack source, ServerPlayer target, int amount) {
        BankManager bm = BankManager.get();
        BankAccount acc = bm.getOrCreateAccount(target);
        if (acc == null) return 0;
        acc.balance = amount;
        bm.syncToPlayer(target, acc);
        bm.markDirty(target);
        source.sendSuccess(() -> Component.literal("§a[PeraPay] §fSaldo de §b" + target.getGameProfile().getName() + " §festablecido en §e$" + amount), true);
        target.displayClientMessage(Component.literal("§e[PeraWallet] §fTu saldo fue actualizado a §e$" + amount), false);
        return 1;
    }

    private static int checkBalance(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("§cEste comando solo puede ser usado por jugadores."));
            return 0;
        }
        BankAccount acc = BankManager.get().getOrCreateAccount(player);
        player.displayClientMessage(Component.literal("§6💳 [PeraWallet] §fSaldo disponible en cuenta: §e" + acc.balance + " 🟩"), false);
        return 1;
    }

    private static int sendCash(CommandSourceStack source, ServerPlayer recipient, int amount, String concept) {
        if (!(source.getEntity() instanceof ServerPlayer sender)) {
            source.sendFailure(Component.literal("§cEste comando solo puede ser usado por jugadores."));
            return 0;
        }

        if (sender.getUUID().equals(recipient.getUUID())) {
            sender.displayClientMessage(Component.literal("§c❌ No puedes enviarte PeraCash a ti mismo."), false);
            return 0;
        }

        BankManager bm = BankManager.get();
        BankAccount senderAcc = bm.getOrCreateAccount(sender);

        if (!senderAcc.canWithdraw(amount)) {
            sender.displayClientMessage(Component.literal("§c❌ Saldo insuficiente en tu PeraWallet. Tienes §e" + senderAcc.balance + " 🟩§c, necesitas §e" + amount + " 🟩§c."), false);
            return 0;
        }

        // Process transfer
        BankAccount recipientAcc = bm.getOrCreateAccount(recipient);

        senderAcc.withdraw(amount, "@" + recipient.getGameProfile().getName(), concept, Transaction.Category.TRANSFER);
        recipientAcc.deposit(amount, "@" + sender.getGameProfile().getName(), concept, Transaction.Category.TRANSFER);

        bm.syncToPlayer(sender, senderAcc);
        bm.syncToPlayer(recipient, recipientAcc);
        bm.markDirty(sender);

        // Feedback to Sender
        sender.level().playSound(null, sender.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.get(), SoundSource.PLAYERS, 1.0f, 1.6f);
        sender.displayClientMessage(Component.literal("§a✔ [PeraCash] §fEnviaste §e" + amount + " 🟩 §fa §b@" + recipient.getGameProfile().getName() + " §7(" + concept + ")"), false);

        // Feedback to Recipient
        recipient.level().playSound(null, recipient.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 1.0f, 1.0f);
        recipient.displayClientMessage(Component.literal("§6💸 [PeraCash] §fRecibiste §a+" + amount + " 🟩 §fde §b@" + sender.getGameProfile().getName() + " §7(" + concept + ") §8[Directo a PeraWallet]"), false);

        return 1;
    }
}
