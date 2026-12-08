package com.teamresourceful.resourcefulbees.common.transfer.fluid;

/**
 * A block entity with a fluid container. Its container is exposed as NeoForge fluid handler capability (see TransferCapabilities).
 */
public interface BotariumFluidBlock<T extends FluidContainer> {
    T getFluidContainer();
}
