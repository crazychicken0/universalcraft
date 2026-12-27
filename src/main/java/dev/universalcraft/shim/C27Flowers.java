package dev.universalcraft.shim;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;

/** FlowerBlock(effect, seconds, properties) takes a holder of the effect and a float since 1.20.5. */
public final class C27Flowers {
    private C27Flowers() {
    }

    public static Holder<MobEffect> holder(MobEffect effect) {
        return BuiltInRegistries.MOB_EFFECT.wrapAsHolder(effect);
    }

    public static float seconds(int seconds) {
        return seconds;
    }
}