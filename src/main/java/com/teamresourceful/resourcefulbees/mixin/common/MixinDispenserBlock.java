package com.teamresourceful.resourcefulbees.mixin.common;

import com.teamresourceful.resourcefulbees.common.items.dispenser.ShearsDispenserBehavior;
import com.teamresourceful.resourcefulbees.common.lib.constants.ModConstants;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DispenserBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lets dispensers use any shear-like item on Resourceful Bees hives.
 * 1.20 captured locals in dispenseFrom; 1.21 changed that method, so this wraps the behavior getDispenseMethod returns,
 * which has the same effect (droppers override getDispenseMethod and are unaffected, as before).
 */
@Mixin(DispenserBlock.class)
public abstract class MixinDispenserBlock {

    @Inject(method = "getDispenseMethod", at = @At("RETURN"), cancellable = true)
    private void resourcefulbees$wrapShears(Level level, ItemStack stack, CallbackInfoReturnable<DispenseItemBehavior> cir) {
        if (ModConstants.SHEAR_ACTION.test(stack)) {
            cir.setReturnValue(new ShearsDispenserBehavior(cir.getReturnValue()));
        }
    }
}
