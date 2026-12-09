package com.teamresourceful.resourcefulbees.common.multiblock;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A block that is part of a multiblock. Replaces Phosphophyllite's PhosphophylliteBlock: the hooks keep their
 * names ({@link #buildStateDefinition}, {@link #onPlaced}, {@link #onUse}), and {@link IAssemblyStateBlock}
 * blocks get the "assembled" property automatically.
 * <p>
 * Improvement: right-clicking a part of a multiblock that is not assembled tells the player what is wrong and where.
 */
public abstract class MultiblockBlock extends Block implements EntityBlock {

    protected MultiblockBlock(Properties properties) {
        super(properties);
        if (this instanceof IAssemblyStateBlock) {
            registerDefaultState(defaultBlockState().setValue(IAssemblyStateBlock.ASSEMBLED, false));
        }
    }

    @Override
    protected final void createBlockStateDefinition(@NotNull StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        if (this instanceof IAssemblyStateBlock) builder.add(IAssemblyStateBlock.ASSEMBLED);
        buildStateDefinition(builder);
    }

    /** Adds this block's own properties. */
    protected void buildStateDefinition(@NotNull StateDefinition.Builder<Block, BlockState> builder) {}

    public void onPlaced(@NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState state, @Nullable LivingEntity placer, @NotNull ItemStack stack) {}

    /** Right click, with or without an item in hand. PASS lets the core explain an unassembled structure. */
    @NotNull
    public InteractionResult onUse(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull Player player, @NotNull InteractionHand hand, @NotNull BlockHitResult hit) {
        return InteractionResult.PASS;
    }

    @Override
    public void setPlacedBy(@NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState state, @Nullable LivingEntity placer, @NotNull ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        onPlaced(level, pos, state, placer, stack);
    }

    @Override
    protected @NotNull ItemInteractionResult useItemOn(@NotNull ItemStack stack, @NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull Player player, @NotNull InteractionHand hand, @NotNull BlockHitResult hit) {
        InteractionResult result = onUse(state, level, pos, player, hand, hit);
        if (result == InteractionResult.PASS) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (result == InteractionResult.FAIL) return ItemInteractionResult.FAIL;
        if (result == InteractionResult.CONSUME || result == InteractionResult.CONSUME_PARTIAL) return ItemInteractionResult.CONSUME;
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected @NotNull InteractionResult useWithoutItem(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull Player player, @NotNull BlockHitResult hit) {
        InteractionResult result = onUse(state, level, pos, player, InteractionHand.MAIN_HAND, hit);
        if (result != InteractionResult.PASS) return result;
        // holding something: let it be used or placed, so parts can be built against each other
        if (!player.getMainHandItem().isEmpty()) return InteractionResult.PASS;
        if (level.isClientSide()) return isShownAssembled(state) ? InteractionResult.PASS : InteractionResult.SUCCESS;
        if (level.getBlockEntity(pos) instanceof MultiblockPartEntity<?, ?> part) {
            MultiblockController<?, ?, ?> controller = part.nullableController();
            if (controller == null) {
                player.displayClientMessage(MultiblockTranslations.WAITING.copy().withStyle(ChatFormatting.GRAY), true);
                return InteractionResult.SUCCESS;
            }
            if (!controller.isAssembled()) {
                ValidationException error = controller.lastValidationError();
                Component message = error != null ? error.getTextComponent() : MultiblockTranslations.NOT_ASSEMBLED;
                player.displayClientMessage(message.copy().withStyle(ChatFormatting.RED), false);
                return InteractionResult.SUCCESS;
            }
        }
        return InteractionResult.PASS;
    }

    private static boolean isShownAssembled(BlockState state) {
        return state.hasProperty(IAssemblyStateBlock.ASSEMBLED) && state.getValue(IAssemblyStateBlock.ASSEMBLED);
    }
}
