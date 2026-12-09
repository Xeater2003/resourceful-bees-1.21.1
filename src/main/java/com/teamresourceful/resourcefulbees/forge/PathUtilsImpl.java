package com.teamresourceful.resourcefulbees.forge;

import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;

import java.nio.file.Path;
import java.nio.file.Files;

;

public class PathUtilsImpl {
    public static Path getConfigPath() {
        return FMLPaths.CONFIGDIR.get();
    }

    public static Path getModPath(String modid) {
        Path path = ModList.get().getModFileById(modid).getFile().getFilePath();
        // In dev the mod is the compiled classes folder (build/classes/java/main) and its data files are in build/resources/main.
        // Resourceful Lib reads either a jar or a plain folder, so point it at the resources folder there.
        if (Files.isDirectory(path) && !Files.isDirectory(path.resolve("data"))) {
            Path resources = path.resolve("../../../resources/main").normalize();
            if (Files.isDirectory(resources.resolve("data"))) return resources;
        }
        return path;
    }
}
