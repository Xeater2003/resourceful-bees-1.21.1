package com.teamresourceful.resourcefulbees.platform.common.util;

import com.google.gson.JsonObject;
import com.teamresourceful.resourcefulbees.platform.common.events.SpawnBabyEvent;
import com.teamresourceful.resourcefullib.common.exceptions.NotImplementedException;
import com.teamresourceful.resourcefullib.common.utils.GenericMemoryPack;
import com.teamresourceful.resourcefulbees.forge.ModUtilsImpl;
import it.unimi.dsi.fastutil.booleans.BooleanObjectPair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Contract;

public class ModUtils {

    /**
     * Creates a new MobCategory
     * @param name The internal id of the enum ie. MONSTER or CREATURE (This is what it would be named if you named it in the enum itself)
     * @param id The name of the enum ie. monster or creature
     * @param max The max number of entities of this type that can spawn in a chunk
     * @param isFriendly If the entity is friendly to players
     * @param isPersistent If the entity is persistent
     * @param despawnDistance The distance at which the entity will despawn
     */
    public static MobCategory createMobCategory(String name, String id, int max, boolean isFriendly, boolean isPersistent, int despawnDistance, MobCategory fallback) {
        return ModUtilsImpl.createMobCategory(name, id, max, isFriendly, isPersistent, despawnDistance, fallback);
    }

    public static void spawnBabyEvent(SpawnBabyEvent event) {
        ModUtilsImpl.spawnBabyEvent(event);
    }

    public static BooleanObjectPair<Vec3> enderEntityTeleport(LivingEntity entity, double x, double y, double z) {
        return ModUtilsImpl.enderEntityTeleport(entity, x, y, z);
    }

    @SuppressWarnings("Contract")
    @Contract(value = "null -> false", pure = true)
    public static boolean isRealPlayer(Player player) {
        return ModUtilsImpl.isRealPlayer(player);
    }

    public static ResourceKey<? extends Registry<?>> getSpawnDataRegistryKey() {
        return ModUtilsImpl.getSpawnDataRegistryKey();
    }

    public static void openScreen(Player player, MenuProvider provider, BlockPos pos) {
        ModUtilsImpl.openScreen(player, provider, pos);
    }

    public static Level.ExplosionInteraction getExplosionInteraction(Level level, Entity entity) {
        return ModUtilsImpl.getExplosionInteraction(level, entity);
    }

    public static Fluid getFluid(LiquidBlock block) {
        return ModUtilsImpl.getFluid(block);
    }

    public static GenericMemoryPack createHiddenDataPack(String id, JsonObject meta) {
        return ModUtilsImpl.createHiddenDataPack(id, meta);
    }

    @Contract(pure = true)
    public static boolean isProduction() {
        return ModUtilsImpl.isProduction();
    }
}
