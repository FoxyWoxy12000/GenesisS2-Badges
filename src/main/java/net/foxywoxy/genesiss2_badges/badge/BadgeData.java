package net.foxywoxy.genesiss2_badges.badge;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.foxywoxy.genesiss2_badges.GenesisS2Badges;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

public final class BadgeData {
    private static final AttachmentType<List<String>> BADGES = AttachmentRegistry.create(
            GenesisS2Badges.id("badges"),
            builder -> builder.persistent(Codec.STRING.listOf()).copyOnDeath());

    private static final AttachmentType<List<String>> FLAGS = AttachmentRegistry.create(
            GenesisS2Badges.id("flags"),
            builder -> builder.persistent(Codec.STRING.listOf()).copyOnDeath());

    private BadgeData() {}

    public static void init() {}

    public static List<String> all(ServerPlayer player) {
        return player.getAttachedOrElse(BADGES, List.of());
    }

    public static boolean has(ServerPlayer player, Badge badge) {
        return all(player).contains(badge.id);
    }

    /** @return true only if the badge is new for this player */
    public static boolean grant(ServerPlayer player, Badge badge) {
        return addTo(player, BADGES, badge.id);
    }

    public static boolean hasFlag(ServerPlayer player, String flag) {
        return player.getAttachedOrElse(FLAGS, List.of()).contains(flag);
    }

    public static void setFlag(ServerPlayer player, String flag) {
        addTo(player, FLAGS, flag);
    }

    // One helper for both lists: copy, add, save (saved lists are immutable)
    private static boolean addTo(ServerPlayer player, AttachmentType<List<String>> type, String value) {
        List<String> current = player.getAttachedOrElse(type, List.of());
        if (current.contains(value)) return false;

        List<String> next = new ArrayList<>(current);
        next.add(value);
        player.setAttached(type, next);
        return true;
    }

    private static final AttachmentType<Long> EARNED = AttachmentRegistry.create(
            GenesisS2Badges.id("earned"),
            builder -> builder.persistent(Codec.LONG).copyOnDeath());

    public static long earned(ServerPlayer player) {
        return player.getAttachedOrElse(EARNED, 0L);
    }

    public static void addEarned(ServerPlayer player, long cents) {
        player.setAttached(EARNED, earned(player) + cents);
    }

    /** Admin/testing: wipe everything this mod saved on the player. */
    public static void reset(ServerPlayer player) {
        player.removeAttached(BADGES);
        player.removeAttached(FLAGS);
        player.removeAttached(EARNED);
    }

    public static boolean revoke(ServerPlayer player, Badge badge) {
        return removeFrom(player, BADGES, badge.id);
    }

    public static List<String> flags(ServerPlayer player) {
        return player.getAttachedOrElse(FLAGS, List.of());
    }

    public static boolean clearFlag(ServerPlayer player, String flag) {
        return removeFrom(player, FLAGS, flag);
    }

    public static void setEarned(ServerPlayer player, long cents) {
        player.setAttached(EARNED, Math.max(0, cents));
    }

    private static boolean removeFrom(ServerPlayer player, AttachmentType<List<String>> type, String value) {
        List<String> current = player.getAttachedOrElse(type, List.of());
        if (!current.contains(value)) return false;

        List<String> next = new ArrayList<>(current);
        next.remove(value);
        player.setAttached(type, next);
        return true;
    }
}