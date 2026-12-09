package com.teamresourceful.resourcefulbees.common.multiblock.centrifuge;

import com.teamresourceful.resourcefulbees.common.multiblock.MultiblockController;
import com.teamresourceful.resourcefulbees.common.multiblock.ValidationException;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3i;
import org.joml.Vector3ic;

/**
 * The structure of a multiblock centrifuge: a solid 3x3 block, 4 tall, of casings with one controller on a side.
 * The machine itself (inventory, tanks, energy) lives in the controller block entity, so breaking a casing
 * only pauses it.
 */
public class CentrifugeMultiblock extends MultiblockController<CentrifugePartEntity, MultiblockCentrifugeBlock, CentrifugeMultiblock> {

    private static final Vector3i SIZE = new Vector3i(3, 4, 3);

    @Nullable
    private CentrifugeControllerEntity controller;
    private int controllers = 0;

    public CentrifugeMultiblock(@NotNull Level world) {
        super(world, CentrifugePartEntity.class, MultiblockCentrifugeBlock.class);
    }

    @Override
    public @Nullable Vector3ic minSize() {
        return SIZE;
    }

    @Override
    public @Nullable Vector3ic maxSize() {
        return SIZE;
    }

    @Override
    protected void onPartAdded(@NotNull CentrifugePartEntity part) {
        if (part instanceof CentrifugeControllerEntity entity) {
            this.controllers++;
            this.controller = entity;
        }
    }

    @Override
    protected void onPartRemoved(@NotNull CentrifugePartEntity part) {
        if (part instanceof CentrifugeControllerEntity entity) {
            this.controllers--;
            if (this.controller == entity) {
                this.controller = null;
                for (CentrifugePartEntity other : this.blocks) {
                    if (other instanceof CentrifugeControllerEntity next) this.controller = next;
                }
            }
        }
    }

    @Override
    public void validateStage1() throws ValidationException {
        if (this.controller == null) throw new ValidationException(Component.translatable(CentrifugeLang.NO_CONTROLLER));
        if (this.controllers > 1) throw new ValidationException(Component.translatable(CentrifugeLang.TOO_MANY_CONTROLLERS));
        int y = this.controller.getBlockPos().getY();
        if (y == min().y() || y == max().y()) {
            throw new ValidationException(Component.translatable(CentrifugeLang.CONTROLLER_ON_SIDE), this.controller.getBlockPos());
        }
        CentrifugeTier tier = this.controller.getTier();
        for (CentrifugePartEntity part : this.blocks) {
            if (part.getTier() != tier) {
                throw new ValidationException(Component.translatable(tier == CentrifugeTier.ELITE ? CentrifugeLang.NEEDS_ELITE_CASINGS : CentrifugeLang.NEEDS_NORMAL_CASINGS), part.getBlockPos());
            }
        }
    }

    @Override
    public void tick() {
        if (this.controller != null) this.controller.tickMachine(this);
    }

    /** True when any block of the centrifuge gets a redstone signal (1.16 only listened to the last casing that changed). */
    public boolean isPowered() {
        for (CentrifugePartEntity part : this.blocks) {
            if (this.world.hasNeighborSignal(part.getBlockPos())) return true;
        }
        return false;
    }

    /** The controller holding the machine, while assembled. */
    @Nullable
    public CentrifugeControllerEntity machine() {
        return isAssembled() ? this.controller : null;
    }
}
