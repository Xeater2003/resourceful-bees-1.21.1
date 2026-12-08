package com.teamresourceful.resourcefulbees.common.transfer;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Container;

public interface SerializableContainer extends Container {

    CompoundTag serialize(CompoundTag tag);

    void deserialize(CompoundTag tag);
}
