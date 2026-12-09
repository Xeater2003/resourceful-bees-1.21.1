package com.teamresourceful.resourcefulbees.common.transfer;

import net.neoforged.neoforge.items.wrapper.InvWrapper;
import com.teamresourceful.resourcefulbees.common.registries.minecraft.ModBlockEntityTypes;
import com.teamresourceful.resourcefulbees.common.registries.minecraft.ModItems;
import com.teamresourceful.resourcefulbees.common.transfer.energy.BotariumEnergyBlock;
import com.teamresourceful.resourcefulbees.common.transfer.energy.EnergyContainerHandler;
import com.teamresourceful.resourcefulbees.common.transfer.fluid.BotariumFluidBlock;
import com.teamresourceful.resourcefulbees.common.transfer.fluid.FluidContainerHandler;
import com.teamresourceful.resourcefullib.common.registry.RegistryEntry;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.fluids.capability.wrappers.FluidBucketWrapper;

/**
 * Exposes the fluid and energy containers of the block entities as NeoForge capabilities.
 * Botarium did this automatically on Forge.
 */
public final class TransferCapabilities {

    private TransferCapabilities() {
    }

    public static void register(RegisterCapabilitiesEvent event) {
        for (RegistryEntry<BlockEntityType<?>> entry : ModBlockEntityTypes.BLOCK_ENTITY_TYPES.getEntries()) {
            BlockEntityType<?> type = entry.get();
            event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, type, (blockEntity, side) -> {
                if (blockEntity instanceof BotariumFluidBlock<?> fluidBlock && fluidBlock.getFluidContainer() != null) {
                    return new FluidContainerHandler(fluidBlock.getFluidContainer().getContainer(side));
                }
                return null;
            });
            event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, type, (blockEntity, side) -> {
                if (blockEntity instanceof BotariumEnergyBlock<?> energyBlock && energyBlock.getEnergyStorage() != null) {
                    return new EnergyContainerHandler(energyBlock.getEnergyStorage().getContainer(side));
                }
                return null;
            });
            // Botarium exposed the whole inventory without sides, InvWrapper does the same
            event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, type, (blockEntity, side) -> {
                if (blockEntity instanceof ItemContainerBlock containerBlock && containerBlock.getContainer() != null) {
                    return new InvWrapper(containerBlock.getContainer());
                }
                return null;
            });
        }

        // NeoForge only adds the bucket fluid handler to the vanilla BucketItem class itself
        Item[] buckets = ModItems.HONEY_BUCKET_ITEMS.boundStream().toArray(Item[]::new);
        if (buckets.length > 0) {
            event.registerItem(Capabilities.FluidHandler.ITEM, (stack, ctx) -> new FluidBucketWrapper(stack), buckets);
        }
    }
}
