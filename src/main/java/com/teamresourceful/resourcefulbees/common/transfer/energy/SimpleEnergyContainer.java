package com.teamresourceful.resourcefulbees.common.transfer.energy;

import com.teamresourceful.resourcefulbees.common.transfer.fluid.SimpleFluidContainer;
import net.minecraft.nbt.CompoundTag;

public class SimpleEnergyContainer implements EnergyContainer {

    private final long capacity;
    private long energy;

    public SimpleEnergyContainer(long capacity) {
        this.capacity = capacity;
    }

    @Override
    public long insertEnergy(long maxAmount, boolean simulate) {
        long inserted = Math.clamp(maxAmount, 0, capacity - energy);
        if (!simulate) energy += inserted;
        return inserted;
    }

    @Override
    public long extractEnergy(long maxAmount, boolean simulate) {
        long extracted = Math.clamp(maxAmount, 0, energy);
        if (!simulate) energy -= extracted;
        return extracted;
    }

    @Override
    public void setEnergy(long energy) {
        this.energy = energy;
    }

    @Override
    public long getStoredEnergy() {
        return energy;
    }

    @Override
    public long getMaxCapacity() {
        return capacity;
    }

    @Override
    public long maxInsert() {
        return 1024;
    }

    @Override
    public long maxExtract() {
        return 1024;
    }

    @Override
    public boolean allowsInsertion() {
        return true;
    }

    @Override
    public boolean allowsExtraction() {
        return true;
    }

    @Override
    public CompoundTag serialize(CompoundTag root) {
        CompoundTag tag = root.getCompound(SimpleFluidContainer.DATA_KEY);
        tag.putLong("Energy", energy);
        root.put(SimpleFluidContainer.DATA_KEY, tag);
        return root;
    }

    @Override
    public void deserialize(CompoundTag root) {
        energy = root.getCompound(SimpleFluidContainer.DATA_KEY).getLong("Energy");
    }

    @Override
    public void clearContent() {
        energy = 0;
    }
}
