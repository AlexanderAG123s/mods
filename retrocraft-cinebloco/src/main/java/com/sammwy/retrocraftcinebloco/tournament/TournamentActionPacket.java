package com.sammwy.retrocraftcinebloco.tournament;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Client -> Server packet for EVO Tournament actions (create, register, bracket generation, win scoring).
 */
public class TournamentActionPacket {

    public enum Action {
        CREATE,
        JOIN,
        LEAVE,
        GENERATE_BRACKET,
        RECORD_WIN_P1,
        RECORD_WIN_P2,
        ADD_TEST_RIVAL,
        PLACE_BET,
        DELETE
    }

    private final Action action;
    private final String tournamentId;
    private final String title;
    private final String game;
    private final boolean doubleElim;
    private final int entryFee;
    private final int maxParticipants;
    private final BlockPos screenPos;

    public TournamentActionPacket(Action action, String tournamentId, String title, String game,
                                  boolean doubleElim, int entryFee, int maxParticipants, BlockPos screenPos) {
        this.action = action;
        this.tournamentId = tournamentId != null ? tournamentId : "";
        this.title = title != null ? title : "";
        this.game = game != null ? game : "";
        this.doubleElim = doubleElim;
        this.entryFee = entryFee;
        this.maxParticipants = maxParticipants;
        this.screenPos = screenPos;
    }

    public static TournamentActionPacket create(String title, String game, boolean doubleElim, int entryFee, int maxParticipants, BlockPos screenPos) {
        return new TournamentActionPacket(Action.CREATE, "", title, game, doubleElim, entryFee, maxParticipants, screenPos);
    }

    public static TournamentActionPacket join(String tournamentId) {
        return new TournamentActionPacket(Action.JOIN, tournamentId, "", "", false, 0, 0, null);
    }

    public static TournamentActionPacket leave(String tournamentId) {
        return new TournamentActionPacket(Action.LEAVE, tournamentId, "", "", false, 0, 0, null);
    }

    public static TournamentActionPacket generateBracket(String tournamentId) {
        return new TournamentActionPacket(Action.GENERATE_BRACKET, tournamentId, "", "", false, 0, 0, null);
    }

    public static TournamentActionPacket recordWinP1(String tournamentId) {
        return new TournamentActionPacket(Action.RECORD_WIN_P1, tournamentId, "", "", false, 0, 0, null);
    }

    public static TournamentActionPacket recordWinP2(String tournamentId) {
        return new TournamentActionPacket(Action.RECORD_WIN_P2, tournamentId, "", "", false, 0, 0, null);
    }

    public static TournamentActionPacket addTestRival(String tournamentId) {
        return new TournamentActionPacket(Action.ADD_TEST_RIVAL, tournamentId, "", "", false, 0, 0, null);
    }

    public static TournamentActionPacket placeBet(String tournamentId, String betOn, int amount) {
        return new TournamentActionPacket(Action.PLACE_BET, tournamentId, betOn, "", false, amount, 0, null);
    }

    public static TournamentActionPacket delete(String tournamentId) {
        return new TournamentActionPacket(Action.DELETE, tournamentId, "", "", false, 0, 0, null);
    }

    public static void encode(TournamentActionPacket msg, FriendlyByteBuf buf) {
        buf.writeEnum(msg.action);
        buf.writeUtf(msg.tournamentId, 64);
        buf.writeUtf(msg.title, 64);
        buf.writeUtf(msg.game, 64);
        buf.writeBoolean(msg.doubleElim);
        buf.writeVarInt(msg.entryFee);
        buf.writeVarInt(msg.maxParticipants);
        buf.writeBoolean(msg.screenPos != null);
        if (msg.screenPos != null) {
            buf.writeBlockPos(msg.screenPos);
        }
    }

    public static TournamentActionPacket decode(FriendlyByteBuf buf) {
        Action action = buf.readEnum(Action.class);
        String id = buf.readUtf(64);
        String title = buf.readUtf(64);
        String game = buf.readUtf(64);
        boolean doubleElim = buf.readBoolean();
        int fee = buf.readVarInt();
        int max = buf.readVarInt();
        BlockPos pos = buf.readBoolean() ? buf.readBlockPos() : null;
        return new TournamentActionPacket(action, id, title, game, doubleElim, fee, max, pos);
    }

    public static void handle(TournamentActionPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null) return;

            TournamentRegistry registry = TournamentRegistry.get();
            switch (msg.action) {
                case CREATE -> {
                    // Only OPs or authorized admins can create tournaments
                    if (com.sammwy.retrocraftcinebloco.tournament.EvoAdminRegistry.hasPermission(player)) {
                        String creator = player.getGameProfile().getName();
                        registry.createTournament(msg.title, msg.game, creator, msg.doubleElim, msg.entryFee, msg.maxParticipants, msg.screenPos);
                    }
                }
                case JOIN -> registry.joinTournament(msg.tournamentId, player);
                case LEAVE -> registry.leaveTournament(msg.tournamentId, player);
                case GENERATE_BRACKET -> {
                    if (com.sammwy.retrocraftcinebloco.tournament.EvoAdminRegistry.hasPermission(player)) {
                        registry.generateBracket(msg.tournamentId, player.serverLevel());
                    }
                }
                case RECORD_WIN_P1 -> {
                    if (com.sammwy.retrocraftcinebloco.tournament.EvoAdminRegistry.hasPermission(player)) {
                        registry.recordWin(msg.tournamentId, true, player.serverLevel());
                    }
                }
                case RECORD_WIN_P2 -> {
                    if (com.sammwy.retrocraftcinebloco.tournament.EvoAdminRegistry.hasPermission(player)) {
                        registry.recordWin(msg.tournamentId, false, player.serverLevel());
                    }
                }
                case ADD_TEST_RIVAL -> {
                    if (com.sammwy.retrocraftcinebloco.tournament.EvoAdminRegistry.hasPermission(player)) {
                        registry.addTestRival(msg.tournamentId, player.serverLevel());
                    }
                }
                case PLACE_BET -> registry.placeBet(msg.tournamentId, player, msg.title, msg.entryFee);
                case DELETE -> {
                    if (com.sammwy.retrocraftcinebloco.tournament.EvoAdminRegistry.hasPermission(player)) {
                        registry.deleteTournament(msg.tournamentId, player.serverLevel());
                    }
                }
            }
        });
        ctx.setPacketHandled(true);
    }
}

