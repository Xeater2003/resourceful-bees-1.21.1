package com.teamresourceful.resourcefulbees.common.multiblock.centrifuge;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Casings fill the whole 3x4x3 centrifuge, inside included. */
public class CentrifugeCasingBlock extends MultiblockCentrifugeBlock {

    public CentrifugeCasingBlock(Properties properties, CentrifugeTier tier) {
        super(properties, tier);
    }

    @Override
    public boolean isGoodForInterior() {
        return true;
    }

    @Override
    public boolean isGoodForExterior() {
        return true;
    }

    @Override
    public boolean isGoodForFrame() {
        return true;
    }

    @Override
    public boolean isGoodForCorner() {
        return true;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new CentrifugePartEntity(pos, state);
    }
}
