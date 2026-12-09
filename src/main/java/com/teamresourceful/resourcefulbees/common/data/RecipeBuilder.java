package com.teamresourceful.resourcefulbees.common.data;

import java.util.Optional;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.ArrayList;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.item.crafting.RecipeHolder;
import com.teamresourceful.resourcefulbees.api.ResourcefulBeesAPI;
import com.teamresourceful.resourcefulbees.api.data.bee.CustomBeeData;
import com.teamresourceful.resourcefulbees.api.data.bee.breeding.BeeBreedData;
import com.teamresourceful.resourcefulbees.api.data.bee.breeding.FamilyUnit;
import com.teamresourceful.resourcefulbees.api.data.bee.breeding.Parents;
import com.teamresourceful.resourcefulbees.api.data.honey.CustomHoneyData;
import com.teamresourceful.resourcefulbees.api.registry.HoneyRegistry;
import com.teamresourceful.resourcefulbees.common.config.RecipeConfig;
import com.teamresourceful.resourcefulbees.common.items.BeeJarItem;
import com.teamresourceful.resourcefulbees.common.items.honey.CustomHoneycombItem;
import com.teamresourceful.resourcefulbees.common.lib.constants.ModConstants;
import com.teamresourceful.resourcefulbees.common.recipes.BreederRecipe;
import com.teamresourceful.resourcefulbees.common.recipes.HiveRecipe;
import com.teamresourceful.resourcefulbees.common.recipes.SolidificationRecipe;
import com.teamresourceful.resourcefulbees.common.recipes.base.RecipeFluid;
import com.teamresourceful.resourcefulbees.common.recipes.ingredients.BeeJarIngredient;
import com.teamresourceful.resourcefulbees.common.registries.custom.BeeRegistry;
import com.teamresourceful.resourcefulbees.common.registries.minecraft.ModItems;
import com.teamresourceful.resourcefulbees.common.util.IngredientUtils;
import com.teamresourceful.resourcefulbees.mixin.common.ReloadableServerResourcesAccessor;
import com.teamresourceful.resourcefulbees.mixin.common.TagManagerAccessor;
import com.teamresourceful.resourcefulbees.platform.common.events.RegisterReloadListenerEvent;
import com.teamresourceful.resourcefullib.common.collections.WeightedCollection;
import com.teamresourceful.resourcefullib.common.registry.RegistryEntry;
import net.minecraft.core.HolderSet;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.*;
import org.jetbrains.annotations.NotNull;

import java.util.*;
import java.util.stream.Stream;

public final class RecipeBuilder implements ResourceManagerReloadListener {

    private static final RecipeBuilder INSTANCE = new RecipeBuilder();

    private static RecipeManager recipeManager;

    private static void setRecipeManager(RecipeManager recipeManager) {
        RecipeBuilder.recipeManager = recipeManager;
    }

    private final List<RecipeHolder<?>> pending = new ArrayList<>();

    @Override
    public void onResourceManagerReload(@NotNull ResourceManager resourceManager) {
        pending.clear();

        if (RecipeConfig.honeycombBlockRecipes) {
            ModConstants.LOGGER.info("Generating comb recipes for {} honeycombs...", ModItems.HONEYCOMB_ITEMS.getEntries().size());
            ModItems.HONEYCOMB_ITEMS.getEntries().stream()
                .map(RegistryEntry::get)
                .filter(item -> item instanceof CustomHoneycombItem)
                .map(item -> (CustomHoneycombItem) item)
                .filter(CustomHoneycombItem::hasStorageBlockItem)
                .flatMap(comb -> Stream.of(makeHoneycombRecipe(comb), makeCombBlockToCombRecipe(comb)))
                .forEach(this::addRecipe);
        }

        if (RecipeConfig.honeyBlockRecipes) {
            HoneyRegistry.get().getStreamOfHoney()
                .flatMap(data ->
                    Stream.of(
                        makeHoneyBlockRecipe(data),
                        makeHoneyBottleRecipe(data),
                        makeBottleToBucketRecipe(data),
                        makeBucketToBottleRecipe(data),
                        makeBlockToBucketRecipe(data),
                        makeBucketToBlockRecipe(data),
                        makeFluidToBlockRecipe(data)
                    )
                )
                .forEach(this::addRecipe);
        }

        ResourcefulBeesAPI.getRegistry().getBeeRegistry()
            .getStreamOfBees()
            .map(this::makeHiveRecipe)
            .filter(Objects::nonNull)
            .forEach(this::addRecipe);

        ResourcefulBeesAPI.getRegistry().getBeeRegistry().getFamilyTree().values().forEach(c -> c.forEach(f -> addRecipe(makeBreedingRecipe(c))));

        // 1.21 RecipeManager maps are immutable; replaceRecipes rebuilds them. Generated recipes replace data ones with the same id, as before.
        Map<ResourceLocation, RecipeHolder<?>> all = new LinkedHashMap<>();
        recipeManager.getRecipes().forEach(recipe -> all.put(recipe.id(), recipe));
        pending.forEach(recipe -> all.put(recipe.id(), recipe));
        recipeManager.replaceRecipes(all.values());
        pending.clear();
    }

