package com.teamresourceful.resourcefulbees.common.util;

import com.teamresourceful.resourcefulbees.common.lib.constants.ModConstants;
import net.minecraft.resources.ResourceLocation;

/** ResourceLocation is final since 1.21, so this is now a factory: "path" -> resourcefulbees:path, "ns:path" -> ns:path. */
public final class ModResourceLocation {

    private ModResourceLocation() {
    }

    public static ResourceLocation of(String string) {
        int i = string.indexOf(':');
        if (i < 0) return ResourceLocation.fromNamespaceAndPath(ModConstants.MOD_ID, string);
        String namespace = i == 0 ? ModConstants.MOD_ID : string.substring(0, i);
        return ResourceLocation.fromNamespaceAndPath(namespace, string.substring(i + 1));
    }

    public static ResourceLocation of(String namespace, String path) {
        return ResourceLocation.fromNamespaceAndPath(namespace, path);
    }
}
