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
                net.minecraft.resources.Identifier.parse("minecraft:enchantable/" + tag)));
    }

    public static final C27EnchantmentCategory ARMOR = new C27EnchantmentCategory(armor(null));
    public static final C27EnchantmentCategory ARMOR_FEET = new C27EnchantmentCategory(armor(EquipmentSlot.FEET));
    public static final C27EnchantmentCategory ARMOR_LEGS = new C27EnchantmentCategory(armor(EquipmentSlot.LEGS));
    public static final C27EnchantmentCategory ARMOR_CHEST = new C27EnchantmentCategory(armor(EquipmentSlot.CHEST));
    public static final C27EnchantmentCategory ARMOR_HEAD = new C27EnchantmentCategory(armor(EquipmentSlot.HEAD));
    public static final C27EnchantmentCategory WEAPON = new C27EnchantmentCategory(enchantableWith("sword"));
    public static final C27EnchantmentCategory DIGGER = new C27EnchantmentCategory(enchantableWith("mining"));
    public static final C27EnchantmentCategory FISHING_ROD = new C27EnchantmentCategory(enchantableWith("fishing"));
    public static final C27EnchantmentCategory TRIDENT = new C27EnchantmentCategory(enchantableWith("trident"));
    public static final C27EnchantmentCategory BREAKABLE = new C27EnchantmentCategory(breakable());
    public static final C27EnchantmentCategory BOW = new C27EnchantmentCategory(enchantableWith("bow"));
    public static final C27EnchantmentCategory WEARABLE = new C27EnchantmentCategory(enchantableWith("equippable"));
    public static final C27EnchantmentCategory CROSSBOW = new C27EnchantmentCategory(enchantableWith("crossbow"));
    public static final C27EnchantmentCategory VANISHABLE = new C27EnchantmentCategory(enchantableWith("vanishing"));

    private final Predicate<Item> items;

    C27EnchantmentCategory(Predicate<Item> items) {
        this.items = items;
    }

    /** Forge: a mod's own category. */
    public static C27EnchantmentCategory create(String name, Predicate<Item> items) {
        return new C27EnchantmentCategory(items);
    }

    /** canEnchant */
    public boolean canEnchant(Item item) {
        return items.test(item);
    }
}