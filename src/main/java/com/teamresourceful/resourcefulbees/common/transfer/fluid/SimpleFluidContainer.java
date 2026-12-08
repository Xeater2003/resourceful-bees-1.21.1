package com.teamresourceful.resourcefulbees.common.transfer.fluid;

import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.material.Fluids;

import java.util.List;
import java.util.Objects;
import java.util.function.BiPredicate;
import java.util.function.IntToLongFunction;

/**
 * A container with a fixed number of tanks, each holding one fluid.
 */
public class SimpleFluidContainer implements FluidContainer {

    public static final String FLUID_KEY = "StoredFluids";
    public static final String DATA_KEY = "BotariumData";

    public NonNullList<FluidHolder> storedFluid;
    public final IntToLongFunction maxAmount;
    public final BiPredicate<Integer, FluidHolder> fluidFilter;

    public SimpleFluidContainer(IntToLongFunction maxAmount, int tanks, BiPredicate<Integer, FluidHolder> fluidFilter) {
        this.maxAmount = maxAmount;
        this.fluidFilter = fluidFilter;
        this.storedFluid = NonNullList.withSize(tanks, FluidHooks.emptyFluid());
    }

    public SimpleFluidContainer(long maxAmount, int tanks, BiPredicate<Integer, FluidHolder> fluidFilter) {
        this(tank -> maxAmount, tanks, fluidFilter);
    }

    @Override
    public long insertFluid(FluidHolder fluid, boolean simulate) {
        for (int tank = 0; tank < storedFluid.size(); tank++) {
            if (!fluidFilter.test(tank, fluid)) continue;
            FluidHolder stored = storedFluid.get(tank);
            long capacity = maxAmount.applyAsLong(tank);
            if (stored.isEmpty()) {
                long amount = Math.clamp(fluid.getFluidAmount(), 0, capacity);
                if (!simulate) storedFluid.set(tank, fluid.copyWithAmount(amount));
                return amount;
            }
            if (stored.matches(fluid)) {
                long amount = Math.clamp(fluid.getFluidAmount(), 0, capacity - stored.getFluidAmount());
                if (!simulate) stored.setAmount(stored.getFluidAmount() + amount);
                return amount;
            }
        }
        return 0;
    }

    @Override
    public FluidHolder extractFluid(FluidHolder fluid, boolean simulate) {
        return extract(fluid, simulate);
    }

    protected FluidHolder extract(FluidHolder fluid, boolean simulate) {
        for (int tank = 0; tank < storedFluid.size(); tank++) {
            if (!fluidFilter.test(tank, fluid)) continue;
            FluidHolder stored = storedFluid.get(tank);
            if (stored.matches(fluid)) {
                long amount = Math.clamp(fluid.getFluidAmount(), 0, stored.getFluidAmount());
                FluidHolder extracted = fluid.copyWithAmount(amount);
                if (!simulate) {
                    stored.setAmount(stored.getFluidAmount() - amount);
                    if (stored.getFluidAmount() == 0) storedFluid.set(tank, FluidHooks.emptyFluid());
                }
                return extracted;
            }
        }
        return FluidHooks.emptyFluid();
    }

    @Override
    public long extractFromSlot(FluidHolder fluidHolder, FluidHolder toExtract, Runnable snapshot) {
        if (Objects.equals(fluidHolder.getCompound(), toExtract.getCompound()) && fluidHolder.getFluid().isSame(toExtract.getFluid())) {
            long extracted = Math.clamp(toExtract.getFluidAmount(), 0, fluidHolder.getFluidAmount());
            snapshot.run();
            fluidHolder.setAmount(fluidHolder.getFluidAmount() - extracted);
            if (fluidHolder.getFluidAmount() == 0) fluidHolder.setFluid(Fluids.EMPTY);
            return extracted;
        }
        return 0;
    }

    @Override
    public void setFluid(int slot, FluidHolder fluid) {
        storedFluid.set(slot, fluid);
    }

    @Override
    public List<FluidHolder> getFluids() {
        return storedFluid;
    }

    @Override
    public int getSize() {
        return storedFluid.size();
    }

    @Override
    public boolean isEmpty() {
        return storedFluid.isEmpty() || storedFluid.getFirst().isEmpty();
    }

    @Override
    public SimpleFluidContainer copy() {
        return new SimpleFluidContainer(maxAmount, getSize(), fluidFilter);
    }

    @Override
    public long getTankCapacity(int tankSlot) {
        return maxAmount.applyAsLong(tankSlot);
    }

    @Override
    public void fromContainer(FluidContainer container) {
        storedFluid = NonNullList.withSize(container.getSize(), FluidHooks.emptyFluid());
        for (int i = 0; i < container.getSize(); i++) {
            storedFluid.set(i, container.getFluids().get(i).copyHolder());
        }
    }

    @Override
    public CompoundTag serialize(CompoundTag root) {
        CompoundTag tag = root.getCompound(DATA_KEY);
        ListTag fluids = new ListTag();
        for (FluidHolder holder : storedFluid) {
            fluids.add(holder.serialize());
        }
        tag.put(FLUID_KEY, fluids);
        root.put(DATA_KEY, tag);
        return root;
    }

    @Override
    public void deserialize(CompoundTag root) {
        ListTag fluids = root.getCompound(DATA_KEY).getList(FLUID_KEY, Tag.TAG_COMPOUND);
        for (int i = 0; i < fluids.size() && i < storedFluid.size(); i++) {
            storedFluid.set(i, FluidHooks.fluidFromCompound(fluids.getCompound(i)));
        }
    }

    @Override
    public boolean allowsInsertion() {
        return true;
    }

    @Override
    public boolean allowsExtraction() {
        return true;
    }

    @Override
    public FluidSnapshot createSnapshot() {
        return new SimpleFluidSnapshot(this);
    }

    @Override
    public void clearContent() {
        for (int i = 0; i < storedFluid.size(); i++) {
            storedFluid.set(i, FluidHooks.emptyFluid());
        }
    }
}
