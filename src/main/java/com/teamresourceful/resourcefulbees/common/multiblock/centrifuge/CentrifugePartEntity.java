package com.teamresourceful.resourcefulbees.common.multiblock.centrifuge;

import com.teamresourceful.resourcefulbees.common.multiblock.MultiblockPartEntity;
import com.teamresourceful.resourcefulbees.common.registries.minecraft.ModBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** A casing of the multiblock centrifuge; the controller extends it. */
public class CentrifugePartEntity extends MultiblockPartEntity<CentrifugePartEntity, CentrifugeMultiblock> {

    public CentrifugePartEntity(BlockPos pos, BlockState state) {
        this(ModBlockEntityTypes.CENTRIFUGE_CASING_ENTITY.get(), pos, state);
    }

    protected CentrifugePartEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public @NotNull CentrifugeMultiblock createController() {
        if (this.level == null) throw new IllegalStateException("Centrifuge part at " + getBlockPos() + " has no level");
        return new CentrifugeMultiblock(this.level);
    }

    public CentrifugeTier getTier() {
        return getBlockState().getBlock() instanceof MultiblockCentrifugeBlock block ? block.getTier() : CentrifugeTier.NORMAL;
    }

    /** The controller running the machine, if this part's centrifuge is assembled (server side). */
    @Nullable
    public CentrifugeControllerEntity machine() {
        CentrifugeMultiblock multiblock = nullableController();
        return multiblock == null ? null : multiblock.machine();
    }
}
