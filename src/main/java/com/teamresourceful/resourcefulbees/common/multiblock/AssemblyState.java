package com.teamresourceful.resourcefulbees.common.multiblock;

/** Whether a multiblock's structure is complete and valid. Was IValidatedMultiblock.AssemblyState in Phosphophyllite. */
public enum AssemblyState {
    /** The structure is valid; the controller ticks. */
    ASSEMBLED,
    /** The structure is incomplete or breaks a rule; see {@link MultiblockController#lastValidationError()}. */
    DISASSEMBLED
}
