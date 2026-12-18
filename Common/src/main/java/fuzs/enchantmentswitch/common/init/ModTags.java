package fuzs.enchantmentswitch.common.init;

import fuzs.enchantmentswitch.common.EnchantmentSwitch;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.enchantment.Enchantment;

public class ModTags {
    public static class Items {
        public static final TagKey<Item> PERSISTENT_ENCHANTMENTS_ITEM_TAG = register("persistent_enchantments");

        private static TagKey<Item> register(String name) {
            return TagKey.create(Registries.ITEM, EnchantmentSwitch.id(name));
        }
    }

    public static class Enchantments {
        public static final TagKey<Enchantment> PERSISTENT_ENCHANTMENTS_ENCHANTMENT_TAG = register(
                "persistent_enchantments");

        private static TagKey<Enchantment> register(String name) {
            return TagKey.create(Registries.ENCHANTMENT, EnchantmentSwitch.id(name));
        }
    }
}
