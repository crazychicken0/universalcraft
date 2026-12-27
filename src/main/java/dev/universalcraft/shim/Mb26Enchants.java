package dev.universalcraft.shim;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;

/**
 * members26: EnchantmentHelper methods of 1.20.1 that later versions lack (rules in members26.rules). The per-enchantment
 * questions ask the enchantment's level as 1.20.1 did; the curses ask the effect components that the curses carry now
 * (the game's own test since 1.21).
 */
public final class Mb26Enchants {
    private Mb26Enchants() { }

    private static Registry<Enchantment> all() {
        return WorldRegistries.current().lookupOrThrow(Registries.ENCHANTMENT);
    }

    private static int worn(ResourceKey<Enchantment> key, LivingEntity entity) {
        return all().get(key).map(h -> EnchantmentHelper.getEnchantmentLevel(h, entity)).orElse(0);
    }

    /** EnchantmentHelper.deserializeEnchantments(list): {id, lvl} entries to enchantments, unknown ids left out. */
    public static Map deserialize(ListTag list) {
        Map<Enchantment, Integer> out = new LinkedHashMap<>();
        Registry<Enchantment> all = all();
        for (Tag t : list) {
            if (!(t instanceof CompoundTag c)) continue;
            ResourceLocation id = ResourceLocation.tryParse(c.getStringOr("id", ""));
            if (id == null) continue;
            Enchantment e = all.getValue(id);
            if (e != null) out.put(e, Math.max(0, Math.min(255, c.getIntOr("lvl", 0))));
        }
        return out;
    }

    /** getFireAspect(entity): the Fire Aspect level the entity attacks with. */
    public static int fireAspect(LivingEntity entity) {
        return worn(Enchantments.FIRE_ASPECT, entity);
    }

    /** hasAquaAffinity(entity). */
    public static boolean aquaAffinity(LivingEntity entity) {
        return worn(Enchantments.AQUA_AFFINITY, entity) > 0;
    }

    /** getSweepingDamageRatio(entity): Sweeping Edge's ratio, which the game keeps as this attribute now. */
    public static float sweepingRatio(LivingEntity entity) {
        return (float) entity.getAttributeValue(Attributes.SWEEPING_DAMAGE_RATIO);
    }

    /** hasBindingCurse(stack). */
    public static boolean bindingCurse(ItemStack stack) {
        return EnchantmentHelper.has(stack, EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE);
    }

    /** hasVanishingCurse(stack). */
    public static boolean vanishingCurse(ItemStack stack) {
        return EnchantmentHelper.has(stack, EnchantmentEffectComponents.PREVENT_EQUIPMENT_DROP);
    }
}
