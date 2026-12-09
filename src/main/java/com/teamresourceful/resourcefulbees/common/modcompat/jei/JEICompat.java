package com.teamresourceful.resourcefulbees.common.modcompat.jei;

import com.teamresourceful.resourcefulbees.api.registry.BeeRegistry;
import com.teamresourceful.resourcefulbees.common.lib.constants.ModConstants;
import com.teamresourceful.resourcefulbees.common.lib.constants.NBTConstants;
import com.teamresourceful.resourcefulbees.common.modcompat.jei.ingredients.EntityIngredient;
import com.teamresourceful.resourcefulbees.common.modcompat.jei.ingredients.EntityIngredientHelper;
import com.teamresourceful.resourcefulbees.common.modcompat.jei.ingredients.EntityRenderer;
import com.teamresourceful.resourcefulbees.common.modcompat.jei.mutation.MutationCategory;
import com.teamresourceful.resourcefulbees.common.registries.minecraft.ModRecipes;
import com.teamresourceful.resourcefulbees.common.subsystems.JeiSubsystem;
import com.teamresourceful.resourcefullib.common.registry.RegistryEntry;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.ingredients.IIngredientType;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.registration.*;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeManager;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.ServiceLoader;

@JeiPlugin
public final class JEICompat implements IModPlugin {

    public static final IIngredientType<EntityIngredient> ENTITY_INGREDIENT = () -> EntityIngredient.class;

