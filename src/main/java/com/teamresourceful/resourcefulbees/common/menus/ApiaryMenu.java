package com.teamresourceful.resourcefulbees.common.menus;

import com.teamresourceful.resourcefulbees.common.blockentities.ApiaryBlockEntity;
import com.teamresourceful.resourcefulbees.common.blockentities.base.BlockBee;
import com.teamresourceful.resourcefulbees.common.menus.content.PositionContent;
import com.teamresourceful.resourcefulbees.common.networking.NetworkHandler;
import com.teamresourceful.resourcefulbees.common.networking.packets.client.LockBeePacket;
import com.teamresourceful.resourcefulbees.common.registries.minecraft.ModMenuTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

/** The finished walk-in apiary, as in 1.16: the bees inside, and jar slots to put bees in and take them out. */
public class ApiaryMenu extends AbstractModContainerMenu<ApiaryBlockEntity> {

    public ApiaryMenu(int id, Inventory inv, Optional<PositionContent> content) {
        this(id, inv, PositionContent.getOrNull(content, inv.player.level(), ApiaryBlockEntity.class));
    }

    public ApiaryMenu(int id, Inventory inv, ApiaryBlockEntity entity) {
        super(ModMenuTypes.APIARY.get(), id, inv, entity);
    }

    @Override
    protected void addMenuSlots() {
        addSlot(new SlotItemHandler(entity.getJars(), ApiaryBlockEntity.IMPORT, 74, 37));
        addSlot(new SlotItemHandler(entity.getJars(), ApiaryBlockEntity.EMPTY_JAR, 128, 37));
        addSlot(new SlotItemHandler(entity.getJars(), ApiaryBlockEntity.EXPORT, 182, 37) {
            @Override
            public boolean mayPlace(@NotNull ItemStack stack) {
                return false;
            }
        });
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return this.entity != null && !this.entity.isRemoved() && this.entity.isValid()
                && player.distanceToSqr(this.entity.getBlockPos().getCenter()) <= 64;
    }

    @Override
    public int getContainerInputEnd() {
        return 2;
    }

    @Override
    public int getInventoryStart() {
        return 3;
    }

    @Override
    public int getPlayerInvXOffset() {
        return 56;
    }

    @Override
    public int getPlayerInvYOffset() {
        return 70;
    }

    public void lockOrUnlockBee(int id) {
        if (id >= 0 && id < entity.beeCount()) {
            NetworkHandler.NETWORK.sendToServer(new LockBeePacket(entity.getBlockPos(), id));
        }
    }

    public BlockBee getApiaryBee(int i) {
        return entity.getBees().get(i);
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (player instanceof ServerPlayer serverPlayer) entity.sendToPlayer(serverPlayer);
    }
}
