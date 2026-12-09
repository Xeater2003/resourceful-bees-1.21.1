package com.teamresourceful.resourcefulbees.common.multiblock.apiary;

import com.teamresourceful.resourcefulbees.common.registries.minecraft.ModMenuTypes;
import com.teamresourceful.resourcefulbees.common.util.WorldUtils;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

/** The Apiary Breeder screen, laid out as in 1.16: upgrades in a side panel, one row per breeding line. */
public class ApiaryBreederMenu extends AbstractContainerMenu {

    private static final int[] LINE_X = {33, 69, 105, 141, 177};

    private final ApiaryBreederBlockEntity entity;
    private final int lines;
    private final ContainerData data;

    public ApiaryBreederMenu(int id, Inventory inv, Optional<SizedContent> content) {
        this(id, inv, content.map(c -> WorldUtils.getTileEntity(ApiaryBreederBlockEntity.class, inv.player.level(), c.pos())).orElse(null),
                content.map(SizedContent::size).orElse(1), new SimpleContainerData(ApiaryBreederBlockEntity.MAX_LINES * 3));
    }

    public ApiaryBreederMenu(int id, Inventory inv, ApiaryBreederBlockEntity entity, int lines, ContainerData data) {
        super(ModMenuTypes.APIARY_BREEDER.get(), id);
        this.entity = entity;
        this.lines = lines;
        this.data = data;
        addDataSlots(data);
        if (entity == null) return;
        for (int i = 0; i < ApiaryBreederBlockEntity.UPGRADE_SLOTS; i++) {
            addSlot(new SlotItemHandler(entity.getInventory(), i, 6, 22 + i * 18));
        }
        for (int line = 0; line < lines; line++) {
            for (int part = 0; part < ApiaryBreederBlockEntity.SLOTS_PER_LINE; part++) {
                addSlot(new SlotItemHandler(entity.getInventory(), ApiaryBreederBlockEntity.slot(line, part), LINE_X[part], 18 + line * 20));
            }
        }
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 9; j++) addSlot(new Slot(inv, j + i * 9 + 9, 33 + j * 18, 28 + lines * 20 + i * 18));
        }
        for (int k = 0; k < 9; k++) addSlot(new Slot(inv, k, 33 + k * 18, 86 + lines * 20));
    }

    public ApiaryBreederBlockEntity getEntity() {
        return this.entity;
    }

    public int getLines() {
        return this.lines;
    }

    public int getProgress(int line) {
        return this.data.get(line);
    }

    public int getTotalTime(int line) {
        return this.data.get(ApiaryBreederBlockEntity.MAX_LINES + line);
    }

    public int getStatus(int line) {
        return this.data.get(ApiaryBreederBlockEntity.MAX_LINES * 2 + line);
    }

    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        int playerStart = ApiaryBreederBlockEntity.UPGRADE_SLOTS + this.lines * ApiaryBreederBlockEntity.SLOTS_PER_LINE;
        if (index < playerStart) {
            if (!moveItemStackTo(stack, playerStart, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, playerStart, false)) {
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
