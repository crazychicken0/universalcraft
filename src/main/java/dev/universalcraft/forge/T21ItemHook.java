package dev.universalcraft.forge;

import net.minecraft.world.damagesource.DamageSource;

/** tinkers21: Forge's Item.canBeHurtBy, added to every item (T21ItemMixin). */
public interface T21ItemHook {
    boolean universalcraft$canBeHurtBy(DamageSource source);
}