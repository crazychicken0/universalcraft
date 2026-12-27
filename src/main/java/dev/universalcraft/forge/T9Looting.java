package dev.universalcraft.forge;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraftforge.common.ForgeHooks;

/**
 * Forge's looting level (tinkers9). Forge's patched game read looting for loot through LootContext.getLootingModifier,
 * which posts LootingLevelEvent for the entity whose loot it is; the game's loot function and condition that read
 * Looting today (EnchantedCountIncreaseFunction, LootItemRandomChanceWithEnchantedBonusCondition) ask here when the
 * enchantment they read is Looting (mixin9.T9LootingCountMixin, T9LootingChanceMixin).
 */
public final class T9Looting {
    private T9Looting() { }

    /** The level after LootingLevelEvent, starting from {@code vanilla}, the level the game read off the killer. */
    public static int level(LootContext context, int vanilla) {
        Entity target = context.getOptionalParameter(LootContextParams.THIS_ENTITY);
        if (!(target instanceof LivingEntity living)) return vanilla;
        DamageSource source = context.getOptionalParameter(LootContextParams.DAMAGE_SOURCE);
        return ForgeHooks.getLootingLevel(living, source, vanilla);
    }

    /** Forge's LootContext.getLootingModifier(). */
    public static int modifier(LootContext context) {
        return ForgeHooks.getLootingLevel(context.getOptionalParameter(LootContextParams.THIS_ENTITY),
                context.getOptionalParameter(LootContextParams.ATTACKING_ENTITY), context.getOptionalParameter(LootContextParams.DAMAGE_SOURCE));
    }

    /** EnchantmentHelper.getMobLooting(entity) of 1.20.1: the Looting level the entity's equipment gives. */
    public static int vanilla(LivingEntity entity) {
        return entity.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(Enchantments.LOOTING)
                .map(h -> EnchantmentHelper.getEnchantmentLevel(h, entity)).orElse(0);
    }

    public static boolean isLooting(Holder<Enchantment> enchantment) {
        return enchantment.is(Enchantments.LOOTING);
    }
}
