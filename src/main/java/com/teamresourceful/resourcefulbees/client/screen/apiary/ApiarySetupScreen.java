package com.teamresourceful.resourcefulbees.client.screen.apiary;

import com.teamresourceful.resourcefulbees.common.blockentities.ApiaryBlockEntity;
import com.teamresourceful.resourcefulbees.common.lib.constants.ModConstants;
import com.teamresourceful.resourcefulbees.common.multiblock.apiary.ApiaryLang;
import com.teamresourceful.resourcefulbees.common.multiblock.apiary.ApiaryPackets;
import com.teamresourceful.resourcefulbees.common.multiblock.apiary.ApiarySetupMenu;
import com.teamresourceful.resourcefulbees.common.multiblock.apiary.ApiaryStructure;
import com.teamresourceful.resourcefulbees.common.networking.NetworkHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;

/**
 * The unfinished walk-in apiary, as in 1.16 (offset arrows, preview, validate, creative build) with room size
 * controls below and the reason the room is not finished yet.
 */
public class ApiarySetupScreen extends AbstractContainerScreen<ApiarySetupMenu> {

    private static final ResourceLocation PANEL = ResourceLocation.fromNamespaceAndPath(ModConstants.MOD_ID, "textures/gui/apiary/walkin/unvalidated.png");
    private static final ResourceLocation ARROWS = ResourceLocation.fromNamespaceAndPath(ModConstants.MOD_ID, "textures/gui/apiary/walkin/arrow_button.png");
    private static final int UP = 0, DOWN = 12, LEFT = 24, RIGHT = 36;

    private final ApiaryBlockEntity apiary;

    public ApiarySetupScreen(ApiarySetupMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.apiary = menu.getEntity();
        this.imageWidth = 176;
        this.imageHeight = 142;
    }

    private ApiaryStructure structure() {
        return this.apiary.getStructure();
    }

    @Override
    protected void init() {
        super.init();
        if (this.apiary == null) return;
        int i = this.leftPos;
        int j = this.topPos;
        addRenderableWidget(new ArrowButton(i + 22, j + 12, UP, () -> moveVertical(-1), () -> structure().verticalOffset() > -1));
        addRenderableWidget(new ArrowButton(i + 22, j + 38, DOWN, () -> moveVertical(1), () -> structure().verticalOffset() < structure().height() - 4));
        addRenderableWidget(new ArrowButton(i + 9, j + 25, LEFT, () -> moveSideways(-1), () -> canMoveSideways(-1)));
        addRenderableWidget(new ArrowButton(i + 35, j + 25, RIGHT, () -> moveSideways(1), () -> canMoveSideways(1)));
        addRenderableWidget(new PreviewButton(i + 22, j + 25));

        addRenderableWidget(Button.builder(Component.translatable(ApiaryLang.VALIDATE), b -> send(ApiaryPackets.VALIDATE))
                .bounds(i + 116, j + 10, 50, 20).build());
        if (this.minecraft != null && this.minecraft.player != null && this.minecraft.player.isCreative()) {
            addRenderableWidget(Button.builder(Component.translatable(ApiaryLang.BUILD), b -> send(ApiaryPackets.BUILD))
                    .bounds(i + 116, j + 35, 50, 20).tooltip(Tooltip.create(Component.translatable(ApiaryLang.BUILD_INFO))).build());
        }

        // room size: one column each for width, height and depth, with the left/right arrows as minus/plus
        addSize(0, () -> structure().width(), ApiaryStructure.MIN_WIDTH, ApiaryStructure.MAX_WIDTH, d -> structure().withWidth(structure().width() + d));
        addSize(1, () -> structure().height(), ApiaryStructure.MIN_HEIGHT, ApiaryStructure.MAX_HEIGHT, d -> structure().withHeight(structure().height() + d));
        addSize(2, () -> structure().depth(), ApiaryStructure.MIN_WIDTH, ApiaryStructure.MAX_WIDTH, d -> structure().withDepth(structure().depth() + d));
    }

    private void addSize(int column, IntSupplier value, int min, int max, java.util.function.IntFunction<ApiaryStructure> change) {
        int x = this.leftPos + 8 + column * 56;
        int y = this.topPos + 88;
        addRenderableWidget(new ArrowButton(x, y, LEFT, () -> update(change.apply(-1)), () -> value.getAsInt() > min));
        addRenderableWidget(new ArrowButton(x + 36, y, RIGHT, () -> update(change.apply(1)), () -> value.getAsInt() < max));
    }

    private void moveVertical(int delta) {
        update(structure().withOffsets(structure().horizontalOffset(), structure().verticalOffset() + delta));
    }

    /** Left and right as the player sees them: from inside the room, looking at the apiary, or from outside. */
    private int sidewaysSign() {
        if (this.minecraft == null || this.minecraft.player == null) return 1;
        Direction look = this.minecraft.player.getDirection();
        return look == this.apiary.getFacing() ? -1 : 1;
    }

    private boolean canMoveSideways(int delta) {
        ApiaryStructure moved = structure().withOffsets(structure().horizontalOffset() + delta * sidewaysSign(), structure().verticalOffset());
        return moved.horizontalOffset() != structure().horizontalOffset();
    }

    private void moveSideways(int delta) {
        update(structure().withOffsets(structure().horizontalOffset() + delta * sidewaysSign(), structure().verticalOffset()));
    }