    public void addRecipe(RecipeHolder<?> recipe) {
        pending.add(recipe);
    }

    private static <T extends Recipe<?>> RecipeHolder<T> holder(ResourceLocation id, T recipe) {
        return new RecipeHolder<>(id, recipe);
    }

    private RecipeHolder<?> makeBreedingRecipe(WeightedCollection<FamilyUnit> families) {
        Parents parents = families.get(0).getParents();
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(ModConstants.MOD_ID, parents.getParent1() + "_" + parents.getParent2() + "_" + families.get(0).getChild());
        Ingredient beeJarParent1 = com.teamresourceful.resourcefullib.common.recipe.ingredient.IngredientHelper.getIngredient(new BeeJarIngredient(Set.of(parents.getParent1Data().id().toString())));
        BeeBreedData parent1BreedData = parents.getParent1Data().getBreedData();
        var parent1FeedItems = IngredientUtils.of(parent1BreedData.feedItems());
        BreederRecipe.BreederPair parent1 = new BreederRecipe.BreederPair(beeJarParent1, Optional.of(parents.getParent1Data().id().toString()), parent1BreedData.feedAmount(), parent1FeedItems, parent1BreedData.feedReturnItem());
        BeeBreedData parent2BreedData = parents.getParent2Data().getBreedData();
        Ingredient beeJarParent2 = com.teamresourceful.resourcefullib.common.recipe.ingredient.IngredientHelper.getIngredient(new BeeJarIngredient(Set.of(parents.getParent2Data().id().toString())));
        var parent2FeedItems = IngredientUtils.of(parent2BreedData.feedItems());
        BreederRecipe.BreederPair parent2 = new BreederRecipe.BreederPair(beeJarParent2, Optional.of(parents.getParent2Data().id().toString()), parent2BreedData.feedAmount(), parent2FeedItems, parent2BreedData.feedReturnItem());
        return holder(id, new BreederRecipe(parent1, parent2, Optional.of(Ingredient.of(ModItems.BEE_JAR.get())), families.stream().map(this::makeOutput).collect(WeightedCollection.getCollector(BreederRecipe.BreederOutput::weight)), 2400));
    }

    private BreederRecipe.BreederOutput makeOutput(FamilyUnit family) {
        ItemStack childBeeJar = BeeJarItem.createFilledJar(family.getChildData().id(), family.getChildData().getRenderData().colorData().jarColor());
        return new BreederRecipe.BreederOutput(childBeeJar, Optional.of(family.getChildData().id().toString()), family.weight(), family.chance());
    }

    private RecipeHolder<?> makeHiveRecipe(CustomBeeData bee) {
        var optData = bee.getCoreData().getHoneycombData();
        if (optData.isEmpty()) return null;
        var data = optData.get();

        return holder(ResourceLocation.fromNamespaceAndPath(ModConstants.MOD_ID, bee.name().toLowerCase(Locale.ROOT) + "_hive_output"), new HiveRecipe(
            HolderSet.direct(EntityType::builtInRegistryHolder, bee.entityType()),
            data.hiveCombs(),
            data.apiaryCombs()
        ));
    }

    private RecipeHolder<?> makeHoneycombRecipe(CustomHoneycombItem comb) {
        Ingredient honeycombItem = Ingredient.of(comb);
        return holder(Objects.requireNonNull(BuiltInRegistries.ITEM.getKey(comb.getStorageBlockItem())), new ShapedRecipe(
            "",
            CraftingBookCategory.MISC,
            new ShapedRecipePattern(2, 2,NonNullList.of(Ingredient.EMPTY,
                honeycombItem, honeycombItem,
                honeycombItem, honeycombItem
            ), Optional.empty()),
            new ItemStack(comb.getStorageBlockItem())
        ));
    }

    private RecipeHolder<?> makeHoneyBlockRecipe(CustomHoneyData info) {
        Ingredient honeyBottleItem = IngredientUtils.of(info.getBottleData().bottle());
        return holder(ResourceLocation.fromNamespaceAndPath(ModConstants.MOD_ID, info.name() + "_honey_block"), new ShapedRecipe(
            "",
            CraftingBookCategory.MISC,
            new ShapedRecipePattern(2, 2,NonNullList.of(Ingredient.EMPTY,
                honeyBottleItem, honeyBottleItem,
                honeyBottleItem, honeyBottleItem
            ), Optional.empty()),
            new ItemStack(info.getBlockData().blockItem().get())
        ));
    }

