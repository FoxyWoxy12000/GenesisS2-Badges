package net.foxywoxy.genesiss2_badges.command;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.foxywoxy.genesiss2_badges.EndFight.EndFightConfig;
import net.foxywoxy.genesiss2_badges.badge.*;
import net.foxywoxy.genesiss2_badges.badge.BadgeSettings.Feature;
import net.foxywoxy.genesiss2_badges.discord.DiscordConfig;
import net.foxywoxy.genesiss2_badges.discord.DiscordSync;
import net.foxywoxy.genesiss2_badges.money.MoneyHook;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

public final class DebugCommands {
    private static final List<String> KNOWN_FLAGS = List.of("had_nether_star");

    /** What to do to one player + one badge. Returns true if something changed. */
    @FunctionalInterface
    private interface BadgeAction {
        boolean apply(ServerPlayer player, Badge badge);
    }

    private DebugCommands() {}

    public static void init() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            LiteralArgumentBuilder<CommandSourceStack> badges = Commands.literal("badges")
                    .then(Commands.literal("status").executes(ctx -> status(ctx.getSource())))
                    .then(Commands.literal("enable")
                            .executes(ctx -> setFeature(ctx.getSource(), Feature.ENABLED, true)))
                    .then(Commands.literal("disable")
                            .executes(ctx -> setFeature(ctx.getSource(), Feature.ENABLED, false)))
                    .then(featureCommand())
                    .then(badgeCommand())
                    .then(listCommand())
                    .then(Commands.literal("overview").executes(ctx -> overview(ctx.getSource())))
                    .then(actionCommand("award", (p, b) -> {
                        boolean had = BadgeData.has(p, b);
                        Badges.award(p, b);                       // full pipeline, obeys the switches
                        return !had && BadgeData.has(p, b);
                    }))
                    .then(actionCommand("grant", BadgeData::grant))   // raw data only
                    .then(actionCommand("revoke", BadgeData::revoke))
                    .then(resetCommand())
                    .then(flagCommand())
                    .then(earnedCommand())
                    .then(payoutCommand())
                    .then(scanCommand())
                    .then(discordCommand())
                    .then(completionCommand())
                    .then(dragonCommand())
                    .then(Commands.literal("settings")
                            .then(Commands.literal("reset").executes(ctx -> settingsReset(ctx.getSource()))))
                    .then(Commands.literal("reload").executes(ctx -> reload(ctx.getSource())));

