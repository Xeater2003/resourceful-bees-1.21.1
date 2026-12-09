package com.teamresourceful.resourcefulbees.client.screen.beepedia.pages.bees;

import com.teamresourceful.resourcefulbees.api.data.bee.mutation.MutationType;
import com.teamresourceful.resourcefulbees.client.component.selection.BaseListEntry;
import com.teamresourceful.resourcefulbees.client.util.JeiBridge;
import com.teamresourceful.resourcefulbees.client.util.displays.EntityDisplay;
import com.teamresourceful.resourcefulbees.client.util.displays.FluidDisplay;
import com.teamresourceful.resourcefulbees.client.util.displays.ItemDisplay;
import com.teamresourceful.resourcefulbees.common.lib.constants.ModConstants;
import com.teamresourceful.resourcefullib.client.scissor.ScissorBoxStack;
import com.teamresourceful.resourcefullib.client.CloseablePoseStack;
import com.teamresourceful.resourcefullib.client.utils.ScreenUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/** One mutation row: input slot, sparkle arrow with the overall chance, output slot. */
public class MutationEntry extends BaseListEntry {

    private static final ResourceLocation ARROW = ResourceLocation.fromNamespaceAndPath(ModConstants.MOD_ID, "textures/gui/beepedia/mutate.png");
    private static final ResourceLocation SLOT = ResourceLocation.fromNamespaceAndPath(ModConstants.MOD_ID, "textures/gui/beepedia/list_button.png");

    private final Slot input;
    private final Slot output;
    private final double pickChance;
    private final double successChance;
    private final String chanceText;
    private int hoveredSlot = 0; // 0 none, 1 input, 2 output, 3 arrow

    public MutationEntry(MutationType input, MutationType output, double pickChance) {
        this.input = Slot.of(input);
        this.output = Slot.of(output);
        this.pickChance = pickChance;
        this.successChance = output.chance();
        this.chanceText = percent(pickChance * successChance);
    }

    /** Whole percentages only; tiny chances show as "<1%" instead of a misleading 0%. */
    private static String percent(double value) {
        if (value <= 0) return "0%";
        long rounded = Math.round(value * 100);
        return rounded < 1 ? "<1%" : rounded + "%";
    }

    @Override
    protected void render(@NotNull GuiGraphics graphics, @NotNull ScissorBoxStack scissor, int id, int left, int top, int width, int height, int mouseX, int mouseY, boolean hovered, float partialTick, boolean selected) {
        this.hoveredSlot = 0;
        if (hovered) {
            int x = mouseX - left;
            if (x >= 0 && x <= 20) {
                this.hoveredSlot = 1;
                ScreenUtils.setTooltip(this.input.tooltip());
            } else if (x >= 75 && x <= 95) {
                this.hoveredSlot = 2;
                ScreenUtils.setTooltip(this.output.tooltip());
            } else if (x > 20 && x < 75) {
                this.hoveredSlot = 3;
                ScreenUtils.setTooltip(List.of(
                        Component.literal("Overall chance: " + this.chanceText),
                        Component.literal("Picked: " + percent(this.pickChance) + " (of the possible results)").withStyle(ChatFormatting.GRAY),
                        Component.literal("Succeeds: " + percent(this.successChance)).withStyle(ChatFormatting.GRAY),
                        Component.literal("Needs a hive and a bee carrying pollen").withStyle(ChatFormatting.DARK_GRAY)));
            }
        }

        try (var pose = new CloseablePoseStack(graphics)) {
            pose.translate(left, top, 0);
            graphics.blit(SLOT, 0, 2, 0, this.hoveredSlot == 1 ? 20 : 0, 20, 20, 20, 60);
            graphics.renderItem(this.input.stack(), 2, 4);
            // the arrow sits at (58, 34) in mutate.png, 48x16
            graphics.blit(ARROW, 24, 8, 58, 34, 48, 16, 169, 84);
            graphics.blit(SLOT, 75, 2, 0, this.hoveredSlot == 2 ? 20 : 0, 20, 20, 20, 60);
            graphics.renderItem(this.output.stack(), 77, 4);

            Font font = Minecraft.getInstance().font;
            try (var text = new CloseablePoseStack(graphics)) {
                text.translate(48, 1, 0);
                text.scale(0.75f, 0.75f, 1f);
                graphics.drawString(font, this.chanceText, -font.width(this.chanceText) / 2, 0, 0xFFFFFF, false);
            }
            graphics.drawString(font, this.output.kind(), 100, 9, 0xAAAAAA, false);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return switch (this.hoveredSlot) {
            case 1 -> JeiBridge.showItem(this.input.stack(), button);
            case 2 -> JeiBridge.showItem(this.output.stack(), button);
            default -> false;
        };
    }

    /** What a mutation input/output looks like in a slot: the item, a bucket for fluids, a spawn egg for mobs. */
    private record Slot(ItemStack stack, Component name, String kind) {

        static Slot of(MutationType type) {
            if (type instanceof EntityDisplay entity) {
                SpawnEggItem egg = SpawnEggItem.byId(entity.displayedEntity());
                ItemStack stack = egg != null ? new ItemStack(egg) : named(entity.displayedEntity().getDescription());
                return new Slot(stack, entity.displayedEntity().getDescription(), "Mob");
            }
            if (type instanceof FluidDisplay fluid) {
                Item bucket = fluid.displayedFluid().getBucket();
                Component name = fluid.displayedFluid().getFluidType().getDescription();
                return new Slot(bucket == Items.AIR ? named(name) : new ItemStack(bucket), name, "Fluid");
            }
            if (type instanceof ItemDisplay item) {
                ItemStack stack = item.displayedItem();
                boolean block = type.getClass().getSimpleName().startsWith("Block");
                return new Slot(stack, stack.getHoverName(), block ? "Block" : "Item");
            }
            return new Slot(named(Component.literal("?")), Component.literal("?"), "");
        }

        private static ItemStack named(Component name) {
            ItemStack stack = new ItemStack(Items.BARRIER);
            stack.set(DataComponents.CUSTOM_NAME, name);
            return stack;
        }

        List<Component> tooltip() {
            List<Component> lines = new ArrayList<>();
            lines.add(this.name);
            lines.add(Component.literal(this.kind).withStyle(ChatFormatting.GRAY));
            return JeiBridge.withHint(lines);
        }
    }
}
