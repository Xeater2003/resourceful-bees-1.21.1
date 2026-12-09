package com.teamresourceful.resourcefulbees.common.blockentities;

import org.jetbrains.annotations.NotNull;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.HolderLookup;
import com.teamresourceful.resourcefulbees.common.transfer.TransferSaving;
import com.teamresourceful.resourcefulbees.common.blocks.base.InstanceBlockEntityTicker;
import com.teamresourceful.resourcefulbees.common.registries.minecraft.ModBlockEntityTypes;
import com.teamresourceful.resourcefulbees.common.transfer.energy.BotariumEnergyBlock;
import com.teamresourceful.resourcefulbees.common.transfer.energy.ExtractOnlyEnergyContainer;
import com.teamresourceful.resourcefulbees.common.transfer.energy.WrappedBlockEnergyContainer;
import com.teamresourceful.resourcefulbees.common.transfer.energy.EnergyHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class CreativeGenBlockEntity extends BlockEntity implements InstanceBlockEntityTicker, BotariumEnergyBlock<WrappedBlockEnergyContainer> {

    private WrappedBlockEnergyContainer energy;

    public CreativeGenBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntityTypes.CREATIVE_GEN_ENTITY.get(), pos, state);
        getEnergyStorage();
    }

    @Override
    public Side getSide() {
        return Side.SERVER;
    }

    @Override
    public void serverTick(Level level, BlockPos pos, BlockState state) {
        if (level != null) {
            this.energy.setEnergy(Integer.MAX_VALUE);
            EnergyHooks.distributeEnergyNearby(this);
        }
    }

    @Override
    public WrappedBlockEnergyContainer getEnergyStorage() {
        if (energy == null) {
            energy = new WrappedBlockEnergyContainer(this, new ExtractOnlyEnergyContainer(Integer.MAX_VALUE));
        }
        return null;
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider provider) {
        super.saveAdditional(tag, provider);
        TransferSaving.save(this, tag);
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider provider) {
        super.loadAdditional(tag, provider);
        TransferSaving.load(this, tag);
    }
}
