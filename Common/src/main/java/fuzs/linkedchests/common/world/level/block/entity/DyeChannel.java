package fuzs.linkedchests.common.world.level.block.entity;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import fuzs.linkedchests.common.LinkedChests;
import fuzs.linkedchests.common.config.ServerConfig;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.CommonColors;
import net.minecraft.util.Util;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public record DyeChannel(DyeColor leftColor, DyeColor middleColor, DyeColor rightColor, Optional<UUID> uuid) {
    public static final DyeChannel DEFAULT = new DyeChannel(DyeColor.WHITE);
    public static final Codec<DyeChannel> CODEC = RecordCodecBuilder.create((RecordCodecBuilder.Instance<DyeChannel> instance) -> instance.group(
                    DyeColor.CODEC.listOf()
                            .validate((List<DyeColor> list) -> Util.fixedSize(list, 3))
                            .fieldOf("colors")
                            .forGetter((DyeChannel dyeChannel) -> {
                                return List.of(dyeChannel.leftColor, dyeChannel.middleColor, dyeChannel.rightColor);
                            }),
                    UUIDUtil.CODEC.optionalFieldOf("uuid").forGetter(DyeChannel::uuid))
            .apply(instance, (List<DyeColor> colors, Optional<UUID> uuid) -> {
                return new DyeChannel(colors.get(0), colors.get(1), colors.get(2), uuid);
            }));
    public static final StreamCodec<ByteBuf, DyeChannel> STREAM_CODEC = StreamCodec.composite(DyeColor.STREAM_CODEC,
            DyeChannel::leftColor,
            DyeColor.STREAM_CODEC,
            DyeChannel::middleColor,
            DyeColor.STREAM_CODEC,
            DyeChannel::rightColor,
            UUIDUtil.STREAM_CODEC.apply(ByteBufCodecs::optional),
            DyeChannel::uuid,
            DyeChannel::new);

    public DyeChannel(DyeColor dyeColor) {
        this(dyeColor, dyeColor, dyeColor, Optional.empty());
    }

    public DyeChannel withColorAt(int index, DyeColor dyeColor) {
        return switch (index) {
            case 0 -> this.withLeftColor(dyeColor);
            case 1 -> this.withMiddleColor(dyeColor);
            case 2 -> this.withRightColor(dyeColor);
            default -> throw new RuntimeException();
        };
    }

    public DyeChannel withLeftColor(DyeColor leftColor) {
        if (leftColor != this.leftColor) {
            return new DyeChannel(leftColor, this.middleColor, this.rightColor, this.uuid);
        } else {
            return this;
        }
    }

    public DyeChannel withMiddleColor(DyeColor middleColor) {
        if (middleColor != this.middleColor) {
            return new DyeChannel(this.leftColor, middleColor, this.rightColor, this.uuid);
        } else {
            return this;
        }
    }

    public DyeChannel withRightColor(DyeColor rightColor) {
        if (rightColor != this.rightColor) {
            return new DyeChannel(this.leftColor, this.middleColor, rightColor, this.uuid);
        } else {
            return this;
        }
    }

    public DyeChannel withUUID(@Nullable UUID uuid) {
        return new DyeChannel(this.leftColor, this.middleColor, this.rightColor, Optional.ofNullable(uuid));
    }

    public DyeChannelStorage createStorage() {
        return new DyeChannelStorage(getContainerSize(this.uuid.isPresent()));
    }

    public int[] dyeColors() {
        return new int[]{
                CommonColors.TEXTURE_TINT_COLORS.pick(this.leftColor),
                CommonColors.TEXTURE_TINT_COLORS.pick(this.middleColor),
                CommonColors.TEXTURE_TINT_COLORS.pick(this.rightColor)
        };
    }

    public static int getContainerSize(boolean isPersonalChannel) {
        int inventoryRows;
        if (isPersonalChannel) {
            inventoryRows = LinkedChests.CONFIG.get(ServerConfig.class).personalInventoryRows;
        } else {
            inventoryRows = LinkedChests.CONFIG.get(ServerConfig.class).inventoryRows;
        }
        return inventoryRows * 9;
    }

    public static DyeColor getDyeColor(ItemStack itemStack) {
        return itemStack.getOrDefault(DataComponents.DYE, DyeColor.WHITE);
    }
}
