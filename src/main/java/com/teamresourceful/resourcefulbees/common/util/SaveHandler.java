package com.teamresourceful.resourcefulbees.common.util;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;

import java.util.function.Supplier;

/**
 * Replaces Resourceful Lib 2's SaveHandler (removed in Resourceful Lib 3): world data stored once per server
 * in the overworld, with a separate in-memory instance on the client.
 */
public abstract class SaveHandler extends SavedData {

    public abstract void loadData(CompoundTag tag);

    public abstract void saveData(CompoundTag tag);

    @Override
    public @NotNull CompoundTag save(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider provider) {
        saveData(tag);
        return tag;
    }

    protected static <T extends SaveHandler> T read(Level level, T clientSide, Supplier<T> creator, String name) {
        if (!(level instanceof ServerLevel serverLevel)) return clientSide;
        return serverLevel.getServer().overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(creator, (tag, provider) -> {
                    T data = creator.get();
                    data.loadData(tag);
                    return data;
                }, null),
                name
        );
    }
}
