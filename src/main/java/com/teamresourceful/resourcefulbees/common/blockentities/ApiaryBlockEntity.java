package com.teamresourceful.resourcefulbees.common.blockentities;

import com.teamresourceful.resourcefulbees.api.compat.BeeCompat;
import com.teamresourceful.resourcefulbees.api.tiers.ApiaryTier;
import com.teamresourceful.resourcefulbees.common.blockentities.base.BeeHolderBlockEntity;
import com.teamresourceful.resourcefulbees.common.blockentities.base.BlockBee;
import com.teamresourceful.resourcefulbees.common.blocks.ApiaryBlock;
import com.teamresourceful.resourcefulbees.common.items.BeeJarItem;
import com.teamresourceful.resourcefulbees.common.lib.constants.NBTConstants;
import com.teamresourceful.resourcefulbees.common.menus.ApiaryMenu;
import com.teamresourceful.resourcefulbees.common.menus.content.PositionContent;
import com.teamresourceful.resourcefulbees.common.multiblock.apiary.ApiaryBreederBlockEntity;
import com.teamresourceful.resourcefulbees.common.multiblock.apiary.ApiaryLang;
import com.teamresourceful.resourcefulbees.common.multiblock.apiary.ApiarySetupMenu;
import com.teamresourceful.resourcefulbees.common.multiblock.apiary.ApiaryStorageBlockEntity;
import com.teamresourceful.resourcefulbees.common.multiblock.apiary.ApiaryStructure;
import com.teamresourceful.resourcefulbees.common.recipes.HiveRecipe;
import com.teamresourceful.resourcefulbees.common.registries.minecraft.ModItems;
import com.teamresourceful.resourcefulbees.common.util.RegistryAccessUtils;
import com.teamresourceful.resourcefullib.common.menu.ContentMenuProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The walk-in apiary, as in Resourceful Bees 1.16: the apiary block sits in a wall of a room the player builds,
 * bees live in it, and their combs go to an Apiary Storage in the walls. Apiary Breeders in the walls deliver
 * there too. Tier limits and speeds are this port's (T1 8 bees ... T4 20 bees).
 */
public class ApiaryBlockEntity extends BeeHolderBlockEntity implements ContentMenuProvider<PositionContent> {

    public static final int IMPORT = 0;
    public static final int EMPTY_JAR = 1;
    public static final int EXPORT = 2;
    private static final int VALIDATE_INTERVAL = 20;

    protected final ApiaryTier tier;

    private ApiaryStructure structure = ApiaryStructure.DEFAULT;
    private boolean valid = false;
    /** Set once the room has been finished: from then on bees keep this as their home while it is being repaired. */
    private boolean built = false;
    @Nullable
    private BlockPos storagePos;
    private final List<BlockPos> breeders = new ArrayList<>();
    @Nullable
    private Component lastError;
    @Nullable
    private BlockPos errorPos;
    private int ticksSinceValidation = VALIDATE_INTERVAL;

    private final ItemStackHandler jars = new ItemStackHandler(3) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            if (!stack.is(ModItems.BEE_JAR.get())) return false;
            return switch (slot) {
                case IMPORT -> BeeJarItem.isFilled(stack);
                case EMPTY_JAR -> !BeeJarItem.isFilled(stack);
                default -> false;
            };
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == EMPTY_JAR ? 16 : 1;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    public ApiaryBlockEntity(ApiaryTier tier, BlockPos pos, BlockState state) {
        super(tier.getBlockEntityType(), pos, state);
        this.tier = tier;
    }

    public ApiaryTier getTier() {
        return tier;
    }

    // region structure

    public ApiaryStructure getStructure() {
        return this.structure;
    }

    public void setStructure(ApiaryStructure structure) {
        this.structure = structure;
        this.ticksSinceValidation = VALIDATE_INTERVAL;
        setChanged();
        if (this.level != null) this.level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
    }

    public boolean isValid() {
        return this.valid;
    }

    @Nullable
    public Component getLastError() {
        return this.lastError;
    }

    /** The wall position that is missing a block, when that is what is wrong. */
    @Nullable
    public BlockPos getErrorPos() {
        return this.errorPos;
    }

    @Nullable
    public BlockPos getStoragePos() {
        return this.storagePos;
    }

    public List<BlockPos> getBreeders() {
        return this.breeders;
    }

    public Direction getFacing() {
        return getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
    }

    public BoundingBox getBounds() {
        return this.structure.bounds(getBlockPos(), getFacing());
    }

    @Nullable
    public ApiaryStorageBlockEntity getStorage() {
        if (!this.valid || this.storagePos == null || this.level == null) return null;
        return this.level.getBlockEntity(this.storagePos) instanceof ApiaryStorageBlockEntity storage ? storage : null;
    }

