package dev.universalcraft.shim;

import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** Round 41: what old code asks of items whose classes are gone. */
public final class D41Items {
    private D41Items() {
    }

    /**
     * {@code item instanceof BowlFoodItem}: a mod's own item of that class, or a game item that is a bowl of food now,
     * that is, food that leaves a bowl behind (the stews and soups). Mods ask it to make soups stack.
     */
    public static boolean isBowlFood(Object item) {
        if (item instanceof C27BowlFoodItem) return true;
        if (!(item instanceof Item i)) return false;
        DataComponentMap parts = i.components();
        var rest = parts.get(DataComponents.USE_REMAINDER);
        return parts.has(DataComponents.FOOD) && rest != null && rest.convertInto().item().value() == Items.BOWL;
    }

    /** {@code item instanceof PickaxeItem}: the game tells pickaxes by tag now. */
    public static boolean isPickaxe(Object item) {
        return item instanceof Item i && i.builtInRegistryHolder().is(ItemTags.PICKAXES);
    }

    /** {@code item instanceof HoeItem}, likewise. */
    public static boolean isHoe(Object item) {
        return item instanceof Item i && i.builtInRegistryHolder().is(ItemTags.HOES);
    }
}