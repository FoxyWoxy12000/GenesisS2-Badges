package net.foxywoxy.genesiss2_badges.badge;

import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.foxywoxy.genesiss2_badges.GenesisS2Badges;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

public final class LootBadges {
    private LootBadges() {}

    public static void init() {
        // Pigstep + Heavy Core: awarded when the loot roll happens, to the player it was rolled for
        LootTableEvents.MODIFY_DROPS.register((table, context, drops) -> {
            Entity who = context.getOptionalParameter(LootContextParams.THIS_ENTITY);

            for (ItemStack drop : drops) {
                boolean pigstep = drop.is(Items.MUSIC_DISC_PIGSTEP);
                boolean core = drop.is(Items.HEAVY_CORE);
                if (!pigstep && !core) continue;

                if (!(who instanceof ServerPlayer player)) {
                    GenesisS2Badges.LOGGER.warn("{} was rolled with no player in the loot context, no badge",
                            drop.getItem());
                    continue;
                }
                Badges.award(player, pigstep ? Badge.OINK_OINK : Badge.UNSEALED);
            }
        });

        // Elytra: awarded when you punch it out of an End City item frame
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (player instanceof ServerPlayer sp
                    && sp.level() instanceof ServerLevel serverLevel
                    && entity instanceof ItemFrame frame
                    && frame.getItem().is(Items.ELYTRA)
                    && isInEndCity(serverLevel, frame.blockPosition())) {
                Badges.award(sp, Badge.H1GHSKY1);
            }
            return InteractionResult.PASS;   // never cancel the punch itself
        });
    }

    private static boolean isInEndCity(ServerLevel level, BlockPos pos) {
        return level.structureManager().getStructureWithPieceAt(pos, BuiltinStructures.END_CITY).isValid();
    }
}