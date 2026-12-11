package net.foxywoxy.genesiss2_badges.badge;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

public final class Badges {
    private Badges() {}

    public static void award(ServerPlayer player, Badge badge) {
        if (!BadgeData.grant(player, badge)) return; // already had it

        player.playSound(SoundEvents.PLAYER_LEVELUP, 1.0f, 1.0f);
        player.level().getServer().getPlayerList().broadcastSystemMessage(
                Component.literal(player.getName().getString() + " earned the badge ")
                        .append(Component.literal(badge.displayName).withStyle(ChatFormatting.GOLD)),
                false);
        // Steps 5 and 7 plug in here: money reward + telling Discord
    }
}