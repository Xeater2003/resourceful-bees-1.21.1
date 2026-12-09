package com.teamresourceful.resourcefulbees.common.multiblock.apiary;

import com.teamresourceful.resourcefullib.common.menu.MenuContent;
import com.teamresourceful.resourcefullib.common.menu.MenuContentSerializer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import org.jetbrains.annotations.Nullable;

/** A block position plus a size the client needs to lay out the menu (storage slots, breeder lines). */
public record SizedContent(BlockPos pos, int size) implements MenuContent<SizedContent> {

    public static final MenuContentSerializer<SizedContent> SERIALIZER = new MenuContentSerializer<>() {
        @Override
        public @Nullable SizedContent from(FriendlyByteBuf buffer) {
            return new SizedContent(buffer.readBlockPos(), buffer.readVarInt());
        }

        @Override
        public void to(FriendlyByteBuf buffer, SizedContent content) {
            buffer.writeBlockPos(content.pos());
            buffer.writeVarInt(content.size());
        }
    };

    @Override
    public MenuContentSerializer<SizedContent> serializer() {
        return SERIALIZER;
    }
}
