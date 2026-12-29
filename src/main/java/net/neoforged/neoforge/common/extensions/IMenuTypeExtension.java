package net.neoforged.neoforge.common.extensions;

import dev.universalcraft.forge.ForgeMenus;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.network.IContainerFactory;

public interface IMenuTypeExtension {
    static <T extends AbstractContainerMenu> MenuType<T> create(IContainerFactory<T> factory) {
        return ForgeMenus.create((id, inventory, data) -> factory.create(id, inventory, (RegistryFriendlyByteBuf) data));
    }
}
