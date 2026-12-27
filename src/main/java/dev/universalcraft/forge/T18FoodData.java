package dev.universalcraft.forge;

import com.mojang.datafixers.util.Pair;
import net.minecraft.world.effect.MobEffectInstance;

import java.util.List;
import java.util.function.Supplier;

/**
 * tinkers18: what 1.20.1's FoodProperties and its Builder had and the game's no longer do, added to both by mixins
 * (dev.universalcraft.forge.mixin18).
 */
public interface T18FoodData {
    /** The effects eating gives, with their chance. */
    List<Pair<Supplier<MobEffectInstance>, Float>> universalcraft$effects();

    boolean universalcraft$fast();

    void universalcraft$effects(List<Pair<Supplier<MobEffectInstance>, Float>> effects);

    void universalcraft$fast(boolean fast);
}
