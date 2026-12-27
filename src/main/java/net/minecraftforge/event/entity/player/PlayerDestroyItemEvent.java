package net.minecraftforge.event.entity.player;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** A player's item used up or broken (ForgeEventFactory.onPlayerDestroyItem, from T7DestroyItemMixin). */
public class PlayerDestroyItemEvent extends PlayerEvent {
    private final ItemStack original;
    @Nullable private final InteractionHand hand;

    public PlayerDestroyItemEvent(Player player, ItemStack original, @Nullable InteractionHand hand) {
        super(player);
        this.original = original;
        this.hand = hand;
    }

    public ItemStack getOriginal() {
        return original;
    }

    @Nullable
    public InteractionHand getHand() {
        return hand;
    }
}