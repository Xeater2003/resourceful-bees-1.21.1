package com.teamresourceful.resourcefulbees.client.util;

import com.teamresourceful.resourcefulbees.common.modcompat.jei.JEICompat;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.ModList;

import java.util.ArrayList;
import java.util.List;

/**
 * Lets the Beepedia open JEI without depending on it: JEICompat (and with it every JEI class) is only
 * loaded after checking JEI is installed. Mirrors JEI's own controls: left click shows how to get
 * something (recipes), right click shows what it is used for (uses).
 */
public final class JeiBridge {

    private JeiBridge() {}

    public static boolean isAvailable() {
        return ModList.get().isLoaded("jei");
    }

    /** @return true if JEI was asked to open, so the caller can treat the click as handled. */
    public static boolean showItem(ItemStack stack, int button) {
        if (!isAvailable() || stack.isEmpty() || (button != 0 && button != 1)) return false;
        JEICompat.showItem(stack, button == 1);
        return true;
    }

    public static boolean showEntity(EntityType<?> type) {
        if (!isAvailable()) return false;
        JEICompat.searchEntity(type);
        return true;
    }

    /** Adds a "click to open in JEI" hint to an item tooltip when JEI is installed. */
    public static List<Component> withHint(List<Component> tooltip) {
        if (!isAvailable()) return tooltip;
        List<Component> lines = new ArrayList<>(tooltip);
        lines.add(Component.literal("Click: recipes, right-click: uses").withStyle(ChatFormatting.DARK_GRAY));
        return lines;
    }
}
