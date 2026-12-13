package net.foxywoxy.genesiss2_badges.badge;

import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.foxywoxy.genesiss2_badges.GenesisS2Badges;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

public final class LootBadges {
    private LootBadges() {}

    public static void init() {
        registerLootRolls();
        registerItemFrames();
    }

    // PATH 1: loot rolls. Bastion chests (Pigstep), trial vaults (Heavy Core),
    // and Vaulted End vaults (Elytra) all pay out through loot tables.
    private static void registerLootRolls() {
        LootTableEvents.MODIFY_DROPS.register((table, context, drops) -> {
            if (!BadgeSettings.on(BadgeSettings.Feature.LOOT)) return;              // NEW
            Entity who = context.getOptionalParameter(LootContextParams.THIS_ENTITY);
            BadgeSettings.debug("Loot rolled {} for {}", drops, who);

            // For testing, uncomment to see every roll:
            // GenesisS2Badges.LOGGER.info("Loot rolled {} for {}", drops, who);

            for (ItemStack drop : drops) {
                Badge badge = badgeFor(drop);
                if (badge == null) continue;

                if (!(who instanceof ServerPlayer player)) {
                    GenesisS2Badges.LOGGER.warn("{} was rolled with no player in the loot context, no badge",
                            drop.getItem());
                    continue;
                }
                Badges.award(player, badge);
            }
        });
    }

    // PATH 2: vanilla End City ships, where the elytra sits in an item frame.
    private static void registerItemFrames() {
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (!BadgeSettings.on(BadgeSettings.Feature.LOOT)) return InteractionResult.PASS;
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

    /** Which badge, if any, does finding this item give? Add new loot badges here. */
    private static Badge badgeFor(ItemStack stack) {
        if (stack.is(Items.MUSIC_DISC_PIGSTEP)) return Badge.OINK_OINK;
        if (stack.is(Items.HEAVY_CORE)) return Badge.UNSEALED;
        if (stack.is(Items.ELYTRA)) return Badge.H1GHSKY1;
        return null;
    }

    private static boolean isInEndCity(ServerLevel level, BlockPos pos) {
        Structure endCity = level.registryAccess()
                .lookupOrThrow(Registries.STRUCTURE)
                .getValue(BuiltinStructures.END_CITY);
        return endCity != null
                && level.structureManager().getStructureWithPieceAt(pos, endCity).isValid();
    }
}