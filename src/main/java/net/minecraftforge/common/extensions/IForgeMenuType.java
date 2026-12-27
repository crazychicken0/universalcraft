package net.minecraftforge.common.extensions;

import dev.universalcraft.forge.ForgeMenus;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.network.IContainerFactory;

/** Forge's menu type extension; only its factory method, which makes a game menu type (see ForgeMenus). */
public interface IForgeMenuType<T> {
    static <T extends AbstractContainerMenu> MenuType<T> create(IContainerFactory<T> factory) {
        return ForgeMenus.create(factory);
    }

    T create(int windowId, Inventory playerInv, FriendlyByteBuf extraData);
}