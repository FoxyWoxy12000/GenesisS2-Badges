package net.foxywoxy.genesiss2_badges.badge;

public enum Badge {
    DRAGON_SLAYR("dragon_slayr", "Dragon Slayr", "Defeat the Ender Dragon in any of our SMPs/Events", 5000),
    BEACONEATER("beaconeater", "Beaconeater", "Craft a beacon after obtaining a Wither Star", 3000),
    H1GHSKY1("h1ghsky1", "H1ghsky1", "Obtain an Elytra in any of our SMPs/Events", 5000),
    UNSEALED("unsealed", "Unsealed", "Find a Heavy Core in any trial chamber ominous vault in any SMP/Event", 5000),
    OINK_OINK("oink_oink", "Oink Oink", "Find Pigstep", 3000),
    WITHERING("withering", "Withering", "Obtain a wither rose in an official event or SMP", 2000),
    BONDED("bonded", "Bonded", "Team up with 3 people in an event or SMP", 2000),
    DARK_KNIGHT("dark_knight", "Dark Knight", "Get a full set of netherite gear", 5000),
    END_FIGHT_PVE("end_fight_pve", "End Fight Participant (PvE)", "Take part in the PvE End fight", 2000),
    END_FIGHT_PVP("end_fight_pvp", "End Fight Participant (PvP)", "Take part in the PvP End fight", 2000);

    public final String id;
    public final String displayName;
    public final String description;
    public final long rewardCents;   // placeholders, set your own

    Badge(String id, String displayName, String description, long rewardCents) {
        this.id = id;
        this.displayName = displayName;
        this.description = description;
        this.rewardCents = rewardCents;
    }

    public static Badge byId(String id) {
        for (Badge b : values()) {
            if (b.id.equals(id)) return b;
        }
        return null;
    }
}