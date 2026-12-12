package net.foxywoxy.genesiss2_badges.discord;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.foxywoxy.genesiss2_badges.GenesisS2Badges;
import net.foxywoxy.genesiss2_badges.badge.BadgeData;
import net.foxywoxy.genesiss2_badges.badge.CompletionTracker;
import net.minecraft.server.level.ServerPlayer;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public final class DiscordSync {
    private static final HttpClient HTTP = HttpClient.newHttpClient();

    private DiscordSync() {}

    public static void init() {
        // Re-sync on join so the bot self-heals if it missed anything while offline
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayer player = handler.getPlayer();
            sync(player);
            CompletionTracker.check(player);
        });
    }

    /** Sends this player's full badge list. Safe to call as often as you like. */
    public static void sync(ServerPlayer player) {
        if (!DiscordConfig.configured()) return;

        JsonArray badges = new JsonArray();
        for (String id : BadgeData.all(player)) badges.add(id);

        JsonObject body = base(player);
        body.add("badges", badges);
        post("/sync", body);
    }

    public static void sendCompletion(ServerPlayer player, int rank) {
        if (!DiscordConfig.configured()) return;
        JsonObject body = base(player);
        body.addProperty("rank", rank);
        post("/completion", body);
    }

    private static JsonObject base(ServerPlayer player) {
        JsonObject body = new JsonObject();
        body.addProperty("uuid", player.getUUID().toString().replace("-", ""));
        body.addProperty("name", player.getName().getString());
        return body;
    }

    private static void post(String path, JsonObject body) {
        HttpRequest request;
        try {
            request = HttpRequest.newBuilder(URI.create(DiscordConfig.botUrl() + path))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + DiscordConfig.secret())
                    .timeout(Duration.ofSeconds(5))
                    .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
                    .build();
        } catch (IllegalArgumentException e) {
            GenesisS2Badges.LOGGER.warn("Bad bot_url in genesiss2_badges_discord.json", e);
            return;
        }

        HTTP.sendAsync(request, HttpResponse.BodyHandlers.discarding())
                .thenAccept(r -> {
                    if (r.statusCode() >= 300) {
                        GenesisS2Badges.LOGGER.warn("Discord bot answered {} for {}", r.statusCode(), path);
                    }
                })
                .exceptionally(e -> {
                    GenesisS2Badges.LOGGER.warn("Discord bot unreachable: {}", e.getMessage());
                    return null;
                });
    }
}