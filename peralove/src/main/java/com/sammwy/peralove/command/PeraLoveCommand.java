package com.sammwy.peralove.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.sammwy.peralove.family.ChildProfile;
import com.sammwy.peralove.family.FamilyManager;
import com.sammwy.peralove.relationship.DereType;
import com.sammwy.peralove.relationship.NpcProfile;
import com.sammwy.peralove.relationship.RelationshipManager;
import com.sammwy.peralove.relationship.RelationshipTier;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

public class PeraLoveCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
            Commands.literal("peralove")
                .then(Commands.literal("stats")
                    .executes(ctx -> showStats(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("invite")
                    .then(Commands.argument("jugador", EntityArgument.player())
                        .executes(ctx -> sendWeddingInvite(ctx.getSource().getPlayerOrException(), EntityArgument.getPlayer(ctx, "jugador")))))
                .then(Commands.literal("child")
                    .then(Commands.literal("adopt")
                        .then(Commands.argument("nombre", StringArgumentType.word())
                            .executes(ctx -> adoptChild(ctx.getSource().getPlayerOrException(), StringArgumentType.getString(ctx, "nombre"), "Femenino"))
                            .then(Commands.argument("genero", StringArgumentType.word())
                                .executes(ctx -> adoptChild(ctx.getSource().getPlayerOrException(), StringArgumentType.getString(ctx, "nombre"), StringArgumentType.getString(ctx, "genero"))))))
                    .then(Commands.literal("chore")
                        .then(Commands.argument("tarea", StringArgumentType.word())
                            .executes(ctx -> setChore(ctx.getSource().getPlayerOrException(), StringArgumentType.getString(ctx, "tarea"))))))
        );
    }

    private static int showStats(ServerPlayer player) {
        player.displayClientMessage(Component.literal("§6================= §d❤ PeraLove: Estado ❤ §6================="), false);

        NpcProfile spouse = null;
        for (NpcProfile p : RelationshipManager.get().getMatchedProfiles()) {
            if (p.getTier() == RelationshipTier.SPOUSE) {
                spouse = p;
                break;
            }
        }

        if (spouse != null) {
            String badge = (spouse.dereType != null && spouse.dereType != DereType.NONE) ? " §7[" + spouse.dereType.badge + "§7]" : "";
            player.displayClientMessage(Component.literal("§fCónyuge Oficial: §d" + spouse.getFullName() + badge), false);
            player.displayClientMessage(Component.literal("§fAfinidad & Afecto: §e" + spouse.affection + " / 100 ❤️ §7(" + spouse.getTier().label + ")"), false);
            player.displayClientMessage(Component.literal("§fVocación: §b" + spouse.archetype.label + " §7(Aporta ingreso diario al presupuesto familiar)"), false);
        } else {
            player.displayClientMessage(Component.literal("§7Estado Civil: Soltero/a. ¡Encuentra a tu pareja ideal en PeraMatch (Tinder)!"), false);
        }

        List<ChildProfile> children = FamilyManager.get().getChildrenForPlayer(player.getUUID());
        if (!children.isEmpty()) {
            player.displayClientMessage(Component.literal("§aHijos & Familiares:"), false);
            for (ChildProfile c : children) {
                player.displayClientMessage(Component.literal("  - §b" + c.name + " §7(" + c.age + " años) • Tarea: §e" + c.chore.icon + " " + c.chore.label), false);
            }
        } else {
            player.displayClientMessage(Component.literal("§7Familia: Sin hijos aún. Usa '/peralove child adopt <nombre>' cuando estés casado/a."), false);
        }

        player.displayClientMessage(Component.literal("§6========================================================="), false);
        return 1;
    }

    private static int sendWeddingInvite(ServerPlayer sender, ServerPlayer recipient) {
        NpcProfile spouse = null;
        for (NpcProfile p : RelationshipManager.get().getMatchedProfiles()) {
            if (p.getTier() == RelationshipTier.BETROTHED || p.getTier() == RelationshipTier.SPOUSE) {
                spouse = p;
                break;
            }
        }

        if (spouse == null) {
            sender.displayClientMessage(Component.literal("§cDebes estar comprometido o casado para enviar invitaciones de boda."), false);
            return 0;
        }

        String coupleNames = sender.getName().getString() + " & " + spouse.getFullName();
        String venue = "Catedral de " + spouse.locationName;

        try {
            Class<?> cmClass = Class.forName("com.sammwy.retrocraftcinebloco.chat.ChatManager");
            java.lang.reflect.Method getMethod = cmClass.getMethod("get");
            Object cm = getMethod.invoke(null);

            Class<?> msgClass = Class.forName("com.sammwy.retrocraftcinebloco.chat.ChatMessage");
            java.lang.reflect.Method inviteMethod = msgClass.getMethod("weddingInvite", String.class, String.class, String.class, String.class);
            Object inviteMsg = inviteMethod.invoke(null, sender.getName().getString(), recipient.getName().getString(), coupleNames, venue);

            java.lang.reflect.Method sendMethod = cmClass.getMethod("sendMessage", ServerPlayer.class, msgClass);
            sendMethod.invoke(cm, sender, inviteMsg);
        } catch (Throwable ignored) {}

        sender.displayClientMessage(Component.literal("§a💍 Invitación de boda enviada a @" + recipient.getName().getString()), false);
        recipient.displayClientMessage(Component.literal("§6💍 [PeraChat] §fHas recibido una §eInvitación de Boda §fde §b" + coupleNames + " §7(Abre PeraChat para confirmar)"), false);
        return 1;
    }

    private static int adoptChild(ServerPlayer player, String name, String gender) {
        NpcProfile spouse = null;
        for (NpcProfile p : RelationshipManager.get().getMatchedProfiles()) {
            if (p.getTier() == RelationshipTier.SPOUSE) {
                spouse = p;
                break;
            }
        }

        if (spouse == null) {
            player.displayClientMessage(Component.literal("§cDebes estar casado/a oficialmente para adoptar a un hijo/a."), false);
            return 0;
        }

        FamilyManager.get().adoptChild(player, spouse.id, name, gender);
        return 1;
    }

    private static int setChore(ServerPlayer player, String choreName) {
        List<ChildProfile> children = FamilyManager.get().getChildrenForPlayer(player.getUUID());
        if (children.isEmpty()) {
            player.displayClientMessage(Component.literal("§cNo tienes hijos registrados en tu familia aún."), false);
            return 0;
        }

        ChildProfile.Chore chore = switch (choreName.toLowerCase()) {
            case "granja", "farming", "cultivos" -> ChildProfile.Chore.FARMING;
            case "pesca", "fishing" -> ChildProfile.Chore.FISHING;
            case "mineria", "mining" -> ChildProfile.Chore.MINING;
            case "guardia", "guard", "defensa" -> ChildProfile.Chore.GUARD;
            default -> ChildProfile.Chore.IDLE;
        };

        ChildProfile child = children.get(0);
        FamilyManager.get().assignChore(player, child.id, chore);
        return 1;
    }
}

