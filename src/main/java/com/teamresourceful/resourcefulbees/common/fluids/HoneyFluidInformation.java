package com.teamresourceful.resourcefulbees.common.fluids;

import com.teamresourceful.resourcefulbees.api.data.honey.fluid.HoneyFluidAttributesData;
import com.teamresourceful.resourcefulbees.api.data.honey.fluid.HoneyRenderData;
import com.teamresourceful.resourcefulbees.common.lib.constants.ModConstants;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.FluidType;

public class HoneyFluidInformation extends FluidInfo {

    private final ResourceLocation id;
    private final HoneyRenderData renderData;
    private final HoneyFluidAttributesData attributes;

    public HoneyFluidInformation(String id, HoneyRenderData renderData, HoneyFluidAttributesData attributes) {
        this.id = ResourceLocation.fromNamespaceAndPath(ModConstants.MOD_ID, id);
        this.renderData = renderData;
        this.attributes = attributes;
    }

    @Override
    public FluidType.Properties typeProperties() {
        return FluidType.Properties.create()
                .descriptionId("fluid_type." + id.getNamespace() + "." + id.getPath())
                .lightLevel(attributes.lightLevel())
                .density(attributes.density())
                .temperature(attributes.temperature())
                .viscosity(attributes.viscosity())
                .fallDistanceModifier(attributes.fallDistanceModifier())
                .motionScale(attributes.motionScale())
                .canPushEntity(attributes.canPushEntities())
                .canSwim(attributes.canSwimIn())
                .canDrown(attributes.canDrownIn())
                .canExtinguish(attributes.canExtinguish())
                .canConvertToSource(attributes.canConvertToSource())
                .supportsBoating(attributes.supportsBoating())
                .canHydrate(attributes.canHydrate())
                .sound(SoundActions.BUCKET_FILL, attributes.bucketFill().get())
                .sound(SoundActions.BUCKET_EMPTY, attributes.bucketEmpty().get());
    }

    @Override
    public ResourceLocation id() {
        return this.id;
    }

    @Override
    public int tintColor() {
        return renderData.color().getValue() | 0xff000000;
    }

    @Override
    public ResourceLocation still() {
        return renderData.still();
    }

    @Override
    public ResourceLocation flowing() {
        return renderData.flowing();
    }

    @Override
    public ResourceLocation overlay() {
        return renderData.face();
    }

    @Override
    public ResourceLocation screenOverlay() {
        return renderData.overlay();
    }
}
