package com.sammwy.perapay.ticket;

import com.sammwy.perapay.bank.BankAccount;
import com.sammwy.perapay.bank.BankManager;
import com.sammwy.perapay.bank.Transaction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.*;

public class TicketManager {

    private static final TicketManager INSTANCE = new TicketManager();

    public static TicketManager get() {
        return INSTANCE;
    }

    public static class EventTemplate {
        public final String key;
        public final String title;
        public final String venue;
        public final int price;
        public final int color;

        public EventTemplate(String key, String title, String venue, int price, int color) {
            this.key = key;
            this.title = title;
            this.venue = venue;
            this.price = price;
            this.color = color;
        }
    }

    private final Map<String, EventTemplate> catalog = new LinkedHashMap<>();

    // Client-side cache
    private static final List<DigitalTicket> CLIENT_TICKETS = new ArrayList<>();

    public static List<DigitalTicket> getClientTickets() {
        return CLIENT_TICKETS;
    }

    public static void setClientTickets(List<DigitalTicket> list) {
        CLIENT_TICKETS.clear();
        if (list != null) CLIENT_TICKETS.addAll(list);
    }

    public TicketManager() {
        catalog.put("EVO-ARENA", new EventTemplate("EVO-ARENA", "Gran Final Torneo EVO", "Arena Arcade CineBloco", 15, 0xFFFFD60A));
        catalog.put("CINE-PREMIERE", new EventTemplate("CINE-PREMIERE", "Función Especial CineBloco", "Sala de Cine Principal", 8, 0xFF30D158));
        catalog.put("CASINO-VIP", new EventTemplate("CASINO-VIP", "Pase VIP High Roller", "Casino Royale", 50, 0xFF5856D6));
    }

    public List<EventTemplate> getCatalog() {
        return new ArrayList<>(catalog.values());
    }

    public synchronized boolean buyTicket(ServerPlayer player, String eventKey) {
        if (player == null || eventKey == null) return false;
        EventTemplate tmpl = catalog.get(eventKey);
        if (tmpl == null) return false;

        BankManager bm = BankManager.get();
        BankAccount acc = bm.getOrCreateAccount(player);
        if (acc == null) return false;

        if (!acc.canWithdraw(tmpl.price)) {
            player.displayClientMessage(Component.literal("§cSaldo insuficiente para comprar el boleto " + tmpl.title + " (" + tmpl.price + " 🟩)."), true);
            return false;
        }

        acc.withdraw(tmpl.price, "Taquilla de Boletos", "Compra boleto " + tmpl.title, Transaction.Category.EVENT_TICKET);

        String seat = "Fila " + (char) ('A' + (acc.tickets.size() % 6)) + "-" + (1 + (acc.tickets.size() % 12));
        DigitalTicket ticket = new DigitalTicket(null, tmpl.title, tmpl.venue, seat, tmpl.price, player.getUUID(), player.getGameProfile().getName(), tmpl.color);
        acc.tickets.add(0, ticket);

        bm.syncToPlayer(player, acc);
        bm.markDirty(player);
        player.displayClientMessage(Component.literal("§aCompraste tu pase para §b" + tmpl.title + "§a. §7Guardado en tu PeraWallet (Asiento: §e" + seat + "§7)."), false);
        return true;
    }

    public synchronized boolean validateTicket(ServerPlayer merchantValidator, String ticketId) {
        if (merchantValidator == null || ticketId == null || ticketId.isEmpty()) return false;
        BankManager bm = BankManager.get();

        for (BankAccount acc : bm.getAllAccounts()) {
            for (DigitalTicket t : acc.tickets) {
                if (ticketId.equalsIgnoreCase(t.ticketId)) {
                    if (!t.valid) {
                        merchantValidator.displayClientMessage(Component.literal("§c❌ [Boleto Inválido] Este boleto (#" + t.ticketId + ") ya fue utilizado anteriormente."), true);
                        return false;
                    }

                    t.valid = false;
                    merchantValidator.displayClientMessage(Component.literal("§a✔ [Acceso Permitido] §fBoleto válido: §b" + t.title + " §7(Asiento: " + t.seat + ") de @" + t.ownerName), false);

                    // Notify owner if online
                    ServerPlayer owner = merchantValidator.getServer().getPlayerList().getPlayer(t.ownerUUID);
                    if (owner != null) {
                        owner.displayClientMessage(Component.literal("§6🎟 [PeraWallet] §aBoleto verificado para ingreso a: §f" + t.title), false);
                        bm.syncToPlayer(owner, acc);
                    }
                    return true;
                }
            }
        }

        merchantValidator.displayClientMessage(Component.literal("§c❌ Boleto no encontrado en la base de datos PeraPay."), true);
        return false;
    }
}

