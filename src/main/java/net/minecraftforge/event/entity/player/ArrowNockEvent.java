package net.minecraftforge.event.entity.player;

import dev.universalcraft.shim.InteractionResultHolder;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * A player starting to draw a bow (ForgeEventFactory.onArrowNock, from T7BowMixin); a set action is the result of
 * the use. The holder is UniversalCraft's stand-in for the 1.20.1 InteractionResultHolder, as mods' code gets it.
 */
public class ArrowNockEvent extends PlayerEvent {
    private final ItemStack bow;
    private final InteractionHand hand;
    private final Level level;
    private final boolean hasAmmo;
    @Nullable private InteractionResultHolder<ItemStack> action;

    public ArrowNockEvent(Player player, ItemStack item, InteractionHand hand, Level level, boolean hasAmmo) {
        super(player);
        this.bow = item;
        this.hand = hand;
        this.level = level;
        this.hasAmmo = hasAmmo;
    }

    public ItemStack getBow() {
        return bow;
    }

    public Level getLevel() {
        return level;
    }

    public InteractionHand getHand() {
        return hand;
    }

    public boolean hasAmmo() {
        return hasAmmo;
    }

    @Nullable
    public InteractionResultHolder<ItemStack> getAction() {
        return action;
    }

    public void setAction(InteractionResultHolder<ItemStack> action) {
        this.action = action;
    }
}