package net.foxywoxy.genesiss2_badges.badge;

public enum Badge {
    DRAGON_SLAYER("dragon_slayr", "Dragon Slayr", "Kill the Ender Dragon", 5000);

    public final String id;          // stable key, sent to Discord, never rename later
    public final String displayName;
    public final String description;
    public final long rewardCents;   // same unit as your money mod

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