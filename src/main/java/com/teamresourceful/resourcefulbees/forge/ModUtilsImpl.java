package com.teamresourceful.resourcefulbees.forge;

import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.common.NeoForge;
import com.google.gson.JsonObject;
import com.teamresourceful.resourcefulbees.platform.common.events.SpawnBabyEvent;
import com.teamresourceful.resourcefullib.common.utils.GenericMemoryPack;
import com.teamresourceful.resourcefullib.common.utils.neoforge.HiddenGenericMemoryPack;
import it.unimi.dsi.fastutil.booleans.BooleanObjectImmutablePair;
import it.unimi.dsi.fastutil.booleans.BooleanObjectPair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;
import org.jetbrains.annotations.Contract;

public class ModUtilsImpl {

    public static MobCategory createMobCategory(String name, String id, int max, boolean isFriendly, boolean isPersistent, int despawnDistance, MobCategory fallback) {
        try {
            // Declared in META-INF/enumextensions.json (NeoForge 1.21 can't add enum constants at runtime); the values there match the call in ModConstants
            return MobCategory.valueOf("RESOURCEFULBEES_" + name);
        } catch (Throwable e) {
            e.printStackTrace();
            return fallback;
        }
    }

    public static void spawnBabyEvent(SpawnBabyEvent event) {
        SpawnBabyEvent.EVENT.fire(event);
        final BabyEntitySpawnEvent forgeEvent = new BabyEntitySpawnEvent(event.parent1(), event.parent2(), event.getChild());
        NeoForge.EVENT_BUS.post(forgeEvent);
        if (forgeEvent.isCanceled()) {
            event.setCanceled(true);
        }
        event.setChild(forgeEvent.getChild());
    }

    public static BooleanObjectPair<Vec3> enderEntityTeleport(LivingEntity entity, double x, double y, double z) {
        EntityTeleportEvent.EnderEntity event = new EntityTeleportEvent.EnderEntity(entity, x, y, z);
        return new BooleanObjectImmutablePair<>(
                NeoForge.EVENT_BUS.post(event).isCanceled(),
                new Vec3(event.getTargetX(), event.getTargetY(), event.getTargetZ())
        );
    }

    public static boolean isRealPlayer(Player player) {
        return player != null && !(player instanceof FakePlayer);
    }

    public static ResourceKey<? extends Registry<?>> getSpawnDataRegistryKey() {
        return NeoForgeRegistries.Keys.BIOME_MODIFIERS;
    }

    public static void openScreen(Player player, MenuProvider provider, BlockPos pos) {
        player.openMenu(provider, pos);
    }

    public static Level.ExplosionInteraction getExplosionInteraction(Level level, Entity entity) {
        return EventHooks.canEntityGrief(level, entity) ? Level.ExplosionInteraction.MOB : Level.ExplosionInteraction.NONE;
    }

    public static Fluid getFluid(LiquidBlock block) {
        return block.fluid;
    }

    public static GenericMemoryPack createHiddenDataPack(String id, JsonObject meta) {
        return new HiddenGenericMemoryPack(PackType.SERVER_DATA, id, meta) {
            // I don't know why I made HiddenGenericMemoryPack protected.
        };
    }

    @Contract(pure = true)
    public static boolean isProduction() {
        return FMLLoader.isProduction();
    }
}
