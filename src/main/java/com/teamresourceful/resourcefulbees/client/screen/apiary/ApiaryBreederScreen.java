package com.teamresourceful.resourcefulbees.client.screen.apiary;

import com.teamresourceful.resourcefulbees.common.blockentities.ApiaryBlockEntity;
import com.teamresourceful.resourcefulbees.common.lib.constants.ModConstants;
import com.teamresourceful.resourcefulbees.common.multiblock.apiary.ApiaryBreederBlockEntity;
import com.teamresourceful.resourcefulbees.common.multiblock.apiary.ApiaryBreederMenu;
import com.teamresourceful.resourcefulbees.common.multiblock.apiary.ApiaryLang;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/** Apiary Breeder, as in 1.16: upgrades on the left, one row per line with its progress bar, tabs on the right. */
public class ApiaryBreederScreen extends AbstractContainerScreen<ApiaryBreederMenu> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(ModConstants.MOD_ID, "textures/gui/apiary/walkin/apiary_breeder_gui.png");

    private final int lines;
    private ApiaryTabs tabs;

    public ApiaryBreederScreen(ApiaryBreederMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.lines = menu.getLines();
        this.imageWidth = 226;
        this.imageHeight = 110 + this.lines * 20;
    }

    @Override
    protected void init() {
        super.init();
        ApiaryBreederBlockEntity breeder = this.menu.getEntity();
        BlockPos pos = breeder == null ? BlockPos.ZERO : breeder.getBlockPos();
        ApiaryBlockEntity apiary = apiary();
        int count = apiary == null ? 1 : Math.max(1, apiary.getBreeders().size());
        int index = apiary == null ? 0 : Math.max(0, apiary.getBreeders().indexOf(pos));
        this.tabs = new ApiaryTabs(this.leftPos + 201, this.topPos + 12, pos, ApiaryTabs.Tab.BREEDER,
                apiary != null && apiary.getStoragePos() != null, count, index, this::addRenderableWidget);
    }

    private ApiaryBlockEntity apiary() {
        ApiaryBreederBlockEntity breeder = this.menu.getEntity();
        if (breeder == null || breeder.getApiaryPos() == null || this.minecraft == null || this.minecraft.level == null) return null;
        return this.minecraft.level.getBlockEntity(breeder.getApiaryPos()) instanceof ApiaryBlockEntity apiary ? apiary : null;
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        for (int line = 0; line < this.lines; line++) {
            int x = this.leftPos + 54;
            int y = this.topPos + 21 + line * 20;
            if (mouseX >= x && mouseX < x + 118 && mouseY >= y && mouseY < y + 10 && this.hoveredSlot == null) {
                graphics.renderComponentTooltip(this.font, lineTooltip(line), mouseX, mouseY);
            }
        }
    }

    private List<Component> lineTooltip(int line) {
        int status = this.menu.getStatus(line);
        int total = this.menu.getTotalTime(line);
        int progress = this.menu.getProgress(line);
        Component state = switch (status) {
            case ApiaryBreederBlockEntity.STATUS_RUNNING -> Component.translatable(ApiaryLang.BREEDER_PROGRESS,
                    total == 0 ? 0 : progress * 100 / total, Math.max(0, total - progress) / 20).withStyle(ChatFormatting.GREEN);
            case ApiaryBreederBlockEntity.STATUS_NO_STORAGE -> Component.translatable(ApiaryLang.BREEDER_NO_STORAGE).withStyle(ChatFormatting.RED);
            case ApiaryBreederBlockEntity.STATUS_STORAGE_FULL -> Component.translatable(ApiaryLang.BREEDER_WAITING).withStyle(ChatFormatting.GOLD);
            default -> Component.translatable(ApiaryLang.BREEDER_IDLE).withStyle(ChatFormatting.GRAY);
        };
        return List.of(state, Component.translatable(ApiaryLang.BREEDER_LINE_HELP).withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int i = this.leftPos;
        int j = this.topPos;
        graphics.blit(TEXTURE, i, j + 16, 0, 16, 25, 82);
        graphics.blit(TEXTURE, i + 25, j, 25, 0, 176, 15);
        for (int line = 0; line < this.lines; line++) {
            graphics.blit(TEXTURE, i + 25, j + 15 + line * 20, 25, 15, 176, 20);
            int total = this.menu.getTotalTime(line);
            int progress = this.menu.getProgress(line);
            int width = total <= 0 ? 0 : Math.min(118, progress * 118 / total);
            graphics.blit(TEXTURE, i + 54, j + 21 + line * 20, 0, 246, width, 10);
        }
        graphics.blit(TEXTURE, i + 25, j + 15 + 20 * this.lines, 25, 95, 176, 95);
        this.tabs.renderBackground(graphics);
    }

    @Override
    protected void renderLabels(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, 33, 5, 0x404040, false);
        ApiaryBreederBlockEntity breeder = this.menu.getEntity();
        if (breeder != null && breeder.getApiaryPos() == null) {
            graphics.drawString(this.font, Component.translatable(ApiaryLang.NOT_LINKED).withStyle(ChatFormatting.DARK_RED), 33, 18 + this.lines * 20, 0x404040, false);
        } else {
            graphics.drawString(this.font, Component.translatable(ApiaryLang.BREEDER_INFO, this.lines, ApiaryBreederBlockEntity.MAX_LINES), 33, 18 + this.lines * 20, 0x404040, false);
        }
    }
}
