package dev.universalcraft.shim;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.AbstractThrownPotion;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownLingeringPotion;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownSplashPotion;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/** Factories for 1.21.1 projectile constructors whose 26.4 base type became abstract. */
public final class WorldEntities26 {
    private WorldEntities26() { }

    public static AbstractThrownPotion potion(Level level, double x, double y, double z, ItemStack item) {
        return item.is(Items.LINGERING_POTION) ? new ThrownLingeringPotion(level, x, y, z, item)
                : new ThrownSplashPotion(level, x, y, z, item);
    }

    public static AbstractThrownPotion potion(Level level, LivingEntity owner, ItemStack item) {
        return item.is(Items.LINGERING_POTION) ? new ThrownLingeringPotion(level, owner, item)
                : new ThrownSplashPotion(level, owner, item);
    }
}
