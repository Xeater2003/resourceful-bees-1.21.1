package com.teamresourceful.resourcefulbees.client.screen.beepedia.pages.bees;

import com.teamresourceful.resourcefulbees.client.component.selection.BaseListEntry;
import com.teamresourceful.resourcefulbees.common.lib.constants.ModConstants;
import com.teamresourceful.resourcefulbees.common.util.MathUtils;
import com.teamresourceful.resourcefullib.client.CloseablePoseStack;
import com.teamresourceful.resourcefullib.client.scissor.ScissorBoxStack;
import com.teamresourceful.resourcefullib.client.utils.ScreenUtils;
import com.teamresourceful.resourcefullib.common.collections.CycleableList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

public class HoneycombEntry extends BaseListEntry {

    public static final ResourceLocation ROW_TEXTURE = ResourceLocation.fromNamespaceAndPath(ModConstants.MOD_ID, "textures/gui/beepedia/honeycomb.png");
    public static final ResourceLocation SLOT_TEXTURE = ResourceLocation.fromNamespaceAndPath(ModConstants.MOD_ID, "textures/gui/beepedia/list_button.png");


    private final CycleableList<ItemStack> hives;
    private final ItemStack honeycomb;
    private final boolean apiary;
    private final String time;
    // Which slot the mouse was over at the last render: 0 none, 1 hive, 2 honeycomb. Clicks use it, so they need no coordinates.
    private int hoveredSlot = 0;

    /** @param time how long the bee stays in this hive tier, drawn over the arrow (port addition); may be empty */
    public HoneycombEntry(CycleableList<ItemStack> hives, ItemStack honeycomb, boolean apiary, String time) {
        this.hives = hives;
        this.honeycomb = honeycomb;
        this.apiary = apiary;
        this.time = time;
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, @NotNull ScissorBoxStack scissorStack, int id, int left, int top, int width, int height, int mouseX, int mouseY, boolean hovered, float partialTick, boolean selected) {
        boolean slotHovered = false;
        this.hoveredSlot = 0;
        if (hovered) {
            if (MathUtils.inRangeInclusive(mouseX, left, left + 20)) {
                // Port change: show the full item tooltip so nest/apiary tier stats (bees, combs, speed) are visible.
                net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
                ScreenUtils.setTooltip(com.teamresourceful.resourcefulbees.client.util.JeiBridge.withHint(this.hives.getSelected().getTooltipLines(
                        net.minecraft.world.item.Item.TooltipContext.of(mc.level), mc.player, net.minecraft.world.item.TooltipFlag.Default.NORMAL)));
                slotHovered = true;
                this.hoveredSlot = 1;
            } else if (MathUtils.inRangeInclusive(mouseX, left + 75, left + 95)) {
                ScreenUtils.setTooltip(com.teamresourceful.resourcefulbees.client.util.JeiBridge.withHint(java.util.List.of(this.honeycomb.getHoverName())));
                slotHovered = true;
                this.hoveredSlot = 2;
            }
        }


        try (var ignored = new CloseablePoseStack(graphics)) {
            ignored.translate(left, top, 0);

            graphics.blit(ROW_TEXTURE, 24, 1, 0, this.apiary ? 25 : 0, 50, 24, 50, 50);
            graphics.blit(SLOT_TEXTURE, 0, 2, 0, slotHovered ? 20 : 0, 20, 20, 20, 60);
            graphics.renderItem(this.hives.getSelected(), 2, 4);
            graphics.blit(SLOT_TEXTURE, 75, 2, 0, slotHovered ? 20 : 0, 20, 20, 20, 60);
            graphics.renderItem(this.honeycomb, 77, 4);

            if (!this.time.isEmpty()) {
                Font font = Minecraft.getInstance().font;
                try (var timeStack = new CloseablePoseStack(graphics)) {
                    timeStack.translate(49, 2, 0);
                    timeStack.scale(0.75f, 0.75f, 1f);
                    graphics.drawString(font, this.time, -font.width(this.time) / 2, 0, 0xFFFFFF, false);
                }
            }

            if (this.honeycomb.getCount() != 1) {
                // Port fix: was z 1000, which drew the count over tooltips; 200 is vanilla's item-count depth.
                ignored.translate(0, 0, 200);
                String s = String.valueOf(this.honeycomb.getCount());
                Font font = Minecraft.getInstance().font;
                graphics.drawString(font, s, 93 - font.width(s), 21 - font.lineHeight, 0xffffff);
                graphics.drawString(font, s, 93 - font.width(s), 21 - font.lineHeight, 0xffffff, false);
            }
        }
    }

    // Port addition: left click opens JEI recipes (how to make the hive / which bees produce the comb), right click uses.
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return switch (this.hoveredSlot) {
            case 1 -> com.teamresourceful.resourcefulbees.client.util.JeiBridge.showItem(this.hives.getSelected(), button);
            case 2 -> com.teamresourceful.resourcefulbees.client.util.JeiBridge.showItem(this.honeycomb, button);
            default -> false;
        };
    }

    public void cycle() {
        this.hives.next();
    }
}
