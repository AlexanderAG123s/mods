package com.sammwy.perapay.bank;

import com.sammwy.perapay.network.PeraPayNetworking;
import com.sammwy.perapay.network.SyncAccountPacket;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class BankManager {

    private static final BankManager INSTANCE = new BankManager();

    public static BankManager get() {
        return INSTANCE;
    }

    private final Map<UUID, BankAccount> accounts = new ConcurrentHashMap<>();
    private final Map<String, UUID> usernameToUUID = new ConcurrentHashMap<>();
    private final Map<String, UUID> cardToUUID = new ConcurrentHashMap<>();
    private final Map<String, com.sammwy.perapay.bank.business.BusinessAccount> businessAccounts = new ConcurrentHashMap<>();
    private volatile boolean loadedFromDisk = false;

    public synchronized void ensureLoaded(MinecraftServer server) {
        if (loadedFromDisk || server == null || server.overworld() == null) return;
        loadedFromDisk = true;
        BankSavedData.get(server.overworld());
    }

    public synchronized void ensureLoaded(ServerLevel level) {
        if (loadedFromDisk || level == null) return;
        ensureLoaded(level.getServer());
    }

    public synchronized void clearRuntimeCache() {
        loadedFromDisk = false;
        accounts.clear();
        usernameToUUID.clear();
        cardToUUID.clear();
        businessAccounts.clear();
    }

    // Client-side cache for current player's wallet
    private static BankAccount clientAccount = null;
    private static final List<com.sammwy.perapay.bank.business.BusinessAccount> clientBusinessAccounts = new ArrayList<>();

    public static BankAccount getClientAccount() {
        return clientAccount;
    }

    public static void setClientAccount(BankAccount acc) {
        clientAccount = acc;
    }

    public static List<com.sammwy.perapay.bank.business.BusinessAccount> getClientBusinessAccounts() {
        return clientBusinessAccounts;
    }

    public static void setClientBusinessAccounts(List<com.sammwy.perapay.bank.business.BusinessAccount> list) {
        clientBusinessAccounts.clear();
        if (list != null) clientBusinessAccounts.addAll(list);
    }

    public synchronized Collection<BankAccount> getAllAccounts() {
        return Collections.unmodifiableCollection(accounts.values());
    }

    public synchronized com.sammwy.perapay.bank.business.BusinessAccount getBusinessAccount(String id) {
        if (id == null) return null;
        return businessAccounts.get(id);
    }

    public synchronized List<com.sammwy.perapay.bank.business.BusinessAccount> getBusinessAccountsForPlayer(UUID uuid) {
        if (uuid == null) return Collections.emptyList();
        List<com.sammwy.perapay.bank.business.BusinessAccount> list = new ArrayList<>();
        for (com.sammwy.perapay.bank.business.BusinessAccount biz : businessAccounts.values()) {
            if (biz.isMember(uuid)) {
                list.add(biz);
            }
        }
        return list;
    }

    public synchronized boolean createBusinessAccount(ServerPlayer owner, String name) {
        if (owner == null || name == null || name.trim().isEmpty()) return false;
        String id = "BIZ-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT);
        com.sammwy.perapay.bank.business.BusinessAccount biz = new com.sammwy.perapay.bank.business.BusinessAccount(id, name.trim(), owner.getUUID(), owner.getGameProfile().getName());
        businessAccounts.put(id, biz);
        owner.displayClientMessage(Component.literal("§a✔ Cuenta de Negocio creada con éxito: §b" + biz.name + " §7(ID: §e" + biz.id + "§7)"), false);
        syncToPlayer(owner, getOrCreateAccount(owner));
        markDirty(owner);
        return true;
    }

    public synchronized boolean addBusinessMember(String bizId, ServerPlayer requester, String targetUsername, com.sammwy.perapay.bank.business.BusinessRole role) {
        if (bizId == null || requester == null || targetUsername == null) return false;
        com.sammwy.perapay.bank.business.BusinessAccount biz = businessAccounts.get(bizId);
        if (biz == null) return false;

        com.sammwy.perapay.bank.business.BusinessRole reqRole = biz.getRole(requester.getUUID());
        if (reqRole != com.sammwy.perapay.bank.business.BusinessRole.OWNER && reqRole != com.sammwy.perapay.bank.business.BusinessRole.ADMIN) {
            requester.displayClientMessage(Component.literal("§cNo tienes permisos para agregar miembros a " + biz.name), true);
            return false;
        }

        UUID targetUUID = usernameToUUID.get(targetUsername.toLowerCase(Locale.ROOT));
        if (targetUUID == null) {
            requester.displayClientMessage(Component.literal("§cEl usuario @" + targetUsername + " no tiene una cuenta PeraPay registrada."), true);
            return false;
        }

        biz.members.put(targetUUID, role);
        biz.memberNames.put(targetUUID, targetUsername);
        requester.displayClientMessage(Component.literal("§a✔ Agregaste a @" + targetUsername + " como " + role.label + " en " + biz.name), false);

        ServerPlayer targetPlayer = requester.serverLevel().getServer().getPlayerList().getPlayer(targetUUID);
        if (targetPlayer != null) {
            targetPlayer.displayClientMessage(Component.literal("§6🏢 [PeraPay] §aFuiste agregado a la cuenta de negocio §b" + biz.name + " §7como " + role.label), false);
            syncToPlayer(targetPlayer, getOrCreateAccount(targetPlayer));
        }

        markDirty(requester);
        return true;
    }

    public synchronized boolean businessDeposit(String bizId, ServerPlayer player, int amount) {
        if (bizId == null || player == null || amount <= 0) return false;
        com.sammwy.perapay.bank.business.BusinessAccount biz = businessAccounts.get(bizId);
        if (biz == null || !biz.isMember(player.getUUID())) return false;

        BankAccount personalAcc = getOrCreateAccount(player);
        if (!personalAcc.canWithdraw(amount)) {
            player.displayClientMessage(Component.literal("§cSaldo personal insuficiente para aportar al negocio."), true);
            return false;
        }

        personalAcc.withdraw(amount, biz.name, "Aporte a Cuenta Negocio", Transaction.Category.BUSINESS_EXPENSE);
        biz.deposit(amount, "@" + player.getGameProfile().getName(), "Aporte de capital");

        player.displayClientMessage(Component.literal("§a✔ Aportaste §e" + amount + " 🟩 §aa la cuenta §b" + biz.name), false);
        syncToPlayer(player, personalAcc);
        markDirty(player);
        return true;
    }

    public synchronized boolean businessWithdraw(String bizId, ServerPlayer player, int amount) {
        if (bizId == null || player == null || amount <= 0) return false;
        com.sammwy.perapay.bank.business.BusinessAccount biz = businessAccounts.get(bizId);
        if (biz == null) return false;

        if (!biz.canWithdraw(player.getUUID(), amount)) {
            player.displayClientMessage(Component.literal("§cFondos insuficientes o límite de rol excedido en " + biz.name), true);
            return false;
        }

        BankAccount personalAcc = getOrCreateAccount(player);
        biz.withdraw(player.getUUID(), amount, "@" + player.getGameProfile().getName(), "Retiro de utilidades");
        personalAcc.deposit(amount, biz.name, "Retiro de Negocio", Transaction.Category.BUSINESS_EXPENSE);

        player.displayClientMessage(Component.literal("§a✔ Retiraste §e" + amount + " 🟩 §ade §b" + biz.name + " §ahacia tu cuenta personal."), false);
        syncToPlayer(player, personalAcc);
        markDirty(player);
        return true;
    }

    public synchronized BankAccount getAccount(UUID uuid) {
        if (uuid == null) return null;
        return accounts.get(uuid);
    }

    public synchronized BankAccount getAccountByUsername(String username) {
        if (username == null) return null;
        UUID uuid = usernameToUUID.get(username.toLowerCase(Locale.ROOT));
        return (uuid != null) ? accounts.get(uuid) : null;
    }

    public synchronized BankAccount getAccountByCard(String cardNumber) {
        if (cardNumber == null) return null;
        UUID uuid = cardToUUID.get(cardNumber.replace(" ", "").trim());
        return (uuid != null) ? accounts.get(uuid) : null;
    }

    public synchronized BankAccount getOrCreateAccount(ServerPlayer player) {
        if (player == null) return null;
        ensureLoaded(player.serverLevel());
        UUID uuid = player.getUUID();
        String name = player.getGameProfile().getName();

        boolean[] createdNew = {false};
        BankAccount acc = accounts.computeIfAbsent(uuid, k -> {
            createdNew[0] = true;
            BankAccount created = new BankAccount(uuid, name);
            // Welcome gift
            created.addTransaction(new Transaction(null, System.currentTimeMillis(), 50, "Banco PeraPay", "Bono de bienvenida", Transaction.Category.ATM_DEPOSIT));
            return created;
        });

        acc.ownerName = name;
        usernameToUUID.put(name.toLowerCase(Locale.ROOT), uuid);
        if (acc.cardNumber != null) {
            cardToUUID.put(acc.cardNumber.replace(" ", "").trim(), uuid);
        }
        if (createdNew[0]) {
            markDirty(player);
        }
        return acc;
    }

    public synchronized long getBalance(ServerPlayer player) {
        BankAccount acc = getOrCreateAccount(player);
        return acc != null ? acc.balance : 0L;
    }

    public synchronized boolean externalWithdraw(ServerPlayer player, long amount, String counterparty, String concept, String categoryName) {
        if (player == null || amount <= 0L) return false;
        BankAccount acc = getOrCreateAccount(player);
        if (acc == null || !acc.canWithdraw(amount)) return false;

        Transaction.Category cat = parseCategory(categoryName, Transaction.Category.MERCHANT_PURCHASE);
        acc.withdraw(amount,
                (counterparty != null && !counterparty.isEmpty()) ? counterparty : "PeraOS",
                (concept != null && !concept.isEmpty()) ? concept : "Pago de servicio",
                cat);
        syncToPlayer(player, acc);
        markDirty(player);
        return true;
    }

    public synchronized boolean externalDeposit(ServerPlayer player, long amount, String counterparty, String concept, String categoryName) {
        if (player == null || amount <= 0L) return false;
        BankAccount acc = getOrCreateAccount(player);
        if (acc == null) return false;

        Transaction.Category cat = parseCategory(categoryName, Transaction.Category.TRANSFER);
        acc.deposit(amount,
                (counterparty != null && !counterparty.isEmpty()) ? counterparty : "PeraOS",
                (concept != null && !concept.isEmpty()) ? concept : "Ingreso recibido",
                cat);
        syncToPlayer(player, acc);
        markDirty(player);
        return true;
    }

    public synchronized boolean externalDepositOffline(MinecraftServer server, UUID uuid, String ownerName, long amount, String counterparty, String concept, String categoryName) {
        if (server == null || uuid == null || amount <= 0L) return false;
        ensureLoaded(server);

        BankAccount acc = accounts.computeIfAbsent(uuid, k -> {
            BankAccount created = new BankAccount(uuid, ownerName != null ? ownerName : "Usuario");
            created.addTransaction(new Transaction(null, System.currentTimeMillis(), 50, "Banco PeraPay", "Bono de bienvenida", Transaction.Category.ATM_DEPOSIT));
            return created;
        });
        if (ownerName != null && !ownerName.isEmpty()) {
            acc.ownerName = ownerName;
            usernameToUUID.put(ownerName.toLowerCase(Locale.ROOT), uuid);
        }

        Transaction.Category cat = parseCategory(categoryName, Transaction.Category.TRANSFER);
        acc.deposit(amount,
                (counterparty != null && !counterparty.isEmpty()) ? counterparty : "PeraOS",
                (concept != null && !concept.isEmpty()) ? concept : "Ingreso recibido",
                cat);
        markDirty(server);

        ServerPlayer online = server.getPlayerList().getPlayer(uuid);
        if (online != null) {
            syncToPlayer(online, acc);
        }
        return true;
    }

    private Transaction.Category parseCategory(String name, Transaction.Category fallback) {
        if (name == null || name.isEmpty()) return fallback;
        try {
            return Transaction.Category.valueOf(name.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }

    public synchronized boolean transfer(ServerPlayer sender, String recipientName, int amount, String note) {
        if (sender == null || recipientName == null || amount <= 0) return false;
        BankAccount senderAcc = getOrCreateAccount(sender);
        if (senderAcc == null) return false;

        String senderName = sender.getGameProfile().getName();
        if (senderName.equalsIgnoreCase(recipientName)) {
            sender.displayClientMessage(Component.literal("§cNo puedes transferirte a ti mismo."), true);
            return false;
        }

        if (!senderAcc.canWithdraw(amount)) {
            sender.displayClientMessage(Component.literal("§cSaldo insuficiente en tu cuenta PeraPay."), true);
            return false;
        }

        BankAccount targetAcc = getAccountByUsername(recipientName);
        if (targetAcc == null) {
            sender.displayClientMessage(Component.literal("§cEl usuario @" + recipientName + " no tiene una cuenta PeraPay registrada."), true);
            return false;
        }

        String concept = (note != null && !note.isEmpty()) ? note : "Transferencia PeraPay";
        senderAcc.withdraw(amount, "@" + recipientName, concept, Transaction.Category.TRANSFER);
        targetAcc.deposit(amount, "@" + senderName, concept, Transaction.Category.TRANSFER);

        sender.displayClientMessage(Component.literal("§a✔ Transferiste §e" + amount + " créditos §aa @" + recipientName), false);
        syncToPlayer(sender, senderAcc);

        // Notify recipient if online
        ServerPlayer targetPlayer = sender.serverLevel().getServer().getPlayerList().getPlayerByName(recipientName);
        if (targetPlayer != null) {
            targetPlayer.displayClientMessage(Component.literal("§6💸 [PeraPay] §aRecibiste §e+" + amount + " créditos §7de @" + senderName + " §8(\"" + concept + "\")"), false);
            syncToPlayer(targetPlayer, targetAcc);
        }

        markDirty(sender);
        return true;
    }

    public synchronized boolean depositEmeralds(ServerPlayer player, int amount) {
        if (player == null || amount <= 0) return false;
        BankAccount acc = getOrCreateAccount(player);
        if (acc == null) return false;

        // Count emeralds in player inventory
        int count = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(Items.EMERALD)) count += stack.getCount();
        }

        if (count < amount && !player.isCreative()) {
            player.displayClientMessage(Component.literal("§cNo tienes suficientes esmeraldas en mano."), true);
            return false;
        }

        if (!player.isCreative()) {
            int toDeduct = amount;
            for (int i = 0; i < player.getInventory().items.size(); i++) {
                ItemStack stack = player.getInventory().items.get(i);
                if (stack.is(Items.EMERALD)) {
                    int take = Math.min(stack.getCount(), toDeduct);
                    stack.shrink(take);
                    toDeduct -= take;
                    if (toDeduct <= 0) break;
                }
            }
        }

        acc.deposit(amount, "Cajero ATM", "Depósito físico de esmeraldas", Transaction.Category.ATM_DEPOSIT);
        player.displayClientMessage(Component.literal("§a✔ Depositaste §e" + amount + " Esmeraldas §aen tu cuenta PeraPay. Saldo: §e" + acc.balance), false);
        syncToPlayer(player, acc);
        markDirty(player);
        return true;
    }

    public synchronized boolean withdrawEmeralds(ServerPlayer player, int amount) {
        if (player == null || amount <= 0) return false;
        BankAccount acc = getOrCreateAccount(player);
        if (acc == null) return false;

        if (!acc.canWithdraw(amount)) {
            player.displayClientMessage(Component.literal("§cSaldo insuficiente para retirar en el cajero."), true);
            return false;
        }

        acc.withdraw(amount, "Cajero ATM", "Retiro de efectivo en esmeraldas", Transaction.Category.ATM_WITHDRAW);
        player.getInventory().add(new ItemStack(Items.EMERALD, amount));
        player.displayClientMessage(Component.literal("§a✔ Retiraste §e" + amount + " Esmeraldas §afísicas. Saldo restante: §e" + acc.balance), false);
        syncToPlayer(player, acc);
        markDirty(player);
        return true;
    }

    public synchronized boolean executePosCharge(ServerPlayer merchant, ServerPlayer customer, int amount, String note) {
        if (merchant == null || customer == null || amount <= 0) return false;
        BankAccount merchantAcc = getOrCreateAccount(merchant);
        BankAccount customerAcc = getOrCreateAccount(customer);
        if (merchantAcc == null || customerAcc == null) return false;

        if (!customerAcc.canWithdraw(amount)) {
            merchant.displayClientMessage(Component.literal("§c❌ El cliente @" + customer.getGameProfile().getName() + " no tiene saldo suficiente (" + amount + " 🟩)."), true);
            customer.displayClientMessage(Component.literal("§c❌ Pago contactless rechazado: Saldo insuficiente para pagar a @" + merchant.getGameProfile().getName()), true);
            return false;
        }

        String concept = (note != null && !note.isEmpty()) ? note : "Compra Contactless POS";
        customerAcc.withdraw(amount, "@" + merchant.getGameProfile().getName(), concept, Transaction.Category.MERCHANT_PURCHASE);
        merchantAcc.deposit(amount, "@" + customer.getGameProfile().getName(), concept, Transaction.Category.MERCHANT_PURCHASE);

        syncToPlayer(merchant, merchantAcc);
        syncToPlayer(customer, customerAcc);

        // Sound effect feedback
        merchant.playNotifySound(net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP, net.minecraft.sounds.SoundSource.PLAYERS, 1.0f, 1.8f);
        customer.playNotifySound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_CHIME.get(), net.minecraft.sounds.SoundSource.PLAYERS, 1.0f, 1.5f);

        merchant.displayClientMessage(Component.literal("§a✔ Cobro Contactless exitoso: §e+" + amount + " créditos §7de @" + customer.getGameProfile().getName()), false);
        customer.displayClientMessage(Component.literal("§6📟 [Pago Contactless] §fPagaste §e" + amount + " créditos §fa @" + merchant.getGameProfile().getName()), false);

        markDirty(merchant);
        return true;
    }

    public synchronized void syncToPlayer(ServerPlayer player, BankAccount acc) {
        if (player == null || acc == null) return;
        List<com.sammwy.perapay.bank.business.BusinessAccount> biz = getBusinessAccountsForPlayer(player.getUUID());
        List<com.sammwy.perapay.stock.StockCommodity> stocks = com.sammwy.perapay.stock.StockMarketManager.get().getAll();
        com.sammwy.perapay.loan.Loan loan = com.sammwy.perapay.loan.LoanManager.get().getLoan(player.getUUID());
        PeraPayNetworking.sendToPlayer(new SyncAccountPacket(acc, biz, stocks, loan), player);
    }

    public void markDirty(ServerPlayer player) {
        if (player != null && player.serverLevel() != null) {
            markDirty(player.serverLevel().getServer());
        }
    }

    public void markDirty(MinecraftServer server) {
        if (server != null && server.overworld() != null) {
            ensureLoaded(server);
            BankSavedData.get(server.overworld()).setDirty();
        }
    }

    public synchronized CompoundTag saveToTag(CompoundTag tag) {
        ListTag list = new ListTag();
        for (BankAccount acc : accounts.values()) {
            list.add(acc.toTag());
        }
        tag.put("Accounts", list);

        // Save Business Accounts
        ListTag bizList = new ListTag();
        for (com.sammwy.perapay.bank.business.BusinessAccount biz : businessAccounts.values()) {
            bizList.add(biz.toTag());
        }
        tag.put("BusinessAccounts", bizList);

        // Save Stock Market
        tag.put("StockMarket", com.sammwy.perapay.stock.StockMarketManager.get().save(new CompoundTag()));

        // Save Loans
        tag.put("Loans", com.sammwy.perapay.loan.LoanManager.get().save(new CompoundTag()));

        return tag;
    }

    public synchronized void loadFromTag(CompoundTag tag) {
        accounts.clear();
        usernameToUUID.clear();
        cardToUUID.clear();

        if (tag.contains("Accounts", Tag.TAG_LIST)) {
            ListTag list = tag.getList("Accounts", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                BankAccount acc = BankAccount.fromTag(list.getCompound(i));
                accounts.put(acc.ownerUUID, acc);
                if (acc.ownerName != null) {
                    usernameToUUID.put(acc.ownerName.toLowerCase(Locale.ROOT), acc.ownerUUID);
                }
                if (acc.cardNumber != null) {
                    cardToUUID.put(acc.cardNumber.replace(" ", "").trim(), acc.ownerUUID);
                }
            }
        }

        // Load Business Accounts
        businessAccounts.clear();
        if (tag.contains("BusinessAccounts", Tag.TAG_LIST)) {
            ListTag bizList = tag.getList("BusinessAccounts", Tag.TAG_COMPOUND);
            for (int i = 0; i < bizList.size(); i++) {
                com.sammwy.perapay.bank.business.BusinessAccount biz = com.sammwy.perapay.bank.business.BusinessAccount.fromTag(bizList.getCompound(i));
                if (biz.id != null) {
                    businessAccounts.put(biz.id, biz);
                }
            }
        }

        // Load Stock Market
        if (tag.contains("StockMarket", Tag.TAG_COMPOUND)) {
            com.sammwy.perapay.stock.StockMarketManager.get().load(tag.getCompound("StockMarket"));
        }

        // Load Loans
        if (tag.contains("Loans", Tag.TAG_COMPOUND)) {
            com.sammwy.perapay.loan.LoanManager.get().load(tag.getCompound("Loans"));
        }
    }
}