    /** Checks the room; returns true when it is a finished apiary. */
    public boolean validate() {
        if (this.level == null || this.level.isClientSide()) return this.valid;
        this.ticksSinceValidation = 0;
        // apiaries from before the walk-in rework were two blocks tall: remove the leftover invisible roof
        BlockPos above = getBlockPos().above();
        if (this.level.getBlockState(above).getBlock() instanceof com.teamresourceful.resourcefulbees.common.blocks.base.BeeHouseTopBlock) {
            this.level.removeBlock(above, false);
        }
        BoundingBox box = getBounds();
        BlockPos missing = null;
        boolean unloaded = false;
        List<BlockPos> storages = new ArrayList<>();
        List<BlockPos> foundBreeders = new ArrayList<>();
        for (BlockPos pos : ApiaryStructure.wallPositions(box, getBlockPos())) {
            if (!this.level.isLoaded(pos)) {
                unloaded = true;
                break;
            }
            BlockState state = this.level.getBlockState(pos);
            if (state.getCollisionShape(this.level, pos).isEmpty()) {
                if (missing == null) missing = pos;
                continue;
            }
            BlockEntity entity = this.level.getBlockEntity(pos);
            if (entity instanceof ApiaryStorageBlockEntity) storages.add(pos);
            else if (entity instanceof ApiaryBreederBlockEntity) foundBreeders.add(pos);
        }

        Component error = null;
        if (unloaded) error = Component.translatable(ApiaryLang.NOT_LOADED);
        else if (missing != null) error = Component.translatable(ApiaryLang.MISSING_BLOCK, missing.getX(), missing.getY(), missing.getZ());
        else if (storages.isEmpty()) error = Component.translatable(ApiaryLang.MISSING_STORAGE);
        else if (storages.size() > 1) error = Component.translatable(ApiaryLang.TOO_MANY_STORAGES);

        boolean nowValid = error == null;
        BlockPos newStorage = nowValid ? storages.getFirst() : null;
        boolean changed = nowValid != this.valid || !java.util.Objects.equals(newStorage, this.storagePos)
                || !this.breeders.equals(nowValid ? foundBreeders : List.of()) || !java.util.Objects.equals(error, this.lastError);
        unlink(newStorage, nowValid ? foundBreeders : List.of());
        this.valid = nowValid;
        if (nowValid && !this.built) {
            this.built = true;
            changed = true;
        }
        this.lastError = error;
        this.errorPos = unloaded ? null : missing;
        this.storagePos = newStorage;
        this.breeders.clear();
        if (nowValid) {
            this.breeders.addAll(foundBreeders);
            if (this.level.getBlockEntity(newStorage) instanceof ApiaryStorageBlockEntity storage) storage.setApiaryPos(getBlockPos());
            for (BlockPos pos : foundBreeders) {
                if (this.level.getBlockEntity(pos) instanceof ApiaryBreederBlockEntity breeder) breeder.setApiaryPos(getBlockPos());
            }
        }
        BlockState state = getBlockState();
        if (state.hasProperty(ApiaryBlock.VALIDATED) && state.getValue(ApiaryBlock.VALIDATED) != nowValid) {
            this.level.setBlock(getBlockPos(), state.setValue(ApiaryBlock.VALIDATED, nowValid), 3);
        } else if (changed) {
            this.level.sendBlockUpdated(getBlockPos(), state, state, 3);
        }
        if (changed) setChanged();
        return nowValid;
    }

    /** Clears the link on storages and breeders that are no longer part of this apiary. */
    private void unlink(@Nullable BlockPos keepStorage, List<BlockPos> keepBreeders) {
        if (this.level == null) return;
        if (this.storagePos != null && !this.storagePos.equals(keepStorage) && this.level.isLoaded(this.storagePos)
                && this.level.getBlockEntity(this.storagePos) instanceof ApiaryStorageBlockEntity storage && getBlockPos().equals(storage.getApiaryPos())) {
            storage.setApiaryPos(null);
        }
        for (BlockPos pos : this.breeders) {
            if (!keepBreeders.contains(pos) && this.level.isLoaded(pos) && this.level.getBlockEntity(pos) instanceof ApiaryBreederBlockEntity breeder
                    && getBlockPos().equals(breeder.getApiaryPos())) {
                breeder.setApiaryPos(null);
            }
        }
    }

