package net.foxywoxy.genesiss2_badges.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.foxywoxy.genesiss2_badges.badge.Badge;
import net.foxywoxy.genesiss2_badges.discord.DiscordConfig;
import net.foxywoxy.genesiss2_badges.discord.LinkToken;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.level.ServerPlayer;

import java.util.Arrays;

public final class LinkCommands {
    private LinkCommands() {}

    public static void init() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(Commands.literal("link")
                    .executes(ctx -> link(ctx.getSource())));

            dispatcher.register(Commands.literal("genesis")
                    .then(Commands.literal("badges")
                            .then(Commands.literal("config")
                                    .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                                    .then(Commands.literal("completion")
                                            .then(Commands.literal("list")
                                                    .executes(ctx -> {
                                                        ctx.getSource().sendSuccess(() -> Component.literal(
                                                                "Not required for completion: " + DiscordConfig.excluded()), false);
                                                        return 1;
                                                    }))
                                            .then(Commands.literal("exclude")
                                                    .then(badgeArg().executes(ctx -> setExcluded(ctx.getSource(),
                                                            StringArgumentType.getString(ctx, "badge"), true))))
                                            .then(Commands.literal("include")
                                                    .then(badgeArg().executes(ctx -> setExcluded(ctx.getSource(),
                                                            StringArgumentType.getString(ctx, "badge"), false))))))));
        });
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> badgeArg() {
        return Commands.argument("badge", StringArgumentType.word())
                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                        Arrays.stream(Badge.values()).map(b -> b.id), builder));
    }

    private static int link(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("Only players can use /link."));
            return 0;
        }
        if (!DiscordConfig.configured()) {
            source.sendFailure(Component.literal("Discord linking isn't set up on this server yet."));
            return 0;
        }

        String token = LinkToken.create(player);
        Component message = Component.literal("Your link code (click to copy, valid for 10 minutes):\n")
                .withStyle(ChatFormatting.GREEN)
                .append(Component.literal(token).withStyle(style -> style
                        .withColor(ChatFormatting.AQUA)
                        .withUnderlined(true)
                        .withClickEvent(new ClickEvent.CopyToClipboard(token))
                        .withHoverEvent(new HoverEvent.ShowText(Component.literal("Click to copy")))))
                .append(Component.literal("\nNow run /link in our Discord server and paste it.")
                        .withStyle(ChatFormatting.GRAY));
        source.sendSuccess(() -> message, false);
        return 1;
    }

    private static int setExcluded(CommandSourceStack source, String badgeId, boolean excluded) {
        if (Badge.byId(badgeId) == null) {
            source.sendFailure(Component.literal("Unknown badge: " + badgeId));
            return 0;
        }
        DiscordConfig.setExcluded(badgeId, excluded);
        source.sendSuccess(() -> Component.literal(badgeId + (excluded
                ? " is no longer required for completion"
                : " is now required for completion")), true);
        return 1;
    }
}