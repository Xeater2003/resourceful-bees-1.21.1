package com.teamresourceful.resourcefulbees.common.transfer.energy;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Clearable;

public interface EnergyContainer extends Clearable {

    default EnergyContainer getContainer(Direction direction) {
        return this;
    }

    long insertEnergy(long maxAmount, boolean simulate);

    default long internalInsert(long amount, boolean simulate) {
        return insertEnergy(amount, simulate);
    }

    long extractEnergy(long maxAmount, boolean simulate);

    default long internalExtract(long amount, boolean simulate) {
        return extractEnergy(amount, simulate);
    }

    void setEnergy(long energy);

    long getStoredEnergy();

    long getMaxCapacity();

    long maxInsert();

    long maxExtract();

    boolean allowsInsertion();

    boolean allowsExtraction();

    default EnergySnapshot createSnapshot() {
        long energy = getStoredEnergy();
        return container -> container.setEnergy(energy);
    }

    default void readSnapshot(EnergySnapshot snapshot) {
        snapshot.loadSnapshot(this);
    }

    CompoundTag serialize(CompoundTag tag);

    void deserialize(CompoundTag tag);
}
