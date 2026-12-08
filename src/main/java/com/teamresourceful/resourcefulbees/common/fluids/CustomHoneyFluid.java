package com.teamresourceful.resourcefulbees.common.fluids;

import com.teamresourceful.resourcefulbees.api.data.honey.fluid.HoneyFluidData;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;

public interface CustomHoneyFluid {

    HoneyFluidData getHoneyData();

    class Flowing extends BaseFlowingFluid.Flowing implements CustomHoneyFluid {

        private final HoneyFluidData data;

        public Flowing(HoneyFluidData honeyData, FluidData data) {
            super(data.fluidProperties());
            this.data = honeyData;
        }

        @Override
        public HoneyFluidData getHoneyData() {
            return data;
        }
    }

    class Source extends BaseFlowingFluid.Source implements CustomHoneyFluid {

        private final HoneyFluidData data;

        public Source(HoneyFluidData honeyData, FluidData data) {
            super(data.fluidProperties());
            this.data = honeyData;
        }

        @Override
        public HoneyFluidData getHoneyData() {
            return data;
        }
    }
}
