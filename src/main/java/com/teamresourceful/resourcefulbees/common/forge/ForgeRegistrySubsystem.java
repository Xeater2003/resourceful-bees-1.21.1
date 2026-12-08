package com.teamresourceful.resourcefulbees.common.forge;

import com.teamresourceful.resourcefulbees.common.modifiers.BeeBiomeModifier;
import com.teamresourceful.resourcefulbees.common.modifiers.BeeNestBiomeModifier;

import com.mojang.serialization.Codec;
import com.teamresourceful.resourcefulbees.common.lib.constants.ModConstants;
import com.teamresourceful.resourcefulbees.common.subsystems.RegistrySubsystem;
import com.teamresourceful.resourcefulbees.common.world.biome.modifiers.BeeBiomeModifier;
import com.teamresourceful.resourcefulbees.common.world.biome.modifiers.BeeNestBiomeModifier;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.fml.javafmlmod.FMLJavaModLoadingContext;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.ForgeRegistries;
import net.neoforged.neoforge.registries.RegistryObject;

public class ForgeRegistrySubsystem implements RegistrySubsystem {

    public static final DeferredRegister<Codec<? extends BiomeModifier>> MODIFIERS = DeferredRegister.create(ForgeRegistries.Keys.BIOME_MODIFIER_SERIALIZERS, ModConstants.MOD_ID);

    public static final RegistryObject<Codec<BeeNestBiomeModifier>> NEST_MODIFIER = MODIFIERS.register("nests", BeeNestBiomeModifier::makeCodec);
    public static final RegistryObject<Codec<BeeBiomeModifier>> SPAWN_MODIFIER = MODIFIERS.register("spawns", BeeBiomeModifier::customBeeCodec);
    public static final RegistryObject<Codec<BeeBiomeModifier>> DEV_SPAWN_MODIFIER = MODIFIERS.register("dev_spawns", BeeBiomeModifier::devBeeCodec);
    public static final RegistryObject<Codec<BeeBiomeModifier>> SUPPORTER_SPAWN_MODIFIER = MODIFIERS.register("supporter_spawns", BeeBiomeModifier::supporterBeeCodec);

    @Override
    public void init() {
        MODIFIERS.register(FMLJavaModLoadingContext.get().getModEventBus());
    }
}
