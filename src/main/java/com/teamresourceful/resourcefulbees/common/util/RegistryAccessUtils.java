package com.teamresourceful.resourcefulbees.common.util;

import net.minecraft.client.Minecraft;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * Since 1.20.5 saving item stacks and text components needs the registries.
 * For code that has no level at hand, this gets them from the running server or the client.
 */
public final class RegistryAccessUtils {

    private RegistryAccessUtils() {
    }

    public static HolderLookup.Provider provider() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) return server.registryAccess();
        if (FMLEnvironment.dist.isClient()) {
            HolderLookup.Provider client = Client.provider();
            if (client != null) return client;
        }
        return RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    }

    private static final class Client {
        private static HolderLookup.Provider provider() {
            Minecraft mc = Minecraft.getInstance();
            return mc != null && mc.level != null ? mc.level.registryAccess() : null; // no Minecraft instance during datagen
        }
    }
}
