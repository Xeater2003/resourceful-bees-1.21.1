package com.teamresourceful.resourcefulbees.common.multiblock.centrifuge;

import com.teamresourceful.resourcefulbees.common.menus.AbstractModContainerMenu;
import com.teamresourceful.resourcefulbees.common.menus.content.PositionContent;
import com.teamresourceful.resourcefulbees.common.registries.minecraft.ModMenuTypes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * One screen for the whole centrifuge, laid out as in 1.16: inputs on top with an arrow under each,
 * two columns of output slots under each input, the player inventory below.
 */
public class MultiblockCentrifugeMenu extends AbstractModContainerMenu<CentrifugeControllerEntity> {

    public static final int INPUT_X = 71;
    public static final int OUTPUT_X = 62;
    public static final int TOP = 8;
    public static final int OUTPUT_Y = 44;
    public static final int INV_Y = 104;

    private final ContainerData data;
    private final CentrifugeTier tier;
    /** Client only: the screen shows the tanks instead of the output slots. */
    public boolean showFluids = false;

    public MultiblockCentrifugeMenu(int id, Inventory inv, Optional<PositionContent> content) {
        this(id, inv, PositionContent.getOrNull(content, inv.player.level(), CentrifugeControllerEntity.class), null);
    }

    public MultiblockCentrifugeMenu(int id, Inventory inv, CentrifugeControllerEntity entity, ContainerData data) {
        super(ModMenuTypes.MULTIBLOCK_CENTRIFUGE.get(), id, inv, entity);
        this.tier = entity == null ? CentrifugeTier.NORMAL : entity.getTier();
        this.data = data != null ? data : new SimpleContainerData(CentrifugeControllerEntity.menuDataSize(this.tier));
        addDataSlots(this.data);
    }

    public static int screenWidth(CentrifugeTier tier) {
        return Math.max(tier.inputs() * 36 + 70, 178);
    }

    @Override
    protected void addMenuSlots() {
        CentrifugeTier tier = this.entity.getTier();
        for (int i = 0; i < tier.inputs(); i++) {
            addSlot(new SlotItemHandler(this.entity.getInventory(), i, INPUT_X + i * 36, TOP));
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < tier.inputs() * 2; col++) {
                int slot = tier.inputs() + row * tier.inputs() * 2 + col;
                addSlot(new SlotItemHandler(this.entity.getInventory(), slot, OUTPUT_X + col * 18, OUTPUT_Y + row * 18) {
                    @Override
                    public boolean mayPlace(@NotNull ItemStack stack) {
                        return false;
                    }

                    @Override
                    public boolean isActive() {
                        return !showFluids;
                    }
                });
            }
        }
    }

    @Override
    protected int getContainerInputEnd() {
        return this.entity.getTier().inputs();
    }

    @Override
    protected int getInventoryStart() {
        return this.entity.getTier().inputs() + this.entity.getTier().outputs();
    }

    @Override
    public int getPlayerInvXOffset() {
        return screenWidth(this.entity.getTier()) / 2 - 81;
    }

    @Override
    public int getPlayerInvYOffset() {
        return INV_Y;
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return !this.entity.isRemoved() && player.distanceToSqr(this.entity.getBlockPos().getCenter()) <= 64 * 2;
    }

    public CentrifugeTier getTier() {
        return this.tier;
    }

    public int getProgress(int input) {
        return this.data.get(input);
    }

    public int getTotalTime(int input) {
        return this.data.get(this.tier.inputs() + input);
    }

    public boolean isWaitingForSpace(int input) {
        return this.data.get(this.tier.inputs() * 2 + input) != 0;
    }

    public int getEnergy() {
        int base = this.tier.inputs() * 3;
        return (this.data.get(base) & 0xFFFF) | ((this.data.get(base + 1) & 0xFFFF) << 16);
    }

    public boolean requiresRedstone() {
        return this.data.get(this.tier.inputs() * 3 + 2) != 0;
    }

    public boolean splitInputs() {
        return this.data.get(this.tier.inputs() * 3 + 3) != 0;
    }

    /** With "split inputs" on, shift-clicking a stack into the centrifuge shares it evenly across the inputs. */
    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player player, int index) {
        if (index >= getInventoryStart() && splitInputs()) {
            Slot slot = this.slots.get(index);
            if (slot.hasItem() && splitIntoInputs(slot.getItem())) {
                slot.setChanged();
                return ItemStack.EMPTY; // done: stops vanilla from repeating the move
            }
        }
        return super.quickMoveStack(player, index);
    }

    private boolean splitIntoInputs(ItemStack stack) {
        List<Slot> targets = new ArrayList<>();
        for (int i = 0; i < this.tier.inputs(); i++) {
            Slot slot = this.slots.get(i);
            ItemStack current = slot.getItem();
            if (slot.mayPlace(stack) && (current.isEmpty() || ItemStack.isSameItemSameComponents(current, stack))) targets.add(slot);
        }
        if (targets.isEmpty()) return false;
        int total = stack.getCount();
        int moved = 0;
        for (int k = 0; k < targets.size(); k++) {
            Slot target = targets.get(k);
            int share = total / targets.size() + (k < total % targets.size() ? 1 : 0);
            ItemStack current = target.getItem();
            int move = Math.min(share, target.getMaxStackSize(stack) - current.getCount());
            if (move <= 0) continue;
            target.set(current.isEmpty() ? stack.copyWithCount(move) : current.copyWithCount(current.getCount() + move));
            stack.shrink(move);
            moved += move;
        }
        return moved > 0;
    }
}
