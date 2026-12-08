package com.teamresourceful.resourcefulbees.common.fluids;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.fluids.FluidType;

/**
 * The properties and textures of a fluid of this mod.
 * Replaces Botarium's FluidInformation/FluidProperties, which don't exist for 1.21.1.
 */
public abstract class FluidInfo {

    public abstract ResourceLocation id();

    /** The NeoForge fluid type properties (density, viscosity, sounds, ...) */
    public abstract FluidType.Properties typeProperties();

    public abstract ResourceLocation still();

    public abstract ResourceLocation flowing();

    public abstract ResourceLocation overlay();

    public abstract ResourceLocation screenOverlay();

    public int tintColor() {
        return 0xFFFFFFFF;
    }

    public int tickRate() {
        return 5;
    }
}
