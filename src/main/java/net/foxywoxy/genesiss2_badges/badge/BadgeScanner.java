package net.foxywoxy.genesiss2_badges.badge;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.scores.PlayerTeam;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import java.util.ArrayList;
import java.util.List;

public final class BadgeScanner {
    private static final int INTERVAL_TICKS = 20;            // 20 ticks = 1 second
    private static final String FLAG_NETHER_STAR = "had_nether_star";
    private static final Map<UUID, Integer> LAST_BEACONS = new HashMap<>();

    private BadgeScanner() {}

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (!BadgeSettings.on(BadgeSettings.Feature.SCANNER)) return;      // NEW
            if (server.getTickCount() % INTERVAL_TICKS != 0) return;
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                scan(player);
            }
        });
    }

    public  static void scan(ServerPlayer player) {
        // Everything the player carries or wears
        List<ItemStack> stacks = new ArrayList<>();
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            stacks.add(inv.getItem(i));
        }
        stacks.add(player.getItemBySlot(EquipmentSlot.HEAD));
        stacks.add(player.getItemBySlot(EquipmentSlot.CHEST));
        stacks.add(player.getItemBySlot(EquipmentSlot.LEGS));
        stacks.add(player.getItemBySlot(EquipmentSlot.FEET));

        boolean netherStar = false,
                witherRose = false,
                helmet = false, chest = false,
                legs = false, boots = false;

        int beaconCount = 0;
        for (ItemStack s : stacks) {
            if (s.isEmpty()) continue;
            if (s.is(Items.NETHER_STAR)) netherStar = true;
            else if (s.is(Items.BEACON)) beaconCount += s.getCount();
            else if (s.is(Items.WITHER_ROSE)) witherRose = true;
            else if (s.is(Items.NETHERITE_HELMET)) helmet = true;
            else if (s.is(Items.NETHERITE_CHESTPLATE)) chest = true;
            else if (s.is(Items.NETHERITE_LEGGINGS)) legs = true;
            else if (s.is(Items.NETHERITE_BOOTS)) boots = true;
        }

        if (witherRose) Badges.award(player, Badge.WITHERING);
        if (helmet && chest && legs && boots) Badges.award(player, Badge.DARK_KNIGHT);

        // Beaconeater: star first, THEN a new beacon
        boolean hadStarBefore = BadgeData.hasFlag(player, FLAG_NETHER_STAR); // read BEFORE this scan updates it
        int lastBeacons = LAST_BEACONS.getOrDefault(player.getUUID(), beaconCount);

        if (hadStarBefore && beaconCount > lastBeacons) {
            Badges.award(player, Badge.BEACONEATER);
        }

        LAST_BEACONS.put(player.getUUID(), beaconCount);
        if (netherStar) BadgeData.setFlag(player, FLAG_NETHER_STAR);

        // Bonded: scoreboard team with you + 3 others
        if (player.getTeam() instanceof PlayerTeam team && team.getPlayers().size() >= 4) {
            Badges.award(player, Badge.BONDED);
        }
    }
}