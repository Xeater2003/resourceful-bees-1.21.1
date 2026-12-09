package com.teamresourceful.resourcefulbees.common.multiblock.apiary;

import com.teamresourceful.resourcefulbees.common.blockentities.ApiaryBlockEntity;
import com.teamresourceful.resourcefulbees.common.menus.content.PositionContent;
import com.teamresourceful.resourcefulbees.common.registries.minecraft.ModMenuTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/** The unfinished apiary: size, offsets, preview, validate and (creative) build. No slots. */
public class ApiarySetupMenu extends AbstractContainerMenu {

    @Nullable
    private final ApiaryBlockEntity entity;
    private final Player player;

    public ApiarySetupMenu(int id, Inventory inv, Optional<PositionContent> content) {
        this(id, inv, PositionContent.getOrNull(content, inv.player.level(), ApiaryBlockEntity.class));
    }

    public ApiarySetupMenu(int id, Inventory inv, @Nullable ApiaryBlockEntity entity) {
        super(ModMenuTypes.APIARY_SETUP.get(), id);
        this.entity = entity;
        this.player = inv.player;
    }

    @Nullable
    public ApiaryBlockEntity getEntity() {
        return this.entity;
    }

    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return this.entity != null && !this.entity.isRemoved() && player.distanceToSqr(this.entity.getBlockPos().getCenter()) <= 64;
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (this.entity != null && this.player instanceof ServerPlayer serverPlayer) this.entity.sendToPlayer(serverPlayer);
    }
}
