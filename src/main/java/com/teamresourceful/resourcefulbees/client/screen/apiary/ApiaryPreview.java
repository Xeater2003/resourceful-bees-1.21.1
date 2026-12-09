package com.teamresourceful.resourcefulbees.client.screen.apiary;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.teamresourceful.resourcefulbees.common.blockentities.ApiaryBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.util.HashSet;
import java.util.Set;

/** Outlines of walk-in apiary rooms the player asked to preview from the setup screen. Client only. */
public final class ApiaryPreview {

    private static final Set<BlockPos> PREVIEWED = new HashSet<>();
    /** Its own buffer, so drawing the preview never flushes the game's block-outline lines early. */
    private static final MultiBufferSource.BufferSource BUFFERS = MultiBufferSource.immediate(new com.mojang.blaze3d.vertex.ByteBufferBuilder(1536));

    private ApiaryPreview() {}

    public static boolean isPreviewed(BlockPos pos) {
        return PREVIEWED.contains(pos);
    }

    public static void toggle(BlockPos pos) {
        if (!PREVIEWED.remove(pos)) PREVIEWED.add(pos.immutable());
    }

    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || PREVIEWED.isEmpty()) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            PREVIEWED.clear();
            return;
        }
        PoseStack pose = event.getPoseStack();
        Vec3 camera = event.getCamera().getPosition();
        VertexConsumer lines = BUFFERS.getBuffer(RenderType.lines());
        pose.pushPose();
        pose.translate(-camera.x, -camera.y, -camera.z);
        PREVIEWED.removeIf(pos -> !(minecraft.level.getBlockEntity(pos) instanceof ApiaryBlockEntity));
        for (BlockPos pos : PREVIEWED) {
            if (!(minecraft.level.getBlockEntity(pos) instanceof ApiaryBlockEntity apiary)) continue;
            BoundingBox box = apiary.getBounds();
            AABB room = new AABB(box.minX(), box.minY(), box.minZ(), box.maxX() + 1, box.maxY() + 1, box.maxZ() + 1);
            boolean valid = apiary.isValid();
            LevelRenderer.renderLineBox(pose, lines, room.inflate(0.01), valid ? 0.2f : 1f, valid ? 1f : 0.8f, 0.2f, 1f);
            // inside of the walls, so the player sees where the room ends
            LevelRenderer.renderLineBox(pose, lines, room.deflate(0.99), 0.4f, 0.7f, 1f, 0.6f);
            BlockPos missing = apiary.getErrorPos();
            if (missing != null) LevelRenderer.renderLineBox(pose, lines, new AABB(missing).inflate(0.02), 1f, 0.15f, 0.15f, 1f);
        }
        pose.popPose();
        BUFFERS.endBatch(RenderType.lines());
    }
}
