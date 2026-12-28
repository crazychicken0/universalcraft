package dev.universalcraft.legacy.forge.fml.common.gameevent;

import dev.universalcraft.legacy.IInventory;
import dev.universalcraft.legacy.forge.fml.common.eventhandler.Event;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class PlayerEvent extends Event {
    public Player player;

    public static class ItemCraftedEvent extends PlayerEvent {
        public ItemStack crafting;
        public IInventory craftMatrix;
    }

    public static class PlayerLoggedInEvent extends PlayerEvent {
    }
}
