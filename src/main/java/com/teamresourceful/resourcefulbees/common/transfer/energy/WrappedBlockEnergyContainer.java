package com.teamresourceful.resourcefulbees.common.transfer.energy;

import com.teamresourceful.resourcefulbees.common.transfer.Updatable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;

public record WrappedBlockEnergyContainer(BlockEntity blockEntity, EnergyContainer container) implements EnergyContainer, Updatable<BlockEntity> {

    @Override
    public long insertEnergy(long amount, boolean simulate) {
        return container.insertEnergy(amount, simulate);
    }

    @Override
    public long extractEnergy(long amount, boolean simulate) {
        return container.extractEnergy(amount, simulate);
    }

    @Override
    public long internalInsert(long amount, boolean simulate) {
        long inserted = container.internalInsert(amount, simulate);
        if (!simulate) update(blockEntity);
        return inserted;
    }

    @Override
    public long internalExtract(long amount, boolean simulate) {
        long extracted = container.internalExtract(amount, simulate);
        if (!simulate) update(blockEntity);
        return extracted;
    }

    @Override
    public void setEnergy(long energy) {
        container.setEnergy(energy);
    }

    @Override
    public long getStoredEnergy() {
        return container.getStoredEnergy();
    }

    @Override
    public long getMaxCapacity() {
        return container.getMaxCapacity();
    }

    @Override
    public long maxInsert() {
        return container.maxInsert();
    }

    @Override
    public long maxExtract() {
        return container.maxExtract();
    }

    @Override
    public boolean allowsInsertion() {
        return container.allowsInsertion();
    }

    @Override
    public boolean allowsExtraction() {
        return container.allowsExtraction();
    }

    @Override
    public EnergySnapshot createSnapshot() {
        return container.createSnapshot();
    }

    @Override
    public CompoundTag serialize(CompoundTag tag) {
        return container.serialize(tag);
    }

    @Override
    public void deserialize(CompoundTag tag) {
        container.deserialize(tag);
    }

    @Override
    public void update(BlockEntity block) {
        block.setChanged();
        if (block.getLevel() != null) {
            block.getLevel().sendBlockUpdated(block.getBlockPos(), block.getBlockState(), block.getBlockState(), Block.UPDATE_ALL);
        }
    }

    @Override
    public void clearContent() {
        container.clearContent();
    }
}
