package com.teamresourceful.resourcefulbees.common.lib.enums;

import net.minecraft.network.chat.Component;
import com.teamresourceful.resourcefulbees.common.lib.constants.NBTConstants;
import net.minecraft.nbt.CompoundTag;

import java.util.Locale;

public enum ProcessStage {
    IDLE,
    PROCESSING,
    FINALIZING,
    COMPLETED;

    public boolean isIdle() {
        return this == IDLE;
    }

    public boolean isProcessing() {
        return this == PROCESSING;
    }

    public boolean isFinalizing() {
        return this == FINALIZING;
    }

    public boolean isCompleted() {
        return this == COMPLETED;
    }

    /** The stage's name as shown in the centrifuge terminal. */
    public Component getDisplayName() {
        return Component.translatable("gui.resourcefulbees.centrifuge.process_stage." + name().toLowerCase(Locale.ROOT));
    }

    public static ProcessStage deserialize(CompoundTag tag) {
        return valueOf(tag.getString(NBTConstants.NBT_PROCESS_STAGE).toUpperCase(Locale.ROOT));
    }
}
