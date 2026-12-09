package com.teamresourceful.resourcefulbees.mixin.common;

import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** In 1.20.5+ BeeData holds an Occupant (entity data + min ticks) plus its own tick counter. */
@Mixin(BeehiveBlockEntity.BeeData.class)
public interface BeehiveBeeDataAccessor {

    @Accessor
    int getTicksInHive();

    @Accessor
    void setTicksInHive(int ticksInHive);

    @Accessor
    BeehiveBlockEntity.Occupant getOccupant();
}
