package com.sammwy.retrocraftcinebloco.network;

import com.sammwy.retrocraftcinebloco.client.crypto.CryptoClientCache;
import com.sammwy.retrocraftcinebloco.crypto.CryptoModels.*;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class SyncCryptoPacket {

    private final double bankBalance;
    private final double globalHashRateMhs;
    private final double networkDifficulty;
    private final double unclaimedPera;
    private final double unclaimedNeth;
    private final double unclaimedQbit;
    private final List<MarketAsset> assets;
    private final List<HoldingEntry> holdings;
    private final List<RigInfo> rigs;
    private final PlayerResearch research;
    private final NetworkChainInfo chainInfo;
    private final StakingInfo stakingInfo;
    private final TraderProfile traderProfile;
    private final List<FuturesPosition> futures;
    private final String marketNews;

    public SyncCryptoPacket(
            double bankBalance,
            double globalHashRateMhs,
            double networkDifficulty,
            double unclaimedPera,
            double unclaimedNeth,
            double unclaimedQbit,
            List<MarketAsset> assets,
            List<HoldingEntry> holdings,
            List<RigInfo> rigs,
            PlayerResearch research,
            NetworkChainInfo chainInfo,
            StakingInfo stakingInfo,
            TraderProfile traderProfile,
            List<FuturesPosition> futures,
            String marketNews
    ) {
        this.bankBalance = bankBalance;
        this.globalHashRateMhs = globalHashRateMhs;
        this.networkDifficulty = networkDifficulty;
        this.unclaimedPera = unclaimedPera;
        this.unclaimedNeth = unclaimedNeth;
        this.unclaimedQbit = unclaimedQbit;
        this.assets = assets != null ? assets : new ArrayList<>();
        this.holdings = holdings != null ? holdings : new ArrayList<>();
        this.rigs = rigs != null ? rigs : new ArrayList<>();
        this.research = research != null ? research : new PlayerResearch();
        this.chainInfo = chainInfo != null ? chainInfo : new NetworkChainInfo();
        this.stakingInfo = stakingInfo != null ? stakingInfo : new StakingInfo();
        this.traderProfile = traderProfile != null ? traderProfile : new TraderProfile();
        this.futures = futures != null ? futures : new ArrayList<>();
        this.marketNews = marketNews != null ? marketNews : "";
    }

    public static void encode(SyncCryptoPacket msg, FriendlyByteBuf buf) {
        buf.writeDouble(msg.bankBalance);
        buf.writeDouble(msg.globalHashRateMhs);
        buf.writeDouble(msg.networkDifficulty);
        buf.writeDouble(msg.unclaimedPera);
        buf.writeDouble(msg.unclaimedNeth);
        buf.writeDouble(msg.unclaimedQbit);

        buf.writeVarInt(msg.assets.size());
        for (MarketAsset a : msg.assets) a.writeToBuf(buf);

        buf.writeVarInt(msg.holdings.size());
        for (HoldingEntry h : msg.holdings) h.writeToBuf(buf);

        buf.writeVarInt(msg.rigs.size());
        for (RigInfo r : msg.rigs) r.writeToBuf(buf);

        msg.research.writeToBuf(buf);
        msg.chainInfo.writeToBuf(buf);
        msg.stakingInfo.writeToBuf(buf);
        msg.traderProfile.writeToBuf(buf);

        buf.writeVarInt(msg.futures.size());
        for (FuturesPosition fp : msg.futures) fp.writeToBuf(buf);

        buf.writeUtf(msg.marketNews, 128);
    }

    public static SyncCryptoPacket decode(FriendlyByteBuf buf) {
        double bal = buf.readDouble();
        double hash = buf.readDouble();
        double diff = buf.readDouble();
        double uPera = buf.readDouble();
        double uNeth = buf.readDouble();
        double uQbit = buf.readDouble();

        int assetCount = buf.readVarInt();
        List<MarketAsset> assets = new ArrayList<>(assetCount);
        for (int i = 0; i < assetCount; i++) assets.add(MarketAsset.readFromBuf(buf));

        int holdCount = buf.readVarInt();
        List<HoldingEntry> holdings = new ArrayList<>(holdCount);
        for (int i = 0; i < holdCount; i++) holdings.add(HoldingEntry.readFromBuf(buf));

        int rigCount = buf.readVarInt();
        List<RigInfo> rigs = new ArrayList<>(rigCount);
        for (int i = 0; i < rigCount; i++) rigs.add(RigInfo.readFromBuf(buf));

        PlayerResearch res = PlayerResearch.readFromBuf(buf);
        NetworkChainInfo chain = NetworkChainInfo.readFromBuf(buf);
        StakingInfo stake = StakingInfo.readFromBuf(buf);
        TraderProfile trader = TraderProfile.readFromBuf(buf);

        int futCount = buf.readVarInt();
        List<FuturesPosition> futures = new ArrayList<>(futCount);
        for (int i = 0; i < futCount; i++) futures.add(FuturesPosition.readFromBuf(buf));

        String news = buf.readUtf(128);

        return new SyncCryptoPacket(bal, hash, diff, uPera, uNeth, uQbit, assets, holdings, rigs, res, chain, stake, trader, futures, news);
    }

    public static void handle(SyncCryptoPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> CryptoClientCache.update(
                msg.bankBalance,
                msg.globalHashRateMhs,
                msg.networkDifficulty,
                msg.unclaimedPera,
                msg.unclaimedNeth,
                msg.unclaimedQbit,
                msg.assets,
                msg.holdings,
                msg.rigs,
                msg.research,
                msg.chainInfo,
                msg.stakingInfo,
                msg.traderProfile,
                msg.futures,
                msg.marketNews
        ));
        ctx.get().setPacketHandled(true);
    }
}
