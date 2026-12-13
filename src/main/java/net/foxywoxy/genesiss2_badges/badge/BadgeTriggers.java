package net.foxywoxy.genesiss2_badges.badge;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.foxywoxy.genesiss2_badges.EndFight.EndFightConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class BadgeTriggers {
    private BadgeTriggers() {}

    // dragon uuid -> (player uuid -> damage dealt)
    private static final Map<UUID, Map<UUID, Float>> DAMAGE = new HashMap<>();
    // dragon uuid -> dragon health right before the latest hit
    private static final Map<UUID, Float> HEALTH_BEFORE = new HashMap<>();
    // dragon uuid -> last player who damaged it
    private static final Map<UUID, UUID> LAST_HITTER = new HashMap<>();
    // player uuid -> name (so the leaderboard works even if they log off)
    private static final Map<UUID, String> NAMES = new HashMap<>();

    private static final int EGG_DELAY_TICKS = 220;
    private record PendingEgg(ServerLevel level, int dueTick) {}
    private static final List<PendingEgg> PENDING_EGGS = new ArrayList<>();

    public static void init() {
        // Places queued eggs once their delay is up
        ServerTickEvents.END_SERVER_TICK.register(server ->
                PENDING_EGGS.removeIf(p -> {
                    if (server.getTickCount() < p.dueTick()) return false;
                    BlockPos pos = p.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, BlockPos.ZERO);
                    p.level().setBlockAndUpdate(pos, Blocks.DRAGON_EGG.defaultBlockState());
                    return true;
                }));
        // 1) Snapshot the dragon's health just before a hit
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (entity.getType() == EntityType.ENDER_DRAGON) {
                HEALTH_BEFORE.put(entity.getUUID(), entity.getHealth());
            }
            return true;
        });

        // 2) After the hit lands, credit the health that was actually lost
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamage, damageTaken, blocked) -> {
            if (entity.getType() != EntityType.ENDER_DRAGON) return;
            Float before = HEALTH_BEFORE.remove(entity.getUUID());
            if (before == null) return;
            credit(entity, source, before - entity.getHealth());
        });

        // 3) Dragon died
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity.getType() != EntityType.ENDER_DRAGON
                    || !(entity.level() instanceof ServerLevel level)) return;

            MinecraftServer server = level.getServer();
            UUID dragonId = entity.getUUID();

            // The lethal hit: credit it here in case AFTER_DAMAGE didn't run for it
            Float before = HEALTH_BEFORE.remove(dragonId);
            if (before != null) credit(entity, source, before);

            Map<UUID, Float> dealt = DAMAGE.remove(dragonId);
            UUID lastId = LAST_HITTER.remove(dragonId);
            if (dealt == null) dealt = Map.of();
            // Not an official fight: no badges, no leaderboard
            if (!EndFightConfig.armed()) {
                dealt.keySet().forEach(NAMES::remove);
                return;
            }

            // Dragon Slayr: last hit only
            ServerPlayer killer = source.getEntity() instanceof ServerPlayer p
                    ? p
                    : (lastId == null ? null : server.getPlayerList().getPlayer(lastId));
            if (killer != null) Badges.award(killer, Badge.DRAGON_SLAYR);

            // End Fight Participant: anyone who hit the dragon, plus anyone in the End
            Set<ServerPlayer> participants = new HashSet<>(level.players());
            for (UUID id : dealt.keySet()) {
                ServerPlayer p = server.getPlayerList().getPlayer(id);
                if (p != null) participants.add(p);
            }
            Badge participantBadge = EndFightConfig.participantBadge();
            for (ServerPlayer p : participants) Badges.award(p, participantBadge);

            printLeaderboard(server, dealt);
            dealt.keySet().forEach(NAMES::remove);
            if (EndFightConfig.dualEgg()) {
                PENDING_EGGS.add(new PendingEgg(level, server.getTickCount() + EGG_DELAY_TICKS));
            }
            EndFightConfig.stop();
        });
    }

    private static void credit(LivingEntity dragon, DamageSource source, float dealt) {
        if (dealt <= 0 || !(source.getEntity() instanceof ServerPlayer player)) return;
        DAMAGE.computeIfAbsent(dragon.getUUID(), k -> new HashMap<>())
                .merge(player.getUUID(), dealt, Float::sum);
        NAMES.put(player.getUUID(), player.getName().getString());
        LAST_HITTER.put(dragon.getUUID(), player.getUUID());
    }

    private static void printLeaderboard(MinecraftServer server, Map<UUID, Float> dealt) {
        if (dealt.isEmpty()) return;

        float total = 0;
        for (float f : dealt.values()) total += f;

        List<Map.Entry<UUID, Float>> sorted = new ArrayList<>(dealt.entrySet());
        sorted.sort(Map.Entry.<UUID, Float>comparingByValue().reversed());

        var players = server.getPlayerList();
        players.broadcastSystemMessage(
                Component.literal("=== Ender Dragon Damage Leaderboard ===")
                        .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD),
                false);

        int rank = 1;
        for (Map.Entry<UUID, Float> e : sorted) {
            if (rank > 10) break;
            ChatFormatting color = rank == 1 ? ChatFormatting.GOLD
                    : rank == 2 ? ChatFormatting.GRAY
                      : rank == 3 ? ChatFormatting.RED
                        : ChatFormatting.DARK_GRAY;
            int percent = Math.round(e.getValue() / total * 100f);

            players.broadcastSystemMessage(
                    Component.literal("#" + rank + " ").withStyle(color)
                            .append(Component.literal(NAMES.getOrDefault(e.getKey(), "Unknown"))
                                    .withStyle(ChatFormatting.WHITE))
                            .append(Component.literal(" - " + String.format("%.1f", e.getValue())
                                    + " HP (" + percent + "%)").withStyle(ChatFormatting.GRAY)),
                    false);
            rank++;
        }
    }
    /** Debug: print the live damage board for every dragon being tracked. */
    public static int printLive(MinecraftServer server) {
        int shown = 0;
        for (Map<UUID, Float> dealt : DAMAGE.values()) {
            if (dealt.isEmpty()) continue;
            printLeaderboard(server, dealt);
            shown++;
        }
        return shown;
    }

    /** Debug: forget all tracked damage (e.g. after a bugged fight). */
    public static void clearDamage() {
        DAMAGE.clear();
        HEALTH_BEFORE.clear();
        LAST_HITTER.clear();
        NAMES.clear();
    }

    public static int trackedDragons() {
        return DAMAGE.size();
    }
}