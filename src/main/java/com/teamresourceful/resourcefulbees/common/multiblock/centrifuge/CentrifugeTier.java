package com.teamresourceful.resourcefulbees.common.multiblock.centrifuge;

/**
 * The two sizes of the multiblock centrifuge, as in Resourceful Bees 1.16: the same 3x4x3 shape,
 * the elite one with twice the inputs, a bigger tank and buffer, and recipes in 30% of the time.
 */
public enum CentrifugeTier {
    NORMAL(3, 10_000, 50_000, 500, 1.0),
    ELITE(6, 50_000, 100_000, 1_000, 0.3);

    private final int inputs;
    private final int tankCapacity;
    private final int energyCapacity;
    private final int maxEnergyReceive;
    private final double timeMultiplier;

    CentrifugeTier(int inputs, int tankCapacity, int energyCapacity, int maxEnergyReceive, double timeMultiplier) {
        this.inputs = inputs;
        this.tankCapacity = tankCapacity;
        this.energyCapacity = energyCapacity;
        this.maxEnergyReceive = maxEnergyReceive;
        this.timeMultiplier = timeMultiplier;
    }

    public int inputs() {
        return this.inputs;
    }

    /** Three rows of output slots, two columns under each input. */
    public int outputs() {
        return this.inputs * 6;
    }

    /** One fluid tank under each input. */
    public int tanks() {
        return this.inputs;
    }

    public int tankCapacity() {
        return this.tankCapacity;
    }

    public int energyCapacity() {
        return this.energyCapacity;
    }

    public int maxEnergyReceive() {
        return this.maxEnergyReceive;
    }

    public int recipeTime(int baseTime) {
        return Math.max(5, (int) (baseTime * this.timeMultiplier));
    }
}
