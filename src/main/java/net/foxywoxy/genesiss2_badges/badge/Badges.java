package net.foxywoxy.genesiss2_badges.badge;

import net.foxywoxy.genesiss2_badges.badge.BadgeSettings.Feature;
import net.foxywoxy.genesiss2_badges.discord.DiscordSync;
import net.foxywoxy.genesiss2_badges.money.MoneyHook;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

public final class Badges {
    private Badges() {}

    public static void award(ServerPlayer player, Badge badge) {
        if (!BadgeSettings.on(Feature.ENABLED)) {
            BadgeSettings.debug("{} not awarded {}: master switch is OFF", player.getName().getString(), badge.id);
            return;
        }
        if (!BadgeSettings.badgeEnabled(badge)) {
            BadgeSettings.debug("{} not awarded {}: that badge is disabled", player.getName().getString(), badge.id);
            return;
        }
        if (!BadgeData.grant(player, badge)) return;
        BadgeSettings.debug("{} earned {}", player.getName().getString(), badge.id);

        long reward = BadgeSettings.reward(badge);
        if (BadgeSettings.on(Feature.REWARDS) && MoneyHook.pay(player, reward)) {
            BadgeData.addEarned(player, reward);
            player.displayClientMessage(Component.literal("Badge reward: ")
                    .append(Component.literal(MoneyHook.fmt(reward)).withStyle(ChatFormatting.GOLD)), false);
        }

        if (BadgeSettings.on(Feature.SOUND)) {
            player.level().playSound(null, player.blockPosition(),
                    SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, 1.0F);
        }
        if (BadgeSettings.on(Feature.ANNOUNCE)) {
            player.level().getServer().getPlayerList().broadcastSystemMessage(
                    Component.literal(player.getName().getString() + " earned the badge ")
                            .append(Component.literal(badge.displayName).withStyle(ChatFormatting.GOLD)),
                    false);
        }
        if (BadgeSettings.on(Feature.DISCORD)) DiscordSync.sync(player);
        if (BadgeSettings.on(Feature.COMPLETION)) CompletionTracker.check(player);
    }
}