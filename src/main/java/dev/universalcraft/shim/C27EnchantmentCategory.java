package dev.universalcraft.shim;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.EquipmentSlot;

import java.util.function.Predicate;

/** EnchantmentCategory of 1.20.1, gone since 1.21: which items an enchantment is for. Fields have the names mods use. */
public final class C27EnchantmentCategory {
    private static Predicate<Item> armor(EquipmentSlot slot) {
        return item -> {
            var e = item.components().get(DataComponents.EQUIPPABLE);
            return e != null && OldItemParts.isArmor(item) && (slot == null || e.slot() == slot);
        };
    }

    private static Predicate<Item> breakable() {
        return item -> item.components().has(DataComponents.MAX_DAMAGE);
    }

    private static Predicate<Item> enchantableWith(String tag) {
        return item -> new ItemStack(item).is(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM,
                net.minecraft.resources.ResourceLocation.parse("minecraft:enchantable/" + tag)));
    }

    public static final C27EnchantmentCategory field_9068 = new C27EnchantmentCategory(armor(null));
    public static final C27EnchantmentCategory field_9079 = new C27EnchantmentCategory(armor(EquipmentSlot.FEET));
    public static final C27EnchantmentCategory field_9076 = new C27EnchantmentCategory(armor(EquipmentSlot.LEGS));
    public static final C27EnchantmentCategory field_9071 = new C27EnchantmentCategory(armor(EquipmentSlot.CHEST));
    public static final C27EnchantmentCategory field_9080 = new C27EnchantmentCategory(armor(EquipmentSlot.HEAD));
    public static final C27EnchantmentCategory field_9074 = new C27EnchantmentCategory(enchantableWith("sword"));
    public static final C27EnchantmentCategory field_9069 = new C27EnchantmentCategory(enchantableWith("mining"));
    public static final C27EnchantmentCategory field_9072 = new C27EnchantmentCategory(enchantableWith("fishing"));
    public static final C27EnchantmentCategory field_9073 = new C27EnchantmentCategory(enchantableWith("trident"));
    public static final C27EnchantmentCategory field_9082 = new C27EnchantmentCategory(breakable());
    public static final C27EnchantmentCategory field_9070 = new C27EnchantmentCategory(enchantableWith("bow"));
    public static final C27EnchantmentCategory field_9078 = new C27EnchantmentCategory(enchantableWith("equippable"));
    public static final C27EnchantmentCategory field_9081 = new C27EnchantmentCategory(enchantableWith("crossbow"));
    public static final C27EnchantmentCategory field_23747 = new C27EnchantmentCategory(enchantableWith("vanishing"));

    private final Predicate<Item> items;

    C27EnchantmentCategory(Predicate<Item> items) {
        this.items = items;
    }

    /** Forge: a mod's own category. */
    public static C27EnchantmentCategory create(String name, Predicate<Item> items) {
        return new C27EnchantmentCategory(items);
    }

    /** canEnchant */
    public boolean method_8177(Item item) {
        return items.test(item);
    }
}