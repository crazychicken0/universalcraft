package dev.universalcraft.shim;

import net.minecraft.world.item.ItemStack;

/**
 * Forge's client enum RecipeBookCategories of before 1.21.2 (class rule in screens33-26.rules), with the value Forge
 * let mods add to it. UniversalCraft's book has no tabs, so a category only has its name.
 */
public record S46BookCategory(String name) {
    public static S46BookCategory create(String name, ItemStack[] icons) {
        return new S46BookCategory(name);
    }
}
