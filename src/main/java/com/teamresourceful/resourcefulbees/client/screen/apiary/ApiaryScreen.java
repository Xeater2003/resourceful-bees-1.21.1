package com.teamresourceful.resourcefulbees.client.screen.apiary;

import com.teamresourceful.resourcefulbees.common.blockentities.ApiaryBlockEntity;
import com.teamresourceful.resourcefulbees.common.blockentities.base.BlockBee;
import com.teamresourceful.resourcefulbees.common.items.BeeJarItem;
import com.teamresourceful.resourcefulbees.common.lib.constants.ModConstants;
import com.teamresourceful.resourcefulbees.common.lib.constants.NBTConstants;
import com.teamresourceful.resourcefulbees.common.lib.constants.translations.ApiaryTranslations;
import com.teamresourceful.resourcefulbees.common.menus.ApiaryMenu;
import com.teamresourceful.resourcefulbees.common.multiblock.apiary.ApiaryLang;
import com.teamresourceful.resourcefulbees.common.multiblock.apiary.ApiaryPackets;
import com.teamresourceful.resourcefulbees.common.networking.NetworkHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/** The finished walk-in apiary, laid out as in 1.16: bee list with locks, jar import/export, tabs. */
public class ApiaryScreen extends AbstractContainerScreen<ApiaryMenu> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(ModConstants.MOD_ID, "textures/gui/apiary/walkin/validated.png");
    private static final int ROWS = 7;
    private static final int LIST_X = 5;
    private static final int LIST_Y = 18;

    private final ApiaryBlockEntity apiary;
    private int beeIndexOffset;
    private float sliderProgress;
    private boolean clickedOnScroll;
    private int selectedBee = -1;
    private Button importButton;
    private Button exportButton;
    private ApiaryTabs tabs;

    public ApiaryScreen(ApiaryMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 250;
        this.imageHeight = 152;
        this.apiary = menu.getEntity();
    }

    @Override
    protected void init() {
        super.init();
        if (this.apiary == null) return;
        this.importButton = addRenderableWidget(Button.builder(Component.translatable(ApiaryLang.IMPORT), b -> send(ApiaryPackets.IMPORT, 0))
                .bounds(this.leftPos + 73, this.topPos + 10, 40, 20).tooltip(Tooltip.create(Component.translatable(ApiaryLang.IMPORT_INFO))).build());
        this.exportButton = addRenderableWidget(Button.builder(Component.translatable(ApiaryLang.EXPORT), b -> send(ApiaryPackets.EXPORT, this.selectedBee))
                .bounds(this.leftPos + 159, this.topPos + 10, 40, 20).tooltip(Tooltip.create(Component.translatable(ApiaryLang.EXPORT_INFO))).build());
        this.tabs = new ApiaryTabs(this.leftPos + 224, this.topPos + 12, this.apiary.getBlockPos(), ApiaryTabs.Tab.MAIN,
                this.apiary.getStoragePos() != null, this.apiary.getBreeders().size(), 0, this::addRenderableWidget);
    }

    private void send(int action, int value) {
        NetworkHandler.NETWORK.sendToServer(new ApiaryPackets.Action(this.apiary.getBlockPos(), action, value));
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        if (this.apiary == null) return;
        int count = this.apiary.beeCount();
        if (this.selectedBee >= count) this.selectedBee = count - 1;
        if (this.selectedBee < 0 && count > 0) this.selectedBee = 0;
        if (!canScroll()) {
            this.beeIndexOffset = 0;
            this.sliderProgress = 0;
        } else if (this.beeIndexOffset > count - ROWS) {
            this.beeIndexOffset = count - ROWS;
        }
        this.exportButton.active = this.selectedBee >= 0;
        this.importButton.active = count < this.apiary.getTier().maxBees();
        super.render(graphics, mouseX, mouseY, partialTicks);
        renderTooltip(graphics, mouseX, mouseY);
        renderBeeTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics graphics, float partialTicks, int mouseX, int mouseY) {
        if (this.apiary == null) return;
        int i = this.leftPos;
        int j = this.topPos;
        graphics.blit(TEXTURE, i, j, 0, 0, this.imageWidth, this.imageHeight);
        int k = (int) (99.0F * this.sliderProgress);
        graphics.blit(TEXTURE, i + 44, j + LIST_Y + k, 54 + (canScroll() ? 0 : 6), 152, 6, 27);
        int left = i + LIST_X;
        int top = j + LIST_Y;
        for (int b = this.beeIndexOffset; b < this.beeIndexOffset + ROWS && b < this.apiary.beeCount(); b++) {
            int y = top + (b - this.beeIndexOffset) * 18;
            int v = 152;
            if (b == this.selectedBee) v += 18;
            else if (inside(mouseX, mouseY, left, y)) v += 36;
            graphics.blit(TEXTURE, left, y, 0, v, 18, 18);
            BlockBee bee = this.apiary.getBees().get(b);
            int lockU = bee.isLocked() ? 36 : 18;
            int lockV = inside(mouseX, mouseY, left + 18, y) ? 170 : 152;
            graphics.blit(TEXTURE, left + 18, y, lockU, lockV, 18, 18);
            CompoundTag entityTag = bee.entityData.copy();
            entityTag.putString(NBTConstants.BeeJar.COLOR, bee.color);
            graphics.renderItem(BeeJarItem.createFilledJar(entityTag, null), left + 1, y + 1);
        }
        this.tabs.renderBackground(graphics);
    }

    private static boolean inside(double mouseX, double mouseY, int x, int y) {
        return mouseX >= x && mouseY >= y && mouseX < x + 18 && mouseY < y + 18;
    }

    @Override
    protected void renderLabels(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, Component.translatable(ApiaryLang.BEES, this.apiary.beeCount(), this.apiary.getTier().maxBees()), 4, 7, 0x404040, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 56, 60, 0x404040, false);
    }

    private void renderBeeTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        int left = this.leftPos + LIST_X;
        int top = this.topPos + LIST_Y;
        for (int b = this.beeIndexOffset; b < this.beeIndexOffset + ROWS && b < this.apiary.beeCount(); b++) {
            int y = top + (b - this.beeIndexOffset) * 18;
            BlockBee bee = this.apiary.getBees().get(b);
            if (inside(mouseX, mouseY, left, y)) {
                List<Component> info = new ArrayList<>();
                info.add(bee.displayName);
                int ticks = bee.getTicksInHive();
                info.add(Component.translatable(ApiaryTranslations.TICKS_HIVE, ticks).withStyle(ChatFormatting.GRAY));
                info.add(Component.translatable(ApiaryTranslations.TICKS_LEFT, Math.max(bee.minOccupationTicks - ticks, 0)).withStyle(ChatFormatting.GRAY));
                if (b == this.selectedBee) info.add(Component.translatable(ApiaryLang.SELECTED).withStyle(ChatFormatting.GREEN));
                graphics.renderComponentTooltip(this.font, info, mouseX, mouseY);
            } else if (inside(mouseX, mouseY, left + 18, y)) {
                graphics.renderTooltip(this.font, Component.translatable(bee.isLocked() ? ApiaryLang.LOCKED : ApiaryLang.UNLOCKED), mouseX, mouseY);
            }
        }
    }

    private boolean canScroll() {
        return this.apiary.beeCount() > ROWS;
    }

    private int hiddenRows() {
        return this.apiary.beeCount() - ROWS;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (canScroll()) {
            this.sliderProgress = Mth.clamp((float) (this.sliderProgress - scrollY / hiddenRows()), 0.0F, 1.0F);
            this.beeIndexOffset = (int) (this.sliderProgress * hiddenRows() + 0.5D);
        }
        return true;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (this.clickedOnScroll && canScroll()) {
            int top = this.topPos + 14;
            int bottom = top + 101;
            this.sliderProgress = Mth.clamp(((float) mouseY - top - 7.5F) / ((bottom - top) - 15.0F), 0.0F, 1.0F);
            this.beeIndexOffset = (int) (this.sliderProgress * hiddenRows() + 0.5D);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        this.clickedOnScroll = false;
        int left = this.leftPos + LIST_X;
        int top = this.topPos + LIST_Y;
        for (int b = this.beeIndexOffset; b < this.beeIndexOffset + ROWS && b < this.apiary.beeCount(); b++) {
            int y = top + (b - this.beeIndexOffset) * 18;
            if (inside(mouseX, mouseY, left, y)) {
                this.selectedBee = b;
                click();
                return true;
            }
            if (inside(mouseX, mouseY, left + 18, y)) {
                this.menu.lockOrUnlockBee(b);
                click();
                return true;
            }
        }
        if (mouseX >= this.leftPos + 44 && mouseX < this.leftPos + 50 && mouseY >= top && mouseY < top + 126) {
            this.clickedOnScroll = true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private static void click() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }
}
