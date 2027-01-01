package dev.universalcraft.shim;

import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DispenserBlock;

/**
 * 26.4 copy of the stand-in for the old AbstractProjectileDispenseBehavior (tinkers12.rules). The old
 * DefaultDispenseItemBehavior is T11DefaultDispense here (tinkers11-26.rules); members have Mojang names, as mods'
 * overrides do on 26.4. Same behaviour as the 1.21.10 class.
 */
public class T12ProjectileDispense extends T11DefaultDispense {
    private final Item item;

    protected T12ProjectileDispense() { this.item = null; }

    /** Newer ProjectileDispenseBehavior requires the item even though this compatibility behavior does not. */
    public T12ProjectileDispense(Item item) { this.item = item; }

    @Override
    public ItemStack execute(BlockSource source, ItemStack stack) {
        ServerLevel level = source.level();
        Position position = DispenserBlock.getDispensePosition(source);
        Direction direction = source.state().getValue(DispenserBlock.FACING);
        Projectile projectile = item instanceof ProjectileItem projectileItem
                ? projectileItem.asProjectile(level, position, stack, direction)
                : getProjectile(level, position, stack);
        projectile.shoot(direction.getStepX(), direction.getStepY() + 0.1F, direction.getStepZ(), getPower(), getUncertainty());
        level.addFreshEntity(projectile);
        stack.shrink(1);
        return stack;
    }

    @Override
    protected void playSound(BlockSource source) {
        source.level().levelEvent(1002, source.pos(), 0);
    }

    protected Projectile getProjectile(Level level, Position position, ItemStack stack) {
        throw new IllegalStateException("No projectile item was bound to this legacy dispenser behavior");
    }

    protected float getUncertainty() {
        return 6.0F;
    }

    protected float getPower() {
        return 1.1F;
    }
}
