package com.sammwy.retrocraftcinebloco.tournament;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;

import java.util.ArrayList;
import java.util.List;

/**
 * High-performance, synchronized tournament model for Retrocraft & CineBloco EVO Championships.
 */
public class EvoTournament {

    public enum Status {
        REGISTRATION_OPEN,
        IN_PROGRESS,
        FINALIZED;

        public static Status byIndex(int idx) {
            Status[] v = values();
            return (idx >= 0 && idx < v.length) ? v[idx] : REGISTRATION_OPEN;
        }
    }

    public String id;
    public String title;
    public String game;
    public String creator;
    public boolean doubleElimination = true;
    public int entryFee = 0;
    public int prizePool = 0;
    public int maxParticipants = 16;
    public Status status = Status.REGISTRATION_OPEN;

    public final List<String> participants = new ArrayList<>();
    public String roundName = "INSCRIPCIONES ABIERTAS";
    public String matchP1 = "";
    public String matchP2 = "";
    public int winsP1 = 0;
    public int winsP2 = 0;
    public double p1Odds = 2.0;
    public double p2Odds = 2.0;

    public final List<String> bracketMatches = new ArrayList<>();
    public final List<String> losersBracketMatches = new ArrayList<>();
    public String champion = "";
    public BlockPos linkedScreenPos = null;

    public static class Bet {
        public String player;
        public String betOn;
        public int amount;

        public Bet(String player, String betOn, int amount) {
            this.player = player != null ? player : "";
            this.betOn = betOn != null ? betOn : "";
            this.amount = amount;
        }

        public CompoundTag toTag() {
            CompoundTag tag = new CompoundTag();
            tag.putString("Player", player != null ? player : "");
            tag.putString("BetOn", betOn != null ? betOn : "");
            tag.putInt("Amount", amount);
            return tag;
        }

        public static Bet fromTag(CompoundTag tag) {
            return new Bet(tag.getString("Player"), tag.getString("BetOn"), tag.getInt("Amount"));
        }
    }

    public final List<Bet> bets = new ArrayList<>();

    public int getBetPoolTotal() {
        int total = 0;
        for (Bet b : bets) total += b.amount;
        return total;
    }

    public int getBetPool(String fighter) {
        if (fighter == null || fighter.isEmpty()) return 0;
        int sum = 0;
        for (Bet b : bets) {
            if (fighter.equalsIgnoreCase(b.betOn)) sum += b.amount;
        }
        return sum;
    }

    public void addBet(String player, String betOn, int amount) {
        bets.add(new Bet(player, betOn, amount));
    }

    public EvoTournament() {
        this.id = "evo_" + System.currentTimeMillis();
        this.title = "Torneo EVO";
        this.game = "Street Fighter II";
        this.creator = "Organizador";
    }

    public EvoTournament(String id, String title, String game, String creator, boolean doubleElim, int entryFee, int maxParticipants) {
        this.id = id != null ? id : "evo_" + System.currentTimeMillis();
        this.title = title != null ? title : "Torneo EVO";
        this.game = game != null ? game : "Street Fighter II";
        this.creator = creator != null ? creator : "Admin";
        this.doubleElimination = doubleElim;
        this.entryFee = Math.max(0, entryFee);
        this.maxParticipants = maxParticipants > 0 ? maxParticipants : 16;
        this.prizePool = 0;
    }

    public boolean isParticipant(String name) {
        if (name == null || name.isEmpty()) return false;
        for (String p : participants) {
            if (p.equalsIgnoreCase(name)) return true;
        }
        return false;
    }

    public boolean isMyTurn(String name) {
        if (name == null || name.isEmpty()) return false;
        if (status != Status.IN_PROGRESS) return false;
        return name.equalsIgnoreCase(matchP1) || name.equalsIgnoreCase(matchP2);
    }

