package com.teamresourceful.resourcefulbees.common.transfer.fluid;

import java.util.function.BiPredicate;
import java.util.function.IntToLongFunction;

/**
 * Other blocks can only insert into this container, the block itself can still extract (internalExtract).
 */
public class InsertOnlyFluidContainer extends SimpleFluidContainer {

    public InsertOnlyFluidContainer(IntToLongFunction maxAmount, int tanks, BiPredicate<Integer, FluidHolder> fluidFilter) {
        super(maxAmount, tanks, fluidFilter);
    }

    @Override
    public FluidHolder extractFluid(FluidHolder fluid, boolean simulate) {
        return FluidHooks.emptyFluid();
    }

    @Override
    public FluidHolder internalExtract(FluidHolder fluid, boolean simulate) {
        return extract(fluid, simulate);
    }

    @Override
    public boolean allowsExtraction() {
        return false;
    }
}
