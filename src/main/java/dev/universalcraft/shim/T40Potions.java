package dev.universalcraft.shim;

import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;

import java.util.List;

/** tinkers40: 1.20.1's PotionUtils.addPotionTooltip, which wrote into a list; the game now hands each line to a consumer. */
public final class T40Potions {
    private T40Potions() { }

    /** addPotionTooltip(ItemStack, lines, durationFactor): the effects of the stack's potion and its own. */
    public static void stackTooltip(ItemStack stack, List<Component> lines, float durationFactor) {
        effectsTooltip(WorldMore.potionEffects(stack), lines, durationFactor);
    }

    /** addPotionTooltip(effects, lines, durationFactor). 20 ticks a second, as then. */
    public static void effectsTooltip(List<MobEffectInstance> effects, List<Component> lines, float durationFactor) {
        PotionContents.addPotionTooltip(effects, lines::add, durationFactor, 20.0F);
    }
}
