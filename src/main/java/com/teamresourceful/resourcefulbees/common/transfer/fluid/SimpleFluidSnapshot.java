package com.teamresourceful.resourcefulbees.common.transfer.fluid;

import java.util.ArrayList;
import java.util.List;

public class SimpleFluidSnapshot implements FluidSnapshot {

    private final List<FluidHolder> fluids = new ArrayList<>();

    public SimpleFluidSnapshot(FluidContainer container) {
        for (FluidHolder holder : container.getFluids()) {
            fluids.add(holder.copyHolder());
        }
    }

    @Override
    public void loadSnapshot(FluidContainer container) {
        for (int i = 0; i < fluids.size() && i < container.getSize(); i++) {
            container.setFluid(i, fluids.get(i).copyHolder());
        }
    }
}
