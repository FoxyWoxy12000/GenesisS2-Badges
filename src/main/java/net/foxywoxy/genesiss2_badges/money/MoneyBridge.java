package net.foxywoxy.genesiss2_badges.money;

import net.FoxyWoxy.gensiss2money.Core.Cash;
import net.minecraft.server.level.ServerPlayer;

/** Only ever touched when Money is installed. Keep ALL Money imports in this one class. */
final class MoneyBridge {
    private MoneyBridge() {}

    static void pay(ServerPlayer player, long cents) {
        Cash.pay(player, cents);          // hands out bills/coins
    }

    static String fmt(long cents) {
        return Cash.fmt(cents);
    }
}