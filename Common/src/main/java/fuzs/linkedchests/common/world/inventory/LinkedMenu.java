package fuzs.linkedchests.common.world.inventory;

import fuzs.linkedchests.common.init.ModRegistry;
import fuzs.linkedchests.common.world.level.block.entity.DyeChannel;
import fuzs.puzzleslib.common.api.container.v1.ContainerMenuHelper;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;

public class LinkedMenu extends ChestMenu {

    public LinkedMenu(int containerId, Inventory inventory, LinkedData linkedData) {
        this(containerId, inventory, linkedData.createContainer(), linkedData.isOpenedFromPouch());
    }

    public LinkedMenu(int containerId, Inventory inventory, Container container, boolean isOpenedFromPouch) {
        super(ModRegistry.LINKED_STORAGE_MENU_TYPE.value(),
                containerId,
                inventory,
                container,
                container.getContainerSize() / 9);
        if (isOpenedFromPouch) {
            ContainerMenuHelper.setSlotLocked(this, EquipmentSlot.MAINHAND);
        }
    }

    public record LinkedData(boolean isPersonalChannel, boolean isOpenedFromPouch) {
        public static final StreamCodec<ByteBuf, LinkedData> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.BOOL,
                LinkedData::isPersonalChannel,
                ByteBufCodecs.BOOL,
                LinkedData::isOpenedFromPouch,
                LinkedData::new);

        Container createContainer() {
            return new SimpleContainer(DyeChannel.getContainerSize(this.isPersonalChannel));
        }
    }
}
