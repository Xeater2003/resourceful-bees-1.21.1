package com.teamresourceful.resourcefulbees.common.blocks.base;

import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.BlockPos;
import com.teamresourceful.resourcefulbees.common.lib.constants.NBTConstants;
import com.teamresourceful.resourcefulbees.common.util.ItemTag;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;

public final class BlockUtils {

    private BlockUtils() {
    }

    /**
     * Block#use was split into useItemOn and useWithoutItem in 1.20.5.
     * The blocks keep their 1.20 logic (useBlock, called for both hands like before) and convert the result with this.
     */
    public static ItemInteractionResult toItemResult(InteractionResult result) {
        return switch (result) {
            case SUCCESS, SUCCESS_NO_ITEM_USED -> ItemInteractionResult.SUCCESS;
            case CONSUME -> ItemInteractionResult.CONSUME;
            case CONSUME_PARTIAL -> ItemInteractionResult.CONSUME_PARTIAL;
            case FAIL -> ItemInteractionResult.FAIL;
            case PASS -> ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        };
    }

    /**
     * Forge 1.20 loaded an item's "BlockEntityTag" into the placed block entity. 1.21 uses the block_entity_data
     * component instead, so blocks whose drops keep their contents (loot tables write custom_data.BlockEntityTag) call this from setPlacedBy.
     */
    public static void loadBlockEntityTag(Level level, BlockPos pos, ItemStack stack) {
        if (level.isClientSide() || !ItemTag.has(stack)) return;
        CompoundTag stackTag = ItemTag.get(stack);
        if (stackTag == null || !stackTag.contains(NBTConstants.NBT_BLOCK_ENTITY_TAG)) return;
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity == null) return;
        CompoundTag data = blockEntity.saveWithoutMetadata(level.registryAccess());
        data.merge(stackTag.getCompound(NBTConstants.NBT_BLOCK_ENTITY_TAG));
        blockEntity.loadWithComponents(data, level.registryAccess());
        blockEntity.setChanged();
    }
}
