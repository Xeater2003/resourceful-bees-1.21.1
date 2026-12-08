package com.teamresourceful.resourcefulbees.common.blocks.base;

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
}
