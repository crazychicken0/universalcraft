package dev.universalcraft.shim;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/** What a mod's subclass of 1.20.1's AbstractArrow extends instead: its three constructors. */
public abstract class T20Arrow extends AbstractArrow {
    protected T20Arrow(EntityType<? extends AbstractArrow> type, Level level) {
        super(type, level);
    }

    protected T20Arrow(EntityType<? extends AbstractArrow> type, double x, double y, double z, Level level) {
        super(type, level);
        setPos(x, y, z);
    }

    protected T20Arrow(EntityType<? extends AbstractArrow> type, LivingEntity owner, Level level) {
        this(type, owner.getX(), owner.getEyeY() - 0.1, owner.getZ(), level);
        setOwner(owner);
    }

    /**
     * Only what the game stores with the arrow. 1.20.1 made getPickupItem abstract, so the mod overrides that, and it is
     * what a player picks up.
     */
    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(Items.ARROW);
    }
}
