package com.teamresourceful.resourcefulbees.common.registries.minecraft;

import com.teamresourceful.resourcefulbees.common.lib.constants.ModConstants;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.enchantment.Enchantment;

/**
 * Enchantments are data-driven since 1.21: Hive Break (A-Pick-O) is defined in data/resourcefulbees/enchantment/hive_break.json
 * with the same stats it had in 1.20 (rare, mining tools, max level 1).
 */
public final class ModEnchantments {

    private ModEnchantments() {
    }

    public static final ResourceKey<Enchantment> HIVE_BREAK = ResourceKey.create(Registries.ENCHANTMENT, ResourceLocation.fromNamespaceAndPath(ModConstants.MOD_ID, "hive_break"));
}
