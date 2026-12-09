package com.teamresourceful.resourcefulbees.common.multiblock;

/** A part that does work each tick while its multiblock is assembled, around the controller's own tick. */
public interface ITickablePart {

    default void preTick() {}

    default void postTick() {}
}