    private RecipeHolder<?> makeBottleToBucketRecipe(CustomHoneyData info) {
        Ingredient honeyBottleItem = IngredientUtils.of(info.getBottleData().bottle());
        return holder(ResourceLocation.fromNamespaceAndPath(ModConstants.MOD_ID, info.name() + "_bottle_to_bucket"), new ShapelessRecipe(
            "",
            CraftingBookCategory.MISC,
            new ItemStack(info.getFluidData().fluidBucket().get()),
            NonNullList.of(Ingredient.EMPTY,
                Ingredient.of(Items.BUCKET), honeyBottleItem,
                honeyBottleItem, honeyBottleItem,
                honeyBottleItem
            )
        ));
    }

    private RecipeHolder<?> makeBucketToBottleRecipe(CustomHoneyData info) {
        Ingredient honeyBucketItem = IngredientUtils.of(info.getFluidData().fluidBucket());
        Ingredient bottleItem = Ingredient.of(Items.GLASS_BOTTLE);
        return holder(ResourceLocation.fromNamespaceAndPath(ModConstants.MOD_ID, info.name() + "_bucket_to_bottle"), new ShapelessRecipe(
            "",
            CraftingBookCategory.MISC,
            new ItemStack(info.getBottleData().bottle().get(), 4),
            NonNullList.of(Ingredient.EMPTY,
                bottleItem, bottleItem,
                bottleItem, bottleItem,
                honeyBucketItem
            )
        ));
    }

    private RecipeHolder<?> makeBlockToBucketRecipe(CustomHoneyData info) {
        Ingredient honeyBlockItem = IngredientUtils.of(info.getBlockData().blockItem());
        Ingredient bucketItem = Ingredient.of(Items.BUCKET);
        return holder(ResourceLocation.fromNamespaceAndPath(ModConstants.MOD_ID, info.name() + "_block_to_bucket"), new ShapelessRecipe(
            "",
            CraftingBookCategory.MISC,
            new ItemStack(info.getFluidData().fluidBucket().get()),
            NonNullList.of(Ingredient.EMPTY,
                honeyBlockItem, bucketItem
            )
        ));
    }

    private RecipeHolder<?> makeFluidToBlockRecipe(CustomHoneyData info) {
        return holder(ResourceLocation.fromNamespaceAndPath(ModConstants.MOD_ID, info.name() + "_fluid_to_block"), new SolidificationRecipe(
            new RecipeFluid(info.getFluidData().stillFluid().get()),
            new ItemStack(info.getBlockData().blockItem().get())
        ));
    }

    private RecipeHolder<?> makeBucketToBlockRecipe(CustomHoneyData info) {
        Ingredient honeyBucketItem = IngredientUtils.of(info.getFluidData().fluidBucket());
        return holder(ResourceLocation.fromNamespaceAndPath(ModConstants.MOD_ID, info.name() + "_bucket_to_block"), new ShapelessRecipe(
            "",
            CraftingBookCategory.MISC,
            new ItemStack(info.getBlockData().blockItem().get()),
            NonNullList.of(Ingredient.EMPTY, honeyBucketItem)
        ));
    }

    private RecipeHolder<?> makeHoneyBottleRecipe(CustomHoneyData info) {
        Ingredient honeyBlockItem = IngredientUtils.of(info.getBlockData().blockItem());
        Ingredient bottleItem = Ingredient.of(Items.GLASS_BOTTLE);
        return holder(ResourceLocation.fromNamespaceAndPath(ModConstants.MOD_ID, info.name() + "_honey_bottle"), new ShapelessRecipe(
            "",
            CraftingBookCategory.MISC,
            new ItemStack(info.getBottleData().bottle().get(), 4),
            NonNullList.of(Ingredient.EMPTY,
                honeyBlockItem, bottleItem,
                bottleItem, bottleItem,
                bottleItem
            )
        ));
    }

    private RecipeHolder<?> makeCombBlockToCombRecipe(CustomHoneycombItem comb) {
        return holder(Objects.requireNonNull(BuiltInRegistries.ITEM.getKey(comb)), new ShapelessRecipe(
            "",
            CraftingBookCategory.MISC,
            new ItemStack(comb, 4),
            NonNullList.of(Ingredient.EMPTY, Ingredient.of(comb.getStorageBlockItem()))
        ));
    }

    public static void registerReloadListeners(RegisterReloadListenerEvent event) {
        event.register(INSTANCE);
        setRecipeManager(event.resources().getRecipeManager());
        //REQUIRED Check if this can be put in another place
        //its here so it can have the items in the data before the
        //recipes are generated.
        if (event.resources() instanceof ReloadableServerResourcesAccessor accessor) {
            BeeRegistry.getRegistry().regenerateCustomBeeData(((TagManagerAccessor) accessor.getTagManager()).getRegistryAccess());
        }
        ModConstants.LOGGER.info("Adding Reload Listener: 'resourcefulbees recipe manager'");
    }
}
