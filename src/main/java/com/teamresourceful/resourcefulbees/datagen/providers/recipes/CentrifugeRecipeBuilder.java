package com.teamresourceful.resourcefulbees.datagen.providers.recipes;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import com.teamresourceful.resourcefulbees.common.lib.constants.ModConstants;
import com.teamresourceful.resourcefulbees.common.recipes.base.RecipeFluid;
import com.teamresourceful.resourcefulbees.common.recipes.centrifuge.CentrifugeRecipe;
import com.teamresourceful.resourcefulbees.common.recipes.centrifuge.outputs.FluidOutput;
import com.teamresourceful.resourcefulbees.common.recipes.centrifuge.outputs.ItemOutput;
import com.teamresourceful.resourcefulbees.common.registries.minecraft.ModRecipeSerializers;
import com.teamresourceful.resourcefullib.common.collections.WeightedCollection;
import net.minecraft.data.recipes.RecipeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

public class CentrifugeRecipeBuilder implements RecipeBuilder {

    private final Ingredient ingredient;
    private final ResourceLocation id;
    private final int inputAmount;

    private final List<CentrifugeRecipe.Output<ItemOutput, ItemStack>> itemOutputs = new ArrayList<>();
    private final List<CentrifugeRecipe.Output<FluidOutput, RecipeFluid>> fluidOutputs = new ArrayList<>();

    private Integer time;
    private Integer rfPerTick;
    private Integer uses;

    private final List<net.neoforged.neoforge.common.conditions.ICondition> conditions = new ArrayList<>();

    private CentrifugeRecipeBuilder(Ingredient ingredient, ResourceLocation id, int inputAmount) {
        this.ingredient = ingredient;
        this.id = id;
        this.inputAmount = inputAmount;
    }

    public static CentrifugeRecipeBuilder of(Ingredient ingredient, ResourceLocation id, int inputAmount) {
        return new CentrifugeRecipeBuilder(ingredient, id, inputAmount);
    }

    public CentrifugeRecipeBuilder time(int time) {
        this.time = time;
        return this;
    }

    public CentrifugeRecipeBuilder rf(int rfPerTick) {
        this.rfPerTick = rfPerTick;
        return this;
    }

    public CentrifugeRecipeBuilder uses(int uses) {
        this.uses = uses;
        return this;
    }

    public CentrifugeRecipeBuilder addOutput(ItemOutputBuilder output) {
        this.itemOutputs.add(output.build());
        return this;
    }

    public CentrifugeRecipeBuilder addOutput(FluidOutputBuilder output) {
        this.fluidOutputs.add(output.build());
        return this;
    }

    public CentrifugeRecipeBuilder addCondition(net.neoforged.neoforge.common.conditions.ICondition condition) {
        conditions.add(condition);
        return this;
    }

    @Override
    public @NotNull RecipeBuilder unlockedBy(@NotNull String name, @NotNull net.minecraft.advancements.Criterion<?> criterion) {
        return this;
    }

    @Override
    public @NotNull RecipeBuilder group(@Nullable String group) {
        return this;
    }

    @Override
    public @NotNull Item getResult() {
        return Items.AIR;
    }

    @Override
    public void save(@NotNull net.minecraft.data.recipes.RecipeOutput output, @NotNull ResourceLocation id) {
        // The builder keeps the id it was created with, like in 1.20.
        CentrifugeRecipe recipe = new CentrifugeRecipe(ingredient, inputAmount, itemOutputs, fluidOutputs, time, rfPerTick, Optional.ofNullable(uses));
        output.accept(this.id, recipe, null, conditions.toArray(new net.neoforged.neoforge.common.conditions.ICondition[0]));
    }

    public record ItemOutputBuilder(double chance, List<ItemOutput> itemOutputs) {

        public ItemOutputBuilder(double chance) {
            this(chance, new ArrayList<>());
        }

        public ItemOutputBuilder addOutput(ItemOutput output) {
            itemOutputs.add(output);
            return this;
        }

        public ItemOutputBuilder addOutput(ItemStack stack, double weight) {
            return addOutput(new ItemOutput(stack, weight));
        }

        public CentrifugeRecipe.Output<ItemOutput, ItemStack> build() {
            return new CentrifugeRecipe.Output<>(chance, WeightedCollection.of(itemOutputs, ItemOutput::weight));
        }

    }

    public record FluidOutputBuilder(double chance, List<FluidOutput> fluidOutputs) {

        public FluidOutputBuilder(double chance) {
            this(chance, new ArrayList<>());
        }

        public FluidOutputBuilder addOutput(FluidOutput output) {
            fluidOutputs.add(output);
            return this;
        }

        public FluidOutputBuilder addOutput(RecipeFluid fluid, double weight) {
            return addOutput(new FluidOutput(fluid, weight));
        }

        public CentrifugeRecipe.Output<FluidOutput, RecipeFluid> build() {
            return new CentrifugeRecipe.Output<>(chance, fluidOutputs.stream().collect(WeightedCollection.getCollector(FluidOutput::weight)));
        }

    }
}
