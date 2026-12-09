package com.teamresourceful.resourcefulbees.datagen.bases;

import com.teamresourceful.resourcefulbees.common.lib.constants.ModConstants;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.advancements.critereon.ItemPredicate;
import net.minecraft.advancements.critereon.MinMaxBounds;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.advancements.AdvancementProvider;
import net.minecraft.data.advancements.AdvancementSubProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import org.jetbrains.annotations.NotNull;

import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

public abstract class BaseAdvancementProvider extends AdvancementProvider {

    public static final String TRANSLATIONS_PREFIX = "advancements.resourcefulbees.";
    public static final String TITLE_SUFFIX = ".title";
    public static final String DESCRIPTION_SUFFIX = ".description";

    protected BaseAdvancementProvider(net.minecraft.data.PackOutput output, CompletableFuture<HolderLookup.Provider> completableFuture, List<AdvancementGenerator> list) {
        super(output, completableFuture, List.<net.minecraft.data.advancements.AdvancementSubProvider>copyOf(list));
    }

    protected static net.minecraft.advancements.AdvancementHolder createRootAdvancement(Supplier<Item> item, Component title, Component desc, ResourceLocation background, ItemPredicate predicate) {
        return net.minecraft.advancements.Advancement.Builder.advancement()
                .display(item.get().getDefaultInstance(), title, desc, background,
                        net.minecraft.advancements.AdvancementType.TASK, false, false, false)
                .addCriterion("inventory_changed", inventoryTrigger(predicate))
                .build(ResourceLocation.fromNamespaceAndPath(ModConstants.MOD_ID, "resourcefulbees/root"));
    }

    protected static net.minecraft.advancements.Advancement.Builder createAdvancement(ItemStack item, String id, net.minecraft.advancements.AdvancementHolder parent) {
        return net.minecraft.advancements.Advancement.Builder.advancement()
                .display(item, Component.translatable(TRANSLATIONS_PREFIX+id+TITLE_SUFFIX), Component.translatable(TRANSLATIONS_PREFIX+id+DESCRIPTION_SUFFIX), null, net.minecraft.advancements.AdvancementType.TASK, true, true, false)
                .parent(parent);
    }

    protected static net.minecraft.advancements.Advancement.Builder createAdvancement(Supplier<Item> item, String id, net.minecraft.advancements.AdvancementHolder parent) {
        return createAdvancement(item.get().getDefaultInstance(), id, parent);
    }

    protected static net.minecraft.advancements.AdvancementHolder createSimpleAdvancement(Supplier<Item> item, String id, net.minecraft.advancements.AdvancementHolder parent) {
        return createAdvancement(item, id, parent)
                .addCriterion("has_"+id, has(item.get()))
                .build(ResourceLocation.fromNamespaceAndPath(ModConstants.MOD_ID, "resourcefulbees/"+id));
    }

    protected static net.minecraft.advancements.Advancement.Builder createChallengeAchievement(ItemStack item, String id, net.minecraft.advancements.AdvancementHolder parent) {
        return net.minecraft.advancements.Advancement.Builder.advancement()
                .display(item, Component.translatable(TRANSLATIONS_PREFIX+id+TITLE_SUFFIX), Component.translatable(TRANSLATIONS_PREFIX+id+DESCRIPTION_SUFFIX), null, net.minecraft.advancements.AdvancementType.CHALLENGE, true, true, true)
                .parent(parent);
    }

    protected static net.minecraft.advancements.Advancement.Builder createChallengeAchievement(Supplier<Item> item, String id, net.minecraft.advancements.AdvancementHolder parent) {
        return createChallengeAchievement(item.get().getDefaultInstance(), id, parent);
    }

    protected static net.minecraft.advancements.AdvancementHolder createSimpleChallengeAchievement(Supplier<Item> item, String id, net.minecraft.advancements.AdvancementHolder parent) {
        return createChallengeAchievement(item, id, parent)
                .addCriterion("has_"+id, has(item.get()))
                .build(ResourceLocation.fromNamespaceAndPath(ModConstants.MOD_ID, "resourcefulbees/"+id));
    }

    protected static net.minecraft.advancements.Criterion<InventoryChangeTrigger.TriggerInstance> has(ItemLike pItemLike) {
        return inventoryTrigger(ItemPredicate.Builder.item().of(pItemLike).build());
    }

    protected static net.minecraft.advancements.Criterion<InventoryChangeTrigger.TriggerInstance> has(TagKey<Item> pTag) {
        return inventoryTrigger(ItemPredicate.Builder.item().of(pTag).build());
    }

    protected static net.minecraft.advancements.Criterion<InventoryChangeTrigger.TriggerInstance> inventoryTrigger(ItemPredicate... pPredicate) {
        return InventoryChangeTrigger.TriggerInstance.hasItems(pPredicate);
    }

    /** Matches an item whose custom data contains the given tag (1.20's hasNbt). */
    protected static ItemPredicate hasCustomData(Item item, net.minecraft.nbt.CompoundTag tag) {
        return ItemPredicate.Builder.item().of(item)
                .withSubPredicate(net.minecraft.advancements.critereon.ItemSubPredicates.CUSTOM_DATA, net.minecraft.advancements.critereon.ItemCustomDataPredicate.customData(new net.minecraft.advancements.critereon.NbtPredicate(tag)))
                .build();
    }

    protected static ItemPredicate hasCustomData(ItemStack stack) {
        return hasCustomData(stack.getItem(), stack.getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.EMPTY).copyTag());
    }

    public interface AdvancementGenerator extends net.minecraft.data.advancements.AdvancementSubProvider {
        @Override
        default void generate(HolderLookup.@NotNull Provider registries, @NotNull Consumer<net.minecraft.advancements.AdvancementHolder> writer) {
            generate(registries, value -> {
                writer.accept(value);
                return value;
            });
        }

        void generate(HolderLookup.Provider registries, UnaryOperator<net.minecraft.advancements.AdvancementHolder> writer);
    }
}
