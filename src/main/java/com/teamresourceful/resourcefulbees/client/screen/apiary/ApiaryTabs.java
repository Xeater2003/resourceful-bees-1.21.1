package com.teamresourceful.resourcefulbees.client.screen.apiary;

import com.teamresourceful.resourcefulbees.common.lib.constants.ModConstants;
import com.teamresourceful.resourcefulbees.common.multiblock.apiary.ApiaryLang;
import com.teamresourceful.resourcefulbees.common.multiblock.apiary.ApiaryPackets;
import com.teamresourceful.resourcefulbees.common.networking.NetworkHandler;
import com.teamresourceful.resourcefulbees.common.registries.minecraft.ModItems;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** The 1.16 tab strip on the right of the apiary, storage and breeder screens. */
public final class ApiaryTabs {

    public static final ResourceLocation TABS = ResourceLocation.fromNamespaceAndPath(ModConstants.MOD_ID, "textures/gui/apiary/walkin/apiary_gui_tabs.png");

    public enum Tab { MAIN, STORAGE, BREEDER }

    private final List<TabButton> buttons = new ArrayList<>();
    private int x;
    private int y;

    /**
     * @param x        left edge of the tab strip background (25 wide, 68 tall)
     * @param current  the tab of the screen that is open, drawn dark
     * @param breeders how many breeders the apiary has; 0 hides the breeder tab
     * @param breeder  which breeder is open, when {@code current} is BREEDER
     */
    public ApiaryTabs(int x, int y, BlockPos screenPos, Tab current, boolean hasStorage, int breeders, int breeder, Consumer<AbstractButton> adder) {
        this.x = x;
        this.y = y;
        add(Tab.MAIN, new ItemStack(ModItems.BEE_JAR.get()), Component.translatable(ApiaryLang.TAB_MAIN), current == Tab.MAIN, true,
                () -> send(screenPos, ApiaryPackets.OPEN_MAIN, 0), adder);
        add(Tab.STORAGE, new ItemStack(Items.HONEYCOMB), Component.translatable(ApiaryLang.TAB_STORAGE), current == Tab.STORAGE, hasStorage,
                () -> send(screenPos, ApiaryPackets.OPEN_STORAGE, 0), adder);
        if (breeders > 0) {
            // on a breeder screen with more than one breeder, the tab goes to the next one
            int next = current == Tab.BREEDER ? (breeder + 1) % breeders : 0;
            boolean dark = current == Tab.BREEDER && breeders == 1;
            Component tooltip = breeders == 1 ? Component.translatable(ApiaryLang.TAB_BREEDER)
                    : Component.translatable(ApiaryLang.TAB_BREEDER_NUMBERED, next + 1, breeders);
            add(Tab.BREEDER, new ItemStack(ModItems.APIARY_BREEDER_ITEM.get()), tooltip, dark, true,
                    () -> send(screenPos, ApiaryPackets.OPEN_BREEDER, next), adder);
        }
    }

    private static void send(BlockPos pos, int action, int value) {
        NetworkHandler.NETWORK.sendToServer(new ApiaryPackets.Action(pos, action, value));
    }

    private void add(Tab tab, ItemStack icon, Component tooltip, boolean current, boolean active, Runnable onPress, Consumer<AbstractButton> adder) {
        TabButton button = new TabButton(this.x + 2, this.y + 5 + this.buttons.size() * 20, icon, current, onPress);
        button.active = active && !current;
        button.setTooltip(Tooltip.create(tooltip));
        this.buttons.add(button);
        adder.accept(button);
    }

    public void renderBackground(GuiGraphics graphics) {
        graphics.blit(TABS, this.x, this.y, 0, 0, 25, 68, 128, 128);
        if (this.buttons.size() > 3) {
            // more tabs than the background holds: repeat its middle
            for (int i = 3; i < this.buttons.size(); i++) graphics.blit(TABS, this.x, this.y + 48 + (i - 2) * 20, 0, 28, 25, 20, 128, 128);
        }
    }

    private static class TabButton extends AbstractButton {

        private final ItemStack icon;
        private final boolean current;
        private final Runnable onPress;

        TabButton(int x, int y, ItemStack icon, boolean current, Runnable onPress) {
            super(x, y, 18, 18, Component.empty());
            this.icon = icon;
            this.current = current;
            this.onPress = onPress;
        }

        @Override
        public void onPress() {
            this.onPress.run();
        }

        @Override
        protected void renderWidget(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            int v = this.current || !this.active ? 36 : isHoveredOrFocused() ? 18 : 0;
            graphics.blit(TABS, getX(), getY(), 110, v, 18, 18, 128, 128);
            graphics.renderItem(this.icon, getX() + 1, getY() + 1);
        }

        @Override
        protected void updateWidgetNarration(@NotNull NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }
}