    private void update(ApiaryStructure structure) {
        this.apiary.setStructure(structure);
        NetworkHandler.NETWORK.sendToServer(new ApiaryPackets.Structure(this.apiary.getBlockPos(), structure.width(), structure.height(),
                structure.depth(), structure.horizontalOffset(), structure.verticalOffset()));
    }

    private void send(int action) {
        NetworkHandler.NETWORK.sendToServer(new ApiaryPackets.Action(this.apiary.getBlockPos(), action, 0));
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (this.apiary == null) return;
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int i = this.leftPos;
        int j = this.topPos;
        // the 1.16 panel is plain, so stretch it: top, repeated middle, bottom
        graphics.blit(PANEL, i, j, 0, 0, this.imageWidth, 40);
        for (int y = 40; y < this.imageHeight - 25; y += 20) {
            graphics.blit(PANEL, i, j + y, 0, 10, this.imageWidth, Math.min(20, this.imageHeight - 25 - y));
        }
        graphics.blit(PANEL, i, j + this.imageHeight - 25, 0, 40, this.imageWidth, 25);
        graphics.fill(i + 6, j + 62, i + this.imageWidth - 6, j + 63, 0xFF8B8B8B);
        graphics.fill(i + 6, j + 63, i + this.imageWidth - 6, j + 64, 0xFFFFFFFF);
    }

    @Override
    protected void renderLabels(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
        ApiaryStructure s = structure();
        graphics.drawString(this.font, Component.translatable(ApiaryLang.OFFSET), 65, 13, 0x404040, false);
        graphics.drawString(this.font, Component.translatable(ApiaryLang.VERTICAL), 75, 26, 0x404040, false);
        graphics.drawString(this.font, Component.translatable(ApiaryLang.HORIZONTAL), 75, 39, 0x404040, false);
        rightAligned(graphics, String.valueOf(-s.verticalOffset()), 70, 26);
        rightAligned(graphics, String.valueOf(s.horizontalOffset() * sidewaysSign()), 70, 39);

        graphics.drawString(this.font, Component.translatable(ApiaryLang.SIZE), 8, 68, 0x404040, false);
        Component summary = Component.translatable(ApiaryLang.ROOM_SIZE, s.width(), s.height(), s.depth());
        graphics.drawString(this.font, summary, this.imageWidth - 8 - this.font.width(summary), 68, 0x404040, false);
        String[] keys = {ApiaryLang.WIDTH, ApiaryLang.HEIGHT, ApiaryLang.DEPTH};
        int[] values = {s.width(), s.height(), s.depth()};
        for (int c = 0; c < 3; c++) {
            int x = 8 + c * 56;
            Component label = Component.translatable(keys[c]);
            graphics.drawString(this.font, label, x + 24 - this.font.width(label) / 2, 78, 0x404040, false);
            String value = String.valueOf(values[c]);
            graphics.drawString(this.font, value, x + 24 - this.font.width(value) / 2, 90, 0x202020, false);
        }

        Component status = this.apiary.isValid() ? Component.translatable(ApiaryLang.STATUS_VALID).withStyle(ChatFormatting.DARK_GREEN)
                : this.apiary.getLastError() != null ? this.apiary.getLastError().copy().withStyle(ChatFormatting.DARK_RED)
                : Component.translatable(ApiaryLang.NOT_VALID).withStyle(ChatFormatting.DARK_GRAY);
        List<FormattedCharSequence> lines = this.font.split(status, this.imageWidth - 16);
        for (int l = 0; l < Math.min(2, lines.size()); l++) {
            graphics.drawString(this.font, lines.get(l), 8, 108 + l * 10, 0x404040, false);
        }
    }

    private void rightAligned(GuiGraphics graphics, String text, int x, int y) {
        graphics.drawString(this.font, text, x - this.font.width(text), y, 0x404040, false);
    }

    private static class ArrowButton extends AbstractButton {

        private final int u;
        private final Runnable action;
        private final BooleanSupplier enabled;

        ArrowButton(int x, int y, int u, Runnable action, BooleanSupplier enabled) {
            super(x, y, 12, 12, Component.empty());
            this.u = u;
            this.action = action;
            this.enabled = enabled;
        }

        @Override
        public void onPress() {
            this.action.run();
        }

        @Override
        protected void renderWidget(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            this.active = this.enabled.getAsBoolean();
            int u = this.active ? this.u : 48;
            int v = this.active && isHoveredOrFocused() ? 12 : 0;
            graphics.blit(ARROWS, getX(), getY(), u, v, 12, 12, 64, 64);
        }

        @Override
        protected void updateWidgetNarration(@NotNull NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }

    private class PreviewButton extends AbstractButton {

        PreviewButton(int x, int y) {
            super(x, y, 12, 12, Component.empty());
            updateTooltip();
        }

        private void updateTooltip() {
            boolean on = ApiaryPreview.isPreviewed(apiary.getBlockPos());
            setTooltip(Tooltip.create(Component.translatable(on ? ApiaryLang.PREVIEW_ON : ApiaryLang.PREVIEW_OFF)));
        }

        @Override
        public void onPress() {
            ApiaryPreview.toggle(apiary.getBlockPos());
            updateTooltip();
        }

        @Override
        protected void renderWidget(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            boolean on = ApiaryPreview.isPreviewed(apiary.getBlockPos());
            graphics.blit(ARROWS, getX(), getY(), on ? 0 : 12, isHoveredOrFocused() ? 36 : 24, 12, 12, 64, 64);
        }

        @Override
        protected void updateWidgetNarration(@NotNull NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }
}
