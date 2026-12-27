package dev.universalcraft.forge.mixin16;

import dev.universalcraft.forge.T16Hooks;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;

import java.util.Map;

/** Forge's enchantment and elytra hooks on Item, with Forge's defaults; converted mods' items override them. */
@Mixin(Item.class)
abstract class T16ItemMixin implements T16Hooks.ItemHooks {
    @Override
    public int getEnchantmentLevel(ItemStack stack, Enchantment enchantment) {
        return T16Hooks.defaultLevel(stack, enchantment);
    }

    @Override
    public Map<Enchantment, Integer> getAllEnchantments(ItemStack stack) {
        return T16Hooks.defaultAll(stack);
    }

    @Override
    public boolean canElytraFly(ItemStack stack, LivingEntity entity) {
        return false;
    }

    @Override
    public boolean elytraFlightTick(ItemStack stack, LivingEntity entity, int flightTicks) {
        return false;
    }
}
