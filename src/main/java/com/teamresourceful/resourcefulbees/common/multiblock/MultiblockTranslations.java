package com.teamresourceful.resourcefulbees.common.multiblock;

import net.minecraft.network.chat.Component;

/** Messages of the multiblock core; English text lives in en_us.json under "multiblock.resourcefulbees.*". */
public final class MultiblockTranslations {

    private MultiblockTranslations() {}

    private static final String PREFIX = "multiblock.resourcefulbees.";

    public static final Component EMPTY = Component.translatable(PREFIX + "empty");
    public static final Component NOT_LOADED = Component.translatable(PREFIX + "not_loaded");
    public static final String TOO_SMALL = PREFIX + "too_small";
    public static final String TOO_BIG = PREFIX + "too_big";
    public static final String NOT_INSIDE = PREFIX + "not_inside";
    public static final String NOT_A_PART = PREFIX + "not_a_part";
    public static final String NOT_ON_FACE = PREFIX + "not_on_face";
    public static final String NOT_ON_EDGE = PREFIX + "not_on_edge";
    public static final String NOT_ON_CORNER = PREFIX + "not_on_corner";
    public static final Component NOT_ASSEMBLED = Component.translatable(PREFIX + "not_assembled");
    public static final Component WAITING = Component.translatable(PREFIX + "waiting");
}
