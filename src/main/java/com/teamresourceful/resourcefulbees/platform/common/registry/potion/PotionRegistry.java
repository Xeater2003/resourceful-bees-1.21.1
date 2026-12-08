package com.teamresourceful.resourcefulbees.platform.common.registry.potion;

import net.minecraft.core.Holder;
import com.teamresourceful.resourcefullib.common.exceptions.NotImplementedException;
import com.teamresourceful.resourcefulbees.forge.PotionRegistryImpl;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.crafting.Ingredient;
import org.jetbrains.annotations.NotNull;

public class PotionRegistry {

    public static void registerItemRecipe(@NotNull Item from, @NotNull Ingredient ingredient, @NotNull Item to) {
        PotionRegistryImpl.registerItemRecipe(from, ingredient, to);
    }

    public static void registerPotionRecipe(@NotNull Holder<Potion> from, @NotNull Ingredient ingredient, @NotNull Holder<Potion> to) {
        PotionRegistryImpl.registerPotionRecipe(from, ingredient, to);
    }

}
