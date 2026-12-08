package com.teamresourceful.resourcefulbees.common.networking.packets.client;

import com.teamresourceful.bytecodecs.base.object.ObjectByteCodec;
import com.teamresourceful.resourcefulbees.common.blockentities.base.SelectableFluidContainerHandler;
import com.teamresourceful.resourcefulbees.common.lib.constants.ModConstants;
import com.teamresourceful.resourcefulbees.common.transfer.fluid.FluidHolder;
import com.teamresourceful.resourcefulbees.common.util.bytecodecs.ByteCodecExtras;
import com.teamresourceful.resourcefullib.common.bytecodecs.ExtraByteCodecs;
import com.teamresourceful.resourcefullib.common.network.Packet;
import com.teamresourceful.resourcefullib.common.network.base.PacketType;
import com.teamresourceful.resourcefullib.common.network.base.ServerboundPacketType;
import com.teamresourceful.resourcefullib.common.network.defaults.CodecPacketType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

import java.util.function.Consumer;

public record SelectFluidPacket(BlockPos pos, FluidHolder holder) implements Packet<SelectFluidPacket> {

    public static final ServerboundPacketType<SelectFluidPacket> PACKET_TYPE = new Type();

    @Override
    public PacketType<SelectFluidPacket> type() {
        return PACKET_TYPE;
    }

    private static class Type extends CodecPacketType<SelectFluidPacket> implements ServerboundPacketType<SelectFluidPacket> {

        public Type() {
            super(
                    ResourceLocation.fromNamespaceAndPath(ModConstants.MOD_ID, "select_fluid"),
                    ObjectByteCodec.create(
                            ExtraByteCodecs.BLOCK_POS.fieldOf(SelectFluidPacket::pos),
                            ByteCodecExtras.FLUID_HOLDER.fieldOf(SelectFluidPacket::holder),
                            SelectFluidPacket::new
                    )
            );
        }

        @Override
        public Consumer<Player> handle(SelectFluidPacket message) {
            return player -> {
                if (player.level().isLoaded(message.pos) && player.level().getBlockEntity(message.pos) instanceof SelectableFluidContainerHandler tankBlock) {
                    tankBlock.setFluid(message.holder());
                }
            };
        }
    }
}
