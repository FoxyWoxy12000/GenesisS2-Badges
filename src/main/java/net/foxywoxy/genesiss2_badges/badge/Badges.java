package net.foxywoxy.genesiss2_badges.badge;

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
        if (!BadgeData.grant(player, badge)) return;

        if (MoneyHook.pay(player, badge.rewardCents)) {
            BadgeData.addEarned(player, badge.rewardCents);
            player.displayClientMessage(Component.literal("Badge reward: ")
                    .append(Component.literal(MoneyHook.fmt(badge.rewardCents)).withStyle(ChatFormatting.GOLD)), false);
        }

        player.level().playSound(null, player.blockPosition(),
                SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, 1.0F);
        player.level().getServer().getPlayerList().broadcastSystemMessage(
                Component.literal(player.getName().getString() + " earned the badge ")
                        .append(Component.literal(badge.displayName).withStyle(ChatFormatting.GOLD)),
                false);
        DiscordSync.sync(player);
        CompletionTracker.check(player);
    }
}