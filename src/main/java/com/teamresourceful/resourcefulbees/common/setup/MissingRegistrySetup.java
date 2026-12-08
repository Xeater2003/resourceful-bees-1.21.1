package com.teamresourceful.resourcefulbees.common.setup;

import com.teamresourceful.resourcefulbees.api.registry.BeeRegistry;
import com.teamresourceful.resourcefulbees.api.registry.HoneyRegistry;
import com.teamresourceful.resourcefulbees.api.registry.HoneycombRegistry;
import com.teamresourceful.resourcefulbees.common.lib.constants.ModConstants;
import com.teamresourceful.resourcefulbees.platform.common.util.PathUtils;
import com.teamresourceful.resourcefullib.common.exceptions.UtilityClassException;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;

/**
 * Remembers the bee, honey and honeycomb types of the last run and warns when some of them are missing now.
 * In 1.20 the list was stored in Resourceful Lib's YABN format, which doesn't exist anymore,
 * so it is stored as NBT now (registry.dat, same keys: b = bees, h = honeys, c = combs).
 */
public final class MissingRegistrySetup {

    private static boolean anyRegistriesMissing = false;

    private MissingRegistrySetup() throws UtilityClassException {
        throw new UtilityClassException();
    }

    public static void checkMissingRegistries() {
        Path registryCheckFile = PathUtils.getConfigPath().toAbsolutePath().resolve(ModConstants.MOD_ID).resolve("registry.dat");
        if (Files.exists(registryCheckFile)) {
            try {
                CompoundTag tag = NbtIo.readCompressed(registryCheckFile, NbtAccounter.unlimitedHeap());
                warnMissing(tag, "b", "bees", type -> BeeRegistry.get().containsBeeType(type));
                warnMissing(tag, "h", "honeys", type -> HoneyRegistry.get().containsHoney(type));
                warnMissing(tag, "c", "combs", type -> HoneycombRegistry.get().containsHoneycomb(type));
            } catch (Exception e) {
                ModConstants.LOGGER.error("Failed to read registry check file. Registries may be missing.");
                if (ModConstants.LOGGER.isDebugEnabled())
                    e.printStackTrace();
            }
        }

        CompoundTag tag = new CompoundTag();
        tag.put("b", toList(BeeRegistry.get().getBeeTypes()));
        tag.put("h", toList(HoneyRegistry.get().getHoneyTypes()));
        tag.put("c", toList(HoneycombRegistry.get().getHoneycombTypes()));
        try {
            Files.createDirectories(registryCheckFile.getParent());
            NbtIo.writeCompressed(tag, registryCheckFile);
        } catch (Exception e) {
            ModConstants.LOGGER.error("Failed to write registry check file. Registries may be missing next run!");
        }
    }

    private static void warnMissing(CompoundTag tag, String key, String name, Predicate<String> exists) {
        StringBuilder missing = new StringBuilder();
        for (String type : getStrings(tag.getList(key, Tag.TAG_STRING))) {
            if (!exists.test(type)) {
                anyRegistriesMissing = true;
                missing.append("    - ").append(type).append("\n");
            }
        }
        if (!missing.isEmpty()) ModConstants.LOGGER.warn("\nThe following {} are missing from the registry: \n {}", name, missing);
    }

    private static ListTag toList(Collection<String> values) {
        ListTag list = new ListTag();
        values.forEach(value -> list.add(StringTag.valueOf(value)));
        return list;
    }

    private static List<String> getStrings(ListTag list) {
        List<String> strings = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            strings.add(list.getString(i));
        }
        return strings;
    }

    public static boolean isMissingRegistries() {
        return anyRegistriesMissing;
    }
}
