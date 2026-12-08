package com.teamresourceful.resourcefulbees.forge;

import net.minecraft.core.Holder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.crafting.DataComponentIngredient;
import net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * NeoForge 1.21 adds brewing recipes in RegisterBrewingRecipesEvent instead of a static registry,
 * so the recipes are collected here and added when the event fires.
 */
public class PotionRegistryImpl {

    private static final List<Consumer<PotionBrewing.Builder>> RECIPES = new ArrayList<>();

    public static void registerItemRecipe(@NotNull Item from, @NotNull Ingredient ingredient, @NotNull Item to) {
        RECIPES.add(builder -> builder.addRecipe(Ingredient.of(from), ingredient, new ItemStack(to)));
    }

    public static void registerPotionRecipe(@NotNull Holder<Potion> from, @NotNull Ingredient ingredient, @NotNull Holder<Potion> to) {
        RECIPES.add(builder -> {
            // In 1.20 Ingredient.of(potionStack) ignored the potion type, now the input has to be the right potion
            Ingredient fromPotion = DataComponentIngredient.of(false, PotionContents.createItemStack(Items.POTION, from));
            builder.addRecipe(fromPotion, ingredient, PotionContents.createItemStack(Items.POTION, to));
            builder.addRecipe(fromPotion, Ingredient.of(Items.GUNPOWDER), PotionContents.createItemStack(Items.SPLASH_POTION, to));
            builder.addRecipe(fromPotion, Ingredient.of(Items.DRAGON_BREATH), PotionContents.createItemStack(Items.LINGERING_POTION, to));
        });
    }

    public static void onRegisterBrewingRecipes(RegisterBrewingRecipesEvent event) {
        RECIPES.forEach(recipe -> recipe.accept(event.getBuilder()));
    }
}