    public String getRival(String name) {
        if (name == null || name.isEmpty()) return "";
        if (name.equalsIgnoreCase(matchP1)) return matchP2;
        if (name.equalsIgnoreCase(matchP2)) return matchP1;
        return "";
    }

    public double getOdds(String name) {
        if (name == null || name.isEmpty()) return 2.0;
        if (name.equalsIgnoreCase(matchP1)) return p1Odds;
        if (name.equalsIgnoreCase(matchP2)) return p2Odds;
        return 2.0;
    }

    public void writeToBuf(FriendlyByteBuf buf) {
        buf.writeUtf(id != null ? id : "", 64);
        buf.writeUtf(title != null ? title : "", 64);
        buf.writeUtf(game != null ? game : "", 64);
        buf.writeUtf(creator != null ? creator : "", 64);
        buf.writeBoolean(doubleElimination);
        buf.writeVarInt(entryFee);
        buf.writeVarInt(prizePool);
        buf.writeVarInt(maxParticipants);
        buf.writeVarInt(status.ordinal());

        buf.writeVarInt(participants.size());
        for (String p : participants) buf.writeUtf(p, 64);

        buf.writeUtf(roundName != null ? roundName : "", 64);
        buf.writeUtf(matchP1 != null ? matchP1 : "", 64);
        buf.writeUtf(matchP2 != null ? matchP2 : "", 64);
        buf.writeVarInt(winsP1);
        buf.writeVarInt(winsP2);
        buf.writeDouble(p1Odds);
        buf.writeDouble(p2Odds);

        buf.writeVarInt(bracketMatches.size());
        for (String bm : bracketMatches) buf.writeUtf(bm, 128);

        buf.writeVarInt(losersBracketMatches.size());
        for (String lm : losersBracketMatches) buf.writeUtf(lm, 128);

        buf.writeUtf(champion != null ? champion : "", 64);

        buf.writeVarInt(bets.size());
        for (Bet b : bets) {
            buf.writeUtf(b.player, 64);
            buf.writeUtf(b.betOn, 64);
            buf.writeVarInt(b.amount);
        }

        buf.writeBoolean(linkedScreenPos != null);
        if (linkedScreenPos != null) {
            buf.writeBlockPos(linkedScreenPos);
        }
    }

    public static EvoTournament readFromBuf(FriendlyByteBuf buf) {
        EvoTournament t = new EvoTournament();
        t.id = buf.readUtf(64);
        t.title = buf.readUtf(64);
        t.game = buf.readUtf(64);
        t.creator = buf.readUtf(64);
        t.doubleElimination = buf.readBoolean();
        t.entryFee = buf.readVarInt();
        t.prizePool = buf.readVarInt();
        t.maxParticipants = buf.readVarInt();
        t.status = Status.byIndex(buf.readVarInt());

        int pCount = buf.readVarInt();
        for (int i = 0; i < pCount; i++) t.participants.add(buf.readUtf(64));

        t.roundName = buf.readUtf(64);
        t.matchP1 = buf.readUtf(64);
        t.matchP2 = buf.readUtf(64);
        t.winsP1 = buf.readVarInt();
        t.winsP2 = buf.readVarInt();
        t.p1Odds = buf.readDouble();
        t.p2Odds = buf.readDouble();

        int bmCount = buf.readVarInt();
        for (int i = 0; i < bmCount; i++) t.bracketMatches.add(buf.readUtf(128));

        int lmCount = buf.readVarInt();
        for (int i = 0; i < lmCount; i++) t.losersBracketMatches.add(buf.readUtf(128));

        t.champion = buf.readUtf(64);

        int bCount = buf.readVarInt();
        for (int i = 0; i < bCount; i++) {
            t.bets.add(new Bet(buf.readUtf(64), buf.readUtf(64), buf.readVarInt()));
        }

        if (buf.readBoolean()) {
            t.linkedScreenPos = buf.readBlockPos();
        }
        return t;
    }

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Id", id != null ? id : "");
        tag.putString("Title", title != null ? title : "");
        tag.putString("Game", game != null ? game : "");
        tag.putString("Creator", creator != null ? creator : "");
        tag.putBoolean("DoubleElim", doubleElimination);
        tag.putInt("EntryFee", entryFee);
        tag.putInt("PrizePool", prizePool);
        tag.putInt("MaxParticipants", maxParticipants);
        tag.putInt("Status", status.ordinal());

