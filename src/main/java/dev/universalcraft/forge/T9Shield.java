package dev.universalcraft.forge;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Weapon;

/**
 * Forge's Item.canDisableShield(stack, shield, entity, attacker) (tinkers9), which a mixin adds to Item
 * (mixin9.T9ItemShieldMixin). Forge's game disabled a player's raised shield for 100 ticks when the attacker's main
 * hand item said it could; today's game disables it for the attacker's weapon's seconds (an axe: 5). Where the item
 * overrides the hook, its answer decides instead: 5 seconds or none (mixin9.T9DisableShieldMixin).
 */
public final class T9Shield {
    private T9Shield() { }

    /** Forge's 100 ticks. */
    public static final float SECONDS = 5.0F;

    public interface ItemAccess {
        boolean canDisableShield(ItemStack stack, ItemStack shield, LivingEntity entity, LivingEntity attacker);
    }

    /** The game's own answer, the hook's default: the stack is a weapon that disables blocking. */
    public static boolean vanilla(ItemStack stack) {
        Weapon weapon = stack.get(DataComponents.WEAPON);
        return weapon != null && weapon.disableBlockingForSeconds() > 0;
    }

    /** The seconds a shield is disabled for, given what the game would use. */
    public static float seconds(LivingEntity blocker, LivingEntity attacker, float vanilla) {
        ItemStack weapon = attacker.getMainHandItem();
        if (weapon.isEmpty() || !ForgeItemHooks.overrides(weapon.getItem(), "canDisableShield", ItemStack.class, ItemStack.class, LivingEntity.class, LivingEntity.class)) return vanilla;
        return ((ItemAccess) weapon.getItem()).canDisableShield(weapon, blocker.getUseItem(), blocker, attacker) ? SECONDS : 0;
    }
}