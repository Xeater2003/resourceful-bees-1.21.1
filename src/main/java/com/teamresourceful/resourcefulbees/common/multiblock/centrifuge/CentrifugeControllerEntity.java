package com.teamresourceful.resourcefulbees.common.multiblock.centrifuge;

import com.teamresourceful.resourcefulbees.common.menus.content.PositionContent;
import com.teamresourceful.resourcefulbees.common.recipes.centrifuge.CentrifugeRecipe;
import com.teamresourceful.resourcefulbees.common.recipes.centrifuge.outputs.FluidOutput;
import com.teamresourceful.resourcefulbees.common.recipes.centrifuge.outputs.ItemOutput;
import com.teamresourceful.resourcefulbees.common.registries.minecraft.ModBlockEntityTypes;
import com.teamresourceful.resourcefullib.common.menu.ContentMenuProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The machine of a multiblock centrifuge, a 1.21 rebuild of Resourceful Bees 1.16's centrifuge controller.
 * Each input slot runs its own recipe; outputs go to a shared grid of slots and to one tank per input.
 * <p>
 * Changes from 1.16: outputs are rolled once when a recipe finishes and held until there is room (1.16
 * re-rolled them every tick it was full), redstone from any part of the structure counts, and there is no
 * bottle slot since current recipes don't use bottles.
 */
public class CentrifugeControllerEntity extends CentrifugePartEntity implements ContentMenuProvider<PositionContent> {

    private static final int SYNC_INTERVAL = 10;

    private final CentrifugeTier tier;
    private final ItemStackHandler inventory;
    private final FluidTank[] tanks;
    private final Tanks fluidTanks = new Tanks();
    private final Energy energy;

    private final int[] progress;
    private final int[] totalTime;
    /** Outputs rolled for an input whose recipe finished, waiting for room. */
    private final List<List<ItemStack>> pendingItems = new ArrayList<>();
    private final List<List<FluidStack>> pendingFluids = new ArrayList<>();
    @SuppressWarnings("unchecked")
    private final RecipeHolder<CentrifugeRecipe>[] recipes;
    private final ItemStack[] recipeStacks;

    private boolean requiresRedstone = false;
    private boolean splitInputs = true;
    private boolean powered = false;
    private boolean syncNeeded = false;
    private int ticks = 0;

