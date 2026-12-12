package net.foxywoxy.genesiss2_badges.EndFight;

import net.fabricmc.loader.api.FabricLoader;
import net.foxywoxy.genesiss2_badges.GenesisS2Badges;
import net.foxywoxy.genesiss2_badges.badge.Badge;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class EndFightConfig {
    public enum Mode { PVE, PVP }

    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
            .resolve("genesiss2_badges.properties");
    private static Mode mode = Mode.PVE;

    private EndFightConfig() {}

    public static void load() {
        if (!Files.exists(FILE)) {
            save();
            return;
        }
        Properties props = new Properties();
        try (var in = Files.newInputStream(FILE)) {
            props.load(in);
            mode = Mode.valueOf(props.getProperty("end_fight_mode", "pve").toUpperCase());
        } catch (IOException | IllegalArgumentException e) {
            GenesisS2Badges.LOGGER.warn("Couldn't read badges config, using PVE", e);
        }
    }

    private static void save() {
        Properties props = new Properties();
        props.setProperty("end_fight_mode", mode.name().toLowerCase());
        try (var out = Files.newOutputStream(FILE)) {
            props.store(out, "GenesisS2 Badges (end_fight_mode = pve or pvp)");
        } catch (IOException e) {
            GenesisS2Badges.LOGGER.warn("Couldn't save badges config", e);
        }
    }

    public static Mode mode() {
        return mode;
    }

    public static void setMode(Mode newMode) {
        mode = newMode;
        save();
    }

    /** The participant badge for whichever End fight is currently active. */
    public static Badge participantBadge() {
        return mode == Mode.PVP ? Badge.END_FIGHT_PVP : Badge.END_FIGHT_PVE;
    }
}