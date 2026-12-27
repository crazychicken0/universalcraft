package dev.universalcraft.forge;

import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Forge's curative items. An effect type names the items that cure it (milk by default; mods override
 * MobEffect.getCurativeItems, which becomes universalcraft$getCurativeItems), and each effect instance keeps its own
 * list, taken from its type when first asked for, which mods may replace (T7MobEffectMixin, T7MobEffectInstanceMixin).
 */
public final class ForgeCurativeItems {
    private ForgeCurativeItems() { }

    /** Added to MobEffect. */
    public interface Effect {
        List<ItemStack> universalcraft$getCurativeItems();
    }

    /** Added to MobEffectInstance. */
    public interface Instance {
        List<ItemStack> universalcraft$curativeItems();

        void universalcraft$setCurativeItems(List<ItemStack> items);
    }
}