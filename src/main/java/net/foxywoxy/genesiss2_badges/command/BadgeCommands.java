package net.foxywoxy.genesiss2_badges.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.foxywoxy.genesiss2_badges.badge.Badge;
import net.foxywoxy.genesiss2_badges.badge.BadgeData;
import net.foxywoxy.genesiss2_badges.badge.Badges;
import net.foxywoxy.genesiss2_badges.EndFight.EndFightConfig;
import net.foxywoxy.genesiss2_badges.gui.BadgeGui;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;

public final class BadgeCommands {
    private BadgeCommands() {}

    public static void init() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(Commands.literal("genesis")
                        .then(Commands.literal("badges")
                                .executes(ctx -> open(ctx.getSource()))
                                .then(Commands.literal("give")
                                        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                                        .then(Commands.argument("targets", EntityArgument.players())
                                                .then(Commands.argument("badge", StringArgumentType.word())
                                                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                                                                Arrays.stream(Badge.values()).map(b -> b.id), builder))
                                                        .executes(ctx -> give(ctx.getSource(),
                                                                EntityArgument.getPlayers(ctx, "targets"),
                                                                StringArgumentType.getString(ctx, "badge")))))))
                        .then(Commands.literal("endfight")
                                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                                .then(Commands.literal("mode")
                                        .executes(ctx -> {
                                            ctx.getSource().sendSuccess(() -> Component.literal(
                                                    "End fight mode: " + EndFightConfig.mode()), false);
                                            return 1;
                                        })
                                        .then(Commands.literal("pve")
                                                .executes(ctx -> setMode(ctx.getSource(), EndFightConfig.Mode.PVE)))
                                        .then(Commands.literal("pvp")
                                                .executes(ctx -> setMode(ctx.getSource(), EndFightConfig.Mode.PVP)))))
                        .then(Commands.literal("debug")
                                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                                .then(Commands.literal("badges")
                                        .then(Commands.literal("reset")
                                                .executes(ctx -> reset(ctx.getSource(),
                                                        List.of(ctx.getSource().getPlayerOrException())))
                                                .then(Commands.argument("targets", EntityArgument.players())
                                                        .executes(ctx -> reset(ctx.getSource(),
                                                                EntityArgument.getPlayers(ctx, "targets")))))))));
    }

    private static int open(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("Only players can open the badge menu."));
            return 0;
        }
        new BadgeGui(player).open();
        return 1;
    }

    private static int give(CommandSourceStack source, Collection<ServerPlayer> targets, String badgeId) {
        Badge badge = Badge.byId(badgeId);
        if (badge == null) {
            source.sendFailure(Component.literal("Unknown badge: " + badgeId));
            return 0;
        }

        int given = 0;
        for (ServerPlayer p : targets) {
            if (BadgeData.has(p, badge)) continue;   // already owns it
            Badges.award(p, badge);
            given++;
        }

        final int total = given;
        source.sendSuccess(() -> Component.literal(
                "Gave " + badge.displayName + " to " + total + " player(s)"), true);
        return given;
    }

    private static int setMode(CommandSourceStack source, EndFightConfig.Mode mode) {
        EndFightConfig.setMode(mode);
        source.sendSuccess(() -> Component.literal("End fight mode set to " + mode), true);
        return 1;
    }

    private static int reset(CommandSourceStack source, Collection<ServerPlayer> targets) {
        for (ServerPlayer p : targets) BadgeData.reset(p);
        source.sendSuccess(() -> Component.literal("Reset badges for " + targets.size() + " player(s)"), true);
        return targets.size();
    }
}