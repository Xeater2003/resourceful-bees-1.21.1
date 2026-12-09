package com.teamresourceful.resourcefulbees.common.multiblock.apiary;

import com.teamresourceful.resourcefulbees.common.blockentities.ApiaryBlockEntity;
import com.teamresourceful.resourcefulbees.common.recipes.BreederRecipe;
import com.teamresourceful.resourcefulbees.common.recipes.base.ContainerRecipeInput;
import com.teamresourceful.resourcefulbees.common.registries.minecraft.ModBlockEntityTypes;
import com.teamresourceful.resourcefulbees.common.registries.minecraft.ModRecipes;
import com.teamresourceful.resourcefullib.common.menu.ContentMenuProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Apiary Breeder, as in 1.16: up to 5 breeding lines (parent jar, its food, parent jar, its food, empty jar),
 * 4 upgrade slots, and babies delivered in jars to the apiary's storage. Breeding follows this port's
 * breeder recipes, the same ones the standalone Breeder and the Beepedia use.
 */
public class ApiaryBreederBlockEntity extends BlockEntity implements ContentMenuProvider<SizedContent> {

    public static final int UPGRADE_SLOTS = 4;
    public static final int MAX_LINES = 5;
    public static final int SLOTS_PER_LINE = 5;
    public static final int MIN_TIME = 100;

    public static final int STATUS_IDLE = 0, STATUS_RUNNING = 1, STATUS_NO_STORAGE = 2, STATUS_STORAGE_FULL = 3;

