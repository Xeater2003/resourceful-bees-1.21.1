package com.teamresourceful.resourcefulbees.common.transfer.fluid;

import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

import javax.annotation.Nullable;
import java.util.Objects;

/**
 * A fluid with an amount (in millibuckets) and optional extra data. Mutable, like Botarium's FluidHolder.
 */
public final class FluidHolder {

    private Fluid fluid;
    private long amount;
    @Nullable
    private CompoundTag compound;

    public FluidHolder(Fluid fluid, long amount, @Nullable CompoundTag compound) {
        this.fluid = fluid;
        this.amount = amount;
        this.compound = compound;
    }

    public static FluidHolder of(Fluid fluid) {
        return new FluidHolder(fluid, FluidHooks.getBucketAmount(), null);
    }

    public static FluidHolder of(Fluid fluid, double buckets, @Nullable CompoundTag tag) {
        return new FluidHolder(fluid, FluidHooks.buckets(buckets), tag);
    }

    public Fluid getFluid() {
        return fluid;
    }

    public void setFluid(Fluid fluid) {
        this.fluid = fluid;
    }

    public long getFluidAmount() {
        return amount;
    }

    public void setAmount(long amount) {
        this.amount = amount;
    }

    @Nullable
    public CompoundTag getCompound() {
        return compound;
    }

    public void setCompound(@Nullable CompoundTag compound) {
        this.compound = compound;
    }

    public boolean isEmpty() {
        return fluid == Fluids.EMPTY || amount <= 0;
    }

    /** Same fluid and same extra data, the amount doesn't matter */
    public boolean matches(FluidHolder other) {
        return other != null && fluid.isSame(other.fluid) && Objects.equals(compound, other.compound);
    }

    public FluidHolder copyHolder() {
        return new FluidHolder(fluid, amount, compound == null ? null : compound.copy());
    }

    public FluidHolder copyWithAmount(long amount) {
        FluidHolder copy = copyHolder();
        copy.setAmount(amount);
        return copy;
    }

    public Holder<Fluid> getFluidHolder() {
        return fluid.builtInRegistryHolder();
    }

    public boolean is(TagKey<Fluid> tag) {
        return fluid.is(tag);
    }

    public boolean is(Fluid other) {
        return fluid.isSame(other);
    }

    public CompoundTag serialize() {
        return FluidHooks.toCompound(this);
    }

    public void deserialize(CompoundTag tag) {
        FluidHolder read = FluidHooks.fluidFromCompound(tag);
        this.fluid = read.fluid;
        this.amount = read.amount;
        this.compound = read.compound;
    }
}
