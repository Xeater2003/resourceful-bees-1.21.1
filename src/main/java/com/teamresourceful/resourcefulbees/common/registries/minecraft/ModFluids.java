package com.teamresourceful.resourcefulbees.common.registries.minecraft;

import com.teamresourceful.resourcefullib.common.registry.RegistryEntry;
import net.minecraft.world.level.material.FlowingFluid;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import com.teamresourceful.resourcefulbees.common.lib.constants.ModConstants;
import com.teamresourceful.resourcefullib.common.registry.ResourcefulRegistries;
import com.teamresourceful.resourcefullib.common.registry.ResourcefulRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.material.Fluid;

public final class ModFluids {

    public static final ResourcefulRegistry<Fluid> FLUIDS = ResourcefulRegistries.create(BuiltInRegistries.FLUID, ModConstants.MOD_ID);
    public static final ResourcefulRegistry<Fluid> STILL_HONEY_FLUIDS = ResourcefulRegistries.create(FLUIDS);
    public static final ResourcefulRegistry<Fluid> FLOWING_HONEY_FLUIDS = ResourcefulRegistries.create(FLUIDS);

    public static final RegistryEntry<FlowingFluid> HONEY_STILL = STILL_HONEY_FLUIDS.<FlowingFluid>register("honey", () -> new BaseFlowingFluid.Source(ModFluidProperties.HONEY.fluidProperties()));
    public static final RegistryEntry<FlowingFluid> HONEY_FLOWING = FLOWING_HONEY_FLUIDS.<FlowingFluid>register("honey_flowing", () -> new BaseFlowingFluid.Flowing(ModFluidProperties.HONEY.fluidProperties()));

    static {
        ModFluidProperties.HONEY.setStill(HONEY_STILL);
        ModFluidProperties.HONEY.setFlowing(HONEY_FLOWING);
    }
}