    private final ItemStackHandler inventory = new ItemStackHandler(UPGRADE_SLOTS + MAX_LINES * SLOTS_PER_LINE) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            if (slot < UPGRADE_SLOTS) onUpgradesChanged();
            else recipes[(slot - UPGRADE_SLOTS) / SLOTS_PER_LINE] = null;
        }

        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            if (slot < UPGRADE_SLOTS) {
                return stack.getItem() instanceof ApiaryUpgradeItem upgrade && upgrade.kind() != ApiaryUpgradeItem.Kind.STORAGE;
            }
            // bee jars never go in the food slots
            int part = (slot - UPGRADE_SLOTS) % SLOTS_PER_LINE;
            if (part == 1 || part == 3) return !stack.is(com.teamresourceful.resourcefulbees.common.registries.minecraft.ModItems.BEE_JAR.get());
            return true;
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot < UPGRADE_SLOTS ? 1 : super.getSlotLimit(slot);
        }

        /** A breeder upgrade only comes out while the line it adds is empty, so nothing gets hidden. */
        @Override
        public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot < UPGRADE_SLOTS && ApiaryUpgradeItem.value(getStackInSlot(slot), ApiaryUpgradeItem.Kind.BREEDER) > 0
                    && !canRemoveBreederUpgrade()) {
                return ItemStack.EMPTY;
            }
            return super.extractItem(slot, amount, simulate);
        }
    };

    private boolean canRemoveBreederUpgrade() {
        int extra = 0;
        for (int s = 0; s < UPGRADE_SLOTS; s++) extra += ApiaryUpgradeItem.value(this.inventory.getStackInSlot(s), ApiaryUpgradeItem.Kind.BREEDER);
        int after = Math.min(MAX_LINES, extra);
        for (int line = after; line < this.lines; line++) {
            for (int part = 0; part < SLOTS_PER_LINE; part++) {
                if (!this.inventory.getStackInSlot(slot(line, part)).isEmpty()) return false;
            }
        }
        return true;
    }

    /** Puts an upgrade in the first free upgrade slot (sneak-right-click with one in hand); false when all are full. */
    public boolean addUpgrade(ItemStack upgrade) {
        for (int s = 0; s < UPGRADE_SLOTS; s++) {
            if (this.inventory.getStackInSlot(s).isEmpty() && this.inventory.isItemValid(s, upgrade)) {
                this.inventory.setStackInSlot(s, upgrade.copyWithCount(1));
                return true;
            }
        }
        return false;
    }

    private final int[] progress = new int[MAX_LINES];
    private final int[] totalTime = new int[MAX_LINES];
    private final int[] status = new int[MAX_LINES];
    @SuppressWarnings("unchecked")
    private final RecipeHolder<BreederRecipe>[] recipes = new RecipeHolder[MAX_LINES];

    @Nullable
    private BlockPos apiaryPos;
    private int lines = 1;
    private int timeReduction = 0;

    public ApiaryBreederBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntityTypes.APIARY_BREEDER_ENTITY.get(), pos, state);
    }

    public static int slot(int line, int part) {
        return UPGRADE_SLOTS + line * SLOTS_PER_LINE + part;
    }

    public ItemStackHandler getInventory() {
        return this.inventory;
    }

    public int getLines() {
        return this.lines;
    }

    private void onUpgradesChanged() {
        int extra = 0;
        int reduction = 0;
        for (int s = 0; s < UPGRADE_SLOTS; s++) {
            ItemStack stack = this.inventory.getStackInSlot(s);
            extra += ApiaryUpgradeItem.value(stack, ApiaryUpgradeItem.Kind.BREEDER);
            reduction += ApiaryUpgradeItem.value(stack, ApiaryUpgradeItem.Kind.BREED_TIME);
        }
        this.timeReduction = reduction;
        int count = Math.min(MAX_LINES, 1 + extra);
        if (count == this.lines) return;
        this.lines = count;
        if (this.level instanceof ServerLevel server) {
            server.getServer().execute(() -> {
                for (ServerPlayer player : server.players()) {
                    if (player.containerMenu instanceof ApiaryBreederMenu menu && menu.getEntity() == this) openMenu(player);
                }
            });
        }
    }

    // region apiary link

    public void setApiaryPos(@Nullable BlockPos pos) {
        if (java.util.Objects.equals(pos, this.apiaryPos)) return;
        this.apiaryPos = pos;
        setChanged();
        if (this.level != null) this.level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
    }

    @Nullable
    public BlockPos getApiaryPos() {
        return this.apiaryPos;
    }

    @Nullable
    public ApiaryBlockEntity getApiary() {
        if (this.apiaryPos == null || this.level == null || !this.level.isLoaded(this.apiaryPos)) return null;
        if (this.level.getBlockEntity(this.apiaryPos) instanceof ApiaryBlockEntity apiary && apiary.isValid() && apiary.getBreeders().contains(getBlockPos())) {
            return apiary;
        }
        return null;
    }

    @Nullable
    private ApiaryStorageBlockEntity getStorage() {
        ApiaryBlockEntity apiary = getApiary();
        return apiary == null ? null : apiary.getStorage();
    }

    // endregion

    // region breeding

    public static void serverTick(ApiaryBreederBlockEntity entity) {
        entity.tick();
    }

    private void tick() {
        if (this.level == null) return;
        ApiaryStorageBlockEntity storage = null;
        boolean storageLooked = false;
        for (int line = 0; line < MAX_LINES; line++) {
            RecipeHolder<BreederRecipe> holder = line < this.lines ? getRecipe(line) : null;
            if (holder == null) {
                this.progress[line] = 0;
                this.totalTime[line] = 0;
                this.status[line] = STATUS_IDLE;
                continue;
            }
            BreederRecipe recipe = holder.value();
            this.totalTime[line] = Math.max(MIN_TIME, recipe.time() - this.timeReduction);
            if (!storageLooked) {
                storage = getStorage();
                storageLooked = true;
            }
            if (storage == null) {
                this.status[line] = STATUS_NO_STORAGE;
                continue;
            }
            if (this.progress[line] < this.totalTime[line]) {
                this.progress[line]++;
                this.status[line] = STATUS_RUNNING;
                setChanged();
                continue;
            }
            // done: wait until the storage has room for everything this breed gives back
            if (!finishBreed(line, recipe, storage)) {
                this.status[line] = STATUS_STORAGE_FULL;
            } else {
                this.progress[line] = 0;
                this.status[line] = STATUS_RUNNING;
            }
        }
    }

    private boolean finishBreed(int line, BreederRecipe recipe, ApiaryStorageBlockEntity storage) {
        if (this.level == null) return false;
        BreederRecipe.BreederOutput output = recipe.outputs().next();
        List<ItemStack> delivered = new ArrayList<>();
        ItemStack baby = output.output().copyWithCount(1);
        delivered.add(baby);
        recipe.parent1().returnItem().ifPresent(item -> delivered.add(item.copyWithCount(recipe.parent1().feedAmount())));
        recipe.parent2().returnItem().ifPresent(item -> delivered.add(item.copyWithCount(recipe.parent2().feedAmount())));
        if (!storage.canFit(delivered.toArray(ItemStack[]::new))) return false;
        // a failed breed uses nothing and starts over, like the standalone Breeder
        if (output.chance() < this.level.random.nextFloat()) return true;
        if (recipe.input().isPresent()) this.inventory.extractItem(slot(line, 4), 1, false);
        this.inventory.extractItem(slot(line, 1), recipe.parent1().feedAmount(), false);
        this.inventory.extractItem(slot(line, 3), recipe.parent2().feedAmount(), false);
        for (ItemStack stack : delivered) storage.deposit(stack, false);
        return true;
    }

    @Nullable
    private RecipeHolder<BreederRecipe> getRecipe(int line) {
        if (this.recipes[line] != null) return this.recipes[line];
        if (this.level == null) return null;
        SimpleContainer container = new SimpleContainer(
                this.inventory.getStackInSlot(slot(line, 0)), this.inventory.getStackInSlot(slot(line, 1)),
                this.inventory.getStackInSlot(slot(line, 2)), this.inventory.getStackInSlot(slot(line, 3)),
                this.inventory.getStackInSlot(slot(line, 4)));
        RecipeHolder<BreederRecipe> found = this.level.getRecipeManager().getRecipeFor(ModRecipes.BREEDER_RECIPE_TYPE.get(), new ContainerRecipeInput(container), this.level).orElse(null);
        if (found == null) this.progress[line] = 0;
        this.recipes[line] = found;
        return found;
    }

    // endregion

    public ContainerData createMenuData() {
        return new ContainerData() {
            @Override
            public int get(int index) {
                int line = index % MAX_LINES;
                return switch (index / MAX_LINES) {
                    case 0 -> progress[line];
                    case 1 -> totalTime[line];
                    default -> status[line];
                };
            }

            @Override
            public void set(int index, int value) {
                // read only
            }

            @Override
            public int getCount() {
                return MAX_LINES * 3;
            }
        };
    }

    public NonNullList<ItemStack> getDrops() {
        NonNullList<ItemStack> drops = NonNullList.create();
        for (int s = 0; s < this.inventory.getSlots(); s++) drops.add(this.inventory.getStackInSlot(s));
        return drops;
    }

    /** Pipes can fill any input slot of an unlocked line and the upgrade slots; nothing comes out. */
    public IItemHandler getAutomationHandler() {
        return new IItemHandler() {
            @Override
            public int getSlots() {
                return inventory.getSlots();
            }

            @Override
            public @NotNull ItemStack getStackInSlot(int slot) {
                return inventory.getStackInSlot(slot);
            }

            @Override
            public @NotNull ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {
                if (slot >= UPGRADE_SLOTS && (slot - UPGRADE_SLOTS) / SLOTS_PER_LINE >= lines) return stack;
                return inventory.insertItem(slot, stack, simulate);
            }

            @Override
            public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) {
                return ItemStack.EMPTY;
            }

            @Override
            public int getSlotLimit(int slot) {
                return inventory.getSlotLimit(slot);
            }

            @Override
            public boolean isItemValid(int slot, @NotNull ItemStack stack) {
                return inventory.isItemValid(slot, stack);
            }
        };
    }

    @Override
    public SizedContent createContent(ServerPlayer player) {
        return new SizedContent(getBlockPos(), this.lines);
    }

    @Override
    public @NotNull Component getDisplayName() {
        return Component.translatable("block.resourcefulbees.apiary_breeder");
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, @NotNull Inventory playerInventory, @NotNull Player player) {
        return new ApiaryBreederMenu(id, playerInventory, this, this.lines, createMenuData());
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Inventory")) this.inventory.deserializeNBT(registries, tag.getCompound("Inventory"));
        this.apiaryPos = NbtUtils.readBlockPos(tag, "Apiary").orElse(null);
        int[] saved = tag.getIntArray("Progress");
        System.arraycopy(saved, 0, this.progress, 0, Math.min(saved.length, MAX_LINES));
        onUpgradesChanged();
        java.util.Arrays.fill(this.recipes, null);
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Inventory", this.inventory.serializeNBT(registries));
        if (this.apiaryPos != null) tag.put("Apiary", NbtUtils.writeBlockPos(this.apiaryPos));
        tag.putIntArray("Progress", this.progress);
    }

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
