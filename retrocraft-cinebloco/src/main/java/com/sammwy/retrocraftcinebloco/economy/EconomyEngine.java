package com.sammwy.retrocraftcinebloco.economy;

import com.sammwy.retrocraftcinebloco.tournament.PeraPayTournamentBridge;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.lang.reflect.Method;
import java.util.Locale;
import java.util.UUID;

/**
 * EconomyEngine: Unified economy abstraction for all PeraOS applications.
 * Prioritizes PeraWallet (PeraPay) as the single persistent bank account across
 * PeraWallet, PeraShop, PeraTrade, HashNet, PeraChat, and EVO Tournaments.
 * Falls back cleanly to Vault (hybrid servers) or physical Emeralds if PeraPay is absent.
 */
public final class EconomyEngine {

    private static Boolean vaultAvailable = null;
    private static Object vaultEconomyInstance = null;
    private static Method vaultGetBalanceMethod = null;
    private static Method vaultWithdrawMethod = null;
    private static Method vaultDepositMethod = null;
    private static Method vaultFormatMethod = null;

    private EconomyEngine() {}

    public static boolean isVaultAvailable() {
        if (vaultAvailable != null) {
            return vaultAvailable;
        }

        try {
            Class<?> bukkitClass = Class.forName("org.bukkit.Bukkit");
            Method getServicesManagerMethod = bukkitClass.getMethod("getServicesManager");
            Object servicesManager = getServicesManagerMethod.invoke(null);

            if (servicesManager != null) {
                Class<?> economyClass = Class.forName("net.milkbowl.vault.economy.Economy");
                Method getRegistrationMethod = servicesManager.getClass().getMethod("getRegistration", Class.class);
                Object registration = getRegistrationMethod.invoke(servicesManager, economyClass);

                if (registration != null) {
                    Method getProviderMethod = registration.getClass().getMethod("getProvider");
                    vaultEconomyInstance = getProviderMethod.invoke(registration);

                    if (vaultEconomyInstance != null) {
                        Class<?> providerClass = vaultEconomyInstance.getClass();
                        Class<?> offlinePlayerClass = Class.forName("org.bukkit.OfflinePlayer");

                        vaultGetBalanceMethod = providerClass.getMethod("getBalance", offlinePlayerClass);
                        vaultWithdrawMethod = providerClass.getMethod("withdrawPlayer", offlinePlayerClass, double.class);
                        vaultDepositMethod = providerClass.getMethod("depositPlayer", offlinePlayerClass, double.class);
                        try {
                            vaultFormatMethod = providerClass.getMethod("format", double.class);
                        } catch (Throwable ignored) {}

                        vaultAvailable = true;
                        System.out.println("[EconomyEngine] Successfully hooked into Vault Economy Provider: " + providerClass.getName());
                        return true;
                    }
                }
            }
        } catch (Throwable ignored) {
            // Standard Forge server
        }

        vaultAvailable = false;
        return false;
    }

    public static boolean isPeraPayAvailable() {
        return PeraPayTournamentBridge.isPeraPayAvailable();
    }

