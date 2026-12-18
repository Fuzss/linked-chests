package fuzs.linkedchests.common.init;

import fuzs.linkedchests.common.LinkedChests;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public class ModTags {
    public static class Items {
        public static final TagKey<Item> DYE_CHANNEL_COLOR_PROVIDERS_ITEM_TAG = register("dye_channel_color_providers");
        public static final TagKey<Item> PERSONAL_CHANNEL_PROVIDERS_ITEM_TAG = register("personal_channel_providers");

        private static TagKey<Item> register(String name) {
            return TagKey.create(Registries.ITEM, LinkedChests.id(name));
        }
    }
}
