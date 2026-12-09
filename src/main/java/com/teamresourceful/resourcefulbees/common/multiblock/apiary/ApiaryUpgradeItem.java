package com.teamresourceful.resourcefulbees.common.multiblock.apiary;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/** The 1.16 apiary upgrades: storage slots, extra breeding lines and faster breeding. */
public class ApiaryUpgradeItem extends Item {

    public enum Kind { STORAGE, BREEDER, BREED_TIME }

    private final Kind kind;
    private final int value;

    public ApiaryUpgradeItem(Properties properties, Kind kind, int value) {
        super(properties);
        this.kind = kind;
        this.value = value;
    }

    public Kind kind() {
        return this.kind;
    }

    /** Storage: slot count. Breeder: lines added per item. Breed time: ticks taken off per item. */
    public int value() {
        return this.value;
    }

    public static int value(ItemStack stack, Kind kind) {
        return stack.getItem() instanceof ApiaryUpgradeItem upgrade && upgrade.kind == kind ? upgrade.value : 0;
    }

    /** Sneak-right-click an Apiary Storage or Apiary Breeder to put the upgrade in. */
    @Override
    public @NotNull net.minecraft.world.InteractionResult useOn(@NotNull net.minecraft.world.item.context.UseOnContext context) {
        var level = context.getLevel();
        var player = context.getPlayer();
        var entity = level.getBlockEntity(context.getClickedPos());
        boolean fits = this.kind == Kind.STORAGE ? entity instanceof ApiaryStorageBlockEntity : entity instanceof ApiaryBreederBlockEntity;
        if (!fits || player == null) return super.useOn(context);
        if (level.isClientSide()) return net.minecraft.world.InteractionResult.SUCCESS;
        ItemStack held = context.getItemInHand();
        Component message;
        if (entity instanceof ApiaryStorageBlockEntity storage) {
            int current = ApiaryUpgradeItem.value(storage.getInventory().getStackInSlot(ApiaryStorageBlockEntity.UPGRADE_SLOT), Kind.STORAGE);
            if (current == this.value) {
                message = Component.translatable(ApiaryLang.UPGRADE_SAME);
            } else {
                ItemStack old = storage.swapUpgrade(held);
                if (old == null) {
                    message = Component.translatable(ApiaryLang.UPGRADE_TOO_SMALL);
                } else {
                    if (!player.getAbilities().instabuild) held.shrink(1);
                    if (!old.isEmpty()) player.getInventory().placeItemBackInInventory(old);
                    message = Component.translatable(ApiaryLang.UPGRADE_APPLIED, this.value);
                }
            }
        } else {
            ApiaryBreederBlockEntity breeder = (ApiaryBreederBlockEntity) entity;
            if (breeder.addUpgrade(held)) {
                if (!player.getAbilities().instabuild) held.shrink(1);
                message = Component.translatable(ApiaryLang.UPGRADE_ADDED);
            } else {
                message = Component.translatable(ApiaryLang.UPGRADE_NO_ROOM);
            }
        }
        player.displayClientMessage(message, true);
        return net.minecraft.world.InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        String key = switch (this.kind) {
            case STORAGE -> ApiaryLang.TOOLTIP_UPGRADE_SLOTS;
            case BREEDER -> ApiaryLang.TOOLTIP_BREEDER_UPGRADE;
            case BREED_TIME -> ApiaryLang.TOOLTIP_BREED_TIME_UPGRADE;
        };
        tooltip.add(Component.translatable(key, this.kind == Kind.BREED_TIME ? this.value / 20 : this.value).withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable(this.kind == Kind.STORAGE ? ApiaryLang.TOOLTIP_UPGRADE_HOW_STORAGE : ApiaryLang.TOOLTIP_UPGRADE_HOW_BREEDER).withStyle(ChatFormatting.GRAY));
    }
}
