package dev.universalcraft.shim;

import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;

/** Type checks for tool classes the game no longer has (delight41): the game now tells them by tag. */
public final class D41Items {
    private D41Items() {
    }

    /**
     * {@code item instanceof BowlFoodItem}: a mod's own item of that class, or a game item that is food leaving a bowl
     * behind (the stews and soups). Mods ask it to make soups stack.
     */
    public static boolean isBowlFood(Object item) {
        if (item instanceof C27BowlFoodItem) return true;
        if (!(item instanceof Item i)) return false;
        var parts = i.components();
        var rest = parts.get(net.minecraft.core.component.DataComponents.USE_REMAINDER);
        return parts.has(net.minecraft.core.component.DataComponents.FOOD) && rest != null
                && rest.convertInto().getItem() == net.minecraft.world.item.Items.BOWL;
    }

    public static boolean isPickaxe(Object item) {
        return item instanceof Item i && i.builtInRegistryHolder().is(ItemTags.PICKAXES);
    }
}