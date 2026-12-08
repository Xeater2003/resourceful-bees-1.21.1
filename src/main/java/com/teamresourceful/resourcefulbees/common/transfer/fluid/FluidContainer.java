package com.teamresourceful.resourcefulbees.common.transfer.fluid;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Clearable;

import java.util.List;

public interface FluidContainer extends Clearable {

    long insertFluid(FluidHolder fluid, boolean simulate);

    default long internalInsert(FluidHolder fluid, boolean simulate) {
        return insertFluid(fluid, simulate);
    }

    FluidHolder extractFluid(FluidHolder fluid, boolean simulate);

    default FluidHolder internalExtract(FluidHolder fluid, boolean simulate) {
        return extractFluid(fluid, simulate);
    }

    void setFluid(int slot, FluidHolder fluid);

    List<FluidHolder> getFluids();

    int getSize();

    boolean isEmpty();

    FluidContainer copy();

    long getTankCapacity(int tankSlot);

    void fromContainer(FluidContainer container);

    long extractFromSlot(FluidHolder fluidHolder, FluidHolder toInsert, Runnable snapshot);

    boolean allowsInsertion();

    boolean allowsExtraction();

    default FluidContainer getContainer(Direction direction) {
        return this;
    }

    FluidSnapshot createSnapshot();

    default void readSnapshot(FluidSnapshot snapshot) {
        snapshot.loadSnapshot(this);
    }

    CompoundTag serialize(CompoundTag tag);

    void deserialize(CompoundTag tag);
}
