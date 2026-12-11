package net.foxywoxy.genesiss2_badges.badge;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.foxywoxy.genesiss2_badges.GenesisS2Badges;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

public final class BadgeData {
    private static final AttachmentType<List<String>> TYPE = AttachmentRegistry.create(
            GenesisS2Badges.id("badges"),
            builder -> builder.persistent(Codec.STRING.listOf()).copyOnDeath());

    private BadgeData() {}

    public static void init() {} // loads this class, which registers TYPE

    public static List<String> all(ServerPlayer player) {
        return player.getAttachedOrElse(TYPE, List.of());
    }

    public static boolean has(ServerPlayer player, Badge badge) {
        return all(player).contains(badge.id);
    }

    /** @return true only if the badge is new for this player */
    public static boolean grant(ServerPlayer player, Badge badge) {
        List<String> current = all(player);
        if (current.contains(badge.id)) return false;

        List<String> next = new ArrayList<>(current); // copy, never edit the saved list
        next.add(badge.id);
        player.setAttached(TYPE, next);
        return true;
    }
}