package com.sammwy.perapay.network;

import com.sammwy.perapay.bank.BankAccount;
import com.sammwy.perapay.bank.BankManager;
import com.sammwy.perapay.bank.business.BusinessAccount;
import com.sammwy.perapay.loan.Loan;
import com.sammwy.perapay.loan.LoanManager;
import com.sammwy.perapay.stock.StockCommodity;
import com.sammwy.perapay.stock.StockMarketManager;
import com.sammwy.perapay.ticket.TicketManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

public class SyncAccountPacket {

    private final BankAccount account;
    private final List<BusinessAccount> businessAccounts;
    private final List<StockCommodity> commodities;
    private final Loan loan;

    public SyncAccountPacket(BankAccount account, List<BusinessAccount> businessAccounts, List<StockCommodity> commodities, Loan loan) {
        this.account = account;
        this.businessAccounts = businessAccounts != null ? businessAccounts : Collections.emptyList();
        this.commodities = commodities != null ? commodities : Collections.emptyList();
        this.loan = loan;
    }

    public static void encode(SyncAccountPacket msg, FriendlyByteBuf buf) {
        // Account
        buf.writeBoolean(msg.account != null);
        if (msg.account != null) {
            msg.account.writeToBuf(buf);
        }

        // Business Accounts
        buf.writeVarInt(msg.businessAccounts.size());
        for (BusinessAccount biz : msg.businessAccounts) {
            biz.writeToBuf(buf);
        }

        // Stocks
        buf.writeVarInt(msg.commodities.size());
        for (StockCommodity c : msg.commodities) {
            c.writeToBuf(buf);
        }

        // Loan
        buf.writeBoolean(msg.loan != null);
        if (msg.loan != null) {
            msg.loan.writeToBuf(buf);
        }
    }

    public static SyncAccountPacket decode(FriendlyByteBuf buf) {
        boolean hasAcc = buf.readBoolean();
        BankAccount acc = hasAcc ? BankAccount.readFromBuf(buf) : null;

        int bizCount = buf.readVarInt();
        List<BusinessAccount> bizList = new ArrayList<>(bizCount);
        for (int i = 0; i < bizCount; i++) {
            bizList.add(BusinessAccount.readFromBuf(buf));
        }

        int stockCount = buf.readVarInt();
        List<StockCommodity> stockList = new ArrayList<>(stockCount);
        for (int i = 0; i < stockCount; i++) {
            stockList.add(StockCommodity.readFromBuf(buf));
        }

        boolean hasLoan = buf.readBoolean();
        Loan l = hasLoan ? Loan.readFromBuf(buf) : null;

        return new SyncAccountPacket(acc, bizList, stockList, l);
    }

    public static void handle(SyncAccountPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            if (msg.account != null) {
                BankManager.setClientAccount(msg.account);
                TicketManager.setClientTickets(msg.account.tickets);
            }
            BankManager.setClientBusinessAccounts(msg.businessAccounts);
            StockMarketManager.setClientCommodities(msg.commodities);
            LoanManager.setClientLoan(msg.loan);
        });
        ctx.setPacketHandled(true);
    }
}
