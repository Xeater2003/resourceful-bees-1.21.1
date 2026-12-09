package com.teamresourceful.resourcefulbees.common.multiblock;

import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** A multiblock part whose block state shows whether the structure is assembled ("assembled" property). */
public interface IAssemblyStateBlock {
    BooleanProperty ASSEMBLED = BooleanProperty.create("assembled");
}
