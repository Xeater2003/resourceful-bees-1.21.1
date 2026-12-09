package com.teamresourceful.resourcefulbees.common.multiblock.centrifuge;

import com.teamresourceful.resourcefulbees.common.multiblock.IAssemblyStateBlock;
import com.teamresourceful.resourcefulbees.common.multiblock.IRectangularMultiblockBlock;
import com.teamresourceful.resourcefulbees.common.multiblock.MultiblockBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidUtil;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/** A block of the multiblock centrifuge. Right-clicking any part of an assembled one opens the controller's screen. */
public abstract class MultiblockCentrifugeBlock extends MultiblockBlock implements IRectangularMultiblockBlock, IAssemblyStateBlock {

    private final CentrifugeTier tier;

    protected MultiblockCentrifugeBlock(Properties properties, CentrifugeTier tier) {
        super(properties);
        this.tier = tier;
    }

    public CentrifugeTier getTier() {
        return this.tier;
    }

    /**
     * On a finished centrifuge a right click opens the screen whatever is in hand (buckets fill or empty the tanks);
     * sneak to place a block against it. On an unfinished one, items are used or placed as normal.
     */
    @Override
    public @NotNull InteractionResult onUse(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull Player player, @NotNull InteractionHand hand, @NotNull BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!state.hasProperty(ASSEMBLED) || !state.getValue(ASSEMBLED)) return InteractionResult.PASS;
        if (level.isClientSide()) return InteractionResult.SUCCESS;

        CentrifugeControllerEntity machine = level.getBlockEntity(pos) instanceof CentrifugePartEntity part ? part.machine() : null;
        if (machine == null) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        if (!held.isEmpty() && held.getCapability(Capabilities.FluidHandler.ITEM) != null
                && FluidUtil.interactWithFluidHandler(player, hand, machine.getFluidTanks())) {
            return InteractionResult.SUCCESS;
        }
        if (player instanceof ServerPlayer serverPlayer) machine.openMenu(serverPlayer);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull Item.TooltipContext context, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        tooltip.add(Component.translatable(CentrifugeLang.TOOLTIP_STRUCTURE).withStyle(ChatFormatting.GRAY));
    }
}
