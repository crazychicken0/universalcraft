package dev.universalcraft.shim;

import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;

import java.util.Arrays;

/**
 * The superclass of a 1.20.1 mod's own enchantment (rule "extend"). Enchantments are data since 1.21, so such an object
 * is in no registry: the mod loads and can ask it things, but no item can carry it.
 */
public class C27Enchantment extends Enchantment {
    private final C27EnchantmentCategory category;

    public C27Enchantment(C27Rarity rarity, C27EnchantmentCategory category, EquipmentSlot[] slots) {
        super(Component.literal("mod enchantment"),
                Enchantment.definition(HolderSet.direct(), rarity.method_8186(), 1, Enchantment.constantCost(1),
                        Enchantment.constantCost(51), 1, Arrays.stream(slots).map(EquipmentSlotGroup::bySlot).toArray(EquipmentSlotGroup[]::new)),
                HolderSet.direct(), DataComponentMap.EMPTY);
        this.category = category;
    }

    /** Enchantment.category, which the game's enchantments no longer have. */
    public static C27EnchantmentCategory categoryOf(Enchantment enchantment) {
        if (enchantment instanceof C27Enchantment own) return own.category;
        boolean melee = enchantment.definition().supportedItems().unwrapKey()
                .map(tag -> tag.location().getPath().matches(".*(sword|weapon|fire_aspect|melee).*")).orElse(false);
        return melee ? C27EnchantmentCategory.field_9074 : new C27EnchantmentCategory(item -> enchantment.isSupportedItem(new ItemStack(item)));
    }
}