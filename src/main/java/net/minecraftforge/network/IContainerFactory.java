package net.minecraftforge.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

/**
 * Forge's menu factory that also gets the data the server wrote when it opened the menu (NetworkHooks.openScreen),
 * or null when there is none. In Forge it extended the game's MenuSupplier, which is not public on Fabric; the menu
 * types made from it (IForgeMenuType.create) call it the same way.
 */
@FunctionalInterface
public interface IContainerFactory<T extends AbstractContainerMenu> {
    T create(int windowId, Inventory inv, FriendlyByteBuf data);

    default T create(int windowId, Inventory inv) {
        return create(windowId, inv, null);
    }
}