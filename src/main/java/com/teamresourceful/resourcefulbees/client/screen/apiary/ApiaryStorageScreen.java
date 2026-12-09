package com.teamresourceful.resourcefulbees.client.screen.apiary;

import com.teamresourceful.resourcefulbees.common.blockentities.ApiaryBlockEntity;
import com.teamresourceful.resourcefulbees.common.lib.constants.ModConstants;
import com.teamresourceful.resourcefulbees.common.multiblock.apiary.ApiaryLang;
import com.teamresourceful.resourcefulbees.common.multiblock.apiary.ApiaryStorageBlockEntity;
import com.teamresourceful.resourcefulbees.common.multiblock.apiary.ApiaryStorageMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

/** Apiary Storage, as in 1.16: the upgrade slot on the left, the storage, and the apiary tabs on the right. */
public class ApiaryStorageScreen extends AbstractContainerScreen<ApiaryStorageMenu> {

    private final ResourceLocation texture;
    private final int slots;
    private ApiaryTabs tabs;

    public ApiaryStorageScreen(ApiaryStorageMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.slots = menu.getSlotCount();
        this.texture = ResourceLocation.fromNamespaceAndPath(ModConstants.MOD_ID, "textures/gui/apiary/walkin/apiary_storage_" + Math.min(this.slots, 108) + ".png");
        this.imageWidth = this.slots >= 108 ? 281 : 226;
        this.imageHeight = switch (this.slots) {
            case 27 -> 168;
            case 54 -> 222;
            case 9 -> 132;
            default -> 276;
        };
    }

    @Override
    protected void init() {
        super.init();
        ApiaryStorageBlockEntity storage = this.menu.getEntity();
        BlockPos pos = storage == null ? BlockPos.ZERO : storage.getBlockPos();
        ApiaryBlockEntity apiary = apiary();
        this.tabs = new ApiaryTabs(this.leftPos + this.imageWidth - 24, this.topPos + 12, pos, ApiaryTabs.Tab.STORAGE,
                true, apiary == null ? 0 : apiary.getBreeders().size(), 0, this::addRenderableWidget);
        if (this.menu.getPages() > 1) {
            // right-aligned over the slots: [<] Page 1 / 2 [>]
            int right = this.leftPos + 34 + ApiaryStorageMenu.columns(this.slots) * 18;
            int text = pageTextWidth();
            addRenderableWidget(new PageButton(right - 12, this.topPos + 4, 36, 1));
            addRenderableWidget(new PageButton(right - 12 - 4 - text - 4 - 12, this.topPos + 4, 24, -1));
        }
    }

    /** Width of the widest page label, so the arrows never move or overlap it. */
    private int pageTextWidth() {
        int pages = this.menu.getPages();
        return this.font.width(Component.translatable(ApiaryLang.STORAGE_PAGE, pages, pages));
    }

    private static final ResourceLocation ARROWS = ResourceLocation.fromNamespaceAndPath(ModConstants.MOD_ID, "textures/gui/apiary/walkin/arrow_button.png");

    /** The left/right arrows of the netherite upgrade's two pages. */
    private class PageButton extends net.minecraft.client.gui.components.AbstractButton {

        private final int u;
        private final int delta;

        PageButton(int x, int y, int u, int delta) {
            super(x, y, 12, 12, Component.empty());
            this.u = u;
            this.delta = delta;
        }

        @Override
        public void onPress() {
            ApiaryStorageScreen.this.menu.setPage(ApiaryStorageScreen.this.menu.getPage() + this.delta);
        }

        @Override
        protected void renderWidget(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            graphics.blit(ARROWS, getX(), getY(), this.u, isHoveredOrFocused() ? 12 : 0, 12, 12, 64, 64);
        }

        @Override
        protected void updateWidgetNarration(@NotNull net.minecraft.client.gui.narration.NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }

    private ApiaryBlockEntity apiary() {
        ApiaryStorageBlockEntity storage = this.menu.getEntity();
        if (storage == null || storage.getApiaryPos() == null || this.minecraft == null || this.minecraft.level == null) return null;
        return this.minecraft.level.getBlockEntity(storage.getApiaryPos()) instanceof ApiaryBlockEntity apiary ? apiary : null;
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int i = this.leftPos;
        int j = this.topPos;
        graphics.blit(this.texture, i + 26, j, 0, 0, this.imageWidth, this.imageHeight, 384, 384);
        graphics.blit(this.texture, i + 1, j + 12, 359, 0, 25, 28, 384, 384);
        this.tabs.renderBackground(graphics);
    }

    @Override
    protected void renderLabels(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
        int x = 34;
        graphics.drawString(this.font, this.title, x, 6, 0x404040, false);
        Component count = Component.translatable(ApiaryLang.STORAGE_SLOTS, this.slots);
        int right = 34 + ApiaryStorageMenu.columns(this.slots) * 18;
        if (this.menu.getPages() > 1) {
            Component page = Component.translatable(ApiaryLang.STORAGE_PAGE, this.menu.getPage() + 1, this.menu.getPages());
            int text = pageTextWidth();
            graphics.drawString(this.font, page, right - 16 - text + (text - this.font.width(page)) / 2, 6, 0x404040, false);
        } else {
            graphics.drawString(this.font, count, right - this.font.width(count), 6, 0x404040, false);
        }
        if (this.menu.getEntity() != null && this.menu.getEntity().getApiaryPos() == null) {
            Component warning = Component.translatable(ApiaryLang.NOT_LINKED).withStyle(ChatFormatting.DARK_RED);
            graphics.drawString(this.font, warning, x, 22 + ApiaryStorageMenu.rows(this.slots) * 18, 0x404040, false);
        } else {
            graphics.drawString(this.font, this.playerInventoryTitle, x + (this.slots >= 108 ? 27 : 0), 22 + ApiaryStorageMenu.rows(this.slots) * 18, 0x404040, false);
        }
    }
}
