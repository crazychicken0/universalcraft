package dev.universalcraft.legacy;

import net.minecraft.world.item.ItemStack;

public class CreativeTabs {
    private final String label;

    public CreativeTabs(String label) {
        this.label = label;
    }

    public String func_78013_b() {
        return label;
    }

    public String func_78024_c() {
        return "itemGroup." + label;
    }

    public ItemStack func_78016_d() {
        return ItemStack.EMPTY;
    }
}
