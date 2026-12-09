package com.teamresourceful.resourcefulbees.common.multiblock;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3i;
import org.joml.Vector3ic;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * The brain of one multiblock: the set of connected parts, its validation and its shared data.
 * Replaces Phosphophyllite's MultiblockController with its rectangular, validated, persistent and
 * tickable-parts behaviours folded in. Server side only; {@link MultiblockManager} drives it.
 *
 * <ul>
 *   <li>Structure: subclasses say where parts may go ({@link IRectangularMultiblockBlock}), the size range
 *       ({@link #minSize()}, {@link #maxSize()}) and what may fill the inside ({@link #allowedInteriorBlock}).</li>
 *   <li>Validation: shape first, then {@link #validateStage1()} to {@link #validateStage3()}.</li>
 *   <li>Data: {@link #read}, {@link #write} and {@link #mergeNBTs} keep the controller's own data; it is saved in
 *       every part. {@link #merge} and {@link #split} share live data when structures join or break apart.</li>
 * </ul>
 *
 * @param <T> the part block entity type
 * @param <B> the part block type
 * @param <C> the controller type itself
 */
public abstract class MultiblockController<T extends MultiblockPartEntity<T, C>, B extends Block, C extends MultiblockController<T, B, C>> {

    protected final Level world;
    protected final Set<T> blocks = new LinkedHashSet<>();
    private final Class<T> tileClass;
    private final Class<B> blockClass;

    private final long id = ThreadLocalRandom.current().nextLong();
    /** Ids of snapshots already read into this controller, so a snapshot saved in many parts counts once. */
    private final LongSet appliedSnapshots = new LongOpenHashSet();
    private final List<MultiblockPartEntity.ControllerSnapshot> pendingSnapshots = new ArrayList<>();
    private boolean hasData = false;

    private AssemblyState assemblyState = AssemblyState.DISASSEMBLED;
    @Nullable
    private ValidationException lastValidationError;
    private final Vector3i min = new Vector3i();
    private final Vector3i max = new Vector3i();

    boolean structureChanged = true;
    boolean connectivityCheck = false;

    protected MultiblockController(@NotNull Level world, Class<T> tileClass, Class<B> blockClass) {
        this.world = world;
        this.tileClass = tileClass;
        this.blockClass = blockClass;
        this.appliedSnapshots.add(this.id);
    }

    @SuppressWarnings("unchecked")
    private C self() {
        return (C) this;
    }

    // region structure rules, override as needed

    /** The smallest box allowed, or null for no limit. */
    @Nullable
    public Vector3ic minSize() {
        return null;
    }

    /** The largest box allowed, or null for no limit. */
    @Nullable
    public Vector3ic maxSize() {
        return null;
    }

    /** Non-part blocks that may fill the inside of the box. */
    public boolean allowedInteriorBlock(@NotNull Block block) {
        return false;
    }

    /** Rules about counts, tiers... Runs after the shape check. */
    public void validateStage1() throws ValidationException {}

    public void validateStage2() throws ValidationException {}

    public void validateStage3() throws ValidationException {}

    // endregion

    // region events, override as needed

    protected void onPartAdded(@NotNull T part) {}

    protected void onPartRemoved(@NotNull T part) {}

    /** Takes over the live data of a controller that is joining this one. */
    protected void merge(@NotNull C other) {}

    /** Hands part of this controller's live data to the controllers that broke off from it. */
    protected void split(@NotNull List<C> others) {}

    protected void onAssembled() {}

    protected void onDisassembled() {}

    /** Runs every server tick while assembled, between the parts' preTick and postTick. */
    public void tick() {}

    // endregion

    // region persistent data, override as needed

    public void read(@NotNull CompoundTag compound) {}

    @NotNull
    public CompoundTag write() {
        return new CompoundTag();
    }

    /** Combines the saved data of two multiblocks that became one while loading. */
    @NotNull
    public CompoundTag mergeNBTs(@NotNull CompoundTag nbtA, @NotNull CompoundTag nbtB) {
        return nbtA;
    }

    // endregion

    // region getters

    public AssemblyState assemblyState() {
        return this.assemblyState;
    }

    public boolean isAssembled() {
        return this.assemblyState == AssemblyState.ASSEMBLED;
    }

    @Nullable
    public ValidationException lastValidationError() {
        return this.lastValidationError;
    }

    /** The lowest corner of the box; valid while assembled. */
    public Vector3ic min() {
        return this.min;
    }

    /** The highest corner of the box; valid while assembled. */
    public Vector3ic max() {
        return this.max;
    }

    public Level level() {
        return this.world;
    }

    /**
     * Marks the chunks of every part as unsaved, so the controller data is saved with them. Unlike
     * BlockEntity#setChanged this doesn't update neighbours, so it is cheap enough to call every tick.
     */
    public void dirty() {
        for (T part : this.blocks) this.world.blockEntityChanged(part.getBlockPos());
    }

    // endregion

    // region internals used by MultiblockManager

    boolean accepts(BlockEntity entity) {
        return this.tileClass.isInstance(entity);
    }

    Class<T> tileClass() {
        return this.tileClass;
    }

    MultiblockPartEntity.ControllerSnapshot snapshot() {
        return new MultiblockPartEntity.ControllerSnapshot(this.id, write());
    }

    void addPart(T part) {
        if (!this.blocks.add(part)) return;
        part.setController(self());
        MultiblockPartEntity.ControllerSnapshot snapshot = part.takePendingSnapshot();
        if (snapshot != null) this.pendingSnapshots.add(snapshot);
        onPartAdded(part);
        this.structureChanged = true;
    }

    /** @param broken true when the block was broken (the rest may now be in pieces), false when it unloaded */
    void removePart(T part, boolean broken) {
        if (!this.blocks.remove(part)) return;
        part.setController(null);
        onPartRemoved(part);
        this.structureChanged = true;
        if (broken) this.connectivityCheck = true;
    }

    /** Moves every part of {@code other} into this controller, keeping their data. */
    void absorb(C other) {
        merge(other);
        this.appliedSnapshots.addAll(other.appliedSnapshotIds());
        this.hasData |= other.hasData();
        for (T part : new ArrayList<>(other.blocks)) {
            other.blocks.remove(part);
            addPart(part);
        }
    }

    LongSet appliedSnapshotIds() {
        return this.appliedSnapshots;
    }

    boolean hasData() {
        return this.hasData;
    }

    /** Reads the saved data that came in with parts this tick, each snapshot once. */
    void applyPendingSnapshots() {
        for (MultiblockPartEntity.ControllerSnapshot snapshot : this.pendingSnapshots) {
            if (!this.appliedSnapshots.add(snapshot.id())) continue;
            if (this.hasData) {
                read(mergeNBTs(write(), snapshot.data()));
            } else {
                read(snapshot.data());
                this.hasData = true;
            }
        }
        this.pendingSnapshots.clear();
    }

    /** Hands this controller's data to its parts before it goes away, so the next controller can read it. */
    void dissolveInto(List<T> parts) {
        MultiblockPartEntity.ControllerSnapshot snapshot = snapshot();
        for (T part : parts) part.setPendingSnapshot(snapshot);
    }

    void validate() {
        AssemblyState newState;
        try {
            validateShape();
            validateStage1();
            validateStage2();
            validateStage3();
            this.lastValidationError = null;
            newState = AssemblyState.ASSEMBLED;
        } catch (ValidationException e) {
            this.lastValidationError = e;
            newState = AssemblyState.DISASSEMBLED;
        }
        // always refresh the look: a piece split off from an assembled structure still shows assembled
        updateAssemblyBlockStates(newState == AssemblyState.ASSEMBLED);
        if (newState != this.assemblyState) {
            this.assemblyState = newState;
            if (newState == AssemblyState.ASSEMBLED) onAssembled();
            else onDisassembled();
        }
    }

    private void updateAssemblyBlockStates(boolean assembled) {
        for (T part : this.blocks) setAssembledState(part, assembled);
    }

    static void setAssembledState(MultiblockPartEntity<?, ?> part, boolean assembled) {
        Level level = part.getLevel();
        if (level == null || part.isRemoved()) return;
        BlockState state = part.getBlockState();
        if (state.hasProperty(IAssemblyStateBlock.ASSEMBLED) && state.getValue(IAssemblyStateBlock.ASSEMBLED) != assembled) {
            level.setBlock(part.getBlockPos(), state.setValue(IAssemblyStateBlock.ASSEMBLED, assembled), Block.UPDATE_ALL);
        }
    }

    private void validateShape() throws ValidationException {
        if (this.blocks.isEmpty()) throw new ValidationException(MultiblockTranslations.EMPTY);
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (T part : this.blocks) {
            BlockPos pos = part.getBlockPos();
            minX = Math.min(minX, pos.getX()); minY = Math.min(minY, pos.getY()); minZ = Math.min(minZ, pos.getZ());
            maxX = Math.max(maxX, pos.getX()); maxY = Math.max(maxY, pos.getY()); maxZ = Math.max(maxZ, pos.getZ());
        }
        this.min.set(minX, minY, minZ);
        this.max.set(maxX, maxY, maxZ);
        int sizeX = maxX - minX + 1, sizeY = maxY - minY + 1, sizeZ = maxZ - minZ + 1;
        Component size = Component.literal(sizeX + "x" + sizeY + "x" + sizeZ);

        Vector3ic minSize = minSize();
        if (minSize != null && (sizeX < minSize.x() || sizeY < minSize.y() || sizeZ < minSize.z())) {
            throw new ValidationException(Component.translatable(MultiblockTranslations.TOO_SMALL, size,
                    Component.literal(minSize.x() + "x" + minSize.y() + "x" + minSize.z())));
        }
        Vector3ic maxSize = maxSize();
        if (maxSize != null && (sizeX > maxSize.x() || sizeY > maxSize.y() || sizeZ > maxSize.z())) {
            throw new ValidationException(Component.translatable(MultiblockTranslations.TOO_BIG, size,
                    Component.literal(maxSize.x() + "x" + maxSize.y() + "x" + maxSize.z())));
        }

        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    pos.set(x, y, z);
                    if (!this.world.isLoaded(pos)) throw new ValidationException(MultiblockTranslations.NOT_LOADED, pos.immutable());
                    int outerSides = (x == minX || x == maxX ? 1 : 0) + (y == minY || y == maxY ? 1 : 0) + (z == minZ || z == maxZ ? 1 : 0);
                    checkPosition(pos, outerSides);
                }
            }
        }
    }

    private void checkPosition(BlockPos.MutableBlockPos pos, int outerSides) throws ValidationException {
        BlockEntity entity = this.world.getBlockEntity(pos);
        boolean isPart = entity != null && this.tileClass.isInstance(entity) && this.blocks.contains(this.tileClass.cast(entity));
        Block block = this.world.getBlockState(pos).getBlock();
        IRectangularMultiblockBlock rules = isPart && this.blockClass.isInstance(block) && block instanceof IRectangularMultiblockBlock r ? r : null;

        if (outerSides == 0) {
            if (rules != null ? !rules.isGoodForInterior() : !allowedInteriorBlock(block)) {
                throw new ValidationException(Component.translatable(MultiblockTranslations.NOT_INSIDE, block.getName()), pos.immutable());
            }
            return;
        }
        if (rules == null) {
            throw new ValidationException(Component.translatable(MultiblockTranslations.NOT_A_PART, block.getName()), pos.immutable());
        }
        boolean ok = switch (outerSides) {
            case 1 -> rules.isGoodForExterior();
            case 2 -> rules.isGoodForFrame();
            default -> rules.isGoodForCorner();
        };
        if (!ok) {
            String where = outerSides == 1 ? MultiblockTranslations.NOT_ON_FACE : outerSides == 2 ? MultiblockTranslations.NOT_ON_EDGE : MultiblockTranslations.NOT_ON_CORNER;
            throw new ValidationException(Component.translatable(where, block.getName()), pos.immutable());
        }
    }

    // endregion
}
