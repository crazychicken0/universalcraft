package dev.universalcraft.shim;

import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.dispenser.DropItemDispenseBehavior;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DispenserBlock;

/**
 * Stands in on 26.4 for DefaultDispenseItemBehavior (class rule in tinkers11-26.rules), as it was on 1.21.10:
 * dispense runs execute, then plays the click (level event 1000) and the smoke (2000); execute drops one item.
 */
public class T11DefaultDispense implements T11DispenseItemBehavior {
    @Override
    public ItemStack dispense(BlockSource source, ItemStack stack) {
        ItemStack result = execute(source, stack);
        playSound(source);
        playAnimation(source, source.state().getValue(DispenserBlock.FACING));
        return result;
    }

    protected ItemStack execute(BlockSource source, ItemStack stack) {
        Direction direction = source.state().getValue(DispenserBlock.FACING);
        Position position = DispenserBlock.getDispensePosition(source);
        spawnItem(source.level(), stack.split(1), 6, direction, position);
        return stack;
    }

    public static void spawnItem(Level level, ItemStack stack, int accuracy, Direction direction, Position position) {
        DropItemDispenseBehavior.spawnItem(level, stack, accuracy, direction, position);
    }

    protected void playSound(BlockSource source) {
        source.level().levelEvent(1000, source.pos(), 0);
    }

    protected void playAnimation(BlockSource source, Direction direction) {
        source.level().levelEvent(2000, source.pos(), direction.get3DDataValue());
    }

    /** Uses up one of the stack and puts the remainder into the dispenser, or drops it if there is no room. */
    protected ItemStack consumeWithRemainder(BlockSource source, ItemStack stack, ItemStack remainder) {
        DispenseBehavior.DispenseResult result = DispenseBehavior.consumeWithRemainder(source, stack, remainder);
        return ((DispenseBehavior.DispenseResult.Success) result).remaining();
    }
}