        ListTag pTag = new ListTag();
        for (String p : participants) pTag.add(StringTag.valueOf(p));
        tag.put("Participants", pTag);

        tag.putString("RoundName", roundName != null ? roundName : "");
        tag.putString("MatchP1", matchP1 != null ? matchP1 : "");
        tag.putString("MatchP2", matchP2 != null ? matchP2 : "");
        tag.putInt("WinsP1", winsP1);
        tag.putInt("WinsP2", winsP2);
        tag.putDouble("P1Odds", p1Odds);
        tag.putDouble("P2Odds", p2Odds);

        ListTag bmTag = new ListTag();
        for (String bm : bracketMatches) bmTag.add(StringTag.valueOf(bm));
        tag.put("BracketMatches", bmTag);

        ListTag lmTag = new ListTag();
        for (String lm : losersBracketMatches) lmTag.add(StringTag.valueOf(lm));
        tag.put("LosersBracketMatches", lmTag);

        ListTag betsTag = new ListTag();
        for (Bet b : bets) betsTag.add(b.toTag());
        tag.put("Bets", betsTag);

        tag.putString("Champion", champion != null ? champion : "");
        if (linkedScreenPos != null) {
            tag.putLong("LinkedScreen", linkedScreenPos.asLong());
        }
        return tag;
    }

    public static EvoTournament fromTag(CompoundTag tag) {
        EvoTournament t = new EvoTournament();
        t.id = tag.getString("Id");
        t.title = tag.getString("Title");
        t.game = tag.getString("Game");
        t.creator = tag.getString("Creator");
        t.doubleElimination = tag.getBoolean("DoubleElim");
        t.entryFee = tag.getInt("EntryFee");
        t.prizePool = tag.getInt("PrizePool");
        t.maxParticipants = tag.contains("MaxParticipants") ? tag.getInt("MaxParticipants") : 16;
        t.status = Status.byIndex(tag.getInt("Status"));

        ListTag pTag = tag.getList("Participants", Tag.TAG_STRING);
        for (int i = 0; i < pTag.size(); i++) t.participants.add(pTag.getString(i));

        t.roundName = tag.getString("RoundName");
        t.matchP1 = tag.getString("MatchP1");
        t.matchP2 = tag.getString("MatchP2");
        t.winsP1 = tag.getInt("WinsP1");
        t.winsP2 = tag.getInt("WinsP2");
        t.p1Odds = tag.contains("P1Odds") ? tag.getDouble("P1Odds") : 2.0;
        t.p2Odds = tag.contains("P2Odds") ? tag.getDouble("P2Odds") : 2.0;

        ListTag bmTag = tag.getList("BracketMatches", Tag.TAG_STRING);
        for (int i = 0; i < bmTag.size(); i++) t.bracketMatches.add(bmTag.getString(i));

        ListTag lmTag = tag.getList("LosersBracketMatches", Tag.TAG_STRING);
        for (int i = 0; i < lmTag.size(); i++) t.losersBracketMatches.add(lmTag.getString(i));

        t.bets.clear();
        if (tag.contains("Bets", Tag.TAG_LIST)) {
            ListTag bList = tag.getList("Bets", Tag.TAG_COMPOUND);
            for (int i = 0; i < bList.size(); i++) {
                t.bets.add(Bet.fromTag(bList.getCompound(i)));
            }
        }

        t.champion = tag.getString("Champion");
        if (tag.contains("LinkedScreen")) {
            t.linkedScreenPos = BlockPos.of(tag.getLong("LinkedScreen"));
        }
        return t;
    }
}

