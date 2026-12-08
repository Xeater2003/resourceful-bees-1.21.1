package com.teamresourceful.resourcefulbees.platform.common.resources.conditions;

import com.teamresourceful.resourcefullib.common.exceptions.NotImplementedException;
import com.teamresourceful.resourcefulbees.forge.ConditionRegistryImpl;

public class ConditionRegistry {

    public static void registerCondition(Conditional condition) {
        ConditionRegistryImpl.registerCondition(condition);
    }
}
