package com.teamresourceful.resourcefulbees.common.transfer.fluid;

import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * Exposes a FluidContainer as NeoForge IFluidHandler, so pipes and other mods can use it.
 */
public record FluidContainerHandler(FluidContainer container) implements IFluidHandler {

    @Override
    public int getTanks() {
        return container.getSize();
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        return FluidHooks.toFluidStack(container.getFluids().get(tank));
    }

    @Override
    public int getTankCapacity(int tank) {
        return (int) Math.min(Integer.MAX_VALUE, container.getTankCapacity(tank));
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        return container.allowsInsertion();
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        if (!container.allowsInsertion() || resource.isEmpty()) return 0;
        return (int) container.insertFluid(FluidHooks.fromFluidStack(resource), action.simulate());
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        if (!container.allowsExtraction() || resource.isEmpty()) return FluidStack.EMPTY;
        return FluidHooks.toFluidStack(container.extractFluid(FluidHooks.fromFluidStack(resource), action.simulate()));
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        if (!container.allowsExtraction()) return FluidStack.EMPTY;
        for (FluidHolder holder : container.getFluids()) {
            if (!holder.isEmpty()) {
                return FluidHooks.toFluidStack(container.extractFluid(holder.copyWithAmount(maxDrain), action.simulate()));
            }
        }
        return FluidStack.EMPTY;
    }
}
