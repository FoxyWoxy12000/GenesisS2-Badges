package net.foxywoxy.genesiss2_badges.badge;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;
import net.foxywoxy.genesiss2_badges.GenesisS2Badges;
import net.foxywoxy.genesiss2_badges.discord.DiscordConfig;
import net.foxywoxy.genesiss2_badges.discord.DiscordSync;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class CompletionTracker {
    private static class Finisher {
        String uuid;
        String name;
        int rank;
        long time;
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
            .resolve("genesiss2_badges_finishers.json");
    private static List<Finisher> finishers = new ArrayList<>();

    private CompletionTracker() {}

    public static void load() {
        if (!Files.exists(FILE)) return;
        try (Reader reader = Files.newBufferedReader(FILE)) {
            List<Finisher> loaded = GSON.fromJson(reader, new TypeToken<List<Finisher>>() {}.getType());
            if (loaded != null) finishers = loaded;
        } catch (IOException | JsonParseException e) {
            GenesisS2Badges.LOGGER.warn("Couldn't read finishers file", e);
        }
    }

    private static void save() {
        try (Writer writer = Files.newBufferedWriter(FILE)) {
            GSON.toJson(finishers, writer);
        } catch (IOException e) {
            GenesisS2Badges.LOGGER.warn("Couldn't save finishers file", e);
        }
    }

    /** Call after any badge change. Records the player if they just completed everything required. */
    public static void check(ServerPlayer player) {
        if (finishers.size() >= DiscordConfig.completionLimit()) return;

        String uuid = player.getUUID().toString().replace("-", "");
        if (finishers.stream().anyMatch(f -> f.uuid.equals(uuid))) return;

        Set<String> excluded = DiscordConfig.excluded();
        for (Badge badge : Badge.values()) {
            if (excluded.contains(badge.id)) continue;
            if (!BadgeData.has(player, badge)) return;
        }

        Finisher f = new Finisher();
        f.uuid = uuid;
        f.name = player.getName().getString();
        f.rank = finishers.size() + 1;
        f.time = System.currentTimeMillis();
        finishers.add(f);
        save();

        player.level().getServer().getPlayerList().broadcastSystemMessage(
                Component.literal(f.name + " is #" + f.rank + " to collect every badge!")
                        .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD),
                false);
        DiscordSync.sendCompletion(player, f.rank);
    }

    public static int count() {
        return finishers.size();
    }

    public static List<String> describe() {
        List<String> out = new ArrayList<>();
        for (Finisher f : finishers) {
            out.add("#" + f.rank + " " + f.name + " (" + Instant.ofEpochMilli(f.time) + ")");
        }
        return out;
    }

    public static boolean remove(String name) {
        boolean removed = finishers.removeIf(f -> f.name.equalsIgnoreCase(name));
        if (removed) {
            for (int i = 0; i < finishers.size(); i++) finishers.get(i).rank = i + 1;  // close the gap
            save();
        }
        return removed;
    }

    public static void clear() {
        finishers.clear();
        save();
    }
}