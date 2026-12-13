package net.foxywoxy.genesiss2_badges;

import net.fabricmc.api.ModInitializer;
import net.foxywoxy.genesiss2_badges.EndFight.EndFightConfig;
import net.foxywoxy.genesiss2_badges.badge.*;
import net.foxywoxy.genesiss2_badges.command.BadgeCommands;
import net.foxywoxy.genesiss2_badges.command.DebugCommands;
import net.foxywoxy.genesiss2_badges.command.LinkCommands;
import net.foxywoxy.genesiss2_badges.discord.DiscordConfig;
import net.foxywoxy.genesiss2_badges.discord.DiscordSync;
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
		DiscordConfig.load();
		CompletionTracker.load();
		DiscordSync.init();
		LinkCommands.init();
		DebugCommands.init();
		BadgeSettings.load();
		LOGGER.info("GenesisS2 Badges loaded");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}