    /** Creative only: fills the empty wall and roof positions with glass and puts an Apiary Storage in if none. */
    public void creativeBuild(ServerPlayer player) {
        if (this.level == null || !player.isCreative()) return;
        BoundingBox box = getBounds();
        boolean hasStorage = false;
        List<BlockPos> walls = ApiaryStructure.wallPositions(box, getBlockPos());
        for (BlockPos pos : walls) {
            if (this.level.getBlockEntity(pos) instanceof ApiaryStorageBlockEntity) hasStorage = true;
        }
        for (BlockPos pos : walls) {
            if (!this.level.getBlockState(pos).getCollisionShape(this.level, pos).isEmpty()) continue;
            if (!hasStorage && pos.getY() < box.maxY()) {
                this.level.setBlock(pos, com.teamresourceful.resourcefulbees.common.registries.minecraft.ModBlocks.APIARY_STORAGE.get().defaultBlockState(), 3);
                hasStorage = true;
            } else {
                this.level.setBlock(pos, Blocks.GLASS.defaultBlockState(), 3);
            }
        }
        validate();
    }

    /** The apiary is gone (broken, blown up, replaced): every bee inside comes out alive, locked ones too. */
    public void onRemoved() {
        unlink(null, List.of());
        if (this.level == null || this.level.isClientSide()) return;
        BlockPos pos = getBlockPos();
        for (BlockBee bee : this.bees) {
            Entity entity = EntityType.loadEntityRecursive(bee.entityData.copy(), this.level, e -> e);
            if (entity == null) continue;
            entity.moveTo(pos.getX() + 0.5, pos.getY() + 0.2, pos.getZ() + 0.5, entity.getYRot(), entity.getXRot());
            if (entity instanceof net.minecraft.world.entity.animal.Bee vanillaBee) vanillaBee.setHivePos(null);
            this.level.addFreshEntity(entity);
        }
        this.bees.clear();
    }

    // endregion

    //region BEE HANDLING

    @Override
    protected void deliverNectar(CompoundTag nbt, Entity bee) {
        if (nbt.getBoolean("HasNectar")) {
            if (bee instanceof BeeCompat compat) compat.nectarDroppedOff();
            ApiaryStorageBlockEntity storage = getStorage();
            if (storage != null) HiveRecipe.getApiaryOutput(tier, bee).ifPresent(stack -> storage.deposit(stack, false));
        }
    }

    @Override
    protected int getMaxTimeInHive(@NotNull BeeCompat bee) {
        return (int) (bee.getMaxTimeInHive() * tier.timeMod());
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ApiaryBlockEntity apiary) {
        if (++apiary.ticksSinceValidation >= VALIDATE_INTERVAL) apiary.validate();
        BeeHolderBlockEntity.serverTick(level, pos, state, apiary);
    }

    /** Bees wait inside while the room is unfinished, so their combs are not lost. */
    @Override
    protected boolean canRelease(BlockBee apiaryBee) {
        return this.valid && getStorage() != null && super.canRelease(apiaryBee);
    }

    /** A finished apiary, or one under repair, takes bees; they wait inside until the room is finished again. */
    @Override
    public boolean hasSpace() {
        return (this.valid || this.built) && this.bees.size() < tier.maxBees();
    }

    @Override
    public boolean isAllowedBee() {
        return (this.valid || this.built) && getBlockState().getBlock() instanceof ApiaryBlock;
    }

    /** Puts the bee from the jar in the import slot into the apiary; the jar goes to the empty jar slot. */
    public void importBee(ServerPlayer player) {
        ItemStack jar = this.jars.getStackInSlot(IMPORT);
        ItemStack empties = this.jars.getStackInSlot(EMPTY_JAR);
        boolean done = false;
        if (this.level != null && BeeJarItem.isFilled(jar) && hasSpace() && empties.getCount() < 16) {
            CompoundTag entityTag = com.teamresourceful.resourcefulbees.common.util.ItemTag.getOrCreate(jar).getCompound(NBTConstants.BeeJar.ENTITY);
            Entity entity = EntityType.loadEntityRecursive(entityTag.copy(), this.level, e -> e);
            if (entity instanceof BeeCompat) {
                int before = this.bees.size();
                tryEnterHive(entity, false, 0);
                done = this.bees.size() > before;
                if (done) {
                    this.jars.setStackInSlot(IMPORT, ItemStack.EMPTY);
                    this.jars.setStackInSlot(EMPTY_JAR, new ItemStack(ModItems.BEE_JAR.get(), empties.getCount() + 1));
                } else {
                    entity.discard();
                }
            }
        }
        player.displayClientMessage(Component.translatable(done ? ApiaryLang.IMPORTED : ApiaryLang.IMPORT_FAILED), true);
    }

