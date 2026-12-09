package com.teamresourceful.resourcefulbees.common.multiblock.apiary;

import com.teamresourceful.resourcefulbees.common.registries.minecraft.ModMenuTypes;
import com.teamresourceful.resourcefulbees.common.util.WorldUtils;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

/** The Apiary Storage screen, laid out as in 1.16: upgrade slot in a side panel, 9 columns of slots (12 at 108). */
public class ApiaryStorageMenu extends AbstractContainerMenu {

    private final ApiaryStorageBlockEntity entity;
    private final int slotCount;

    public ApiaryStorageMenu(int id, Inventory inv, Optional<SizedContent> content) {
        this(id, inv, content.map(c -> WorldUtils.getTileEntity(ApiaryStorageBlockEntity.class, inv.player.level(), c.pos())).orElse(null),
                content.map(SizedContent::size).orElse(ApiaryStorageBlockEntity.BASE_SLOTS));
    }

    public ApiaryStorageMenu(int id, Inventory inv, ApiaryStorageBlockEntity entity, int slotCount) {
        super(ModMenuTypes.APIARY_STORAGE.get(), id);
        this.entity = entity;
        this.slotCount = slotCount;
        if (entity == null) return;
        addSlot(new SlotItemHandler(entity.getInventory(), ApiaryStorageBlockEntity.UPGRADE_SLOT, 7, 18));
        int columns = columns(slotCount);
        int rows = rows(slotCount);
        for (int index = 0; index < slotCount; index++) {
            int page = index / ApiaryStorageBlockEntity.PAGE_SLOTS;
            int onPage = index % ApiaryStorageBlockEntity.PAGE_SLOTS;
            addSlot(new SlotItemHandler(entity.getInventory(), 1 + index, 34 + (onPage % columns) * 18, 18 + (onPage / columns) * 18) {
                @Override
                public boolean mayPlace(@NotNull ItemStack stack) {
                    return false;
                }

                @Override
                public boolean isActive() {
                    return page == ApiaryStorageMenu.this.page;
                }
            });
        }
        int invX = 26 + (slotCount >= 108 ? 35 : 8);
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 9; j++) addSlot(new Slot(inv, j + i * 9 + 9, invX + j * 18, 32 + rows * 18 + i * 18));
        }
        for (int k = 0; k < 9; k++) addSlot(new Slot(inv, k, invX + k * 18, 90 + rows * 18));
    }

    /** Which page of storage slots the screen shows (client only; the netherite upgrade has two). */
    private int page = 0;

    public int getPage() {
        return this.page;
    }

    public int getPages() {
        return (this.slotCount + ApiaryStorageBlockEntity.PAGE_SLOTS - 1) / ApiaryStorageBlockEntity.PAGE_SLOTS;
    }

    public void setPage(int page) {
        this.page = Math.floorMod(page, getPages());
    }

    public static int columns(int slots) {
        return slots >= 108 ? 12 : 9;
    }

    /** Rows shown on one page. */
    public static int rows(int slots) {
        return Math.min(slots, ApiaryStorageBlockEntity.PAGE_SLOTS) / columns(slots);
    }

    public ApiaryStorageBlockEntity getEntity() {
        return this.entity;
    }

    public int getSlotCount() {
        return this.slotCount;
    }

    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        int playerStart = 1 + this.slotCount;
        if (index < playerStart) {
            if (!moveItemStackTo(stack, playerStart, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, 1, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    /** Stays open near the block, or anywhere in (or right around) the apiary room it belongs to. */
    @Override
    public boolean stillValid(@NotNull Player player) {
        if (this.entity == null || this.entity.isRemoved()) return false;
        if (player.distanceToSqr(this.entity.getBlockPos().getCenter()) <= 64) return true;
        var apiary = this.entity.getApiary();
        return apiary != null && net.minecraft.world.phys.AABB.of(apiary.getBounds()).inflate(8).contains(player.position());
    }
}
