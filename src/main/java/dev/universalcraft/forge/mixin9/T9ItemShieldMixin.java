package dev.universalcraft.forge.mixin9;

import dev.universalcraft.forge.T9Shield;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;

/** Forge's Item.canDisableShield with the game's answer as default; converted mods' items override it. */
@Mixin(Item.class)
abstract class T9ItemShieldMixin implements T9Shield.ItemAccess {
    @Override
    public boolean canDisableShield(ItemStack stack, ItemStack shield, LivingEntity entity, LivingEntity attacker) {
        return T9Shield.vanilla(stack);
    }
}