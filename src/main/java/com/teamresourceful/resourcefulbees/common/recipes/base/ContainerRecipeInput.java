package com.teamresourceful.resourcefulbees.common.recipes.base;

import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;
import org.jetbrains.annotations.NotNull;

/** 1.21 recipes take a RecipeInput instead of a Container; this wraps a container so the 1.20 matching logic stays the same. */
public record ContainerRecipeInput(Container container) implements RecipeInput {

    @Override
    public @NotNull ItemStack getItem(int index) {
        return container.getItem(index);
    }

    @Override
    public int size() {
        return container.getContainerSize();
    }
}
