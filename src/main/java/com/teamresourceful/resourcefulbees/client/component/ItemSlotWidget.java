package com.teamresourceful.resourcefulbees.client.component;

import com.teamresourceful.resourcefulbees.common.lib.constants.ModConstants;
import com.teamresourceful.resourcefullib.client.utils.ScreenUtils;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

public class ItemSlotWidget implements Renderable, net.minecraft.client.gui.components.events.GuiEventListener, net.minecraft.client.gui.narration.NarratableEntry {

    public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(ModConstants.MOD_ID, "textures/gui/beepedia/list_button.png");

    private final int x;
    private final int y;
    private final ItemStack stack;
    private final boolean tooltip;

    public ItemSlotWidget(int x, int y, ItemStack stack) {
        this(x, y, stack, true);
    }

    public ItemSlotWidget(int x, int y, ItemStack stack, boolean tooltip) {
        this.x = x;
        this.y = y;
        this.stack = stack;
        this.tooltip = tooltip;
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        graphics.blit(TEXTURE, this.x, this.y, 0, 0, 20, 20, 20, 60);
        graphics.renderItem(this.stack, this.x + 2, this.y + 2);

        if (mouseX >= this.x && mouseX <= this.x + 20 && mouseY >= this.y && mouseY <= this.y + 20 && this.tooltip) {
            ScreenUtils.setTooltip(com.teamresourceful.resourcefulbees.client.util.JeiBridge.withHint(java.util.List.of(stack.getHoverName())));
        }
    }


    // Port addition: clicking the slot opens JEI (left: recipes, right: uses) when JEI is installed.
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return isMouseOver(mouseX, mouseY) && com.teamresourceful.resourcefulbees.client.util.JeiBridge.showItem(this.stack, button);
    }

    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        return mouseX >= this.x && mouseX <= this.x + 20 && mouseY >= this.y && mouseY <= this.y + 20;
    }

    private boolean focused;

    @Override
    public void setFocused(boolean focused) { this.focused = focused; }

    @Override
    public boolean isFocused() { return this.focused; }

    @Override
    public @NotNull NarrationPriority narrationPriority() { return NarrationPriority.NONE; }

    @Override
    public void updateNarration(@NotNull net.minecraft.client.gui.narration.NarrationElementOutput output) {}
}
