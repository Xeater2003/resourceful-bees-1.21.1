package com.teamresourceful.resourcefulbees.client.screen.beepedia.pages.bees;

import com.teamresourceful.resourcefulbees.api.data.bee.CustomBeeData;
import com.teamresourceful.resourcefulbees.api.data.bee.mutation.BeeMutationData;
import com.teamresourceful.resourcefulbees.client.screen.base.RenderingScreen;
import com.teamresourceful.resourcefullib.client.components.selection.ListEntry;
import com.teamresourceful.resourcefullib.client.components.selection.SelectionList;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

/**
 * Port addition: the bee's mutations (what it turns into what while carrying pollen). The pre-2022 Beepedia had
 * such a page; the 2022 rewrite dropped it. JEI shows the same data, this keeps it readable without JEI.
 */
public class MutationsPage extends RenderingScreen {

    private final CustomBeeData data;
    private Component header = Component.empty();

    public MutationsPage(CustomBeeData data) {
        super(CommonComponents.EMPTY);
        this.data = data;
    }

    @Override
    protected void init() {
        Level level = Minecraft.getInstance().level;
        BeeMutationData mutationData = this.data.getMutationData();
        int count = mutationData.count();
        this.header = Component.literal("Up to " + count + (count == 1 ? " mutation" : " mutations") + " per pollen trip")
                .withStyle(ChatFormatting.GRAY);

        SelectionList<ListEntry> list = addRenderableWidget(new SelectionList<>(1, 14, 182, 97, 26, ignored -> {}));
        if (level == null) return;
        mutationData.mutations(level).forEach((input, outputs) ->
                outputs.forEach(output -> list.addEntry(new MutationEntry(input, output, outputs.getAdjustedWeight(output.weight())))));
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        Font font = Minecraft.getInstance().font;
        graphics.drawString(font, this.header, 4, 3, 0xFFFFFF, false);
        super.render(graphics, mouseX, mouseY, partialTick);
    }
}
