package com.teamresourceful.resourcefulbees.common.multiblock.apiary;

import com.mojang.serialization.MapCodec;
import com.teamresourceful.resourcefullib.common.menu.ContentMenuProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Apiary Storage and Apiary Breeder: blocks that go in the walls of a walk-in apiary and open their own screen. */
public class ApiaryPartBlock extends BaseEntityBlock {

    private final boolean breeder;

    public ApiaryPartBlock(Properties properties, boolean breeder) {
        super(properties);
        this.breeder = breeder;
    }

    @Override
    protected @NotNull MapCodec<? extends BaseEntityBlock> codec() {
        throw new UnsupportedOperationException("Resourceful Bees blocks are not data driven");
    }

    @Override
    protected @NotNull RenderShape getRenderShape(@NotNull BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return this.breeder ? new ApiaryBreederBlockEntity(pos, state) : new ApiaryStorageBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(@NotNull Level level, @NotNull BlockState state, @NotNull BlockEntityType<T> type) {
        if (level.isClientSide() || !this.breeder) return null;
        return (lvl, pos, st, entity) -> {
            if (entity instanceof ApiaryBreederBlockEntity breederEntity) ApiaryBreederBlockEntity.serverTick(breederEntity);
        };
    }

    @Override
    protected @NotNull InteractionResult useWithoutItem(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull Player player, @NotNull BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer && level.getBlockEntity(pos) instanceof ContentMenuProvider<?> provider) {
            provider.openMenu(serverPlayer);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected void onRemove(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            NonNullList<ItemStack> drops = null;
            BlockEntity entity = level.getBlockEntity(pos);
            if (entity instanceof ApiaryStorageBlockEntity storage) drops = storage.getDrops();
            else if (entity instanceof ApiaryBreederBlockEntity breederEntity) drops = breederEntity.getDrops();
            if (drops != null) Containers.dropContents(level, pos, drops);
            // tell the apiary right away, so no bee leaves while its storage is gone
            BlockPos apiaryPos = entity instanceof ApiaryStorageBlockEntity storage ? storage.getApiaryPos()
                    : entity instanceof ApiaryBreederBlockEntity breederEntity ? breederEntity.getApiaryPos() : null;
            if (!level.isClientSide() && apiaryPos != null && level.isLoaded(apiaryPos)
                    && level.getBlockEntity(apiaryPos) instanceof com.teamresourceful.resourcefulbees.common.blockentities.ApiaryBlockEntity apiary) {
                apiary.validate();
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull Item.TooltipContext context, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        tooltip.add(Component.translatable(this.breeder ? ApiaryLang.TOOLTIP_BREEDER : ApiaryLang.TOOLTIP_STORAGE).withStyle(ChatFormatting.GRAY));
    }
}
