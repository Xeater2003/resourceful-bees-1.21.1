package com.teamresourceful.resourcefulbees.common.multiblock;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/** Thrown while validating a multiblock; the message is shown to players who click an unassembled part. */
public class ValidationException extends Exception {

    private final transient Component message;
    @Nullable
    private final BlockPos pos;

    public ValidationException(Component message) {
        this(message, null);
    }

    /** @param pos the block that broke the rule, appended to the message so players can find it */
    public ValidationException(Component message, @Nullable BlockPos pos) {
        super(message.getString());
        this.message = message;
        this.pos = pos;
    }

    public Component getTextComponent() {
        if (this.pos == null) return this.message;
        return Component.empty().append(this.message)
                .append(Component.literal(" (" + this.pos.getX() + ", " + this.pos.getY() + ", " + this.pos.getZ() + ")"));
    }

    public @Nullable BlockPos getPos() {
        return this.pos;
    }
}
