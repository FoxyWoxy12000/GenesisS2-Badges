package net.foxywoxy.genesiss2_badges.command;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.foxywoxy.genesiss2_badges.badge.BadgeData;
import net.foxywoxy.genesiss2_badges.gui.BadgeGui;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;
import java.util.List;

public final class BadgeCommands {
    private BadgeCommands() {}

    public static void init() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(Commands.literal("genesis")
                        .then(Commands.literal("badges")
                                .executes(ctx -> open(ctx.getSource())))
                        .then(Commands.literal("debug")
                                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                                .then(Commands.literal("badges")
                                        .then(Commands.literal("reset")
                                                .executes(ctx -> reset(ctx.getSource(),
                                                        List.of(ctx.getSource().getPlayerOrException())))
                                                .then(Commands.argument("targets", EntityArgument.players())
                                                        .executes(ctx -> reset(ctx.getSource(),
                                                                EntityArgument.getPlayers(ctx, "targets"))))))))));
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

    private static int reset(CommandSourceStack source, Collection<ServerPlayer> targets) {
        for (ServerPlayer p : targets) BadgeData.reset(p);
        source.sendSuccess(() -> Component.literal("Reset badges for " + targets.size() + " player(s)"), true);
        return targets.size();
    }
}