package dev.universalcraft.legacy.forge.fml.common.registry;

import dev.universalcraft.legacy.Legacy;

public class GameRegistry {
    public static void registerTileEntity(Class<?> type, String name) {
    }

    public static void addSmelting(dev.universalcraft.legacy.Item input, net.minecraft.world.item.ItemStack output, float xp) {
        Legacy.unsupported("smelting recipes added by code");
    }

    public static void registerFuelHandler(dev.universalcraft.legacy.forge.fml.common.IFuelHandler handler) {
        Legacy.unsupported("fuel handlers");
    }
}
