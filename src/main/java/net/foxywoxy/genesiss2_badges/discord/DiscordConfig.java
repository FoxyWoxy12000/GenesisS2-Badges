package net.foxywoxy.genesiss2_badges.discord;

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
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class DiscordConfig {
    private static class Data {
        String bot_url = "http://127.0.0.1:3000";
        String shared_secret = "change-me";
        int completion_limit = 3;
        // Badge ids that do NOT need to be owned to count as "collected everything"
        List<String> completion_excluded_badges = new ArrayList<>(List.of("dragon_slayr"));
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
            .resolve("genesiss2_badges_discord.json");
    private static Data data = new Data();

    private DiscordConfig() {}

    public static void load() {
        if (!Files.exists(FILE)) {
            save();
            return;
        }
        try (Reader reader = Files.newBufferedReader(FILE)) {
            Data loaded = GSON.fromJson(reader, Data.class);
            if (loaded != null) data = loaded;
        } catch (IOException | JsonParseException e) {
            GenesisS2Badges.LOGGER.warn("Couldn't read genesiss2_badges_discord.json, using defaults", e);
        }
    }

    private static void save() {
        try (Writer writer = Files.newBufferedWriter(FILE)) {
            GSON.toJson(data, writer);
        } catch (IOException e) {
            GenesisS2Badges.LOGGER.warn("Couldn't save genesiss2_badges_discord.json", e);
        }
    }

    public static String botUrl() { return data.bot_url; }
    public static String secret() { return data.shared_secret; }
    public static int completionLimit() { return data.completion_limit; }

    /** False until you've replaced the default secret, so nothing is sent / no codes are made. */
    public static boolean configured() {
        return data.shared_secret != null && !data.shared_secret.isBlank()
                && !data.shared_secret.equals("change-me");
    }

    public static Set<String> excluded() {
        return new HashSet<>(data.completion_excluded_badges);
    }

    public static void setExcluded(String badgeId, boolean excluded) {
        data.completion_excluded_badges.remove(badgeId);
        if (excluded) data.completion_excluded_badges.add(badgeId);
        save();
    }

    public static void setCompletionLimit(int limit) {
        data.completion_limit = Math.max(0, limit);
        save();
    }
}