    private static IJeiRuntime jeiRuntime = null;

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper helper = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(new HiveCategory(helper));
        registration.addRecipeCategories(new BeeBreedingCategory(helper));
        registration.addRecipeCategories(new FlowersCategory(helper));
        registration.addRecipeCategories(new MutationCategory(helper));
        registration.addRecipeCategories(new CentrifugeCategory(registration.getJeiHelpers()));
        registration.addRecipeCategories(new SolidificationCategory(helper));
        registration.addRecipeCategories(new HoneyGenCategory(helper));
        registration.addRecipeCategories(new FlowHiveCategory(helper));
    }

    @NotNull
    @Override
    public ResourceLocation getPluginUid() {
        return ResourceLocation.fromNamespaceAndPath(ModConstants.MOD_ID, "jei");
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(com.teamresourceful.resourcefulbees.common.registries.minecraft.ModItems.T1_APIARY_ITEM.get().getDefaultInstance(), HiveCategory.RECIPE);
        registration.addRecipeCatalyst(com.teamresourceful.resourcefulbees.common.registries.minecraft.ModItems.T2_APIARY_ITEM.get().getDefaultInstance(), HiveCategory.RECIPE);
        registration.addRecipeCatalyst(com.teamresourceful.resourcefulbees.common.registries.minecraft.ModItems.T3_APIARY_ITEM.get().getDefaultInstance(), HiveCategory.RECIPE);
        registration.addRecipeCatalyst(com.teamresourceful.resourcefulbees.common.registries.minecraft.ModItems.T4_APIARY_ITEM.get().getDefaultInstance(), HiveCategory.RECIPE);
        registration.addRecipeCatalyst(com.teamresourceful.resourcefulbees.common.registries.minecraft.ModItems.BREEDER_ITEM.get().getDefaultInstance(), BeeBreedingCategory.RECIPE);
        registration.addRecipeCatalyst(com.teamresourceful.resourcefulbees.common.registries.minecraft.ModItems.SOLIDIFICATION_CHAMBER_ITEM.get().getDefaultInstance(), SolidificationCategory.RECIPE);
        registration.addRecipeCatalyst(com.teamresourceful.resourcefulbees.common.registries.minecraft.ModItems.HONEY_GENERATOR_ITEM.get().getDefaultInstance(), HoneyGenCategory.RECIPE);
        registration.addRecipeCatalyst(com.teamresourceful.resourcefulbees.common.registries.minecraft.ModItems.FLOW_HIVE.get().getDefaultInstance(), FlowHiveCategory.RECIPE);
        var nests = com.teamresourceful.resourcefulbees.common.registries.minecraft.ModItems.T1_NEST_ITEMS.getEntries().stream()
                .map(RegistryEntry::get)
                .map(ItemStack::new)
                .toList();
        for (ItemStack stack : nests) {
            registration.addRecipeCatalyst(stack, HiveCategory.RECIPE);
        }
        registration.addRecipeCatalyst(com.teamresourceful.resourcefulbees.common.registries.minecraft.ModItems.CENTRIFUGE.get().getDefaultInstance(), CentrifugeCategory.RECIPE);
        registration.addRecipeCatalyst(com.teamresourceful.resourcefulbees.common.registries.minecraft.ModItems.CENTRIFUGE_CONTROLLER.get().getDefaultInstance(), CentrifugeCategory.RECIPE);
        registration.addRecipeCatalyst(com.teamresourceful.resourcefulbees.common.registries.minecraft.ModItems.ELITE_CENTRIFUGE_CONTROLLER.get().getDefaultInstance(), CentrifugeCategory.RECIPE);
        registration.addRecipeCatalyst(com.teamresourceful.resourcefulbees.common.registries.minecraft.ModItems.CENTRIFUGE_CRANK.get().getDefaultInstance(), CentrifugeCategory.RECIPE);

        ServiceLoader.load(JeiSubsystem.class)
                .stream()
                .map(ServiceLoader.Provider::get)
                .forEach(system -> system.addRecipeCatalysts(registration::addRecipeCatalyst));
    }

    @Override
    public void registerRecipes(@NotNull IRecipeRegistration registration) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;
        RecipeManager recipeManager = level.getRecipeManager();
        registration.addRecipes(HiveCategory.RECIPE, HiveCategory.getHoneycombRecipes(values(recipeManager, ModRecipes.HIVE_RECIPE_TYPE.get())));
        registration.addRecipes(BeeBreedingCategory.RECIPE, BeeBreedingCategory.getRecipes(values(recipeManager, ModRecipes.BREEDER_RECIPE_TYPE.get())));
        registration.addRecipes(MutationCategory.RECIPE, MutationCategory.getMutationRecipes(level));
        registration.addRecipes(FlowersCategory.RECIPE, FlowersCategory.getFlowersRecipes(registration.getJeiHelpers().getPlatformFluidHelper()));
        registration.addRecipes(CentrifugeCategory.RECIPE, CentrifugeCategory.getRecipes(registration.getJeiHelpers().getPlatformFluidHelper(), values(recipeManager, ModRecipes.CENTRIFUGE_RECIPE_TYPE.get())));
        registration.addRecipes(SolidificationCategory.RECIPE, values(recipeManager, ModRecipes.SOLIDIFICATION_RECIPE_TYPE.get()));
        registration.addRecipes(HoneyGenCategory.RECIPE, values(recipeManager, ModRecipes.HONEY_GEN_RECIPE_TYPE.get()));
        registration.addRecipes(FlowHiveCategory.RECIPE, FlowHiveCategory.getHoneycombRecipes(values(recipeManager, ModRecipes.FLOW_HIVE_RECIPE_TYPE.get())));

        ServiceLoader.load(JeiSubsystem.class)
                .stream()
                .map(ServiceLoader.Provider::get)
                .forEach(system -> system.addExtraInfo((item, text) -> registration.addIngredientInfo(item, VanillaTypes.ITEM_STACK, text)));
    }

    @Override
    public void registerIngredients(IModIngredientRegistration registration) {
        registration.register(
                ENTITY_INGREDIENT,
                BeeRegistry.get().getStreamOfBees().map(b -> new EntityIngredient(b.entityType(), -45.0f)).toList(),
                new EntityIngredientHelper(),
                new EntityRenderer()
        );
    }

    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
        registration.registerSubtypeInterpreter(VanillaTypes.ITEM_STACK,
                com.teamresourceful.resourcefulbees.common.registries.minecraft.ModItems.BEEPEDIA.get(),
                new mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter<>() {
                    @Override
                    public @org.jetbrains.annotations.Nullable Object getSubtypeData(ItemStack stack, mezz.jei.api.ingredients.subtypes.UidContext context) {
                        return isCreativeBeepedia(stack) ? "creative.beepedia" : null;
                    }

                    @Override
                    public @NotNull String getLegacyStringSubtypeInfo(ItemStack stack, mezz.jei.api.ingredients.subtypes.UidContext context) {
                        return isCreativeBeepedia(stack) ? "creative.beepedia" : "";
                    }
                });
    }

    @Override
    public void registerGuiHandlers(@NotNull IGuiHandlerRegistration registration) {
        ServiceLoader.load(JeiSubsystem.class)
                .stream()
                .map(ServiceLoader.Provider::get)
                .forEach(system -> system.addScreenHandlers(registration::addGhostIngredientHandler));
    }

    @Override
    public void onRuntimeAvailable(@NotNull IJeiRuntime runtime) {
        JEICompat.jeiRuntime = runtime;
    }

    public static void searchEntity(EntityType<?> entity) {
        if (jeiRuntime != null) {
            try {
                var focus = jeiRuntime.getJeiHelpers().getFocusFactory().createFocus(RecipeIngredientRole.INPUT, ENTITY_INGREDIENT, new EntityIngredient(entity, -45.0f));
                jeiRuntime.getRecipesGui().show(focus);
            } catch (Exception ignored) {
                //DO Nothing
            }
        }
    }



    /**
     * Port addition: puts the bee's spawn egg in a recipe as a hidden ingredient, so looking up the egg
     * in JEI (left click: recipes, right click: uses) shows the same pages as the bee itself.
     */
    public static void addSpawnEgg(mezz.jei.api.gui.builder.IRecipeLayoutBuilder builder, RecipeIngredientRole role, EntityType<?> type) {
        net.minecraft.world.item.SpawnEggItem egg = net.minecraft.world.item.SpawnEggItem.byId(type);
        if (egg != null) builder.addInvisibleIngredients(role).addItemStack(new ItemStack(egg));
    }

    /** Opens JEI on an item: its recipes (how to get it) or, with uses = true, what it is used in. */
    public static void showItem(ItemStack stack, boolean uses) {
        if (jeiRuntime == null) return;
        try {
            var focus = jeiRuntime.getJeiHelpers().getFocusFactory().createFocus(
                    uses ? RecipeIngredientRole.INPUT : RecipeIngredientRole.OUTPUT, VanillaTypes.ITEM_STACK, stack);
            jeiRuntime.getRecipesGui().show(focus);
        } catch (Exception ignored) {
            // JEI has nothing for this item; stay in the Beepedia
        }
    }

    private static boolean isCreativeBeepedia(ItemStack stack) {
        return com.teamresourceful.resourcefulbees.common.util.ItemTag.has(stack)
                && com.teamresourceful.resourcefulbees.common.util.ItemTag.get(stack).contains(NBTConstants.Beepedia.CREATIVE);
    }

    /** 1.21 returns RecipeHolders; the categories work on the recipes themselves. */
    private static <I extends net.minecraft.world.item.crafting.RecipeInput, T extends net.minecraft.world.item.crafting.Recipe<I>> List<T> values(RecipeManager manager, net.minecraft.world.item.crafting.RecipeType<T> type) {
        return manager.getAllRecipesFor(type).stream().map(net.minecraft.world.item.crafting.RecipeHolder::value).toList();
    }
}
