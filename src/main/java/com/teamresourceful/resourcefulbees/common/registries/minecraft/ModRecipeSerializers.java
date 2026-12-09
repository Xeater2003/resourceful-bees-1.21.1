package com.teamresourceful.resourcefulbees.common.registries.minecraft;

import net.minecraft.network.codec.ByteBufCodecs;
import com.teamresourceful.resourcefulbees.common.lib.constants.ModConstants;
import com.teamresourceful.resourcefulbees.common.recipes.*;
import com.teamresourceful.resourcefulbees.common.recipes.centrifuge.CentrifugeRecipe;
import com.teamresourceful.resourcefulbees.common.registries.RegistryHelper;
import com.teamresourceful.resourcefullib.common.exceptions.UtilityClassException;
import com.teamresourceful.resourcefullib.common.recipe.CodecRecipeSerializer;
import com.teamresourceful.resourcefullib.common.registry.RegistryEntry;
import com.teamresourceful.resourcefullib.common.registry.ResourcefulRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.crafting.RecipeSerializer;

public final class ModRecipeSerializers {

    private ModRecipeSerializers() throws UtilityClassException {
        throw new UtilityClassException();
    }

    public static final ResourcefulRegistry<RecipeSerializer<?>> RECIPE_SERIALIZERS = RegistryHelper.create(BuiltInRegistries.RECIPE_SERIALIZER, ModConstants.MOD_ID);

    public static final RegistryEntry<CodecRecipeSerializer<HiveRecipe>> HIVE_RECIPE = RECIPE_SERIALIZERS.register("hive", () -> new CodecRecipeSerializer<>(ModRecipes.HIVE_RECIPE_TYPE.get(), HiveRecipe.codec(), ByteBufCodecs.fromCodecWithRegistries(HiveRecipe.codec().codec())));
    public static final RegistryEntry<CodecRecipeSerializer<BreederRecipe>> BREEDER_RECIPE = RECIPE_SERIALIZERS.register("breeder", () -> new CodecRecipeSerializer<>(ModRecipes.BREEDER_RECIPE_TYPE.get(), BreederRecipe.codec(), ByteBufCodecs.fromCodecWithRegistries(BreederRecipe.codec().codec())));
    public static final RegistryEntry<CodecRecipeSerializer<MutationRecipe>> MUTATION_RECIPE = RECIPE_SERIALIZERS.register("mutation", () -> new CodecRecipeSerializer<>(ModRecipes.MUTATION_RECIPE_TYPE.get(), MutationRecipe.codec(), ByteBufCodecs.fromCodecWithRegistries(MutationRecipe.codec().codec())));
    public static final RegistryEntry<CodecRecipeSerializer<SolidificationRecipe>> SOLIDIFICATION_RECIPE = RECIPE_SERIALIZERS.register("solidification", () -> new CodecRecipeSerializer<>(ModRecipes.SOLIDIFICATION_RECIPE_TYPE.get(), SolidificationRecipe.codec(), ByteBufCodecs.fromCodecWithRegistries(SolidificationRecipe.codec().codec())));
    public static final RegistryEntry<CodecRecipeSerializer<FlowHiveRecipe>> FLOW_HIVE_RECIPE = RECIPE_SERIALIZERS.register("flow_hive", () -> new CodecRecipeSerializer<>(ModRecipes.FLOW_HIVE_RECIPE_TYPE.get(), FlowHiveRecipe.codec(), ByteBufCodecs.fromCodecWithRegistries(FlowHiveRecipe.codec().codec())));
    public static final RegistryEntry<CodecRecipeSerializer<HoneyGenRecipe>> HONEY_GEN_RECIPE = RECIPE_SERIALIZERS.register("honey_gen", () -> new CodecRecipeSerializer<>(ModRecipes.HONEY_GEN_RECIPE_TYPE.get(), HoneyGenRecipe.codec(), ByteBufCodecs.fromCodecWithRegistries(HoneyGenRecipe.codec().codec())));
    public static final RegistryEntry<CodecRecipeSerializer<CentrifugeRecipe>> CENTRIFUGE_RECIPE = RECIPE_SERIALIZERS.register("centrifuge", () -> new CodecRecipeSerializer<>(ModRecipes.CENTRIFUGE_RECIPE_TYPE.get(), CentrifugeRecipe.codec(), ByteBufCodecs.fromCodecWithRegistries(CentrifugeRecipe.codec().codec())));

}
