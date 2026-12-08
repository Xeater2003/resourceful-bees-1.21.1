package com.teamresourceful.resourcefulbees.common.fluids;

import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.FlowingFluid;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;

import java.util.function.Supplier;

/**
 * Links a fluid type with its fluids, bucket and block. Replaces Botarium's FluidData.
 * The suppliers are set when the parts are registered (see ModFluidProperties / RegistryHandler).
 */
public class FluidData {

    private final FluidInfo info;
    private Supplier<? extends FluidType> type;
    private Supplier<? extends FlowingFluid> still;
    private Supplier<? extends FlowingFluid> flowing;
    private Supplier<? extends Item> bucket;
    private Supplier<? extends LiquidBlock> block;

    public FluidData(FluidInfo info) {
        this.info = info;
    }

    public FluidInfo info() {
        return info;
    }

    public FluidType type() {
        return type.get();
    }

    public FlowingFluid still() {
        return still.get();
    }

    public FlowingFluid flowing() {
        return flowing.get();
    }

    public void setType(Supplier<? extends FluidType> type) {
        this.type = type;
    }

    public void setStill(Supplier<? extends FlowingFluid> still) {
        this.still = still;
    }

    public void setFlowing(Supplier<? extends FlowingFluid> flowing) {
        this.flowing = flowing;
    }

    public void setBucket(Supplier<? extends Item> bucket) {
        this.bucket = bucket;
    }

    public void setBlock(Supplier<? extends LiquidBlock> block) {
        this.block = block;
    }

    public BaseFlowingFluid.Properties fluidProperties() {
        BaseFlowingFluid.Properties properties = new BaseFlowingFluid.Properties(() -> type.get(), () -> still.get(), () -> flowing.get())
                .tickRate(info.tickRate());
        if (bucket != null) {
            properties.bucket(() -> bucket.get());
        }
        if (block != null) {
            properties.block(() -> block.get());
        }
        return properties;
    }
}
