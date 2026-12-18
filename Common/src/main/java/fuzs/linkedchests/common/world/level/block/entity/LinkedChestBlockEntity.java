package fuzs.linkedchests.common.world.level.block.entity;

import fuzs.linkedchests.common.LinkedChests;
import fuzs.linkedchests.common.client.handler.DyeChannelLidController;
import fuzs.linkedchests.common.init.ModRegistry;
import fuzs.linkedchests.common.world.inventory.LinkedMenu;
import fuzs.puzzleslib.common.api.container.v1.MenuProviderWithData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.LidBlockEntity;
import net.minecraft.world.level.block.entity.ListBackedContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

public class LinkedChestBlockEntity extends BlockEntity implements ListBackedContainer, MenuProvider, LidBlockEntity, MenuProviderWithData<LinkedMenu.LinkedData> {
    static final String KEY_DYE_CHANNEL = LinkedChests.id("dye_channel").toString();
    static final String KEY_LATCH_ITEM = LinkedChests.id("latch_item").toString();

    private DyeChannel dyeChannel = DyeChannel.DEFAULT;
    private ItemStack latchItem = ItemStack.EMPTY;
    @Nullable
    private DyeChannelStorage storage;

    public LinkedChestBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistry.LINKED_CHEST_BLOCK_ENTITY.value(), pos, state);
    }

    @Override
    public void loadAdditional(ValueInput valueInput) {
        super.loadAdditional(valueInput);
        this.dyeChannel = valueInput.read(KEY_DYE_CHANNEL, DyeChannel.CODEC).orElse(DyeChannel.DEFAULT);
        this.latchItem = valueInput.read(KEY_LATCH_ITEM, ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
    }

    @Override
    public void saveAdditional(ValueOutput valueOutput) {
        super.saveAdditional(valueOutput);
        valueOutput.store(KEY_DYE_CHANNEL, DyeChannel.CODEC, this.dyeChannel);
        valueOutput.store(KEY_LATCH_ITEM, ItemStack.OPTIONAL_CODEC, this.latchItem);
    }

    public DyeChannel getDyeChannel() {
        return this.dyeChannel;
    }

    public void setDyeChannel(DyeChannel dyeChannel) {
        Objects.requireNonNull(dyeChannel, "dye channel is null");
        if (!Objects.equals(dyeChannel, this.dyeChannel)) {
            this.dyeChannel = dyeChannel;
            this.storage = null;
            this.markUpdated();
        }
    }

    public void setLatchItem(ItemStack itemStack) {
        this.latchItem = itemStack;
        this.setChanged();
    }

    public ItemStack removeLatchItem() {
        ItemStack itemStack = this.latchItem;
        this.latchItem = ItemStack.EMPTY;
        this.setChanged();
        return itemStack.copy();
    }

    private DyeChannelStorage getStorage() {
        DyeChannelStorage storage = this.storage;
        if (storage == null) {
            return this.storage = DyeChannelManager.getStorage(this.dyeChannel);
        } else {
            return storage;
        }
    }

    private void markUpdated() {
        this.setChanged();
        if (this.hasLevel()) {
            this.getLevel().sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), 3);
        }
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        return this.saveWithoutMetadata(registries);
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void preRemoveSideEffects(BlockPos blockPos, BlockState blockState) {
        ItemStack item = this.removeLatchItem();
        if (!item.isEmpty() && this.hasLevel()) {
            Direction direction = blockState.getValue(LecternBlock.FACING);
            Block.popResourceFromFace(this.getLevel(), blockPos, direction, item);
        }
    }

    @Override
    public void startOpen(ContainerUser containerUser) {
        if (!this.remove && containerUser instanceof ServerPlayer serverPlayer && !serverPlayer.isSpectator()) {
            this.getStorage()
                    .openersCounter()
                    .incrementOpeners(this.dyeChannel, serverPlayer, this.getBlockPos(), SoundSource.BLOCKS);
        }
    }

    @Override
    public void stopOpen(ContainerUser containerUser) {
        if (!this.remove && containerUser instanceof ServerPlayer serverPlayer && !serverPlayer.isSpectator()) {
            this.getStorage()
                    .openersCounter()
                    .decrementOpeners(this.dyeChannel, serverPlayer, this.getBlockPos(), SoundSource.BLOCKS);
        }
    }

    @Override
    public float getOpenNess(float partialTicks) {
        if (this.hasLevel() && this.getLevel().isClientSide()) {
            return DyeChannelLidController.getChestLidController(this.dyeChannel).getOpenness(partialTicks);
        } else {
            return 0.0F;
        }
    }

    @Override
    public NonNullList<ItemStack> getItems() {
        return this.getStorage().items();
    }

    @Override
    public Component getDisplayName() {
        return ModRegistry.LINKED_CHEST_BLOCK.value().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new LinkedMenu(containerId, inventory, this, false);
    }

    @Override
    public LinkedMenu.LinkedData getMenuData(@Nullable ServerPlayer serverPlayer) {
        return new LinkedMenu.LinkedData(this.dyeChannel.uuid().isPresent(), false);
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter dataComponentGetter) {
        super.applyImplicitComponents(dataComponentGetter);
        this.dyeChannel = dataComponentGetter.get(ModRegistry.DYE_CHANNEL_DATA_COMPONENT_TYPE.value());
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(ModRegistry.DYE_CHANNEL_DATA_COMPONENT_TYPE.value(), this.dyeChannel.withUUID(null));
    }

    @Override
    public void removeComponentsFromTag(ValueOutput valueOutput) {
        valueOutput.discard(KEY_DYE_CHANNEL);
    }
}