    /**
     * Retrieves player's unified balance (PeraWallet first, then Vault, then physical Emeralds).
     */
    public static double getBalance(ServerPlayer player) {
        if (player == null) return 0.0;

        if (isPeraPayAvailable()) {
            return PeraPayTournamentBridge.getBalance(player);
        }

        if (isVaultAvailable() && vaultEconomyInstance != null && vaultGetBalanceMethod != null) {
            try {
                Object offlinePlayer = getBukkitOfflinePlayer(player.getUUID());
                if (offlinePlayer != null) {
                    Object res = vaultGetBalanceMethod.invoke(vaultEconomyInstance, offlinePlayer);
                    if (res instanceof Number n) {
                        return n.doubleValue();
                    }
                }
            } catch (Throwable t) {
                System.err.println("[EconomyEngine] Error querying Vault balance: " + t.getMessage());
            }
        }

        int emeralds = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(Items.EMERALD)) {
                emeralds += stack.getCount();
            } else if (stack.is(Items.EMERALD_BLOCK)) {
                emeralds += stack.getCount() * 9;
            }
        }
        return emeralds;
    }

    /**
     * Withdraws money from the player's unified PeraWallet (persisted immediately to disk).
     */
    public static boolean withdraw(ServerPlayer player, double amount, String reason) {
        if (player == null || amount <= 0) return false;

        if (isPeraPayAvailable()) {
            long debit = Math.max(1L, Math.round(amount));
            String counterparty = detectCounterparty(reason);
            String category = detectWithdrawCategory(reason);
            return PeraPayTournamentBridge.withdraw(player, debit, counterparty, reason != null ? reason : "Pago", category);
        }

        if (isVaultAvailable() && vaultEconomyInstance != null && vaultWithdrawMethod != null) {
            try {
                Object offlinePlayer = getBukkitOfflinePlayer(player.getUUID());
                if (offlinePlayer != null) {
                    Object response = vaultWithdrawMethod.invoke(vaultEconomyInstance, offlinePlayer, amount);
                    if (response != null) {
                        Method isSuccessMethod = response.getClass().getMethod("transactionSuccess");
                        boolean success = (boolean) isSuccessMethod.invoke(response);
                        if (success) {
                            player.displayClientMessage(Component.literal("§6[Banco] §fPagaste §c-" + format(amount) + " §7(" + reason + ")"), false);
                            return true;
                        }
                    }
                }
            } catch (Throwable t) {
                System.err.println("[EconomyEngine] Error executing Vault withdraw: " + t.getMessage());
            }
        }

        // Fallback: Physical emeralds
        int needed = (int) Math.ceil(amount);
        int available = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.is(Items.EMERALD)) available += s.getCount();
        }

        if (available >= needed) {
            int toRemove = needed;
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                ItemStack s = player.getInventory().getItem(i);
                if (s.is(Items.EMERALD)) {
                    int take = Math.min(toRemove, s.getCount());
                    s.shrink(take);
                    toRemove -= take;
                    if (toRemove <= 0) break;
                }
            }
            player.displayClientMessage(Component.literal("§6[Banco] §fPagaste §c-" + needed + " esmeraldas §7(" + reason + ")"), false);
            return true;
        }

        return false;
    }

    /**
     * Deposits money into the player's unified PeraWallet (persisted immediately to disk).
     */
    public static boolean deposit(ServerPlayer player, double amount, String reason) {
        if (player == null || amount <= 0) return false;

        if (isPeraPayAvailable()) {
            long credit = Math.max(1L, Math.round(amount));
            String counterparty = detectCounterparty(reason);
            String category = detectDepositCategory(reason);
            return PeraPayTournamentBridge.deposit(player, credit, counterparty, reason != null ? reason : "Ingreso", category);
        }

        if (isVaultAvailable() && vaultEconomyInstance != null && vaultDepositMethod != null) {
            try {
                Object offlinePlayer = getBukkitOfflinePlayer(player.getUUID());
                if (offlinePlayer != null) {
                    Object response = vaultDepositMethod.invoke(vaultEconomyInstance, offlinePlayer, amount);
                    if (response != null) {
                        Method isSuccessMethod = response.getClass().getMethod("transactionSuccess");
                        boolean success = (boolean) isSuccessMethod.invoke(response);
                        if (success) {
                            player.displayClientMessage(Component.literal("§6[Banco] §a+" + format(amount) + " §frecibidos §7(" + reason + ")"), false);
                            return true;
                        }
                    }
                }
            } catch (Throwable t) {
                System.err.println("[EconomyEngine] Error executing Vault deposit: " + t.getMessage());
            }
        }

        // Fallback: Physical emeralds
        int toGive = (int) Math.floor(amount);
        if (toGive > 0) {
            ItemStack emStack = new ItemStack(Items.EMERALD, toGive);
            if (!player.getInventory().add(emStack)) {
                player.drop(emStack, false);
            }
            player.displayClientMessage(Component.literal("§6[Banco] §a+" + toGive + " esmeraldas §frecibidas §7(" + reason + ")"), false);
            return true;
        }

        return false;
    }

    /**
     * Deposits money to a player even if they are currently offline (for P2P sales, etc.).
     */
    public static boolean depositOffline(MinecraftServer server, UUID uuid, String ownerName, double amount, String reason) {
        if (server == null || uuid == null || amount <= 0) return false;
        ServerPlayer online = server.getPlayerList().getPlayer(uuid);
        if (online != null) {
            return deposit(online, amount, reason);
        }
        if (isPeraPayAvailable()) {
            long credit = Math.max(1L, Math.round(amount));
            String counterparty = detectCounterparty(reason);
            String category = detectDepositCategory(reason);
            return PeraPayTournamentBridge.depositOffline(server, uuid, ownerName, credit, counterparty,
                    reason != null ? reason : "Ingreso P2P", category);
        }
        return false;
    }

    private static String detectCounterparty(String reason) {
        if (reason == null) return "PeraOS";
        String low = reason.toLowerCase(Locale.ROOT);
        if (low.contains("perashop") || low.contains("p2p") || low.contains("mayorista")) return "PeraShop";
        if (low.contains("hashnet") || low.contains("i+d") || low.contains("rack") || low.contains("validador")) return "HashNet";
        if (low.contains("inversion") || low.contains("futuros") || low.contains("venta ")) return "PeraTrade";
        return "PeraOS";
    }

    private static String detectWithdrawCategory(String reason) {
        if (reason == null) return "MERCHANT_PURCHASE";
        String low = reason.toLowerCase(Locale.ROOT);
        if (low.contains("inversion") || low.contains("futuros")) return "STOCK_INVESTMENT";
        if (low.contains("i+d") || low.contains("rack")) return "BUSINESS_EXPENSE";
        return "MERCHANT_PURCHASE";
    }

    private static String detectDepositCategory(String reason) {
        if (reason == null) return "TRANSFER";
        String low = reason.toLowerCase(Locale.ROOT);
        if (low.contains("dividendos") || low.contains("validador")) return "STOCK_DIVIDEND";
        if (low.contains("futuros") || low.contains("liquidacion") || low.contains("venta ")) return "STOCK_INVESTMENT";
        return "MERCHANT_PURCHASE";
    }

    public static String format(double amount) {
        if (isPeraPayAvailable()) {
            return String.format(Locale.ROOT, "$%.0f", amount);
        }
        if (isVaultAvailable() && vaultFormatMethod != null && vaultEconomyInstance != null) {
            try {
                return (String) vaultFormatMethod.invoke(vaultEconomyInstance, amount);
            } catch (Throwable ignored) {}
        }
        return String.format(Locale.ROOT, "$%.1f", amount);
    }

    private static Object getBukkitOfflinePlayer(UUID uuid) {
        try {
            Class<?> bukkitClass = Class.forName("org.bukkit.Bukkit");
            Method getOfflinePlayerMethod = bukkitClass.getMethod("getOfflinePlayer", UUID.class);
            return getOfflinePlayerMethod.invoke(null, uuid);
        } catch (Throwable ignored) {
            return null;
        }
    }
}
