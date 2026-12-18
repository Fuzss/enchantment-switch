package fuzs.enchantmentswitch.common.init;

import fuzs.enchantmentswitch.common.EnchantmentSwitch;
import fuzs.puzzleslib.common.api.init.v4.registrar.RegistryManager;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.enchantment.ItemEnchantments;

public class ModRegistry {
    static final RegistryManager REGISTRIES = RegistryManager.from(EnchantmentSwitch.MOD_ID);
    public static final Holder.Reference<DataComponentType<ItemEnchantments>> STORED_ENCHANTMENTS_DATA_COMPONENT_TYPE = REGISTRIES.registerDataComponentType(
            "stored_enchantments",
            builder -> builder.persistent(ItemEnchantments.CODEC)
                    .networkSynchronized(ItemEnchantments.STREAM_CODEC)
                    .cacheEncoding());

    public static void bootstrap() {
        // NO-OP
    }
}
