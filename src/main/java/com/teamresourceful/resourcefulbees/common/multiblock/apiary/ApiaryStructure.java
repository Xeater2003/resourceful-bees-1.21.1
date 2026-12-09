package com.teamresourceful.resourcefulbees.common.multiblock.apiary;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.ArrayList;
import java.util.List;

/**
 * The room of a walk-in apiary, as in Resourceful Bees 1.16: a box whose walls and roof are any solid blocks
 * (the floor is not checked), with the apiary in one wall facing in. Width and depth 7-16, height 6-10.
 * The offsets move the apiary along its wall; it may not sit on an edge.
 */
public record ApiaryStructure(int width, int height, int depth, int horizontalOffset, int verticalOffset) {

    public static final int MIN_WIDTH = 7, MAX_WIDTH = 16, MIN_HEIGHT = 6, MAX_HEIGHT = 10;
    public static final ApiaryStructure DEFAULT = new ApiaryStructure(7, 6, 7, 0, 0);

    public ApiaryStructure {
        width = Mth.clamp(width, MIN_WIDTH, MAX_WIDTH);
        depth = Mth.clamp(depth, MIN_WIDTH, MAX_WIDTH);
        height = Mth.clamp(height, MIN_HEIGHT, MAX_HEIGHT);
        int centre = (width - 1) / 2;
        horizontalOffset = Mth.clamp(horizontalOffset, 1 - centre, width - 2 - centre);
        verticalOffset = Mth.clamp(verticalOffset, -1, height - 4);
    }

    public ApiaryStructure withWidth(int value) { return new ApiaryStructure(value, height, depth, horizontalOffset, verticalOffset); }
    public ApiaryStructure withHeight(int value) { return new ApiaryStructure(width, value, depth, horizontalOffset, verticalOffset); }
    public ApiaryStructure withDepth(int value) { return new ApiaryStructure(width, height, value, horizontalOffset, verticalOffset); }
    public ApiaryStructure withOffsets(int horizontal, int vertical) { return new ApiaryStructure(width, height, depth, horizontal, vertical); }

    /** The room's box for an apiary at {@code pos} facing {@code facing} (into the room). */
    public BoundingBox bounds(BlockPos pos, Direction facing) {
        // index of the apiary along its wall, counted from the wall's left end as seen from inside the room
        int along = (width - 1) / 2 + horizontalOffset;
        int below = verticalOffset + 2;
        Direction right = facing.getClockWise();
        BlockPos start = pos.relative(right, -along).below(below);
        BlockPos end = pos.relative(right, width - 1 - along).above(height - 1 - below).relative(facing, depth - 1);
        return BoundingBox.fromCorners(start, end);
    }

    /** Every block that must be solid: the four walls and the roof. */
    public static List<BlockPos> wallPositions(BoundingBox box, BlockPos apiary) {
        List<BlockPos> list = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            boolean wall = pos.getX() == box.minX() || pos.getX() == box.maxX() || pos.getZ() == box.minZ() || pos.getZ() == box.maxZ() || pos.getY() == box.maxY();
            if (wall && !pos.equals(apiary)) list.add(pos.immutable());
        }
        return list;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Width", width);
        tag.putInt("Height", height);
        tag.putInt("Depth", depth);
        tag.putInt("HorizontalOffset", horizontalOffset);
        tag.putInt("VerticalOffset", verticalOffset);
        return tag;
    }

    public static ApiaryStructure load(CompoundTag tag) {
        if (!tag.contains("Width")) return DEFAULT;
        return new ApiaryStructure(tag.getInt("Width"), tag.getInt("Height"), tag.getInt("Depth"), tag.getInt("HorizontalOffset"), tag.getInt("VerticalOffset"));
    }
}