            dispatcher.register(Commands.literal("genesis")
                    .then(Commands.literal("debug")
                            .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                            .then(badges)));
        });
    }

    // ================= argument helpers =================

    private static RequiredArgumentBuilder<CommandSourceStack, String> badgeArg(boolean allowAll) {
        return Commands.argument("badge", StringArgumentType.word())
                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                        Stream.concat(allowAll ? Stream.of("all") : Stream.<String>empty(),
                                Arrays.stream(Badge.values()).map(b -> b.id)), builder));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> flagArg() {
        return Commands.argument("flag", StringArgumentType.word())
                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(KNOWN_FLAGS.stream(), builder));
    }

    /** "all" -> every badge, otherwise one badge, or null if the id is unknown. */
    private static List<Badge> resolve(String id) {
        if (id.equalsIgnoreCase("all")) return List.of(Badge.values());
        Badge b = Badge.byId(id.toLowerCase());
        return b == null ? null : List.of(b);
    }

    // ================= feedback helpers =================

    private static void line(CommandSourceStack s, Component c) {
        s.sendSuccess(() -> c, false);
    }

    private static void ok(CommandSourceStack s, String msg) {
        line(s, Component.literal(msg));
    }

    /** Same, but also logged to ops so changes leave a trail. */
    private static void admin(CommandSourceStack s, String msg) {
        s.sendSuccess(() -> Component.literal(msg), true);
    }

    private static int fail(CommandSourceStack s, String msg) {
        s.sendFailure(Component.literal(msg));
        return 0;
    }

    private static Component gray(String text) {
        return Component.literal(text).withStyle(ChatFormatting.GRAY);
    }

    private static Component onOff(boolean on) {
        return Component.literal(on ? "ON" : "OFF").withStyle(on ? ChatFormatting.GREEN : ChatFormatting.RED);
    }

    // ================= switches =================

    private static LiteralArgumentBuilder<CommandSourceStack> featureCommand() {
        return Commands.literal("feature")
                .then(Commands.argument("feature", StringArgumentType.word())
                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                                Arrays.stream(Feature.values()).map(f -> f.key), builder))
                        .executes(ctx -> toggleFeature(ctx.getSource(),
                                StringArgumentType.getString(ctx, "feature"), null))      // no value = flip
                        .then(Commands.argument("value", BoolArgumentType.bool())
                                .executes(ctx -> toggleFeature(ctx.getSource(),
                                        StringArgumentType.getString(ctx, "feature"),
                                        BoolArgumentType.getBool(ctx, "value")))));
    }

    private static int toggleFeature(CommandSourceStack s, String key, Boolean value) {
        Feature f = Feature.byKey(key);
        if (f == null) return fail(s, "Unknown feature: " + key);
        return setFeature(s, f, value == null ? !BadgeSettings.on(f) : value);
    }

    private static int setFeature(CommandSourceStack s, Feature f, boolean value) {
        BadgeSettings.set(f, value);
        admin(s, f.key + " is now " + (value ? "ON" : "OFF"));
        return 1;
    }

    private static int status(CommandSourceStack s) {
        line(s, Component.literal("=== GenesisS2 Badges ===").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        for (Feature f : Feature.values()) {
            line(s, gray(" " + f.key + ": ").copy().append(onOff(BadgeSettings.on(f)))
                    .append(Component.literal("  " + f.description).withStyle(ChatFormatting.DARK_GRAY)));
        }
        List<String> disabled = BadgeSettings.disabledBadges();
        ok(s, "Disabled badges: " + (disabled.isEmpty() ? "none" : String.join(", ", disabled)));
        ok(s, "End fight: " + (EndFightConfig.armed() ? "ARMED (" + EndFightConfig.mode() + ")" : "not armed")
                + " | dual egg " + (EndFightConfig.dualEgg() ? "ON" : "OFF"));
        ok(s, "Discord: " + (DiscordConfig.configured() ? "configured -> " + DiscordConfig.botUrl() : "NOT configured"));
        ok(s, "Completion: " + CompletionTracker.count() + "/" + DiscordConfig.completionLimit() + " finishers");
        ok(s, "Money mod: " + (FabricLoader.getInstance().isModLoaded("genesiss2money") ? "found" : "not found"));
        ok(s, "Badges defined: " + Badge.values().length
                + " | online players: " + s.getServer().getPlayerList().getPlayerCount());
        return 1;
    }

    private static int settingsReset(CommandSourceStack s) {
        BadgeSettings.resetAll();
        admin(s, "All switches, disabled badges and reward overrides are back to defaults");
        return 1;
    }

    private static int reload(CommandSourceStack s) {
        BadgeSettings.load();
        EndFightConfig.load();
        DiscordConfig.load();
        CompletionTracker.load();
        admin(s, "Reloaded all badge config files from disk");
        return 1;
    }

    // ================= per-badge =================

    private static LiteralArgumentBuilder<CommandSourceStack> badgeCommand() {
        return Commands.literal("badge")
                .then(Commands.literal("list").executes(ctx -> badgeList(ctx.getSource())))
                .then(Commands.literal("enable")
                        .then(badgeArg(false).executes(ctx -> setBadgeEnabled(ctx.getSource(),
                                StringArgumentType.getString(ctx, "badge"), true))))
                .then(Commands.literal("disable")
                        .then(badgeArg(false).executes(ctx -> setBadgeEnabled(ctx.getSource(),
                                StringArgumentType.getString(ctx, "badge"), false))))
                .then(Commands.literal("reward")
                        .then(badgeArg(false)
                                .executes(ctx -> showReward(ctx.getSource(),
                                        StringArgumentType.getString(ctx, "badge")))
                                .then(Commands.literal("reset")
                                        .executes(ctx -> clearReward(ctx.getSource(),
                                                StringArgumentType.getString(ctx, "badge"))))
                                .then(Commands.argument("cents", LongArgumentType.longArg(0))
                                        .executes(ctx -> setReward(ctx.getSource(),
                                                StringArgumentType.getString(ctx, "badge"),
                                                LongArgumentType.getLong(ctx, "cents"))))));
    }

    private static int badgeList(CommandSourceStack s) {
        Set<String> excluded = DiscordConfig.excluded();
        for (Badge b : Badge.values()) {
            String reward = MoneyHook.fmt(BadgeSettings.reward(b)) + (BadgeSettings.hasRewardOverride(b) ? "*" : "");
            line(s, Component.literal(" " + b.id + " ").withStyle(ChatFormatting.WHITE)
                    .append(onOff(BadgeSettings.badgeEnabled(b)))
                    .append(gray("  reward " + reward
                            + (excluded.contains(b.id) ? "  (not required for completion)" : ""))));
        }
        ok(s, "* = reward overridden from the default");
        return Badge.values().length;
    }

    private static int setBadgeEnabled(CommandSourceStack s, String id, boolean enabled) {
        Badge b = Badge.byId(id);
        if (b == null) return fail(s, "Unknown badge: " + id);
        BadgeSettings.setBadgeEnabled(b, enabled);
        admin(s, b.id + " is now " + (enabled ? "enabled" : "DISABLED (nobody can earn it)"));
        return 1;
    }

    private static int showReward(CommandSourceStack s, String id) {
        Badge b = Badge.byId(id);
        if (b == null) return fail(s, "Unknown badge: " + id);
        ok(s, b.id + " pays " + MoneyHook.fmt(BadgeSettings.reward(b))
                + " (default " + MoneyHook.fmt(b.rewardCents) + ")");
        return 1;
    }

    private static int setReward(CommandSourceStack s, String id, long cents) {
        Badge b = Badge.byId(id);
        if (b == null) return fail(s, "Unknown badge: " + id);
        BadgeSettings.setReward(b, cents);
        admin(s, b.id + " now pays " + MoneyHook.fmt(cents));
        return 1;
    }

    private static int clearReward(CommandSourceStack s, String id) {
        Badge b = Badge.byId(id);
        if (b == null) return fail(s, "Unknown badge: " + id);
        BadgeSettings.clearReward(b);
        admin(s, b.id + " is back to its default " + MoneyHook.fmt(b.rewardCents));
        return 1;
    }

    // ================= player data =================

    private static LiteralArgumentBuilder<CommandSourceStack> listCommand() {
        return Commands.literal("list")
                .then(Commands.argument("player", EntityArgument.player())
                        .executes(ctx -> list(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"))));
    }

    private static int list(CommandSourceStack s, ServerPlayer p) {
        List<String> owned = BadgeData.all(p);
        List<String> missing = Arrays.stream(Badge.values()).map(b -> b.id).filter(id -> !owned.contains(id)).toList();
        ok(s, "--- " + p.getName().getString() + " ---");
        ok(s, "Has (" + owned.size() + "/" + Badge.values().length + "): " + (owned.isEmpty() ? "none" : String.join(", ", owned)));
        ok(s, "Missing: " + (missing.isEmpty() ? "none" : String.join(", ", missing)));
        ok(s, "Flags: " + BadgeData.flags(p));
        ok(s, "Earned: " + MoneyHook.fmt(BadgeData.earned(p)));
        return 1;
    }

    private static int overview(CommandSourceStack s) {
        for (ServerPlayer p : s.getServer().getPlayerList().getPlayers()) {
            ok(s, " " + p.getName().getString() + ": " + BadgeData.all(p).size() + "/" + Badge.values().length
                    + " badges, earned " + MoneyHook.fmt(BadgeData.earned(p)));
        }
        return 1;
    }

    /** award / grant / revoke all share this shape: <targets> <badge|all>. */
    private static LiteralArgumentBuilder<CommandSourceStack> actionCommand(String verb, BadgeAction action) {
        return Commands.literal(verb)
                .then(Commands.argument("targets", EntityArgument.players())
                        .then(badgeArg(true).executes(ctx -> runAction(ctx.getSource(), verb,
                                EntityArgument.getPlayers(ctx, "targets"),
                                StringArgumentType.getString(ctx, "badge"), action))));
    }

    private static int runAction(CommandSourceStack s, String verb, Collection<ServerPlayer> targets,
                                 String id, BadgeAction action) {
        List<Badge> badges = resolve(id);
        if (badges == null) return fail(s, "Unknown badge: " + id + " (use a badge id or 'all')");

        int changed = 0;
        for (ServerPlayer p : targets) {
            for (Badge b : badges) {
                if (action.apply(p, b)) changed++;
            }
        }
        if (verb.equals("revoke") && BadgeSettings.on(Feature.DISCORD)) targets.forEach(DiscordSync::sync);

        final int total = changed;
        admin(s, verb + ": changed " + total + " badge(s) across " + targets.size() + " player(s)");
        if (verb.equals("award") && total == 0 && !BadgeSettings.on(Feature.ENABLED)) {
            ok(s, "Badges are disabled, so nothing was awarded. Use 'grant' to bypass the switches.");
        }
        return changed;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> resetCommand() {
        return Commands.literal("reset")
                .executes(ctx -> reset(ctx.getSource(), List.of(ctx.getSource().getPlayerOrException())))
                .then(Commands.argument("targets", EntityArgument.players())
                        .executes(ctx -> reset(ctx.getSource(), EntityArgument.getPlayers(ctx, "targets"))));
    }

    private static int reset(CommandSourceStack s, Collection<ServerPlayer> targets) {
        for (ServerPlayer p : targets) {
            BadgeData.reset(p);
            if (BadgeSettings.on(Feature.DISCORD)) DiscordSync.sync(p);
        }
        admin(s, "Reset badges, flags and earnings for " + targets.size() + " player(s)");
        return targets.size();
    }

    private static LiteralArgumentBuilder<CommandSourceStack> flagCommand() {
        return Commands.literal("flag")
                .then(Commands.literal("list")
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> {
                                    ServerPlayer p = EntityArgument.getPlayer(ctx, "player");
                                    ok(ctx.getSource(), p.getName().getString() + " flags: " + BadgeData.flags(p));
                                    return 1;
                                })))
                .then(Commands.literal("set")
                        .then(Commands.argument("targets", EntityArgument.players())
                                .then(flagArg().executes(ctx -> editFlag(ctx.getSource(),
                                        EntityArgument.getPlayers(ctx, "targets"),
                                        StringArgumentType.getString(ctx, "flag"), true)))))
                .then(Commands.literal("clear")
                        .then(Commands.argument("targets", EntityArgument.players())
                                .then(flagArg().executes(ctx -> editFlag(ctx.getSource(),
                                        EntityArgument.getPlayers(ctx, "targets"),
                                        StringArgumentType.getString(ctx, "flag"), false)))));
    }

    private static int editFlag(CommandSourceStack s, Collection<ServerPlayer> targets, String flag, boolean set) {
        for (ServerPlayer p : targets) {
            if (set) BadgeData.setFlag(p, flag);
            else BadgeData.clearFlag(p, flag);
        }
        admin(s, (set ? "Set" : "Cleared") + " flag '" + flag + "' for " + targets.size() + " player(s)");
        return targets.size();
    }

    private static LiteralArgumentBuilder<CommandSourceStack> earnedCommand() {
        return Commands.literal("earned")
                .then(Commands.literal("set")
                        .then(Commands.argument("targets", EntityArgument.players())
                                .then(Commands.argument("cents", LongArgumentType.longArg(0))
                                        .executes(ctx -> earned(ctx.getSource(),
                                                EntityArgument.getPlayers(ctx, "targets"),
                                                LongArgumentType.getLong(ctx, "cents"), false)))))
                .then(Commands.literal("add")
                        .then(Commands.argument("targets", EntityArgument.players())
                                .then(Commands.argument("cents", LongArgumentType.longArg(0))
                                        .executes(ctx -> earned(ctx.getSource(),
                                                EntityArgument.getPlayers(ctx, "targets"),
                                                LongArgumentType.getLong(ctx, "cents"), true)))));
    }

    /** Edits the "earned from badges" stat only. No money is paid. */
    private static int earned(CommandSourceStack s, Collection<ServerPlayer> targets, long cents, boolean add) {
        for (ServerPlayer p : targets) {
            BadgeData.setEarned(p, add ? BadgeData.earned(p) + cents : cents);
        }
        admin(s, "Earned stat " + (add ? "increased by " : "set to ") + MoneyHook.fmt(cents)
                + " for " + targets.size() + " player(s) (no money paid)");
        return targets.size();
    }

    private static LiteralArgumentBuilder<CommandSourceStack> payoutCommand() {
        return Commands.literal("payout")
                .then(Commands.argument("targets", EntityArgument.players())
                        .then(badgeArg(true).executes(ctx -> payout(ctx.getSource(),
                                EntityArgument.getPlayers(ctx, "targets"),
                                StringArgumentType.getString(ctx, "badge")))));
    }

    /** Pays the reward again without touching the badge, e.g. to fix a missed payout. */
    private static int payout(CommandSourceStack s, Collection<ServerPlayer> targets, String id) {
        List<Badge> badges = resolve(id);
        if (badges == null) return fail(s, "Unknown badge: " + id);

        int paid = 0;
        for (ServerPlayer p : targets) {
            for (Badge b : badges) {
                long cents = BadgeSettings.reward(b);
                if (MoneyHook.pay(p, cents)) {
                    BadgeData.addEarned(p, cents);
                    paid++;
                }
            }
        }
        if (paid == 0) return fail(s, "Nothing was paid. Is the Money mod installed?");
        final int total = paid;
        admin(s, "Paid " + total + " reward(s)");
        return paid;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> scanCommand() {
        return Commands.literal("scan")
                .then(Commands.argument("targets", EntityArgument.players())
                        .executes(ctx -> {
                            Collection<ServerPlayer> targets = EntityArgument.getPlayers(ctx, "targets");
                            for (ServerPlayer p : targets) BadgeScanner.scan(p);   // ignores the scanner switch
                            ok(ctx.getSource(), "Ran the inventory scan for " + targets.size() + " player(s)");
                            return targets.size();
                        }));
    }

    // ================= discord =================

    private static LiteralArgumentBuilder<CommandSourceStack> discordCommand() {
        return Commands.literal("discord")
                .then(Commands.literal("status").executes(ctx -> {
                    CommandSourceStack s = ctx.getSource();
                    ok(s, "Configured: " + DiscordConfig.configured()
                            + (DiscordConfig.configured() ? "" : " (secret is still 'change-me')"));
                    ok(s, "Bot URL: " + DiscordConfig.botUrl());
                    ok(s, "Completion limit: " + DiscordConfig.completionLimit());
                    ok(s, "Not required for completion: " + DiscordConfig.excluded());
                    return 1;
                }))
                .then(Commands.literal("sync")
                        .then(Commands.argument("targets", EntityArgument.players())
                                .executes(ctx -> syncPlayers(ctx.getSource(),
                                        EntityArgument.getPlayers(ctx, "targets")))))
                .then(Commands.literal("syncall")
                        .executes(ctx -> syncPlayers(ctx.getSource(),
                                ctx.getSource().getServer().getPlayerList().getPlayers())));
    }

    private static int syncPlayers(CommandSourceStack s, Collection<ServerPlayer> targets) {
        if (!DiscordConfig.configured()) return fail(s, "Discord isn't configured (secret is still 'change-me').");
        for (ServerPlayer p : targets) DiscordSync.sync(p);
        ok(s, "Sent badge lists for " + targets.size() + " player(s). Check the server log for bot errors.");
        return targets.size();
    }

    // ================= completion =================

    private static LiteralArgumentBuilder<CommandSourceStack> completionCommand() {
        return Commands.literal("completion")
                .then(Commands.literal("list").executes(ctx -> {
                    List<String> rows = CompletionTracker.describe();
                    if (rows.isEmpty()) ok(ctx.getSource(), "Nobody has collected every badge yet");
                    rows.forEach(r -> ok(ctx.getSource(), r));
                    return rows.size();
                }))
                .then(Commands.literal("check")
                        .then(Commands.argument("targets", EntityArgument.players())
                                .executes(ctx -> {
                                    Collection<ServerPlayer> targets = EntityArgument.getPlayers(ctx, "targets");
                                    for (ServerPlayer p : targets) CompletionTracker.check(p);
                                    ok(ctx.getSource(), "Re-checked completion for " + targets.size() + " player(s)");
                                    return targets.size();
                                })))
                .then(Commands.literal("remove")
                        .then(Commands.argument("name", StringArgumentType.word())
                                .executes(ctx -> {
                                    String name = StringArgumentType.getString(ctx, "name");
                                    if (!CompletionTracker.remove(name)) return fail(ctx.getSource(), "Not on the list: " + name);
                                    admin(ctx.getSource(), "Removed " + name + " from the finishers (ranks renumbered; the bot is NOT told)");
                                    return 1;
                                })))
                .then(Commands.literal("clear").executes(ctx -> {
                    CompletionTracker.clear();
                    admin(ctx.getSource(), "Cleared the finishers list");
                    return 1;
                }))
                .then(Commands.literal("limit")
                        .then(Commands.argument("amount", IntegerArgumentType.integer(0))
                                .executes(ctx -> {
                                    int amount = IntegerArgumentType.getInteger(ctx, "amount");
                                    DiscordConfig.setCompletionLimit(amount);
                                    admin(ctx.getSource(), "Completion limit is now " + amount);
                                    return 1;
                                })));
    }

    // ================= dragon =================

    private static LiteralArgumentBuilder<CommandSourceStack> dragonCommand() {
        return Commands.literal("dragon")
                .then(Commands.literal("board").executes(ctx -> {
                    int shown = BadgeTriggers.printLive(ctx.getSource().getServer());
                    if (shown == 0) ok(ctx.getSource(), "No dragon damage is being tracked right now");
                    return shown;
                }))
                .then(Commands.literal("clear").executes(ctx -> {
                    BadgeTriggers.clearDamage();
                    admin(ctx.getSource(), "Cleared all tracked dragon damage");
                    return 1;
                }))
                .then(Commands.literal("status").executes(ctx -> {
                    ok(ctx.getSource(), "Dragons tracked: " + BadgeTriggers.trackedDragons()
                            + " | end fight " + (EndFightConfig.armed() ? "ARMED (" + EndFightConfig.mode() + ")" : "not armed")
                            + " | dual egg " + (EndFightConfig.dualEgg() ? "ON" : "OFF"));
                    return 1;
                }));
    }
}