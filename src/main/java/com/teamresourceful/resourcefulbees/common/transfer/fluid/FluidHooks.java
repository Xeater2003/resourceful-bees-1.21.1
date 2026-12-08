package com.teamresourceful.resourcefulbees.common.transfer.fluid;

import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

import javax.annotation.Nullable;
import java.util.Optional;

public final class FluidHooks {

    private FluidHooks() {
    }

    public static FluidHolder newFluidHolder(net.minecraft.world.level.material.Fluid fluid, long amount, @Nullable CompoundTag tag) {
        return new FluidHolder(fluid, amount, tag);
    }

    public static FluidHolder emptyFluid() {
        return new FluidHolder(Fluids.EMPTY, 0, null);
    }

    /** On NeoForge amounts are already millibuckets */
    public static long buckets(double buckets) {
        return (long) (buckets * getBucketAmount());
    }

    public static long toMillibuckets(long amount) {
        return amount;
    }

    public static long getBucketAmount() {
        return FluidType.BUCKET_VOLUME;
    }

    public static long getBottleAmount() {
        return 250;
    }

    public static CompoundTag toCompound(FluidHolder holder) {
        CompoundTag tag = new CompoundTag();
        tag.putString("Fluid", BuiltInRegistries.FLUID.getKey(holder.getFluid()).toString());
        tag.putLong("Amount", holder.getFluidAmount());
        if (holder.getCompound() != null) {
            tag.put("Tag", holder.getCompound());
        }
        return tag;
    }

    public static FluidHolder fluidFromCompound(CompoundTag tag) {
        ResourceLocation id = ResourceLocation.tryParse(tag.getString("Fluid"));
        net.minecraft.world.level.material.Fluid fluid = id == null ? Fluids.EMPTY : BuiltInRegistries.FLUID.get(id);
        CompoundTag extra = tag.contains("Tag", Tag.TAG_COMPOUND) ? tag.getCompound("Tag") : null;
        return new FluidHolder(fluid, tag.getLong("Amount"), extra);
    }

    /** The extra data of a holder is not kept in a FluidStack, the fluid and amount are */
    public static FluidStack toFluidStack(FluidHolder holder) {
        if (holder.isEmpty()) return FluidStack.EMPTY;
        return new FluidStack(holder.getFluid(), (int) Math.min(Integer.MAX_VALUE, holder.getFluidAmount()));
    }

    public static FluidHolder fromFluidStack(FluidStack stack) {
        if (stack.isEmpty()) return emptyFluid();
        return new FluidHolder(stack.getFluid(), stack.getAmount(), null);
    }

    public static Optional<IFluidHandler> safeGetBlockFluidManager(BlockEntity entity, @Nullable Direction direction) {
        if (entity.getLevel() == null) return Optional.empty();
        return Optional.ofNullable(entity.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, entity.getBlockPos(), entity.getBlockState(), entity, direction));
    }
}
