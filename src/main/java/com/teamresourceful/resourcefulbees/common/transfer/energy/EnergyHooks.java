package com.teamresourceful.resourcefulbees.common.transfer.energy;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;

public final class EnergyHooks {

    private EnergyHooks() {
    }

    /**
     * Pushes energy from the block into all neighbouring blocks that accept energy.
     * @param amount the max amount per neighbour, -1 for all stored energy
     */
    public static <T extends BlockEntity & BotariumEnergyBlock<?>> void distributeEnergyNearby(T energyBlock, long amount) {
        Level level = energyBlock.getLevel();
        if (level == null) return;
        BlockPos pos = energyBlock.getBlockPos();
        for (Direction direction : Direction.values()) {
            IEnergyStorage target = level.getCapability(Capabilities.EnergyStorage.BLOCK, pos.relative(direction), direction.getOpposite());
            if (target == null || !target.canReceive()) continue;
            EnergyContainer own = energyBlock.getEnergyStorage().getContainer(direction);
            long toMove = amount == -1 ? own.getStoredEnergy() : amount;
            int simulated = (int) own.extractEnergy(Math.min(Integer.MAX_VALUE, toMove), true);
            int accepted = target.receiveEnergy(simulated, true);
            if (accepted <= 0) continue;
            own.extractEnergy(accepted, false);
            target.receiveEnergy(accepted, false);
        }
    }

    public static <T extends BlockEntity & BotariumEnergyBlock<?>> void distributeEnergyNearby(T energyBlock) {
        distributeEnergyNearby(energyBlock, -1);
    }
}
