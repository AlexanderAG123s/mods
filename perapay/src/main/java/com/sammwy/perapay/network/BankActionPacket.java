package com.sammwy.perapay.network;

import com.sammwy.perapay.bank.BankAccount;
import com.sammwy.perapay.bank.BankManager;
import com.sammwy.perapay.bank.business.BusinessRole;
import com.sammwy.perapay.loan.LoanManager;
import com.sammwy.perapay.stock.StockMarketManager;
import com.sammwy.perapay.ticket.TicketManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.List;
import java.util.function.Supplier;

public class BankActionPacket {

    public enum Action {
        REQUEST_SYNC,
        TRANSFER,
        ATM_DEPOSIT,
        ATM_WITHDRAW,
        CHANGE_PIN,
        POS_CHARGE,
        BUSINESS_CREATE,
        BUSINESS_INVITE,
        BUSINESS_DEPOSIT,
        BUSINESS_WITHDRAW,
        STOCK_BUY,
        STOCK_SELL,
        LOAN_REQUEST,
        LOAN_REPAY,
        TICKET_BUY,
        TICKET_VALIDATE
    }

    private final Action action;
    private final String target;
    private final int amount;
    private final String extra;

    public BankActionPacket(Action action, String target, int amount, String extra) {
        this.action = action;
        this.target = target != null ? target : "";
        this.amount = amount;
        this.extra = extra != null ? extra : "";
    }

    public static BankActionPacket requestSync() {
        return new BankActionPacket(Action.REQUEST_SYNC, "", 0, "");
    }

    public static BankActionPacket transfer(String recipient, int amount, String note) {
        return new BankActionPacket(Action.TRANSFER, recipient, amount, note);
    }

    public static BankActionPacket deposit(int amount) {
        return new BankActionPacket(Action.ATM_DEPOSIT, "", amount, "");
    }

    public static BankActionPacket withdraw(int amount) {
        return new BankActionPacket(Action.ATM_WITHDRAW, "", amount, "");
    }

    public static BankActionPacket changePin(String newPin) {
        return new BankActionPacket(Action.CHANGE_PIN, "", 0, newPin);
    }

    public static BankActionPacket posCharge(String targetCustomer, int amount, String note) {
        return new BankActionPacket(Action.POS_CHARGE, targetCustomer, amount, note);
    }

    public static BankActionPacket createBusiness(String name) {
        return new BankActionPacket(Action.BUSINESS_CREATE, "", 0, name);
    }

    public static BankActionPacket inviteBusiness(String bizId, String username, BusinessRole role) {
        return new BankActionPacket(Action.BUSINESS_INVITE, bizId, role.ordinal(), username);
    }

    public static BankActionPacket depositBusiness(String bizId, int amount) {
        return new BankActionPacket(Action.BUSINESS_DEPOSIT, bizId, amount, "");
    }

    public static BankActionPacket withdrawBusiness(String bizId, int amount) {
        return new BankActionPacket(Action.BUSINESS_WITHDRAW, bizId, amount, "");
    }

    public static BankActionPacket buyStock(String symbol, int shares) {
        return new BankActionPacket(Action.STOCK_BUY, symbol, shares, "");
    }

    public static BankActionPacket sellStock(String symbol, int shares) {
        return new BankActionPacket(Action.STOCK_SELL, symbol, shares, "");
    }

    public static BankActionPacket requestLoan(int amount) {
        return new BankActionPacket(Action.LOAN_REQUEST, "", amount, "");
    }

    public static BankActionPacket repayLoan(int amount) {
        return new BankActionPacket(Action.LOAN_REPAY, "", amount, "");
    }

    public static BankActionPacket buyTicket(String eventKey) {
        return new BankActionPacket(Action.TICKET_BUY, eventKey, 0, "");
    }

    public static BankActionPacket validateTicket(String ticketId) {
        return new BankActionPacket(Action.TICKET_VALIDATE, ticketId, 0, "");
    }

    public static void encode(BankActionPacket msg, FriendlyByteBuf buf) {
        buf.writeEnum(msg.action);
        buf.writeUtf(msg.target, 64);
        buf.writeVarInt(msg.amount);
        buf.writeUtf(msg.extra, 128);
    }

    public static BankActionPacket decode(FriendlyByteBuf buf) {
        return new BankActionPacket(
                buf.readEnum(Action.class),
                buf.readUtf(64),
                buf.readVarInt(),
                buf.readUtf(128)
        );
    }

    public static void handle(BankActionPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null) return;

            BankManager manager = BankManager.get();
            switch (msg.action) {
                case REQUEST_SYNC -> {
                    BankAccount acc = manager.getOrCreateAccount(player);
                    manager.syncToPlayer(player, acc);
                }
                case TRANSFER -> manager.transfer(player, msg.target, msg.amount, msg.extra);
                case ATM_DEPOSIT -> manager.depositEmeralds(player, msg.amount);
                case ATM_WITHDRAW -> manager.withdrawEmeralds(player, msg.amount);
                case CHANGE_PIN -> {
                    BankAccount acc = manager.getOrCreateAccount(player);
                    if (acc != null && msg.extra.length() == 4) {
                        acc.pin = msg.extra;
                        manager.syncToPlayer(player, acc);
                        manager.markDirty(player);
                    }
                }
                case POS_CHARGE -> {
                    ServerPlayer merchant = player;
                    ServerPlayer customer = null;
                    if (msg.target != null && !msg.target.isEmpty()) {
                        customer = merchant.getServer().getPlayerList().getPlayerByName(msg.target);
                    }
                    if (customer == null) {
                        List<ServerPlayer> nearby = merchant.serverLevel().getEntitiesOfClass(ServerPlayer.class, merchant.getBoundingBox().inflate(4.5));
                        for (ServerPlayer other : nearby) {
                            if (!other.getUUID().equals(merchant.getUUID())) {
                                customer = other;
                                break;
                            }
                        }
                    }
                    if (customer != null) {
                        manager.executePosCharge(merchant, customer, msg.amount, msg.extra);
                    } else {
                        merchant.displayClientMessage(Component.literal("§c[PeraPay] No se detectó ningún cliente con PeraPhone o Tarjeta PeraPay cerca."), true);
                    }
                }
                case BUSINESS_CREATE -> manager.createBusinessAccount(player, msg.extra);
                case BUSINESS_INVITE -> manager.addBusinessMember(msg.target, player, msg.extra, BusinessRole.byIndex(msg.amount));
                case BUSINESS_DEPOSIT -> manager.businessDeposit(msg.target, player, msg.amount);
                case BUSINESS_WITHDRAW -> manager.businessWithdraw(msg.target, player, msg.amount);
                case STOCK_BUY -> StockMarketManager.get().buyStock(player, msg.target, msg.amount);
                case STOCK_SELL -> StockMarketManager.get().sellStock(player, msg.target, msg.amount);
                case LOAN_REQUEST -> LoanManager.get().requestLoan(player, msg.amount);
                case LOAN_REPAY -> LoanManager.get().repayLoan(player, msg.amount);
                case TICKET_BUY -> TicketManager.get().buyTicket(player, msg.target);
                case TICKET_VALIDATE -> TicketManager.get().validateTicket(player, msg.target);
            }
        });
        ctx.setPacketHandled(true);
    }
}
