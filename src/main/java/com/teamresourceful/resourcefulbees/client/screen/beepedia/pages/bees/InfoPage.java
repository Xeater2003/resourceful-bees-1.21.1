package com.teamresourceful.resourcefulbees.client.screen.beepedia.pages.bees;

import com.teamresourceful.resourcefulbees.api.data.bee.BeeCombatData;
import com.teamresourceful.resourcefulbees.api.data.bee.BeeCoreData;
import com.teamresourceful.resourcefulbees.api.data.bee.CustomBeeData;
import com.teamresourceful.resourcefulbees.api.data.bee.breeding.BeeBreedData;
import com.teamresourceful.resourcefulbees.api.data.bee.breeding.FamilyUnit;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Overview of a bee. Upstream (1.20) shipped a "Join our Discord" placeholder here;
 * the Delivery Reincorporated port fills it from the bee's own data.
 */
public class InfoPage extends Screen {

    private static final int WIDTH = 170;
    private static final int MAX_LINES = 11;

    private final CustomBeeData data;
    private List<FormattedCharSequence> lines;
    // Hovering the "Flower" line lists every flower (the line itself only shows the first one).
    private int flowerFirstLine = -1;
    private int flowerLastLine = -1;
    private List<Component> flowerTooltip = List.of();

    // 1.21: Screen.render draws the world background; nested Beepedia pages must not (they have no minecraft field).
    @Override
    public void renderBackground(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {}

    public InfoPage(CustomBeeData data) {
        super(CommonComponents.EMPTY);
        this.data = data;
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        Font font = Minecraft.getInstance().font;
        if (lines == null) lines = buildLines(font);
        int y = 6;
        for (FormattedCharSequence line : lines) {
            graphics.drawString(font, line, 8, y, 0xFFFFFF, false);
            y += 10;
        }
        if (flowerFirstLine >= 0 && !flowerTooltip.isEmpty() && mouseX >= 8 && mouseX <= 8 + WIDTH
                && mouseY >= 6 + flowerFirstLine * 10 && mouseY < 6 + (flowerLastLine + 1) * 10) {
            com.teamresourceful.resourcefullib.client.utils.ScreenUtils.setTooltip(flowerTooltip);
        }
    }

    private List<FormattedCharSequence> buildLines(Font font) {
        List<Component> entries = new ArrayList<>();
        BeeCoreData core = data.getCoreData();
        BeeCombatData combat = data.getCombatData();
        BeeBreedData breed = data.getBreedData();

        for (Component lore : core.lore()) entries.add(lore.copy().withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY));

        Component flowerEntry = null;
        if (core.hasFlowers()) {
            flowerEntry = entry("Attracted to", names(core.flowers(), Block::getName));
            flowerTooltip = allNames(font, core.flowers(), Block::getName);
        } else if (core.hasEntityFlower()) {
            flowerEntry = entry("Attracted to", names(core.entityFlowers(), type -> type.getDescription()));
            flowerTooltip = allNames(font, core.entityFlowers(), type -> type.getDescription());
        }
        if (flowerEntry != null) entries.add(flowerEntry);
        if (breed.feedItems().size() > 0) {
            entries.add(entry("Feed", names(breed.feedItems(), Item::getDescription).copy().append(" x" + breed.feedAmount())));
        }

        Double health = combat.attributes().get(Attributes.MAX_HEALTH);
        Double attack = combat.attributes().get(Attributes.ATTACK_DAMAGE);
        if (health != null || attack != null) {
            String stats = (health != null ? fmt(health) + " health" : "") + (health != null && attack != null ? ", " : "") + (attack != null ? fmt(attack) + " attack" : "");
            entries.add(entry("Stats", Component.literal(stats)));
        }
        String temper = combat.isPassive() ? "Passive" : "Defensive";
        if (combat.inflictsPoison()) temper += ", poisons";
        if (combat.isInvulnerable()) temper += ", invulnerable";
        entries.add(entry("Temper", Component.literal(temper)));
        entries.add(entry("In hive", Component.literal(fmt(core.maxTimeInHive() / 20.0) + "s")));

        // Spawn rules live in server-side biome modifiers the client never sees, so the text comes from the lang file.
        String spawnKey = "beepedia.resourcefulbees.spawn." + net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(data.entityType()).getPath();
        boolean spawns = net.minecraft.client.resources.language.I18n.exists(spawnKey);
        if (spawns) entries.add(entry("Spawns", Component.translatable(spawnKey)));

        if (breed.hasParents()) {
            for (FamilyUnit family : breed.families()) {
                if (!family.validUnit()) continue;
                MutableComponent parents = family.getParents().getParent1Data().displayName().copy()
                        .append(" + ").append(family.getParents().getParent2Data().displayName());
                if (family.chance() < 1) parents.append(" (" + fmt(family.chance() * 100) + "%)");
                entries.add(entry("Bred from", parents));
            }
        } else if (!spawns) {
            entries.add(entry("Bred from", Component.literal("not breedable").withStyle(ChatFormatting.GRAY)));
        }

        List<FormattedCharSequence> result = new ArrayList<>();
        for (Component c : entries) {
            boolean isFlower = c == flowerEntry;
            for (FormattedCharSequence line : font.split(c, WIDTH)) {
                if (result.size() == MAX_LINES) return result;
                if (isFlower) {
                    if (flowerFirstLine < 0) flowerFirstLine = result.size();
                    flowerLastLine = result.size();
                }
                result.add(line);
            }
        }
        return result;
    }

    private static Component entry(String label, Component value) {
        return Component.literal(label + ": ").withStyle(ChatFormatting.GOLD).append(value.copy().withStyle(ChatFormatting.WHITE));
    }

    private static <T> Component names(HolderSet<T> set, Function<T, Component> namer) {
        List<Holder<T>> list = set.stream().toList();
        if (list.isEmpty()) return Component.literal("-");
        MutableComponent first = namer.apply(list.get(0).value()).copy();
        if (list.size() > 1) first.append(" (+" + (list.size() - 1) + " more, hover)");
        return first;
    }

    /** Every name, several per tooltip line, so a 26-flower list stays compact. Only used when there is more than one. */
    private static <T> List<Component> allNames(Font font, HolderSet<T> set, Function<T, Component> namer) {
        List<Holder<T>> list = set.stream().toList();
        if (list.size() < 2) return List.of();
        List<Component> lines = new ArrayList<>();
        lines.add(Component.literal("Attracted to (" + list.size() + "):").withStyle(ChatFormatting.GOLD));
        MutableComponent current = Component.empty();
        for (int i = 0; i < list.size(); i++) {
            Component name = namer.apply(list.get(i).value());
            String sep = i < list.size() - 1 ? ", " : "";
            if (!current.getString().isEmpty() && font.width(current.getString() + name.getString() + sep) > 220) {
                lines.add(current);
                current = Component.empty();
            }
            current.append(name).append(sep);
        }
        if (!current.getString().isEmpty()) lines.add(current);
        return lines;
    }

    private static String fmt(double v) {
        return v == Math.floor(v) ? String.valueOf((long) v) : String.format("%.1f", v);
    }
}
