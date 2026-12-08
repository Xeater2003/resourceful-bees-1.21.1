package com.teamresourceful.resourcefulbees.common.transfer.energy;

import net.neoforged.neoforge.energy.IEnergyStorage;

/**
 * Exposes an EnergyContainer as NeoForge IEnergyStorage (FE).
 */
public record EnergyContainerHandler(EnergyContainer container) implements IEnergyStorage {

    @Override
    public int receiveEnergy(int toReceive, boolean simulate) {
        return (int) container.insertEnergy(Math.min(toReceive, container.maxInsert()), simulate);
    }

    @Override
    public int extractEnergy(int toExtract, boolean simulate) {
        return (int) container.extractEnergy(Math.min(toExtract, container.maxExtract()), simulate);
    }

    @Override
    public int getEnergyStored() {
        return (int) Math.min(Integer.MAX_VALUE, container.getStoredEnergy());
    }

    @Override
    public int getMaxEnergyStored() {
        return (int) Math.min(Integer.MAX_VALUE, container.getMaxCapacity());
    }

    @Override
    public boolean canExtract() {
        return container.allowsExtraction();
    }

    @Override
    public boolean canReceive() {
        return container.allowsInsertion();
    }
}
