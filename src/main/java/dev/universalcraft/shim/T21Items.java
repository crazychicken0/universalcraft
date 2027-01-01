package dev.universalcraft.shim;

import dev.universalcraft.forge.T21ItemEntityHook;
import dev.universalcraft.forge.T21ItemHook;
import dev.universalcraft.world.R26ItemLoads;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;

/** tinkers21: Forge's Item.canBeHurtBy and ItemEntity.lifespan. */
public final class T21Items {
    private T21Items() {
    }

    public static boolean canBeHurtBy(Item item, DamageSource source) {
        return ((T21ItemHook) item).universalcraft$canBeHurtBy(source);
    }

    public static int lifespan(ItemEntity entity) {
        return ((T21ItemEntityHook) entity).universalcraft$lifespan();
    }

    public static void setLifespan(ItemEntity entity, int ticks) {
        ((T21ItemEntityHook) entity).universalcraft$lifespan(ticks);
    }

    /** Item.craftingRemainingItem was replaced by an ItemStackTemplate on 26.4. */
    public static Item craftingRemainingItem(Item item) {
        return ((R26ItemLoads.CraftingRemainder) item).universalcraft$craftingRemainingItem();
    }

    /** Writes 1.21.1's Item remainder field through 26.4's immutable stack template. */
    public static void setCraftingRemainingItem(Item item, Item remainder) {
        ((R26ItemLoads.CraftingRemainder) item).universalcraft$craftingRemainingItem(remainder);
    }
}
