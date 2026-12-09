package com.teamresourceful.resourcefulbees.common.setup.data.beedata.mutation.types;

import net.minecraft.world.item.component.CustomData;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.teamresourceful.resourcefulbees.api.data.bee.mutation.MutationType;
import com.teamresourceful.resourcefulbees.client.util.displays.EntityDisplay;
import com.teamresourceful.resourcefulbees.common.lib.constants.NBTConstants;
import com.teamresourceful.resourcefulbees.common.util.GenericSerializer;
import com.teamresourceful.resourcefullib.common.codecs.CodecExtras;
import com.teamresourceful.resourcefullib.common.codecs.predicates.RestrictedEntityPredicate;
import com.teamresourceful.resourcefullib.common.nbt.TagUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

public record EntityMutation(RestrictedEntityPredicate predicate, double chance, double weight) implements MutationType, EntityDisplay {

    public static final GenericSerializer<MutationType> SERIALIZER = new Serializer();

    @Nullable
    @Override
    public BlockPos check(ServerLevel level, BlockPos pos) {
        AABB box = new AABB(pos).expandTowards(0, -2, 0);
        List<Entity> entityList = level.getEntities((Entity) null, box, entity -> predicate().matches(level, entity));
        if (entityList.isEmpty()) return null;
        BlockPos entityPos = entityList.get(0).blockPosition();
        entityList.get(0).discard();
        return entityPos;
    }

    @Override
    public boolean activate(ServerLevel level, BlockPos pos) {
        // 1.20 passed {EntityTag: nbt}; 1.21 takes the entity data as a consumer
        Entity entity = spawnWithTag(predicate().entityType(), level, predicate().getTag().orElse(null), pos);
        if (entity != null) {
            level.levelEvent(2005, pos.below(1), 0);
        }
        return true;
    }

    @Override
    public Optional<CompoundTag> tag() {
        return predicate().getTag();
    }

    @Override
    public GenericSerializer<MutationType> serializer() {
        return SERIALIZER;
    }

    @Override
    public EntityType<?> displayedEntity() {
        return predicate().entityType();
    }

    private static class Serializer implements GenericSerializer<MutationType> {

        public static final Codec<EntityMutation> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                RestrictedEntityPredicate.CODEC.fieldOf("entity").forGetter(EntityMutation::predicate),
                CodecExtras.DOUBLE_UNIT_INTERVAL.lenientOptionalFieldOf("chance", 1D).forGetter(EntityMutation::chance),
                CodecExtras.NON_NEGATIVE_DOUBLE.lenientOptionalFieldOf("weight", 10D).forGetter(EntityMutation::weight)
        ).apply(instance, EntityMutation::new));

        @Override
        public Codec<EntityMutation> codec() {
            return CODEC;
        }

        @Override
        public String id() {
            return "entity";
        }
    }

    private static <T extends Entity> T spawnWithTag(EntityType<T> type, ServerLevel level, @org.jetbrains.annotations.Nullable CompoundTag nbt, BlockPos pos) {
        return type.spawn(level, spawned -> {
            if (nbt != null) EntityType.updateCustomEntityTag(level, null, spawned, CustomData.of(nbt));
        }, pos, MobSpawnType.CONVERSION, false, false);
    }
}
