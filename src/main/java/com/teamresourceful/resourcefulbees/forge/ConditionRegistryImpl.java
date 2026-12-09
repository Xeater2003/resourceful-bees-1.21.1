package com.teamresourceful.resourcefulbees.forge;

import com.google.gson.JsonObject;
import com.mojang.serialization.MapCodec;
import com.teamresourceful.resourcefulbees.platform.common.resources.conditions.Conditional;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * NeoForge 1.21 recipe conditions are codecs in a registry, instead of serializers registered with CraftingHelper.
 * Each Conditional becomes a condition with no fields, e.g. {"type": "resourcefulbees:dev_recipes"}.
 */
public class ConditionRegistryImpl {

    private static final List<Conditional> CONDITIONS = new ArrayList<>();

    public static void registerCondition(Conditional condition) {
        CONDITIONS.add(condition);
    }

    public static void freeze() {
        // Registration happens in onRegister, when the condition registry is open
    }

    /** Mod bus listener. */
    public static void onRegister(RegisterEvent event) {
        event.register(NeoForgeRegistries.Keys.CONDITION_CODECS, helper -> CONDITIONS.forEach(condition -> {
            ForgeConditional instance = new ForgeConditional(condition);
            helper.register(condition.getId(), MapCodec.unit(instance));
        }));
    }

    private record ForgeConditional(Conditional condition) implements ICondition {

        @Override
        public boolean test(@NotNull IContext context) {
            // The 1.20 conditions only read config values, never the JSON
            return condition.test(new JsonObject());
        }

        @Override
        public @NotNull MapCodec<? extends ICondition> codec() {
            return MapCodec.unit(this);
        }
    }
}
