package com.teamresourceful.resourcefulbees.common.data;

import com.teamresourceful.resourcefulbees.common.registries.minecraft.ModEntities;
import com.teamresourceful.resourcefulbees.common.registries.minecraft.ModBlocks;
import com.teamresourceful.resourcefulbees.common.registries.minecraft.ModFluids;
import com.teamresourceful.resourcefulbees.common.registries.minecraft.ModItems;
import com.teamresourceful.resourcefullib.common.exceptions.UtilityClassException;
import com.teamresourceful.resourcefullib.common.registry.RegistryEntry;
import com.teamresourceful.resourcefullib.common.registry.ResourcefulRegistry;
//import net.minecraft.resources.ResourceLocation;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class DataGen {

    private DataGen() throws UtilityClassException {
        throw new UtilityClassException();
    }

    private static final Map<ResourceLocation, Set<ResourceLocation>> TAGS = new HashMap<>();

    public static Map<ResourceLocation, Set<ResourceLocation>> getTags() {
        return Collections.unmodifiableMap(TAGS);
    }

    public static void generateCommonData() {
        generateTags(ModEntities.BEES, ResourceLocation.parse("tags/entity_types/beehive_inhabitors.json"));

        generateTags(ModItems.HONEYCOMB_BLOCK_ITEMS, ResourceLocation.fromNamespaceAndPath("c", "tags/item/storage_blocks/honeycombs.json"));
        generateTags(ModBlocks.HONEYCOMB_BLOCKS, ResourceLocation.fromNamespaceAndPath("c", "tags/block/storage_blocks/honeycombs.json"));
        generateTags(ModItems.HONEYCOMB_ITEMS, ResourceLocation.fromNamespaceAndPath("c", "tags/item/honeycombs.json"));

        //custom honey data
        generateTags(ModItems.HONEY_BOTTLE_ITEMS, ResourceLocation.fromNamespaceAndPath("c", "tags/item/honey_bottles.json"));
        generateTags(ModItems.HONEY_BUCKET_ITEMS, ResourceLocation.fromNamespaceAndPath("c", "tags/item/buckets/honey.json"));

        generateTags(ModBlocks.HONEY_BLOCKS, ResourceLocation.fromNamespaceAndPath("c", "tags/block/honey_blocks.json"));
        generateTags(ModItems.HONEY_BLOCK_ITEMS, ResourceLocation.fromNamespaceAndPath("c", "tags/item/honey_blocks.json"));
        generateHoneyTags();
    }

    private static void generateHoneyTags() {
        TAGS.put(ResourceLocation.fromNamespaceAndPath("c", "tags/fluid/honey.json"),
                Stream.concat(ModFluids.FLOWING_HONEY_FLUIDS.getEntries().stream(), ModFluids.STILL_HONEY_FLUIDS.getEntries().stream())
                        .map(RegistryEntry::getId)
                        .collect(Collectors.toSet()));
    }

    private static void generateTags(ResourcefulRegistry<?> register, ResourceLocation resourceLocation) {
        TAGS.put(resourceLocation,
                register.stream()
                        .map(RegistryEntry::getId)
                        .collect(Collectors.toSet()));
    }
}
