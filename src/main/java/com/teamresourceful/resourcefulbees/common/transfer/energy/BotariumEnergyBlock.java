package com.teamresourceful.resourcefulbees.common.transfer.energy;

/**
 * A block entity with energy. Its container is exposed as NeoForge energy capability (see TransferCapabilities).
 */
public interface BotariumEnergyBlock<T extends EnergyContainer> {
    T getEnergyStorage();
}
