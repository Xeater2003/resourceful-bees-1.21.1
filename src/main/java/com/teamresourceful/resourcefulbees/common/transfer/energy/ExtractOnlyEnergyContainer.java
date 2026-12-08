package com.teamresourceful.resourcefulbees.common.transfer.energy;

/**
 * Other blocks can only extract energy, the block itself can still insert (internalInsert).
 */
public class ExtractOnlyEnergyContainer extends SimpleEnergyContainer {

    public ExtractOnlyEnergyContainer(long capacity) {
        super(capacity);
    }

    @Override
    public long maxInsert() {
        return 0;
    }

    @Override
    public boolean allowsInsertion() {
        return false;
    }

    @Override
    public long insertEnergy(long maxAmount, boolean simulate) {
        return 0;
    }

    @Override
    public long internalInsert(long maxAmount, boolean simulate) {
        return super.insertEnergy(maxAmount, simulate);
    }
}
