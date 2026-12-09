package com.teamresourceful.resourcefulbees.common.blockentities;

import com.teamresourceful.resourcefulbees.common.blocks.CentrifugeBlock;
import com.teamresourceful.resourcefulbees.common.registries.minecraft.ModBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

public class CentrifugeCrankBlockEntity extends BlockEntity implements GeoBlockEntity {

    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);

    // Client-only render state: the crank's angle in degrees. It only ever moves forward, so wrapping
    // from 315° to 360°/0° keeps turning the same way instead of swinging back (the old keyframe blending did).
    private float displayAngle = Float.NaN;
    private long lastFrameNanos = 0;

    public CentrifugeCrankBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public CentrifugeCrankBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntityTypes.CENTRIFUGE_CRANK_ENTITY.get(), pos, state);
    }

    /** Target angle from the centrifuge below: rotation 1..8 maps to 0°..315°. */
    private float targetAngle() {
        if (getLevel() == null) return 0;
        BlockState state = getLevel().getBlockState(getBlockPos().below());
        int value = state.hasProperty(CentrifugeBlock.ROTATION) ? state.getValue(CentrifugeBlock.ROTATION) : 1;
        return (value - 1) * 45f;
    }

    /** Advances the displayed angle toward the target, always forward. Called once per rendered frame. */
    public float updateDisplayAngle() {
        float target = targetAngle();
        long now = System.nanoTime();
        if (Float.isNaN(displayAngle)) {
            displayAngle = target;
            lastFrameNanos = now;
            return displayAngle;
        }
        float seconds = Math.min((now - lastFrameNanos) / 1_000_000_000f, 0.1f);
        lastFrameNanos = now;
        float remaining = ((target - displayAngle) % 360f + 360f) % 360f;
        displayAngle = (displayAngle + remaining * Math.min(1f, seconds * 10f)) % 360f;
        return displayAngle;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar data) {
        // No keyframe animations: the crank bone is rotated directly by CentrifugeCrankModel.
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }
}
