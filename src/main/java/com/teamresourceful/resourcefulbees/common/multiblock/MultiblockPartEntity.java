package com.teamresourceful.resourcefulbees.common.multiblock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A block entity that is part of a multiblock. Replaces Phosphophyllite's PhosphophylliteTile + IMultiblockTile.
 * <p>
 * Controllers only exist on the server. Every part saves a snapshot of its controller's data, so the multiblock
 * comes back with its data however its chunks are loaded again; {@link MultiblockController} makes sure one
 * snapshot is only applied once.
 */
public abstract class MultiblockPartEntity<T extends MultiblockPartEntity<T, C>, C extends MultiblockController<T, ?, C>> extends BlockEntity {

    private static final String SNAPSHOT_TAG = "Multiblock";

    @Nullable
    private C controller;
    @Nullable
    private ControllerSnapshot pendingSnapshot;
    private boolean unloading = false;

    protected MultiblockPartEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    // region controller

    /** Makes a new, empty controller of this multiblock's type. Called on the server only. */
    @NotNull
    public abstract C createController();

    /** The controller; only call where the part is known to belong to one (server side). */
    @NotNull
    public C controller() {
        if (this.controller == null) throw new IllegalStateException("Multiblock part at " + getBlockPos() + " has no controller");
        return this.controller;
    }

    @Nullable
    public C nullableController() {
        return this.controller;
    }

    final void setController(@Nullable C controller) {
        this.controller = controller;
    }

    @Nullable
    final ControllerSnapshot takePendingSnapshot() {
        ControllerSnapshot snapshot = this.pendingSnapshot;
        this.pendingSnapshot = null;
        return snapshot;
    }

    final void setPendingSnapshot(@Nullable ControllerSnapshot snapshot) {
        this.pendingSnapshot = snapshot;
    }

    @SuppressWarnings("unchecked")
    final T self() {
        return (T) this;
    }

    // endregion

    // region lifecycle

    /** Called on the server once the part is in the world (placed or loaded), before it joins a multiblock. */
    public void onAdded() {}

    @Override
    public void onLoad() {
        super.onLoad();
        if (this.level instanceof ServerLevel serverLevel) {
            MultiblockManager.get(serverLevel).partLoaded(self());
            onAdded();
        }
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        this.unloading = true;
        if (this.level instanceof ServerLevel serverLevel) {
            MultiblockManager.get(serverLevel).partUnloaded(self());
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (!this.unloading && this.level instanceof ServerLevel serverLevel) {
            MultiblockManager.get(serverLevel).partBroken(self());
        }
    }

    // endregion

    // region NBT

    /** The registry lookup for (de)serializing outside of saving and loading, such as GUI sync. */
    @NotNull
    protected HolderLookup.Provider registries() {
        if (this.level == null) throw new IllegalStateException("Multiblock part at " + getBlockPos() + " has no level");
        return this.level.registryAccess();
    }

    /** Reads the part's own data (saves and, by default, client updates). */
    protected void readNBT(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {}

    /** Writes the part's own data. */
    @NotNull
    protected CompoundTag writeNBT(@NotNull HolderLookup.Provider registries) {
        return new CompoundTag();
    }

    /** Data sent to clients when the block updates; null sends nothing. */
    @Nullable
    protected CompoundTag getUpdateNBT(@NotNull HolderLookup.Provider registries) {
        return null;
    }

    protected void handleUpdateNBT(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {}

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        readNBT(tag, registries);
        if (tag.contains(SNAPSHOT_TAG)) this.pendingSnapshot = ControllerSnapshot.load(tag.getCompound(SNAPSHOT_TAG));
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.merge(writeNBT(registries));
        ControllerSnapshot snapshot = this.controller != null ? this.controller.snapshot() : this.pendingSnapshot;
        if (snapshot != null) tag.put(SNAPSHOT_TAG, snapshot.save());
    }

    @Override
    public @NotNull CompoundTag getUpdateTag(@NotNull HolderLookup.Provider registries) {
        CompoundTag tag = getUpdateNBT(registries);
        return tag == null ? new CompoundTag() : tag;
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void handleUpdateTag(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        if (!tag.isEmpty()) handleUpdateNBT(tag, registries);
    }

    @Override
    public void onDataPacket(@NotNull Connection connection, @NotNull ClientboundBlockEntityDataPacket packet, @NotNull HolderLookup.Provider registries) {
        handleUpdateTag(packet.getTag(), registries);
    }

    // endregion

    /** A controller's saved data plus the id of the controller that wrote it. */
    record ControllerSnapshot(long id, CompoundTag data) {

        static ControllerSnapshot load(CompoundTag tag) {
            return new ControllerSnapshot(tag.getLong("Id"), tag.getCompound("Data"));
        }

        CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putLong("Id", this.id);
            tag.put("Data", this.data);
            return tag;
        }
    }
}
