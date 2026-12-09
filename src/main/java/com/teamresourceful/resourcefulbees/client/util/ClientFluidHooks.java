package com.teamresourceful.resourcefulbees.client.util;

import com.teamresourceful.resourcefulbees.common.transfer.fluid.FluidHolder;
import com.teamresourceful.resourcefulbees.common.transfer.fluid.FluidHooks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.InventoryMenu;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;

/**
 * Client-side fluid helpers that Botarium's ClientFluidHooks used to provide.
 */
public final class ClientFluidHooks {

    private ClientFluidHooks() {}

    public static TextureAtlasSprite getFluidSprite(FluidHolder holder) {
        var stack = FluidHooks.toFluidStack(holder);
        var texture = IClientFluidTypeExtensions.of(holder.getFluid()).getStillTexture(stack);
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(texture);
    }

    /** ARGB color; fluids that return no alpha are made opaque. */
    public static int getFluidColor(FluidHolder holder) {
        int color = IClientFluidTypeExtensions.of(holder.getFluid()).getTintColor(FluidHooks.toFluidStack(holder));
        return (color & 0xFF000000) == 0 ? color | 0xFF000000 : color;
    }

    public static Component getDisplayName(FluidHolder holder) {
        return FluidHooks.toFluidStack(holder).getHoverName();
    }
}
