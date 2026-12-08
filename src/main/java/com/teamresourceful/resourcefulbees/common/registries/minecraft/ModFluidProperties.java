package com.teamresourceful.resourcefulbees.common.registries.minecraft;

import com.teamresourceful.resourcefulbees.common.fluids.FluidData;
import com.teamresourceful.resourcefulbees.common.fluids.FluidInfo;
import com.teamresourceful.resourcefulbees.common.lib.constants.ModConstants;
import com.teamresourceful.resourcefullib.common.registry.ResourcefulRegistries;
import com.teamresourceful.resourcefullib.common.registry.ResourcefulRegistry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.pathfinder.PathType;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Fluid types of the mod. In 1.20 these were Botarium FluidData, they are NeoForge FluidTypes now.
 */
public final class ModFluidProperties {

    public static final ResourcefulRegistry<FluidType> TYPES = ResourcefulRegistries.create(NeoForgeRegistries.FLUID_TYPES, ModConstants.MOD_ID);

    private static final List<FluidData> ALL = new ArrayList<>();

    public static final FluidData HONEY = register(new FluidInfo() {
        private final ResourceLocation id = ResourceLocation.fromNamespaceAndPath(ModConstants.MOD_ID, "honey");

        @Override
        public ResourceLocation id() {
            return id;
        }

        @Override
        public FluidType.Properties typeProperties() {
            return FluidType.Properties.create()
                    .descriptionId("fluid_type.resourcefulbees.honey")
                    .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                    .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)
                    .sound(SoundActions.FLUID_VAPORIZE, SoundEvents.FIRE_EXTINGUISH)
                    .density(1450)
                    .temperature(300)
                    .viscosity(5000)
                    .motionScale(0.0115)
                    .fallDistanceModifier(0.15f)
                    .rarity(Rarity.COMMON)
                    .supportsBoating(true)
                    .canHydrate(false)
                    .canDrown(true)
                    .canExtinguish(true)
                    .canPushEntity(true)
                    .canSwim(true)
                    .pathType(PathType.WATER)
                    .adjacentPathType(PathType.WATER_BORDER)
                    .canConvertToSource(false);
        }

        @Override
        public int tickRate() {
            return 20;
        }

        @Override
        public ResourceLocation still() {
            return ResourceLocation.fromNamespaceAndPath(ModConstants.MOD_ID, "block/honey/honey_still");
        }

        @Override
        public ResourceLocation flowing() {
            return ResourceLocation.fromNamespaceAndPath(ModConstants.MOD_ID, "block/honey/honey_flow");
        }

        @Override
        public ResourceLocation overlay() {
            return ResourceLocation.fromNamespaceAndPath(ModConstants.MOD_ID, "block/honey/honey_flow");
        }

        @Override
        public ResourceLocation screenOverlay() {
            return ResourceLocation.fromNamespaceAndPath(ModConstants.MOD_ID, "textures/block/honey/honey_underwater.png");
        }
    });

    private ModFluidProperties() {
    }

    public static FluidData register(FluidInfo info) {
        FluidData data = new FluidData(info);
        data.setType(TYPES.register(info.id().getPath(), () -> new FluidType(info.typeProperties())));
        ALL.add(data);
        return data;
    }

    public static List<FluidData> all() {
        return Collections.unmodifiableList(ALL);
    }
}
