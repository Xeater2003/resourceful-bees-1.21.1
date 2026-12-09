package com.teamresourceful.resourcefulbees.client;

import com.teamresourceful.resourcefulbees.common.blockentities.base.SyncableGUI;
import com.teamresourceful.resourcefulbees.common.resources.storage.beepedia.BeepediaData;
import com.teamresourceful.resourcefulbees.common.resources.storage.beepedia.BeepediaSavedData;
import com.teamresourceful.resourcefulbees.common.util.BeepediaUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;

/**
 * Client-side work of the server-to-client packets. Kept out of the packet classes so a dedicated server
 * never loads client classes (it crashes with "invalid dist DEDICATED_SERVER" otherwise).
 */
public final class ClientPacketHandlers {

    private ClientPacketHandlers() {
    }

    public static void syncBeepedia(CompoundTag tag) {
        if (Minecraft.getInstance().player == null) return;
        BeepediaData data = BeepediaSavedData.getBeepediaData(Minecraft.getInstance().player);
        data.load(tag);
        BeepediaUtils.onClientUpdated(data);
    }

    public static void syncGui(BlockPos pos, CompoundTag tag) {
        if (Minecraft.getInstance().level != null && Minecraft.getInstance().level.getBlockEntity(pos) instanceof SyncableGUI syncedBlockEntity) {
            syncedBlockEntity.readSyncData(tag);
        }
    }
}
