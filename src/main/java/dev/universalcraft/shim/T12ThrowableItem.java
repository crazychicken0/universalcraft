package dev.universalcraft.shim;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.level.Level;

/**
 * ThrowableItemProjectile as mods made before 1.21.2 extend it (rule "&lt;1.21.2 extend" in tinkers12.rules): its
 * constructors took no item. As 1.21.1's: (type, x, y, z, level) is (type, level) then setPos, and (type, shooter,
 * level) starts at the shooter's eyes less 0.1 and makes it the owner. No item is set, so the item stays the one the
 * game defines at first, a stack of getDefaultItem(), which is what the old getItem() gave while none was set.
 * Ported to 26.4 as it is (the class only moved there).
 */
public abstract class T12ThrowableItem extends ThrowableItemProjectile {
    protected T12ThrowableItem(EntityType<? extends ThrowableItemProjectile> type, Level level) {
        super(type, level);
    }

    protected T12ThrowableItem(EntityType<? extends ThrowableItemProjectile> type, double x, double y, double z, Level level) {
        super(type, level);
        setPos(x, y, z);
    }

    protected T12ThrowableItem(EntityType<? extends ThrowableItemProjectile> type, LivingEntity shooter, Level level) {
        this(type, shooter.getX(), shooter.getEyeY() - 0.1F, shooter.getZ(), level);
        setOwner(shooter);
    }
}
