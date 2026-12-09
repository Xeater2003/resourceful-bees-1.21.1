package com.teamresourceful.resourcefulbees.common.registries;

import com.teamresourceful.resourcefullib.common.registry.ResourcefulRegistries;
import com.teamresourceful.resourcefullib.common.registry.ResourcefulRegistry;
import net.minecraft.core.Registry;

public final class RegistryHelper {

    private RegistryHelper() {
    }

    public static <T> ResourcefulRegistry<T> create(Registry<T> registry, String id) {
        // NeoForge uses deferred registers like Forge did; the delayed wrapper that used to be here was only needed on Fabric
        return ResourcefulRegistries.create(registry, id);
    }
}
