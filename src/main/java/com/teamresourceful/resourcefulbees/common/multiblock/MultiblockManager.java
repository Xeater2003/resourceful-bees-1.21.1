package com.teamresourceful.resourcefulbees.common.multiblock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Keeps the multiblocks of one server level. Parts report in when they load, unload or break; the work happens
 * at the end of each level tick, in this order:
 * <ol>
 *   <li>new parts join the multiblock they touch, merging multiblocks they connect;</li>
 *   <li>multiblocks that lost a part are checked and split if they fell apart;</li>
 *   <li>saved data is read and changed multiblocks are validated;</li>
 *   <li>assembled multiblocks tick (parts' preTick, controller tick, parts' postTick).</li>
 * </ol>
 */
public final class MultiblockManager {

    private static final Map<Level, MultiblockManager> MANAGERS = new WeakHashMap<>();

    private final ServerLevel level;
    private final Set<MultiblockController<?, ?, ?>> controllers = new LinkedHashSet<>();
    private final Set<MultiblockPartEntity<?, ?>> pendingParts = new LinkedHashSet<>();

    private MultiblockManager(ServerLevel level) {
        this.level = level;
    }

    public static MultiblockManager get(ServerLevel level) {
        return MANAGERS.computeIfAbsent(level, key -> new MultiblockManager(level));
    }

