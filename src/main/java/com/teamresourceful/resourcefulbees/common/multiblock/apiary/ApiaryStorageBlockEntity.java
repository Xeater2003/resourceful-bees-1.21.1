package com.teamresourceful.resourcefulbees.common.multiblock.apiary;

import com.teamresourceful.resourcefulbees.common.blockentities.ApiaryBlockEntity;
import com.teamresourceful.resourcefulbees.common.registries.minecraft.ModBlockEntityTypes;
import com.teamresourceful.resourcefullib.common.menu.ContentMenuProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Apiary Storage: where a walk-in apiary puts its combs and its breeders put their bee jars.
 * Slot 0 holds a storage upgrade; the other 108 slots unlock 9 / 27 / 54 / 81 / 108 at a time.
 */
public class ApiaryStorageBlockEntity extends BlockEntity implements ContentMenuProvider<SizedContent> {

    public static final int UPGRADE_SLOT = 0;
    public static final int MAX_SLOTS = 216;
    /** Slots shown at once; the netherite upgrade's 216 slots are two pages of this. */
    public static final int PAGE_SLOTS = 108;
    public static final int BASE_SLOTS = 9;

    private final ItemStackHandler inventory = new ItemStackHandler(MAX_SLOTS + 1) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            if (slot == UPGRADE_SLOT) onUpgradeChanged();
        }

        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return slot != UPGRADE_SLOT || ApiaryUpgradeItem.value(stack, ApiaryUpgradeItem.Kind.STORAGE) > 0;
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == UPGRADE_SLOT ? 1 : super.getSlotLimit(slot);
        }

        /** The upgrade only comes out while nothing is stored past the first 9 slots, so no items get hidden. */
        @Override
        public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot == UPGRADE_SLOT && highestUsedSlot() > BASE_SLOTS) return ItemStack.EMPTY;
            return super.extractItem(slot, amount, simulate);
        }
    };

    /** The highest storage slot (1-based) that holds something, or 0 when empty. */
    public int highestUsedSlot() {
        for (int s = MAX_SLOTS; s >= 1; s--) {
            if (!this.inventory.getStackInSlot(s).isEmpty()) return s;
        }
        return 0;
    }

    /**
     * Swaps in a storage upgrade (sneak-right-click with one in hand). Returns the upgrade that came out, empty
     * when the slot was empty, or null when the swap is not allowed because items would end up in hidden slots.
     */
    @Nullable
    public ItemStack swapUpgrade(ItemStack upgrade) {
        int newSlots = ApiaryUpgradeItem.value(upgrade, ApiaryUpgradeItem.Kind.STORAGE);
        if (newSlots <= 0 || highestUsedSlot() > newSlots) return null;
        ItemStack old = this.inventory.getStackInSlot(UPGRADE_SLOT).copy();
        this.inventory.setStackInSlot(UPGRADE_SLOT, upgrade.copyWithCount(1));
        return old;
    }

    @Nullable
    private BlockPos apiaryPos;
    private int slots = BASE_SLOTS;

    public ApiaryStorageBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntityTypes.APIARY_STORAGE_ENTITY.get(), pos, state);
    }

    public ItemStackHandler getInventory() {
        return this.inventory;
    }

    public int getSlotCount() {
        return this.slots;
    }

    private void onUpgradeChanged() {
        int upgraded = ApiaryUpgradeItem.value(this.inventory.getStackInSlot(UPGRADE_SLOT), ApiaryUpgradeItem.Kind.STORAGE);
        int count = upgraded > 0 ? upgraded : BASE_SLOTS;
        if (count == this.slots) return;
        this.slots = count;
        // reopen the screen for anyone looking at it, so it shows the new number of slots
        if (this.level instanceof net.minecraft.server.level.ServerLevel server) {
            server.getServer().execute(() -> {
                for (ServerPlayer player : server.players()) {
                    if (player.containerMenu instanceof ApiaryStorageMenu menu && menu.getEntity() == this) openMenu(player);
                }
            });
        }
    }

    // region apiary link

    @Nullable
    public BlockPos getApiaryPos() {
        return this.apiaryPos;
    }

    /** The apiary this storage belongs to, if it is still a finished room that lists this storage. */
    @Nullable
    public ApiaryBlockEntity getApiary() {
        if (this.apiaryPos == null || this.level == null || !this.level.isLoaded(this.apiaryPos)) return null;
        if (this.level.getBlockEntity(this.apiaryPos) instanceof ApiaryBlockEntity apiary && apiary.isValid() && getBlockPos().equals(apiary.getStoragePos())) {
            return apiary;
        }
        return null;
    }

    public void setApiaryPos(@Nullable BlockPos pos) {
        if (java.util.Objects.equals(pos, this.apiaryPos)) return;
        this.apiaryPos = pos;
        setChanged();
        if (this.level != null) this.level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
    }

    // endregion

    /** Puts as much of {@code stack} as fits into the unlocked slots; returns what did not fit. */
    public ItemStack deposit(ItemStack stack, boolean simulate) {
        ItemStack rest = stack.copy();
        for (int slot = 1; slot <= this.slots && !rest.isEmpty(); slot++) {
            rest = this.inventory.insertItem(slot, rest, simulate);
        }
        return rest;
    }

    public boolean canFit(ItemStack... stacks) {
        // simulate on a copy, since several stacks may share slots
        ItemStackHandler copy = new ItemStackHandler(this.slots + 1);
        for (int s = 1; s <= this.slots; s++) copy.setStackInSlot(s, this.inventory.getStackInSlot(s).copy());
        for (ItemStack stack : stacks) {
            ItemStack rest = stack.copy();
            for (int s = 1; s <= this.slots && !rest.isEmpty(); s++) rest = copy.insertItem(s, rest, false);
            if (!rest.isEmpty()) return false;
        }
        return true;
    }

    public NonNullList<ItemStack> getDrops() {
        NonNullList<ItemStack> drops = NonNullList.create();
        for (int s = 0; s < this.inventory.getSlots(); s++) drops.add(this.inventory.getStackInSlot(s));
        return drops;
    }

    /** Pipes take combs out of the unlocked slots and can put a storage upgrade in. */
    public IItemHandler getAutomationHandler() {
        return new IItemHandler() {
            @Override
            public int getSlots() {
                return slots + 1;
            }

            @Override
            public @NotNull ItemStack getStackInSlot(int slot) {
                return inventory.getStackInSlot(slot);
            }

            @Override
            public @NotNull ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {
                return slot == UPGRADE_SLOT ? inventory.insertItem(slot, stack, simulate) : stack;
            }

            @Override
            public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) {
                return slot == UPGRADE_SLOT ? ItemStack.EMPTY : inventory.extractItem(slot, amount, simulate);
            }

            @Override
            public int getSlotLimit(int slot) {
                return inventory.getSlotLimit(slot);
            }

            @Override
            public boolean isItemValid(int slot, @NotNull ItemStack stack) {
                return slot == UPGRADE_SLOT && inventory.isItemValid(slot, stack);
            }
        };
    }

    @Override
    public SizedContent createContent(ServerPlayer player) {
        return new SizedContent(getBlockPos(), this.slots);
    }

    @Override
    public @NotNull Component getDisplayName() {
        return Component.translatable("block.resourcefulbees.apiary_storage");
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, @NotNull Inventory playerInventory, @NotNull Player player) {
        return new ApiaryStorageMenu(id, playerInventory, this, this.slots);
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Inventory")) {
            // read into a handler of the saved size, then copy, so storages saved with fewer slots still load
            ItemStackHandler saved = new ItemStackHandler();
            saved.deserializeNBT(registries, tag.getCompound("Inventory"));
            for (int s = 0; s < Math.min(saved.getSlots(), this.inventory.getSlots()); s++) {
                this.inventory.setStackInSlot(s, saved.getStackInSlot(s));
            }
        }
        this.apiaryPos = NbtUtils.readBlockPos(tag, "Apiary").orElse(null);
        int upgraded = ApiaryUpgradeItem.value(this.inventory.getStackInSlot(UPGRADE_SLOT), ApiaryUpgradeItem.Kind.STORAGE);
        this.slots = upgraded > 0 ? upgraded : BASE_SLOTS;
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Inventory", this.inventory.serializeNBT(registries));
        if (this.apiaryPos != null) tag.put("Apiary", NbtUtils.writeBlockPos(this.apiaryPos));
    }

    /** Clients only need the link, for the screen's tab buttons. */
    @Override
    public @NotNull CompoundTag getUpdateTag(@NotNull HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        if (this.apiaryPos != null) tag.put("Apiary", NbtUtils.writeBlockPos(this.apiaryPos));
        return tag;
    }

    @Override
    public void handleUpdateTag(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        this.apiaryPos = NbtUtils.readBlockPos(tag, "Apiary").orElse(null);
    }

    @Override
    public @Nullable net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(@NotNull net.minecraft.network.Connection connection, @NotNull net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket packet, @NotNull HolderLookup.Provider registries) {
        handleUpdateTag(packet.getTag(), registries);
    }
}
