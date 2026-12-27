package dev.universalcraft.shim;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/**
 * ItemColors, gone since 1.21.4 (rule "class" in client26.rules): the game's one table of item colours, kept by
 * {@link ClientColors}. Its methods carry the intermediary names old mods call them by on 1.21.10 (register,
 * getColor); the 26.4 copy has Mojang's.
 */
public class ClientItemColors {
    static final ClientItemColors INSTANCE = new ClientItemColors();

    protected ClientItemColors() {
    }

    /** register(color, items) */
    public void method_1708(ClientItemColor color, ItemLike... items) {
        ClientColors.registerItem(color, items);
    }

    /** getColor(stack, tintIndex) */
    public int method_1704(ItemStack stack, int tintIndex) {
        return ClientColors.itemColor(stack, tintIndex);
    }
}
