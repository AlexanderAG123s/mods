package com.sammwy.retrocraftcinebloco.tournament;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;
import java.util.Set;

/**
 * Commands for managing EVO tournament organizers and competitions.
 * Example: /evo app grant <player>, /evo app <player>, /evo app revoke <player>
 */
public final class EvoCommand {

    private EvoCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("evo")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("app")
                        .then(Commands.argument("targets", EntityArgument.players())
                                .executes(ctx -> grantApp(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets"))))
                        .then(Commands.literal("grant")
                                .then(Commands.argument("targets", EntityArgument.players())
                                        .executes(ctx -> grantApp(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets")))))
                        .then(Commands.literal("revoke")
                                .then(Commands.argument("targets", EntityArgument.players())
                                        .executes(ctx -> revokeApp(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets")))))
                        .then(Commands.literal("list")
                                .executes(ctx -> listAdmins(ctx.getSource())))
                )
                .then(Commands.literal("create")
                        .then(Commands.argument("title", StringArgumentType.greedyString())
                                .executes(ctx -> createTournamentQuick(ctx.getSource(), StringArgumentType.getString(ctx, "title")))))
                .then(Commands.literal("list")
                        .executes(ctx -> listTournaments(ctx.getSource())))
                .then(Commands.literal("clear")
                        .executes(ctx -> clearAllTournaments(ctx.getSource())))
                .then(Commands.literal("reset")
                        .executes(ctx -> clearAllTournaments(ctx.getSource())))
        );
    }

    private static int clearAllTournaments(CommandSourceStack source) {
        TournamentRegistry.get().deleteAllTournaments();
        source.sendSuccess(() -> Component.literal("§a✔ Se han eliminado y limpiado todos los torneos EVO del servidor."), true);
        return 1;
    }

    private static int grantApp(CommandSourceStack source, Collection<ServerPlayer> players) {
        EvoAdminRegistry registry = EvoAdminRegistry.get();
        for (ServerPlayer player : players) {
            String name = player.getGameProfile().getName();
            registry.grantPermission(name, source.getServer());
            player.displayClientMessage(Component.literal("§6🏆 ¡Se te ha concedido la aplicación 'EVO Admin' en tu PeraPhone!"), false);
            source.sendSuccess(() -> Component.literal("§a✔ Se ha otorgado la app EVO Admin a " + name + "."), true);
        }
        return players.size();
    }

    private static int revokeApp(CommandSourceStack source, Collection<ServerPlayer> players) {
        EvoAdminRegistry registry = EvoAdminRegistry.get();
        for (ServerPlayer player : players) {
            String name = player.getGameProfile().getName();
            registry.revokePermission(name, source.getServer());
            player.displayClientMessage(Component.literal("§c⚠️ Se ha revocado tu acceso a la aplicación 'EVO Admin'."), false);
            source.sendSuccess(() -> Component.literal("§c✖ Se ha retirado la app EVO Admin a " + name + "."), true);
        }
        return players.size();
    }

    private static int listAdmins(CommandSourceStack source) {
        Set<String> list = EvoAdminRegistry.get().getAuthorizedPlayers();
        if (list.isEmpty()) {
            source.sendSuccess(() -> Component.literal("§7No hay organizadores no-OP adicionales con la app EVO Admin."), false);
        } else {
            source.sendSuccess(() -> Component.literal("§6Organizadores autorizados EVO Admin: §f" + String.join(", ", list)), false);
        }
        return list.size();
    }

    private static int createTournamentQuick(CommandSourceStack source, String title) {
        String creator = source.getTextName();
        TournamentRegistry.get().createTournament(title, "Street Fighter II", creator, true, 0, 16, null);
        source.sendSuccess(() -> Component.literal("§6🏆 Torneo EVO '" + title + "' creado con inscripciones abiertas."), true);
        return 1;
    }

    private static int listTournaments(CommandSourceStack source) {
        var list = TournamentRegistry.get().getAllTournaments();
        if (list.isEmpty()) {
            source.sendSuccess(() -> Component.literal("§7No hay torneos activos en el servidor."), false);
        } else {
            source.sendSuccess(() -> Component.literal("§6=== TORNEOS EVO ACTIVOS (" + list.size() + ") ==="), false);
            for (EvoTournament t : list) {
                source.sendSuccess(() -> Component.literal("§e• " + t.title + " §7[" + t.game + "] - Estado: §f" + t.status + " §7(§a" + t.participants.size() + "/" + t.maxParticipants + " inscritos§7)"), false);
            }
        }
        return list.size();
    }
}

