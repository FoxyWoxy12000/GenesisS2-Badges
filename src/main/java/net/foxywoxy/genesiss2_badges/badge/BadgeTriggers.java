package net.foxywoxy.genesiss2_badges.badge;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;

public final class BadgeTriggers {
    private BadgeTriggers() {}

    public static void init() {
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity.getType() == EntityType.ENDER_DRAGON
                    && entity.level() instanceof ServerLevel level) {
                for (ServerPlayer player : level.players()) {
                    Badges.award(player, Badge.DRAGON_SLAYR);
                }
            }
        });
    }
}