    @SuppressWarnings("unchecked")
    public CentrifugeControllerEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntityTypes.CENTRIFUGE_CONTROLLER_ENTITY.get(), pos, state);
        this.tier = state.getBlock() instanceof MultiblockCentrifugeBlock block ? block.getTier() : CentrifugeTier.NORMAL;
        int inputs = this.tier.inputs();
        this.inventory = new ItemStackHandler(inputs + this.tier.outputs()) {
            @Override
            protected void onContentsChanged(int slot) {
                setChanged();
            }
        };
        this.tanks = new FluidTank[this.tier.tanks()];
        for (int i = 0; i < this.tanks.length; i++) {
            this.tanks[i] = new FluidTank(this.tier.tankCapacity()) {
                @Override
                protected void onContentsChanged() {
                    setChanged();
                    syncNeeded = true;
                }
            };
        }
        this.energy = new Energy(this.tier.energyCapacity(), this.tier.maxEnergyReceive());
        this.progress = new int[inputs];
        this.totalTime = new int[inputs];
        this.recipes = new RecipeHolder[inputs];
        this.recipeStacks = new ItemStack[inputs];
        for (int i = 0; i < inputs; i++) {
            this.pendingItems.add(new ArrayList<>());
            this.pendingFluids.add(new ArrayList<>());
            this.recipeStacks[i] = ItemStack.EMPTY;
        }
    }

    @Override
    public CentrifugeTier getTier() {
        return this.tier;
    }

    // region machine

    /** Called by the multiblock each tick while the centrifuge is assembled. */
    void tickMachine(CentrifugeMultiblock multiblock) {
        if (this.level == null) return;
        if (++this.ticks % SYNC_INTERVAL == 0) {
            this.powered = multiblock.isPowered();
            if (this.syncNeeded) {
                this.syncNeeded = false;
                BlockState state = getBlockState();
                this.level.sendBlockUpdated(getBlockPos(), state, state, 2);
            }
        }
        if (this.requiresRedstone && !this.powered) return;
        for (int i = 0; i < this.tier.inputs(); i++) {
            tickInput(i);
        }
    }

    private void tickInput(int i) {
        if (!this.pendingItems.get(i).isEmpty() || !this.pendingFluids.get(i).isEmpty()) {
            if (deliverPending(i)) this.progress[i] = 0;
            return;
        }
        RecipeHolder<CentrifugeRecipe> holder = getRecipe(i);
        ItemStack input = this.inventory.getStackInSlot(i);
        if (holder == null || input.getCount() < holder.value().inputAmount()) {
            this.progress[i] = 0;
            this.totalTime[i] = 0;
            return;
        }
        CentrifugeRecipe recipe = holder.value();
        this.totalTime[i] = this.tier.recipeTime(recipe.time());
        int cost = Math.max(0, recipe.energyPerTick());
        if (this.energy.getEnergyStored() < cost) return;
        this.energy.use(cost);
        this.progress[i]++;
        setChanged();
        if (this.progress[i] >= this.totalTime[i]) {
            input.shrink(recipe.inputAmount());
            this.inventory.setStackInSlot(i, input);
            rollOutputs(i, recipe);
            if (deliverPending(i)) this.progress[i] = 0;
        }
    }

    private void rollOutputs(int i, CentrifugeRecipe recipe) {
        if (this.level == null) return;
        for (CentrifugeRecipe.Output<ItemOutput, ItemStack> output : recipe.itemOutputs()) {
            if (this.level.random.nextDouble() < output.chance()) {
                ItemStack stack = output.pool().next().itemStack().copy();
                if (!stack.isEmpty()) this.pendingItems.get(i).add(stack);
            }
        }
        for (CentrifugeRecipe.Output<FluidOutput, com.teamresourceful.resourcefulbees.common.recipes.base.RecipeFluid> output : recipe.fluidOutputs()) {
            if (this.level.random.nextDouble() < output.chance()) {
                var fluid = output.pool().next().fluid();
                FluidStack stack = new FluidStack(fluid.fluid(), fluid.amount());
                if (fluid.tag() != null && !fluid.tag().isEmpty()) stack.set(DataComponents.CUSTOM_DATA, CustomData.of(fluid.tag()));
                if (!stack.isEmpty()) this.pendingFluids.get(i).add(stack);
            }
        }
    }

    /** Puts the waiting outputs of input {@code i} away if all of them fit. */
    private boolean deliverPending(int i) {
        List<ItemStack> items = this.pendingItems.get(i);
        List<FluidStack> fluids = this.pendingFluids.get(i);
        if (!itemsFit(items) || !fluidsFit(fluids)) return false;
        for (ItemStack stack : items) insertOutput(stack.copy(), false);
        for (FluidStack stack : fluids) fillTank(i, stack.copy(), IFluidHandler.FluidAction.EXECUTE);
        items.clear();
        fluids.clear();
        setChanged();
        return true;
    }

    private boolean itemsFit(List<ItemStack> items) {
        if (items.isEmpty()) return true;
        // simulate on a copy, since several stacks may share slots
        ItemStackHandler copy = new ItemStackHandler(this.inventory.getSlots());
        for (int s = 0; s < this.inventory.getSlots(); s++) copy.setStackInSlot(s, this.inventory.getStackInSlot(s).copy());
        for (ItemStack stack : items) {
            ItemStack rest = stack.copy();
            for (int s = this.tier.inputs(); s < copy.getSlots() && !rest.isEmpty(); s++) rest = copy.insertItem(s, rest, false);
            if (!rest.isEmpty()) return false;
        }
        return true;
    }

    private void insertOutput(ItemStack stack, boolean simulate) {
        for (int s = this.tier.inputs(); s < this.inventory.getSlots() && !stack.isEmpty(); s++) {
            stack = this.inventory.insertItem(s, stack, simulate);
        }
    }

    private boolean fluidsFit(List<FluidStack> fluids) {
        if (fluids.isEmpty()) return true;
        int[] used = new int[this.tanks.length];
        FluidStack[] kinds = new FluidStack[this.tanks.length];
        for (int t = 0; t < this.tanks.length; t++) {
            used[t] = this.tanks[t].getFluidAmount();
            kinds[t] = this.tanks[t].getFluid();
        }
        for (FluidStack stack : fluids) {
            int tank = findTank(stack, kinds, used);
            if (tank < 0) return false;
            if (kinds[tank].isEmpty()) kinds[tank] = stack;
            used[tank] += stack.getAmount();
        }
        return true;
    }

    /** The tank with the same fluid and room, otherwise the first empty one. */
    private int findTank(FluidStack stack, FluidStack[] kinds, int[] used) {
        for (int t = 0; t < kinds.length; t++) {
            if (!kinds[t].isEmpty() && FluidStack.isSameFluidSameComponents(kinds[t], stack) && used[t] + stack.getAmount() <= this.tier.tankCapacity()) return t;
        }
        for (int t = 0; t < kinds.length; t++) {
            if (kinds[t].isEmpty() && stack.getAmount() <= this.tier.tankCapacity()) return t;
        }
        return -1;
    }

    private void fillTank(int input, FluidStack stack, IFluidHandler.FluidAction action) {
        FluidStack[] kinds = new FluidStack[this.tanks.length];
        int[] used = new int[this.tanks.length];
        for (int t = 0; t < this.tanks.length; t++) {
            kinds[t] = this.tanks[t].getFluid();
            used[t] = this.tanks[t].getFluidAmount();
        }
        int tank = findTank(stack, kinds, used);
        if (tank >= 0) this.tanks[tank].fill(stack, action);
    }

    @Nullable
    private RecipeHolder<CentrifugeRecipe> getRecipe(int i) {
        ItemStack input = this.inventory.getStackInSlot(i);
        if (input.isEmpty()) {
            this.recipes[i] = null;
            this.recipeStacks[i] = ItemStack.EMPTY;
            return null;
        }
        if (!ItemStack.isSameItemSameComponents(input, this.recipeStacks[i])) {
            // after loading there is no previous item yet: keep the saved progress
            if (!this.recipeStacks[i].isEmpty()) this.progress[i] = 0;
            this.recipeStacks[i] = input.copyWithCount(1);
            this.recipes[i] = CentrifugeRecipe.getRecipe(this.level, input.copyWithCount(Math.max(input.getCount(), 1))).orElse(null);
            if (this.recipes[i] == null) {
                // the recipe may need more than is in the slot right now; look it up by item alone
                this.recipes[i] = CentrifugeRecipe.getRecipe(this.level, input.copyWithCount(64)).orElse(null);
            }
        }
        return this.recipes[i];
    }

    public boolean isWaitingForSpace(int i) {
        return !this.pendingItems.get(i).isEmpty() || !this.pendingFluids.get(i).isEmpty();
    }

    // endregion

    // region access

    public ItemStackHandler getInventory() {
        return this.inventory;
    }

    /** What pipes and buckets see: drain only. */
    public IFluidHandler getFluidTanks() {
        return this.fluidTanks;
    }

    public FluidTank getTank(int tank) {
        return this.tanks[tank];
    }

    public EnergyStorage getEnergy() {
        return this.energy;
    }

    public boolean requiresRedstone() {
        return this.requiresRedstone;
    }

    public void toggleRequiresRedstone() {
        this.requiresRedstone = !this.requiresRedstone;
        setChanged();
    }

    public boolean splitInputs() {
        return this.splitInputs;
    }

    public void toggleSplitInputs() {
        this.splitInputs = !this.splitInputs;
        setChanged();
    }

    public void drainTank(int tank) {
        if (tank < 0 || tank >= this.tanks.length) return;
        this.tanks[tank].setFluid(FluidStack.EMPTY);
        setChanged();
        if (this.level != null) {
            BlockState state = getBlockState();
            this.level.sendBlockUpdated(getBlockPos(), state, state, 2);
        }
    }

    public NonNullList<ItemStack> getDrops() {
        NonNullList<ItemStack> drops = NonNullList.create();
        for (int s = 0; s < this.inventory.getSlots(); s++) drops.add(this.inventory.getStackInSlot(s));
        this.pendingItems.forEach(drops::addAll);
        return drops;
    }

    /** Items for automation: insert into inputs, extract from outputs. */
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
                return slot < tier.inputs() ? inventory.insertItem(slot, stack, simulate) : stack;
            }

            @Override
            public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) {
                return slot >= tier.inputs() ? inventory.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
            }

            @Override
            public int getSlotLimit(int slot) {
                return inventory.getSlotLimit(slot);
            }

            @Override
            public boolean isItemValid(int slot, @NotNull ItemStack stack) {
                return slot < tier.inputs();
            }
        };
    }

    /** Progress, recipe times, energy and the redstone setting for the open screen. Ints are sent as shorts, so energy is split. */
    public ContainerData createMenuData() {
        int inputs = this.tier.inputs();
        return new ContainerData() {
            @Override
            public int get(int index) {
                if (index < inputs) return progress[index];
                if (index < inputs * 2) return totalTime[index - inputs];
                if (index < inputs * 3) return isWaitingForSpace(index - inputs * 2) ? 1 : 0;
                return switch (index - inputs * 3) {
                    case 0 -> energy.getEnergyStored() & 0xFFFF;
                    case 1 -> energy.getEnergyStored() >>> 16;
                    case 2 -> requiresRedstone ? 1 : 0;
                    case 3 -> splitInputs ? 1 : 0;
                    default -> 0;
                };
            }

            @Override
            public void set(int index, int value) {
                // server side data, read only
            }

            @Override
            public int getCount() {
                return menuDataSize(tier);
            }
        };
    }

    public static int menuDataSize(CentrifugeTier tier) {
        return tier.inputs() * 3 + 4;
    }

    // endregion

    // region menu

    @Override
    public PositionContent createContent(ServerPlayer player) {
        return new PositionContent(getBlockPos());
    }

    @Override
    public @NotNull Component getDisplayName() {
        return Component.translatable(this.tier == CentrifugeTier.ELITE ? CentrifugeLang.TITLE_ELITE : CentrifugeLang.TITLE);
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, @NotNull Inventory playerInventory, @NotNull Player player) {
        return new MultiblockCentrifugeMenu(id, playerInventory, this, createMenuData());
    }

    // endregion

    // region NBT

    @Override
    protected void readNBT(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        if (tag.contains("Inventory")) this.inventory.deserializeNBT(registries, tag.getCompound("Inventory"));
        readTanks(tag, registries);
        if (tag.contains("Energy")) this.energy.deserializeNBT(registries, tag.get("Energy"));
        int[] saved = tag.getIntArray("Progress");
        System.arraycopy(saved, 0, this.progress, 0, Math.min(saved.length, this.progress.length));
        this.requiresRedstone = tag.getBoolean("RequiresRedstone");
        this.splitInputs = !tag.contains("SplitInputs") || tag.getBoolean("SplitInputs");
        ListTag pending = tag.getList("Pending", Tag.TAG_COMPOUND);
        for (int i = 0; i < Math.min(pending.size(), this.tier.inputs()); i++) {
            CompoundTag entry = pending.getCompound(i);
            List<ItemStack> items = this.pendingItems.get(i);
            items.clear();
            entry.getList("Items", Tag.TAG_COMPOUND).forEach(t -> ItemStack.parse(registries, t).ifPresent(items::add));
            List<FluidStack> fluids = this.pendingFluids.get(i);
            fluids.clear();
            entry.getList("Fluids", Tag.TAG_COMPOUND).forEach(t -> FluidStack.parse(registries, t).ifPresent(fluids::add));
        }
    }

    @Override
    protected @NotNull CompoundTag writeNBT(@NotNull HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.put("Inventory", this.inventory.serializeNBT(registries));
        writeTanks(tag, registries);
        tag.put("Energy", this.energy.serializeNBT(registries));
        tag.putIntArray("Progress", this.progress);
        tag.putBoolean("RequiresRedstone", this.requiresRedstone);
        tag.putBoolean("SplitInputs", this.splitInputs);
        ListTag pending = new ListTag();
        for (int i = 0; i < this.tier.inputs(); i++) {
            CompoundTag entry = new CompoundTag();
            ListTag items = new ListTag();
            this.pendingItems.get(i).forEach(stack -> items.add(stack.save(registries)));
            ListTag fluids = new ListTag();
            this.pendingFluids.get(i).forEach(stack -> fluids.add(stack.save(registries)));
            entry.put("Items", items);
            entry.put("Fluids", fluids);
            pending.add(entry);
        }
        tag.put("Pending", pending);
        return tag;
    }

    private void readTanks(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = tag.getList("Tanks", Tag.TAG_COMPOUND);
        for (int t = 0; t < this.tanks.length; t++) {
            this.tanks[t].setFluid(t < list.size() ? FluidStack.parseOptional(registries, list.getCompound(t)) : FluidStack.EMPTY);
        }
    }

    private void writeTanks(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (FluidTank tank : this.tanks) list.add(tank.getFluid().saveOptional(registries));
        tag.put("Tanks", list);
    }

    /** Clients get the tanks and energy for the screen; items go through the menu. */
    @Override
    protected @Nullable CompoundTag getUpdateNBT(@NotNull HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        writeTanks(tag, registries);
        tag.put("Energy", this.energy.serializeNBT(registries));
        return tag;
    }

    @Override
    protected void handleUpdateNBT(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        readTanks(tag, registries);
        if (tag.contains("Energy")) this.energy.deserializeNBT(registries, tag.get("Energy"));
    }

    // endregion

    private class Tanks implements IFluidHandler {

        @Override
        public int getTanks() {
            return tanks.length;
        }

        @Override
        public @NotNull FluidStack getFluidInTank(int tank) {
            return tanks[tank].getFluid();
        }

        @Override
        public int getTankCapacity(int tank) {
            return tanks[tank].getCapacity();
        }

        @Override
        public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
            return false;
        }

        @Override
        public int fill(@NotNull FluidStack resource, @NotNull FluidAction action) {
            return 0;
        }

        @Override
        public @NotNull FluidStack drain(@NotNull FluidStack resource, @NotNull FluidAction action) {
            for (FluidTank tank : tanks) {
                if (FluidStack.isSameFluidSameComponents(tank.getFluid(), resource)) return tank.drain(resource, action);
            }
            return FluidStack.EMPTY;
        }

        @Override
        public @NotNull FluidStack drain(int maxDrain, @NotNull FluidAction action) {
            for (FluidTank tank : tanks) {
                if (!tank.isEmpty()) return tank.drain(maxDrain, action);
            }
            return FluidStack.EMPTY;
        }
    }

    /** Receives energy only; the machine uses it directly. */
    private class Energy extends EnergyStorage {

        Energy(int capacity, int maxReceive) {
            super(capacity, maxReceive, 0);
        }

        void use(int amount) {
            this.energy = Math.max(0, this.energy - amount);
            setChanged();
        }

        @Override
        public int receiveEnergy(int toReceive, boolean simulate) {
            int received = super.receiveEnergy(toReceive, simulate);
            if (received > 0 && !simulate) setChanged();
            return received;
        }
    }
}