    /** Call once from mod setup. */
    public static void init() {
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post event) -> {
            if (event.getLevel() instanceof ServerLevel serverLevel) {
                MultiblockManager manager = MANAGERS.get(serverLevel);
                if (manager != null) manager.tick();
            }
        });
        NeoForge.EVENT_BUS.addListener((LevelEvent.Unload event) -> {
            if (event.getLevel() instanceof Level level) MANAGERS.remove(level);
        });
    }

    // region part events

    void partLoaded(MultiblockPartEntity<?, ?> part) {
        this.pendingParts.add(part);
    }

    void partBroken(MultiblockPartEntity<?, ?> part) {
        this.pendingParts.remove(part);
        removeFromController(part, true);
    }

    /**
     * A chunk with a part unloads: the multiblock can't stay complete, so it is dissolved. Its data goes to the
     * parts still loaded; they form a new multiblock next tick and the unloaded parts rejoin when they load again.
     */
    void partUnloaded(MultiblockPartEntity<?, ?> part) {
        this.pendingParts.remove(part);
        MultiblockController<?, ?, ?> controller = part.nullableController();
        if (controller != null) dissolve(controller);
    }

    // endregion

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void removeFromController(MultiblockPartEntity<?, ?> part, boolean broken) {
        MultiblockController controller = part.nullableController();
        if (controller == null) return;
        controller.removePart(part, broken);
        if (!broken || !part.isRemoved()) return;
        // the broken part no longer exists, so its assembled look doesn't matter; the rest is updated on validation
        if (controller.blocks.isEmpty()) this.controllers.remove(controller);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void dissolve(MultiblockController controller) {
        List<MultiblockPartEntity<?, ?>> remaining = new ArrayList<>(controller.blocks);
        controller.dissolveInto(remaining);
        for (MultiblockPartEntity<?, ?> other : remaining) {
            controller.removePart(other, false);
            if (!other.isRemoved()) {
                MultiblockController.setAssembledState(other, false);
                this.pendingParts.add(other);
            }
        }
        this.controllers.remove(controller);
    }

    private void tick() {
        attachPendingParts();
        checkConnectivity();
        for (MultiblockController<?, ?, ?> controller : new ArrayList<>(this.controllers)) {
            if (controller.blocks.isEmpty()) {
                this.controllers.remove(controller);
                continue;
            }
            controller.applyPendingSnapshots();
            if (controller.structureChanged) {
                controller.structureChanged = false;
                controller.validate();
            }
        }
        for (MultiblockController<?, ?, ?> controller : this.controllers) {
            if (controller.isAssembled()) tickController(controller);
        }
    }

    private static void tickController(MultiblockController<?, ?, ?> controller) {
        for (MultiblockPartEntity<?, ?> part : controller.blocks) {
            if (part instanceof ITickablePart tickable) tickable.preTick();
        }
        controller.tick();
        for (MultiblockPartEntity<?, ?> part : controller.blocks) {
            if (part instanceof ITickablePart tickable) tickable.postTick();
        }
    }

    // region joining

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void attachPendingParts() {
        if (this.pendingParts.isEmpty()) return;
        List<MultiblockPartEntity<?, ?>> parts = new ArrayList<>(this.pendingParts);
        this.pendingParts.clear();
        for (MultiblockPartEntity part : parts) {
            if (part.isRemoved() || part.nullableController() != null || part.getLevel() != this.level) continue;

            MultiblockController probe = part.createController();
            Set<MultiblockPartEntity<?, ?>> connected = findConnected(part, probe);

            // the multiblocks the new part connects; the biggest one keeps going and takes in the others
            Set<MultiblockController> existing = new LinkedHashSet<>();
            for (MultiblockPartEntity<?, ?> other : connected) {
                if (other.nullableController() != null) existing.add(other.nullableController());
            }
            MultiblockController main;
            if (existing.isEmpty()) {
                main = probe;
                this.controllers.add(main);
            } else {
                main = existing.stream().max(Comparator.comparingInt(c -> c.blocks.size())).orElseThrow();
                for (MultiblockController other : existing) {
                    if (other == main) continue;
                    main.absorb(other);
                    this.controllers.remove(other);
                }
            }
            for (MultiblockPartEntity<?, ?> other : connected) {
                if (other.nullableController() == null) {
                    this.pendingParts.remove(other);
                    main.addPart(other);
                }
            }
        }
    }

    /** Every loaded part of the same multiblock type touching {@code start}, directly or through other parts. */
    private Set<MultiblockPartEntity<?, ?>> findConnected(MultiblockPartEntity<?, ?> start, MultiblockController<?, ?, ?> type) {
        Set<MultiblockPartEntity<?, ?>> found = new LinkedHashSet<>();
        Deque<MultiblockPartEntity<?, ?>> queue = new ArrayDeque<>();
        found.add(start);
        queue.add(start);
        while (!queue.isEmpty()) {
            BlockPos pos = queue.poll().getBlockPos();
            for (Direction direction : Direction.values()) {
                BlockPos next = pos.relative(direction);
                if (!this.level.isLoaded(next)) continue;
                BlockEntity entity = this.level.getBlockEntity(next);
                if (entity instanceof MultiblockPartEntity<?, ?> part && !part.isRemoved() && type.accepts(part) && found.add(part)) {
                    queue.add(part);
                }
            }
        }
        return found;
    }

    // endregion

    // region splitting

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void checkConnectivity() {
        for (MultiblockController controller : new ArrayList<>(this.controllers)) {
            if (!controller.connectivityCheck) continue;
            controller.connectivityCheck = false;
            if (controller.blocks.isEmpty()) continue;

            List<Set<MultiblockPartEntity<?, ?>>> pieces = new ArrayList<>();
            Set<MultiblockPartEntity<?, ?>> unvisited = new HashSet<>(controller.blocks);
            while (!unvisited.isEmpty()) {
                MultiblockPartEntity<?, ?> start = unvisited.iterator().next();
                Set<MultiblockPartEntity<?, ?>> piece = new HashSet<>();
                Deque<MultiblockPartEntity<?, ?>> queue = new ArrayDeque<>();
                queue.add(start);
                unvisited.remove(start);
                piece.add(start);
                while (!queue.isEmpty()) {
                    BlockPos pos = queue.poll().getBlockPos();
                    for (Direction direction : Direction.values()) {
                        BlockEntity entity = this.level.isLoaded(pos.relative(direction)) ? this.level.getBlockEntity(pos.relative(direction)) : null;
                        if (entity instanceof MultiblockPartEntity<?, ?> part && unvisited.remove(part)) {
                            piece.add(part);
                            queue.add(part);
                        }
                    }
                }
                pieces.add(piece);
            }
            if (pieces.size() < 2) continue;

            // the biggest piece keeps this controller; every other piece gets a new one
            pieces.sort(Comparator.comparingInt(Set::size));
            pieces.remove(pieces.size() - 1);
            List<MultiblockController> others = new ArrayList<>();
            for (Set<MultiblockPartEntity<?, ?>> piece : pieces) {
                MultiblockController other = piece.iterator().next().createController();
                for (MultiblockPartEntity part : piece) {
                    controller.removePart(part, false);
                    other.addPart(part);
                }
                others.add(other);
                this.controllers.add(other);
            }
            controller.split(others);
        }
    }

    // endregion
}
