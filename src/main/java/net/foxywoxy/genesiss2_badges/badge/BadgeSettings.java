package net.foxywoxy.genesiss2_badges.badge;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import net.fabricmc.loader.api.FabricLoader;
import net.foxywoxy.genesiss2_badges.GenesisS2Badges;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class BadgeSettings {
    public enum Feature {
        ENABLED("enabled", true, "Master switch. OFF = nobody earns any badge"),
        REWARDS("rewards", true, "Money payouts for new badges"),
        ANNOUNCE("announce", true, "Chat broadcast when a badge is earned"),
        SOUND("sound", true, "Level-up sound when a badge is earned"),
        DISCORD("discord", true, "Sending badge data to the Discord bot"),
        COMPLETION("completion", true, "Tracking who collected every badge"),
        SCANNER("scanner", true, "Inventory scanner (wither rose, netherite, beacon, bonded)"),
        LOOT("loot", true, "Loot + item-frame triggers (pigstep, heavy core, elytra)"),
        VERBOSE("verbose", false, "Extra log lines explaining every decision");

        public final String key;
        public final boolean defaultOn;
        public final String description;

        Feature(String key, boolean defaultOn, String description) {
            this.key = key;
            this.defaultOn = defaultOn;
            this.description = description;
        }

        public static Feature byKey(String key) {
            for (Feature f : values()) {
                if (f.key.equalsIgnoreCase(key)) return f;
            }
            return null;
        }
    }

    private static class Data {
        Map<String, Boolean> features = new LinkedHashMap<>();
        List<String> disabled_badges = new ArrayList<>();
        Map<String, Long> reward_overrides = new LinkedHashMap<>();
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
            .resolve("genesiss2_badges_settings.json");
    private static Data data = new Data();

    private BadgeSettings() {}

    public static void load() {
        if (!Files.exists(FILE)) {
            save();
            return;
        }
        try (Reader reader = Files.newBufferedReader(FILE)) {
            Data loaded = GSON.fromJson(reader, Data.class);
            if (loaded != null) data = loaded;
        } catch (IOException | JsonParseException e) {
            GenesisS2Badges.LOGGER.warn("Couldn't read genesiss2_badges_settings.json, using defaults", e);
        }
    }

    private static void save() {
        try (Writer writer = Files.newBufferedWriter(FILE)) {
            GSON.toJson(data, writer);
        } catch (IOException e) {
            GenesisS2Badges.LOGGER.warn("Couldn't save genesiss2_badges_settings.json", e);
        }
    }

    // ---- feature switches ----
    public static boolean on(Feature f) {
        return data.features.getOrDefault(f.key, f.defaultOn);
    }

    public static void set(Feature f, boolean value) {
        data.features.put(f.key, value);
        save();
    }

    // ---- per-badge switches ----
    public static boolean badgeEnabled(Badge badge) {
        return !data.disabled_badges.contains(badge.id);
    }

    public static void setBadgeEnabled(Badge badge, boolean enabled) {
        data.disabled_badges.remove(badge.id);
        if (!enabled) data.disabled_badges.add(badge.id);
        save();
    }

    public static List<String> disabledBadges() {
        return new ArrayList<>(data.disabled_badges);
    }

    // ---- reward overrides (falls back to the number in Badge.java) ----
    public static long reward(Badge badge) {
        return data.reward_overrides.getOrDefault(badge.id, badge.rewardCents);
    }

    public static boolean hasRewardOverride(Badge badge) {
        return data.reward_overrides.containsKey(badge.id);
    }

    public static void setReward(Badge badge, long cents) {
        data.reward_overrides.put(badge.id, cents);
        save();
    }

    public static void clearReward(Badge badge) {
        data.reward_overrides.remove(badge.id);
        save();
    }

    public static void resetAll() {
        data = new Data();
        save();
    }

    /** Logs only when the "verbose" feature is ON. */
    public static void debug(String message, Object... args) {
        if (on(Feature.VERBOSE)) GenesisS2Badges.LOGGER.info("[debug] " + message, args);
    }
}