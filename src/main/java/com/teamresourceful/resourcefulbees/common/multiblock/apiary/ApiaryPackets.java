package com.teamresourceful.resourcefulbees.common.multiblock.apiary;

import com.teamresourceful.bytecodecs.base.ByteCodec;
import com.teamresourceful.bytecodecs.base.object.ObjectByteCodec;
import com.teamresourceful.resourcefulbees.common.blockentities.ApiaryBlockEntity;
import com.teamresourceful.resourcefulbees.common.lib.constants.ModConstants;
import com.teamresourceful.resourcefullib.common.bytecodecs.ExtraByteCodecs;
import com.teamresourceful.resourcefullib.common.network.Packet;
import com.teamresourceful.resourcefullib.common.network.base.PacketType;
import com.teamresourceful.resourcefullib.common.network.base.ServerboundPacketType;
import com.teamresourceful.resourcefullib.common.network.defaults.CodecPacketType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

/** Buttons of the walk-in apiary screens. */
public final class ApiaryPackets {

    private ApiaryPackets() {}

    public static final int VALIDATE = 0, BUILD = 1, IMPORT = 2, EXPORT = 3, OPEN_MAIN = 4, OPEN_STORAGE = 5, OPEN_BREEDER = 6;
    private static final double MAX_DISTANCE_SQR = 32 * 32;

    /** {@code pos} is the block whose screen is open (apiary, storage or breeder); {@code value} is a bee or breeder index. */
    public record Action(BlockPos pos, int action, int value) implements Packet<Action> {

        public static final ServerboundPacketType<Action> TYPE = new ActionType();

        @Override
        public PacketType<Action> type() {
            return TYPE;
        }
    }

    /** New room size and apiary offsets from the setup screen. */
    public record Structure(BlockPos pos, int width, int height, int depth, int horizontal, int vertical) implements Packet<Structure> {

        public static final ServerboundPacketType<Structure> TYPE = new StructureType();

        @Override
        public PacketType<Structure> type() {
            return TYPE;
        }
    }

    @Nullable
    private static ApiaryBlockEntity findApiary(Level level, BlockPos pos) {
        if (!level.isLoaded(pos)) return null;
        BlockEntity entity = level.getBlockEntity(pos);
        if (entity instanceof ApiaryBlockEntity apiary) return apiary;
        if (entity instanceof ApiaryStorageBlockEntity storage) return storage.getApiary();
        if (entity instanceof ApiaryBreederBlockEntity breeder) return breeder.getApiary();
        return null;
    }

    private static class ActionType extends CodecPacketType<Action> implements ServerboundPacketType<Action> {

        ActionType() {
            super(ResourceLocation.fromNamespaceAndPath(ModConstants.MOD_ID, "walkin_apiary_action"),
                    ObjectByteCodec.create(
                            ExtraByteCodecs.BLOCK_POS.fieldOf(Action::pos),
                            ByteCodec.INT.fieldOf(Action::action),
                            ByteCodec.INT.fieldOf(Action::value),
                            Action::new));
        }

        @Override
        public Consumer<Player> handle(Action message) {
            return player -> {
                if (!(player instanceof ServerPlayer serverPlayer) || player.distanceToSqr(message.pos().getCenter()) > MAX_DISTANCE_SQR) return;
                ApiaryBlockEntity apiary = findApiary(player.level(), message.pos());
                if (apiary == null) return;
                switch (message.action()) {
                    case VALIDATE -> {
                        apiary.validate();
                        if (apiary.isValid()) apiary.openScreen(serverPlayer);
                    }
                    case BUILD -> {
                        apiary.creativeBuild(serverPlayer);
                        if (apiary.isValid()) apiary.openScreen(serverPlayer);
                    }
                    case IMPORT -> apiary.importBee(serverPlayer);
                    case EXPORT -> apiary.exportBee(serverPlayer, message.value());
                    case OPEN_MAIN -> apiary.openScreen(serverPlayer);
                    case OPEN_STORAGE -> {
                        ApiaryStorageBlockEntity storage = apiary.getStorage();
                        if (storage != null) storage.openMenu(serverPlayer);
                    }
                    case OPEN_BREEDER -> {
                        var breeders = apiary.getBreeders();
                        if (message.value() >= 0 && message.value() < breeders.size()
                                && player.level().getBlockEntity(breeders.get(message.value())) instanceof ApiaryBreederBlockEntity breeder) {
                            breeder.openMenu(serverPlayer);
                        }
                    }
                    default -> { }
                }
            };
        }
    }

    private static class StructureType extends CodecPacketType<Structure> implements ServerboundPacketType<Structure> {

        StructureType() {
            super(ResourceLocation.fromNamespaceAndPath(ModConstants.MOD_ID, "walkin_apiary_structure"),
                    ObjectByteCodec.create(
                            ExtraByteCodecs.BLOCK_POS.fieldOf(Structure::pos),
                            ByteCodec.INT.fieldOf(Structure::width),
                            ByteCodec.INT.fieldOf(Structure::height),
                            ByteCodec.INT.fieldOf(Structure::depth),
                            ByteCodec.INT.fieldOf(Structure::horizontal),
                            ByteCodec.INT.fieldOf(Structure::vertical),
                            Structure::new));
        }

        @Override
        public Consumer<Player> handle(Structure message) {
            return player -> {
                if (player.distanceToSqr(message.pos().getCenter()) > MAX_DISTANCE_SQR) return;
                if (player.level().isLoaded(message.pos()) && player.level().getBlockEntity(message.pos()) instanceof ApiaryBlockEntity apiary && !apiary.isValid()) {
                    apiary.setStructure(new ApiaryStructure(message.width(), message.height(), message.depth(), message.horizontal(), message.vertical()));
                }
            };
        }
    }
}
