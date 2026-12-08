package com.teamresourceful.resourcefulbees.common.util;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.jetbrains.annotations.Nullable;

/**
 * Replacement for the item stack NBT tag, which was removed in 1.20.5.
 * The mod's item data is kept in the minecraft:custom_data component, with the same structure as the old tag.
 * <p>
 * Like the old methods, the returned tags are "live": changing them changes the stack. To make that safe,
 * the stack gets its own copy of the data before the tag is returned.
 */
public final class ItemTag {

    private ItemTag() {
    }

    public static boolean has(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && !data.isEmpty();
    }

    /** Same as the old stack.getTag() */
    @Nullable
    @SuppressWarnings("deprecation")
    public static CompoundTag get(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null || data.isEmpty()) return null;
        CustomData own = CustomData.of(data.copyTag());
        stack.set(DataComponents.CUSTOM_DATA, own);
        return own.getUnsafe();
    }

    /** Same as the old stack.getOrCreateTag() */
    @SuppressWarnings("deprecation")
    public static CompoundTag getOrCreate(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        CustomData own = CustomData.of(data == null ? new CompoundTag() : data.copyTag());
        stack.set(DataComponents.CUSTOM_DATA, own);
        return own.getUnsafe();
    }

    /** Same as the old stack.setTag(tag) */
    public static void set(ItemStack stack, @Nullable CompoundTag tag) {
        if (tag == null) {
            stack.remove(DataComponents.CUSTOM_DATA);
        } else {
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        }
    }

    /** Same as the old stack.getTagElement(key) */
    @Nullable
    public static CompoundTag getElement(ItemStack stack, String key) {
        CompoundTag tag = get(stack);
        return tag != null && tag.contains(key, 10) ? tag.getCompound(key) : null;
    }

    /** Same as the old stack.getOrCreateTagElement(key) */
    public static CompoundTag getOrCreateElement(ItemStack stack, String key) {
        CompoundTag tag = getOrCreate(stack);
        if (!tag.contains(key, 10)) {
            tag.put(key, new CompoundTag());
        }
        return tag.getCompound(key);
    }

    /** Same as the old stack.removeTagKey(key) */
    public static void removeKey(ItemStack stack, String key) {
        CompoundTag tag = get(stack);
        if (tag != null) {
            tag.remove(key);
            if (tag.isEmpty()) stack.remove(DataComponents.CUSTOM_DATA);
        }
    }
}
