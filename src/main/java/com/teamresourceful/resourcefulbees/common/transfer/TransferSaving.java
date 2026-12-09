package com.teamresourceful.resourcefulbees.common.transfer;

import com.teamresourceful.resourcefulbees.common.transfer.energy.BotariumEnergyBlock;
import com.teamresourceful.resourcefulbees.common.transfer.fluid.BotariumFluidBlock;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Botarium saved a block entity's items, fluids and energy for it on Forge (through capabilities).
 * NeoForge 1.21 capabilities aren't saved, so block entities call these from saveAdditional/loadAdditional.
 * The NBT layout is the same as Botarium's, so blocks placed in 1.20 keep their contents.
 */
public final class TransferSaving {

    private TransferSaving() {
    }

    public static void save(BlockEntity entity, CompoundTag tag) {
        if (entity instanceof ItemContainerBlock block && block.getContainer() != null) block.getContainer().serialize(tag);
        if (entity instanceof BotariumFluidBlock<?> block && block.getFluidContainer() != null) block.getFluidContainer().serialize(tag);
        if (entity instanceof BotariumEnergyBlock<?> block && block.getEnergyStorage() != null) block.getEnergyStorage().serialize(tag);
    }

    public static void load(BlockEntity entity, CompoundTag tag) {
        if (entity instanceof ItemContainerBlock block && block.getContainer() != null) block.getContainer().deserialize(tag);
        if (entity instanceof BotariumFluidBlock<?> block && block.getFluidContainer() != null) block.getFluidContainer().deserialize(tag);
        if (entity instanceof BotariumEnergyBlock<?> block && block.getEnergyStorage() != null) block.getEnergyStorage().deserialize(tag);
    }
}
