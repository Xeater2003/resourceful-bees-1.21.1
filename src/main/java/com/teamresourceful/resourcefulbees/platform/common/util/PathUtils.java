package com.teamresourceful.resourcefulbees.platform.common.util;

import com.teamresourceful.resourcefullib.common.exceptions.NotImplementedException;
import com.teamresourceful.resourcefulbees.forge.PathUtilsImpl;

import java.nio.file.Path;

public class PathUtils {

    public static Path getConfigPath() {
        return PathUtilsImpl.getConfigPath();
    }

    public static Path getModPath(String modid) {
        return PathUtilsImpl.getModPath(modid);
    }
}
