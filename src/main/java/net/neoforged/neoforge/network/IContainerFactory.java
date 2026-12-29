package net.neoforged.neoforge.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

/** Makes a menu on either side; on the client with the data the server opened it with. */
@FunctionalInterface
public interface IContainerFactory<T extends AbstractContainerMenu> {
    T create(int containerId, Inventory inventory, RegistryFriendlyByteBuf data);

    default T create(int containerId, Inventory inventory) {
        return create(containerId, inventory, null);
    }
}
