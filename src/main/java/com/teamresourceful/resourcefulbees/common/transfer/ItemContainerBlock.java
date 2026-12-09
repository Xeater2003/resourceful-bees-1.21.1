package com.teamresourceful.resourcefulbees.common.transfer;

/** Replaces Botarium's ItemContainerBlock: a block entity whose inventory is exposed to pipes and hoppers. */
public interface ItemContainerBlock {

    SerializableContainer getContainer();
}
