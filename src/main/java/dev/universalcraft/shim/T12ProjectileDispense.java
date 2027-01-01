package dev.universalcraft.shim;

import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DispenserBlock;

/**
 * Stands in for AbstractProjectileDispenseBehavior as it was before 1.20.5 (rule "&lt;1.20.5 class" in tinkers12.rules;
 * the game's class of that name now takes a ProjectileItem). Written from 1.20.4: execute makes the projectile with
 * the mod's getProjectile, shoots it the way the dispenser faces (y + 0.1) with getPower and getUncertainty, adds it
 * to the level and uses up one item; the sound is level event 1002. Members carry their 1.20.x intermediary names,
 * which mods made then override (getProjectile method_12844, getUncertainty method_12845, getPower method_12846).
 */
public class T12ProjectileDispense extends DefaultDispenseItemBehavior {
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
                : method_12844(level, position, stack);
        projectile.shoot(direction.getStepX(), direction.getStepY() + 0.1F, direction.getStepZ(), method_12846(), method_12845());
        level.addFreshEntity(projectile);
        stack.shrink(1);
        return stack;
    }

    @Override
    protected void playSound(BlockSource source) {
        source.level().levelEvent(1002, source.pos(), 0);
    }

    /** getProjectile */
    protected Projectile method_12844(Level level, Position position, ItemStack stack) {
        throw new IllegalStateException("No projectile item was bound to this legacy dispenser behavior");
    }

    /** getUncertainty */
    protected float method_12845() {
        return 6.0F;
    }

    /** getPower */
    protected float method_12846() {
        return 1.1F;
    }
}
