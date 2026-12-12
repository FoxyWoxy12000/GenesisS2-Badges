package net.foxywoxy.genesiss2_badges.gui;

import eu.pb4.sgui.api.elements.GuiElementBuilder;
import eu.pb4.sgui.api.gui.SimpleGui;
import net.foxywoxy.genesiss2_badges.badge.Badge;
import net.foxywoxy.genesiss2_badges.badge.BadgeData;
import net.foxywoxy.genesiss2_badges.money.MoneyHook;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public class BadgeGui extends SimpleGui {
    private static final int SIZE = 36;           // 9x4
    private static final int SUMMARY_SLOT = 4;
    private static final int FIRST_BADGE_SLOT = 9;
    private static final int MAX_BADGES = 18;     // rows 1-2

    public BadgeGui(ServerPlayer player) {
        super(MenuType.GENERIC_9x4, player, false);
        draw(player);
    }

    private static Component line(String text, ChatFormatting color) {
        return Component.literal(text).withStyle(s -> s.withColor(color).withItalic(false));
    }

    // No default branch on purpose: add a Badge and this stops compiling until you give it an icon.
    private static Item iconFor(Badge badge) {
        return switch (badge) {
            case DRAGON_SLAYR -> Items.DRAGON_HEAD;
            case BEACONEATER -> Items.BEACON;
            case H1GHSKY1 -> Items.ELYTRA;
            case UNSEALED -> Items.HEAVY_CORE;
            case OINK_OINK -> Items.MUSIC_DISC_PIGSTEP;
            case WITHERING -> Items.WITHER_ROSE;
            case BONDED -> Items.LEAD;
            case DARK_KNIGHT -> Items.NETHERITE_CHESTPLATE;
            case END_FIGHT_PVE -> Items.END_CRYSTAL;
            case END_FIGHT_PVP -> Items.DIAMOND_SWORD;
        };
    }

    private void draw(ServerPlayer player) {
        for (int i = 0; i < SIZE; i++) {
            setSlot(i, new GuiElementBuilder(Items.GRAY_STAINED_GLASS_PANE).hideTooltip());
        }

        Badge[] all = Badge.values();
        int owned = 0;
        long possible = 0;

        for (int i = 0; i < all.length; i++) {
            Badge badge = all[i];
            possible += badge.rewardCents;
            boolean has = BadgeData.has(player, badge);
            if (has) owned++;
            if (i < MAX_BADGES) setSlot(FIRST_BADGE_SLOT + i, badgeElement(badge, has));
        }

        setTitle(Component.literal("Badges: " + owned + " / " + all.length));
        setSlot(SUMMARY_SLOT, summary(player, owned, all.length, possible));
    }

    private static GuiElementBuilder badgeElement(Badge badge, boolean has) {
        String reward = "Reward: " + MoneyHook.fmt(badge.rewardCents);

        if (has) {
            return new GuiElementBuilder(iconFor(badge))
                    .hideDefaultTooltip()
                    .glow()
                    .setName(line(badge.displayName, ChatFormatting.GREEN))
                    .addLoreLine(line(badge.description, ChatFormatting.GRAY))
                    .addLoreLine(line("Unlocked", ChatFormatting.GREEN))
                    .addLoreLine(line(reward, ChatFormatting.GOLD));
        }
        return new GuiElementBuilder(Items.BLACK_STAINED_GLASS_PANE)
                .setName(line(badge.displayName, ChatFormatting.GRAY))
                .addLoreLine(line(badge.description, ChatFormatting.DARK_GRAY))
                .addLoreLine(line("Locked", ChatFormatting.RED))
                .addLoreLine(line(reward, ChatFormatting.GOLD));
    }

    private static GuiElementBuilder summary(ServerPlayer player, int owned, int total, long possible) {
        int percent = total == 0 ? 0 : owned * 100 / total;
        return new GuiElementBuilder(Items.EXPERIENCE_BOTTLE)
                .setName(line("Your badges", ChatFormatting.AQUA))
                .addLoreLine(line(owned + " / " + total + " unlocked (" + percent + "%)", ChatFormatting.GRAY))
                .addLoreLine(line("Earned " + MoneyHook.fmt(BadgeData.earned(player))
                        + " of " + MoneyHook.fmt(possible), ChatFormatting.GOLD));
    }
}