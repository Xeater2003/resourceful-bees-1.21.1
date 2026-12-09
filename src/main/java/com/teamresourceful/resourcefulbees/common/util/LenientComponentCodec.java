package com.teamresourceful.resourcefulbees.common.util;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.chat.TextColor;

/**
 * Text components for bee lore. Resourceful Lib 2 added custom text colors like "rainbow"; 1.21 rejects unknown colors,
 * which would stop the whole bee from loading. Unknown colors are dropped instead (the text keeps its default color).
 */
public final class LenientComponentCodec {

    private LenientComponentCodec() {
    }

    public static final Codec<Component> CODEC = new Codec<>() {
        @Override
        public <T> DataResult<Pair<Component, T>> decode(DynamicOps<T> ops, T input) {
            JsonElement json = ops.convertTo(JsonOps.INSTANCE, input);
            return ComponentSerialization.CODEC.decode(JsonOps.INSTANCE, stripUnknownColors(json.deepCopy()))
                    .map(pair -> Pair.of(pair.getFirst(), input));
        }

        @Override
        public <T> DataResult<T> encode(Component input, DynamicOps<T> ops, T prefix) {
            return ComponentSerialization.CODEC.encode(input, ops, prefix);
        }
    };

    private static JsonElement stripUnknownColors(JsonElement element) {
        if (element instanceof JsonObject object) {
            if (object.has("color") && object.get("color").isJsonPrimitive()
                    && TextColor.parseColor(object.get("color").getAsString()).result().isEmpty()) {
                object.remove("color");
            }
            object.entrySet().forEach(entry -> stripUnknownColors(entry.getValue()));
        } else if (element instanceof JsonArray array) {
            array.forEach(LenientComponentCodec::stripUnknownColors);
        }
        return element;
    }
}
