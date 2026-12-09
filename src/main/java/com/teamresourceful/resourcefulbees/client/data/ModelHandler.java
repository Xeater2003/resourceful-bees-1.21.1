package com.teamresourceful.resourcefulbees.client.data;

import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;
import com.teamresourceful.resourcefulbees.client.util.ClientRenderUtils;
import com.teamresourceful.resourcefulbees.common.lib.constants.ModConstants;
import com.teamresourceful.resourcefulbees.common.registries.minecraft.ModBlocks;
import com.teamresourceful.resourcefulbees.common.registries.minecraft.ModItems;
import com.teamresourceful.resourcefulbees.common.util.ModResourceLocation;
import com.teamresourceful.resourcefulbees.platform.client.events.ModelBakingCompletedEvent;
import com.teamresourceful.resourcefulbees.platform.client.events.ModelModifyResultEvent;
import com.teamresourceful.resourcefulbees.platform.client.events.RegisterAdditionaModelsEvent;
import com.teamresourceful.resourcefullib.common.exceptions.UtilityClassException;
import com.teamresourceful.resourcefullib.common.registry.RegistryEntry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

import java.util.Map;

public final class ModelHandler {

    /**
     * Template model (loaded standalone) -> the generated items/block states that fall back to it.
     * 1.21 only loads extra models as "standalone" ModelResourceLocations, so the templates are loaded by model path
     * (e.g. resourcefulbees:item/honeycomb) instead of as item/block state locations like in 1.20.
     */
    private static final Multimap<ModelResourceLocation, ModelResourceLocation> MODEL_MAP = LinkedHashMultimap.create();
    private static final String ITEM_MODEL_PATH = "models/item/";
    private static final String JSON_FILE_EXTENSION = ".json";

    private ModelHandler() throws UtilityClassException {
        throw new UtilityClassException();
    }

    private static ResourceLocation withPrefix(ResourceLocation id, String prefix) {
        return ResourceLocation.fromNamespaceAndPath(id.getNamespace(), prefix + id.getPath());
    }

    private static void registerGenericBlockState(RegisterAdditionaModelsEvent event, RegistryEntry<Block> block, ResourceLocation parentModel, ResourceManager resourceManager) {
        if (resourceManager.getResource(ResourceLocation.fromNamespaceAndPath(ModConstants.MOD_ID, "blockstates/" + block.getId().getPath() + JSON_FILE_EXTENSION)).isEmpty()) {
            ResourceLocation template = withPrefix(parentModel, "block/");
            event.register(template);
            block.get().getStateDefinition().getPossibleStates().forEach(state ->
                MODEL_MAP.put(ModelResourceLocation.standalone(template), BlockModelShaper.stateToModelLocation(block.getId(), state))
            );
        }
    }

    private static void registerGenericItem(RegisterAdditionaModelsEvent event, RegistryEntry<Item> item, ResourceLocation parentModel, ResourceManager resourceManager) {
        if (resourceManager.getResource(ResourceLocation.fromNamespaceAndPath(ModConstants.MOD_ID, ITEM_MODEL_PATH + item.getId().getPath() + JSON_FILE_EXTENSION)).isEmpty()) {
            ResourceLocation template = withPrefix(parentModel, "item/");
            event.register(template);
            MODEL_MAP.put(ModelResourceLocation.standalone(template), ModelResourceLocation.inventory(item.getId()));
        }
    }

    public static void onAddAdditional(RegisterAdditionaModelsEvent event) {
        ResourceManager resourceManager = Minecraft.getInstance().getResourceManager();

        ModItems.HONEYCOMB_ITEMS.getEntries().forEach(comb -> registerGenericItem(event, comb, ModResourceLocation.of("honeycomb"), resourceManager));
        ModItems.HONEYCOMB_BLOCK_ITEMS.getEntries().forEach(combBlock -> registerGenericItem(event, combBlock, ModResourceLocation.of("honeycomb_block"), resourceManager));

        ModItems.HONEY_BLOCK_ITEMS.getEntries().forEach(honeyBlock -> registerGenericItem(event, honeyBlock, ModResourceLocation.of("honey_block"), resourceManager));
        ModItems.HONEY_BUCKET_ITEMS.getEntries().forEach(bucket -> registerGenericItem(event, bucket, ModResourceLocation.of("custom_honey_fluid_bucket"), resourceManager));
        ModItems.HONEY_BOTTLE_ITEMS.getEntries().forEach(bucket -> registerGenericItem(event, bucket, ModResourceLocation.of("honey_bottle"), resourceManager));

        ModItems.SPAWN_EGG_ITEMS.getEntries().forEach(egg -> registerGenericItem(event, egg, ResourceLocation.withDefaultNamespace("template_spawn_egg"), resourceManager));

        ModBlocks.HONEYCOMB_BLOCKS.getEntries().forEach(combBlock -> registerGenericBlockState(event, combBlock, ModResourceLocation.of("honeycomb_block"), resourceManager));

        ModBlocks.HONEY_BLOCKS.getEntries().forEach(honeyBlock -> registerGenericBlockState(event, honeyBlock, ModResourceLocation.of("honey_block"), resourceManager));
    }

    public static void onModifyModel(ModelModifyResultEvent event) {
        Map<ModelResourceLocation, BakedModel> modelRegistry = event.models();
        BakedModel missingModel = modelRegistry.get(ModelBakery.MISSING_MODEL_VARIANT);
        MODEL_MAP.asMap().forEach(((template, locations) -> {
            BakedModel defaultModel = modelRegistry.getOrDefault(template, missingModel);
            locations.forEach(modelLocation ->
                    modelRegistry.compute(modelLocation, (location, bakedModel) -> {
                        // generated items and blocks have no model of their own, so they use the template's
                        if (bakedModel == null || bakedModel.getParticleIcon().contents().name().equals(MissingTextureAtlasSprite.getLocation())) {
                            return defaultModel;
                        }
                        return bakedModel;
                    })
            );
        }));
    }

    public static void onModelBake(ModelBakingCompletedEvent event) {
        ClientRenderUtils.DEFAULT_TEXTURER.clear();
    }
}
