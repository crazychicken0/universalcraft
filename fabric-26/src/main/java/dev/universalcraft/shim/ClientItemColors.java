package dev.universalcraft.shim;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/** The copy for 26.4, with Mojang's names. See the 1.21.10 copy. */
public class ClientItemColors {
    static final ClientItemColors INSTANCE = new ClientItemColors();

    protected ClientItemColors() {
    }

    public void register(ClientItemColor color, ItemLike... items) {
        ClientColors.registerItem(color, items);
    }

    public int getColor(ItemStack stack, int tintIndex) {
        return ClientColors.itemColor(stack, tintIndex);
    }
}
