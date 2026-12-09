package com.teamresourceful.resourcefulbees.common.multiblock;

/**
 * Where a part may sit in a rectangular (box shaped) multiblock. The box has corners (3 sides on the outside),
 * a frame (the edges, 2 sides), faces (1 side) and an interior.
 */
public interface IRectangularMultiblockBlock {

    default boolean isGoodForInterior() {
        return false;
    }

    /** The faces (walls, floor and roof) of the box, not counting edges and corners. */
    default boolean isGoodForExterior() {
        return true;
    }

    /** The edges of the box. */
    default boolean isGoodForFrame() {
        return false;
    }

    default boolean isGoodForCorner() {
        return isGoodForFrame();
    }
}
