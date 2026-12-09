package com.teamresourceful.resourcefulbees.common.multiblock.centrifuge;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** The controller goes in the middle of a side of the centrifuge and holds its inventory, tanks and energy. */
public class CentrifugeControllerBlock extends MultiblockCentrifugeBlock {

    public CentrifugeControllerBlock(Properties properties, CentrifugeTier tier) {
        super(properties, tier);
        registerDefaultState(defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
    }

    @Override
    protected void buildStateDefinition(@NotNull StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_FACING);
    }

    @Override
    public BlockState getStateForPlacement(@NotNull BlockPlaceContext context) {
        return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, context.getHorizontalDirection().getOpposite());
    }

    /** Only on a side face, not on an edge, corner or inside. Top and bottom faces are refused by the multiblock. */
    @Override
    public boolean isGoodForExterior() {
        return true;
    }

    @Override
    public boolean isGoodForFrame() {
        return false;
    }

    @Override
    public boolean isGoodForCorner() {
        return false;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new CentrifugeControllerEntity(pos, state);
    }

    @Override
    protected void onRemove(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof CentrifugeControllerEntity controller) {
            Containers.dropContents(level, pos, controller.getDrops());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull Item.TooltipContext context, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        tooltip.add(Component.translatable(CentrifugeLang.TOOLTIP_INFO).withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable(CentrifugeLang.TOOLTIP_STRUCTURE).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(CentrifugeLang.TOOLTIP_CONTROLLER).withStyle(ChatFormatting.GRAY));
        CentrifugeTier tier = getTier();
        tooltip.add(Component.translatable(CentrifugeLang.TOOLTIP_STATS, tier.inputs(), tier.tankCapacity(), tier.energyCapacity()).withStyle(ChatFormatting.AQUA));
    }
}
