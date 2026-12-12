package net.foxywoxy.genesiss2_badges.EndFight;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.annotations.SerializedName;
import net.fabricmc.loader.api.FabricLoader;
import net.foxywoxy.genesiss2_badges.GenesisS2Badges;
import net.foxywoxy.genesiss2_badges.badge.Badge;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

public final class EndFightConfig {
    public enum Mode {
        @SerializedName("pve") PVE,
        @SerializedName("pvp") PVP
    }

    /** This is exactly what gets written to the json file. */
    private static class Data {
        Mode end_fight_mode = Mode.PVE;
        boolean end_fight_armed = false;
        boolean dual_egg = false;
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
            .resolve("genesiss2_badges.json");

    private static Data data = new Data();

    private EndFightConfig() {}

    public static void load() {
        if (!Files.exists(FILE)) {
            save();
            return;
        }
        try (Reader reader = Files.newBufferedReader(FILE)) {
            Data loaded = GSON.fromJson(reader, Data.class);
            if (loaded != null) data = loaded;
        } catch (IOException | JsonParseException e) {
            GenesisS2Badges.LOGGER.warn("Couldn't read genesiss2_badges.json, using defaults", e);
        }
    }

    private static void save() {
        try (Writer writer = Files.newBufferedWriter(FILE)) {
            GSON.toJson(data, writer);
        } catch (IOException e) {
            GenesisS2Badges.LOGGER.warn("Couldn't save genesiss2_badges.json", e);
        }
    }

    public static Mode mode() {
        return data.end_fight_mode == null ? Mode.PVE : data.end_fight_mode;
    }

    public static boolean armed() {
        return data.end_fight_armed;
    }

    public static boolean dualEgg() {
        return data.dual_egg;
    }

    public static void setDualEgg(boolean value) {
        data.dual_egg = value;
        save();
    }

    /** Arm an official end fight of the given type. */
    public static void start(Mode newMode) {
        data.end_fight_mode = newMode;
        data.end_fight_armed = true;
        save();
    }

    /** Disarm: dragon kills give nothing until the next start. */
    public static void stop() {
        data.end_fight_armed = false;
        save();
    }

    /** The participant badge for whichever End fight is currently active. */
    public static Badge participantBadge() {
        return mode() == Mode.PVP ? Badge.END_FIGHT_PVP : Badge.END_FIGHT_PVE;
    }
}