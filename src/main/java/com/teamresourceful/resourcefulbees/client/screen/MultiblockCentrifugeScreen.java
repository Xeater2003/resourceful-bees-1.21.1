package com.teamresourceful.resourcefulbees.client.screen;

import com.teamresourceful.resourcefulbees.client.util.ClientRenderUtils;
import com.teamresourceful.resourcefulbees.common.lib.constants.ModConstants;
import com.teamresourceful.resourcefulbees.common.multiblock.centrifuge.CentrifugeActionPacket;
import com.teamresourceful.resourcefulbees.common.multiblock.centrifuge.CentrifugeLang;
import com.teamresourceful.resourcefulbees.common.multiblock.centrifuge.CentrifugeTier;
import com.teamresourceful.resourcefulbees.common.multiblock.centrifuge.MultiblockCentrifugeMenu;
import com.teamresourceful.resourcefulbees.common.networking.NetworkHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * The 1.16 multiblock centrifuge screen on 1.21: inputs with progress arrows, the output grid (or the tanks),
 * the energy bar on the left and two tabs on the right, for redstone control and the fluid view.
 */
public class MultiblockCentrifugeScreen extends AbstractContainerScreen<MultiblockCentrifugeMenu> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(ModConstants.MOD_ID, "textures/gui/centrifuges/centrifuge_gui.png");
    private static final int L_BORDER = 7;
    private static final int FILL = 4;
    private static final int R_BORDER = 7;
    private static final int TAB_WIDTH = 25;
    private static final int HEIGHT = 186;
    private static final int ENERGY_X = 9;
    private static final int ENERGY_Y = 37;
    private static final int TANK_Y = 43;

    private final CentrifugeTier tier;
    private final int screenWidth;

    public MultiblockCentrifugeScreen(MultiblockCentrifugeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.tier = menu.getTier();
        this.screenWidth = MultiblockCentrifugeMenu.screenWidth(this.tier);
        this.imageWidth = this.screenWidth + TAB_WIDTH;
        this.imageHeight = HEIGHT;
    }

    /** As in 1.16 there are no labels: the layout has no room for them. */
    @Override
    protected void renderLabels(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {}

    // region drawing

    @Override
    protected void renderBg(@NotNull GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int left = this.leftPos;
        int top = this.topPos;
        drawBackground(graphics, left, top);
        drawTabs(graphics, left, top, mouseX, mouseY);
        drawInputs(graphics, left, top);
        if (this.menu.showFluids) drawTanks(graphics, left, top);
        else drawOutputSlots(graphics, left, top);
        drawEnergy(graphics, left, top);
        drawInventorySlots(graphics, left, top);
    }

    private void drawBackground(GuiGraphics graphics, int left, int top) {
        int repeats = (this.screenWidth - L_BORDER - R_BORDER) / FILL;
        graphics.blit(TEXTURE, left, top, 0, 0, L_BORDER, HEIGHT);
        for (int i = 0; i < repeats; i++) {
            graphics.blit(TEXTURE, left + L_BORDER + i * FILL, top, L_BORDER, 0, FILL, HEIGHT);
        }
        int right = left + L_BORDER + repeats * FILL;
        graphics.blit(TEXTURE, right, top, L_BORDER + FILL, 0, R_BORDER, HEIGHT);
        graphics.blit(TEXTURE, right + R_BORDER, top + 5, 0, 188, TAB_WIDTH, 68);
    }

    private int tabX() {
        return this.leftPos + this.screenWidth + 1;
    }

    private int tabY(int index) {
        return this.topPos + 10 + index * 20;
    }

    private void drawTabs(GuiGraphics graphics, int left, int top, int mouseX, int mouseY) {
        boolean redstone = this.menu.requiresRedstone();
        boolean fluids = this.menu.showFluids;
        graphics.blit(TEXTURE, tabX(), tabY(0), 25 + (redstone ? 18 : 0), 220, 18, 18);
        graphics.renderItem(new ItemStack(redstone ? Items.REDSTONE_TORCH : Items.REDSTONE), tabX() + 1, tabY(0) + 1);
        graphics.blit(TEXTURE, tabX(), tabY(1), 25 + (fluids ? 18 : 0), 220, 18, 18);
        graphics.renderItem(new ItemStack(fluids ? Items.HONEYCOMB : Items.WATER_BUCKET), tabX() + 1, tabY(1) + 1);
        boolean split = this.menu.splitInputs();
        // raised (light) while splitting is on, so the tab reads as "on"
        graphics.blit(TEXTURE, tabX(), tabY(2), 25 + (split ? 0 : 18), 220, 18, 18);
        graphics.renderItem(new ItemStack(Items.HOPPER), tabX() + 1, tabY(2) + 1);
    }

    private void drawInputs(GuiGraphics graphics, int left, int top) {
        for (int i = 0; i < this.tier.inputs(); i++) {
            int x = left + MultiblockCentrifugeMenu.INPUT_X - 1 + i * 36;
            int y = top + MultiblockCentrifugeMenu.TOP - 1;
            graphics.blit(TEXTURE, x, y, 62, 18, 18, 18);
            graphics.blit(TEXTURE, x, y + 18, 80, 0, 18, 18);
            int total = this.menu.getTotalTime(i);
            int progress = total <= 0 ? 0 : Math.min(16, 16 * this.menu.getProgress(i) / total);
            if (this.menu.isWaitingForSpace(i)) progress = 16;
            if (progress > 0) graphics.blit(TEXTURE, x, y + 18, 80, 18, 18, progress);
        }
    }

    private void drawOutputSlots(GuiGraphics graphics, int left, int top) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < this.tier.inputs() * 2; col++) {
                graphics.blit(TEXTURE, left + MultiblockCentrifugeMenu.OUTPUT_X - 1 + col * 18, top + MultiblockCentrifugeMenu.OUTPUT_Y - 1 + row * 18, 62, 18, 18, 18);
            }
        }
    }

    private int tankX(int tank) {
        return this.leftPos + MultiblockCentrifugeMenu.INPUT_X - 1 + tank * 36;
    }

    private void drawTanks(GuiGraphics graphics, int left, int top) {
        var entity = this.menu.getEntity();
        for (int i = 0; i < this.tier.tanks(); i++) {
            int x = tankX(i);
            int y = top + TANK_Y;
            graphics.blit(TEXTURE, x, y, 44, 0, 18, 54);
            FluidStack fluid = entity.getTank(i).getFluid();
            if (fluid.isEmpty()) continue;
            int height = Math.max(1, Math.round(52f * fluid.getAmount() / this.tier.tankCapacity()));
            IClientFluidTypeExtensions ext = IClientFluidTypeExtensions.of(fluid.getFluid());
            TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(ext.getStillTexture(fluid));
            ClientRenderUtils.drawFluid(graphics, height, 16, sprite, ext.getTintColor(fluid), x + 1, y + 1 + (52 - height));
        }
    }

    private void drawEnergy(GuiGraphics graphics, int left, int top) {
        graphics.blit(TEXTURE, left + ENERGY_X, top + ENERGY_Y, L_BORDER + FILL + R_BORDER, 0, 14, 60);
        int max = this.tier.energyCapacity();
        int scaled = max <= 0 ? 0 : (int) (58L * this.menu.getEnergy() / max);
        if (scaled > 0) graphics.blit(TEXTURE, left + ENERGY_X + 1, top + ENERGY_Y + 1 + (58 - scaled), 32, 58 - scaled, 12, scaled);
    }

    private void drawInventorySlots(GuiGraphics graphics, int left, int top) {
        int x = left + this.screenWidth / 2 - 82;
        int y = top + MultiblockCentrifugeMenu.INV_Y - 1;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) graphics.blit(TEXTURE, x + col * 18, y + row * 18, 62, 18, 18, 18);
        }
        for (int col = 0; col < 9; col++) graphics.blit(TEXTURE, x + col * 18, y + 58, 62, 18, 18, 18);
    }

    // endregion

    // region tooltips

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        List<Component> tooltip = hoverTooltip(mouseX, mouseY);
        if (!tooltip.isEmpty()) graphics.renderComponentTooltip(this.font, tooltip, mouseX, mouseY);
        else renderTooltip(graphics, mouseX, mouseY);
    }

    private List<Component> hoverTooltip(int mouseX, int mouseY) {
        List<Component> lines = new ArrayList<>();
        if (in(mouseX, mouseY, this.leftPos + ENERGY_X, this.topPos + ENERGY_Y, 14, 60)) {
            lines.add(Component.translatable(CentrifugeLang.ENERGY, this.menu.getEnergy(), this.tier.energyCapacity()));
        } else if (in(mouseX, mouseY, tabX(), tabY(0), 18, 18)) {
            lines.add(Component.translatable(this.menu.requiresRedstone() ? CentrifugeLang.REDSTONE_ON : CentrifugeLang.REDSTONE_OFF));
        } else if (in(mouseX, mouseY, tabX(), tabY(1), 18, 18)) {
            lines.add(Component.translatable(this.menu.showFluids ? CentrifugeLang.SHOW_ITEMS : CentrifugeLang.SHOW_FLUIDS));
        } else if (in(mouseX, mouseY, tabX(), tabY(2), 18, 18)) {
            boolean split = this.menu.splitInputs();
            lines.add(Component.translatable(split ? CentrifugeLang.SPLIT_ON : CentrifugeLang.SPLIT_OFF).withStyle(split ? ChatFormatting.GREEN : ChatFormatting.RED));
            lines.add(Component.translatable(split ? CentrifugeLang.SPLIT_ON_INFO : CentrifugeLang.SPLIT_OFF_INFO).withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable(CentrifugeLang.CLICK_TO_SWITCH).withStyle(ChatFormatting.DARK_GRAY));
        } else {
            for (int i = 0; i < this.tier.inputs(); i++) {
                int x = this.leftPos + MultiblockCentrifugeMenu.INPUT_X - 1 + i * 36;
                if (in(mouseX, mouseY, x, this.topPos + MultiblockCentrifugeMenu.TOP + 17, 18, 18)) {
                    progressTooltip(lines, i);
                } else if (this.menu.showFluids && in(mouseX, mouseY, tankX(i), this.topPos + TANK_Y, 18, 54)) {
                    tankTooltip(lines, i);
                }
            }
        }
        return lines;
    }

    private void progressTooltip(List<Component> lines, int input) {
        if (this.menu.isWaitingForSpace(input)) {
            lines.add(Component.translatable(CentrifugeLang.WAITING_FOR_SPACE).withStyle(ChatFormatting.RED));
            return;
        }
        int total = this.menu.getTotalTime(input);
        if (total <= 0) return;
        int percent = 100 * this.menu.getProgress(input) / total;
        lines.add(Component.translatable(CentrifugeLang.PROGRESS, percent, (total - this.menu.getProgress(input) + 19) / 20));
        if (this.menu.getEnergy() <= 0) lines.add(Component.translatable(CentrifugeLang.NO_ENERGY).withStyle(ChatFormatting.RED));
    }

    private void tankTooltip(List<Component> lines, int tank) {
        FluidStack fluid = this.menu.getEntity().getTank(tank).getFluid();
        if (fluid.isEmpty()) {
            lines.add(Component.translatable(CentrifugeLang.TANK_EMPTY));
            return;
        }
        lines.add(fluid.getHoverName());
        lines.add(Component.translatable(CentrifugeLang.TANK, fluid.getAmount(), this.tier.tankCapacity()).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable(CentrifugeLang.TANK_DRAIN).withStyle(ChatFormatting.DARK_GRAY));
    }

    // endregion

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        var pos = this.menu.getEntity().getBlockPos();
        if (in(mouseX, mouseY, tabX(), tabY(0), 18, 18)) {
            NetworkHandler.NETWORK.sendToServer(new CentrifugeActionPacket(pos, CentrifugeActionPacket.TOGGLE_REDSTONE));
            playClick();
            return true;
        }
        if (in(mouseX, mouseY, tabX(), tabY(1), 18, 18)) {
            this.menu.showFluids = !this.menu.showFluids;
            playClick();
            return true;
        }
        if (in(mouseX, mouseY, tabX(), tabY(2), 18, 18)) {
            NetworkHandler.NETWORK.sendToServer(new CentrifugeActionPacket(pos, CentrifugeActionPacket.TOGGLE_SPLIT));
            playClick();
            return true;
        }
        if (this.menu.showFluids && isControlDown()) {
            for (int i = 0; i < this.tier.tanks(); i++) {
                if (in(mouseX, mouseY, tankX(i), this.topPos + TANK_Y, 18, 54)) {
                    NetworkHandler.NETWORK.sendToServer(new CentrifugeActionPacket(pos, i));
                    playClick();
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int left, int top, int button) {
        return super.hasClickedOutside(mouseX, mouseY, left, top, button) && !in(mouseX, mouseY, tabX(), tabY(0), 18, 58);
    }

    /** Screen.hasControlDown() reads Cmd on macOS; the tooltip says Ctrl, so accept either. */
    private static boolean isControlDown() {
        long window = Minecraft.getInstance().getWindow().getWindow();
        return Screen.hasControlDown()
                || com.mojang.blaze3d.platform.InputConstants.isKeyDown(window, org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT_CONTROL)
                || com.mojang.blaze3d.platform.InputConstants.isKeyDown(window, org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT_CONTROL);
    }

    private static void playClick() {
        Minecraft.getInstance().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    private static boolean in(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }
}
