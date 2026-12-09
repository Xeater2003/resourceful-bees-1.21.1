package com.teamresourceful.resourcefulbees.common.multiblock.centrifuge;

import com.teamresourceful.bytecodecs.base.ByteCodec;
import com.teamresourceful.bytecodecs.base.object.ObjectByteCodec;
import com.teamresourceful.resourcefulbees.common.lib.constants.ModConstants;
import com.teamresourceful.resourcefullib.common.bytecodecs.ExtraByteCodecs;
import com.teamresourceful.resourcefullib.common.network.Packet;
import com.teamresourceful.resourcefullib.common.network.base.PacketType;
import com.teamresourceful.resourcefullib.common.network.base.ServerboundPacketType;
import com.teamresourceful.resourcefullib.common.network.defaults.CodecPacketType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

import java.util.function.Consumer;

/** A button in the multiblock centrifuge screen: toggle "needs redstone" (-1), toggle "split inputs" (-2) or empty a tank (value = tank). */
public record CentrifugeActionPacket(BlockPos pos, int value) implements Packet<CentrifugeActionPacket> {

    public static final int TOGGLE_REDSTONE = -1;
    public static final int TOGGLE_SPLIT = -2;
    public static final ServerboundPacketType<CentrifugeActionPacket> PACKET_TYPE = new Type();

    @Override
    public PacketType<CentrifugeActionPacket> type() {
        return PACKET_TYPE;
    }

    private static class Type extends CodecPacketType<CentrifugeActionPacket> implements ServerboundPacketType<CentrifugeActionPacket> {

        Type() {
            super(
                    ResourceLocation.fromNamespaceAndPath(ModConstants.MOD_ID, "multiblock_centrifuge_action"),
                    ObjectByteCodec.create(
                            ExtraByteCodecs.BLOCK_POS.fieldOf(CentrifugeActionPacket::pos),
                            ByteCodec.INT.fieldOf(CentrifugeActionPacket::value),
                            CentrifugeActionPacket::new
                    )
            );
        }

        @Override
        public Consumer<Player> handle(CentrifugeActionPacket message) {
            return player -> {
                if (!(player.containerMenu instanceof MultiblockCentrifugeMenu menu)) return;
                CentrifugeControllerEntity entity = menu.getEntity();
                if (!entity.getBlockPos().equals(message.pos())) return;
                if (message.value() == TOGGLE_REDSTONE) entity.toggleRequiresRedstone();
                else if (message.value() == TOGGLE_SPLIT) entity.toggleSplitInputs();
                else entity.drainTank(message.value());
            };
        }
    }
}
