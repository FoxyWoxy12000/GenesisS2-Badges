package net.foxywoxy.genesiss2_badges;

import net.fabricmc.api.ModInitializer;
import net.foxywoxy.genesiss2_badges.EndFight.EndFightConfig;
import net.foxywoxy.genesiss2_badges.badge.BadgeData;
import net.foxywoxy.genesiss2_badges.badge.BadgeScanner;
import net.foxywoxy.genesiss2_badges.badge.BadgeTriggers;
import net.foxywoxy.genesiss2_badges.badge.LootBadges;
import net.foxywoxy.genesiss2_badges.command.BadgeCommands;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class GenesisS2Badges implements ModInitializer {
	public static final String MOD_ID = "genesiss2_badges";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		EndFightConfig.load();
		BadgeData.init();
		BadgeTriggers.init();
		BadgeScanner.init();
		LootBadges.init();
		BadgeCommands.init();
		LOGGER.info("GenesisS2 Badges loaded");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}