    /** Takes bee {@code index} out into a jar in the export slot, using an empty jar. */
    public void exportBee(ServerPlayer player, int index) {
        boolean done = false;
        if (index >= 0 && index < this.bees.size() && this.jars.getStackInSlot(EXPORT).isEmpty() && !this.jars.getStackInSlot(EMPTY_JAR).isEmpty()) {
            BlockBee bee = this.bees.remove(index);
            CompoundTag data = bee.entityData.copy();
            data.putString(NBTConstants.BeeJar.COLOR, bee.color);
            ItemStack filled = BeeJarItem.createFilledJar(data, Component.Serializer.toJson(bee.displayName, RegistryAccessUtils.provider()));
            this.jars.setStackInSlot(EXPORT, filled);
            this.jars.extractItem(EMPTY_JAR, 1, false);
            setChanged();
            done = true;
        }
        player.displayClientMessage(Component.translatable(done ? ApiaryLang.EXPORTED : ApiaryLang.EXPORT_FAILED), true);
    }

    public ItemStackHandler getJars() {
        return this.jars;
    }

    /** Pipes can put full and empty jars in and take exported jars out. */
    public IItemHandler getAutomationHandler() {
        return new IItemHandler() {
            @Override
            public int getSlots() {
                return 3;
            }

            @Override
            public @NotNull ItemStack getStackInSlot(int slot) {
                return jars.getStackInSlot(slot);
            }

            @Override
            public @NotNull ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {
                return slot == EXPORT ? stack : jars.insertItem(slot, stack, simulate);
            }

            @Override
            public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) {
                return slot == EXPORT ? jars.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
            }

            @Override
            public int getSlotLimit(int slot) {
                return jars.getSlotLimit(slot);
            }

            @Override
            public boolean isItemValid(int slot, @NotNull ItemStack stack) {
                return slot != EXPORT && jars.isItemValid(slot, stack);
            }
        };
    }

    public NonNullList<ItemStack> getDrops() {
        NonNullList<ItemStack> drops = NonNullList.create();
        for (int s = 0; s < this.jars.getSlots(); s++) drops.add(this.jars.getStackInSlot(s));
        return drops;
    }

    //endregion

    //region NBT

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider provider) {
        super.loadAdditional(tag, provider);
        readSyncData(tag.getCompound(NBTConstants.SYNC_DATA));
        if (tag.contains("Jars")) this.jars.deserializeNBT(provider, tag.getCompound("Jars"));
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider provider) {
        super.saveAdditional(tag, provider);
        tag.put(NBTConstants.SYNC_DATA, getSyncData());
        tag.put("Jars", this.jars.serializeNBT(provider));
    }

    /** Bees plus the room: size, offsets, whether it is finished and what is wrong. Also sent to open screens. */
    @Override
    public @NotNull CompoundTag getSyncData() {
        CompoundTag tag = super.getSyncData();
        tag.put("Structure", this.structure.save());
        tag.putBoolean("Valid", this.valid);
        tag.putBoolean("Built", this.built);
        if (this.storagePos != null) tag.put("Storage", NbtUtils.writeBlockPos(this.storagePos));
        ListTag list = new ListTag();
        for (BlockPos pos : this.breeders) list.add(NbtUtils.writeBlockPos(pos));
        tag.put("Breeders", list);
        if (this.errorPos != null) tag.put("ErrorPos", NbtUtils.writeBlockPos(this.errorPos));
        if (this.lastError != null) tag.putString("Error", Component.Serializer.toJson(this.lastError, RegistryAccessUtils.provider()));
        return tag;
    }

    @Override
    public void readSyncData(@NotNull CompoundTag tag) {
        super.readSyncData(tag);
        this.structure = ApiaryStructure.load(tag.getCompound("Structure"));
        this.valid = tag.getBoolean("Valid");
        this.built = tag.getBoolean("Built") || this.valid;
        this.storagePos = NbtUtils.readBlockPos(tag, "Storage").orElse(null);
        this.breeders.clear();
        for (Tag entry : tag.getList("Breeders", Tag.TAG_INT_ARRAY)) {
            if (entry instanceof net.minecraft.nbt.IntArrayTag array && array.size() == 3) {
                int[] xyz = array.getAsIntArray();
                this.breeders.add(new BlockPos(xyz[0], xyz[1], xyz[2]));
            }
        }
        this.errorPos = NbtUtils.readBlockPos(tag, "ErrorPos").orElse(null);
        this.lastError = tag.contains("Error") ? Component.Serializer.fromJson(tag.getString("Error"), RegistryAccessUtils.provider()) : null;
    }

    //endregion

    @Override
    public @NotNull Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, @NotNull Inventory inventory, @NotNull Player player) {
        return this.valid ? new ApiaryMenu(id, inventory, this) : new ApiarySetupMenu(id, inventory, this);
    }

    @Override
    public PositionContent createContent(ServerPlayer player) {
        return new PositionContent(this.worldPosition);
    }

    /** Opens the screen that fits the apiary's state: setup while unfinished, the bees once finished. */
    public void openScreen(ServerPlayer player) {
        validate();
        openMenu(player);
    }
}
