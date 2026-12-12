package net.foxywoxy.genesiss2_badges.money;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.level.ServerPlayer;

public final class MoneyHook {
    private static final boolean PRESENT = FabricLoader.getInstance().isModLoaded("genesiss2money");

    private MoneyHook() {}

    /** @return true if the money was actually paid */
    public static boolean pay(ServerPlayer player, long cents) {
        if (!PRESENT || cents <= 0) return false;
        MoneyBridge.pay(player, cents);
        return true;
    }

    public static String fmt(long cents) {
        return PRESENT ? MoneyBridge.fmt(cents)
                : String.format("$%d.%02d", cents / 100, cents % 100);
    }
}